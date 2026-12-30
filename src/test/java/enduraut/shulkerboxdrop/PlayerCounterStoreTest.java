package enduraut.shulkerboxdrop;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlayerCounterStoreTest {
    private static final Logger LOGGER = Logger.getLogger("PlayerCounterStoreTest");

    @Test
    void persistsCountsAcrossReload(@TempDir Path tempDir) {
        UUID playerId = UUID.randomUUID();
        PlayerCounterStore store = new PlayerCounterStore(tempDir.toFile(), LOGGER);
        store.set(playerId, 4);
        assertTrue(tempDir.resolve("counts.yml").toFile().isFile());

        PlayerCounterStore reloaded = new PlayerCounterStore(tempDir.toFile(), LOGGER);
        assertEquals(4, reloaded.get(playerId));

        reloaded.set(playerId, 0);
        PlayerCounterStore cleared = new PlayerCounterStore(tempDir.toFile(), LOGGER);
        assertEquals(0, cleared.get(playerId));
    }
}
