package nofrills.hud.elements;

import io.wispforest.owo.ui.core.OwoUIGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import nofrills.config.Feature;
import nofrills.hud.SimpleTextElement;

public final class CustomSubtitleContainer extends SimpleTextElement {

    public CustomSubtitleContainer() {
        super(Component.literal("Custom Subtitle"), new Feature("customSubtitleContainer"), "Custom Subtitle Container");
        this.options = this.getBaseSettings();
        this.setDesc("Displays the non-vanilla subtitle when combined with the Custom Title Container.");
    }

    @Override
    public void draw(OwoUIGraphics context, int mouseX, int mouseY, float partialTicks, float delta) {
        if (!this.shouldRender()) {
            return;
        } else if (!this.isEditingHud() && this.text == this.defaultText) {
            return;
        }
        super.draw(context, mouseX, mouseY, partialTicks, delta);
    }

    @Override
    public void setText(MutableComponent text) {
        this.label.text(text);
        this.text = text;
        this.onTextChanged();
    }
}
