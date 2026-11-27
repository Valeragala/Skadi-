package dev.dimasik.client.system.network.proxy;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import io.netty.channel.ChannelPipeline;
import io.netty.handler.proxy.ProxyHandler;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ProxyManager {
    private static final Logger LOGGER = LoggerFactory.getLogger("SkadiProxy");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static volatile ProxySettings current = ProxySettings.defaults();
    private static boolean loaded;

    private ProxyManager() { }

    private static Path configPath() {
        return FabricLoader.getInstance().getConfigDir().resolve("skadi-proxy.json");
    }

    public static synchronized void load() {
        if (loaded) return;
        Path path = configPath();
        if (Files.exists(path)) {
            try {
                ProxySettings settings = GSON.fromJson(Files.readString(path), ProxySettings.class);
                if (settings == null) throw new IllegalArgumentException("Empty proxy configuration");
                // Keep enabled settings even if invalid: a connection must fail, never bypass the proxy.
                current = settings;
            } catch (IOException | RuntimeException e) {
                LOGGER.warn("Cannot read proxy configuration; configure the proxy again in Multiplayer");
            }
        }
        loaded = true;
    }

    public static ProxySettings settings() {
        load();
        return current;
    }

    public static synchronized void save(ProxySettings settings) throws IOException {
        settings.validate();
        Path path = configPath();
        Files.createDirectories(path.getParent());
        Path temporary = Files.createTempFile(path.getParent(), "skadi-proxy-", ".tmp");
        try {
            Files.writeString(temporary, GSON.toJson(settings));
            try {
                Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING);
            }
            current = settings;
            loaded = true;
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    public static void configure(ChannelPipeline pipeline) {
        ProxySettings settings = settings();
        if (settings.enabled()) {
            // An optional external proxy mod may already own the connection.
            if (pipeline.get(ProxyHandler.class) != null) {
                throw new IllegalStateException("Disable the external proxy mod before enabling Skadi proxy");
            }
            pipeline.addFirst("skadi_proxy", settings.createHandler());
        }
    }
}
