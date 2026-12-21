package nofrills.hud.elements;

import nofrills.config.Feature;
import nofrills.events.ChatMsgEvent;
import nofrills.hud.ListeningHudElement;
import nofrills.hud.TimerElement;
import nofrills.misc.DungeonUtil;

public final class QueueCooldownTimer extends TimerElement implements ListeningHudElement {

    public QueueCooldownTimer() {
        super("Queue Cooldown: {}", new Feature("queueCooldownTimerElement"), "Queue Cooldown Timer");
        this.options = this.getBaseSettings();
        this.setDesc("Displays the cooldown for queueing for instances (Dungeons, Kuudra, Mineshafts etc.).");
    }

    @Override
    public void onChatMessage(ChatMsgEvent event) {
        if (DungeonUtil.isQueueMessage(event.msg())) {
            this.start(30000);
        }
    }
}
