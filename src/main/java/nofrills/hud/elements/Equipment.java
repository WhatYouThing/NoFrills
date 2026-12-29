package nofrills.hud.elements;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import io.wispforest.owo.ui.component.ItemComponent;
import io.wispforest.owo.ui.component.UIComponents;
import io.wispforest.owo.ui.container.FlowLayout;
import io.wispforest.owo.ui.container.UIContainers;
import io.wispforest.owo.ui.core.*;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import nofrills.config.Config;
import nofrills.config.DataFile;
import nofrills.config.Feature;
import nofrills.config.SettingEnum;
import nofrills.events.SlotBeforeClickEvent;
import nofrills.events.SlotUpdateEvent;
import nofrills.events.TabListUpdateEvent;
import nofrills.hud.HudElement;
import nofrills.hud.ListeningHudElement;
import nofrills.hud.clickgui.settings.EnumToggle;
import nofrills.misc.SkyblockData;
import nofrills.misc.Utils;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static nofrills.Main.mc;

public final class Equipment extends HudElement implements ListeningHudElement {
    public final SettingEnum<Alignment> align = new SettingEnum<>(Alignment.Horizontal, Alignment.class, "align", instance.key());
    private final AtomicReference<String> area = new AtomicReference<>("");
    private final AtomicReference<ItemStack> necklace = new AtomicReference<>(ItemStack.EMPTY);
    private final AtomicReference<ItemStack> cloak = new AtomicReference<>(ItemStack.EMPTY);
    private final AtomicReference<ItemStack> belt = new AtomicReference<>(ItemStack.EMPTY);
    private final AtomicReference<ItemStack> gloves = new AtomicReference<>(ItemStack.EMPTY);
    private final DataFile equipmentCache = Config.getDataFile("EquipmentCache.json");
    private final Pattern wardrobePattern = Utils.getPaginationPattern("Equipment Sets");
    private final Pattern wardrobeButtonPattern = Pattern.compile("Slot (?<slot>[0-9]*): (?<state>Ready|Equipped|Locked)");
    private final Pattern loadoutsPattern = Utils.getPaginationPattern("Loadouts");
    private final Pattern loadoutEquipmentPattern = Pattern.compile("(?:Necklace|Cloak|Belt|Gloves/Bracelet): (?<name>None|.*)");
    private FlowLayout content;
    private Alignment lastAlign;

    public Equipment() {
        super(new Feature("equipmentElement"), "Equipment Display");
        this.content = this.getAlignment(this.align.value());
        this.lastAlign = this.align.value();
        this.layout.alignment(HorizontalAlignment.CENTER, VerticalAlignment.CENTER);
        this.layout.child(this.content);
        this.options = this.getBaseSettings(List.of(
                new EnumToggle<>("Alignment", this.align, "The alignment direction of the element.")
        ));
        this.setDesc("Displays your current/last known equipment.");
    }

    @Override
    public void draw(OwoUIGraphics context, int mouseX, int mouseY, float partialTicks, float delta) {
        if (this.shouldRender()) {
            if (!this.lastAlign.equals(this.align.value())) {
                this.layout.clearChildren();
                this.content = this.getAlignment(this.align.value());
                this.updateEquipment();
                this.layout.child(this.content);
                this.lastAlign = this.align.value();
            }
            super.draw(context, mouseX, mouseY, partialTicks, delta);
        }
    }

    @Override
    public void onClientTick() {
        this.updateEquipment();
    }

    @Override
    public void onHudEditorOpen() {
        this.updateEquipment();
    }

    @Override
    public void onTabListUpdate(TabListUpdateEvent event) {
        String name = event.packet().entries().stream()
                .filter(e -> e.displayName() != null)
                .map(e -> Utils.toPlain(e.displayName()))
                .map(s -> SkyblockData.getAreaPattern().matcher(s))
                .filter(Matcher::matches)
                .findFirst()
                .map(m -> m.group("name"))
                .orElse("");
        if (name.isBlank()) return;
        this.area.set(name);
        List<ItemStack> stacks = this.getLastEquipment().asList().stream()
                .map(Utils::deserializeStack)
                .toList();
        this.equipSet(stacks);
    }

