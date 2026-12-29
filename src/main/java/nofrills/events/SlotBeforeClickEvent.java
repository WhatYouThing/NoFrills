package nofrills.events;

import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;

public final class SlotBeforeClickEvent extends Cancellable {
    public int containerId;
    public int slotNum;
    public int buttonNum;
    public ContainerInput containerInput;
    public AbstractContainerMenu menu;
    public boolean isInventory;

    public SlotBeforeClickEvent(int containerId, int slotNum, int buttonNum, ContainerInput containerInput, AbstractContainerMenu menu) {
        this.setCancelled(false);
        this.containerId = containerId;
        this.slotNum = slotNum;
        this.buttonNum = buttonNum;
        this.containerInput = containerInput;
        this.menu = menu;
        this.isInventory = menu instanceof ChestMenu chestMenu && slotNum >= chestMenu.getRowCount() * 9;
    }

    public Slot slot() {
        if (this.slotNum < 0 || this.slotNum >= this.menu.slots.size()) {
            return null;
        }
        return this.menu.getSlot(this.slotNum);
    }
}
