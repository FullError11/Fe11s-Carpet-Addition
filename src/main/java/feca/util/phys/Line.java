package feca.util.phys;

import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.NonNull;

@SuppressWarnings("unused")
public record Line(@NonNull Vec3 start, @NonNull Vec3 end) {
    /// @return start 总是小于 end
    public static @NonNull Line makeStartLessThenEnd(@NonNull Vec3 p1, @NonNull Vec3 p2) {
        final var len = p1.subtract(p2).length();
        return new Line((len > 0 ? p2 : p1), (len > 0 ? p1 : p2));
    }

    /// 保持 end 不变，延长 start（沿 end→start 方向远离 end）
    public @NonNull Line extendStart(double length) {
        final var dir = end.subtract(start).normalize();   // start -> end 单位方向
        return new Line(start.subtract(dir.scale(length)), end);
    }

    /// 保持 start 不变，延长 end（沿 start→end 方向远离 start）
    public @NonNull Line extendEnd(double length) {
        final var dir = end.subtract(start).normalize();   // start -> end 单位方向
        return new Line(start, end.add(dir.scale(length)));
    }

    /// 同时延长 start 和 end（两端各延长 length）
    public @NonNull Line extend(double length) {
        final var dir = end.subtract(start).normalize();
        final var d = dir.scale(length);
        return new Line(start.subtract(d), end.add(d));
    }

    /// 线段长度
    public double length() {
        return end.subtract(start).length();
    }
}