package dev.dimasik.client.system.ui;

import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.Base64;
import net.minecraft.client.multiplayer.ServerList;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;

public final class LastServer {
    private LastServer() {}
    private static Path path() { return Minecraft.getInstance().gameDirectory.toPath().resolve("config/skadi/last-server.properties"); }
    public static void save(ServerData server) {
        if (server == null || server.ip == null || server.ip.isBlank()) return;
        ServerData saved = null;
        try {
            ServerList list = new ServerList(Minecraft.getInstance());
            list.load();
            saved = list.get(server.ip);
        } catch (Exception e) {
            System.getLogger(LastServer.class.getName()).log(System.Logger.Level.WARNING, "Could not read saved server details", e);
        }
        ServerData previous = load();
        String name = saved != null ? saved.name : server.name;
        byte[] icon = server.getIconBytes();
        if (icon == null && saved != null) icon = saved.getIconBytes();
        if (icon == null && previous != null && server.ip.equalsIgnoreCase(previous.ip)) icon = previous.getIconBytes();
        Properties p = new Properties();
        p.setProperty("name", name == null || name.isBlank() ? server.ip : name);
        if (icon != null) p.setProperty("icon", Base64.getEncoder().encodeToString(icon));
        p.setProperty("address", server.ip);
        try { Files.createDirectories(path().getParent()); try (OutputStream out = Files.newOutputStream(path())) { p.store(out, "Last joined server"); } }
        catch (Exception e) { System.getLogger(LastServer.class.getName()).log(System.Logger.Level.WARNING, "Could not save last server", e); }
    }
    public static ServerData load() {
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(path())) {
            p.load(in);
            String address = p.getProperty("address", "").trim();
            if (address.isEmpty()) return null;
            ServerData server = new ServerData(p.getProperty("name", address), address, ServerData.Type.OTHER);
            String encoded = p.getProperty("icon", "");
            if (!encoded.isEmpty() && encoded.length() <= 150000) {
                try { server.setIconBytes(ServerData.validateIcon(Base64.getDecoder().decode(encoded))); }
                catch (IllegalArgumentException ignored) { }
            }
            if (server.getIconBytes() == null) {
                try {
                    ServerList list = new ServerList(Minecraft.getInstance());
                    list.load();
                    ServerData saved = list.get(address);
                    if (saved != null && saved.getIconBytes() != null) server.setIconBytes(saved.getIconBytes());
                } catch (Exception ignored) { }
            }
            return server;
        } catch (java.nio.file.NoSuchFileException e) { return null; }
        catch (Exception e) { System.getLogger(LastServer.class.getName()).log(System.Logger.Level.WARNING, "Could not read last server", e); return null; }
    }
}
