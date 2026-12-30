package nofrills.hud.elements;

import io.wispforest.owo.ui.component.ItemComponent;
import io.wispforest.owo.ui.component.UIComponents;
import io.wispforest.owo.ui.container.FlowLayout;
import io.wispforest.owo.ui.container.UIContainers;
import io.wispforest.owo.ui.core.*;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import nofrills.config.Feature;
import nofrills.config.SettingEnum;
import nofrills.hud.HudElement;
import nofrills.hud.ListeningHudElement;
import nofrills.hud.clickgui.settings.EnumToggle;
import nofrills.misc.Utils;

import java.util.List;
import java.util.stream.Stream;

import static nofrills.Main.mc;

public final class Armor extends HudElement implements ListeningHudElement {
    public final SettingEnum<Alignment> align = new SettingEnum<>(Alignment.Horizontal, Alignment.class, "align", instance.key());
    private FlowLayout content;
    private Alignment lastAlign;

    public Armor() {
        super(new Feature("armorElement"), "Armor Display");
        this.content = this.getAlignment(align.value());
        this.lastAlign = align.value();
        this.layout.alignment(HorizontalAlignment.CENTER, VerticalAlignment.CENTER);
        this.layout.child(this.content);
        this.options = this.getBaseSettings(List.of(
                new EnumToggle<>("Alignment", align, "The alignment direction of the element.")
        ));
        this.setDesc("Displays your current armor set.");
    }

    @Override
    public void draw(OwoUIGraphics context, int mouseX, int mouseY, float partialTicks, float delta) {
        if (this.shouldRender()) {
            if (!this.lastAlign.equals(align.value())) {
                this.layout.clearChildren();
                this.content = this.getAlignment(align.value());
                this.updateArmor();
                this.layout.child(this.content);
                this.lastAlign = align.value();
            }
            super.draw(context, mouseX, mouseY, partialTicks, delta);
        }
    }

    @Override
    public void onClientTick() {
        this.updateArmor();
    }

    @Override
    public void onHudEditorOpen() {
        this.updateArmor();
    }

    private FlowLayout getAlignment(Alignment alignment) {
        FlowLayout container = switch (alignment) {
            case Horizontal -> UIContainers.horizontalFlow(Sizing.fixed(72), Sizing.fixed(18));
            case Vertical -> UIContainers.verticalFlow(Sizing.fixed(18), Sizing.fixed(72));
        };
        for (int i = 0; i <= 3; i++) {
            ItemComponent component = UIComponents.item(ItemStack.EMPTY);
            component.showOverlay(true).margins(Insets.of(1));
            container.child(component);
        }
        return container;
    }

    private List<ItemStack> getArmorItems() {
        if (this.isEditingHud()) {
            return Stream.of(Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS)
                    .map(Item::getDefaultInstance)
                    .toList();
        }
        if (mc.player != null) {
            return Utils.getEntityArmor(mc.player);
        }
        return List.of(ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY);
    }

    private void updateArmor() {
        List<ItemStack> armor = this.getArmorItems();
        List<UIComponent> children = this.content.children();
        for (int i = 0; i <= 3; i++) {
            ((ItemComponent) children.get(i)).stack(armor.get(i));
        }
    }

    public enum Alignment {
        Horizontal,
        Vertical
    }
}
