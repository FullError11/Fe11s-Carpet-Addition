package feca.rule;

import carpet.CarpetServer;
import carpet.api.settings.Rule;
import carpet.api.settings.Validators;
import feca.FeCA;
import feca.function.block.*;
import feca.function.command.*;
import feca.function.config.*;
import feca.function.entity.*;
import feca.function.fn.*;
import feca.function.infinityInventory.*;
import feca.function.recipe.*;
import feca.function.world.*;
import feca.rule.option.*;
import feca.rule.util.RuleImpl;
import feca.rule.util.RuleImplBy;
import feca.rule.validator.*;
import feca.util.ClassForceLoader;

import java.lang.reflect.Modifier;
import java.util.List;

import static carpet.api.settings.RuleCategory.*;
import static feca.rule.Rules.Category.*;
import static feca.FeCA.LOGGER;

/**
 * FeCA 规则集
 * <p>
 *     对于带有 `@Rule` 注解的字段，要求:
 *     <p>
 *         1. 必须在翻译文件存在对应键。
 *     </p>
 *     <p>
 *         2. 若规则需要 static 初始化行为，应使用 `@RuleImplBy` 注解标明实现类。
 *             即使实现类没有 static 初始化行为，仍建议进行标明。
 *     </p>
 * </p>
 */
public final class Rules {
    private Rules() {}

    /// @apiNote 必须在模组入口点调用 (否则可能因为ClassLoader错误导致问题)
    public static void initialize() {
        GROUPS.forEach(group -> {
            for (var field : group.getDeclaredFields()) {
                if (!Modifier.isStatic(field.getModifiers())) continue;

                var impl = field.getAnnotation(RuleImplBy.class);
                if (impl != null) {
                    var implClass = impl.value();

                    if (!RuleImpl.getRuleName(implClass).equals(field.getName())) {
                        LOGGER.error("Invalid impl class {} for rule {}", implClass, field.getName());
                        throw new IllegalArgumentException("Invalid impl class: " + implClass);
                    }

                    ClassForceLoader.load(implClass);
                    LOGGER.info("Load rule impl class {} -> {}", field.getName(), implClass.getName());
                }
            }
        });
    }



    interface Category {
        String FECA = "FeCA";
        String RECIPE = "recipe";
    }

    private static final List<Class<?>> GROUPS = List.of(
            World.class,    Entity.class,   Block.class,    Recipe.class,
            Command.class,  Fn.class,       Config.class,
            InfinityInventory.class
    );

    static {
        FeCA.Callback.GAME_STARTED.register(() -> GROUPS.forEach(CarpetServer.settingsManager::parseSettingsClass));
    }

    public static final class World {
        private World() {}

        /* ==================== 天气 ==================== */

        @Rule(categories = {FECA, SURVIVAL})
        @RuleImplBy(NoThunder.class)
        public static boolean noThunder = false;

        /* ==================== 随即刻事件 ==================== */

        // 地狱门随机刻抑制
        // 阻止符合条件的地狱门处理随机刻
        // 主要目的是抑制一些刷怪塔(各种y0切门)的地狱门随即刻生成僵尸猪灵
        @Rule(categories = {FECA, SURVIVAL})
        @RuleImplBy(SuppressNetherPortalRandomTick.class)
        public static SuppressNetherPortalRandomTickOptions
                suppressNetherPortalRandomTick = SuppressNetherPortalRandomTickOptions.FALSE;

        /* ==================== 刷石机 ==================== */

        // 末地石刷石机
        // 在末地，水和岩浆相遇将会生成末地石
        @Rule(categories = {FECA, SURVIVAL})
        @RuleImplBy(CobbleGenForEndStone.class)
        public static boolean cobbleGenForEndStone = false;

        // 下界岩刷石机
        // 在下界，水和岩浆相遇将会生成下界岩
        @Rule(categories = {FECA, SURVIVAL})
        @RuleImplBy(CobbleGenForNetherrack.class)
        public static boolean cobbleGenForNetherrack = false;

        // 深板岩刷石机
        // 在主世界y<0的区域，水和岩浆相遇将会生成深板岩或深板岩圆石
        @Rule(categories = {FECA, SURVIVAL})
        @RuleImplBy(CobbleGenForDeepslate.class)
        public static boolean cobbleGenForDeepslate = false;
    }

    public static final class Entity {
        private Entity() {}

        /* ==================== 生物生成 ==================== */

        @Rule(categories = {FECA, SURVIVAL})
        @RuleImplBy(NoBabyNaturalSpawn.class)
        public static boolean noBabyNaturalSpawn = false;

        /* ==================== 凋灵 ==================== */

