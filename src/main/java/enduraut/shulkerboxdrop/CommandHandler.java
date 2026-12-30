package enduraut.shulkerboxdrop;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.*;
import org.bukkit.entity.Player;

import java.util.*;

public class CommandHandler implements CommandExecutor, TabCompleter {
    private final ShulkerBoxDrop plugin;

    private static final String PERMISSION_PREFIX = "shulkerboxdrop.";
    private static final List<String> PLUGIN_ACTIONS = List.of("on", "off", "reload");
    private static final List<String> PLAYER_ACTIONS = List.of("disable", "enable");
    private static final List<String> ITEM_ACTIONS = List.of("add", "remove");
    private static final List<String> WHITELIST_ACTIONS = List.of("on", "off");

    public CommandHandler(ShulkerBoxDrop plugin) {
        this.plugin = plugin;
    }

    // ── Command dispatch ──────────────────────────────────────────

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            showHelp(sender);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "plugin"    -> handlePlugin(sender, args);
            case "player"    -> handlePlayer(sender, args);
            case "item"      -> handleItem(sender, args);
            case "whitelist" -> handleWhitelist(sender, args);
            case "threshold" -> handleThreshold(sender, args);
            case "status"    -> showStatus(sender);
            case "reload"    -> handleReload(sender);
            default          -> sender.sendMessage("§c未知指令，使用 /shulkerboxdrop 查看帮助");
        }
        return true;
    }

    // ── Category handlers ─────────────────────────────────────────

    private void handlePlugin(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage("§e用法: /shulkerboxdrop plugin on|off|reload");
            return;
        }
        String action = args[1].toLowerCase();
        if (!PLUGIN_ACTIONS.contains(action)) {
            sender.sendMessage("§e用法: /shulkerboxdrop plugin on|off|reload");
            return;
        }
        if (!requirePermission(sender, "plugin." + action)) return;

        switch (action) {
            case "on" -> {
                plugin.setEnabledPlugin(true);
                sender.sendMessage("§a插件已开启");
            }
            case "off" -> {
                plugin.setEnabledPlugin(false);
                sender.sendMessage("§c插件已关闭");
            }
            case "reload" -> reloadConfig(sender);
            default -> sender.sendMessage("§e用法: /shulkerboxdrop plugin on|off|reload");
        }
    }

    private void handlePlayer(CommandSender sender, String[] args) {
        if (args.length < 3) {
            sender.sendMessage("§e用法: /shulkerboxdrop player disable|enable <玩家名|UUID>");
            return;
        }
        String action = args[1].toLowerCase();
        if (!PLAYER_ACTIONS.contains(action)) {
            sender.sendMessage("§e用法: /shulkerboxdrop player disable|enable <玩家名|UUID>");
            return;
        }
        if (!requirePermission(sender, "player." + action)) return;

        UUID uuid = resolvePlayerId(args[2]);
        if (uuid == null) {
            sender.sendMessage("§c找不到玩家: " + args[2]);
            return;
        }
        switch (action) {
            case "disable" -> {
                plugin.addDisabledPlayer(uuid);
                sender.sendMessage("§c已取消玩家 " + args[2] + " 的复制权限");
            }
            case "enable" -> {
                plugin.removeDisabledPlayer(uuid);
                sender.sendMessage("§a已恢复玩家 " + args[2] + " 的复制权限");
            }
            default -> sender.sendMessage("§e用法: /shulkerboxdrop player disable|enable <玩家名|UUID>");
        }
    }

    private void handleItem(CommandSender sender, String[] args) {
        if (args.length < 3) {
            sender.sendMessage("§e用法: /shulkerboxdrop item add|remove <物品id>");
            return;
        }
        String action = args[1].toLowerCase();
        if (!ITEM_ACTIONS.contains(action)) {
            sender.sendMessage("§e用法: /shulkerboxdrop item add|remove <物品id>");
            return;
        }
        if (!requirePermission(sender, "item." + action)) return;

        String key = ShulkerBoxDrop.normalizeItemKey(args[2]);
        if (key == null) {
            sender.sendMessage("§c无效的物品 ID: " + args[2]);
            return;
        }

        switch (action) {
            case "add" -> {
                if (plugin.addAllowedItem(key)) {
                    sender.sendMessage("§a已将物品 " + key + " 添加到白名单");
                } else {
                    sender.sendMessage("§c物品 " + key + " 已在白名单中");
                }
            }
            case "remove" -> {
                if (plugin.removeAllowedItem(key)) {
                    sender.sendMessage("§a已将物品 " + key + " 从白名单移除");
                } else {
                    sender.sendMessage("§c物品 " + key + " 不在白名单中");
                }
            }
            default -> sender.sendMessage("§e用法: /shulkerboxdrop item add|remove <物品id>");
        }
    }

    private void handleWhitelist(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage("§e用法: /shulkerboxdrop whitelist on|off");
            return;
        }
        String action = args[1].toLowerCase();
        if (!WHITELIST_ACTIONS.contains(action)) {
            sender.sendMessage("§e用法: /shulkerboxdrop whitelist on|off");
            return;
        }
        if (!requirePermission(sender, "whitelist." + action)) return;

        boolean mode = action.equals("on");
        plugin.setWhitelistMode(mode);
        sender.sendMessage("§e白名单模式已设置为: " + (mode ? "开启" : "关闭"));
    }

    private void handleThreshold(CommandSender sender, String[] args) {
        if (args.length < 2) {
            if (!requirePermission(sender, "threshold.view")) return;
            sender.sendMessage("§e当前阈值: " + plugin.getThreshold());
            sender.sendMessage("§e修改: /shulkerboxdrop threshold <数字>");
            return;
        }
        if (!requirePermission(sender, "threshold.set")) return;

        try {
            int value = Integer.parseInt(args[1]);
            if (!plugin.setThreshold(value)) {
                sender.sendMessage("§c阈值必须大于 0！");
                return;
            }
            sender.sendMessage("§a阈值已设置为 " + value);
        } catch (NumberFormatException e) {
            sender.sendMessage("§c请输入有效数字！");
        }
    }

    // ── Shared handlers ───────────────────────────────────────────

    private void showStatus(CommandSender sender) {
        if (!requirePermission(sender, "status")) return;

        sender.sendMessage("§6══ 插件状态 ══");
        sender.sendMessage("§e运行状态: " + (plugin.isEnabledPlugin() ? "§a开启" : "§c关闭"));
        sender.sendMessage("§e白名单模式: " + (plugin.isWhitelistMode() ? "§a开启" : "§c关闭"));
        sender.sendMessage("§e挖掘阈值: " + plugin.getThreshold());
        sender.sendMessage("§e白名单物品 (" + plugin.getAllowedItems().size() + "): " + plugin.getAllowedItems());
        sender.sendMessage("§e禁用玩家数: " + plugin.getDisabledPlayerCount());
    }

    private void handleReload(CommandSender sender) {
        if (!requirePermission(sender, "reload")) return;
        reloadConfig(sender);
    }

    private void reloadConfig(CommandSender sender) {
        plugin.reloadPluginConfig();
        sender.sendMessage("§a配置已重载");
    }

    private void showHelp(CommandSender sender) {
        sender.sendMessage("§6══ ShulkerBoxDrop 帮助 ══");
        sendHelpLine(sender, "plugin.on", "§e/shulkerboxdrop plugin on §7— 开启插件");
        sendHelpLine(sender, "plugin.off", "§e/shulkerboxdrop plugin off §7— 关闭插件");
        sendHelpLine(sender, "plugin.reload", "§e/shulkerboxdrop plugin reload §7— 重载配置");
        sendHelpLine(sender, "player.disable", "§e/shulkerboxdrop player disable <玩家|UUID> §7— 禁用玩家复制权限");
        sendHelpLine(sender, "player.enable", "§e/shulkerboxdrop player enable <玩家|UUID> §7— 恢复玩家复制权限");
        sendHelpLine(sender, "item.add", "§e/shulkerboxdrop item add <物品id> §7— 添加白名单物品");
        sendHelpLine(sender, "item.remove", "§e/shulkerboxdrop item remove <物品id> §7— 移除白名单物品");
        sendHelpLine(sender, "whitelist.on", "§e/shulkerboxdrop whitelist on §7— 开启白名单模式");
        sendHelpLine(sender, "whitelist.off", "§e/shulkerboxdrop whitelist off §7— 关闭白名单模式");
        sendHelpLine(sender, "threshold.view", "§e/shulkerboxdrop threshold §7— 查看挖掘阈值");
        sendHelpLine(sender, "threshold.set", "§e/shulkerboxdrop threshold <数字> §7— 设置挖掘阈值");
        sendHelpLine(sender, "status", "§e/shulkerboxdrop status §7— 查看插件状态");
        sendHelpLine(sender, "reload", "§e/shulkerboxdrop reload §7— 重载配置");
    }

    private void sendHelpLine(CommandSender sender, String node, String message) {
        if (hasPermission(sender, node)) sender.sendMessage(message);
    }

    // ── Permission helpers ────────────────────────────────────────

    private boolean hasPermission(CommandSender sender, String node) {
        return sender.hasPermission(PERMISSION_PREFIX + node);
    }

    private boolean requirePermission(CommandSender sender, String node) {
        if (hasPermission(sender, node)) return true;
        sender.sendMessage("§c你没有权限！");
        return false;
    }

    private boolean hasAnyPermission(CommandSender sender, String prefix, List<String> actions) {
        for (String action : actions) {
            if (hasPermission(sender, prefix + action)) return true;
        }
        return false;
    }

    private List<String> filterByPermission(CommandSender sender, String prefix, List<String> actions) {
        List<String> allowed = new ArrayList<>();
        for (String action : actions) {
            if (hasPermission(sender, prefix + action)) allowed.add(action);
        }
        return allowed;
    }

    private List<String> allowedCategories(CommandSender sender) {
        List<String> categories = new ArrayList<>();
        if (hasAnyPermission(sender, "plugin.", PLUGIN_ACTIONS)) categories.add("plugin");
        if (hasAnyPermission(sender, "player.", PLAYER_ACTIONS)) categories.add("player");
        if (hasAnyPermission(sender, "item.", ITEM_ACTIONS)) categories.add("item");
        if (hasAnyPermission(sender, "whitelist.", WHITELIST_ACTIONS)) categories.add("whitelist");
        if (hasPermission(sender, "threshold.view") || hasPermission(sender, "threshold.set")) categories.add("threshold");
        if (hasPermission(sender, "status")) categories.add("status");
        if (hasPermission(sender, "reload")) categories.add("reload");
        return categories;
    }

    // ── Tab completion ─────────────────────────────────────────────

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> completions = new ArrayList<>();

        if (args.length == 1) {
            return filterPrefix(allowedCategories(sender), args[0]);
        }

        switch (args[0].toLowerCase()) {
            case "plugin" -> {
                if (args.length == 2) {
                    completions = filterPrefix(filterByPermission(sender, "plugin.", PLUGIN_ACTIONS), args[1]);
                }
            }
            case "player" -> {
                if (args.length == 2) {
                    completions = filterPrefix(filterByPermission(sender, "player.", PLAYER_ACTIONS), args[1]);
                } else if (args.length == 3 && hasActionPermission(sender, "player.", PLAYER_ACTIONS, args[1])) {
                    for (Player player : Bukkit.getOnlinePlayers()) {
                        String name = player.getName();
                        if (name.toLowerCase().startsWith(args[2].toLowerCase())) {
                            completions.add(name);
                        }
                    }
                }
            }
            case "item" -> {
                if (args.length == 2) {
                    completions = filterPrefix(filterByPermission(sender, "item.", ITEM_ACTIONS), args[1]);
                } else if (args.length == 3 && hasActionPermission(sender, "item.", ITEM_ACTIONS, args[1])) {
                    String action = args[1].toLowerCase();
                    if (action.equals("add")) {
                        for (Material material : Material.values()) {
                            String key = material.getKey().toString();
                            if (key.startsWith(args[2].toLowerCase())) {
                                completions.add(key);
                            }
                        }
                    } else if (action.equals("remove")) {
                        for (String item : plugin.getAllowedItems()) {
                            if (item.startsWith(args[2].toLowerCase())) {
                                completions.add(item);
                            }
                        }
                    }
                }
            }
            case "whitelist" -> {
                if (args.length == 2) {
                    completions = filterPrefix(filterByPermission(sender, "whitelist.", WHITELIST_ACTIONS), args[1]);
                }
            }
            case "threshold" -> {
                if (args.length == 2 && hasPermission(sender, "threshold.set")) {
                    completions.add("<数字>");
                }
            }
        }

        return completions;
    }

    private boolean hasActionPermission(CommandSender sender, String prefix, List<String> actions, String action) {
        String normalized = action.toLowerCase();
        return actions.contains(normalized) && hasPermission(sender, prefix + normalized);
    }

    private static UUID resolvePlayerId(String input) {
        try {
            return UUID.fromString(input);
        } catch (IllegalArgumentException ignored) {
        }
        for (Player online : Bukkit.getOnlinePlayers()) {
            if (online.getName().equalsIgnoreCase(input)) return online.getUniqueId();
        }
        for (OfflinePlayer offline : Bukkit.getOfflinePlayers()) {
            if (input.equalsIgnoreCase(offline.getName())) return offline.getUniqueId();
        }
        return null;
    }

    private static List<String> filterPrefix(List<String> options, String prefix) {
        List<String> result = new ArrayList<>();
        String lower = prefix.toLowerCase();
        for (String opt : options) {
            if (opt.toLowerCase().startsWith(lower)) result.add(opt);
        }
        return result;
    }
}
