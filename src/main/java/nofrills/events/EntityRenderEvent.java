package nofrills.events;

import net.minecraft.world.entity.Entity;

public class EntityRenderEvent extends Cancellable {
    public final Entity entity;

    public EntityRenderEvent(Entity entity) {
        this.entity = entity;
    }
}
