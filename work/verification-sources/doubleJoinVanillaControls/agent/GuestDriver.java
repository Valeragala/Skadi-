import java.lang.instrument.Instrumentation;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.Executor;

/** Test-only agent: drives real vanilla key mappings and its chat screen. */
public final class GuestDriver {
    private static Path directory;
    private static boolean holding, sent;

    public static void premain(String args, Instrumentation instrumentation) {
        directory = Path.of(args);
        Thread.ofPlatform().daemon().name("DJ-vanilla-test-driver").start(() -> {
            try {
                var type = Class.forName("net.minecraft.client.Minecraft", false, ClassLoader.getSystemClassLoader());
                long until = System.nanoTime() + 180_000_000_000L;
                while (System.nanoTime() < until) {
                    Object mc = type.getMethod("getInstance").invoke(null);
                    if (mc != null) ((Executor)mc).execute(() -> tick(mc));
                    Thread.sleep(50);
                }
            } catch (Throwable e) { fail(e); }
        });
    }

    private static void tick(Object mc) {
        try {
            Object player = mc.getClass().getField("player").get(mc);
            Object level = mc.getClass().getField("level").get(mc);
            Object gui = mc.getClass().getField("gui").get(mc);
            if (player == null || level == null) return;
            Object options = mc.getClass().getField("options").get(mc);
            options.getClass().getField("pauseOnLostFocus").setBoolean(options, false);
            Object currentScreen = gui.getClass().getMethod("screen").invoke(gui);
            if (currentScreen != null && currentScreen.getClass().getName().equals("net.minecraft.client.gui.screens.PauseScreen")) {
                gui.getClass().getMethod("setScreen", Class.forName("net.minecraft.client.gui.screens.Screen"))
                        .invoke(gui, new Object[]{null});
                currentScreen = gui.getClass().getMethod("screen").invoke(gui);
            }
            if (currentScreen != null) return;
            mark("ready");
            if (exists("hold") && !holding) {
                setKey(options, true);
                holding = true;
                mark("holding");
            }
            if (exists("release") && holding) {
                setKey(options, false);
                holding = false;
                mark("released");
            }
            if (exists("send-chat") && !sent) {
                Class<?> methodType = Class.forName("net.minecraft.client.gui.components.ChatComponent$ChatMethod");
                Object message = methodType.getField("MESSAGE").get(null);
                gui.getClass().getMethod("openChatScreen", methodType).invoke(gui, message);
                Object screen = gui.getClass().getMethod("screen").invoke(gui);
                if (screen == null) throw new IllegalStateException("chat screen did not open");
                var handle = screen.getClass().getMethod("handleChatInput", String.class, boolean.class);
                handle.invoke(screen, "DJ_VANILLA_REMOTE_CHAT", true);
                handle.invoke(screen, "/me DJ_VANILLA_REMOTE_COMMAND", true);
                gui.getClass().getMethod("setScreen", Class.forName("net.minecraft.client.gui.screens.Screen"))
                        .invoke(gui, new Object[]{null});
                sent = true;
                mark("sent");
            }
            Object hud = gui.getClass().getField("hud").get(gui);
            Object chat = hud.getClass().getMethod("getChat").invoke(hud);
            var messagesField = chat.getClass().getDeclaredField("allMessages");
            messagesField.setAccessible(true);
            Class<?> component = Class.forName("net.minecraft.network.chat.Component");
            for (Object line : (List<?>)messagesField.get(chat)) {
                Object content = line.getClass().getMethod("content").invoke(line);
                String text = (String)component.getMethod("getString").invoke(content);
                if (text.contains("DJ_VANILLA_SERVER_MESSAGE")) mark("saw-server");
                if (text.contains("DJ_VANILLA_PLAYER_MESSAGE")) mark("saw-player");
                if (text.contains("DJ_VANILLA_REMOTE_CHAT")) mark("saw-echo");
                if (text.contains("* Player0 DJ_VANILLA_REMOTE_COMMAND")) mark("saw-command");
            }
        } catch (Throwable e) { fail(e); }
    }

    private static void setKey(Object options, boolean down) throws Exception {
        Object key = options.getClass().getField("keyUp").get(options);
        key.getClass().getMethod("setDown", boolean.class).invoke(key, down);
    }
    private static boolean exists(String file) { return Files.exists(directory.resolve(file)); }
    private static void mark(String file) throws Exception {
        if (!exists(file)) Files.writeString(directory.resolve(file), "ok");
    }
    private static void fail(Throwable error) {
        try { Files.writeString(directory.resolve("error"), error.toString()); }
        catch (Exception ignored) { }
        error.printStackTrace();
    }
}