        @Rule(categories = {FECA, SURVIVAL})
        @RuleImplBy(WitherSpawnNoExplosion.class)
        public static boolean witherSpawnNoExplosion = false;

        @Rule(categories = {FECA, SURVIVAL})
        @RuleImplBy(WitherIgnorePlayer.class)
        public static boolean witherIgnorePlayer = false;

        /* ==================== 不死 ==================== */

        @Rule(categories = {FECA, SURVIVAL})
        @RuleImplBy(UndyingFakePlayer.class)
        public static UndyingEntityOptions undyingFakePlayer = UndyingEntityOptions.FALSE;

        @Rule(categories = {FECA, SURVIVAL})
        @RuleImplBy(UndyingSnowGolem.class)
        public static UndyingEntityOptions undyingSnowGolem = UndyingEntityOptions.FALSE;

    }

    public static final class Block {
        private Block() {}

        @Rule(categories = {FECA, SURVIVAL})
        @RuleImplBy(HardTurtleEgg.class)
        public static boolean hardTurtleEgg = false;

        @Rule(categories = {FECA, SURVIVAL})
        @RuleImplBy(ForceTurtleEggHatching.class)
        public static boolean forceTurtleEggHatching = false;

        @Rule(categories = {FECA, SURVIVAL})
        @RuleImplBy(ImpactResistantPot.class)
        public static boolean impactResistantPot = false;

        @Rule(categories = {FECA, SURVIVAL})
        @RuleImplBy(PotBreakingDropMode.class)
        public static PotBreakingDropModeOptions potBreakingDropMode = PotBreakingDropModeOptions.FALSE;

        @Rule(categories = {FECA, SURVIVAL})
        @RuleImplBy(HardAnvil.class)
        public static boolean hardAnvil = false;

        /* ==================== 骨粉 ==================== */

        @Rule(categories = {FECA, SURVIVAL})
        @RuleImplBy(RipenableSugarcane.class)
        public static boolean ripenableSugarcane = false;

        @Rule(categories = {FECA, SURVIVAL})
        @RuleImplBy(RipenableCactus.class)
        public static boolean ripenableCactus = false;

        @Rule(
                categories = {FECA, SURVIVAL},
                options = {"0", "0.5", "1"},
                strict = false,
                validators = Validators.Probablity.class
        )
        @RuleImplBy(BetterWheatRipen.class)
        public static float betterWheatRipen = 0F;

        @Rule(categories = {FECA, SURVIVAL})
        @RuleImplBy(BetterGlowLichenCopy.class)
        public static boolean betterGlowLichenCopy = false;
        
        @Rule(categories = {FECA, SURVIVAL})
        @RuleImplBy(CopyableSapling.class)
        public static boolean copyableSapling = false;

        /* ==================== 挖掘 ==================== */

        @Rule(categories = {FECA, SURVIVAL})
        @RuleImplBy(MineableBuddingAmethyst.class)
        public static MineableBlockOptions mineableBuddingAmethyst = MineableBlockOptions.FALSE;
    }

    public static final class Fn {
        private Fn() {}

        /* ==================== 拓展 ==================== */

        @Rule(categories = {FECA, SURVIVAL})
        @RuleImplBy(CollectibleSpawnEgg.class)
        public static CollectibleSpawnEggOptions collectibleSpawnEgg = CollectibleSpawnEggOptions.FALSE;

        @Rule(categories = {FECA, SURVIVAL})
        @RuleImplBy(LargeBucket.class)
        public static boolean largeBucket = false;

        @Rule(categories = {FECA, SURVIVAL})
        @RuleImplBy(ActiveMending.class)
        public static ActiveMendingOptions activeMending = ActiveMendingOptions.FALSE;

        @Rule(categories = {FECA, SURVIVAL}, options = {"-1", "1", "16", "64"})
        @RuleImplBy(StackableTotemOfUndying.class)
        public static int stackableTotemOfUndying = -1;

        /* ==================== 移植 ==================== */

        @Rule(categories = {FECA, SURVIVAL, FEATURE})
        @RuleImplBy(FakeBrittleIce.class)
        public static boolean fakeBrittleIce = false;
    }

    public static final class InfinityInventory {
        private InfinityInventory() {}

        @Rule(categories = {FECA})
        @RuleImplBy(feca.function.infinityInventory.InfinityInventory.class)
        public static CommandPermissionOptions infinityInventory = CommandPermissionOptions.FALSE;

        @Rule(categories = {FECA})
        @RuleImplBy(InfinityInventoryMenu.class)
        public static boolean infinityInventoryMenu = false;

