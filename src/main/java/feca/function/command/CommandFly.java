package feca.function.command;

import feca.command.Fly;
import feca.rule.Rules;
import feca.rule.option.CommandPermissionOptions;
import feca.rule.util.RuleImpl;
import feca.util.ClassForceLoader;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.NonNull;

public class CommandFly implements RuleImpl {
    public static CommandPermissionOptions getOption() {
        return Rules.Command.commandFly;
    }

    public static boolean isEnabled() {
        return getOption() != CommandPermissionOptions.FALSE;
    }

    /*

    已知问题:
    1. mayfly 玩家会免疫摔落伤害；
    2. 重进会丢失 mayfly 及 flying 状态；
    但是我现在不想管了，本来这个规则就是为了建浮空建筑。

    TODO: 处理以上问题

    */

    static {
        ClassForceLoader.load(Fly.class);
    }

    public static boolean isFlyable(@NonNull Player player) {
        return player.getAbilities().mayfly;
    }

    /// @return 修改后的属性
    public static boolean setFlyable(@NonNull Player player, boolean value) {
        var abilities = player.getAbilities();

        abilities.mayfly = value;
        if (!value) {
            abilities.flying = false;
        }
        player.onUpdateAbilities();

        return value;
    }
}
