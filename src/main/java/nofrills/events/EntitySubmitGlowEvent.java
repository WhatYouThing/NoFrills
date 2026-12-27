package nofrills.events;

import net.minecraft.world.entity.Entity;
import nofrills.misc.RenderColor;

public class EntitySubmitGlowEvent extends Cancellable {
    public final Entity entity;
    public int color = 0;
    public boolean hasColor = false;

    public EntitySubmitGlowEvent(Entity entity) {
        this.entity = entity;
    }

    public void setColor(RenderColor color) {
        this.setColor(color.argb());
    }

    public void setColor(int argb) {
        this.color = argb;
        this.hasColor = true;
    }
}