    @Override
    public void onSlotUpdate(SlotUpdateEvent event) {
        if (event.isInventory || event.slot == null) return;
        if (event.title.equals("Stats & Equipment") || this.loadoutsPattern.matcher(event.title).matches()) {
            EquipmentType slotType = this.getTypeFromSlot(event.slotId);
            if (!slotType.equals(EquipmentType.None)) {
                this.equip(slotType, !this.getEquipmentType(event.stack).equals(EquipmentType.None) ? event.stack : ItemStack.EMPTY);
            }
        } else {
            Matcher matcher = this.wardrobePattern.matcher(event.title);
            if (!matcher.matches()) return;
            Matcher buttonMatcher = this.wardrobeButtonPattern.matcher(Utils.toPlain(event.stack.getHoverName()));
            if (buttonMatcher.matches()) {
                int slotNumber = Utils.parseInt(buttonMatcher.group("slot")).orElse(0);
                if (buttonMatcher.group("state").equals("Ready")) {
                    this.equipSlot(slotNumber);
                }
            } else {
                if (!this.isWardrobeSlot(event.stack)) return;
                String id = Utils.getSkyblockId(event.stack);
                String pageGroup = matcher.group("current");
                int page = pageGroup != null ? Utils.parseInt(pageGroup).orElse(1) : 1;
                int slot = (event.slotId % 9) + (page - 1) * 9;
                int index = (int) Math.ceil((event.slotId + 1) / 9.0) - 1;
                if (!this.equipmentCache.has("wardrobe")) {
                    this.equipmentCache.add("wardrobe", new JsonArray());
                }
                while (this.equipmentCache.get("wardrobe").getAsJsonArray().size() - 1 < slot) {
                    this.equipmentCache.get("wardrobe").getAsJsonArray().add(this.getEmptyEquipment());
                }
                JsonArray array = this.equipmentCache.get("wardrobe").getAsJsonArray();
                JsonElement serialized = id.isEmpty() ? new JsonObject() : Utils.serializeStack(event.stack);
                array.get(slot).getAsJsonArray().set(index, serialized);
            }
        }
    }

