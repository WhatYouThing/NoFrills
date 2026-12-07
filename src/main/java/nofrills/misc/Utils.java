package nofrills.misc;

import com.google.common.base.Splitter;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.google.common.collect.Sets;
import com.google.gson.*;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.minecraft.MinecraftProfileTextures;
import com.mojang.authlib.minecraft.SessionService;
import com.mojang.authlib.properties.Property;
import com.mojang.authlib.properties.PropertyMap;
import com.mojang.blaze3d.platform.InputConstants;
import io.wispforest.endec.format.gson.GsonDeserializer;
import io.wispforest.endec.format.gson.GsonSerializer;
import io.wispforest.owo.serialization.endec.MinecraftEndecs;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.chat.GuiMessageSource;
import net.minecraft.client.multiplayer.chat.GuiMessageTag;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.*;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.protocol.ping.ServerboundPingRequestPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.entity.LevelEntityGetterAdapter;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import nofrills.config.SettingSound;
import nofrills.config.SettingTitle;
import nofrills.features.misc.StreamerMode;
import nofrills.hud.HudManager;
import nofrills.mixin.AbstractContainerScreenAccessor;
import nofrills.mixin.BossHealthOverlayAccessor;
import nofrills.mixin.PlayerTabOverlayAccessor;
import org.apache.commons.io.IOUtils;
import org.apache.commons.lang3.tuple.Pair;
import org.intellij.lang.annotations.Language;
import org.intellij.lang.annotations.MagicConstant;
import org.jetbrains.annotations.NonNls;
import org.jspecify.annotations.NonNull;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.text.DateFormat;
import java.text.DecimalFormat;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static net.minecraft.locale.Language.DEFAULT_INSTANCE;
import static nofrills.Main.*;

public class Utils {
    public static final GuiMessageTag noFrillsIndicator = new GuiMessageTag(0x5ca0bf, null, Component.nullToEmpty("Message from NoFrills mod."), "NoFrills Mod");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Supplier<ModContainer> modContainer = () -> FabricLoader.getInstance().getModContainer(MOD_ID).orElseThrow();
    private static final Cache<String, Pattern> patternCache = CacheBuilder.newBuilder()
            .expireAfterAccess(Duration.ofHours(1))
            .maximumSize(1000L)
            .build();
    private static final HashSet<String> lootIslands = Sets.newHashSet(
            "Catacombs",
            "Kuudra",
            "Dungeon Hub",
            "Crimson Isle"
    );

    public static void showTitle(MutableComponent title, MutableComponent subtitle, int fadeInTicks, int stayTicks, int fadeOutTicks, boolean vanilla) {
        if (vanilla) {
            mc.gui.hud.setTitle(title);
            mc.gui.hud.setSubtitle(subtitle);
            mc.gui.hud.setTimes(fadeInTicks, stayTicks, fadeOutTicks);
        } else {
            HudManager.setCustomTitle(title, stayTicks);
        }
    }

    public static void showTitle(String title, String subtitle, int fadeInTicks, int stayTicks, int fadeOutTicks, boolean vanilla) {
        showTitle(ofUserFormatted(title), ofUserFormatted(subtitle), fadeInTicks, stayTicks, fadeOutTicks, vanilla);
    }

    public static void showTitle(MutableComponent title, MutableComponent subtitle, int fadeInTicks, int stayTicks, int fadeOutTicks) {
        showTitle(title, subtitle, fadeInTicks, stayTicks, fadeOutTicks, true);
    }

    public static void showTitle(String title, String subtitle, int fadeInTicks, int stayTicks, int fadeOutTicks) {
        showTitle(title, subtitle, fadeInTicks, stayTicks, fadeOutTicks, true);
    }

    public static void showTitle(SettingTitle setting) {
        showTitle(ofUserFormatted(setting.title().value()), Component.empty(), setting.fadeIn().value(), setting.stay().value(), setting.fadeOut().value(), setting.vanilla().value());
    }

    public static boolean isNearlyEqual(double a, double b, double eps) {
        return Math.abs(a - b) < eps;
    }

    public static boolean isNearlyEqual(double a, double b) {
        return isNearlyEqual(a, b, 1e-9);
    }

    public static boolean isNearlyEqual(float a, float b) {
        return isNearlyEqual(a, b, 1e-5);
    }

    /**
     * @return the number closest to the provided value.
     */
    public static double getClosest(double value, double a, double b) {
        double diffA = difference(value, a);
        double diffB = difference(value, b);
        if (diffA <= diffB) {
            return a;
        } else {
            return b;
        }
    }

    public static void playSound(SoundEvent event, float volume, float pitch) {
        mc.getSoundManager().play(SimpleSoundInstance.forUI(event, pitch, volume));
    }

    public static void playSound(Holder.Reference<SoundEvent> event, float volume, float pitch) {
        playSound(event.value(), volume, pitch);
    }

    public static void playSound(String event, float volume, float pitch) {
        if (event.isBlank()) return;
        playSound(SoundEvent.createVariableRangeEvent(Identifier.parse(event)), volume, pitch);
    }

    public static void playSound(SettingSound setting) {
        playSound(setting.sound().value(), setting.volume().valueFloat(), setting.pitch().valueFloat());
    }

    public static void sendMessage(String message) {
        if (mc.player != null && !message.trim().isEmpty()) {
            if (message.startsWith("/")) {
                mc.player.connection.sendCommand(message.substring(1));
            } else {
                mc.player.connection.sendChat(message);
            }
        }
    }

