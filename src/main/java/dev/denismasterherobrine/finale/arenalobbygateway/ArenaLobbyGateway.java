package dev.denismasterherobrine.finale.arenalobbygateway;

import dev.denismasterherobrine.finale.arenalobbygateway.command.ArenaCommand;
import dev.denismasterherobrine.finale.arenalobbygateway.config.ConfigManager;
import dev.denismasterherobrine.finale.arenalobbygateway.gui.ArenaPresetGui;
import dev.denismasterherobrine.finale.arenalobbygateway.gui.GuiListener;
import dev.denismasterherobrine.finale.arenalobbygateway.messaging.LobbyInboundListener;
import dev.denismasterherobrine.finale.arenalobbygateway.messaging.LobbyOutboundMessenger;
import dev.denismasterherobrine.finale.arenalobbygateway.messaging.MatchmakerChannels;
import dev.denismasterherobrine.finale.arenalobbygateway.queue.PlayerQueueState;
import dev.denismasterherobrine.finale.arenalobbygateway.queue.QueueAdmissionGate;
import dev.denismasterherobrine.finale.arenalobbygateway.supervisor.SupervisorRelayServer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.util.logging.Level;

public final class ArenaLobbyGateway extends JavaPlugin implements Listener {

    private ConfigManager configManager;
    private PlayerQueueState queueState;
    private QueueAdmissionGate admissionGate;
    private LobbyOutboundMessenger outboundMessenger;
    private SupervisorRelayServer supervisorRelay;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        configManager = new ConfigManager(getConfig(), getLogger());

        queueState = new PlayerQueueState();
        admissionGate = new QueueAdmissionGate();
        outboundMessenger = new LobbyOutboundMessenger(this, admissionGate);

        ArenaPresetGui gui = new ArenaPresetGui(configManager.getPresets(), queueState);
        LobbyInboundListener inboundListener = new LobbyInboundListener(queueState, getLogger());
        GuiListener guiListener = new GuiListener(configManager, queueState, outboundMessenger, gui);

        getServer().getMessenger().registerOutgoingPluginChannel(this, MatchmakerChannels.CHANNEL_JOIN);

        getServer().getMessenger().registerIncomingPluginChannel(
                this, MatchmakerChannels.CHANNEL_RESPONSE, inboundListener);

        getServer().getPluginManager().registerEvents(guiListener, this);
        getServer().getPluginManager().registerEvents(this, this);

        var cmd = getCommand("arena");
        if (cmd != null) {
            cmd.setExecutor(new ArenaCommand(gui, admissionGate));
        } else {
            getLogger().severe("Command 'arena' not found in plugin.yml!");
        }

        if (getConfig().getBoolean("supervisor-relay.enabled", false)) {
            String bindHost = getConfig().getString("supervisor-relay.bind-host", "127.0.0.1");
            int relayPort = getConfig().getInt("supervisor-relay.port", 9848);
            String token = getConfig().getString("supervisor-relay.bearer-token", "");
            supervisorRelay = new SupervisorRelayServer(this, admissionGate, bindHost, relayPort, token);
            try {
                supervisorRelay.start();
            } catch (IOException e) {
                getLogger().log(Level.SEVERE, "Failed to start lobby supervisor relay", e);
                supervisorRelay = null;
            }
        }

        getLogger().info("ArenaLobbyGateway enabled — " + configManager.getPresets().size() + " preset(s) loaded.");
    }

    @Override
    public void onDisable() {
        if (supervisorRelay != null) {
            supervisorRelay.stop();
            supervisorRelay = null;
        }
        for (Player player : getServer().getOnlinePlayers()) {
            if (queueState.isQueued(player.getUniqueId())) {
                outboundMessenger.sendLeaveQueue(player);
            }
        }

        getServer().getMessenger().unregisterOutgoingPluginChannel(this, MatchmakerChannels.CHANNEL_JOIN);
        getServer().getMessenger().unregisterIncomingPluginChannel(this, MatchmakerChannels.CHANNEL_RESPONSE);

        getLogger().info("ArenaLobbyGateway disabled.");
    }

    public PlayerQueueState getQueueState() {
        return queueState;
    }

    public QueueAdmissionGate getAdmissionGate() {
        return admissionGate;
    }

    public LobbyOutboundMessenger getOutboundMessenger() {
        return outboundMessenger;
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
