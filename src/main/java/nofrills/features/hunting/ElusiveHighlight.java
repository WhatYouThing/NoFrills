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
import nofrills.events.EntityUpdatedEvent;
import nofrills.events.EventListener;
import nofrills.misc.RenderColor;
import nofrills.misc.Symbols;
import nofrills.misc.Utils;

import java.util.List;

@EventListener
public class ElusiveHighlight {
    public static final Feature instance = new Feature("elusiveHighlight");

    public static final SettingColor color = new SettingColor(RenderColor.fromFormat(ChatFormatting.LIGHT_PURPLE), "color", instance);

    private static final List<Integer> skullTextures = List.of(
            -151174796, // titanoboa
            -686688952,
            1128668120, // wiki tiki
            1266115906,
            -904323835,
            1917445206
    );

    private static boolean isMob(Entity entity) {
        if (entity instanceof ArmorStand stand) {
            ItemStack helmet = Utils.getEntityHelmet(stand);
            return !helmet.isEmpty() && helmet.is(Items.PLAYER_HEAD) && stand.isMarker() && !stand.isBaby() && stand.isHolding(ItemStack::isEmpty);
        }
        return Utils.isMob(entity) && !entity.isInvisible();
    }

    @EventHandler
    private static void onNamed(EntityNamedEvent event) {
        if (instance.isActive() && event.namePlain.contains(Symbols.ELUSIVE.toString()) && event.namePlain.contains(Symbols.HEART.toString())) {
            List<Entity> otherEntities = Utils.getOtherEntities(event.entity, 1.0, 5.0, 1.0, ElusiveHighlight::isMob);
            Entity closest = !otherEntities.isEmpty() ? otherEntities.getFirst() : null;
            if (closest != null) {
                if (closest.isPassenger()) {
                    Utils.setGlowing(closest.getVehicle(), color.value());
                } else if (closest.isVehicle()) {
                    Utils.setGlowing(closest.getFirstPassenger(), color.value());
                }
                Utils.setGlowing(closest, color.value());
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
                    Utils.setGlowing(event.entity, color.value());
                    break;
                }
            }
        }
    }
}