    public static void refillItem(String refill_query, int amount) {
        int total = 0;
        Inventory inv = mc.player.getInventory();
        String query = refill_query.replace("_", " ");
        for (int i = 0; i <= 35; i++) {
            ItemStack stack = inv.getItem(i);
            if (stack.isEmpty()) continue;
            String id = getSkyblockId(stack).replace("_", " ");
            String name = toPlain(stack.getHoverName());
            if (query.equalsIgnoreCase(id) || query.equalsIgnoreCase(name)) {
                total += stack.getCount();
            }
        }
        if (total < amount) {
            sendMessage(format("/gfs {} {}", refill_query, amount - total));
        }
    }

    public static MutableComponent getTag() {
        return Component.literal("[NoFrills] ").withColor(RenderColor.NF_BLUE.hex());
    }

    public static MutableComponent getShortTag() {
        return Component.literal("[NF] ").withColor(RenderColor.NF_BLUE.hex());
    }

    public static void info(String message) {
        infoRaw(Component.literal(message));
    }

    public static void infoButton(String message, String command) {
        ClickEvent click = new ClickEvent.RunCommand(command);
        infoRaw(Component.literal(message).setStyle(Style.EMPTY.withClickEvent(click)));
    }

    public static void infoLink(String message, String url) {
        ClickEvent click = new ClickEvent.OpenUrl(URI.create(url));
        infoRaw(Component.literal(message).setStyle(Style.EMPTY.withClickEvent(click)));
    }

    public static void infoRaw(MutableComponent message) {
        if (message.getStyle().getColor() == null) {
            message.withColor(0xffffff);
        }
        mc.execute(() -> mc.gui.hud.getChat().addMessage(getTag().append(message), null, GuiMessageSource.SYSTEM_CLIENT, noFrillsIndicator));
    }

    public static void infoFormat(String message, Object... values) {
        infoRaw(Component.literal(format(message, values)));
    }

    public static String getCoordsFormatted(String format) {
        BlockPos pos = mc.player.blockPosition();
        return format(format, pos.getX(), pos.getY(), pos.getZ());
    }

    public static boolean isInZone(String zone, boolean containsCheck) {
        if (containsCheck) {
            return SkyblockData.getLocation().contains(zone);
        }
        return SkyblockData.getLocation().startsWith(zone);
    }

    /**
     * Checks if the provided location matches with the current area on the tab list. For example, isInArea("Private Island") is true if "Area: Private Island" is on the tab list.
     */
    public static boolean isInArea(String area) {
        return SkyblockData.getArea().equals(area);
    }

    public static boolean isInDungeons() {
        return isInArea("Catacombs");
    }

    /**
     * Returns true if the current island has either loot chests or the Croesus NPC.
     */
    public static boolean isInLootArea() {
        return lootIslands.contains(SkyblockData.getArea());
    }

    public static boolean isInKuudra() {
        return isInArea("Kuudra");
    }

    public static boolean isInChateau() {
        return isInZone(Symbols.zoneRift + " Stillgore Château", false) || isInZone(Symbols.zoneRift + " Oubliette", false);
    }

    public static boolean isOnPrivateIsland() {
        return isInZone(Symbols.zone + " Your Island", false);
    }

    /**
     * Returns true if the player is on any of their garden plots, which doesn't count the barn.
     */
    public static boolean isOnGardenPlot() {
        return SkyblockData.getLines().stream().anyMatch(line -> line.contains("Plot -"));
    }

    /**
     * Returns true if the player is anywhere on their garden
     */
    public static boolean isInGarden() {
        return isInArea("Garden");
    }

    public static boolean isInHub() {
        return isInArea("Hub");
    }

    public static boolean isInGalatea() {
        return isInArea("Moonglade Marsh") || isInArea("Torrhus Canyon");
    }

    public static boolean isInstanceOver() {
        return SkyblockData.isInstanceOver();
    }

    public static boolean isInSkyblock() {
        return SkyblockData.isInSkyblock();
    }

    public static String getServerAddress() {
        ServerData info = mc.getCurrentServer();
        if (info != null) {
            return toLower(info.ip).trim();
        }
        return "";
    }

    public static boolean isOnHypixel() {
        String address = getServerAddress();
        return address.equals("hypixel.net") || address.endsWith(".hypixel.net");
    }

    public static boolean isOnAlphaNetwork() {
        return getServerAddress().equals("alpha.hypixel.net");
    }

    /**
     * Checks if a PlayerEntity is a real player, and not an enemy or NPC.
     */
    public static boolean isPlayer(Player entity) {
        return entity.getUUID().version() == 4;
    }

    /**
     * Check if the provided entity is a living entity (and in the case of player entities, if it isn't a real player).
     */
    public static boolean isMob(Entity entity) {
        if (entity instanceof Player player) {
            return !isPlayer(player) && player.isAlive();
        }
        return entity instanceof LivingEntity && entity.isAlive();
    }

    public static boolean isBaseHealth(LivingEntity entity, float health) {
        float current = entity.getHealth();
        float difference = current - health;
        return current >= health && (current % health == 0 || (current - difference) % health == 0);
    }

    /**
     * Returns the entity's bounding box at their interpolated position.
     */
    public static AABB getLerpedBox(Entity entity, float tickProgress) {
        return entity.getDimensions(Pose.STANDING).makeBoundingBox(entity.getPosition(tickProgress));
    }

    public static List<Entity> getEntities() {
        if (mc.level != null) {
            LevelEntityGetterAdapter<Entity> lookup = (LevelEntityGetterAdapter<Entity>) mc.level.entityStorage.getEntityGetter();
            return new ArrayList<>(lookup.visibleEntities.byId.values());
        }
        return new ArrayList<>();
    }

