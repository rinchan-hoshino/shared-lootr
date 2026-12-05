package dev.rinchan.sharedlootr.config;

import dev.rinchan.sharedlootr.SharedLootr;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Runtime configuration stored at {@code config/shared_lootr.toml} with zero external dependencies.
 * Distinguishes local disk configuration ({@link #local()}) from an optional multiplayer server
 * override ({@link #applyRemoteOverride(SharingMode, boolean)}), with {@link #get()} returning the
 * effective configuration in force.
 */
public final class SharedLootrConfig {
    public static final String FILE_NAME = SharedLootr.MOD_ID + ".toml";
    private static final Logger LOGGER = LoggerFactory.getLogger(SharedLootr.MOD_NAME);

    private static volatile SharedLootrConfig active = defaults();
    private static volatile SharedLootrConfig remoteOverride;
    private static volatile Path configPath;
    private static volatile Consumer<SharedLootrConfig> localSaveListener;
    private static volatile Runnable remoteChangeListener;

    private final SharingMode sharingMode;
    private final boolean soloPlayersSharePool;

    public SharedLootrConfig(SharingMode sharingMode, boolean soloPlayersSharePool) {
        this.sharingMode = Objects.requireNonNull(sharingMode, "sharingMode");
        this.soloPlayersSharePool = soloPlayersSharePool;
    }

    public static SharedLootrConfig defaults() {
        return new SharedLootrConfig(SharingMode.GLOBAL, false);
    }

    /**
     * Returns the currently effective configuration (server-synced override if connected to a
     * multiplayer server that synced its config, otherwise the local disk configuration).
     */
    public static SharedLootrConfig get() {
        SharedLootrConfig override = remoteOverride;
        return override != null ? override : active;
    }

    /**
     * Returns the local disk-backed configuration (used by config screens and server broadcasts).
     */
    public static SharedLootrConfig local() {
        return active;
    }

    public static boolean hasRemoteOverride() {
        return remoteOverride != null;
    }

    public static void setLocalSaveListener(Consumer<SharedLootrConfig> listener) {
        localSaveListener = listener;
    }

    public static void setRemoteChangeListener(Runnable listener) {
        remoteChangeListener = listener;
    }

    /**
     * Applies an effective configuration synced from the connected server without modifying
     * {@code config/shared_lootr.toml} or {@link #local()}.
     *
     * @return {@code true} if the effective configuration changed
     */
    public static synchronized boolean applyRemoteOverride(SharingMode sharingMode, boolean soloPlayersSharePool) {
        SharedLootrConfig previousEffective = get();
        SharedLootrConfig incoming = new SharedLootrConfig(
                sharingMode != null ? sharingMode : SharingMode.GLOBAL,
                soloPlayersSharePool);
        remoteOverride = incoming;
        boolean changed = !previousEffective.equals(incoming);
        if (changed) {
            notifyRemoteChange();
        }
        return changed;
    }

    /**
     * Clears any server-synced override (e.g. when disconnecting from a server), restoring
     * {@link #local()} as the effective configuration.
     *
     * @return {@code true} if a remote override was active and cleared
     */
    public static synchronized boolean clearRemoteOverride() {
        SharedLootrConfig previousOverride = remoteOverride;
        if (previousOverride == null) {
            return false;
        }
        remoteOverride = null;
        if (!previousOverride.equals(active)) {
            notifyRemoteChange();
        }
        return true;
    }

    private static void notifyRemoteChange() {
        Runnable listener = remoteChangeListener;
        if (listener != null) {
            listener.run();
        }
    }

    public SharingMode sharingMode() {
        return this.sharingMode;
    }

    public boolean soloPlayersSharePool() {
        return this.soloPlayersSharePool;
    }

    public static synchronized SharedLootrConfig init(Path configDir) {
        Objects.requireNonNull(configDir, "configDir");
        configPath = configDir.resolve(FILE_NAME);
        return reload();
    }

    public static synchronized SharedLootrConfig reload() {
        Path target = configPath;
        if (target == null) {
            active = defaults();
            return active;
        }
        if (Files.notExists(target)) {
            SharedLootrConfig def = defaults();
            active = def;
            writeFile(target, def);
            return def;
        }
        try {
            String raw = Files.readString(target, StandardCharsets.UTF_8);
            SharedLootrConfig parsed = fromToml(raw);
            active = parsed;
            return parsed;
        } catch (IOException ex) {
            LOGGER.warn("Failed to read {}, falling back to defaults: {}", target, ex.getMessage());
            SharedLootrConfig def = defaults();
            active = def;
            return def;
        }
    }

    public static synchronized void updateAndSave(SharedLootrConfig updated) {
        Objects.requireNonNull(updated, "updated");
        active = updated;
        Path target = configPath;
        if (target != null) {
            writeFile(target, updated);
        }
        Consumer<SharedLootrConfig> listener = localSaveListener;
        if (listener != null) {
            listener.accept(updated);
        }
    }

    public static SharedLootrConfig fromToml(String content) {
        Map<String, String> entries = SimpleToml.parse(content);
        SharingMode mode = SharingMode.parse(SimpleToml.getString(entries, "sharingMode", SharingMode.GLOBAL.configValue()));
        boolean soloShare = SimpleToml.getBoolean(entries, "soloPlayersSharePool", false);
        return new SharedLootrConfig(mode, soloShare);
    }

    public String toToml() {
        return "# Shared Lootr configuration\n"
                + "#\n"
                + "# sharingMode:\n"
                + "#   \"GLOBAL\" - Everyone shares one pool per Lootr container (default, 100% compatible with 1.x).\n"
                + "#   \"TEAMS\"  - Teammates share a pool (FTB Teams if installed, otherwise vanilla scoreboard team).\n"
                + "sharingMode = " + SimpleToml.quote(this.sharingMode.configValue()) + "\n"
                + "\n"
                + "# Only used when sharingMode = \"TEAMS\".\n"
                + "# false (default): Players not in any team keep their own private loot pool.\n"
                + "# true: Players not in any team share a common solo pool.\n"
                + "soloPlayersSharePool = " + this.soloPlayersSharePool + "\n";
    }

    private static void writeFile(Path target, SharedLootrConfig cfg) {
        try {
            Path parent = target.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.writeString(target, cfg.toToml(), StandardCharsets.UTF_8);
        } catch (IOException ex) {
            LOGGER.warn("Failed to save {}: {}", target, ex.getMessage());
        }
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof SharedLootrConfig other)) {
            return false;
        }
        return this.sharingMode == other.sharingMode
                && this.soloPlayersSharePool == other.soloPlayersSharePool;
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.sharingMode, this.soloPlayersSharePool);
    }

    @Override
    public String toString() {
        return "SharedLootrConfig{sharingMode=" + this.sharingMode
                + ", soloPlayersSharePool=" + this.soloPlayersSharePool + "}";
    }
}
