package nofrills.features.general.inventorybuttons;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.mojang.blaze3d.platform.InputConstants;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import nofrills.config.Feature;
import nofrills.config.SettingInt;
import nofrills.config.SettingJson;
import nofrills.config.SettingKeybind;
import nofrills.events.EventListener;
import nofrills.events.InputEvent;
import nofrills.misc.RenderColor;
import nofrills.misc.Utils;
import org.apache.commons.lang3.tuple.Pair;

import java.util.List;
import java.util.Optional;

import static nofrills.Main.mc;

@EventListener
public class InventoryButtons {
    public static final Feature instance = new Feature("inventoryButtons");

    public static final SettingJson data = new SettingJson(new JsonObject(), "data", instance);
    public static final SettingKeybind manageKey = new SettingKeybind(InputConstants.UNKNOWN, "addButtonKey", instance);
    public static final SettingInt gridPrecision = new SettingInt(5, "gridPrecision", instance);

    public static void addWidgets(AbstractContainerScreen<?> container) {
        if (!data.value().has("buttons") || container instanceof CreativeModeInventoryScreen) {
            return;
        }
        for (JsonElement element : data.value().get("buttons").getAsJsonArray()) {
            JsonObject button = fillDefaults(element.getAsJsonObject());
            if (button.get("inventoryOnly").getAsBoolean() && !(container instanceof InventoryScreen)) {
                continue;
            }
            container.addRenderableWidget(InventoryButtonWidget.of(button, container));
        }
    }

    private static JsonObject fillDefaults(JsonObject object) {
        List<Pair<String, JsonElement>> values = List.of(
                Pair.of("x", new JsonPrimitive((mc.mouseHandler.getScaledXPos(mc.getWindow()) - 10) / mc.getWindow().getGuiScaledWidth())),
                Pair.of("y", new JsonPrimitive((mc.mouseHandler.getScaledYPos(mc.getWindow()) - 10) / mc.getWindow().getGuiScaledHeight())),
                Pair.of("uniform", new JsonPrimitive(true)),
                Pair.of("scaleX", new JsonPrimitive(1.0)),
                Pair.of("scaleY", new JsonPrimitive(1.0)),
                Pair.of("command", new JsonPrimitive("")),
                Pair.of("tooltip", new JsonPrimitive("Inventory Button")),
                Pair.of("stack", new JsonObject()),
                Pair.of("inventoryOnly", new JsonPrimitive(false)),
                Pair.of("snapPosition", new JsonPrimitive(true)),
                Pair.of("style", new JsonPrimitive(InventoryButtonStyle.Vanilla.name())),
                Pair.of("colorBackground", new JsonPrimitive(RenderColor.NF_BLUE.withAlpha(0.25f).argb())),
                Pair.of("colorBorder", new JsonPrimitive(RenderColor.NF_BLUE.argb())),
                Pair.of("colorBorderHover", new JsonPrimitive(RenderColor.WHITE.argb()))
        );
        if (object.has("model")) {
            String itemId = object.get("itemId").getAsString();
            String customModel = object.get("customModel").getAsString();
            String textures = object.get("textures").getAsString();
            ItemStack stack = BuiltInRegistries.ITEM.getValue(Identifier.tryParse(object.get("model").getAsString())).getDefaultInstance().copy();
            if (stack.is(Items.PLAYER_HEAD) && !textures.isEmpty()) {
                stack.set(DataComponents.PROFILE, Utils.toResolvableProfile(textures));
            }
            if (!itemId.isEmpty()) {
                CompoundTag tag = new CompoundTag();
                tag.put("id", StringTag.valueOf(itemId));
                stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
            }
            if (!customModel.isEmpty()) {
                stack.set(DataComponents.ITEM_MODEL, Identifier.tryParse(customModel));
            }
            stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, object.get("glint").getAsBoolean());
            object.remove("model");
            object.remove("itemId");
            object.remove("customModel");
            object.remove("textures");
            object.remove("glint");
            object.add("stack", Utils.serializeStack(stack));
        }
        for (Pair<String, JsonElement> value : values) {
            if (!object.has(value.getKey())) {
                object.add(value.getKey(), value.getValue());
            }
        }
        return object;
    }

    @EventHandler
    private static void onInput(InputEvent event) {
        if (instance.isActive() && mc.gui.screen() instanceof AbstractContainerScreen<?> container && event.isKey(manageKey)) {
            Optional<InventoryButtonWidget> hoveredWidget = container.renderables
                    .stream()
                    .filter(renderable -> renderable instanceof InventoryButtonWidget button && button.isHovered())
                    .map(renderable -> (InventoryButtonWidget) renderable)
                    .findFirst();
            Slot hoveredSlot = Utils.getFocusedSlot();
            if (event.action == InputConstants.PRESS) {
                if (hoveredWidget.isPresent()) {
                    InventoryButtonWidget widget = hoveredWidget.get();
                    if (widget.unlockPosition) {
                        Utils.infoRaw(Component.literal("Button positioning locked.").withStyle(ChatFormatting.YELLOW));
                        Utils.playSound(SoundEvents.NOTE_BLOCK_PLING, 1.0f, 0.0f);
                    } else {
                        Utils.infoRaw(Component.literal("Button positioning unlocked.").withStyle(ChatFormatting.GREEN)
                                .append(Component.literal("\n- Left Click: Drag button.").withStyle(ChatFormatting.GRAY))
                                .append(Component.literal("\n- Shift + Left Click: Drag button and snap to grid.").withStyle(ChatFormatting.GRAY))
                                .append(Component.literal("\n- Alt + Left Click: Resize button.").withStyle(ChatFormatting.GRAY))
                        );
                        Utils.playSound(SoundEvents.NOTE_BLOCK_PLING, 1.0f, 1.0f);
                    }
                    widget.unlockPosition = !widget.unlockPosition;
                } else if (hoveredSlot != null) {
                    mc.keyboardHandler.setClipboard(Utils.serializeStack(hoveredSlot.getItem()).toString());
                    Utils.infoRaw(Component.literal("Item copied to clipboard.").withStyle(ChatFormatting.GREEN)
                            .append(Component.literal("\n- Paste the item to a button by clicking the \"Paste Item\" option.")
                                    .withStyle(ChatFormatting.GRAY)
                            )
                    );
                    Utils.playSound(SoundEvents.NOTE_BLOCK_PLING, 1.0f, 1.0f);
                } else {
                    data.edit(object -> {
                        if (!object.has("buttons")) {
                            object.add("buttons", new JsonArray());
                        }
                        JsonObject obj = fillDefaults(new JsonObject());
                        object.get("buttons").getAsJsonArray().add(obj);
                        container.addRenderableWidget(InventoryButtonWidget.of(obj, container));
                    });
                    Utils.infoRaw(Component.literal("Created new inventory button.").withStyle(ChatFormatting.GREEN));
                    Utils.playSound(SoundEvents.NOTE_BLOCK_PLING, 1.0f, 1.0f);
                }
            }
            event.cancel();
        }
    }
}