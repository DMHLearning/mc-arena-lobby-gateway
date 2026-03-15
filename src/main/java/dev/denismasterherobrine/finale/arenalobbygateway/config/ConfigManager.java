package dev.denismasterherobrine.finale.arenalobbygateway.config;

import org.bukkit.configuration.file.FileConfiguration;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Reads plugin configuration and exposes typed accessors.
 */
public class ConfigManager {

    private final List<ArenaPreset> presets;

    public ConfigManager(FileConfiguration config, Logger logger) {
        this.presets = loadPresets(config, logger);
    }

    private static List<ArenaPreset> loadPresets(FileConfiguration config, Logger logger) {
        List<ArenaPreset> result = new ArrayList<>();

        List<Map<?, ?>> rawList = config.getMapList("presets");
        if (rawList.isEmpty()) {
            logger.warning("[ArenaLobbyGateway] No 'presets' entries found in config.yml");
            return result;
        }

        for (Map<?, ?> entry : rawList) {
            String id          = getString(entry, "id", "");
            String displayName = getString(entry, "display-name", id);
            String mode        = getString(entry, "mode", id);
            String icon        = getString(entry, "icon", "COMPASS");
            List<String> lore  = getStringList(entry, "lore");

            if (id.isBlank() || mode.isBlank()) {
                logger.warning("[ArenaLobbyGateway] Preset missing id or mode, skipping: " + entry);
                continue;
            }

            result.add(ArenaPreset.of(id, displayName, mode, icon, lore));
        }

        logger.info("[ArenaLobbyGateway] Loaded " + result.size() + " arena preset(s).");
        return result;
    }

    private static String getString(Map<?, ?> map, String key, String defaultValue) {
        Object value = map.get(key);
        return value instanceof String s ? s : defaultValue;
    }

    @SuppressWarnings("unchecked")
    private static List<String> getStringList(Map<?, ?> map, String key) {
        Object value = map.get(key);
        if (value instanceof List<?> list) {
            List<String> result = new ArrayList<>();
            for (Object item : list) {
                if (item instanceof String s) result.add(s);
            }
            return result;
        }
        return List.of();
    }

    public List<ArenaPreset> getPresets() {
        return Collections.unmodifiableList(presets);
    }
}
