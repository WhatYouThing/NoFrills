package nofrills.hud.elements;

import nofrills.config.Feature;
import nofrills.events.ChatMsgEvent;
import nofrills.hud.ListeningHudElement;
import nofrills.hud.TickTimerElement;

public final class ShaftEnterTimer extends TickTimerElement implements ListeningHudElement {

    public ShaftEnterTimer() {
        super("Shaft Enter: {}", new Feature("shaftEnterTimerElement"), "Shaft Enter Timer");
        this.setStartTicks(600);
        this.options = this.getBaseSettings();
        this.setDesc("Displays a tick timer for your Glacite Tunnels mineshaft portal despawning.");
        this.setAutoPause();
    }

    @Override
    public void onChatMessage(ChatMsgEvent event) {
        if (event.msg().equals("MINESHAFT! A Mineshaft portal spawned nearby!")) {
            this.start();
        }
    }
}
