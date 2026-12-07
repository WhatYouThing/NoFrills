package nofrills.hud.clickgui.components;

import io.wispforest.owo.ui.container.ScrollContainer;
import io.wispforest.owo.ui.core.OwoUIGraphics;
import io.wispforest.owo.ui.core.Sizing;
import io.wispforest.owo.ui.core.UIComponent;

public class ScrollStickyContainer<C extends UIComponent> extends ScrollContainer<C> {

    public ScrollStickyContainer(ScrollDirection direction, Sizing horizontalSizing, Sizing verticalSizing, C child) {
        super(direction, horizontalSizing, verticalSizing, child);
    }

    public ScrollStickyContainer(Sizing horizontalSizing, Sizing verticalSizing, C child) {
        this(ScrollContainer.ScrollDirection.VERTICAL, horizontalSizing, verticalSizing, child);
    }

    @Override
    public void draw(OwoUIGraphics graphics, int mouseX, int mouseY, float partialTicks, float delta) {
        boolean previous = this.scrollbaring;
        this.scrollbaring = true; // forces scrollbar to always render
        super.draw(graphics, mouseX, mouseY, partialTicks, delta);
        this.scrollbaring = previous;
    }
}
