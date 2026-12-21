package nofrills.features.mining;

import meteordevelopment.orbit.EventHandler;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;
import nofrills.config.Feature;
import nofrills.events.ChatMsgEvent;
import nofrills.events.EventListener;
import nofrills.events.SlotClickEvent;
import nofrills.misc.DungeonUtil;
import nofrills.misc.Utils;

import java.util.concurrent.atomic.AtomicLong;

@EventListener
public class NoShaftCancel {
    public static final Feature instance = new Feature("noShaftCancel");

    private static final AtomicLong lastQueue = new AtomicLong(0L);

    @EventHandler
    private static void onMsg(ChatMsgEvent event) {
        if (instance.isActive() && DungeonUtil.isQueueMessage(event.msg())) {
            lastQueue.set(Utils.getMeasuringTime());
        }
    }

    @EventHandler
    private static void onClick(SlotClickEvent event) {
        if (instance.isActive() && event.slot != null && event.slot.getItem().is(Items.IRON_PICKAXE) && event.title.equals("Glacite Mineshaft")) {
            if (Math.max(Utils.getMeasuringTime() - lastQueue.get(), 0) < 30000) {
                Utils.infoRaw(Component.literal("Prevented mineshaft entry, instance queue on cooldown."));
                event.cancel();
            }
        }
    }
}
