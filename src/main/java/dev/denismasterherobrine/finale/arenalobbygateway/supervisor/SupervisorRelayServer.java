package dev.denismasterherobrine.finale.arenalobbygateway.supervisor;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import dev.denismasterherobrine.finale.arenalobbygateway.event.SupervisorActionAppliedEvent;
import dev.denismasterherobrine.finale.arenalobbygateway.queue.QueueAdmissionGate;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Level;

/**
 * Loopback HTTP relay used by the Go arena-bridge to apply lobby-scoped actions
 * (PAUSE_NEW_SESSIONS / RESUME_SESSIONS).
 */
public final class SupervisorRelayServer {

    private static final Gson GSON = new Gson();

    private final JavaPlugin plugin;
    private final QueueAdmissionGate gate;
    private final String bindHost;
    private final int port;
    private final String bearerToken;

    private HttpServer httpServer;

    public SupervisorRelayServer(JavaPlugin plugin, QueueAdmissionGate gate,
                                 String bindHost, int port, String bearerToken) {
        this.plugin = plugin;
        this.gate = gate;
        this.bindHost = bindHost;
        this.port = port;
        this.bearerToken = bearerToken == null ? "" : bearerToken.trim();
    }

    public void start() throws IOException {
        InetSocketAddress addr = new InetSocketAddress(bindHost, port);
        httpServer = HttpServer.create(addr, 0);
        httpServer.createContext("/v1/execute", this::handleExecute);
        httpServer.setExecutor(r -> {
            try {
                r.run();
            } catch (Exception e) {
                plugin.getLogger().log(Level.WARNING, "lobby supervisor relay task failed", e);
            }
        });
        httpServer.start();
        plugin.getLogger().info("Lobby supervisor relay listening on http://" + bindHost + ":" + port + "/v1/execute");
    }

    public void stop() {
        if (httpServer != null) {
            httpServer.stop(1);
            httpServer = null;
        }
    }

    private void handleExecute(HttpExchange ex) throws IOException {
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            ex.sendResponseHeaders(405, -1);
            return;
        }
        if (!authorize(ex)) {
            byte[] denied = "{\"success\":false,\"message\":\"unauthorized\"}".getBytes(StandardCharsets.UTF_8);
            ex.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
            ex.sendResponseHeaders(401, denied.length);
            ex.getResponseBody().write(denied);
            ex.close();
            return;
        }

        JsonObject body;
        try (var reader = new InputStreamReader(ex.getRequestBody(), StandardCharsets.UTF_8)) {
            body = GSON.fromJson(reader, JsonObject.class);
        } catch (Exception e) {
            writeJson(ex, 400, false, "invalid JSON: " + e.getMessage(), true);
            return;
        }
        if (body == null) {
            writeJson(ex, 400, false, "empty body", true);
            return;
        }

        String commandId = jsonString(body, "command_id");
        String actionType = jsonString(body, "action_type");
        String target = jsonString(body, "target");
        Map<String, String> parameters = parseParameters(body);

        if (actionType.isEmpty()) {
            writeJson(ex, 400, false, "missing action_type", true);
            return;
        }

        plugin.getLogger().info(() -> "[LobbyRelay] recv command_id=" + commandId + " action=" + actionType
                + " target=" + target + " params=" + parameters);

        Result r = switch (actionType) {
            case "PAUSE_NEW_SESSIONS" -> {
                gate.close();
                yield Result.ok("PAUSE_NEW_SESSIONS: queue admission closed");
            }
            case "RESUME_SESSIONS" -> {
                gate.openGate();
                yield Result.ok("RESUME_SESSIONS: queue admission opened");
            }
            default -> Result.notImplemented("action not implemented on lobby relay: " + actionType);
        };

        if (r.implemented) {
            try {
                Bukkit.getPluginManager().callEvent(new SupervisorActionAppliedEvent(
                        commandId, actionType, target, r.success, r.message, parameters));
            } catch (Exception eventEx) {
                plugin.getLogger().log(Level.WARNING,
                        "[LobbyRelay] failed to dispatch SupervisorActionAppliedEvent", eventEx);
            }
        }

        int status = r.implemented ? 200 : 501;
        writeJson(ex, status, r.success, r.message, r.implemented, commandId);
    }

    private boolean authorize(HttpExchange ex) {
        if (bearerToken.isEmpty()) {
            plugin.getLogger().warning("Lobby supervisor relay bearer-token is empty; refusing requests");
            return false;
        }
        String h = ex.getRequestHeaders().getFirst("Authorization");
        if (h == null) return false;
        return ("Bearer " + bearerToken).equals(h.trim());
    }

    private static Map<String, String> parseParameters(JsonObject body) {
        Map<String, String> m = new HashMap<>();
        if (!body.has("parameters") || body.get("parameters").isJsonNull()) return m;
        JsonElement el = body.get("parameters");
        if (!el.isJsonObject()) return m;
        JsonObject p = el.getAsJsonObject();
        for (String key : p.keySet()) {
            JsonElement v = p.get(key);
            if (v != null && v.isJsonPrimitive()) {
                m.put(key, v.getAsString().trim());
            }
        }
        return m;
    }

    private static String jsonString(JsonObject o, String key) {
        if (!o.has(key) || o.get(key).isJsonNull()) return "";
        return o.get(key).getAsString().trim();
    }

    private static void writeJson(HttpExchange ex, int status, boolean success, String message, boolean implemented)
            throws IOException {
        writeJson(ex, status, success, message, implemented, null);
    }

    private static void writeJson(HttpExchange ex, int status, boolean success, String message,
                                  boolean implemented, String commandId) throws IOException {
        JsonObject o = new JsonObject();
        o.addProperty("success", success);
        o.addProperty("message", message == null ? "" : message);
        if (commandId != null && !commandId.isEmpty()) {
            o.addProperty("command_id", commandId);
        }
        byte[] bytes = GSON.toJson(o).getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
        // suppress unused parameter warning
        if (implemented) { /* tag-only */ }
    }

    private record Result(boolean success, String message, boolean implemented) {
        static Result ok(String msg) { return new Result(true, msg, true); }
        @SuppressWarnings("unused")
        static Result err(String msg) { return new Result(false, msg, true); }
        static Result notImplemented(String msg) { return new Result(false, msg, false); }
    }
}
