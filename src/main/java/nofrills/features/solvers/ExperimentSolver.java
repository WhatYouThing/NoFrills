package nofrills.features.solvers;

import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import nofrills.config.Feature;
import nofrills.config.SettingBool;
import nofrills.config.SettingColor;
import nofrills.events.EventListener;
import nofrills.events.ScreenOpenEvent;
import nofrills.events.SlotClickEvent;
import nofrills.events.SlotUpdateEvent;
import nofrills.misc.RenderColor;
import nofrills.misc.SlotOptions;
import nofrills.misc.Utils;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

import static nofrills.Main.mc;

@EventListener
public class ExperimentSolver {
    public static final Feature instance = new Feature("experimentSolver");

    public static final SettingBool chronomatron = new SettingBool(false, "chronomatron", instance.key());
    public static final SettingBool ultrasequencer = new SettingBool(false, "ultrasequencer", instance.key());
    public static final SettingBool superpairs = new SettingBool(false, "superpairs", instance.key());
    public static final SettingColor superColorMatched = new SettingColor(RenderColor.fromHex(0x00ff00, 0.5f), "superColorMatched", instance);
    public static final SettingColor superColorMatch = new SettingColor(RenderColor.fromHex(0xffff00, 0.5f), "superColorMatch", instance);
    public static final SettingColor superColorPowerup = new SettingColor(RenderColor.fromHex(0xff00ff, 0.5f), "superColorPowerup", instance);

    private static final List<Solution> chronoSolution = new ArrayList<>();
    private static final List<Solution> ultraSolution = new ArrayList<>();
    private static final ItemStack chronoFill = Items.STAINED_GLASS.lightGray().getDefaultInstance();
    private static Solution superSolution = new Solution();
    private static boolean rememberPhase = true;

    private static void updatePhase(ItemStack stack) {
        Item item = stack.getItem();
        if (!rememberPhase && item.equals(Items.GLOWSTONE)) {
            rememberPhase = true;
        }
        if (rememberPhase && item.equals(Items.CLOCK)) {
            rememberPhase = false;
        }
    }

    public static ExperimentType getExperimentType() {
        if (mc.gui.screen() instanceof ContainerScreen container && Utils.isOnPrivateIsland()) {
            String title = container.getTitle().getString();
            if (title.startsWith("Chronomatron (")) return ExperimentType.Chronomatron;
            if (title.startsWith("Ultrasequencer (")) return ExperimentType.Ultrasequencer;
            if (title.startsWith("Superpairs (")) return ExperimentType.Superpairs;
        }
        return ExperimentType.None;
    }

    private static boolean isStatus(ItemStack stack) {
        Item item = stack.getItem();
        String name = Utils.toPlain(stack.getHoverName());
        return item.equals(Items.CLOCK)
                || item.equals(Items.BOOKSHELF)
                || (item.equals(Items.GLOWSTONE) && !name.equals("Enchanted Book"))
                || item.equals(Items.CAULDRON);
    }

    private static boolean isDye(ItemStack stack) {
        Item item = stack.getItem();
        return item instanceof DyeItem
                || item.equals(Items.INK_SAC)
                || item.equals(Items.BONE_MEAL)
                || item.equals(Items.LAPIS_LAZULI)
                || item.equals(Items.COCOA_BEANS);
    }

    private static boolean isPowerup(ItemStack stack) {
        for (String line : Utils.getLoreLines(stack)) {
            if (Utils.toLower(line).contains("powerup")) {
                return true;
            }
        }
        return false;
    }

    private static boolean isTerracotta(ItemStack stack) {
        return Items.DYED_TERRACOTTA.asList().contains(stack.getItem());
    }

    private static boolean isStainedGlass(ItemStack stack) {
        return Items.STAINED_GLASS.asList().contains(stack.getItem());
    }

    private static boolean isStainedGlassPane(ItemStack stack) {
        return Items.STAINED_GLASS_PANE.asList().contains(stack.getItem());
    }

