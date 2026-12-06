package nofrills.features.general.inventorybuttons;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.wispforest.owo.ui.component.ButtonComponent;
import io.wispforest.owo.ui.component.UIComponents;
import io.wispforest.owo.ui.container.FlowLayout;
import io.wispforest.owo.ui.container.UIContainers;
import io.wispforest.owo.ui.core.HorizontalAlignment;
import io.wispforest.owo.ui.core.Insets;
import io.wispforest.owo.ui.core.Sizing;
import io.wispforest.owo.ui.core.VerticalAlignment;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import nofrills.hud.InnerSettingsScreen;
import nofrills.hud.clickgui.components.FlatSlider;
import nofrills.hud.clickgui.components.PlainLabel;
import nofrills.hud.clickgui.settings.*;
import nofrills.misc.RenderColor;
import nofrills.misc.Utils;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static nofrills.Main.mc;

public class InventoryButtonSettingsScreen extends InnerSettingsScreen {

    public InventoryButtonSettingsScreen(List<FlowLayout> settings, Screen previous) {
        super(settings, previous);
    }

    public static InventoryButtonSettingsScreen of(InventoryButtonWidget widget, Screen previous) {
        JsonObject buttonObject = widget.buttonObject;
        List<FlowLayout> list = new ArrayList<>();
        list.add(buildUniformSetting(buttonObject));
        list.addAll(buildScaleSettings(buttonObject));
        list.add(buildCommandSetting(buttonObject));
        list.add(buildTooltipSetting(buttonObject));
        list.add(buildModelSetting(buttonObject));
        list.add(buildGlintSetting(buttonObject));
        list.add(buildStackSetting(buttonObject, widget, previous));
        list.add(buildInventoryOnlySetting(buttonObject));
        list.add(buildSnapPositionSetting(buttonObject));
        list.add(buildStyleSetting(buttonObject, widget));
        list.add(buildBackgroundColorSetting(buttonObject, widget));
        list.add(buildBorderColorSetting(buttonObject, widget));
        list.add(buildBorderHoverColorSetting(buttonObject, widget));
        list.add(buildManageSetting(buttonObject, previous));
        InventoryButtonSettingsScreen buttonSettings = new InventoryButtonSettingsScreen(list, previous);
        String command = buttonObject.get("command").getAsString();
        buttonSettings.setTitle(Component.literal("Inventory Button: " + (command.isEmpty() ? "Blank" : command)));
        return buttonSettings;
    }

    protected static FlowLayout buildUniformSetting(JsonObject buttonObject) {
        return new Toggle(
                "Uniform Scale",
                buttonObject.get("uniform").getAsBoolean(),
                false,
                "Keeps the button scale locked to 1:1.",
                b -> buttonObject.addProperty("uniform", b)
        );
    }

    protected static List<FlowLayout> buildScaleSettings(JsonObject buttonObject) {
        AtomicReference<FlowLayout> layoutX = new AtomicReference<>(null);
        AtomicReference<FlowLayout> layoutY = new AtomicReference<>(null);
        layoutX.set(new SliderDouble(
                "Scale X",
                0.5,
                5.0,
                0.01,
                buttonObject.get("scaleX").getAsDouble(),
                1.0,
                "The horizontal scale of this inventory button.",
                d -> {
                    buttonObject.addProperty("scaleX", d);
                    if (buttonObject.get("uniform").getAsBoolean() && layoutY.get() != null) {
                        layoutY.get().children().stream()
                                .filter(child -> child instanceof FlatSlider)
                                .findFirst()
                                .ifPresent(slider -> ((FlatSlider) slider).value(d));
                    }
                })
        );
        layoutY.set(new SliderDouble(
                "Scale Y",
                0.5,
                5.0,
                0.01,
                buttonObject.get("scaleY").getAsDouble(),
                1.0,
                "The vertical scale of this inventory button.",
                d -> {
                    buttonObject.addProperty("scaleY", d);
                    if (buttonObject.get("uniform").getAsBoolean() && layoutX.get() != null) {
                        layoutX.get().children().stream()
                                .filter(child -> child instanceof FlatSlider)
                                .findFirst()
                                .ifPresent(slider -> ((FlatSlider) slider).value(d));
                    }
                })
        );
        return List.of(layoutX.get(), layoutY.get());
    }

    protected static FlowLayout buildCommandSetting(JsonObject buttonObject) {
        return new TextInput(
                "Command",
                buttonObject.get("command").getAsString(),
                "",
                "The message/command to send when clicking this inventory button.",
                s -> buttonObject.addProperty("command", s)
        );
    }

    protected static FlowLayout buildTooltipSetting(JsonObject buttonObject) {
        return new TextInput(
                "Tooltip",
                buttonObject.get("tooltip").getAsString(),
                "",
                "The tooltip to display when hovering over this inventory button.",
                s -> buttonObject.addProperty("tooltip", s)
        );
    }

    protected static FlowLayout buildModelSetting(JsonObject buttonObject) {
        return new TextInput(
                "Item Model",
                buttonObject.get("stack").getAsJsonObject().has("id")
                        ? buttonObject.get("stack").getAsJsonObject().get("id").getAsString()
                        : "",
                "",
                "The identifier of the item to display on top of this inventory button.\nExamples: tnt, diamond_sword, purple_dye, ender_chest, bone.",
                s -> {
                    Identifier identifier = Identifier.tryParse(s);
                    if (identifier != null) {
                        buttonObject.get("stack").getAsJsonObject().addProperty("id", identifier.toString());
                    }
                }
        );
    }