        @Rule(
                categories = {FECA},
                options = {"0", "4", "8"},
                strict = false,
                validators = Validators.NonNegativeNumber.class
        )
        @RuleImplBy(InfinityInventoryCraftRecursionDepth.class)
        public static int infinityInventoryCraftRecursionDepth = 0;

        @Rule(categories = {FECA, COMMAND})
        @RuleImplBy(CommandInfinityInventorySync.class)
        public static boolean commandInfinityInventorySync = false;

        @Rule(categories = {FECA, COMMAND, SURVIVAL})
        @RuleImplBy(CommandInfinityInventoryStorePicked.class)
        public static boolean commandInfinityInventoryStorePicked = false;
    }

    public static final class Recipe {
        @Rule(categories = {FECA, SURVIVAL, RECIPE})
        @RuleImplBy(ReverseWoolCrafting.class)
        public static boolean reverseWoolCrafting = false;

        @Rule(categories = {FECA, SURVIVAL, RECIPE})
        @RuleImplBy(CarpetColorExtraction.class)
        public static ColorExtractionOptions carpetColorExtraction = ColorExtractionOptions.FALSE;

        @Rule(categories = {FECA, SURVIVAL, RECIPE})
        @RuleImplBy(CraftableReinforcedDeepslate.class)
        public static boolean craftableReinforcedDeepslate = false;

        @Rule(categories = {FECA, SURVIVAL, RECIPE})
        @RuleImplBy(CraftableCobweb.class)
        public static boolean craftableCobweb = false;

        @Rule(categories = {FECA, SURVIVAL, RECIPE})
        @RuleImplBy(CraftableAmethystBud.class)
        public static boolean craftableAmethystBud = false;

        @Rule(categories = {FECA, SURVIVAL, RECIPE})
        @RuleImplBy(ConcretePowderFiredIntoGlass.class)
        public static boolean concretePowderFiredIntoGlass = false;

        @Rule(categories = {FECA, SURVIVAL, RECIPE})
        @RuleImplBy(WashableTerracotta.class)
        public static boolean washableTerracotta = false;

        @Rule(categories = {FECA, SURVIVAL, RECIPE})
        @RuleImplBy(FastOxidation.class)
        public static boolean fastOxidation = false;

        @Rule(categories = {FECA, SURVIVAL, RECIPE})
        @RuleImplBy(FastOxidationBoost.class)
        public static boolean fastOxidationBoost = false;

        @Rule(categories = {FECA, SURVIVAL, RECIPE})
        @RuleImplBy(SmeltableSlimeBlock.class)
        public static boolean smeltableSlimeBlock = false;

        @Rule(categories = {FECA, SURVIVAL, RECIPE})
        @RuleImplBy(SmeltableCoral.class)
        public static boolean smeltableCoral = false;

        @Rule(categories = {FECA, SURVIVAL, RECIPE})
        @RuleImplBy(SmeltingGlassIntoQuartz.class)
        public static boolean smeltingGlassIntoQuartz = false;

        @Rule(categories = {FECA, SURVIVAL, RECIPE})
        @RuleImplBy(BetterRecipeForMinecartVariants.class)
        public static boolean betterRecipeForMinecartVariants = false;
    }

    public static final class Command {
        private Command() {}

        @Rule(categories = {FECA, COMMAND, CREATIVE})
        @RuleImplBy(CommandObserverFreezeAreas.class)
        public static CommandPermissionOptions commandObserverFreezeAreas = CommandPermissionOptions.FALSE;

        @Rule(categories = {FECA, COMMAND, SURVIVAL})
        @RuleImplBy(CommandVillagerTradableItem.class)
        public static CommandPermissionOptions commandVillagerTradableItem = CommandPermissionOptions.FALSE;

        @Rule(categories = {FECA, COMMAND, SURVIVAL})
        @RuleImplBy(CommandHome.class)
        public static CommandPermissionOptions commandHome = CommandPermissionOptions.FALSE;

        @Rule(categories = {FECA, SURVIVAL, COMMAND})
        @RuleImplBy(CommandItemPickupRangeExtend.class)
        public static CommandPermissionOptions commandItemPickupRangeExtend = CommandPermissionOptions.FALSE;

        @Rule(categories = {FECA, COMMAND, CREATIVE})
        @RuleImplBy(CommandEndPortalTPRedirect.class)
        public static CommandPermissionOptions commandEndPortalTPRedirect = CommandPermissionOptions.FALSE;

    }

    public static final class Config {
        @Rule(
                categories = {FECA, SURVIVAL},
                options = {"0", "4", "8", "16", "32", "64"},
                strict = false,
                validators = PickupRangeExtendMaxValidator.class
        )
        @RuleImplBy(ItemPickupRangeExtendMax.class)
        public static float itemPickupRangeExtendMax = 4.0F;
    }
}
