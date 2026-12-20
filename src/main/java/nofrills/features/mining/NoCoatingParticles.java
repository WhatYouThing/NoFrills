package nofrills.features.mining;

import meteordevelopment.orbit.EventHandler;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import nofrills.config.Feature;
import nofrills.events.EventListener;
import nofrills.events.SpawnParticleEvent;
import org.joml.Vector3f;

@EventListener
public class NoCoatingParticles {
    public static final Feature instance = new Feature("noCoatingParticles");

    private static boolean isCoatingParticle(SpawnParticleEvent event) {
        if (event.packet.getParticle() instanceof DustParticleOptions dustParticle) {
            Vector3f color = dustParticle.getColor();
            if ((color.x == 1.0f && color.y == 1.0f && color.z == 1.0f) || (color.x == 1.0f && color.y == 0.6f && color.z == 0.0f)) {
                return event.matchParameters(ParticleTypes.DUST, 0, 1.0, 1.0, 1.0, 1.0)
                        || event.matchParameters(ParticleTypes.DUST, 0, 1.0, 1.0, 0.6, 0.0);
            }
        }
        return false;
    }

    @EventHandler
    private static void onParticle(SpawnParticleEvent event) {
        if (instance.isActive() && isCoatingParticle(event)) {
            event.cancel();
        }
    }
}
