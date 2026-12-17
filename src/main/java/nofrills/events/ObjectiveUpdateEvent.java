package nofrills.events;

import net.minecraft.network.protocol.game.ClientboundSetObjectivePacket;

public record ObjectiveUpdateEvent(ClientboundSetObjectivePacket packet) {
}
