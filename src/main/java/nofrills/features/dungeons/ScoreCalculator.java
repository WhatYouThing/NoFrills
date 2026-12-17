package nofrills.features.dungeons;

import meteordevelopment.orbit.EventHandler;
import nofrills.config.*;
import nofrills.events.*;
import nofrills.misc.*;

import java.time.Instant;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static nofrills.Main.mc;

@EventListener
public class ScoreCalculator {
    public static final Feature instance = new Feature("scoreCalculator", APIFlags.UseElectionAPI);

    public static final SettingEnum<PaulState> paulState = new SettingEnum<>(PaulState.Auto, PaulState.class, "paulState", instance);
    public static final SettingBool sendMsg270 = new SettingBool(false, "sendMsg270", instance);
    public static final SettingString msg270 = new SettingString("/pc 270", "msg270", instance);
    public static final SettingBool showTitle270 = new SettingBool(false, "showTitle270", instance);
    public static final SettingTitle title270 = new SettingTitle("&c&l270", 0, 30, 10, true, "title270", instance);
    public static final SettingSound sound270 = new SettingSound("entity.experience_orb.pickup", 1.0, 0.0, "sound270", instance);
    public static final SettingBool sendMsg300 = new SettingBool(false, "sendMsg300", instance);
    public static final SettingString msg300 = new SettingString("/pc 300", "msg300", instance);
    public static final SettingBool showTitle300 = new SettingBool(false, "showTitle300", instance);
    public static final SettingTitle title300 = new SettingTitle("&c&l300", 0, 30, 10, true, "title300", instance);
    public static final SettingSound sound300 = new SettingSound("entity.experience_orb.pickup", 1.0, 0.0, "sound300", instance);

    private static final List<String> scoreKeywords = List.of(
            "kill",
            "dead",
            "score",
            "bonus"
    );
    private static final ConcurrentHashSet<String> batKills = new ConcurrentHashSet<>();
    private static final Pattern clearedPattern = Pattern.compile("Cleared: (?<value>[0-9]*)% \\([0-9]*\\)");
    private static final Pattern secretsFoundPattern = Pattern.compile("Secrets Found: (?<value>[0-9]*(\\.[0-9]*)?)%");
    private static final Pattern completedRoomsPattern = Pattern.compile("Completed Rooms: (?<value>[0-9]*)");
    private static final Pattern timePattern = Pattern.compile("Time: (?<value>.*)");
    private static final Pattern teamDeathsPattern = Pattern.compile("Team Deaths: (?<value>[0-9]*)");
    private static final Pattern cryptsPattern = Pattern.compile("Crypts: (?<value>[0-9]*)");
    private static final Pattern puzzlePattern = Pattern.compile(".*: \\[(?<value>.*)](?:| \\(.*\\))");
    public static boolean mimic = false;
    private static boolean bloodDone = false;
    private static boolean prince = false;
    private static boolean sent270 = false;
    private static boolean sent300 = false;

    private static int floored(double value) {
        return (int) Math.floor(value);
    }

    private static void processAlert(SettingBool send, SettingString msg, SettingBool doTitle, SettingTitle title, SettingSound sound) {
        if (send.value()) {
            Utils.sendMessage(msg.value());
        }
        if (doTitle.value()) {
            Utils.showTitle(title);
            Utils.playSound(sound.sound().value(), sound.volume().valueFloat(), sound.pitch().valueFloat());
        }
    }

    private static boolean isEZPZ() {
        return switch (paulState.value()) {
            case Auto -> Utils.getElectionPerks().contains("EZPZ");
            case Active -> true;
            case Inactive -> false;
        };
    }

    private static double getClearedPercent() {
        return SkyblockData.getLines().stream()
                .map(clearedPattern::matcher)
                .filter(Matcher::matches)
                .findFirst()
                .map(m -> Utils.parseDouble(m.group("value")).orElse(0.0) * 0.01)
                .orElse(0.0);
    }

    private static double getSecretsFound() {
        return SkyblockData.getTabListLines().stream()
                .map(secretsFoundPattern::matcher)
                .filter(Matcher::matches)
                .findFirst()
                .map(m -> Utils.parseDouble(m.group("value")).orElse(0.0) * 0.01)
                .orElse(0.0);
    }

    private static int getClearedRooms() {
        return SkyblockData.getTabListLines().stream()
                .map(completedRoomsPattern::matcher)
                .filter(Matcher::matches)
                .findFirst()
                .map(m -> Utils.parseInt(m.group("value")).orElse(0))
                .orElse(0);
    }

    private static int getSecondsElapsed() {
        return Math.toIntExact(SkyblockData.getTabListLines().stream()
                .map(timePattern::matcher)
                .filter(Matcher::matches)
                .findFirst()
                .map(m -> Utils.parseTime(m.group("value")).toInstant().getEpochSecond() - Instant.now().getEpochSecond())
                .orElse(0L)
        );
    }

    private static int getTotalClearedRooms() {
        int rooms = getClearedRooms();
        if (!bloodDone) rooms += 1;
        if (!DungeonUtil.isInBossRoom()) rooms += 1;
        return rooms;
    }

    private static double getSecretsNeeded() {
        return switch (DungeonUtil.getCurrentFloor()) {
            case "F1" -> 0.3;
            case "F2" -> 0.4;
            case "F3" -> 0.5;
            case "F4" -> 0.6;
            case "F5" -> 0.7;
            case "F6" -> 0.85;
            default -> 1.0;
        };
    }