    @Override
    public void onSlotBeforeClick(SlotBeforeClickEvent event) {
        if (mc.gui.screen() instanceof AbstractContainerScreen<?> container) {
            Slot slot = event.slot();
            if (slot == null) return;
            String title = Utils.toPlain(container.getTitle());
            if (title.equals("Stats & Equipment")) {
                EquipmentType type = this.getEquipmentType(slot.getItem());
                if (!type.equals(EquipmentType.None)) {
                    this.equip(type, event.isInventory ? slot.getItem() : ItemStack.EMPTY);
                }
            } else if (this.loadoutsPattern.matcher(title).matches()) {
                List<String> lines = Utils.getLoreLines(slot.getItem()).stream()
                        .map(this.loadoutEquipmentPattern::matcher)
                        .filter(Matcher::matches)
                        .map(m -> m.group("name"))
                        .map(s -> s != null && !s.equals("None") ? s : "")
                        .toList();
                if (lines.size() == 4 && this.equipmentCache.has("wardrobe")) {
                    for (JsonElement element : this.equipmentCache.get("wardrobe").getAsJsonArray()) {
                        List<ItemStack> stacks = element.getAsJsonArray()
                                .asList()
                                .stream()
                                .map(Utils::deserializeStack)
                                .toList();
                        if (lines.equals(stacks.stream().map(s -> s.isEmpty() ? "" : Utils.toPlain(s.getHoverName())).toList())) {
                            this.equipSet(stacks);
                            return;
                        }
                    }
                }
            } else if (this.wardrobePattern.matcher(title).matches()) {
                Matcher matcher = this.wardrobeButtonPattern.matcher(Utils.toPlain(slot.getItem().getHoverName()));
                if (!matcher.matches()) return;
                int slotNumber = Utils.parseInt(matcher.group("slot")).orElse(0);
                String slotState = matcher.group("state");
                if (slotState.equals("Equipped")) {
                    this.equipSet(List.of(ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY));
                }
                if (slotState.equals("Ready")) {
                    this.equipSlot(slotNumber);
                }
            }
        }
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

    private boolean isWardrobeSlot(ItemStack stack) {
        if (stack.isEmpty()) return false;
        String id = Utils.getSkyblockId(stack);
        if (id.isEmpty() && Items.STAINED_GLASS_PANE.asList().contains(stack.getItem())) {
            return Utils.toPlain(stack.getHoverName()).startsWith("Slot");
        }
        return !id.isEmpty();
    }

    private List<ItemStack> getEquipmentItems() {
        if (this.isEditingHud()) {
            return Stream.of(Items.CHAINMAIL_HELMET, Items.CHAINMAIL_CHESTPLATE, Items.CHAINMAIL_LEGGINGS, Items.CHAINMAIL_BOOTS)
                    .map(Item::getDefaultInstance)
                    .toList();
        }
        return List.of(this.necklace.get(), this.cloak.get(), this.belt.get(), this.gloves.get());
    }

    private JsonArray getEmptyEquipment() {
        JsonArray array = new JsonArray();
        for (int i = 1; i <= 4; i++) {
            array.add(new JsonObject());
        }
        return array;
    }

    private JsonArray getLastEquipment() {
        String key = switch (this.area.get()) {
            case "The Rift" -> "rift";
            case "Safari" -> "safari";
            default -> "last";
        };
        if (!this.equipmentCache.has(key)) {
            this.equipmentCache.add(key, this.getEmptyEquipment());
        }
        return this.equipmentCache.get(key).getAsJsonArray();
    }

    private EquipmentType getEquipmentType(ItemStack stack) {
        if (stack.isEmpty() || Utils.getSkyblockId(stack).isEmpty()) {
            return EquipmentType.None;
        }
        return Utils.getSkyBlockCategory(stack).map(m -> switch (m.group("category")) {
            case "NECKLACE" -> EquipmentType.Necklace;
            case "CLOAK" -> EquipmentType.Cloak;
            case "BELT" -> EquipmentType.Belt;
            case "GLOVES", "BRACELET" -> EquipmentType.Gloves;
            default -> EquipmentType.None;
        }).orElse(EquipmentType.None);
    }

    private Optional<Integer> getTypeIndex(EquipmentType type) {
        return switch (type) {
            case Necklace -> Optional.of(0);
            case Cloak -> Optional.of(1);
            case Belt -> Optional.of(2);
            case Gloves -> Optional.of(3);
            default -> Optional.empty();
        };
    }

    private Optional<AtomicReference<ItemStack>> getTypeReference(EquipmentType type) {
        return switch (type) {
            case Necklace -> Optional.of(this.necklace);
            case Cloak -> Optional.of(this.cloak);
            case Belt -> Optional.of(this.belt);
            case Gloves -> Optional.of(this.gloves);
            default -> Optional.empty();
        };
    }

    private EquipmentType getTypeFromSlot(int slot) {
        return switch (slot) {
            case 10 -> EquipmentType.Necklace;
            case 19 -> EquipmentType.Cloak;
            case 28 -> EquipmentType.Belt;
            case 37 -> EquipmentType.Gloves;
            default -> EquipmentType.None;
        };
    }

    private void equip(EquipmentType type, ItemStack stack) {
        this.getTypeIndex(type).ifPresent(i -> this.getLastEquipment().set(i, Utils.serializeStack(stack)));
        this.getTypeReference(type).ifPresent(r -> r.set(stack));
    }

    private void equipSet(List<ItemStack> stacks) {
        this.equip(EquipmentType.Necklace, stacks.getFirst());
        this.equip(EquipmentType.Cloak, stacks.get(1));
        this.equip(EquipmentType.Belt, stacks.get(2));
        this.equip(EquipmentType.Gloves, stacks.get(3));
    }

    private void equipSlot(int slot) {
        this.equipSet(this.equipmentCache.get("wardrobe").getAsJsonArray().get(slot - 1).getAsJsonArray()
                .asList()
                .stream()
                .map(Utils::deserializeStack)
                .toList());
    }

    private void updateEquipment() {
        List<ItemStack> equipment = this.getEquipmentItems();
        List<UIComponent> children = this.content.children();
        for (int i = 0; i <= 3; i++) {
            ((ItemComponent) children.get(i)).stack(equipment.get(i));
        }
    }

    public enum Alignment {
        Horizontal,
        Vertical
    }

    public enum EquipmentType {
        Necklace,
        Cloak,
        Belt,
        Gloves,
        None
    }
}
