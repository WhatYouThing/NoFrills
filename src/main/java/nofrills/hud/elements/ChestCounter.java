package nofrills.hud.elements;

import io.wispforest.owo.ui.core.OwoUIGraphics;
import net.minecraft.network.chat.Component;
import nofrills.config.Feature;
import nofrills.config.SettingInt;
import nofrills.events.ChatMsgEvent;
import nofrills.events.TabListUpdateEvent;
import nofrills.features.dungeons.ScoreCalculator;
import nofrills.hud.ListeningHudElement;
import nofrills.hud.SimpleTextElement;
import nofrills.hud.clickgui.settings.SliderInt;
import nofrills.misc.DungeonUtil;
import nofrills.misc.Utils;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ChestCounter extends SimpleTextElement implements ListeningHudElement {
    public final SettingInt chests = new SettingInt(0, "chests", this.instance);
    private final Pattern unclaimedPattern = Pattern.compile("Unclaimed chests: (?<value>[0-9]*)");
    private final Pattern rewardsPattern = Pattern.compile("[A-Z]* CHEST REWARDS");
    private final AtomicBoolean earnedFloorSevenLoot = new AtomicBoolean();

    public ChestCounter() {
        super(Component.literal("Chests: §fN/A"), new Feature("chestCounterElement"), "Chest Counter");
        this.options = this.getBaseSettings(List.of(
                new SliderInt("Chests", 0, 60, 1, this.chests, "The current amount of chests. This option is used to store the last known value.")
        ));
        this.setDesc("Tracks and displays the amount of unclaimed Dungeons/Kuudra chests you have.");
    }

    @Override
    public void draw(OwoUIGraphics context, int mouseX, int mouseY, float partialTicks, float delta) {
        if (!this.shouldRender()) {
            return;
        } else if (!this.isEditingHud() && (this.chests.value() == 0 || !Utils.isInLootArea())) {
            return;
        }
        super.draw(context, mouseX, mouseY, partialTicks, delta);
    }

    @Override
    public void onTabListUpdate(TabListUpdateEvent event) {
        int current = this.chests.value();
        event.packet().entries().stream()
                .filter(e -> e.displayName() != null)
                .map(e -> Utils.toPlain(e.displayName()).trim())
                .filter(s -> !s.isEmpty())
                .map(this.unclaimedPattern::matcher)
                .filter(Matcher::matches)
                .findFirst().flatMap(m -> Utils.parseInt(m.group("value")))
                .ifPresent(this.chests::set);
        if (this.chests.value() != current) {
            this.update(this.chests.value());
        }
    }

    @Override
    public void onChatMessage(ChatMsgEvent event) {
        if (DungeonUtil.isOnFloor("7") && event.msg().equals("[BOSS] Storm: Pathetic Maxor, just like expected.")) {
            this.earnedFloorSevenLoot.set(true);
        } else if (Utils.isInLootArea()) {
            if (this.rewardsPattern.matcher(event.msg().trim()).matches()) {
                this.update(Math.max(0, this.chests.value() - 1));
            } else {
                Matcher matcher = DungeonUtil.getScorePattern().matcher(event.msg().trim());
                if (!matcher.matches()) return;
                if (this.earnedFloorSevenLoot.get()) {
                    this.update(this.chests.value() + 1); // beating maxor phase guarantees loot, skip the boss defeated check
                    return;
                }
                int finalScore = Utils.parseInt(matcher.group("score")).orElse(0);
                int estimatedScore = ScoreCalculator.getScore();
                if (Utils.difference(estimatedScore * 0.7, finalScore) > Utils.difference(estimatedScore, finalScore)) {
                    this.update(this.chests.value() + 1);
                }
            }
        }
    }

    @Override
    public void onServerJoin() {
        this.earnedFloorSevenLoot.set(false);
    }

    private void update(int count) {
        this.chests.set(count);
        this.setText(Component.literal("Chests: ")
                .append(Component.literal(String.valueOf(count)).withColor(Utils.getPercentageColor(count / 60.0).hex()))
        );
    }
}