    private static void showChronoSolution(AbstractContainerMenu menu) {
        if (!chronoSolution.isEmpty()) {
            Solution first = chronoSolution.getFirst();
            for (Slot solution : first.slots) {
                SlotOptions.setSpoofed(solution, SlotOptions.FIRST);
                SlotOptions.setDisabled(solution, false);
            }
            if (chronoSolution.size() > 1) {
                for (Slot solution : chronoSolution.get(1).slots) {
                    if (first.slots.stream().noneMatch(slot -> slot.index == solution.index)) {
                        SlotOptions.setSpoofed(solution, SlotOptions.SECOND);
                        SlotOptions.setDisabled(solution, true);
                    }
                }
            }
            List<Slot> solved = chronoSolution.subList(0, Math.min(chronoSolution.size(), 2)).stream()
                    .flatMap(s -> s.slots.stream())
                    .toList();
            Utils.getContainerSlots(menu).stream()
                    .filter(s -> solved.stream().noneMatch(slot -> s.index == slot.index))
                    .filter(s -> isStainedGlass(s.getItem()) || isTerracotta(s.getItem()))
                    .forEach(s -> SlotOptions.setSpoofed(s, chronoFill));
        } else {
            SlotOptions.clearSpoofed();
        }
    }

    private static void showUltraSolution() {
        if (!ultraSolution.isEmpty()) {
            Solution first = ultraSolution.getFirst();
            SlotOptions.setSpoofed(first.slot, SlotOptions.stackWithCount(SlotOptions.FIRST, first.stack.getCount()));
            SlotOptions.setDisabled(first.slot, false);
        }
        if (ultraSolution.size() > 1) {
            Solution second = ultraSolution.get(1);
            SlotOptions.setSpoofed(second.slot, SlotOptions.stackWithCount(SlotOptions.SECOND, second.stack.getCount()));
            SlotOptions.setDisabled(second.slot, true);
        }
    }

    private static boolean matchSuperStacks(ItemStack first, ItemStack second) {
        return first.getItem().equals(second.getItem())
                && first.getHoverName().getString().equals(second.getHoverName().getString())
                && first.getCount() == second.getCount()
                && Objects.equals(Utils.getTexturePayload(first).orElse(""), Utils.getTexturePayload(second).orElse(""));
    }

    @EventHandler
    private static void onSlotUpdate(SlotUpdateEvent event) {
        if (!instance.isActive() || event.isInventory || event.slot == null) {
            return;
        }
        ExperimentType experimentType = getExperimentType();
        if (experimentType.equals(ExperimentType.None)) {
            return;
        }
        Item item = event.stack.getItem();
        updatePhase(event.stack);
        if (chronomatron.value() && experimentType.equals(ExperimentType.Chronomatron)) {
            if (rememberPhase) {
                for (Slot slot : Utils.getContainerSlots(event.handler)) {
                    SlotOptions.setDisabled(slot, true);
                }
                if (isTerracotta(event.stack)) {
                    if (chronoSolution.isEmpty()) {
                        chronoSolution.add(new Solution(new ArrayList<>()));
                    }
                    chronoSolution.getLast().slots.add(event.slot);
                } else if (isStainedGlass(event.stack)) {
                    if (!chronoSolution.isEmpty() && chronoSolution.getLast().slots.stream().anyMatch(slot -> slot.index == event.slotId)) {
                        chronoSolution.add(new Solution(new ArrayList<>()));
                    }
                }
            } else {
                if (isStatus(event.stack)) {
                    return;
                }
                showChronoSolution(event.handler);
            }
        }
        if (ultrasequencer.value() && experimentType.equals(ExperimentType.Ultrasequencer)) {
            if (item.equals(Items.CLOCK)) {
                ultraSolution.sort(Comparator.comparingInt(s -> s.stack.getCount()));
                for (Solution solution : ultraSolution) {
                    SlotOptions.setSpoofed(solution.slot, SlotOptions.stackWithCount(SlotOptions.SOLID_BACKGROUND, solution.stack.getCount()));
                    SlotOptions.setDisabled(solution.slot, true);
                }
                showUltraSolution();
            } else if (item.equals(Items.GLOWSTONE)) {
                List<Solution> solution = new ArrayList<>();
                SlotOptions.clearSpoofed();
                SlotOptions.clearDisabled();
                for (Slot slot : Utils.getContainerSlots(event.handler)) {
                    SlotOptions.setDisabled(slot, true);
                    if (isDye(slot.getItem())) {
                        solution.add(new Solution(slot.getItem(), slot));
                    }
                }
                ultraSolution.clear();
                ultraSolution.addAll(solution);
            }
        }
        if (superpairs.value() && experimentType.equals(ExperimentType.Superpairs) && !isStatus(event.stack)) {
            if (isPowerup(event.stack)) {
                SlotOptions.setBackground(event.slot, superColorPowerup.value());
                return;
            }
            if (!isStainedGlass(event.stack) && !isStainedGlassPane(event.stack) && !item.equals(Items.AIR)) {
                if (superSolution.slot != null && superSolution.slot != event.slot) {
                    if (matchSuperStacks(event.stack, superSolution.slot.getItem())) {
                        SlotOptions.setBackground(event.slot, superColorMatched.value());
                        SlotOptions.setBackground(superSolution.slot, superColorMatched.value());
                    }
                }
                for (Map.Entry<Slot, ItemStack> solution : superSolution.rewards.entrySet()) {
                    if (!SlotOptions.hasBackground(event.slot) && !event.slot.equals(solution.getKey()) && matchSuperStacks(event.stack, solution.getValue())) {
                        SlotOptions.setBackground(event.slot, superColorMatch.value());
                        SlotOptions.setBackground(solution.getKey(), superColorMatch.value());
                    }
                }
                superSolution.rewards.put(event.slot, event.stack);
                superSolution.slot = event.slot;
                SlotOptions.setSpoofed(event.slot, event.stack);
            }
        }
    }

