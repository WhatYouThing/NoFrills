package nofrills.features.hunting;

import meteordevelopment.orbit.EventHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import nofrills.config.Feature;
import nofrills.config.SettingColor;
import nofrills.events.EntityNamedEvent;
import nofrills.events.EntitySubmitGlowEvent;
import nofrills.events.EntityUpdatedEvent;
import nofrills.events.EventListener;
import nofrills.misc.EntityCache;
import nofrills.misc.RenderColor;
import nofrills.misc.Symbols;
import nofrills.misc.Utils;

import java.util.List;

@EventListener
public class ElusiveHighlight {
    public static final Feature instance = new Feature("elusiveHighlight");

    public static final SettingColor color = new SettingColor(RenderColor.fromFormat(ChatFormatting.LIGHT_PURPLE), "color", instance);

    private static final EntityCache cache = new EntityCache();
    private static final List<Integer> skullTextures = List.of(
            -151174796, // titanoboa
            -686688952,
            1128668120, // wiki tiki
            1266115906,
            -904323835,
            1917445206
    );

    @EventHandler
    private static void onNamed(EntityNamedEvent event) {
        if (instance.isActive() && event.namePlain.contains(Symbols.ELUSIVE.toString()) && event.namePlain.contains(Symbols.HEART.toString())) {
            List<Entity> otherEntities = Utils.getOtherEntities(event.entity, 1.0, 6.0, 1.0, Utils::isNormalOrSkullMob);
            Entity closest = !otherEntities.isEmpty() ? otherEntities.getFirst() : null;
            if (closest != null) {
                if (closest.isPassenger()) {
                    cache.add(closest.getVehicle());
                } else if (closest.isVehicle()) {
                    cache.add(closest.getFirstPassenger());
                }
                cache.add(closest);
            }
        }
    }

    @EventHandler
    private static void onUpdated(EntityUpdatedEvent event) {
        if (instance.isActive() && event.entity instanceof ArmorStand stand) {
            ItemStack helmet = Utils.getEntityHelmet(stand);
            if (helmet.isEmpty() || !helmet.is(Items.PLAYER_HEAD)) return;
            for (int payload : skullTextures) {
                if (Utils.hasTexturePayload(helmet, payload)) {
                    cache.add(event.entity);
                    break;
                }
            }
        }
    }

    @EventHandler
    private static void onGlow(EntitySubmitGlowEvent event) {
        if (instance.isActive() && cache.has(event.entity)) {
            event.setColor(color.value());
        }
    }
}
