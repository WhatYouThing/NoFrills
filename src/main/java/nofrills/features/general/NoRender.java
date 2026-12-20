package nofrills.features.general;

import com.google.common.collect.Sets;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import nofrills.config.Feature;
import nofrills.config.SettingBool;
import nofrills.config.SettingEnum;
import nofrills.events.*;
import nofrills.misc.EntityCache;
import nofrills.misc.SlayerUtil;
import nofrills.misc.Symbols;
import nofrills.misc.Utils;

import java.util.HashSet;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Pattern;

import static nofrills.misc.SlayerUtil.TARANTULA;

@EventListener
public class NoRender {
    public static final Feature instance = new Feature("noRender");

    public static final SettingBool explosions = new SettingBool(false, "explosions", instance.key());
    public static final SettingBool emptyTooltips = new SettingBool(false, "emptyTooltips", instance.key());
    public static final SettingBool fireOverlay = new SettingBool(false, "fireOverlay", instance.key());
    public static final SettingBool breakParticles = new SettingBool(false, "breakParticles", instance.key());
    public static final SettingBool bossBar = new SettingBool(false, "bossBar", instance.key());
    public static final SettingBool armorBar = new SettingBool(false, "armorBar", instance.key());
    public static final SettingBool foodBar = new SettingBool(false, "foodBar", instance.key());
    public static final SettingEnum<HealthBarMode> healthBar = new SettingEnum<>(HealthBarMode.Nowhere, HealthBarMode.class, "healthBarMode", instance.key());
    public static final SettingBool fog = new SettingBool(false, "fog", instance.key());
    public static final SettingBool effectDisplay = new SettingBool(false, "effectDisplay", instance.key());
    public static final SettingBool recipeBook = new SettingBool(false, "recipeBook", instance.key());
    public static final SettingBool selectedItemName = new SettingBool(false, "selectedItemName", instance.key());
    public static final SettingBool deadEntities = new SettingBool(false, "deadEntities", instance.key());
    public static final SettingBool deadPoof = new SettingBool(false, "deadPoof", instance.key());
    public static final SettingBool lightning = new SettingBool(false, "lightning", instance.key());
    public static final SettingBool fallingBlocks = new SettingBool(false, "fallingBlocks", instance.key());
    public static final SettingBool entityFire = new SettingBool(false, "entityFire", instance.key());
    public static final SettingBool entityGlow = new SettingBool(false, "entityGlow", instance.key());
    public static final SettingBool cocoonAnimation = new SettingBool(false, "cocoonAnimation", instance.key());
    public static final SettingBool nausea = new SettingBool(false, "nausea", instance.key());
    public static final SettingEnum<VignetteMode> vignette = new SettingEnum<>(VignetteMode.None, VignetteMode.class, "vignetteMode", instance.key());
    public static final SettingBool expOrbs = new SettingBool(false, "expOrbs", instance.key());
    public static final SettingBool stuckArrows = new SettingBool(false, "stuckArrows", instance);

    public static final AtomicReference<Boolean> isFogEnvironmental = new AtomicReference<>(false);
    public static final Pattern deadPattern = Pattern.compile(".* 0(?:❤|/.*❤)(?:| " + Symbols.VAMPIRE + ")");
    private static final EntityCache deadEntityCache = new EntityCache();
    private static final HashSet<ParticleType<?>> explosionParticles = Sets.newHashSet(
            ParticleTypes.EXPLOSION,
            ParticleTypes.EXPLOSION_EMITTER,
            ParticleTypes.GUST,
            ParticleTypes.GUST_EMITTER_LARGE
    );

    public static boolean shouldHideTooltip(Slot slot, String title) {
        if (title.startsWith("Ultrasequencer (")) {
            return false;
        }
        return instance.isActive() && emptyTooltips.value() && slot != null && slot.getItem().getHoverName().getString().trim().isEmpty();
    }

    @EventHandler
    private static void onEntityRender(EntityRenderEvent event) {
        if (instance.isActive()) {
            if (deadEntities.value() && event.entity instanceof LivingEntity && !event.entity.isAlive()) {
                event.cancel();
            }
            if (fallingBlocks.value() && event.entity instanceof FallingBlockEntity && !Utils.isInArea("The Rift")) {
                event.cancel();
            }
            if (lightning.value() && event.entity instanceof LightningBolt) {
                event.cancel();
            }
            if (expOrbs.value() && event.entity instanceof ExperienceOrb) {
                event.cancel();
            }
            if (cocoonAnimation.value() && event.entity instanceof ArmorStand stand && stand.isMarker() && !SlayerUtil.isFightingBoss(TARANTULA)) {
                ItemStack item = stand.getItemBySlot(EquipmentSlot.HEAD);
                if (item.is(Items.PLAYER_HEAD) && Utils.hasTexturePayload(item, 1843970301)) {
                    event.cancel();
                }
            }
        }
    }

    @EventHandler
    private static void onNamed(EntityNamedEvent event) {
        if (instance.isActive() && deadEntities.value() && deadPattern.matcher(event.namePlain).matches()) {
            event.entity.setCustomNameVisible(false);
        }
    }

    @EventHandler
    private static void onParticle(SpawnParticleEvent event) {
        if (instance.isActive()) {
            if (deadPoof.value() && event.type.equals(ParticleTypes.POOF) && event.packet.getCount() == 1 && event.packet.getMaxSpeed() == 0.0f) {
                AABB box = AABB.ofSize(event.pos, 4.0, 4.0, 4.0);
                if (deadEntityCache.get().stream().anyMatch(e -> box.intersects(e.getBoundingBox()))) {
                    event.cancel();
                }
            }
            if (explosions.value() && explosionParticles.contains(event.type)) {
                event.cancel();
            }
        }
    }

    @EventHandler
    private static void onEntityUpdate(EntityUpdatedEvent event) {
        if (instance.isActive() && !event.entity.isAlive()) {
            deadEntityCache.add(event.entity);
        }
    }

    public enum HealthBarMode {
        Nowhere("Nowhere"),
        OutsideRift("Outside Rift"),
        Everywhere("Everywhere");

        private final String displayName;

        HealthBarMode(String displayName) {
            this.displayName = displayName;
        }

        @Override
        public String toString() {
            return displayName;
        }
    }

    public enum VignetteMode {
        None,
        Ambient,
        Danger,
        Both
    }
}
