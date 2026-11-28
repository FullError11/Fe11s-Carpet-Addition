package feca.test.rule.options;

import feca.rule.option.CommandPermissionOptions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 组件测试: {@link CommandPermissionOptions}（命令类规则共用的权限选项）。
 *
 * <p>关键契约: carpet 通过 {@code toString()} 解析/序列化规则值，因此这些字符串
 * 一旦改动就会破坏已有世界的 carpet 配置。</p>
 */
class CommandPermissionOptionsTest {
    /// 配置文件里允许出现的取值（改动即为数据格式变更）
    private static final List<String> PERSISTED_NAMES =
            List.of("true", "false", "ops", "0", "1", "2", "3", "4");

    @Test
    @DisplayName("toString() 是配置文件的持久化格式，不能变")
    void toStringIsPersistentFormat() {
        assertEquals(PERSISTED_NAMES, Arrays.stream(CommandPermissionOptions.values())
                .map(CommandPermissionOptions::toString).toList());
    }
}
