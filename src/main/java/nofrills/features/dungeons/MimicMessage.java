package nofrills.features.dungeons;

import meteordevelopment.orbit.EventHandler;
import net.minecraft.world.entity.monster.zombie.Zombie;
import nofrills.config.Feature;
import nofrills.config.SettingString;
import nofrills.events.EntityRemovedEvent;
import nofrills.events.EntityUpdatedEvent;
import nofrills.events.EventListener;
import nofrills.misc.EntityCache;
import nofrills.misc.Utils;

import static nofrills.features.dungeons.ScoreCalculator.mimic;

@EventListener
public class MimicMessage {
    public static final Feature instance = new Feature("mimicMessage");

    public static final SettingString msg = new SettingString("/pc Mimic Killed!", "msg", instance);

    private static final EntityCache cache = new EntityCache();

    private static void processDeath() {
        if (instance.isActive()) {
            Utils.sendMessage(msg.value());
        }
        mimic = true;
    }

    @EventHandler
    private static void onEntity(EntityUpdatedEvent event) {
        if (!mimic && event.entity instanceof Zombie zombie && zombie.isBaby() && Utils.isInDungeons()) {
            if (Utils.hasTexturePayload(Utils.getEntityHelmet(zombie), -2056035516)) {
                cache.add(zombie);
            }
            if (zombie.isDeadOrDying() && cache.has(zombie)) {
                processDeath();
            }
        }
    }

    @EventHandler
    private static void onRemoved(EntityRemovedEvent event) {
        if (!mimic && event.entity instanceof Zombie zombie && zombie.isDeadOrDying() && cache.has(event.entity)) {
            processDeath();
        }
    }
}