package feca.test.gametest;

import feca.function.block.RipenableCactus;
import feca.test.gametest.common.RipenableBlockGameTestUtil;
import feca.test.gametest.common.TestRules;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import org.jspecify.annotations.NonNull;

/// 规则 {@code ripenableCactus} 的 L2 测试：催熟逻辑基于真实方块状态与高度判定。
public class RipenableCactusGameTests {
    interface Lazy {
        RipenableBlockGameTestUtil UTIL = new RipenableBlockGameTestUtil(
                Blocks.SAND,
                Blocks.CACTUS,
                TestRules.RIPENABLE_CACTUS,
                3,
                RipenableCactus::isValidBonemealTarget,
                RipenableCactus::performBonemeal
        );
    }

    @GameTest
    public void cactusCanBeBonemealed(@NonNull GameTestHelper helper) {
        Lazy.UTIL.canBeBonemealed(helper);
    }

    @GameTest
    public void cactusAtMaxHeightCannotBeBonemealed(@NonNull GameTestHelper helper) {
        Lazy.UTIL.atMaxHeightCannotBeBonemealed(helper);
    }
}
