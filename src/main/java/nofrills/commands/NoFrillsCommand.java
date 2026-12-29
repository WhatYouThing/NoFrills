package nofrills.commands;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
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

import static com.mojang.brigadier.Command.SINGLE_SUCCESS;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal;
import static nofrills.Main.mc;
import static nofrills.misc.SkyblockData.instances;

public class NoFrillsCommand {
    private static final LiteralArgumentBuilder<FabricClientCommandSource> queueCommandBuilder = literal("queue").executes(context -> SINGLE_SUCCESS);
    private static final LiteralArgumentBuilder<FabricClientCommandSource> toggleCommandBuilder = literal("toggle").executes(context -> SINGLE_SUCCESS);

    public static final ModCommand[] commands = {
            new ModCommand("settings", "Opens the settings GUI.", literal("settings").executes(context -> {
                Utils.setScreen(new ClickGui());
                return SINGLE_SUCCESS;
            }).then(literal("load").executes(context -> {
                Config.load();
                Utils.info("§aLoaded latest settings from the configuration file.");
                return SINGLE_SUCCESS;
            })).then(literal("save").executes(context -> {
                Config.save();
                Utils.info("§aSaved your current settings to the configuration file.");
                return SINGLE_SUCCESS;
            }))),
            new ModCommand("partyCommands", "Allows you to manage the player whitelist and blacklist for the Party Commands feature.", literal("partyCommands").executes(context -> {
                Utils.info("§f§lWhitelist and blacklist§7: You can manage either list with the §f\"/nf partyCommands whitelist/blacklist\" §7command. Whitelisted players always have their commands processed automatically (unless disabled), and blacklisted players always have their commands rejected.\n\n§f§lHow each command mode works§7:\n- Automatic: Automatically process the command.\n- Manual: Adds a button in chat which must be clicked to process the command.\n- Ignore: Rejects the command from any non-whitelisted players.\n- Disabled: The command is fully disabled.");
                return SINGLE_SUCCESS;
            }).then(literal("whitelist").executes(context -> {
                Utils.info("§7List of options: add, remove, get, clear");
                return SINGLE_SUCCESS;
            }).then(literal("add").executes(context -> {
                Utils.info("§7You must provide the name of the player that you want to add.");
                return SINGLE_SUCCESS;
            }).then(argument("playerName", StringArgumentType.string()).executes(context -> {
                String name = Utils.toLower(StringArgumentType.getString(context, "playerName"));
                if (PartyCommands.isOnList(name, "whitelist")) {
                    Utils.infoFormat("§7{} is already in the party whitelist.", name);
                } else if (PartyCommands.isOnList(name, "blacklist")) {
                    Utils.infoFormat("§7{} is already in the party blacklist.", name);
                } else {
                    PartyCommands.addToList(name, "whitelist");
                    Utils.infoFormat("§aAdded {} to the party commands whitelist.", name);
                }
                return SINGLE_SUCCESS;
            }))).then(literal("remove").executes(context -> {
                Utils.info("§7You must provide the name of the player that you want to remove.");
                return SINGLE_SUCCESS;
            }).then(argument("playerName", StringArgumentType.string()).executes(context -> {
                String name = Utils.toLower(StringArgumentType.getString(context, "playerName"));
                if (!PartyCommands.isOnList(name, "whitelist")) {
                    Utils.infoFormat("§7{} is not in the party whitelist.", name);
                } else if (PartyCommands.isOnList(name, "blacklist")) {
                    Utils.infoFormat("§7{} is already in the party blacklist.", name);
                } else {
                    PartyCommands.removeFromList(name, "whitelist");
                    Utils.infoFormat("§aRemoved {} to the party commands whitelist.", name);
                }
                return SINGLE_SUCCESS;
            }))).then(literal("get").executes(context -> {
                if (PartyCommands.isListEmpty("whitelist")) {
                    Utils.info("§7Your party whitelist is currently empty.");
                } else {
                    StringBuilder players = new StringBuilder();
                    for (JsonElement player : PartyCommands.lists.value().get("whitelist").getAsJsonArray()) {
                        players.append(player.getAsString()).append(" ");
                    }
                    Utils.infoFormat("§aList of all whitelisted players: §7{}", players.toString().trim().replace(" ", ", "));
                }
                return SINGLE_SUCCESS;
            })).then(literal("clear").executes(context -> {
                if (PartyCommands.isListEmpty("whitelist")) {
                    Utils.info("§7Your party whitelist is currently empty.");
                } else {
                    PartyCommands.lists.value().add("whitelist", new JsonArray());
                    Utils.info("§aSuccessfully cleared the party commands whitelist.");
                }
                return SINGLE_SUCCESS;
            }))).then(literal("blacklist").executes(context -> {
                Utils.info("§7List of options: add, remove, get, clear");
                return SINGLE_SUCCESS;
            }).then(literal("add").executes(context -> {
                Utils.info("§7You must provide the name of the player that you want to add.");
                return SINGLE_SUCCESS;
            }).then(argument("playerName", StringArgumentType.string()).executes(context -> {
                String name = Utils.toLower(StringArgumentType.getString(context, "playerName"));
                if (PartyCommands.isOnList(name, "blacklist")) {
                    Utils.infoFormat("§7{} is already in the party blacklist.", name);
                } else if (PartyCommands.isOnList(name, "whitelist")) {
                    Utils.infoFormat("§7{} is already in the party whitelist.", name);
                } else {
                    PartyCommands.addToList(name, "blacklist");
                    Utils.infoFormat("§aSuccessfully added {} to the party commands blacklist.", name);
                }
                return SINGLE_SUCCESS;
            }))).then(literal("remove").executes(context -> {
                Utils.info("§7You must provide the name of the player that you want to remove.");
                return SINGLE_SUCCESS;
            }).then(argument("playerName", StringArgumentType.string()).executes(context -> {
                String name = Utils.toLower(StringArgumentType.getString(context, "playerName"));
                if (!PartyCommands.isOnList(name, "blacklist")) {
                    Utils.infoFormat("§7{} is not in the party blacklist.", name);
                } else if (PartyCommands.isOnList(name, "whitelist")) {
                    Utils.infoFormat("§7{} is in the party whitelist, not blacklist.", name);
                } else {
                    PartyCommands.removeFromList(name, "blacklist");
                    Utils.infoFormat("§aSuccessfully removed {} from the party commands blacklist.", name);
                }
                return SINGLE_SUCCESS;
            }))).then(literal("get").executes(context -> {
                if (PartyCommands.isListEmpty("blacklist")) {
                    Utils.info("§7Your party blacklist is currently empty.");
                } else {
                    StringBuilder players = new StringBuilder();
                    for (JsonElement player : PartyCommands.lists.value().get("blacklist").getAsJsonArray()) {
                        players.append(player.getAsString()).append(" ");
                    }
                    Utils.infoFormat("§aList of all blacklisted players: §7{}", players.toString().trim().replace(" ", ", "));
                }
                return SINGLE_SUCCESS;
            })).then(literal("clear").executes(context -> {
                if (PartyCommands.isListEmpty("blacklist")) {
                    Utils.info("§7Your party blacklist is currently empty.");
                } else {
                    PartyCommands.lists.value().add("blacklist", new JsonArray());
                    Utils.info("§aSuccessfully cleared the party commands blacklist.");
                }
                return SINGLE_SUCCESS;
            })))),
            new ModCommand("checkUpdate", "Manually checks if a new release version of the mod is available.", literal("checkUpdate").executes(context -> {
                Utils.info("§7Checking for updates...");
                Utils.checkUpdate(true);
                return SINGLE_SUCCESS;
            })),
            new ModCommand("sendCoords", "Easily send your coordinates in the chat, with the option to choose the format. Uses Patcher format by default.", literal("sendCoords").executes(context -> {
                Utils.sendMessage(Utils.getCoordsFormatted("x: {}, y: {}, z: {}"));
                return SINGLE_SUCCESS;
            }).then(literal("patcher").executes(context -> {
                Utils.sendMessage(Utils.getCoordsFormatted("x: {}, y: {}, z: {}"));
                return SINGLE_SUCCESS;
            })).then(literal("simple").executes(context -> {
                Utils.sendMessage(Utils.getCoordsFormatted("{} {} {}"));
                return SINGLE_SUCCESS;
            })).then(literal("location").executes(context -> {
                Utils.sendMessage(Utils.format("{} [ {} ]", Utils.getCoordsFormatted("x: {}, y: {}, z: {}"), SkyblockData.getLocation()));
                return SINGLE_SUCCESS;
            }))),
            new ModCommand("copyCoords", "Alternative to the sendCoords command, which copies your coordinates to your clipboard instead of sending them in the chat.", literal("copyCoords").executes(context -> {
                mc.keyboardHandler.setClipboard(Utils.getCoordsFormatted("x: {}, y: {}, z: {}"));
                return SINGLE_SUCCESS;
            }).then(literal("patcher").executes(context -> {
                mc.keyboardHandler.setClipboard(Utils.getCoordsFormatted("x: {}, y: {}, z: {}"));
                return SINGLE_SUCCESS;
            })).then(literal("simple").executes(context -> {
                mc.keyboardHandler.setClipboard(Utils.getCoordsFormatted("{} {} {}"));
                return SINGLE_SUCCESS;
            })).then(literal("location").executes(context -> {
                mc.keyboardHandler.setClipboard(Utils.format("{} [ {} ]", Utils.getCoordsFormatted("x: {}, y: {}, z: {}"), SkyblockData.getLocation()));
                return SINGLE_SUCCESS;
            }))),
            new ModCommand("queue", "Command that lets you queue for any Dungeon floor/Kuudra tier.", queueCommandBuilder),
            new ModCommand("getPearls", "Refills your Ender Pearls (up to 16) directly from your sacks.", literal("getPearls").executes(context -> {
                Utils.refillItem("ENDER_PEARL", 16);
                return SINGLE_SUCCESS;
            })),
            new ModCommand("getSuperboom", "Refills your Superboom TNTs (up to 64) directly from your sacks.", literal("getSuperboom").executes(context -> {
                Utils.refillItem("SUPERBOOM_TNT", 64);
                return SINGLE_SUCCESS;
            })),
            new ModCommand("getLeaps", "Refills your Spirit Leaps (up to 16) directly from your sacks.", literal("getLeaps").executes(context -> {
                Utils.refillItem("SPIRIT_LEAP", 16);
                return SINGLE_SUCCESS;
            })),
            new ModCommand("getDraft", "Refills your Architect's First Drafts (up to 1) directly from your sacks.", literal("getDraft").executes(context -> {
                Utils.refillItem("ARCHITECT_FIRST_DRAFT", 1);
                return SINGLE_SUCCESS;
            })),
            new ModCommand("getToxic", "Refills your Toxic Arrow Poison (up to 32) directly from your sacks.", literal("getToxic").executes(context -> {
                Utils.refillItem("TOXIC_ARROW_POISON", 32);
                return SINGLE_SUCCESS;
            })),
            new ModCommand("getTwilight", "Refills your Twilight Arrow Poison (up to 16) directly from your sacks.", literal("getTwilight").executes(context -> {
                Utils.refillItem("TWILIGHT_ARROW_POISON", 16);
                return SINGLE_SUCCESS;
            })),
            new ModCommand("refill", "Refills a specific item up to the specific amount from your sacks.", literal("refill").executes(context -> {
                return SINGLE_SUCCESS;
            }).then(argument("query", StringArgumentType.greedyString()).executes(context -> {
                String args = StringArgumentType.getString(context, "query");
                int index = args.lastIndexOf(" ");
                Optional<Integer> amount = index != -1 ? Utils.parseInt(args.substring(index).trim()) : Optional.empty();
                String query = amount.isPresent() ? args.substring(0, index) : args;
                Utils.refillItem(query, amount.orElse(64));
                return SINGLE_SUCCESS;
            }))),
            new ModCommand("ping", "Checks your current ping.", literal("ping").executes(context -> {
                Utils.info("§7Pinging...");
                SkyblockData.showPing();
                return SINGLE_SUCCESS;
            })),
            new ModCommand("hudEditor", "Opens the NoFrills hud editor.", literal("hudEditor").executes(context -> {
                Utils.setScreen(new HudEditorScreen());
                return SINGLE_SUCCESS;
            })),
            new ModCommand("debug", "Random commands for logging, debugging, or testing.", literal("debug").executes(context -> {
                return SINGLE_SUCCESS;
            }).then(literal("dumpHeadTextures").executes(context -> {
                DebugStuff.dumpHeadTextures();
                return SINGLE_SUCCESS;
            })).then(literal("dumpPlayerTextures").executes(context -> {
                DebugStuff.dumpPlayerTextures();
                return SINGLE_SUCCESS;
            })).then(literal("dumpTabList").executes(context -> {
                DebugStuff.dumpTabList();
                return SINGLE_SUCCESS;
            })).then(literal("dumpNameTags").executes(context -> {
                DebugStuff.dumpNameTags();
                return SINGLE_SUCCESS;
            })).then(literal("dumpTabListFooter").executes(context -> {
                DebugStuff.dumpTabListFooter();
                return SINGLE_SUCCESS;
            })).then(literal("dumpBossBarLabel").executes(context -> {
                DebugStuff.dumpBossBarLabel();
                return SINGLE_SUCCESS;
            })).then(literal("toggleLogSounds").executes(context -> {
                DebugStuff.toggleLogSounds();
                return SINGLE_SUCCESS;
            })).then(literal("toggleLogNametags").executes(context -> {
                DebugStuff.toggleLogNametags();
                return SINGLE_SUCCESS;
            })).then(literal("toggleLogParticles").executes(context -> {
                DebugStuff.toggleLogParticles();
                return SINGLE_SUCCESS;
            })).then(literal("toggleLogEntityUpdates").executes(context -> {
                DebugStuff.toggleLogEntityUpdates();
                return SINGLE_SUCCESS;
            })).then(literal("dumpScoreboard").executes(context -> {
                DebugStuff.dumpScoreboard();
                return SINGLE_SUCCESS;
            })).then(literal("dumpHeldItem").executes(context -> {
                DebugStuff.dumpHeldItem();
                return SINGLE_SUCCESS;
            })).then(literal("printVersion").executes(context -> {
                Utils.infoFormat("mc: {}, mod: {}", SharedConstants.getCurrentVersion().name(), Utils.getModContainer().getMetadata().getVersion().getFriendlyString());
                return SINGLE_SUCCESS;
            })).then(literal("toggleShowSlotIds").executes(context -> {
                DebugStuff.toggleShowSlotIds();
                return SINGLE_SUCCESS;
            }))),
            new ModCommand("shardTracker", "Commands for managing the Shard Tracker feature.", literal("shardTracker").executes(context -> {
                Utils.info("§f§lImporting shards§7: Click \"Copy Tree\" on the SkyShards calculator, choose the NoFrills format in the pop-up, and click the Import Shard List button on the Shard Tracker settings screen.\n\n§f§lTracking shards§7: Make sure to enable the Shard Tracker feature, and the Shard Tracker element in the NoFrills HUD editor. When enabled, the feature will track the obtained quantity of each shard that you are tracking.");
                return SINGLE_SUCCESS;
            }).then(literal("import").executes(context -> {
                ShardTracker.importTreeData();
                return SINGLE_SUCCESS;
            })).then(literal("clear").executes(context -> {
                ShardTracker.data.value().add("shards", new JsonArray());
                Utils.info("§aTracked shard list cleared successfully.");
                return SINGLE_SUCCESS;
            })).then(literal("settings").executes(context -> {
                Utils.setScreen(ShardTracker.buildSettings());
                return SINGLE_SUCCESS;
            }))),
            new ModCommand("slotBinding", "Commands for managing the Slot Binding feature.", literal("slotBinding").executes(context -> {
                return SINGLE_SUCCESS;
            }).then(literal("loadPreset").executes(context -> {
                Utils.infoFormat("§7No Slot Binding preset name provided.");
                return SINGLE_SUCCESS;
            }).then(argument("presetName", StringArgumentType.greedyString()).executes(context -> {
                String name = StringArgumentType.getString(context, "presetName");
                Optional<JsonObject> preset = SlotBinding.findPresetByName(name);
                if (preset.isPresent()) {
                    SlotBinding.loadPreset(preset.get());
                    Utils.infoFormat("§aSuccessfully loaded Slot Binding preset: {}.", name);
                    return SINGLE_SUCCESS;
                }
                Utils.info("§7Could not find the provided Slot Binding preset.");
                return SINGLE_SUCCESS;
            }))).then(literal("savePreset").executes(context -> {
                SlotBinding.savePreset("New preset");
                Utils.infoFormat("§aSuccessfully saved Slot Binding preset: New preset.");
                return SINGLE_SUCCESS;
            }).then(argument("presetName", StringArgumentType.greedyString()).executes(context -> {
                String name = StringArgumentType.getString(context, "presetName");
                SlotBinding.savePreset(name);
                Utils.infoFormat("§aSuccessfully saved Slot Binding preset: {}.", name);
                return SINGLE_SUCCESS;
            }))).then(literal("deletePreset").executes(context -> {
                Utils.infoFormat("§7No Slot Binding preset name provided.");
                return SINGLE_SUCCESS;
            }).then(argument("presetName", StringArgumentType.greedyString()).executes(context -> {
                String name = StringArgumentType.getString(context, "presetName");
                Optional<JsonObject> preset = SlotBinding.findPresetByName(name);
                if (preset.isPresent()) {
                    SlotBinding.data.edit(object -> object.get("presets").getAsJsonArray().remove(preset.get()));
                    Utils.infoFormat("§aSuccessfully deleted Slot Binding preset: {}.", name);
                    return SINGLE_SUCCESS;
                }
                Utils.info("§7Could not find the provided Slot Binding preset.");
                return SINGLE_SUCCESS;
            })))),
            new ModCommand("blockList", "Commands for managing the Block List feature.", literal("blockList").executes(context -> {
                return SINGLE_SUCCESS;
            }).then(literal("add").executes(context -> {
                return SINGLE_SUCCESS;
            }).then(argument("playerName", StringArgumentType.word()).executes(context -> {
                String name = StringArgumentType.getString(context, "playerName");
                BlockList.addPlayer(name, "Unspecified");
                return SINGLE_SUCCESS;
            }).then(argument("blockReason", StringArgumentType.greedyString()).executes(context -> {
                String name = StringArgumentType.getString(context, "playerName");
                String reason = StringArgumentType.getString(context, "blockReason");
                BlockList.addPlayer(name, reason);
                return SINGLE_SUCCESS;
            })))).then(literal("remove").executes(context -> {
                return SINGLE_SUCCESS;
            }).then(argument("playerName", StringArgumentType.word()).executes(context -> {
                String name = StringArgumentType.getString(context, "playerName");
                BlockList.removePlayer(name);
                return SINGLE_SUCCESS;
            }))).then(literal("list").executes(context -> {
                BlockList.printEntries(1);
                return SINGLE_SUCCESS;
            }).then(argument("page", IntegerArgumentType.integer(1)).executes(context -> {
                int page = IntegerArgumentType.getInteger(context, "page");
                BlockList.printEntries(page);
                return SINGLE_SUCCESS;
            }))).then(literal("find").executes(context -> {
                return SINGLE_SUCCESS;
            }).then(argument("query", StringArgumentType.word()).executes(context -> {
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
                return SINGLE_SUCCESS;
            }))).then(literal("import").executes(context -> {
                BlockList.importFromClipboard("Unspecified");
                return SINGLE_SUCCESS;
            }).then(argument("defaultReason", StringArgumentType.greedyString()).executes(context -> {
                String reason = StringArgumentType.getString(context, "defaultReason");
                BlockList.importFromClipboard(reason);
                return SINGLE_SUCCESS;
            })))),
            new ModCommand("autoRequeue", "Commands for managing the Auto Requeue feature.", literal("autoRequeue").executes(context -> {
                return SINGLE_SUCCESS;
            }).then(literal("pause").executes(context -> {
                AutoRequeue.setPaused();
                return SINGLE_SUCCESS;
            })).then(literal("unpause").executes(context -> {
                AutoRequeue.paused = false;
                Utils.info("§aAuto Requeue unpaused.");
                return SINGLE_SUCCESS;
            }))),
            new ModCommand("legacyTextures", "Commands for managing the Legacy Textures feature.", literal("legacyTextures").executes(context -> {
                return SINGLE_SUCCESS;
            }).then(literal("whitelistItem").executes(context -> {
                LegacyTextures.whitelistHeldItem();
                return SINGLE_SUCCESS;
            }))),
            new ModCommand("toggle", "Toggles a specific feature by its key.", toggleCommandBuilder)
    };

