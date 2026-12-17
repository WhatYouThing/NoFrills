package nofrills.features.misc;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import nofrills.config.Feature;
import nofrills.config.SettingBool;
import nofrills.misc.Utils;

import static nofrills.Main.mc;

public class ForceNametag {
    public static final Feature instance = new Feature("forceNametag");

    public static final SettingBool self = new SettingBool(false, "self", instance);
    public static final SettingBool hideOwnHealth = new SettingBool(false, "hideOwnHealth", instance);

    public static boolean isActive() {
        return instance.isActive() && Utils.isInSkyblock();
    }

    public static boolean isAffected(Entity entity) {
        return (self.value() && entity.equals(mc.player)) || (!entity.equals(mc.player) && entity instanceof Player player && Utils.isPlayer(player));
    }
}
