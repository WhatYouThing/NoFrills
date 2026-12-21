package nofrills.features.dungeons;

import meteordevelopment.orbit.EventHandler;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import nofrills.config.Feature;
import nofrills.config.SettingBool;
import nofrills.events.EntityRenderEvent;
import nofrills.events.EventListener;
import nofrills.events.SpawnParticleEvent;
import nofrills.misc.Utils;

@EventListener
public class DungeonsHider {
    public static final Feature instance = new Feature("dungeonsHider");

    public static final SettingBool mageBeam = new SettingBool(false, "mageBeam", instance.key());
    public static final SettingBool iceSpray = new SettingBool(false, "iceSpray", instance.key());
    public static final SettingBool soulweaverSkulls = new SettingBool(false, "soulweaverSkulls", instance.key());
    public static final SettingBool guidedSheep = new SettingBool(false, "guidedSheep", instance.key());
    public static final SettingBool bonePlating = new SettingBool(false, "bonePlating", instance.key());
    public static final SettingBool healerFairy = new SettingBool(false, "healerFairy", instance.key());

    @EventHandler
    private static void onEntityRender(EntityRenderEvent event) {
        if (instance.isActive() && Utils.isInDungeons()) {
            if (event.entity instanceof ArmorStand stand) {
                if (soulweaverSkulls.value()) {
                    ItemStack helmet = Utils.getEntityHelmet(stand);
                    if (helmet.is(Items.PLAYER_HEAD) && Utils.hasTexturePayload(helmet, -1020507406)) {
                        event.cancel();
                    }
                }
                if (healerFairy.value() && stand.isMarker()) {
                    ItemStack item = stand.getItemBySlot(EquipmentSlot.MAINHAND);
                    if (item.getItem().equals(Items.PLAYER_HEAD) && Utils.hasTexturePayload(item, 758129854)) {
                        event.cancel();
                    }
                }
            } else {
                if (guidedSheep.value() && event.entity instanceof Sheep sheep && sheep.getHealth() == 8.0f) {
                    event.cancel();
                }
                if (bonePlating.value() && event.entity instanceof ItemEntity item) {
                    ItemStack stack = item.getItem();
                    if (stack.is(Items.BONE_MEAL) && stack.getHoverName().getString().equals("Bone Meal")) {
                        event.cancel();
                    }
                }
            }
        }
    }

    @EventHandler
    private static void onParticle(SpawnParticleEvent event) {
        if (instance.isActive() && Utils.isInDungeons()) {
            if (mageBeam.value() && event.type.equals(ParticleTypes.FIREWORK)) {
                event.cancel();
            }
            if (iceSpray.value() && event.matchParameters(ParticleTypes.POOF, 3, 0.0, 0.0, 0.0, 0.0)) {
                event.cancel();
            }
        }
    }
}
