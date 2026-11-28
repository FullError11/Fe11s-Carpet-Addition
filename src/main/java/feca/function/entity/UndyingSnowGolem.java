package feca.function.entity;

import feca.registry.OnInitializeCallbackRegistry;
import feca.rule.Rules;
import feca.rule.option.UndyingEntityOptions;
import feca.rule.util.RuleImpl;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.world.entity.animal.golem.SnowGolem;

public class UndyingSnowGolem implements RuleImpl {
    public static boolean isEnabled() {
        return getOption() != UndyingEntityOptions.FALSE;
    }
    public static UndyingEntityOptions getOption() {
        return Rules.Entity.undyingSnowGolem;
    }

    static {
        OnInitializeCallbackRegistry.register(() -> {
                    ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, _) -> {
                        if (isEnabled()) {
                            if (entity instanceof SnowGolem) {
                                return !getOption().shouldMissDamage(source.typeHolder());
                            }
                        }
                        return true;
                    });
                }
        );
    }
}
