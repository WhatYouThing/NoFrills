package nofrills.features.farming;

import com.google.common.util.concurrent.AtomicDouble;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import nofrills.config.Feature;
import nofrills.config.SettingColor;
import nofrills.config.SettingInt;
import nofrills.events.*;
import nofrills.misc.ConcurrentHashSet;
import nofrills.misc.RenderColor;
import nofrills.misc.Symbols;
import nofrills.misc.Utils;
import org.apache.commons.lang3.tuple.Pair;

import java.util.Comparator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static nofrills.Main.mc;

@EventListener
public class PhantomleafSolver {
    public static final Feature instance = new Feature("phantomleafSolver");

    public static final SettingColor colorCorrect = new SettingColor(RenderColor.fromFormat(ChatFormatting.GREEN).withAlpha(0.5f), "colorCorrect", instance);
    public static final SettingInt correctThreshold = new SettingInt(2, "correctThreshold", instance);
    public static final SettingColor colorSoundMatch = new SettingColor(RenderColor.fromFormat(ChatFormatting.AQUA).withAlpha(0.5f), "colorSoundMatch", instance);
    public static final SettingColor colorUncertain = new SettingColor(RenderColor.fromFormat(ChatFormatting.YELLOW).withAlpha(0.5f), "colorUncertain", instance);
    public static final SettingColor colorRadius = new SettingColor(RenderColor.fromFormat(ChatFormatting.YELLOW), "colorRadius", instance);

    private static final AtomicReference<AABB> planterArea = new AtomicReference<>(null);
    private static final AtomicDouble lastDistance = new AtomicDouble();
    private static final AtomicReference<Vec3> lastPosition = new AtomicReference<>(null);
    private static final ConcurrentHashMap<BlockPos, AtomicInteger> candidateScores = new ConcurrentHashMap<>();
    private static final ConcurrentHashSet<BlockPos> bestCandidates = new ConcurrentHashSet<>();
    private static BlockPos fallbackSolution;
    private static float highestVolume = 0.0f;
    private static int ticks = 0;

    private static boolean isSolverActive() {
        return ticks > 0;
    }

    private static void processCandidates(float volume, Vec3 soundPos) {
        AABB area = planterArea.get();
        double calculated = (1.0 - volume) * 30.0;
        BlockPos.betweenClosedStream(area)
                .filter(pos -> area.contains(Vec3.atCenterOf(pos)))
                .map(pos -> Pair.of(pos.immutable(), Math.abs(soundPos.distanceTo(Vec3.atCenterOf(pos)) - calculated)))
                .sorted(Comparator.comparingDouble(Pair::getValue))
                .map(Pair::getKey)
                .findFirst()
                .ifPresent(pos -> candidateScores.computeIfAbsent(pos, _ -> new AtomicInteger(0)).incrementAndGet());
        bestCandidates.clear();
        int bestScore = correctThreshold.value();
        for (Map.Entry<BlockPos, AtomicInteger> entry : candidateScores.entrySet()) {
            int score = entry.getValue().get();
            if (score > bestScore) {
                bestScore = score;
                bestCandidates.clear();
                bestCandidates.add(entry.getKey());
            } else if (score == bestScore) {
                bestCandidates.add(entry.getKey());
            }
        }
        lastDistance.set(calculated);
        lastPosition.set(soundPos);
    }

    private static void cleanUp() {
        fallbackSolution = null;
        highestVolume = 0.0f;
        candidateScores.clear();
        bestCandidates.clear();
        planterArea.set(null);
        lastDistance.set(0.0);
        lastPosition.set(null);
        ticks = 0;
    }

    @EventHandler
    private static void onSound(PlaySoundEvent event) {
        if (instance.isActive() && event.isSound(SoundEvents.NOTE_BLOCK_BASEDRUM) && isSolverActive() && mc.player != null && Utils.isInGarden()) {
            if (planterArea.get() == null) {
                PlotBorders.getCurrentPlot().ifPresent(plot -> {
                    AABB box = AABB.encapsulatingFullBlocks(plot.center.offset(4, 8, 4), plot.center.offset(-5, 8, -5));
                    planterArea.set(box);
                });
            }
            if (event.volume() >= 0.99 && event.volume() > highestVolume) {
                fallbackSolution = new BlockPos((int) Math.floor(event.pos.x), 74, (int) Math.floor(event.pos.z));
                highestVolume = event.volume();
            }
            if (event.pitch() > 0.6 && event.pitch() < 0.62) {
                processCandidates(event.volume(), event.pos);
            }
        }
    }

    @EventHandler
    private static void onRender(WorldRenderEvent event) {
        if (instance.isActive() && isSolverActive() && mc.player != null && Utils.isInGarden()) {
            if (fallbackSolution != null) {
                event.drawFilledWithBeam(AABB.encapsulatingFullBlocks(fallbackSolution, fallbackSolution), 32, true, colorSoundMatch.value());
            } else if (!bestCandidates.isEmpty()) {
                RenderColor color = bestCandidates.size() == 1 ? colorCorrect.value() : colorUncertain.value();
                for (BlockPos pos : bestCandidates) {
                    event.drawFilledWithBeam(AABB.encapsulatingFullBlocks(pos, pos), 32, true, color);
                }
            }
            Vec3 lastPos = lastPosition.get();
            if (lastPos != null) {
                event.drawCircle(new Vec3(lastPos.x, 74, lastPos.z), lastDistance.get(), true, colorRadius.value());
            }
        }
    }

    @EventHandler
    private static void onServerTick(ServerTickEvent event) {
        if (instance.isActive() && ticks > 0) {
            if (--ticks == 0) {
                cleanUp();
            }
        }
    }

    @EventHandler
    private static void onPacket(ReceivePacketEvent event) {
        if (instance.isActive() && event.packet instanceof ClientboundSetSubtitleTextPacket(Component text)) {
            if (!Utils.isInGarden()) return;
            String subtitle = Utils.toPlain(text).trim();
            if (subtitle.startsWith("(") && subtitle.contains(Symbols.HEART.toString()) && subtitle.endsWith(")")) {
                ticks = 40;
            }
        }
    }

    @EventHandler
    private static void onMessage(ChatMsgEvent event) {
        if (instance.isActive() && event.messagePlain.equals("[CROP] Phantomleaf: Poof! Try and find me!") && Utils.isInGarden()) {
            Utils.infoRaw(Component.literal("Move around to solve the position of the Phantomleaf.").withStyle(ChatFormatting.GREEN));
        }
    }

    @EventHandler
    private static void onJoin(ServerJoinEvent event) {
        cleanUp();
    }
}
