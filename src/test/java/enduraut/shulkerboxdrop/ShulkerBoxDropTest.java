package enduraut.shulkerboxdrop;

import be.seeseemelk.mockbukkit.MockBukkit;
import be.seeseemelk.mockbukkit.ServerMock;
import be.seeseemelk.mockbukkit.WorldMock;
import be.seeseemelk.mockbukkit.block.BlockMock;
import be.seeseemelk.mockbukkit.block.state.ShulkerBoxMock;
import be.seeseemelk.mockbukkit.entity.PlayerMock;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.ShulkerBox;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.loot.LootTable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShulkerBoxDropTest {
    private ServerMock server;
    private ShulkerBoxDrop plugin;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        plugin = MockBukkit.load(ShulkerBoxDrop.class);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void thresholdMustBePositive() {
        assertFalse(plugin.setThreshold(0));
        assertEquals(10, plugin.getThreshold());

        assertTrue(plugin.setThreshold(5));
        assertEquals(5, plugin.getThreshold());

        plugin.getConfig().set("shulkerbox-break-threshold", -3);
        assertEquals(10, plugin.getThreshold());
    }

    @Test
    void allowedItemsAreNormalizedUniqueAndImmutable() {
        assertTrue(plugin.addAllowedItem("oak_planks"));
        assertEquals(List.of("minecraft:oak_planks"), plugin.getAllowedItems());

        assertFalse(plugin.addAllowedItem("minecraft:oak_planks"));
        assertFalse(plugin.addAllowedItem("not_a_real_material"));
        assertThrows(UnsupportedOperationException.class,
                () -> plugin.getAllowedItems().add("minecraft:stone"));

        assertTrue(plugin.removeAllowedItem("oak_planks"));
        assertTrue(plugin.getAllowedItems().isEmpty());
    }

    @Test
    void enabledStatePersistsInConfig() {
        plugin.setEnabledPlugin(false);
        assertFalse(plugin.isEnabledPlugin());
        assertFalse(plugin.getConfig().getBoolean("enabled"));

        plugin.reloadPluginConfig();
        assertFalse(plugin.isEnabledPlugin());

        plugin.setEnabledPlugin(true);
        assertTrue(plugin.isEnabledPlugin());
        assertTrue(plugin.getConfig().getBoolean("enabled"));
    }

    @Test
    void nonOpPlayerCannotTogglePlugin() {
        CommandHandler handler = new CommandHandler(plugin);
        PlayerMock guest = server.addPlayer("Guest");
        guest.setOp(false);

        handler.onCommand(guest, null, "shulkerboxdrop", new String[]{"plugin", "off"});

        assertTrue(plugin.isEnabledPlugin());
    }

    @Test
    void opPlayerCanTogglePlugin() {
        CommandHandler handler = new CommandHandler(plugin);
        PlayerMock admin = server.addPlayer("Admin");
        admin.setOp(true);

        handler.onCommand(admin, null, "shulkerboxdrop", new String[]{"plugin", "off"});

        assertFalse(plugin.isEnabledPlugin());
        assertFalse(plugin.getConfig().getBoolean("enabled"));
    }

    @Test
    void cancelledAndCreativeBreaksDoNotCount() {
        WorldMock world = server.addSimpleWorld("world");
        Block block = world.getBlockAt(0, 64, 0);
        block.setType(Material.SHULKER_BOX);
        PlayerMock player = server.addPlayer("Tester");
        player.setGameMode(GameMode.SURVIVAL);

        BlockBreakEvent cancelled = new BlockBreakEvent(block, player);
        cancelled.setCancelled(true);
        Bukkit.getPluginManager().callEvent(cancelled);
        assertEquals(0, plugin.getCounterStore().get(player.getUniqueId()));

        player.setGameMode(GameMode.CREATIVE);
        Bukkit.getPluginManager().callEvent(new BlockBreakEvent(block, player));
        assertEquals(0, plugin.getCounterStore().get(player.getUniqueId()));

        player.setGameMode(GameMode.SURVIVAL);
        Bukkit.getPluginManager().callEvent(new BlockBreakEvent(block, player));
        assertEquals(1, plugin.getCounterStore().get(player.getUniqueId()));
    }

    @Test
    void copiesInventoryAndContainerMetadata() {
        TestShulkerBox original = new TestShulkerBox(Material.SHULKER_BOX);
        original.setCustomName("Renamed Box");
        original.setLock("secret");
        original.getInventory().setItem(0, new ItemStack(Material.DIAMOND, 3));

        TestShulkerBox copy = new TestShulkerBox(Material.SHULKER_BOX);
        BlockBreakListener.copyShulkerBoxState(original, copy);

        assertEquals("Renamed Box", copy.getCustomName());
        assertEquals("secret", copy.getLock());

        ItemStack content = copy.getInventory().getItem(0);
        assertNotNull(content);
        assertEquals(Material.DIAMOND, content.getType());
        assertEquals(3, content.getAmount());
    }

    /**
     * MockBukkit 的 ShulkerBoxMock 尚未实现战利品表方法；普通潜影盒的
     * getLootTable() 返回 null，因此测试类只覆盖该读取方法。
     */
    private static final class TestShulkerBox extends ShulkerBoxMock {
        TestShulkerBox(Material material) {
            super(material);
        }

        private TestShulkerBox(TestShulkerBox original) {
            super(original);
        }

        @Override
        public BlockState getSnapshot() {
            return new TestShulkerBox(this);
        }

        @Override
        public LootTable getLootTable() {
            return null;
        }
    }
}
