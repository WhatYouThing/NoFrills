package nofrills.features.hunting;

import com.mojang.authlib.GameProfile;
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
import nofrills.misc.SeaCreatureData;
import nofrills.misc.Utils;

import java.util.List;

@EventListener
public class ElusiveHighlight {
    public static final Feature instance = new Feature("elusiveHighlight");

    public static final SettingColor color = new SettingColor(RenderColor.fromFormat(ChatFormatting.LIGHT_PURPLE), "color", instance);

    @EventHandler
    private static void onNamed(EntityNamedEvent event) {
        if (instance.isActive() && event.namePlain.contains(Utils.Symbols.ELUSIVE.toString()) && event.namePlain.contains(Utils.Symbols.HEART.toString())) {
            List<Entity> otherEntities = Utils.getOtherEntities(event.entity, 0.5, 2.0, 0.5, e -> Utils.isMob(e) && !(e instanceof ArmorStand));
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
        if (instance.isActive() && event.entity instanceof ArmorStand armorStand) {
            ItemStack helmet = Utils.getEntityHelmet(armorStand);
            if (helmet.isEmpty() || !helmet.is(Items.PLAYER_HEAD)) return;
            GameProfile textures = Utils.getTextures(helmet);
            if (textures == null) return;
            for (SeaCreatureData.SeaCreature creature : SeaCreatureData.list) {
                for (String texture : creature.textures) {
                    if (Utils.isTextureEqual(textures, texture)) {
                        Utils.setGlowing(event.entity, color.value());
                        return;
                    }
                }
            }
        }
    }
}