    private static boolean getGlintValue(JsonObject buttonObject) {
        JsonObject stack = buttonObject.get("stack").getAsJsonObject();
        if (stack.has("components")) {
            JsonObject components = stack.get("components").getAsJsonObject();
            return components.has("minecraft:enchantment_glint_override")
                    && components.get("minecraft:enchantment_glint_override").getAsBoolean();
        }
        return false;
    }

    private static void setGlintValue(JsonObject buttonObject, boolean value) {
        JsonObject stack = buttonObject.get("stack").getAsJsonObject();
        if (!stack.has("components")) {
            stack.add("components", new JsonObject());
        }
        stack.get("components").getAsJsonObject().addProperty("minecraft:enchantment_glint_override", value);
    }

    protected static FlowLayout buildGlintSetting(JsonObject buttonObject) {
        return new Toggle(
                "Glint",
                getGlintValue(buttonObject),
                false,
                "Applies the glint effect to the item model displayed on this inventory button.",
                b -> setGlintValue(buttonObject, b)
        );
    }

    protected static FlowLayout buildStackSetting(JsonObject buttonObject, InventoryButtonWidget widget, Screen previous) {
        FlowLayout layout = UIContainers.horizontalFlow(Sizing.content(), Sizing.content());
        layout.padding(Insets.of(5)).horizontalAlignment(HorizontalAlignment.LEFT);
        PlainLabel label = new PlainLabel(Component.literal("Item Stack").withColor(0xffffff));
        label.verticalTextAlignment(VerticalAlignment.CENTER).margins(Insets.of(0, 0, 0, 5)).verticalSizing(Sizing.fixed(20));
        label.tooltip(Component.literal("Allows you to paste an existing item onto this inventory button."));
        ButtonComponent copyButton = UIComponents.button(Component.literal("Copy Item").withColor(0xffffff), _ ->
                mc.keyboardHandler.setClipboard(buttonObject.get("stack").toString())
        );
        copyButton.renderer(buttonRenderer);
        copyButton.tooltip(Component.literal("Copies the current item payload.")).margins(Insets.of(0, 0, 0, 5));
        ButtonComponent pasteButton = UIComponents.button(Component.literal("Paste Item").withColor(0xffffff), _ -> {
            try {
                JsonObject json = JsonParser.parseString(mc.keyboardHandler.getClipboard()).getAsJsonObject();
                buttonObject.add("stack", json);
                Utils.infoRaw(Component.literal("Item pasted successfully.").withStyle(ChatFormatting.GREEN));
                mc.gui.setScreen(of(widget, previous));
            } catch (Exception _) {
                Utils.infoRaw(Component.literal("Item pasting failed, could not parse data from the clipboard.").withStyle(ChatFormatting.RED));
            }
        });
        pasteButton.renderer(buttonRenderer);
        pasteButton.tooltip(Component.literal("Pastes the copied item payload.")).margins(Insets.of(0, 0, 0, 5));
        layout.child(label);
        layout.child(copyButton);
        layout.child(pasteButton);
        layout.child(buildResetButton(_ -> buttonObject.add("stack", new JsonObject())));
        return layout;
    }

    protected static FlowLayout buildInventoryOnlySetting(JsonObject buttonObject) {
        return new Toggle(
                "Inventory Only",
                buttonObject.get("inventoryOnly").getAsBoolean(),
                false,
                "Hides this inventory button outside of the player inventory screen.",
                b -> buttonObject.addProperty("inventoryOnly", b)
        );
    }

    protected static FlowLayout buildSnapPositionSetting(JsonObject buttonObject) {
        return new Toggle(
                "Snap Position",
                buttonObject.get("snapPosition").getAsBoolean(),
                true,
                "Prevents this button from appearing on top of GUIs by snapping it to the top/bottom of the GUI when needed.",
                b -> buttonObject.addProperty("snapPosition", b)
        );
    }

    protected static FlowLayout buildStyleSetting(JsonObject buttonObject, InventoryButtonWidget widget) {
        return new EnumToggle<>(
                "Style",
                widget.buttonStyle,
                InventoryButtonStyle.Vanilla,
                InventoryButtonStyle.class,
                "The rendering style of this inventory button.",
                s -> buttonObject.addProperty("style", s.name())
        );
    }

    protected static FlowLayout buildBackgroundColorSetting(JsonObject buttonObject, InventoryButtonWidget widget) {
        return new ColorPicker(
                "Background Color",
                widget.buttonColorBackground,
                RenderColor.NF_BLUE.withAlpha(0.25f),
                "The background color of this button. Only applies with the \"Color\" style.",
                c -> buttonObject.addProperty("colorBackground", c.argb())
        );
    }

    protected static FlowLayout buildBorderColorSetting(JsonObject buttonObject, InventoryButtonWidget widget) {
        return new ColorPicker(
                "Border Color",
                widget.buttonColorBorder,
                RenderColor.NF_BLUE,
                "The border color of this button. Only applies with the \"Color\" style.",
                c -> buttonObject.addProperty("colorBorder", c.argb())
        );
    }

    protected static FlowLayout buildBorderHoverColorSetting(JsonObject buttonObject, InventoryButtonWidget widget) {
        return new ColorPicker(
                "Border Hover Color",
                widget.buttonColorBorderHover,
                RenderColor.WHITE,
                "The border color of this button while hovered over. Only applies with the \"Color\" style.",
                c -> buttonObject.addProperty("colorBorderHover", c.argb())
        );
    }

    protected static FlowLayout buildManageSetting(JsonObject buttonObject, Screen previous) {
        return new BigButton("Delete Button", _ -> {
            InventoryButtons.data.value().get("buttons").getAsJsonArray().remove(buttonObject);
            mc.gui.setScreen(previous);
        });
    }
}
