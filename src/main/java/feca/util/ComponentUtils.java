package feca.util;

import com.mojang.datafixers.util.Pair;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.NonNull;

@SuppressWarnings("unused")
public class ComponentUtils {
    public static @NonNull Component AABB2Component(@NonNull AABB aabb) {
        return AABB2Component(PhysUtils.intAABBToBlockPoss(aabb));
    }
    public static @NonNull Component AABB2Component(@NonNull Pair<BlockPos, BlockPos> poss) {
        return Component.literal("[")
                .append(PhysUtils.blockPosToSignedComponent(poss.getFirst(), TextColor.AQUA))
                .append(" -> ")
                .append(PhysUtils.blockPosToSignedComponent(poss.getSecond(), TextColor.BLUE))
                .append("]");
    }
}
