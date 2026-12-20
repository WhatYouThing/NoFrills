package nofrills.events;

import net.azureaaron.renderchest.api.GlowConstants;
import net.minecraft.world.entity.Entity;
import nofrills.misc.RenderColor;

public class EntitySubmitGlowEvent extends Cancellable {
    public final Entity entity;
    public int color = 0;
    public boolean hasColor = false;

    public EntitySubmitGlowEvent(Entity entity) {
        this.entity = entity;
    }

    public int getColor() {
        if (this.isCancelled()) {
            return GlowConstants.REMOVE_GLOW;
        }
        return this.hasColor ? this.color : GlowConstants.NO_GLOW;
    }

    public void setColor(RenderColor color) {
        this.setColor(color.argb());
    }

    public void setColor(int argb) {
        this.color = argb;
        this.hasColor = true;
    }
}
