package enduraut.shulkerboxdrop;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.*;

public class ShulkerBoxDrop extends JavaPlugin {
    private boolean enabled = true;
    private final Set<UUID> disabledPlayers = new LinkedHashSet<>();
    private boolean whitelistMode;
    private List<String> allowedItems = new ArrayList<>();
    private PlayerCounterStore counterStore;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        loadConfigState();
        counterStore = new PlayerCounterStore(this);

        BlockBreakListener blockBreakListener = new BlockBreakListener(this);
        getServer().getPluginManager().registerEvents(blockBreakListener, this);

        CommandHandler handler = new CommandHandler(this);
        PluginCommand command = getCommand("shulkerboxdrop");
        if (command == null) {
            getLogger().severe("命令 shulkerboxdrop 未在 plugin.yml 中注册");
        } else {
            command.setExecutor(handler);
            command.setTabCompleter(handler);
        }

        Bukkit.getConsoleSender().sendMessage("[ShulkerBoxDrop] §a插件已启用");
    }

    @Override
    public void onDisable() {
        if (counterStore != null) {
            counterStore.save();
        }
        Bukkit.getConsoleSender().sendMessage("[ShulkerBoxDrop] §c插件已禁用");
    }

    private void loadConfigState() {
        enabled = getConfig().getBoolean("enabled", true);
        whitelistMode = getConfig().getBoolean("whitelist-mode", false);
        allowedItems = loadAllowedItems();

        disabledPlayers.clear();
        for (String uuidStr : getConfig().getStringList("disabled-players")) {
            try {
                disabledPlayers.add(UUID.fromString(uuidStr));
            } catch (IllegalArgumentException ignored) {
            }
        }
    }

    private List<String> loadAllowedItems() {
        Set<String> normalized = new LinkedHashSet<>();
        for (String itemId : getConfig().getStringList("allowed-items")) {
            String key = normalizeItemKey(itemId);
            if (key != null) normalized.add(key);
        }
        return new ArrayList<>(normalized);
    }

    public boolean isEnabledPlugin() {
        return enabled;
    }

    public void setEnabledPlugin(boolean state) {
        enabled = state;
        getConfig().set("enabled", state);
        saveConfig();
    }

    public int getThreshold() {
        int value = getConfig().getInt("shulkerbox-break-threshold", 10);
        return value > 0 ? value : 10;
    }

    public boolean setThreshold(int value) {
        if (value < 1) return false;
        getConfig().set("shulkerbox-break-threshold", value);
        saveConfig();
        return true;
    }

    public void reloadPluginConfig() {
        reloadConfig();
        loadConfigState();
    }

    public PlayerCounterStore getCounterStore() {
        return counterStore;
    }

    public static String normalizeItemKey(String itemId) {
        if (itemId == null) return null;
        Material material = Material.matchMaterial(itemId);
        if (material == null || !material.isItem()) return null;
        return material.getKey().toString();
    }

    // 玩家禁用复制权限
    public void addDisabledPlayer(UUID uuid) {
        if (disabledPlayers.add(uuid)) {
            saveDisabledPlayers();
        }
    }

    public void removeDisabledPlayer(UUID uuid) {
        if (disabledPlayers.remove(uuid)) {
            saveDisabledPlayers();
        }
    }

    public boolean isDisabledPlayer(UUID uuid) {
        return disabledPlayers.contains(uuid);
    }

    public int getDisabledPlayerCount() {
        return disabledPlayers.size();
    }

    private void saveDisabledPlayers() {
        List<String> uuidStrings = new ArrayList<>();
        for (UUID uuid : disabledPlayers) {
            uuidStrings.add(uuid.toString());
        }
        getConfig().set("disabled-players", uuidStrings);
        saveConfig();
    }

    // 白名单模式
    public boolean isWhitelistMode() {
        return whitelistMode;
    }

    public void setWhitelistMode(boolean mode) {
        whitelistMode = mode;
        getConfig().set("whitelist-mode", mode);
        saveConfig();
    }

    // 允许物品列表
    public List<String> getAllowedItems() {
        return List.copyOf(allowedItems);
    }

    public boolean addAllowedItem(String itemId) {
        String key = normalizeItemKey(itemId);
        if (key == null || allowedItems.contains(key)) return false;

        allowedItems.add(key);
        getConfig().set("allowed-items", allowedItems);
        saveConfig();
        return true;
    }

    public boolean removeAllowedItem(String itemId) {
        String key = normalizeItemKey(itemId);
        if (key == null) return false;

        boolean removed = allowedItems.remove(key);
        if (removed) {
            getConfig().set("allowed-items", allowedItems);
            saveConfig();
        }
        return removed;
    }
}
