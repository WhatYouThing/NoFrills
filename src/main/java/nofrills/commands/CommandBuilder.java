package nofrills.commands;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;

import java.util.function.Consumer;

import static com.mojang.brigadier.Command.SINGLE_SUCCESS;

public class CommandBuilder {
    private final String name;
    private final ArgumentBuilder<FabricClientCommandSource, ?> builder;

    private CommandBuilder(String name, ArgumentBuilder<FabricClientCommandSource, ?> builder) {
        this.name = name;
        this.builder = builder;
    }

    public static CommandBuilder literal(String name) {
        return new CommandBuilder(name, ClientCommands.literal(name));
    }

    public static <T> CommandBuilder argument(String name, ArgumentType<T> type) {
        return new CommandBuilder(name, ClientCommands.argument(name, type));
    }

    public String name() {
        return this.name;
    }

    public CommandBuilder executes(CommandAction action) {
        this.builder.executes(context -> {
            action.run(context);
            return SINGLE_SUCCESS;
        });
        return this;
    }

    public CommandBuilder executes(Runnable action) {
        return executes(_ -> action.run());
    }

    public CommandBuilder then(CommandBuilder child) {
        this.builder.then(child.builder);
        return this;
    }

    public CommandBuilder then(String name, Consumer<CommandBuilder> config) {
        CommandBuilder child = literal(name);
        config.accept(child);
        return then(child);
    }

    public <T> CommandBuilder then(String name, ArgumentType<T> type, Consumer<CommandBuilder> config) {
        CommandBuilder child = argument(name, type);
        config.accept(child);
        return then(child);
    }

    @SuppressWarnings("unchecked")
    public LiteralArgumentBuilder<FabricClientCommandSource> build() {
        return (LiteralArgumentBuilder<FabricClientCommandSource>) this.builder;
    }

    @FunctionalInterface
    public interface CommandAction {
        void run(CommandContext<FabricClientCommandSource> context);
    }
}