package nofrills.commands;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.ChatFormatting;
import net.minecraft.SharedConstants;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import nofrills.config.Config;
import nofrills.features.general.SlotBinding;
import nofrills.features.general.partycommands.PartyCommands;
import nofrills.features.hunting.ShardTracker;
import nofrills.features.misc.AutoRequeue;
import nofrills.features.misc.BlockList;
import nofrills.features.tweaks.LegacyTextures;
import nofrills.hud.HudEditorScreen;
import nofrills.hud.clickgui.ClickGui;
import nofrills.hud.clickgui.Module;
import nofrills.misc.DebugStuff;
import nofrills.misc.SkyblockData;
import nofrills.misc.Utils;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import static nofrills.Main.mc;
import static nofrills.misc.SkyblockData.instances;

public class NoFrillsCommand {
    private static final CommandBuilder queueCommandBuilder = CommandBuilder.literal("queue").executes(() -> {
    });
    private static final CommandBuilder toggleCommandBuilder = CommandBuilder.literal("toggle").executes(() -> {
    });

    public static final ModCommand[] commands = {
            new ModCommand("Opens the settings GUI.", CommandBuilder.literal("settings")
                    .executes(() -> Utils.setScreen(new ClickGui()))
                    .then("load", load -> load.executes(() -> {
                        Config.load();
                        Utils.info("§aLoaded latest settings from the configuration file.");
                    }))
                    .then("save", save -> save.executes(() -> {
                        Config.save();
                        Utils.info("§aSaved your current settings to the configuration file.");
                    }))),
            new ModCommand("Allows you to manage the player whitelist and blacklist for the Party Commands feature.", CommandBuilder.literal("partyCommands")
                    .executes(() -> Utils.info("§f§lWhitelist and blacklist§7: You can manage either list with the §f\"/nf partyCommands whitelist/blacklist\" §7command. Whitelisted players always have their commands processed automatically (unless disabled), and blacklisted players always have their commands rejected.\n\n§f§lHow each command mode works§7:\n- Automatic: Automatically process the command.\n- Manual: Adds a button in chat which must be clicked to process the command.\n- Ignore: Rejects the command from any non-whitelisted players.\n- Disabled: The command is fully disabled."))
                    .then("whitelist", whitelist -> whitelist
                            .executes(() -> Utils.info("§7List of options: add, remove, get, clear"))
                            .then("add", add -> add
                                    .executes(() -> Utils.info("§7You must provide the name of the player that you want to add."))
                                    .then("playerName", StringArgumentType.string(), playerName -> playerName.executes(context -> {
                                        String name = Utils.toLower(StringArgumentType.getString(context, "playerName"));
                                        if (PartyCommands.isOnList(name, "whitelist")) {
                                            Utils.infoFormat("§7{} is already in the party whitelist.", name);
                                        } else if (PartyCommands.isOnList(name, "blacklist")) {
                                            Utils.infoFormat("§7{} is already in the party blacklist.", name);
                                        } else {
                                            PartyCommands.addToList(name, "whitelist");
                                            Utils.infoFormat("§aAdded {} to the party commands whitelist.", name);
                                        }
                                    })))
                            .then("remove", remove -> remove
                                    .executes(() -> Utils.info("§7You must provide the name of the player that you want to remove."))
                                    .then("playerName", StringArgumentType.string(), playerName -> playerName.executes(context -> {
                                        String name = Utils.toLower(StringArgumentType.getString(context, "playerName"));
                                        if (!PartyCommands.isOnList(name, "whitelist")) {
                                            Utils.infoFormat("§7{} is not in the party whitelist.", name);
                                        } else if (PartyCommands.isOnList(name, "blacklist")) {
                                            Utils.infoFormat("§7{} is already in the party blacklist.", name);
                                        } else {
                                            PartyCommands.removeFromList(name, "whitelist");
                                            Utils.infoFormat("§aRemoved {} to the party commands whitelist.", name);
                                        }
                                    })))
                            .then("get", get -> get.executes(() -> {
                                if (PartyCommands.isListEmpty("whitelist")) {
                                    Utils.info("§7Your party whitelist is currently empty.");
                                } else {
                                    StringBuilder players = new StringBuilder();
                                    for (JsonElement player : PartyCommands.lists.value().get("whitelist").getAsJsonArray()) {
                                        players.append(player.getAsString()).append(" ");
                                    }
                                    Utils.infoFormat("§aList of all whitelisted players: §7{}", players.toString().trim().replace(" ", ", "));
                                }
                            }))
                            .then("clear", clear -> clear.executes(() -> {
                                if (PartyCommands.isListEmpty("whitelist")) {
                                    Utils.info("§7Your party whitelist is currently empty.");
                                } else {
                                    PartyCommands.lists.value().add("whitelist", new JsonArray());
                                    Utils.info("§aSuccessfully cleared the party commands whitelist.");
                                }
                            })))
                    .then("blacklist", blacklist -> blacklist
                            .executes(() -> Utils.info("§7List of options: add, remove, get, clear"))
                            .then("add", add -> add
                                    .executes(() -> Utils.info("§7You must provide the name of the player that you want to add."))
                                    .then("playerName", StringArgumentType.string(), playerName -> playerName.executes(context -> {
                                        String name = Utils.toLower(StringArgumentType.getString(context, "playerName"));
                                        if (PartyCommands.isOnList(name, "blacklist")) {
                                            Utils.infoFormat("§7{} is already in the party blacklist.", name);
                                        } else if (PartyCommands.isOnList(name, "whitelist")) {
                                            Utils.infoFormat("§7{} is already in the party whitelist.", name);
                                        } else {
                                            PartyCommands.addToList(name, "blacklist");
                                            Utils.infoFormat("§aSuccessfully added {} to the party commands blacklist.", name);
                                        }
                                    })))
                            .then("remove", remove -> remove
                                    .executes(() -> Utils.info("§7You must provide the name of the player that you want to remove."))
                                    .then("playerName", StringArgumentType.string(), playerName -> playerName.executes(context -> {
                                        String name = Utils.toLower(StringArgumentType.getString(context, "playerName"));
                                        if (!PartyCommands.isOnList(name, "blacklist")) {
                                            Utils.infoFormat("§7{} is not in the party blacklist.", name);
                                        } else if (PartyCommands.isOnList(name, "whitelist")) {
                                            Utils.infoFormat("§7{} is in the party whitelist, not blacklist.", name);
                                        } else {
                                            PartyCommands.removeFromList(name, "blacklist");
                                            Utils.infoFormat("§aSuccessfully removed {} from the party commands blacklist.", name);
                                        }
                                    })))
                            .then("get", get -> get.executes(() -> {
                                if (PartyCommands.isListEmpty("blacklist")) {
                                    Utils.info("§7Your party blacklist is currently empty.");
                                } else {
                                    StringBuilder players = new StringBuilder();
                                    for (JsonElement player : PartyCommands.lists.value().get("blacklist").getAsJsonArray()) {
                                        players.append(player.getAsString()).append(" ");
                                    }
                                    Utils.infoFormat("§aList of all blacklisted players: §7{}", players.toString().trim().replace(" ", ", "));
                                }
                            }))
                            .then("clear", clear -> clear.executes(() -> {
                                if (PartyCommands.isListEmpty("blacklist")) {
                                    Utils.info("§7Your party blacklist is currently empty.");
                                } else {
                                    PartyCommands.lists.value().add("blacklist", new JsonArray());
                                    Utils.info("§aSuccessfully cleared the party commands blacklist.");
                                }
                            })))),
            new ModCommand("Manually checks if a new release version of the mod is available.", CommandBuilder.literal("checkUpdate")
                    .executes(() -> {
                        Utils.info("§7Checking for updates...");
                        Utils.checkUpdate(true);
                    })),
            new ModCommand("Easily send your coordinates in the chat, with the option to choose the format. Uses Patcher format by default.", CommandBuilder.literal("sendCoords")
                    .executes(() -> Utils.sendMessage(Utils.getCoordsFormatted("x: {}, y: {}, z: {}")))
                    .then("patcher", patcher -> patcher.executes(() -> Utils.sendMessage(Utils.getCoordsFormatted("x: {}, y: {}, z: {}"))))
                    .then("simple", simple -> simple.executes(() -> Utils.sendMessage(Utils.getCoordsFormatted("{} {} {}"))))
                    .then("location", location -> location.executes(() -> Utils.sendMessage(
                            Utils.format("{} [ {} ]", Utils.getCoordsFormatted("x: {}, y: {}, z: {}"), SkyblockData.getLocation()))))),
            new ModCommand("Alternative to the sendCoords command, which copies your coordinates to your clipboard instead of sending them in the chat.", CommandBuilder.literal("copyCoords")
                    .executes(() -> mc.keyboardHandler.setClipboard(Utils.getCoordsFormatted("x: {}, y: {}, z: {}")))
                    .then("patcher", patcher -> patcher.executes(() -> mc.keyboardHandler.setClipboard(Utils.getCoordsFormatted("x: {}, y: {}, z: {}"))))
                    .then("simple", simple -> simple.executes(() -> mc.keyboardHandler.setClipboard(Utils.getCoordsFormatted("{} {} {}"))))
                    .then("location", location -> location.executes(() -> mc.keyboardHandler.setClipboard(
                            Utils.format("{} [ {} ]", Utils.getCoordsFormatted("x: {}, y: {}, z: {}"), SkyblockData.getLocation()))))),
            new ModCommand("Command that lets you queue for any Dungeon floor/Kuudra tier.", queueCommandBuilder),
            new ModCommand("Refills your Ender Pearls (up to 16) directly from your sacks.", CommandBuilder.literal("getPearls")
                    .executes(() -> Utils.refillItem("ENDER_PEARL", 16))),
            new ModCommand("Refills your Superboom TNTs (up to 64) directly from your sacks.", CommandBuilder.literal("getSuperboom")
                    .executes(() -> Utils.refillItem("SUPERBOOM_TNT", 64))),
            new ModCommand("Refills your Spirit Leaps (up to 16) directly from your sacks.", CommandBuilder.literal("getLeaps")
                    .executes(() -> Utils.refillItem("SPIRIT_LEAP", 16))),
            new ModCommand("Refills your Architect's First Drafts (up to 1) directly from your sacks.", CommandBuilder.literal("getDraft")
                    .executes(() -> Utils.refillItem("ARCHITECT_FIRST_DRAFT", 1))),
            new ModCommand("Refills your Toxic Arrow Poison (up to 32) directly from your sacks.", CommandBuilder.literal("getToxic")
                    .executes(() -> Utils.refillItem("TOXIC_ARROW_POISON", 32))),
            new ModCommand("Refills your Twilight Arrow Poison (up to 16) directly from your sacks.", CommandBuilder.literal("getTwilight")
                    .executes(() -> Utils.refillItem("TWILIGHT_ARROW_POISON", 16))),
            new ModCommand("Refills a specific item up to the specific amount from your sacks.", CommandBuilder.literal("refill")
                    .executes(() -> {
                    })
                    .then("query", StringArgumentType.greedyString(), q -> q.executes(context -> {
                        String args = StringArgumentType.getString(context, "query");
                        int index = args.lastIndexOf(" ");
                        Optional<Integer> amount = index != -1 ? Utils.parseInt(args.substring(index).trim()) : Optional.empty();
                        String query = amount.isPresent() ? args.substring(0, index) : args;
                        Utils.refillItem(query, amount.orElse(64));
                    }))),
            new ModCommand("Checks your current ping.", CommandBuilder.literal("ping")
                    .executes(() -> {
                        Utils.info("§7Pinging...");
                        SkyblockData.showPing();
                    })),
            new ModCommand("Opens the NoFrills hud editor.", CommandBuilder.literal("hudEditor")
                    .executes(() -> Utils.setScreen(new HudEditorScreen()))),
            new ModCommand("Random commands for logging, debugging, or testing.", CommandBuilder.literal("debug")
                    .executes(() -> {
                    })
                    .then("dumpHeadTextures", c -> c.executes(DebugStuff::dumpHeadTextures))
                    .then("dumpPlayerTextures", c -> c.executes(DebugStuff::dumpPlayerTextures))
                    .then("dumpTabList", c -> c.executes(DebugStuff::dumpTabList))
                    .then("dumpNameTags", c -> c.executes(DebugStuff::dumpNameTags))
                    .then("dumpTabListFooter", c -> c.executes(DebugStuff::dumpTabListFooter))
                    .then("dumpBossBarLabel", c -> c.executes(DebugStuff::dumpBossBarLabel))
                    .then("toggleLogSounds", c -> c.executes(DebugStuff::toggleLogSounds))
                    .then("toggleLogNametags", c -> c.executes(DebugStuff::toggleLogNametags))
                    .then("toggleLogParticles", c -> c.executes(DebugStuff::toggleLogParticles))
                    .then("toggleLogEntityUpdates", c -> c.executes(DebugStuff::toggleLogEntityUpdates))
                    .then("dumpScoreboard", c -> c.executes(DebugStuff::dumpScoreboard))
                    .then("dumpHeldItem", c -> c.executes(DebugStuff::dumpHeldItem))
                    .then("printVersion", c -> c.executes(() -> Utils.infoFormat("mc: {}, mod: {}", SharedConstants.getCurrentVersion().name(), Utils.getModContainer().getMetadata().getVersion().getFriendlyString())))
                    .then("toggleShowSlotIds", c -> c.executes(DebugStuff::toggleShowSlotIds))),
            new ModCommand("Commands for managing the Shard Tracker feature.", CommandBuilder.literal("shardTracker")
                    .executes(() -> Utils.info("§f§lImporting shards§7: Click \"Copy Tree\" on the SkyShards calculator, choose the NoFrills format in the pop-up, and click the Import Shard List button on the Shard Tracker settings screen.\n\n§f§lTracking shards§7: Make sure to enable the Shard Tracker feature, and the Shard Tracker element in the NoFrills HUD editor. When enabled, the feature will track the obtained quantity of each shard that you are tracking."))
                    .then("import", cmd -> cmd.executes(ShardTracker::importTreeData))
                    .then("clear", c -> c.executes(() -> {
                        ShardTracker.data.value().add("shards", new JsonArray());
                        Utils.info("§aTracked shard list cleared successfully.");
                    }))
                    .then("settings", c -> c.executes(() -> Utils.setScreen(ShardTracker.buildSettings())))),
            new ModCommand("Commands for managing the Slot Binding feature.", CommandBuilder.literal("slotBinding")
                    .executes(() -> {
                    })
                    .then("loadPreset", loadPreset -> loadPreset
                            .executes(() -> Utils.infoFormat("§7No Slot Binding preset name provided."))
                            .then("presetName", StringArgumentType.greedyString(), presetName -> presetName.executes(context -> {
                                String name = StringArgumentType.getString(context, "presetName");
                                Optional<JsonObject> preset = SlotBinding.findPresetByName(name);
                                if (preset.isPresent()) {
                                    SlotBinding.loadPreset(preset.get());
                                    Utils.infoFormat("§aSuccessfully loaded Slot Binding preset: {}.", name);
                                } else {
                                    Utils.info("§7Could not find the provided Slot Binding preset.");
                                }
                            })))
                    .then("savePreset", savePreset -> savePreset
                            .executes(() -> {
                                SlotBinding.savePreset("New preset");
                                Utils.infoFormat("§aSuccessfully saved Slot Binding preset: New preset.");
                            })
                            .then("presetName", StringArgumentType.greedyString(), presetName -> presetName.executes(context -> {
                                String name = StringArgumentType.getString(context, "presetName");
                                SlotBinding.savePreset(name);
                                Utils.infoFormat("§aSuccessfully saved Slot Binding preset: {}.", name);
                            })))
                    .then("deletePreset", deletePreset -> deletePreset
                            .executes(() -> Utils.infoFormat("§7No Slot Binding preset name provided."))
                            .then("presetName", StringArgumentType.greedyString(), presetName -> presetName.executes(context -> {
                                String name = StringArgumentType.getString(context, "presetName");
                                Optional<JsonObject> preset = SlotBinding.findPresetByName(name);
                                if (preset.isPresent()) {
                                    SlotBinding.data.edit(object -> object.get("presets").getAsJsonArray().remove(preset.get()));
                                    Utils.infoFormat("§aSuccessfully deleted Slot Binding preset: {}.", name);
                                } else {
                                    Utils.info("§7Could not find the provided Slot Binding preset.");
                                }
                            })))),
            new ModCommand("Commands for managing the Block List feature.", CommandBuilder.literal("blockList")
                    .executes(() -> {
                    })
                    .then("add", add -> add
                            .executes(() -> {
                            })
                            .then("playerName", StringArgumentType.word(), playerName -> playerName
                                    .executes(context -> {
                                        String name = StringArgumentType.getString(context, "playerName");
                                        BlockList.addPlayer(name, "Unspecified");
                                    })
                                    .then("blockReason", StringArgumentType.greedyString(), blockReason -> blockReason.executes(context -> {
                                        String name = StringArgumentType.getString(context, "playerName");
                                        String reason = StringArgumentType.getString(context, "blockReason");
                                        BlockList.addPlayer(name, reason);
                                    }))))
                    .then("remove", remove -> remove
                            .executes(() -> {
                            })
                            .then("playerName", StringArgumentType.word(), playerName -> playerName.executes(context -> {
                                String name = StringArgumentType.getString(context, "playerName");
                                BlockList.removePlayer(name);
                            })))
                    .then("list", list -> list
                            .executes(() -> BlockList.printEntries(1))
                            .then("page", IntegerArgumentType.integer(1), pageNum -> pageNum.executes(context -> {
                                int page = IntegerArgumentType.getInteger(context, "page");
                                BlockList.printEntries(page);
                            })))
                    .then("find", find -> find
                            .executes(() -> {
                            })
                            .then("query", StringArgumentType.word(), q -> q.executes(context -> {
                                String query = StringArgumentType.getString(context, "query");
                                List<JsonObject> results = BlockList.searchPlayers(Utils.toLower(query));
                                if (!results.isEmpty()) {
                                    MutableComponent message = Component.literal(Utils.format("§aFound {} result(s) in Block List: §f", results.size()));
                                    for (int i = 0; i < results.size(); i++) {
                                        JsonObject result = results.get(i);
                                        if (i > 0) {
                                            message.append(", ");
                                        }
                                        message.append(BlockList.buildEntryLine(result, Component.literal(result.get("name").getAsString())));
                                    }
                                    Utils.infoRaw(message);
                                } else {
                                    Utils.infoFormat("§7Found 0 results in the Block List.");
                                }
                            })))
                    .then("import", cmd -> cmd
                            .executes(() -> BlockList.importFromClipboard("Unspecified"))
                            .then("defaultReason", StringArgumentType.greedyString(), defaultReason -> defaultReason.executes(context -> {
                                String reason = StringArgumentType.getString(context, "defaultReason");
                                BlockList.importFromClipboard(reason);
                            })))),
            new ModCommand("Commands for managing the Auto Requeue feature.", CommandBuilder.literal("autoRequeue")
                    .executes(() -> {
                    })
                    .then("pause", pause -> pause.executes(AutoRequeue::setPaused))
                    .then("unpause", unpause -> unpause.executes(() -> {
                        AutoRequeue.paused = false;
                        Utils.info("§aAuto Requeue unpaused.");
                    }))),
            new ModCommand("Commands for managing the Legacy Textures feature.", CommandBuilder.literal("legacyTextures")
                    .executes(() -> {
                    })
                    .then("whitelistItem", whitelistItem -> whitelistItem.executes(LegacyTextures::whitelistHeldItem))),
            new ModCommand("Toggles a specific feature by its key.", toggleCommandBuilder)
    };

