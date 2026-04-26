package dev.denismasterherobrine.finale.arenalobbygateway.messaging;

import dev.denismasterherobrine.finale.arenalobbygateway.queue.QueueAdmissionGate;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Sends outbound Plugin Messaging packets from the lobby to the Velocity proxy
 * (arena-matchmaker) on the {@code arenamatchmaker:join} channel.
 */
public class LobbyOutboundMessenger {

    private final JavaPlugin plugin;
    private final QueueAdmissionGate gate;
    private volatile double dropProbability;
    private volatile boolean channelClosed;

    public LobbyOutboundMessenger(JavaPlugin plugin, QueueAdmissionGate gate) {
        this.plugin = plugin;
        this.gate = gate;
    }

    /**
     * @return true if the JOIN_QUEUE was dispatched, false if it was rejected by
     * the admission gate or by an active chaos fault. The caller should NOT update
     * its local queue bookkeeping when this returns false.
     */
    public boolean sendJoinQueue(Player player, String mode) {
        if (gate != null && !gate.isOpen()) {
            plugin.getLogger().info("Refused JOIN_QUEUE for " + player.getName() + " — admission gate closed");
            return false;
        }
        if (channelClosed) {
            plugin.getLogger().warning("Refused JOIN_QUEUE for " + player.getName() + " — chaos: channel closed");
            return false;
        }
        if (dropProbability > 0.0 && Math.random() < dropProbability) {
            plugin.getLogger().warning("Dropped JOIN_QUEUE for " + player.getName() + " — chaos: packet loss");
            return false;
        }
        byte[] payload = MatchmakerChannels.buildJoinQueue(player.getUniqueId(), mode);
        player.sendPluginMessage(plugin, MatchmakerChannels.CHANNEL_JOIN, payload);
        plugin.getLogger().fine("Sent JOIN_QUEUE for " + player.getName() + " mode=" + mode);
        return true;
    }

    /**
     * Removes the player from any active queue they are in. LEAVE_QUEUE is never
     * gated — even when admission is paused, players must be able to exit cleanly.
     */
    public void sendLeaveQueue(Player player) {
        if (channelClosed) {
            plugin.getLogger().warning("LEAVE_QUEUE for " + player.getName() + " skipped — chaos: channel closed");
            return;
        }
        byte[] payload = MatchmakerChannels.buildLeaveQueue(player.getUniqueId());
        player.sendPluginMessage(plugin, MatchmakerChannels.CHANNEL_JOIN, payload);
        plugin.getLogger().fine("Sent LEAVE_QUEUE for " + player.getName());
    }

    /** Chaos-only setters, used by lg_09 / lg_14 scenarios. */
    public void setChaosDropProbability(double probability) {
        this.dropProbability = Math.max(0.0, Math.min(1.0, probability));
    }

    public void setChaosChannelClosed(boolean closed) {
        this.channelClosed = closed;
    }
}