    public static List<Entity> getOtherEntities(Entity except, AABB box, Predicate<? super Entity> filter) {
        return getEntities().stream()
                .filter(e -> e != null && e != except && (filter == null || filter.test(e)) && e.getBoundingBox().intersects(box))
                .toList();
    }

    public static List<Entity> getOtherEntities(Entity from, double distX, double distY, double distZ, Predicate<? super Entity> filter) {
        return getOtherEntities(from, AABB.ofSize(from.position(), distX, distY, distZ), filter);
    }

    public static List<Entity> getOtherEntities(Entity from, double dist, Predicate<? super Entity> filter) {
        return getOtherEntities(from, AABB.ofSize(from.position(), dist, dist, dist), filter);
    }

    public static InputConstants.Key getInputKey(String name) {
        try {
            return InputConstants.getKey(name);
        } catch (Exception _) {
            return InputConstants.UNKNOWN;
        }
    }

    public static void sendPingPacket() {
        if (mc.getConnection() != null) {
            mc.getConnection().send(new ServerboundPingRequestPacket(Util.getMillis()));
        }
    }

    /**
     * Returns the armor that the entity is wearing.
     */
    public static List<ItemStack> getEntityArmor(LivingEntity entity) {
        if (entity != null) {
            return List.of(
                    entity.getItemBySlot(EquipmentSlot.HEAD),
                    entity.getItemBySlot(EquipmentSlot.CHEST),
                    entity.getItemBySlot(EquipmentSlot.LEGS),
                    entity.getItemBySlot(EquipmentSlot.FEET)
            );
        }
        return List.of();
    }

    public static ItemStack getEntityHelmet(LivingEntity entity) {
        if (entity != null) {
            return entity.getItemBySlot(EquipmentSlot.HEAD);
        }
        return ItemStack.EMPTY;
    }

    /**
     * Returns the custom data compound of the provided ItemStack, or else null.
     */
    public static CompoundTag getCustomData(ItemStack stack) {
        if (stack != null && !stack.isEmpty()) {
            CustomData data = stack.get(DataComponents.CUSTOM_DATA);
            if (data != null) {
                return data.tag;
            }
        }
        return null;
    }

    /**
     * Returns the Skyblock item ID from the provided NbtCompound, or else an empty string.
     */
    public static String getSkyblockId(CompoundTag customData) {
        if (customData != null && customData.contains("id")) {
            return customData.getString("id").orElse("");
        }
        return "";
    }

    /**
     * Returns the Skyblock item ID from the provided ItemStack, or else an empty string.
     */
    public static String getSkyblockId(ItemStack stack) {
        return getSkyblockId(getCustomData(stack));
    }

    /**
     * Tries to parse the Bazaar/Auction ID tied to the name of the item.
     */
    public static String getMarketId(Component text) {
        String name = toPlain(text);
        if (hasItemQuantity(name)) {
            name = name.substring(0, name.lastIndexOf(" ")).trim();
        }
        if (name.startsWith("Enchanted Book (") && name.endsWith(")")) {
            String enchant = name.substring(name.indexOf("(") + 1, name.indexOf(")"))
                    .replace("Hardened Vitality", "Hardened Mana")
                    .replace("Strong Vitality", "Strong Mana")
                    .replace("Vampiric Vitality", "Mana Vampire")
                    .replace("Vivacious Vitality", "Ferocious Mana");
            String enchantName = toID(enchant.substring(0, enchant.lastIndexOf(" ")));
            int enchantLevel = parseRoman(enchant.substring(enchant.lastIndexOf(" ") + 1));
            Optional<Style> style = getStyle(text, enchant::equals);
            if (style.isPresent() && hasColor(style.get(), ChatFormatting.LIGHT_PURPLE) && !enchantName.startsWith("ULTIMATE_")) {
                return format("ENCHANTMENT_ULTIMATE_{}_{}", enchantName, enchantLevel);
            }
            return format("ENCHANTMENT_{}_{}", enchantName, enchantLevel);
        }
        if (name.endsWith(" Essence")) {
            return format("ESSENCE_{}", toID(name.substring(0, name.lastIndexOf(" "))));
        }
        if (name.endsWith(" Dye")) {
            return format("DYE_{}", toID(name.substring(0, name.lastIndexOf(" "))));
        }
        if (name.startsWith("Master Skull - Tier ")) {
            return toID(name.replace(" - ", " "));
        }
        if (name.startsWith("[Lvl 1] ")) {
            String petName = name.substring(name.indexOf("]") + 2);
            Optional<Style> styleOptional = getStyle(text, petName::equals);
            String rarity = "COMMON";
            if (styleOptional.isPresent()) {
                Style style = styleOptional.get();
                if (hasColor(style, ChatFormatting.GOLD)) rarity = "LEGENDARY";
                if (hasColor(style, ChatFormatting.DARK_PURPLE)) rarity = "EPIC";
                if (hasColor(style, ChatFormatting.BLUE)) rarity = "RARE";
                if (hasColor(style, ChatFormatting.GREEN)) rarity = "UNCOMMON";
            }
            return format("{}_PET_{}", toID(petName), rarity);
        }
        if (name.endsWith(" Shard")) {
            return ShardData.getId(name);
        }
        return switch (name) {
            case "Shadow Warp" -> "SHADOW_WARP_SCROLL";
            case "Wither Shield" -> "WITHER_SHIELD_SCROLL";
            case "Implosion" -> "IMPLOSION_SCROLL";
            case "Giant's Sword" -> "GIANTS_SWORD";
            case "Warped Stone" -> "AOTE_STONE";
            case "Spirit Boots" -> "THORNS_BOOTS";
            case "Spirit Shortbow" -> "ITEM_SPIRIT_BOW";
            case "Spirit Stone" -> "SPIRIT_DECOY";
            case "Adaptive Blade" -> "STONE_BLADE";
            case "Wither Cloak Sword" -> "WITHER_CLOAK";
            case "Dungeon Disc" -> "DUNGEON_DISC_1";
            case "Clown Disc" -> "DUNGEON_DISC_2";
            case "Watcher Disc" -> "DUNGEON_DISC_3";
            case "Old Disc" -> "DUNGEON_DISC_4";
            case "Necron Disc" -> "DUNGEON_DISC_5";
            case "Shiny Wither Helmet" -> "WITHER_HELMET";
            case "Shiny Wither Chestplate" -> "WITHER_CHESTPLATE";
            case "Shiny Wither Leggings" -> "WITHER_LEGGINGS";
            case "Shiny Wither Boots" -> "WITHER_BOOTS";
            case "Shiny Necron's Handle" -> "NECRON_HANDLE";
            case "Dusty Travel Scroll to the Kuudra Skull" -> "NETHER_FORTRESS_BOSS_TRAVEL_SCROLL";
            case "Hellstorm Wand" -> "HELLSTORM_STAFF";
            default -> toID(name.replace(Symbols.dungeonStar, "").trim());
        };
    }