    public static void init(CommandDispatcher<FabricClientCommandSource> dispatcher) {
        CommandBuilder helpArg = CommandBuilder.literal("help").executes(() -> {
            Utils.info("§7Printing command list...");
            for (ModCommand command : commands) {
                Utils.info("§l" + command.command + "§r§7: " + command.description);
            }
        });
        for (SkyblockData.InstanceType instanceType : instances) {
            queueCommandBuilder.then(instanceType.name, queue -> queue.executes(() -> {
                Utils.sendMessage("/joininstance " + instanceType.type);
            }));
        }
        List<Module> features = ClickGui.buildCategories().stream()
                .map(c -> c.features)
                .flatMap(Collection::stream)
                .toList()
                .stream()
                .sorted(Comparator.comparing(m -> m.label.plainText))
                .toList();
        for (Module feature : features) {
            Runnable sendFeedback = () -> {
                if (feature.feature.isActive()) {
                    Utils.infoRaw(Component.literal(feature.label.plainText + " enabled.").withStyle(ChatFormatting.GREEN));
                } else {
                    Utils.infoRaw(Component.literal(feature.label.plainText + " disabled.").withStyle(ChatFormatting.RED));
                }
            };
            toggleCommandBuilder.then(feature.feature.key, toggle -> toggle
                    .executes(() -> {
                        feature.feature.toggle();
                        sendFeedback.run();
                    })
                    .then("on", on -> on.executes(() -> {
                        feature.feature.setActive(true);
                        sendFeedback.run();
                    }))
                    .then("off", off -> off.executes(() -> {
                        feature.feature.setActive(false);
                        sendFeedback.run();
                    })));
        }
        CommandBuilder commandMain = CommandBuilder.literal("nofrills").executes(() -> Utils.setScreen(new ClickGui()));
        CommandBuilder commandShort = CommandBuilder.literal("nf").executes(() -> Utils.setScreen(new ClickGui()));
        commandMain.then(helpArg);
        commandShort.then(helpArg);
        for (ModCommand command : commands) {
            commandMain.then(command.builder);
            commandShort.then(command.builder);
        }
        dispatcher.register(commandMain.build());
        dispatcher.register(commandShort.build());
    }

    public static class ModCommand {
        public String command;
        public String description;
        public CommandBuilder builder;

        public ModCommand(String description, CommandBuilder builder) {
            this.command = builder.name();
            this.description = description;
            this.builder = builder;
        }
    }
}