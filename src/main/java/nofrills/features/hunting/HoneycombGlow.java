package nofrills.features.hunting;

import com.google.common.collect.Sets;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.world.entity.Entity;
import nofrills.config.Feature;
import nofrills.config.SettingColor;
import nofrills.events.EntityNamedEvent;
import nofrills.events.EntitySubmitGlowEvent;
import nofrills.events.EventListener;
import nofrills.misc.EntityCache;
import nofrills.misc.RenderColor;
import nofrills.misc.Symbols;
import nofrills.misc.Utils;

import java.util.HashSet;
import java.util.List;

@EventListener
public class HoneycombGlow {
    public static final Feature instance = new Feature("honeycombGlow");

    public static final SettingColor color = new SettingColor(RenderColor.fromFormat(ChatFormatting.YELLOW), "color", instance);

    private static final EntityCache mobCache = new EntityCache();
    private static final HashSet<String> mobNames = Sets.newHashSet(
            "Honeyhog",
            "Honeymite",
            "Hewver",
            "Stag Beetle",
            "Woodlouse",
            "Murkbat",
            "Pollendart",
            "Parched",
            "Hivethief"
    );

    private static boolean isHoneyMob(String name) {
        return (name.contains(Symbols.CRITTER.get()) || name.contains(Symbols.HEART.get())) && mobNames.stream().anyMatch(name::contains);
    }

    @EventHandler
    private static void onNamed(EntityNamedEvent event) {
        if (instance.isActive() && isHoneyMob(event.namePlain) && Utils.isInGalatea()) {
            List<Entity> otherEntities = Utils.getOtherEntities(event.entity, 1.0, 6.0, 1.0, Utils::isNormalOrSkullMob);
            Entity closest = !otherEntities.isEmpty() ? otherEntities.getFirst() : null;
            if (closest != null) {
                mobCache.add(closest);
            }
        }
    }


    @EventHandler
    private static void onGlow(EntitySubmitGlowEvent event) {
        if (instance.isActive() && mobCache.has(event.entity)) {
            event.setColor(color.value());
        }
    }
}