    private static int getTimeLimit() {
        return switch (DungeonUtil.getCurrentFloor()) {
            case "F1", "F2", "F3", "F5", "M6" -> 600;
            case "F4", "F6" -> 720;
            case "F7", "M7" -> 840;
            case "M1", "M2", "M3", "M4", "M5" -> 480;
            default -> 0;
        };
    }

    private static int getTotalRooms() {
        return (int) Math.round(getClearedRooms() / getClearedPercent());
    }

    private static int getDeathPenalty() {
        return SkyblockData.getTabListLines().stream()
                .map(teamDeathsPattern::matcher)
                .filter(Matcher::matches)
                .findFirst() // need to assume spirit pet on 1st death, api key application got declined a month after applying
                .map(m -> Math.max(0, Utils.parseInt(m.group("value")).orElse(0) * 2 - 1))
                .orElse(0);
    }

    private static int getPuzzlePenalty() {
        return 10 * Math.toIntExact(SkyblockData.getTabListLines().stream()
                .map(puzzlePattern::matcher)
                .filter(m -> m.matches() && !m.group("value").equals(Symbols.CHECKMARK.get()))
                .count()
        );
    }

    private static int getSkillScore(double clearedRooms, double totalRooms) {
        return 20 + Math.clamp(Math.min(floored(80.0 * clearedRooms / totalRooms), 80) - getPuzzlePenalty() - getDeathPenalty(), 0, 80);
    }

    private static int getExploreScore(double clearedRooms, double totalRooms, double secretsFound, double secretsNeeded) {
        return Math.clamp(Math.min(floored(60.0 * clearedRooms / totalRooms), 60) + Math.min(floored(40.0 * secretsFound / secretsNeeded), 40), 0, 100);
    }

    private static int getSpeedScore() { // calculations from Skytils, probably works
        int overtime = getSecondsElapsed() + 480 - getTimeLimit();
        if (overtime < 492) return 100;
        if (overtime < 600) return floored(140 - overtime / 12.0);
        if (overtime < 840) return floored(115 - overtime / 24.0);
        if (overtime < 1140) return floored(108 - overtime / 30.0);
        if (overtime < 3570) return floored(98.5 - overtime / 40.0);
        return 0;
    }

    private static int getBonusScore() {
        int bonus = 0;
        if (mimic) bonus += 2;
        if (prince) bonus += 1;
        if (isEZPZ()) bonus += 10;
        bonus += batKills.size();
        bonus += SkyblockData.getTabListLines().stream()
                .map(cryptsPattern::matcher)
                .filter(Matcher::matches)
                .findFirst()
                .map(m -> Math.clamp(Utils.parseInt(m.group("value")).orElse(0), 0, 5))
                .orElse(0);
        return bonus;
    }

    public static int getScore() {
        if (getClearedPercent() == 0.0) return 0;
        int totalRooms = getTotalRooms();
        int clearedRooms = getTotalClearedRooms();
        double secretsFound = getSecretsFound();
        double secretsNeeded = getSecretsNeeded();
        return getSkillScore(clearedRooms, totalRooms)
                + getExploreScore(clearedRooms, totalRooms, secretsFound, secretsNeeded)
                + getSpeedScore()
                + getBonusScore();
    }

    @EventHandler
    private static void onTick(WorldTickEvent event) {
        if (instance.isActive() && Utils.isInDungeons() && DungeonUtil.isDungeonStarted()) {
            int score = getScore();
            if (score >= 300 && !sent300) {
                processAlert(sendMsg300, msg300, showTitle300, title300, sound300);
                sent300 = true;
                sent270 = true;
            }
            if (score >= 270 && !sent270) {
                processAlert(sendMsg270, msg270, showTitle270, title270, sound270);
                sent270 = true;
            }
        }
    }

    @EventHandler
    private static void onMsg(ChatMsgEvent event) {
        if (instance.isActive() && Utils.isInDungeons()) {
            if (event.msg().equals("[BOSS] The Watcher: You have proven yourself. You may pass.")) {
                bloodDone = true;
            }
            if (DungeonUtil.isPrinceScoreMessage(event.msg())) {
                prince = true;
            }
            if (DungeonUtil.isBatScoreMessage(event.msg())) {
                batKills.add(mc.player.getName().getString());
            }
        }
    }

    @EventHandler
    private static void onPartyMsg(PartyChatMsgEvent event) {
        if (instance.isActive() && Utils.isInDungeons()) {
            String msg = Utils.toLower(event.message);
            if (scoreKeywords.stream().anyMatch(msg::contains)) {
                if (msg.contains("mimic") && (DungeonUtil.isOnFloor("6") || DungeonUtil.isOnFloor("7"))) {
                    mimic = true;
                } else if (msg.contains("prince")) {
                    prince = true;
                } else if (msg.contains("bat")) {
                    batKills.add(event.sender);
                }
            }
        }
    }

    @EventHandler
    private static void onJoin(ServerJoinEvent event) {
        bloodDone = false;
        mimic = false;
        prince = false;
        batKills.clear();
        sent270 = false;
        sent300 = false;
    }

    public enum PaulState {
        Auto,
        Active,
        Inactive
    }
}
