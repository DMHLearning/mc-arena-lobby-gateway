package dev.denismasterherobrine.finale.arenalobbygateway;

import dev.denismasterherobrine.finale.arenalobbygateway.command.ArenaCommand;
import dev.denismasterherobrine.finale.arenalobbygateway.config.ConfigManager;
import dev.denismasterherobrine.finale.arenalobbygateway.gui.ArenaPresetGui;
import dev.denismasterherobrine.finale.arenalobbygateway.gui.GuiListener;
import dev.denismasterherobrine.finale.arenalobbygateway.messaging.LobbyInboundListener;
import dev.denismasterherobrine.finale.arenalobbygateway.messaging.LobbyOutboundMessenger;
import dev.denismasterherobrine.finale.arenalobbygateway.messaging.MatchmakerChannels;
import dev.denismasterherobrine.finale.arenalobbygateway.queue.PlayerQueueState;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;

public final class ArenaLobbyGateway extends JavaPlugin implements Listener {

    private ConfigManager configManager;
    private PlayerQueueState queueState;
    private LobbyOutboundMessenger outboundMessenger;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        configManager = new ConfigManager(getConfig(), getLogger());

        queueState = new PlayerQueueState();
        outboundMessenger = new LobbyOutboundMessenger(this);

        ArenaPresetGui gui = new ArenaPresetGui(configManager.getPresets(), queueState);
        LobbyInboundListener inboundListener = new LobbyInboundListener(queueState, getLogger());
        GuiListener guiListener = new GuiListener(configManager, queueState, outboundMessenger, gui);

        // Register outgoing channel (Paper to Velocity)
        getServer().getMessenger().registerOutgoingPluginChannel(this, MatchmakerChannels.CHANNEL_JOIN);

        // Register incoming channel (Velocity to Paper)
        getServer().getMessenger().registerIncomingPluginChannel(
                this, MatchmakerChannels.CHANNEL_RESPONSE, inboundListener);

        // Register event listeners
        getServer().getPluginManager().registerEvents(guiListener, this);
        getServer().getPluginManager().registerEvents(this, this);

        // Register /arena command
        var cmd = getCommand("arena");
        if (cmd != null) {
            cmd.setExecutor(new ArenaCommand(gui));
        } else {
            getLogger().severe("Command 'arena' not found in plugin.yml!");
        }

        getLogger().info("ArenaLobbyGateway enabled — " + configManager.getPresets().size() + " preset(s) loaded.");
    }

    @Override
    public void onDisable() {
        // Send LEAVE_QUEUE for every queued player so the matchmaker cleans up
        for (Player player : getServer().getOnlinePlayers()) {
            if (queueState.isQueued(player.getUniqueId())) {
                outboundMessenger.sendLeaveQueue(player);
            }
        }

        getServer().getMessenger().unregisterOutgoingPluginChannel(this, MatchmakerChannels.CHANNEL_JOIN);
        getServer().getMessenger().unregisterIncomingPluginChannel(this, MatchmakerChannels.CHANNEL_RESPONSE);

        getLogger().info("ArenaLobbyGateway disabled.");
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        if (queueState.isQueued(player.getUniqueId())) {
            outboundMessenger.sendLeaveQueue(player);
            queueState.dequeue(player.getUniqueId());
        }
    }
}
