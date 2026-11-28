package feca.function.entity;

import feca.rule.Rules;
import feca.rule.util.RuleImpl;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.player.Player;

public class WitherIgnorePlayer implements RuleImpl {
    public static boolean isEnabled() {
        return Rules.Entity.witherIgnorePlayer;
    }

    public static boolean shouldIgnore(Mob mob, LivingEntity target) {
        // 先判断 mob 性能会更好：
        // 因为 target is player 的概率远大于 mob is WitherBoss
        return isEnabled() && mob instanceof WitherBoss && target instanceof Player;
    }
}
