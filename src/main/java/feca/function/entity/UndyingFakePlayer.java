package feca.function.entity;

import carpet.patches.EntityPlayerMPFake;
import feca.registry.OnInitializeCallbackRegistry;
import feca.rule.Rules;
import feca.rule.option.UndyingEntityOptions;
import feca.rule.util.RuleImpl;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;

public class UndyingFakePlayer implements RuleImpl {
    public static boolean isEnabled() {
        return getOption() != UndyingEntityOptions.FALSE;
    }
    public static UndyingEntityOptions getOption() {
        return Rules.Entity.undyingFakePlayer;
    }

    static {
        OnInitializeCallbackRegistry.register(() -> {
                ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, _) -> {
                    if (isEnabled()) {
                        if (entity instanceof EntityPlayerMPFake) {
                            return !getOption().shouldMissDamage(source.typeHolder());
                        }
                    }
                    return true;
                });
            }
        );
    }
}
