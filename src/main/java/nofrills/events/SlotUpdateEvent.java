package nofrills.events;

import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import nofrills.misc.Utils;

public class SlotUpdateEvent {
    public ClientboundContainerSetSlotPacket packet;
    public ContainerScreen screen;
    public ChestMenu handler;
    public Container inventory;
    public int slotId;
    public Slot slot;
    public ItemStack stack;
    public String title;
    public boolean isFinal;
    public boolean isInventory;

    public SlotUpdateEvent(ClientboundContainerSetSlotPacket packet, ContainerScreen screen, ChestMenu handler, int slotId) {
        this.packet = packet;
        this.screen = screen;
        this.handler = handler;
        this.inventory = handler.getContainer();
        this.slotId = slotId;
        this.slot = this.slotId >= 0 & this.slotId < this.handler.slots.size() ? this.handler.getSlot(this.slotId) : null;
        this.stack = this.inventory.getItem(this.slotId);
        this.title = Utils.toPlain(screen.getTitle());
        this.isFinal = packet.getSlot() == handler.slots.getLast().index;
        this.isInventory = this.stack.equals(ItemStack.EMPTY);
    }

    public boolean isPaginatedMenu(String match) {
        return Utils.getPaginationPattern(this.title).matcher(match).matches();
    }
}
