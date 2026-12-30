package enduraut.shulkerboxdrop;

import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.block.BlockState;
import org.bukkit.block.ShulkerBox;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BlockStateMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.loot.LootTable;

import java.util.List;
import java.util.UUID;

/**
 * 方块破坏监听器，插件核心逻辑所在。
 *
 * <p>累计每个玩家破坏潜影盒的数量，达到阈值后复制该潜影盒
 * （包含内部物品与容器元数据）并在原地自然掉落。计数会持久化，
 * 玩家退出或切换世界不会清零。</p>
 */
public class BlockBreakListener implements Listener {
    private final ShulkerBoxDrop plugin;

    /** @param plugin 插件主类实例，用于读取配置与计数器 */
    public BlockBreakListener(ShulkerBoxDrop plugin) {
        this.plugin = plugin;
    }

    /**
     * 破坏方块事件入口。
     *
     * <p>仅在插件启用、事件未被取消、玩家处于非创造模式且被破坏方块为潜影盒时
     * 进入复制流程。</p>
     *
     * @param event 方块破坏事件
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        if (!plugin.isEnabledPlugin()) return;
        // 创造模式不参与计数与复制
        if (event.getPlayer().getGameMode() == GameMode.CREATIVE) return;
        if (event.getBlock().getType().name().endsWith("SHULKER_BOX")) {
            dropShulkerBoxes(event);
        }
    }

    /**
     * 累加玩家计数，并在达到阈值时复制潜影盒并掉落。
     *
     * @param event 方块破坏事件
     */
    private void dropShulkerBoxes(BlockBreakEvent event) {
        UUID playerUUID = event.getPlayer().getUniqueId();

        // 检查玩家是否被禁用复制权限
        if (plugin.isDisabledPlayer(playerUUID)) return;

        PlayerCounterStore counterStore = plugin.getCounterStore();
        int count = counterStore.get(playerUUID) + 1;

        if (count >= plugin.getThreshold()) {
            BlockState blockState = event.getBlock().getState();
            if (blockState instanceof ShulkerBox shulkerBox) {
                Inventory inventory = shulkerBox.getInventory();

                // 检查物品是否符合白名单逻辑
                if (!checkShulkerBoxContents(inventory)) {
                    counterStore.set(playerUUID, 0);
                    return;
                }

                ItemStack itemStack = createShulkerBoxItem(event.getBlock().getType(), shulkerBox);
                if (itemStack != null) {
                    event.getBlock().getWorld().dropItemNaturally(event.getBlock().getLocation(), itemStack);
                }
            }
            count = 0;
        }
        counterStore.set(playerUUID, count);
    }

    /**
     * 创建一个内容与源方块一致的潜影盒物品，并复制容器元数据。
     *
     * @param type   潜影盒类型
     * @param source 被破坏的潜影盒方块状态
     * @return 复制出的物品；元数据不可用时返回 null
     */
    private ItemStack createShulkerBoxItem(Material type, ShulkerBox source) {
        ItemStack itemStack = new ItemStack(type, 1);
        ItemMeta itemMeta = itemStack.getItemMeta();

        if (!(itemMeta instanceof BlockStateMeta blockStateMeta)) return null;
        BlockState blockStateCopy = blockStateMeta.getBlockState();
        if (!(blockStateCopy instanceof ShulkerBox shulkerBoxCopy)) return null;

        copyShulkerBoxState(source, shulkerBoxCopy);

        blockStateMeta.setBlockState(shulkerBoxCopy);
        String customName = source.getCustomName();
        if (customName != null) {
            blockStateMeta.setDisplayName(customName);
        }
        itemStack.setItemMeta(blockStateMeta);
        return itemStack;
    }

    /**
     * 将源潜影盒的内部物品与容器元数据复制到目标方块状态。
     *
     * @param source 源潜影盒
     * @param target 目标潜影盒
     */
    static void copyShulkerBoxState(ShulkerBox source, ShulkerBox target) {
        target.getInventory().setContents(source.getInventory().getContents());
        target.setCustomName(source.getCustomName());
        target.setLock(source.getLock());
        LootTable lootTable = source.getLootTable();
        if (lootTable != null) {
            target.setLootTable(lootTable);
            target.setSeed(source.getSeed());
        }
    }

    /**
     * 校验潜影盒内容是否符合复制条件。
     *
     * <p>白名单模式下，盒内所有物品都必须在白名单中；否则不允许复制。</p>
     *
     * @param inventory 潜影盒的物品栏
     * @return 是否允许复制
     */
    private boolean checkShulkerBoxContents(Inventory inventory) {
        List<String> allowed = plugin.getAllowedItems();
        boolean whitelistMode = plugin.isWhitelistMode();

        for (ItemStack item : inventory.getContents()) {
            if (item == null) continue;
            String id = item.getType().getKey().toString(); // 例如 minecraft:oak_planks
            if (whitelistMode && !allowed.contains(id)) return false;
        }
        return true;
    }
}
