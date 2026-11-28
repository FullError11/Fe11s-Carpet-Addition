package feca;

import carpet.CarpetExtension;
import carpet.CarpetServer;
import feca.command.FeCADebug;
import feca.rule.Rules;
import feca.rule.util.RuleTranslator;
import feca.util.ConfigManager;
import feca.util.EndServerTickTaskQueue;
import net.fabricmc.api.ModInitializer;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.Identifier;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;
import org.jetbrains.annotations.Contract;
import org.jspecify.annotations.NonNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Map;
import java.util.function.Consumer;

public class FeCA implements ModInitializer, CarpetExtension {
	public static final String MOD_ID = "feca";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Contract("_ -> new")
	public static @NonNull Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	/* ==================== ModInitializer ==================== */

	@Override
	public void onInitialize() {
		if (FeCA.DEBUG) FeCADebug.register();

		// Rules.initialize 应该最早初始化
		// 因为规则的 impl类 初始化时会在 static 块注册回调
		// 这些回调一般可能在 onInitialize 执行，所以必须尽早注册 (在执行前)
		Rules.initialize();

		CarpetServer.manageExtension(this);

		ServerTickEvents.END_SERVER_TICK.register(_ -> {
			EndServerTickTaskQueue.tick();
		});

		// 必须晚于 Rules.initialize 执行 (最好在 onInitialize 最后)
		// 因为有些 callback 可能在类的 static 块内被注册，执行过早可能导致其未被注册
		Callback.INITIALIZE.call(Runnable::run);

		LOGGER.info("{}.main initialized", MOD_ID);
	}

	/* ==================== CarpetExtension ==================== */

	@Override
	public Map<String, String> canHasTranslations(String lang) {
		return RuleTranslator.getTranslationFromResourcePath(lang);
	}

	@Override
	public void onServerLoaded(MinecraftServer server) {
		CarpetExtension.super.onServerLoaded(server);
		Callback.SERVER_LOADED.call(f -> f.accept(server));

		Path worldRoot = server.getWorldPath(LevelResource.ROOT);
		CONFIG.setPathAndLoad(worldRoot.resolve("FeCAConfig.json").toString());
	}

	@Override
	public void onServerClosed(MinecraftServer server) {
		CarpetExtension.super.onServerClosed(server);

		Callback.SERVER_CLOSED.call(f -> f.accept(server));

		CONFIG.saveAndRelease();
	}

	@Override
	public void onReload(MinecraftServer server) {
		Callback.RELOAD.call(f -> f.accept(server));
	}

	@Override
	public void onGameStarted() {
		CarpetExtension.super.onGameStarted();
		Callback.GAME_STARTED.call(Runnable::run);
	}

	/* ==================== debug ==================== */
	public static final boolean DEBUG = FabricLoader.getInstance().isDevelopmentEnvironment();

	/* ==================== config ==================== */
	public static final ConfigManager CONFIG = new ConfigManager("FeCAConfig.json");

	/* ==================== callback ==================== */
	public interface Callback {
		class Callbacks<F> {
			private final ArrayList<F> callbacks = new ArrayList<>();

			public void register(F func) { callbacks.add(func); }
			void call(Consumer<F> caller) { callbacks.forEach(caller); }
		}
		class MCServerCallback extends Callbacks<Consumer<MinecraftServer>> {
			public void register(Runnable runnable) { register(_ -> runnable.run()); }
		}

		Callbacks<Runnable>	INITIALIZE 		= new Callbacks<>();
		MCServerCallback 	SERVER_LOADED 	= new MCServerCallback();
		MCServerCallback 	SERVER_CLOSED 	= new MCServerCallback();
		MCServerCallback 	RELOAD 			= new MCServerCallback();
		Callbacks<Runnable>	GAME_STARTED 	= new Callbacks<>();
	}
}
