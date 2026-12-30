package nofrills.commands;

import com.mojang.brigadier.CommandDispatcher;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;

import static nofrills.Main.mc;

public class YeetCommand {
    public static void init(CommandDispatcher<FabricClientCommandSource> dispatcher) {
        dispatcher.register(CommandBuilder.literal("yeet").executes(() -> {
            mc.stop();
        }).build());
    }
}