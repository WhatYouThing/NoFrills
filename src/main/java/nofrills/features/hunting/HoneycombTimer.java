package nofrills.features.hunting;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import nofrills.config.*;
import nofrills.events.*;
import nofrills.events.EventListener;
import nofrills.misc.*;

import java.time.Instant;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static nofrills.Main.mc;

@EventListener
public class HoneycombTimer {
    public static final Feature instance = new Feature("honeycombTimer");

    public static final SettingColor color = new SettingColor(RenderColor.fromFormat(ChatFormatting.GREEN).withAlpha(0.33f), "color", instance);
    public static final SettingDouble scale = new SettingDouble(0.5, "scale", instance);
    public static final SettingBool playSound = new SettingBool(false, "playSound", instance);
    public static final SettingSound sound = new SettingSound(SoundEvents.NOTE_BLOCK_PLING, 1.0, 1.0, "sound", instance);
    public static final SettingBool glow = new SettingBool(false, "glow", instance);
    public static final SettingColor glowColor = new SettingColor(RenderColor.fromFormat(ChatFormatting.YELLOW), "glowColor", instance);

    private static final DataFile data = Config.getDataFile("HoneycombTimer.json");
    private static final Pattern spawnPattern = Pattern.compile("HONEY TREE! (?:A |An |)(?<name>.*) has appeared .*!");
    private static final EntityCache mobCache = new EntityCache();
    private static final ConcurrentHashSet<String> nameCache = new ConcurrentHashSet<>();
    private static final AtomicReference<List<Honeycomb>> activeHoneycombs = new AtomicReference<>(new ArrayList<>());

    private static BlockPos getHoneycombPos(JsonElement element) {
        JsonObject honeycomb = element.getAsJsonObject();
        return new BlockPos(honeycomb.get("x").getAsInt(), honeycomb.get("y").getAsInt(), honeycomb.get("z").getAsInt());
    }

    private static boolean isHoneyMob(String name) {
        return (name.contains(Symbols.CRITTER.get()) || name.contains(Symbols.HEART.get())) && nameCache.stream().anyMatch(name::contains);
    }

    @EventHandler
    private static void onNamed(EntityNamedEvent event) {
        if (instance.isActive() && Utils.isInGalatea()) {
            if (glow.value() && isHoneyMob(event.namePlain)) {
                List<Entity> otherEntities = Utils.getOtherEntities(event.entity, 1.0, 6.0, 1.0, Utils::isNormalOrSkullMob);
                Entity closest = !otherEntities.isEmpty() ? otherEntities.getFirst() : null;
                if (closest != null) {
                    mobCache.add(closest);
                }
            } else if (event.namePlain.startsWith(Symbols.CRITTER + " Critter in: ")) {
                if (!data.get().has("waypoints")) {
                    data.get().add("waypoints", new JsonArray());
                }
                JsonArray waypoints = data.get().get("waypoints").getAsJsonArray();
                BlockPos ground = Utils.findGround(BlockPos.containing(event.entity.position()), 6);
                String timeString = event.namePlain.substring(event.namePlain.indexOf(":") + 2);
                if (timeString.equals("1s")) {
                    return;
                }
                Calendar time = Utils.parseTime(timeString);
                Optional<JsonElement> element = waypoints.asList().stream().filter(e -> getHoneycombPos(e).equals(ground)).findFirst();
                if (element.isPresent()) {
                    JsonObject object = element.get().getAsJsonObject();
                    object.addProperty("timestamp", time.getTimeInMillis());
                } else {
                    JsonObject object = new JsonObject();
                    object.addProperty("timestamp", time.getTimeInMillis());
                    object.addProperty("area", SkyblockData.getArea());
                    object.addProperty("x", ground.getX());
                    object.addProperty("y", ground.getY());
                    object.addProperty("z", ground.getZ());
                    object.addProperty("done", false);
                    waypoints.add(object);
                }
            }
        }
    }

