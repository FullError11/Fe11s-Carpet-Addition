package feca.function.command;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import feca.FeCA;
import feca.command.EndPortalTPRedirect;
import feca.rule.Rules;
import feca.rule.option.CommandPermissionOptions;
import feca.rule.util.RuleImpl;
import feca.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Contract;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.*;
import java.util.function.Predicate;

public class CommandEndPortalTPRedirect implements RuleImpl {
    public static CommandPermissionOptions getOption() {
        return Rules.Command.commandEndPortalTPRedirect;
    }

    public static boolean isEnabled() {
        return getOption() != CommandPermissionOptions.FALSE;
    }

    public record Data(@NonNull String name, @NonNull AABB area, @NonNull BlockPos target) {
        @Contract("_, _ -> new")
        public static @NonNull Data unnamed(@NonNull AABB area, @NonNull BlockPos target) {
            return new Data("", area, target);
        }

        public boolean hasName() { return !name.isEmpty(); }
    }

    public static final class TPCustomTargetMap extends AbstractCollection<Data> {
        private final HashMap<AABB, Data> areaMap = new HashMap<>();
        private final HashMap<String, Data> nameMap = new HashMap<>();

        @Override
        public boolean add(@NonNull Data data) {
            if (areaMap.containsKey(data.area())) return false;
            if (data.hasName() && nameMap.containsKey(data.name())) return false;
            // 区域重叠时后一个会静默遮蔽前一个，无法通过 list 分辨，所以直接拒绝
            for (var existing : areaMap.keySet()) {
                if (existing.intersects(data.area())) return false;
            }

            areaMap.put(data.area(), data);
            if (data.hasName()) nameMap.put(data.name(), data);
            return true;
        }

        @Override
        public boolean remove(Object o) {
            return o instanceof Data data && removeByArea(data.area());
        }

        @SuppressWarnings("UnusedReturnValue")
        public boolean removeByArea(@NonNull AABB area) {
            var removed = areaMap.remove(area);
            if (removed == null) return false;
            if (removed.hasName()) nameMap.remove(removed.name());
            return true;
        }

        @SuppressWarnings("UnusedReturnValue")
        public @Nullable Data removeByName(@NonNull String name) {
            var removed = nameMap.remove(name);
            if (removed == null) return null;
            areaMap.remove(removed.area());
            return removed;
        }

        /// @return 被移除的区域数
        public int removeHasPosition(@NonNull BlockPos pos) {
            final Vec3 center = Vec3.atCenterOf(pos);
            int removed = 0;

            var it = areaMap.entrySet().iterator();
            while (it.hasNext()) {
                var entry = it.next();
                if (!entry.getKey().contains(center)) continue;
                it.remove();
                if (entry.getValue().hasName()) nameMap.remove(entry.getValue().name());
                removed++;
            }
            return removed;
        }

        public @Nullable Data findAt(@NonNull BlockPos pos) {
            final Vec3 center = Vec3.atCenterOf(pos);
            for (var data : areaMap.values()) {
                if (data.area().contains(center)) return data;
            }
            return null;
        }

        @SuppressWarnings("unused")
        public @Nullable Data findByName(@NonNull String name) { return nameMap.get(name); }

        @SuppressWarnings("unused")
        public @Nullable Data findByArea(@NonNull AABB area) { return areaMap.get(area); }

        @Contract(pure = true)
        public @NonNull Set<String> names() { return nameMap.keySet(); }

        /// 默认实现只走 {@code iterator().remove()}，会留下失效的 nameMap 条目
        @Override
        public boolean removeIf(@NonNull Predicate<? super Data> filter) {
            boolean removed = false;
            var it = areaMap.entrySet().iterator();
            while (it.hasNext()) {
                var entry = it.next();
                if (!filter.test(entry.getValue())) continue;
                it.remove();
                if (entry.getValue().hasName()) nameMap.remove(entry.getValue().name());
                removed = true;
            }
            return removed;
        }

        @Override
        public int size() { return areaMap.size(); }

        @Override
        public void clear() {
            areaMap.clear();
            nameMap.clear();
        }

        @Override
        public @NonNull Iterator<Data> iterator() {
            return areaMap.values().iterator();
        }
    }

    public static final DimensionMap<Data, DimensionMapVersionedPrintableEntry<Data, TPCustomTargetMap>> DIMENSION_MAP =
            DimensionMapVersionedPrintableEntry.createMap(TPCustomTargetMap::new, (dimension, storage) -> Lazy.by(() -> {
                var snapshot = new ArrayList<>(storage);

                snapshot.sort((dataA, dataB) -> {
                    final var a = dataA.area();
                    final var b = dataB.area();
                    int c = CompareUtils.cmpPoint(a.minX, a.minY, a.minZ, b.minX, b.minY, b.minZ);
                    if (c != 0) return c;
                    return CompareUtils.cmpPoint(a.maxX, a.maxY, a.maxZ, b.maxX, b.maxY, b.maxZ);
                });

                return ChatPaginator.doPaging(
                        snapshot,
                        EndPortalTPRedirect.LIST_PAGE_ITEMS,
                        EndPortalTPRedirect.getAABB2ComponentCaster(dimension),
                        EndPortalTPRedirect.getJumpPageCommandCreator(dimension)
                );
            }));

    /// @return 命中 {@code pos} 的区域的目标点；未命中时为 {@code null}
    public static @Nullable BlockPos findTarget(@NonNull ResourceKey<Level> dimension, @NonNull BlockPos pos) {
        var entry = DIMENSION_MAP.getEntryNullable(dimension);
        if (entry == null) return null;

        var data = entry.access(storage -> ((TPCustomTargetMap) storage).findAt(pos));
        return data == null ? null : data.target();
    }

    static {
        ClassForceLoader.load(EndPortalTPRedirect.class);

        FeCA.CONFIG.register(
                "end_portal_tp_redirect",
                DIMENSION_MAP::cloneForm,
                () -> DIMENSION_MAP,
                DIMENSION_MAP::clearAll,
                DIMENSION_MAP.configCodec(new ConfigManager.ItemCodec<>() {
                    private final ConfigCodecs.AABBCodec aabbCodec = ConfigCodecs.AABBCodec.Holder.INSTANCE;
                    private final ConfigCodecs.BlockPosCodec posCodec = ConfigCodecs.BlockPosCodec.Holder.INSTANCE;

                    @Override
                    public JsonElement toJson(Data value) {
                        var json = new JsonObject();
                        json.addProperty("name", value.name());
                        json.add("area", aabbCodec.toJson(value.area()));
                        json.add("target", posCodec.toJson(value.target()));
                        return json;
                    }

                    @Override
                    public Data fromJson(JsonElement element) {
                        var json = element.getAsJsonObject();
                        var nameElement = json.get("name");
                        return new Data(
                                nameElement == null || nameElement.isJsonNull() ? "" : nameElement.getAsString(),
                                aabbCodec.fromJson(json.get("area")),
                                posCodec.fromJson(json.get("target"))
                        );
                    }
                })
        );
    }
}