    /**
     * Returns the Bazaar/Auction ID tied to the item.
     */
    public static String getMarketId(ItemStack stack) {
        String shardId = ShardData.getId(stack);
        if (!shardId.isEmpty()) {
            return shardId;
        }
        CompoundTag data = getCustomData(stack);
        if (data == null) {
            return "";
        }
        String id = getSkyblockId(data);
        if (data.getIntOr("baseStatBoostPercentage", 0) == 50) {
            return format("{}_MAX_BOOST_TIER_{}", id, data.getIntOr("item_tier", 0));
        }
        switch (id) {
            case "PET" -> {
                String petInfo = data.getString("petInfo").orElse("");
                if (!petInfo.isEmpty()) {
                    JsonObject petData = JsonParser.parseString(petInfo).getAsJsonObject();
                    return format("{}_PET_{}", petData.get("type").getAsString(), petData.get("tier").getAsString());
                }
                return "UNKNOWN_PET";
            }
            case "RUNE", "UNIQUE_RUNE" -> {
                CompoundTag runeData = data.getCompound("runes").orElse(null);
                if (runeData != null && !runeData.keySet().isEmpty()) {
                    String runeId = (String) runeData.keySet().toArray()[0];
                    return format("{}_{}_RUNE", runeId, runeData.getInt(runeId).orElse(0));
                }
                return "EMPTY_RUNE";
            }
            case "ENCHANTED_BOOK" -> {
                CompoundTag enchantData = data.getCompound("enchantments").orElse(null);
                if (enchantData != null && enchantData.keySet().size() == 1) {
                    String enchantId = (String) enchantData.keySet().toArray()[0];
                    int enchantLevel = enchantData.getInt(enchantId).orElse(0);
                    return format("ENCHANTMENT_{}_{}", toUpper(enchantId), enchantLevel);
                }
                return "ENCHANTMENT_UNKNOWN";
            }
            case "POTION" -> {
                String potion = data.getString("potion").orElse("");
                if (!potion.isEmpty()) {
                    return format("{}_{}_POTION",
                            toUpper(potion),
                            data.getInt("potion_level").orElse(0)
                    );
                }
                return "UNKNOWN_POTION";
            }
        }
        return id;
    }

