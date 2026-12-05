package dev.rinchan.sharedlootr;

import dev.rinchan.sharedlootr.config.SharedLootrConfig;
import dev.rinchan.sharedlootr.config.SharingMode;
import dev.rinchan.sharedlootr.config.SimpleToml;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SharedLootrConfigTest {
    @Test
    void simpleTomlParsesCommentsQuotesAndFallbacks() {
        String raw = """
                # Top comment
                [section]
                sharingMode = "TEAMS" # inline comment
                soloPlayersSharePool = true
                quotedHash = "alpha # beta"
                invalidBool = maybe
                """;
        Map<String, String> parsed = SimpleToml.parse(raw);
        assertEquals("TEAMS", SimpleToml.getString(parsed, "sharingMode", "GLOBAL"));
        assertTrue(SimpleToml.getBoolean(parsed, "soloPlayersSharePool", false));
        assertEquals("alpha # beta", SimpleToml.getString(parsed, "quotedHash", ""));
        assertFalse(SimpleToml.getBoolean(parsed, "invalidBool", false));
        assertTrue(SimpleToml.getBoolean(parsed, "missingKey", true));
    }

    @Test
    void sharingModeParsingIsCaseInsensitiveWithSafeDefault() {
        assertEquals(SharingMode.GLOBAL, SharingMode.parse(null));
        assertEquals(SharingMode.GLOBAL, SharingMode.parse(""));
        assertEquals(SharingMode.GLOBAL, SharingMode.parse("unknown"));
        assertEquals(SharingMode.GLOBAL, SharingMode.parse("global"));
        assertEquals(SharingMode.TEAMS, SharingMode.parse("teams"));
        assertEquals(SharingMode.TEAMS, SharingMode.parse("TEAM"));
        assertEquals(SharingMode.TEAMS, SharingMode.GLOBAL.next());
        assertEquals(SharingMode.GLOBAL, SharingMode.TEAMS.next());
    }

    @Test
    void configInitializesSavesAndHotReloadsFromDisk(@TempDir Path tempDir) throws Exception {
        SharedLootrConfig initial = SharedLootrConfig.init(tempDir);
        assertEquals(SharingMode.GLOBAL, initial.sharingMode());
        assertFalse(initial.soloPlayersSharePool());

        Path tomlFile = tempDir.resolve(SharedLootrConfig.FILE_NAME);
        assertTrue(Files.exists(tomlFile));

        SharedLootrConfig updated = new SharedLootrConfig(SharingMode.TEAMS, true);
        SharedLootrConfig.updateAndSave(updated);
        assertEquals(updated, SharedLootrConfig.get());

        SharedLootrConfig reloaded = SharedLootrConfig.reload();
        assertEquals(SharingMode.TEAMS, reloaded.sharingMode());
        assertTrue(reloaded.soloPlayersSharePool());

        // Simulate external hand-edit and hot reload
        Files.writeString(tomlFile, "sharingMode = \"GLOBAL\"\nsoloPlayersSharePool = false\n", StandardCharsets.UTF_8);
        SharedLootrConfig hotReloaded = SharedLootrConfig.reload();
        assertEquals(SharingMode.GLOBAL, hotReloaded.sharingMode());
        assertFalse(hotReloaded.soloPlayersSharePool());
    }

    @Test
    void remoteOverrideTakesPrecedenceOverLocalAndClearsCleanlyOnDisconnect(@TempDir Path tempDir) {
        SharedLootrConfig.clearRemoteOverride();
        SharedLootrConfig.init(tempDir);
        SharedLootrConfig localCfg = new SharedLootrConfig(SharingMode.GLOBAL, false);
        SharedLootrConfig.updateAndSave(localCfg);

        AtomicInteger remoteChangeCount = new AtomicInteger();
        AtomicReference<SharedLootrConfig> lastSavedLocal = new AtomicReference<>();
        SharedLootrConfig.setRemoteChangeListener(remoteChangeCount::incrementAndGet);
        SharedLootrConfig.setLocalSaveListener(lastSavedLocal::set);

        try {
            assertEquals(SharingMode.GLOBAL, SharingMode.fromOrdinal(0));
            assertEquals(SharingMode.TEAMS, SharingMode.fromOrdinal(1));
            assertEquals(SharingMode.GLOBAL, SharingMode.fromOrdinal(99));

            assertFalse(SharedLootrConfig.hasRemoteOverride());
            assertEquals(localCfg, SharedLootrConfig.local());
            assertEquals(localCfg, SharedLootrConfig.get());

            // Applying remote override changes get() without touching local() or disk
            boolean changed = SharedLootrConfig.applyRemoteOverride(SharingMode.TEAMS, true);
            assertTrue(changed);
            assertTrue(SharedLootrConfig.hasRemoteOverride());
            assertEquals(new SharedLootrConfig(SharingMode.TEAMS, true), SharedLootrConfig.get());
            assertEquals(localCfg, SharedLootrConfig.local());
            assertEquals(1, remoteChangeCount.get());

            // Applying identical remote override is a no-op for change listener
            assertFalse(SharedLootrConfig.applyRemoteOverride(SharingMode.TEAMS, true));
            assertEquals(1, remoteChangeCount.get());

            // Updating local config while connected does not clobber active remoteOverride
            SharedLootrConfig newLocal = new SharedLootrConfig(SharingMode.TEAMS, false);
            SharedLootrConfig.updateAndSave(newLocal);
            assertEquals(newLocal, lastSavedLocal.get());
            assertEquals(newLocal, SharedLootrConfig.local());
            assertEquals(new SharedLootrConfig(SharingMode.TEAMS, true), SharedLootrConfig.get());

            // Disconnecting clears remoteOverride and restores local() as effective config
            assertTrue(SharedLootrConfig.clearRemoteOverride());
            assertFalse(SharedLootrConfig.hasRemoteOverride());
            assertEquals(newLocal, SharedLootrConfig.get());
            assertEquals(2, remoteChangeCount.get());

            // Clearing again when no override is active is a clean no-op
            assertFalse(SharedLootrConfig.clearRemoteOverride());
            assertEquals(2, remoteChangeCount.get());
        } finally {
            SharedLootrConfig.setRemoteChangeListener(null);
            SharedLootrConfig.setLocalSaveListener(null);
            SharedLootrConfig.clearRemoteOverride();
            SharedLootrConfig.updateAndSave(SharedLootrConfig.defaults());
        }
    }
}