    @EventHandler
    private static void onTick(WorldTickEvent event) {
        if (instance.isActive() && mc.player != null && Utils.isInSkyblock() && data.get().has("waypoints")) {
            List<JsonElement> waypoints = data.get().get("waypoints").getAsJsonArray().asList();
            Set<String> areas = waypoints.stream().map(e -> e.getAsJsonObject().get("area").getAsString()).collect(Collectors.toSet());
            List<Honeycomb> list = new ArrayList<>();
            long now = Instant.now().toEpochMilli();
            for (String area : areas) {
                List<JsonElement> areaWaypoints = waypoints.stream().filter(e -> e.getAsJsonObject().get("area").getAsString().equals(area)).toList();
                for (int i = 0; i < areaWaypoints.size(); i++) {
                    JsonObject waypoint = areaWaypoints.get(i).getAsJsonObject();
                    long timestamp = waypoint.get("timestamp").getAsLong();
                    if (timestamp <= now && !waypoint.get("done").getAsBoolean()) {
                        Utils.infoRaw(Component.literal(Utils.format("Honeycomb #{} on island {} is now ready.", i + 1, area))
                                .withStyle(ChatFormatting.GREEN)
                        );
                        if (playSound.value()) {
                            sound.play();
                        }
                        waypoint.addProperty("done", true);
                    }
                    if (area.equals(SkyblockData.getArea())) {
                        list.add(new Honeycomb(getHoneycombPos(waypoint), timestamp, area));
                    }
                }
            }
            activeHoneycombs.set(list);
        }
    }

    @EventHandler
    private static void onMsg(ChatMsgEvent event) {
        if (instance.isActive() && mc.player != null && Utils.isInGalatea()) {
            Matcher matcher = spawnPattern.matcher(event.msg());
            if (!matcher.matches()) return;
            String name = matcher.group("name");
            if (name != null) {
                nameCache.add(Utils.hasItemQuantity(name) ? name.substring(0, name.lastIndexOf("x")).trim() : name);
            }
            List<JsonElement> waypoints = data.get().get("waypoints").getAsJsonArray().asList();
            waypoints.stream()
                    .filter(w -> w.getAsJsonObject().get("done").getAsBoolean())
                    .min(Comparator.comparingDouble(w -> Vec3.atCenterOf(getHoneycombPos(w)).distanceTo(mc.player.position())))
                    .ifPresent(waypoints::remove);
        }
    }

    @EventHandler
    private static void onRender(WorldRenderEvent event) {
        if (instance.isActive()) {
            List<Honeycomb> honeycombs = activeHoneycombs.get();
            if (honeycombs.isEmpty()) return;
            long timestamp = Instant.now().toEpochMilli();
            for (Honeycomb honeycomb : honeycombs) {
                long timeLeft = honeycomb.timestamp() - timestamp;
                String time = timeLeft <= 0 ? "Ready" : Utils.millisecondsToTime(timeLeft);
                MutableComponent text = Component.literal("#" + (honeycombs.indexOf(honeycomb) + 1) + ": " + time)
                        .withColor(Utils.getPercentageColor(timeLeft / 3600000.0).hex());
                event.drawBeam(Vec3.atCenterOf(honeycomb.pos()).add(0.0, 0.5, 0.0), 256, true, color.value());
                event.drawDistanceScaledText(Vec3.atCenterOf(honeycomb.pos()), text, scale.valueFloat() * 0.1f, true, RenderColor.WHITE);
            }
        }
    }

    @EventHandler
    private static void onGlow(EntitySubmitGlowEvent event) {
        if (instance.isActive() && mobCache.has(event.entity)) {
            event.setColor(glowColor.value());
        }
    }

    @EventHandler
    private static void onJoin(ServerJoinEvent event) {
        activeHoneycombs.set(new ArrayList<>());
    }

    public record Honeycomb(BlockPos pos, long timestamp, String area) {
    }
}
