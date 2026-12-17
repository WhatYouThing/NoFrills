package nofrills.events;

import net.minecraft.network.protocol.game.ClientboundSetPlayerTeamPacket;

public record ScoreboardUpdateEvent(ClientboundSetPlayerTeamPacket packet) {
}