    public static Pattern pattern(@Language("RegExp") @NonNls @NonNull String regex, @MagicConstant(flagsFromClass = Pattern.class) int flags) {
        try {
            return patternCache.get(regex + flags, () -> Pattern.compile(regex, flags));
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public static Pattern pattern(@Language("RegExp") @NonNls @NonNull String regex) {
        return pattern(regex, 0);
    }

    public static boolean hasItemQuantity(String name) {
        return pattern(".* x[0-9]*").matcher(name).matches();
    }

    public static boolean isPaginatedMenu(String title, String match) {
        return pattern("(?:|\\([0-9]*/[0-9]*\\) )" + match).matcher(title).matches();
    }

    public static GameProfile getTextures(ItemStack stack) {
        ResolvableProfile profile = stack.getComponents().get(DataComponents.PROFILE);
        if (profile != null) {
            return profile.partialProfile();
        }
        return null;
    }

    public static Optional<String> getTexturePayload(GameProfile profile) {
        for (Property property : profile.properties().values()) {
            if (property.name().equals("textures")) {
                return Optional.of(property.value());
            }
        }
        return Optional.empty();
    }

    public static Optional<String> getTexturePayload(ItemStack stack) {
        GameProfile profile = getTextures(stack);
        if (profile != null) {
            return getTexturePayload(profile);
        }
        return Optional.empty();
    }

    public static boolean hasTexturePayload(ItemStack stack, int payloadHashCode) {
        GameProfile profile = getTextures(stack);
        if (profile != null) {
            Optional<String> payload = getTexturePayload(profile);
            return payload.isPresent() && payload.get().hashCode() == payloadHashCode;
        }
        return false;
    }

    public static boolean hasTexturePayload(ItemStack stack, String payload) {
        return hasTexturePayload(stack, payload.hashCode());
    }

    public static String getTextureUrl(GameProfile profile) {
        if (profile != null) {
            SessionService service = mc.services().sessionService();
            Property property = service.getPackedTextures(profile);
            MinecraftProfileTextures textures = service.unpackTextures(property);
            if (textures.skin() != null) {
                return textures.skin().getUrl();
            }
        }
        return "";
    }

    public static String getTextureUrl(ItemStack stack) {
        return getTextureUrl(getTextures(stack));
    }

    public static boolean isTextureEqual(GameProfile profile, String textureId) {
        String url = getTextureUrl(profile);
        if (url != null) {
            return url.endsWith("texture/" + textureId);
        }
        return false;
    }

    public static ResolvableProfile toResolvableProfile(String texturePayload) {
        Multimap<String, Property> properties = ImmutableMultimap.of("textures", new Property("textures", texturePayload));
        GameProfile gameProfile = new GameProfile(UUID.nameUUIDFromBytes(texturePayload.getBytes()), "", new PropertyMap(properties));
        return ResolvableProfile.createResolved(gameProfile);
    }

    public static ItemStack deserializeStack(JsonElement nbt) {
        try {
            return MinecraftEndecs.ITEM_STACK.decodeFully(GsonDeserializer::of, nbt);
        } catch (Exception _) {
            return ItemStack.EMPTY;
        }
    }

    public static JsonElement serializeStack(ItemStack stack) {
        try {
            return MinecraftEndecs.ITEM_STACK.encodeFully(GsonSerializer::of, stack);
        } catch (Exception _) {
            return new JsonObject();
        }
    }

    public static List<Component> getLoreText(ItemStack stack) {
        ItemLore lore = stack.getComponents().get(DataComponents.LORE);
        if (lore != null) {
            return lore.lines();
        }
        return new ArrayList<>();
    }

    /**
     * Returns every line of the stack's lore with no formatting, or else an empty list.
     */
    public static List<String> getLoreLines(ItemStack stack) {
        List<String> lines = new ArrayList<>();
        for (Component line : getLoreText(stack)) {
            lines.add(toPlain(line).trim());
        }
        return lines;
    }

    /**
     * Returns the right click ability line if found in the item's lore, or else an empty string.
     */
    public static String getRightClickAbility(ItemStack stack) {
        for (String line : getLoreLines(stack)) {
            if (line.contains("Ability: ") && line.endsWith("RIGHT CLICK")) {
                return line;
            }
        }
        return "";
    }

    public static boolean hasRightClickAbility(ItemStack stack) {
        return !getRightClickAbility(stack).isEmpty();
    }

    public static boolean hasEitherStat(ItemStack stack, String... stats) {
        List<String> lines = getLoreLines(stack);
        Iterator<String> iterator = Arrays.stream(stats).iterator();
        while (iterator.hasNext()) {
            String stat = iterator.next();
            for (String line : lines) {
                if (line.startsWith(stat + ":")) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Tries to find ground (any block that isn't air) below the specified BlockPos, and returns the BlockPos of that block if found. Otherwise, returns the same BlockPos.
     *
     * @param maxDistance The maximum downward Y distance the check will travel
     */
    public static BlockPos findGround(BlockPos pos, int maxDistance) {
        int dist = Math.clamp(maxDistance, 0, 256);
        for (int i = 0; i <= dist; i++) {
            BlockPos below = pos.below(i);
            if (!mc.level.getBlockState(below).isAir()) {
                return below;
            }
        }
        return pos;
    }

    /**
     * Makes the 1st letter of each word in the string uppercase.
     *
     * @param replaceUnderscores if true, automatically replace all underscores with spaces
     */
    public static String uppercaseFirst(String text, boolean replaceUnderscores) {
        return Arrays.stream(replaceUnderscores ? text.replace("_", " ").split("\\s") : text.split("\\s"))
                .map(word -> Character.toTitleCase(word.charAt(0)) + word.substring(1))
                .collect(Collectors.joining(" ")).trim();
    }

    public static void atomicWrite(Path path, String content) throws IOException {
        Path parent = path.getParent();
        String fileName = path.getFileName().toString();
        Path tempPath = parent.resolve(format("{}-Temp-{}.{}",
                fileName.substring(0, fileName.indexOf(".")),
                Util.getMillis(),
                fileName.substring(fileName.indexOf(".") + 1)
        ));
        if (!Files.exists(parent)) {
            Files.createDirectory(parent);
        }
        Files.writeString(tempPath, content);
        try {
            Files.move(tempPath, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException ignored) {
            Files.move(tempPath, path, StandardCopyOption.REPLACE_EXISTING);
        }
        Files.deleteIfExists(tempPath);
    }

    public static void atomicWrite(Path path, JsonObject content) throws IOException {
        atomicWrite(path, GSON.toJson(content));
    }

    public static JsonArray toJsonArray(List<String> list) {
        JsonArray array = new JsonArray();
        array.asList().addAll(list.stream().map(JsonPrimitive::new).toList());
        return array;
    }

    public static ModContainer getModContainer() {
        return modContainer.get();
    }

    public static String getModVersion() {
        return getModContainer().getMetadata().getVersion().getFriendlyString();
    }

    private static int getVersionNumber(String version) {
        String[] numbers = version.split("\\.");
        if (numbers.length >= 3) {
            return parseInt(numbers[0]).orElse(0) * 1000 + parseInt(numbers[1]).orElse(0) * 100 + parseInt(numbers[2]).orElse(0);
        }
        return 0;
    }

    public static void checkUpdate(boolean notifyIfMatch) {
        Thread.startVirtualThread(() -> {
            try {
                String version = modContainer.get().getMetadata().getVersion().getFriendlyString();
                InputStream connection = URI.create("https://raw.githubusercontent.com/WhatYouThing/NoFrills/refs/heads/main/gradle.properties").toURL().openStream();
                for (String line : IOUtils.toString(connection, StandardCharsets.UTF_8).split("\n")) {
                    if (line.startsWith("mod_version=")) {
                        String newest = line.replace("mod_version=", "");
                        if (getVersionNumber(newest) > getVersionNumber(version)) {
                            infoLink(format("§a§lNew version available! §aClick here to open the Modrinth releases page. §7Current: {}, Newest: {}", version, newest), "https://modrinth.com/mod/nofrills/versions");
                            return;
                        }
                    }
                }
                if (notifyIfMatch) {
                    info("§aNoFrills is up to date.");
                }
            } catch (IOException exception) {
                info("§cAn error occurred while checking for an update. Additional information can be found in the log.");
                LOGGER.error("NoFrills update check failed.", exception);
            }
        });
    }

    public static HashSet<String> getElectionPerks() {
        HashSet<String> perks = new HashSet<>(NoFrillsAPI.electionPerks);
        if (SkyblockData.getPerkpocalypsePerks().areActive()) {
            perks.addAll(SkyblockData.getPerkpocalypsePerks().perks);
        }
        return perks;
    }

    /**
     * Checks if our player entity is currently within an area, made from 2 sets of coordinates.
     */
    public static boolean isInZone(double x1, double y1, double z1, double x2, double y2, double z2) {
        AABB area = new AABB(x1, y1, z1, x2, y2, z2);
        return area.contains(mc.player.position());
    }

    /**
     * Used for Entity mixins to check if the mixin is being applied to our own player entity.
     * <p>
     * <code>
     * if (isSelf(this)) {
     * do stuff...
     * }
     * </code>
     */
    public static boolean isSelf(Object entity) {
        return entity == mc.player;
    }

    public static float horizontalDistance(Vec3 from, Vec3 to) {
        float x = (float) (from.x() - to.x());
        float z = (float) (from.z() - to.z());
        return Mth.sqrt(x * x + z * z);
    }

    public static float horizontalDistance(Entity from, Entity to) {
        return horizontalDistance(from.position(), to.position());
    }

    /**
     * Modified version of Minecraft's raycast function, which considers every block hit as a 1x1 cube, matching how Hypixel performs their raycast for the Ether Transmission ability.
     */
    public static HitResult raycastFullBlock(Entity entity, double maxDistance, float tickDelta) {
        Vec3 height = entity.getPosition(tickDelta).add(0, entity.getEyeHeight(), 0);
        Vec3 camPos = entity.getEyePosition(tickDelta);
        Vec3 rot = entity.getViewVector(tickDelta);
        Vec3 pos = new Vec3(camPos.x(), height.y(), camPos.z());
        Vec3 end = pos.add(rot.x * maxDistance, rot.y * maxDistance, rot.z * maxDistance);
        EtherwarpRaycastContext context = new EtherwarpRaycastContext(pos, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.ANY, entity);
        return entity.level().clip(context);
    }

    /**
     * Tries to find the entity that the provided Armor Stand belongs to based on entity ID.
     */
    public static Entity getNameTagOwner(Entity armorStand, List<Entity> otherEntities) {
        return otherEntities.stream()
                .filter(e -> !(e instanceof ArmorStand))
                .min(Comparator.comparingInt(e -> Utils.difference(e.getId(), armorStand.getId())))
                .orElse(null);
    }

    public static List<String> getTabListLines() {
        return SkyblockData.getTabListLines();
    }

    /**
     * Returns every line of text from the tab list footer, otherwise an empty list.
     */
    public static List<String> getFooterLines() {
        List<String> list = new ArrayList<>();
        Component footer = ((PlayerTabOverlayAccessor) mc.gui.hud.getTabList()).getFooter();
        if (footer != null) {
            String[] lines = footer.getString().split("\n");
            for (String line : lines) {
                String l = line.trim();
                if (!l.isEmpty()) {
                    list.add(l);
                }
            }
        }
        return list;
    }

    public static List<LerpingBossEvent> getBossBars() {
        return ((BossHealthOverlayAccessor) mc.gui.hud.getBossOverlay()).getEvents().values().stream().toList();
    }

    /**
     * Returns every slot that is part of the container screen handler, excluding the player inventory slots.
     *
     * @param inverse if true, returns the slots that are part of the player inventory instead of the container itself.
     */
    public static List<Slot> getContainerSlots(ChestMenu handler, boolean inverse) {
        if (inverse) {
            return handler.slots.stream().filter(slot -> slot.index >= handler.getRowCount() * 9).toList();
        }
        return handler.slots.stream().filter(slot -> slot.index < handler.getRowCount() * 9).toList();
    }

    public static List<Slot> getContainerSlots(ChestMenu handler) {
        return getContainerSlots(handler, false);
    }

    public static List<Slot> getContainerSlots(AbstractContainerMenu handler, boolean inverse) {
        if (handler instanceof ChestMenu containerHandler) {
            return getContainerSlots(containerHandler, inverse);
        }
        return List.of();
    }

    public static List<Slot> getContainerSlots(AbstractContainerMenu handler) {
        return getContainerSlots(handler, false);
    }

    public static ItemStack getHeldItem() {
        return mc.player != null ? mc.player.getMainHandItem() : ItemStack.EMPTY;
    }

    public static String getPlayerName(boolean ignoreNick) {
        if (ignoreNick) return mc.getUser().getName();
        String nick = StreamerMode.currentNick.value().trim();
        return !nick.isBlank() ? nick : mc.getUser().getName();
    }

    public static String getPlayerName() {
        return getPlayerName(false);
    }

    public static Slot getFocusedSlot() {
        return mc.gui.screen() instanceof AbstractContainerScreen<?> container ? ((AbstractContainerScreenAccessor) container).getHoveredSlot() : null;
    }

    private static int romanToInt(Character roman) {
        return switch (Character.toUpperCase(roman)) {
            case 'I' -> 1;
            case 'V' -> 5;
            case 'X' -> 10;
            case 'L' -> 50;
            case 'C' -> 100;
            case 'D' -> 500;
            case 'M' -> 1000;
            default -> 0;
        };
    }

    /**
     * Converts a roman numeral to an integer. Returns 0 if the numeral couldn't be parsed.
     */
    public static int parseRoman(String roman) {
        int result = 0;
        for (int i = 0; i < roman.length(); i++) {
            int number = romanToInt(roman.charAt(i));
            if (number == 0) {
                return 0;
            }
            if (i != roman.length() - 1) {
                int nextNumber = romanToInt(roman.charAt(i + 1));
                if (number < nextNumber) {
                    result -= number;
                } else {
                    result += number;
                }
            } else {
                result += number;
            }
        }
        return result;
    }

    /**
     * Parses a unit of time from a time duration string.
     * <p>
     * <code>parseTimeUnit("4d 2h 6m 9s", "h") == 2</code>
     */
    public static int parseTimeUnit(String time, String unit) {
        int index = time.indexOf(unit);
        if (index != -1) {
            return parseInt(time.substring(Math.max(0, time.lastIndexOf(" ", index)), index).trim()).orElse(0);
        }
        return 0;
    }

    public static Calendar parseTime(String time) {
        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.DAY_OF_MONTH, parseTimeUnit(time, "d"));
        calendar.add(Calendar.HOUR, parseTimeUnit(time, "h"));
        calendar.add(Calendar.MINUTE, parseTimeUnit(time, "m"));
        calendar.add(Calendar.SECOND, parseTimeUnit(time, "s"));
        return calendar;
    }

    public static String toLower(String string) {
        return string.toLowerCase(Locale.ROOT);
    }

    public static String toUpper(String string) {
        return string.toUpperCase(Locale.ROOT);
    }

    public static String toID(String string) {
        return toUpper(string.replace("'s", "").replace(" ", "_"));
    }

    public static String toPlain(String string) {
        return pattern("(?i)§[0-9A-Z]").matcher(string).replaceAll("");
    }

    public static <T extends Enum<?>> T toEnumConstant(String value, T[] constants, T fallback) {
        for (T constant : constants) {
            if (constant.name().equals(value)) {
                return constant;
            }
        }
        return fallback;
    }

    /**
     * Gets the string out of a Text object and removes any formatting codes.
     */
    public static String toPlain(Component text) {
        if (text != null) {
            if (text.getContents() instanceof TranslatableContents translatable) {
                return DEFAULT_INSTANCE.getOrDefault(translatable.getKey());
            }
            return toPlain(text.getString());
        }
        return "";
    }

    public static String toPlain(FormattedCharSequence ordered) {
        StringBuilder builder = new StringBuilder();
        ordered.accept((_, _, codePoint) -> {
            builder.appendCodePoint(codePoint);
            return true;
        });
        return toPlain(builder.toString());
    }

    public static String toPlain(List<FormattedCharSequence> list) {
        StringBuilder builder = new StringBuilder();
        for (FormattedCharSequence ordered : list) {
            builder.append(toPlain(ordered));
        }
        return builder.toString();
    }

    public static String toAscii(String string) {
        return string.chars().filter(c -> c <= 127).mapToObj(c -> String.valueOf((char) c)).collect(Collectors.joining());
    }

    public static MutableComponent toMutable(Component text) {
        if (text instanceof MutableComponent mutable) {
            return mutable;
        }
        return text.copy();
    }

    public static MutableComponent ofUserFormatted(String text) {
        return Component.literal(pattern("&").matcher(text).replaceAll(Symbols.format));
    }

    public static Optional<Style> getStyle(Component text, Predicate<String> predicate) {
        return text.visit((textStyle, textString) -> {
            if (predicate.test(textString)) {
                return Optional.of(textStyle);
            }
            return Optional.empty();
        }, Style.EMPTY);
    }

    public static List<Pair<Style, String>> getStyles(FormattedCharSequence text) {
        List<Pair<Style, String>> list = new ArrayList<>();
        AtomicReference<StringBuilder> currentBuilder = new AtomicReference<>(new StringBuilder());
        AtomicReference<Style> currentStyle = new AtomicReference<>();
        text.accept((_, style, codePoint) -> {
            if (currentStyle.get() == null) {
                currentStyle.set(style);
            }
            if (currentStyle.get() != style) {
                list.add(Pair.of(currentStyle.get(), currentBuilder.get().toString()));
                currentBuilder.set(new StringBuilder());
                currentStyle.set(style);
            }
            currentBuilder.get().appendCodePoint(codePoint);
            return true;
        });
        if (!currentBuilder.get().isEmpty()) {
            list.add(Pair.of(currentStyle.get(), currentBuilder.get().toString()));
        }
        return list;
    }

    public static boolean hasColor(Style style, ChatFormatting color) {
        TextColor textColor = TextColor.fromLegacyFormat(color);
        return textColor != null && hasColor(style, textColor.getValue());
    }

    public static boolean hasColor(Style style, int hex) {
        return style != null && style.getColor() != null && style.getColor().getValue() == hex;
    }

    public static Optional<Integer> parseInt(String value) {
        try {
            return Optional.of(Integer.parseInt(value));
        } catch (NumberFormatException ignored) {
            return Optional.empty();
        }
    }

    public static Optional<Integer> parseHex(String value) {
        try {
            return Optional.of((int) Long.parseLong(value.replace("0x", ""), 16));
        } catch (NumberFormatException ignored) {
            return Optional.empty();
        }
    }

    public static Optional<Double> parseDouble(String value) {
        try {
            return Optional.of(Double.parseDouble(value));
        } catch (NumberFormatException ignored) {
            return Optional.empty();
        }
    }

    public static Optional<Long> parseLong(String value) {
        try {
            return Optional.of(Long.parseLong(value));
        } catch (NumberFormatException ignored) {
            return Optional.empty();
        }
    }

    public static String parseDate(Calendar calendar) {
        return format("{} {}",
                calendar.getDisplayName(Calendar.DAY_OF_WEEK, Calendar.LONG, Locale.getDefault()),
                DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT, Locale.getDefault()).format(calendar.getTime())
        );
    }

    public static String parseDate(long timestamp) {
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(timestamp);
        return parseDate(calendar);
    }

    public static int difference(int first, int second) {
        return Math.abs(Math.abs(first) - Math.abs(second));
    }

    public static float difference(float first, float second) {
        return Math.abs(Math.abs(first) - Math.abs(second));
    }

    public static double difference(double first, double second) {
        return Math.abs(Math.abs(first) - Math.abs(second));
    }

    public static double roundDecimal(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_EVEN).doubleValue();
    }

    /**
     * Formats the string by replacing each set of curly brackets "{}" with one of the values in order, similarly to Rust's format macro.
     */
    public static String format(String string, Object... values) {
        StringBuilder builder = new StringBuilder();
        int index = 0;
        for (String section : Splitter.on("{}").split(string)) {
            builder.append(section);
            if (index < values.length) {
                builder.append(values[index]);
            }
            index++;
        }
        return builder.toString();
    }

    public static MutableComponent formatText(String string, Object... values) {
        MutableComponent text = Component.empty();
        int index = 0;
        for (String section : Splitter.on("{}").split(string)) {
            text.append(section);
            if (index < values.length) {
                Object value = values[index];
                if (value instanceof Component component) {
                    text.append(component);
                } else {
                    text.append(Component.literal(value.toString()));
                }
            }
            index++;
        }
        return text;
    }

    public static String formatDecimal(double number) {
        return formatDecimal(number, 2);
    }

    public static String formatDecimal(float number) {
        return formatDecimal(number, 2);
    }

    public static String formatDecimal(double number, int spaces) {
        return new DecimalFormat("0." + "0".repeat(spaces)).format(number);
    }

    public static String formatDecimal(float number, int spaces) {
        return formatDecimal((double) number, spaces);
    }

    public static String formatSeparator(long number) {
        return new Formatter().format(Locale.ENGLISH, "%,d", number).toString();
    }

    public static String formatSeparator(int number) {
        return formatSeparator((long) number);
    }

    public static String formatSeparator(double number) {
        return new Formatter().format(Locale.ENGLISH, "%,.1f", number).toString();
    }

    public static String formatSeparator(float number) {
        return formatSeparator((double) number);
    }

    public static long getMeasuringTime() {
        return Util.getMillis();
    }

    public static long getTimestamp() {
        return Instant.now().toEpochMilli();
    }

    public static String ticksToTime(long ticks) {
        if (ticks < 20) {
            return "0s";
        }
        StringBuilder builder = new StringBuilder();
        long current = ticks;
        String[] units = new String[]{"d", "h", "m", "s"};
        int[] durations = new int[]{1728000, 72000, 1200, 20};
        for (int i = 0; i < units.length; i++) {
            int amount = 0;
            while (current >= durations[i]) {
                amount++;
                current -= durations[i];
            }
            if (amount > 0) {
                builder.append(amount).append(units[i]);
            }
        }
        return builder.toString();
    }

    public static String millisecondsToTime(long ms) {
        return ticksToTime(ms / 50);
    }

    public static RenderColor getPercentageColor(double percentage, boolean greenToRed) {
        float value = (float) Math.clamp(percentage, 0.0, 1.0);
        if (greenToRed) {
            return RenderColor.WHITE.scaled(2.0f - value * 2.0f, value * 2.0f, 0.0f);
        }
        return RenderColor.WHITE.scaled(value * 2.0f, 2.0f - value * 2.0f, 0.0f);
    }

    public static RenderColor getPercentageColor(float percentage, boolean greenToRed) {
        return getPercentageColor((double) percentage, greenToRed);
    }

    public static RenderColor getPercentageColor(double percentage) {
        return getPercentageColor(percentage, false);
    }

    public static RenderColor getPercentageColor(float percentage) {
        return getPercentageColor((double) percentage, false);
    }

    public static void setScreen(Screen screen) {
        mc.execute(() -> mc.gui.setScreen(screen));
    }

    public static void click(int containerId, int slotId, int button, ContainerInput containerInput) {
        if (mc.gameMode != null && mc.player != null) {
            mc.gameMode.handleContainerInput(containerId, slotId, button, containerInput, mc.player);
        }
    }

    public static void leftClick(int containerId, int slotId) {
        click(containerId, slotId, 0, ContainerInput.PICKUP);
    }

    public static void middleClick(int containerId, int slotId) {
        click(containerId, slotId, 2, ContainerInput.CLONE);
    }

    public static void rightClick(int containerId, int slotId) {
        click(containerId, slotId, 1, ContainerInput.PICKUP);
    }

    public static class Symbols {
        public static String zone = "\uE067";
        public static String zoneRift = "\uE020";
        public static String star = "✯";
        public static String heart = "❤";
        public static String dungeonStar = "✪";
        public static String format = "§";
        public static String vampLow = "҉";
        public static String bingo = "Ⓑ";
        public static String aquatic = "\uE072";
        public static String magmatic = "\uE07D";
        public static String critter = "\uE087";
        public static String twilightPoison = "ᛤ";
        public static String starredItem = "\uE068";
        public static String treasureCatch = "\uE025";
    }
}