    @EventHandler
    private static void onClickSlot(SlotClickEvent event) {
        if (instance.isActive() && event.slotId >= 0) {
            ExperimentType type = getExperimentType();
            int slotId = event.slotId;
            if (chronomatron.value() && type.equals(ExperimentType.Chronomatron) && !rememberPhase) {
                if (!chronoSolution.isEmpty()) {
                    Solution first = chronoSolution.getFirst();
                    if (first.slots.stream().anyMatch(slot -> slot.index == slotId)) {
                        for (Slot slot : first.slots) {
                            SlotOptions.clearSpoofed(slot);
                            SlotOptions.setDisabled(slot, true);
                        }
                        chronoSolution.removeFirst();
                    }
                }
                showChronoSolution(event.handler);
            }
            if (ultrasequencer.value() && type.equals(ExperimentType.Ultrasequencer) && !rememberPhase) {
                if (!ultraSolution.isEmpty()) {
                    if (ultraSolution.getFirst().slot.index == slotId) {
                        Solution first = ultraSolution.getFirst();
                        SlotOptions.setSpoofed(first.slot, SlotOptions.stackWithCount(SlotOptions.SOLID_BACKGROUND, first.stack.getCount()));
                        SlotOptions.setDisabled(first.slot, true);
                        ultraSolution.removeFirst();
                    }
                }
                showUltraSolution();
            }
        }
    }

    @EventHandler
    private static void onScreen(ScreenOpenEvent event) {
        rememberPhase = true;
        chronoSolution.clear();
        ultraSolution.clear();
        superSolution = new Solution();
    }

    public enum ExperimentType {
        Chronomatron,
        Ultrasequencer,
        Superpairs,
        None
    }

    private static class Solution {
        public ExperimentType type;
        public ItemStack stack;
        public Slot slot;
        public List<Slot> slots;
        public ConcurrentHashMap<Slot, ItemStack> rewards;

        public Solution(ItemStack stack, Slot slot) {
            this.type = ExperimentType.Ultrasequencer;
            this.stack = stack;
            this.slot = slot;
        }

        public Solution(List<Slot> slots) {
            this.type = ExperimentType.Chronomatron;
            this.slots = slots;
        }

        public Solution() {
            this.type = ExperimentType.Superpairs;
            this.rewards = new ConcurrentHashMap<>();
            this.slot = null;
        }
    }
}
