package enduraut.shulkerboxdrop;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PluginYamlTest {
    @Test
    void declaresExpectedPermissionsAndNoAlias() throws Exception {
        try (InputStream input = getClass().getClassLoader().getResourceAsStream("plugin.yml")) {
            assertNotNull(input);
            YamlConfiguration yaml = YamlConfiguration.loadConfiguration(
                    new InputStreamReader(input, StandardCharsets.UTF_8));

            assertTrue(yaml.contains("commands.shulkerboxdrop"));
            assertFalse(yaml.contains("commands.shulkerboxdrop.aliases"));

            ConfigurationSection permissions = yaml.getConfigurationSection("permissions");
            assertNotNull(permissions);

            Set<String> expected = Set.of(
                    "shulkerboxdrop.plugin.on",
                    "shulkerboxdrop.plugin.off",
                    "shulkerboxdrop.plugin.reload",
                    "shulkerboxdrop.reload",
                    "shulkerboxdrop.status",
                    "shulkerboxdrop.player.disable",
                    "shulkerboxdrop.player.enable",
                    "shulkerboxdrop.item.add",
                    "shulkerboxdrop.item.remove",
                    "shulkerboxdrop.whitelist.on",
                    "shulkerboxdrop.whitelist.off",
                    "shulkerboxdrop.threshold.view",
                    "shulkerboxdrop.threshold.set"
            );

            Set<String> actual = permissions.getKeys(true).stream()
                    .filter(key -> permissions.contains(key + ".default"))
                    .collect(Collectors.toSet());
            assertEquals(expected, actual);
            for (String node : expected) {
                assertEquals("op", permissions.getString(node + ".default"), node);
            }
        }
    }
}
