package enduraut.shulkerboxdrop;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * 按玩家 UUID 保存累计破坏潜影盒次数，并持久化到 counts.yml。
 */
public class PlayerCounterStore {
    private final File file;
    private final Logger logger;
    private final Map<UUID, Integer> counts = new LinkedHashMap<>();

    public PlayerCounterStore(JavaPlugin plugin) {
        this(new File(plugin.getDataFolder(), "counts.yml"), plugin.getLogger());
    }

    PlayerCounterStore(File dataFolder, Logger logger) {
        this.file = new File(dataFolder, "counts.yml");
        this.logger = logger;
        load();
    }

    public int get(UUID playerId) {
        return counts.getOrDefault(playerId, 0);
    }

    public void set(UUID playerId, int value) {
        Integer current = counts.get(playerId);
        if (value <= 0) {
            if (current == null) return;
            counts.remove(playerId);
        } else {
            if (current != null && current == value) return;
            counts.put(playerId, value);
        }
        save();
    }

    public void load() {
        counts.clear();
        if (!file.isFile()) return;

        YamlConfiguration data = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection section = data.getConfigurationSection("counts");
        if (section == null) return;

        for (String rawId : section.getKeys(false)) {
            try {
                UUID playerId = UUID.fromString(rawId);
                int value = section.getInt(rawId, 0);
                if (value > 0) counts.put(playerId, value);
            } catch (IllegalArgumentException ignored) {
                // 忽略格式无效的 UUID 记录
            }
        }
    }

    public void save() {
        YamlConfiguration data = new YamlConfiguration();
        for (Map.Entry<UUID, Integer> entry : counts.entrySet()) {
            data.set("counts." + entry.getKey(), entry.getValue());
        }
        try {
            File parent = file.getParentFile();
            if (parent != null && !parent.isDirectory() && !parent.mkdirs()) {
                throw new IOException("无法创建数据目录: " + parent);
            }
            data.save(file);
        } catch (IOException e) {
            logger.log(Level.SEVERE, "保存玩家计数数据失败: " + file, e);
        }
    }
}