    public static void init(CommandDispatcher<FabricClientCommandSource> dispatcher) {
        LiteralArgumentBuilder<FabricClientCommandSource> helpArg = literal("help").executes(context -> {
            Utils.info("§7Printing command list...");
            for (ModCommand command : commands) {
                Utils.info("§l" + command.command + "§r§7: " + command.description);
            }
            return SINGLE_SUCCESS;
        });
        for (SkyblockData.InstanceType instanceType : instances) {
            queueCommandBuilder.then(literal(instanceType.name).executes(context -> {
                Utils.sendMessage("/joininstance " + instanceType.type);
                return SINGLE_SUCCESS;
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
            toggleCommandBuilder.then(literal(feature.feature.key).executes(_ -> {
                feature.feature.toggle();
                sendFeedback.run();
                return SINGLE_SUCCESS;
            }).then(literal("on").executes(_ -> {
                feature.feature.setActive(true);
                sendFeedback.run();
                return SINGLE_SUCCESS;
            })).then(literal("off").executes(_ -> {
                feature.feature.setActive(false);
                sendFeedback.run();
                return SINGLE_SUCCESS;
            })));
        }
        LiteralArgumentBuilder<FabricClientCommandSource> commandMain = literal("nofrills").executes(context -> {
            Utils.setScreen(new ClickGui());
            return SINGLE_SUCCESS;
        });
        LiteralArgumentBuilder<FabricClientCommandSource> commandShort = literal("nf").executes(context -> {
            Utils.setScreen(new ClickGui());
            return SINGLE_SUCCESS;
        });
        commandMain.then(helpArg);
        commandShort.then(helpArg);
        for (ModCommand command : commands) {
            commandMain.then(command.builder);
            commandShort.then(command.builder);
        }
        dispatcher.register(commandMain);
        dispatcher.register(commandShort);
    }

    public static class ModCommand {
        public String command;
        public String description;
        public LiteralArgumentBuilder<FabricClientCommandSource> builder;

        public ModCommand(String command, String description, LiteralArgumentBuilder<FabricClientCommandSource> builder) {
            this.command = command;
            this.description = description;
            this.builder = builder;
        }
    }
}
