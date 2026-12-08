package feca.function.fn;

import feca.FeCA;
import feca.rule.Rules;
import feca.rule.option.ActiveMendingOptions;
import feca.rule.util.RuleImpl;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import org.jspecify.annotations.NonNull;

public class ActiveMending implements RuleImpl {
    public static ActiveMendingOptions getOption() {
        return Rules.Fn.activeMending;
    }

    /// @apiNote 调用时应该确保玩家还有至少 1 点经验
    private static void mendingSlot(@NonNull ServerPlayer player, EquipmentSlot slot, Holder<Enchantment> mending) {
        final var stack = player.getItemBySlot(slot);

        if (!stack.isDamageableItem()) return;

        final var damage = stack.getDamageValue();
        if (damage == 0) return;

        if (EnchantmentHelper.getItemEnchantmentLevel(mending, stack) <= 0) return;

        final int cost = Math.min((damage + 1) / 2, player.totalExperience);
        stack.setDamageValue(damage - Math.min(damage, cost * 2));
        player.giveExperiencePoints(-cost);
    }

    static {
        FeCA.Callback.INITIALIZE.register(() -> {
            ServerTickEvents.END_SERVER_TICK.register(server -> {
                var holder = server.registryAccess()
                        .lookupOrThrow(Registries.ENCHANTMENT)
                        .getOrThrow(Enchantments.MENDING);

                server.getPlayerList().getPlayers().forEach(player -> {
                    for (var slot : getOption().getMendingSlots()) {
                        if (player.totalExperience <= 0) break;
                        mendingSlot(player, slot, holder);
                    }
                });
            });
        });
    }
}
