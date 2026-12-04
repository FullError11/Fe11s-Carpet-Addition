package feca.command.argument;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;

/// {@link String} 类型的参数，仅限于 {@code word}
/// @see StringArgumentType#string()
@SuppressWarnings("unused")
public class StringArgument extends AbstractArgument.NonBuildContext<String> {
    public StringArgument(String name) {
        super(name);
    }

    @Override
    protected ArgumentType<?> argumentType() {
        return StringArgumentType.string();
    }

    @Override
    public String get(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        return StringArgumentType.getString(ctx, name);
    }
}
