package nofrills.events;

import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;

public record TabListUpdateEvent(ClientboundPlayerInfoUpdatePacket packet) {
}
