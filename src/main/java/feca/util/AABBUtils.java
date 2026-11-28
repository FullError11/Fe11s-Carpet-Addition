package feca.util;

import feca.util.phys.Line;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Contract;
import org.jspecify.annotations.NonNull;

public class AABBUtils {
    /// 把 AABB 转换为 6 个面，每个面使用一条对角线表示，
    /// 对角线的 {@link Line#start()} 总是小于 {@link Line#end()}
    public static Line @NonNull [] AABB2FaceDiagonals(@NonNull AABB box) {
        Vec3 p000 = new Vec3(box.minX, box.minY, box.minZ);
        Vec3 p001 = new Vec3(box.minX, box.minY, box.maxZ);
        Vec3 p010 = new Vec3(box.minX, box.maxY, box.minZ);
        Vec3 p011 = new Vec3(box.minX, box.maxY, box.maxZ);

        Vec3 p100 = new Vec3(box.maxX, box.minY, box.minZ);
        Vec3 p101 = new Vec3(box.maxX, box.minY, box.maxZ);
        Vec3 p110 = new Vec3(box.maxX, box.maxY, box.minZ);
        Vec3 p111 = new Vec3(box.maxX, box.maxY, box.maxZ);

        return new Line[] {
                Line.makeStartLessThenEnd(p000, p101), // y = minY
                Line.makeStartLessThenEnd(p010, p111), // y = maxY
                Line.makeStartLessThenEnd(p000, p110), // z = minZ
                Line.makeStartLessThenEnd(p001, p111), // z = maxZ
                Line.makeStartLessThenEnd(p000, p011), // x = minX
                Line.makeStartLessThenEnd(p100, p111), // x = maxX
        };
    }


    /// 区域的 12 条棱（底面 4 + 顶面 4 + 竖直 4）
    ///
    /// @apiNote 公开供组件测试校验几何
    @Contract(pure = true)
    public static @NonNull Line @NonNull [] edgeSegments(@NonNull AABB box) {
        final Vec3[] c = {
                new Vec3(box.minX, box.minY, box.minZ),
                new Vec3(box.maxX, box.minY, box.minZ),
                new Vec3(box.maxX, box.minY, box.maxZ),
                new Vec3(box.minX, box.minY, box.maxZ),
                new Vec3(box.minX, box.maxY, box.minZ),
                new Vec3(box.maxX, box.maxY, box.minZ),
                new Vec3(box.maxX, box.maxY, box.maxZ),
                new Vec3(box.minX, box.maxY, box.maxZ),
        };
        final int[][] pairs = {
                {0, 1}, {1, 2}, {2, 3}, {3, 0},   // 底面
                {4, 5}, {5, 6}, {6, 7}, {7, 4},   // 顶面
                {0, 4}, {1, 5}, {2, 6}, {3, 7},   // 竖直
        };
        final Line[] result = new Line[pairs.length];
        for (int i = 0; i < pairs.length; i++) {
            result[i] = new Line(c[pairs[i][0]], c[pairs[i][1]]);
        }
        return result;
    }
}
