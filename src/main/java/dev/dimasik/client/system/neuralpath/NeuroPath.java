package dev.dimasik.client.system.neuralpath;

import baritone.api.BaritoneAPI;
import com.mojang.blaze3d.platform.InputConstants;
import dev.dimasik.client.system.feature.AiTesterUtils;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.storage.LevelResource;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;

/** Experimental goal-conditioned imitation controller, independent of Baritone pathfinding. */
public final class NeuroPath {
    private static final NeuroPath INSTANCE = new NeuroPath();
    public static NeuroPath get() { return INSTANCE; }
    private static final int HORIZON = 20, SHORT_HORIZON = 4, SAMPLE_MAGIC = 0x4e505331;
    private final Path dir = FabricLoader.getInstance().getConfigDir().resolve("skadi/neuropath");
    private final Path samplesPath = dir.resolve("default.samples"), modelPath = dir.resolve("default.model");
    private final Path routesPath = dir.resolve("routes.txt");
    private final ExecutorService worker = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "Skadi-NeuroPath-trainer"); t.setDaemon(true); return t;
    });
    private final ArrayDeque<Frame> frames = new ArrayDeque<>();
    private DataOutputStream recording;
    private BufferedWriter routeWriter;
    private volatile MovementModel model;
    private volatile boolean training;
    private boolean initialized, running, controlling;
    private Object recordingWorld, activeWorld;
    private int count, tick, stuckTicks;
    private double targetX, targetY, targetZ, lastX, lastZ;
    private String routeWorld;
    private Point previousRoutePoint;
    private List<Point> activeRoute = List.of();
    private int routeIndex;

    private record Frame(double x, double y, double z, float[] features, boolean jump, boolean sprint) {}
    private record Point(double x, double y, double z) {
        double distance(double x, double y, double z) { return Math.sqrt((this.x-x)*(this.x-x) + (this.y-y)*(this.y-y) + (this.z-z)*(this.z-z)); }
    }

    public void initialize() {
        if (initialized) return;
        initialized = true;
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(Files.newInputStream(modelPath)))) {
            model = MovementModel.read(in);
        } catch (NoSuchFileException ignored) {
        } catch (IOException ex) { System.err.println("[NeuroPath] " + ex.getMessage()); }
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> { closeRecording(); release(mc); worker.shutdownNow(); });
    }
    private void say(String text) { AiTesterUtils.m_6731("[NeuroPath] " + text); }
    private void notifyClient(String text) { Minecraft.getInstance().execute(() -> say(text)); }

    public int record() {
        Minecraft mc = Minecraft.getInstance();
        if (recording != null || running || training) { say("Сначала останови текущую задачу или дождись обучения."); return 0; }
        if (mc.player == null || mc.level == null) { say("Сначала зайди в мир."); return 0; }
        try {
            Files.createDirectories(dir);
            if (Files.exists(samplesPath) && Files.size(samplesPath) > 0) {
                try (DataInputStream in = new DataInputStream(Files.newInputStream(samplesPath))) {
                    if (in.readInt() != SAMPLE_MAGIC) throw new IOException("Несовместимая запись");
                }
                if ((Files.size(samplesPath) - 4) % ((MovementModel.INPUTS + MovementModel.OUTPUTS) * 4L) != 0)
                    throw new IOException("Запись повреждена; сохрани копию и убери файл default.samples");
            }
            boolean newFile = !Files.exists(samplesPath) || Files.size(samplesPath) == 0;
            recording = new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(samplesPath, StandardOpenOption.CREATE, StandardOpenOption.APPEND)));
            if (newFile) recording.writeInt(SAMPLE_MAGIC);
            routeWriter = Files.newBufferedWriter(routesPath, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            routeWorld = worldKey(mc); previousRoutePoint = null;
            recordingWorld = mc.level; count = 0; frames.clear();
            say("Запись начата. Ходи вручную, огибай препятствия и прыгай. .npath stop — закончить запись.");
            return 1;
        } catch (IOException ex) { closeRecording(); say("Ошибка записи: " + ex.getMessage()); return 0; }
    }
    private void closeRecording() {
        if (recording != null) try { recording.close(); } catch (IOException ex) { System.err.println("[NeuroPath] " + ex.getMessage()); }
        if (routeWriter != null) try { routeWriter.close(); } catch (IOException ex) { System.err.println("[NeuroPath] " + ex.getMessage()); }
        routeWriter = null; previousRoutePoint = null;
        recording = null; recordingWorld = null; frames.clear();
    }
    public int stop() {
        boolean wasRecording = recording != null, wasRunning = running;
        if (wasRecording) { closeRecording(); say("Запись сохранена, новых примеров: " + count + ". Обучение: .npath train"); }
        if (wasRunning) { running = false; release(Minecraft.getInstance()); say("Движение остановлено."); }
        if (!wasRecording && !wasRunning) say(training ? "Обучение ещё выполняется." : "Запись и движение уже остановлены.");
        return 1;
    }
    public int status() {
        say("Запись: " + (recording != null) + ", обучение: " + training + ", модель: " + (model != null) + ", движение: " + running + ". Папка: " + dir);
        return 1;
    }
    public int train() {
        if (recording != null || running || training) { say("Сначала останови запись или движение и дождись обучения."); return 0; }
        if (!Files.isRegularFile(samplesPath)) { say("Нет записи. Сначала .npath record"); return 0; }
        training = true;
        say("Обучение начато в фоне; предыдущая модель остаётся доступной до окончания.");
        worker.execute(() -> {
            Path temp = null;
            try {
                List<MovementModel.Sample> samples = new ArrayList<>();
                long bytes = Files.size(samplesPath);
                int recordBytes = (MovementModel.INPUTS + MovementModel.OUTPUTS) * 4;
                if (bytes < 4 || (bytes - 4) % recordBytes != 0 || (bytes - 4) / recordBytes > 200_000)
                    throw new IOException("Запись повреждена или больше 200000 примеров");
                Random sampleRandom = new Random(19);
                try (DataInputStream in = new DataInputStream(new BufferedInputStream(Files.newInputStream(samplesPath)))) {
                    if (in.readInt() != SAMPLE_MAGIC) throw new IOException("Несовместимая запись");
                    for (int n = 0; n < (bytes - 4) / recordBytes; n++) {
                        float[] x = new float[MovementModel.INPUTS], y = new float[MovementModel.OUTPUTS];
                        for (int i = 0; i < x.length; i++) { x[i] = in.readFloat(); if (!Float.isFinite(x[i])) throw new IOException("Поврежденные данные"); }
                        for (int i = 0; i < y.length; i++) { y[i] = in.readFloat(); if (!Float.isFinite(y[i])) throw new IOException("Поврежденные данные"); }
                        MovementModel.Sample sample = new MovementModel.Sample(x, y);
                        if (samples.size() < 30_000) samples.add(sample);
                        else { int index = sampleRandom.nextInt(n + 1); if (index < samples.size()) samples.set(index, sample); }
                    }
                }
                if (samples.size() < 200) throw new IOException("Нужно хотя бы 200 примеров движения; запиши больше разных проходов");
                MovementModel next = new MovementModel();
                next.train(samples, 60);
                Files.createDirectories(dir); temp = Files.createTempFile(dir, "model-", ".tmp");
                try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(temp)))) { next.write(out); }
                try { Files.move(temp, modelPath, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING); }
                catch (AtomicMoveNotSupportedException ex) { Files.move(temp, modelPath, StandardCopyOption.REPLACE_EXISTING); }
                temp = null; model = next;
                notifyClient("Модель обучена на " + samples.size() + " примерах. Движение: .npath go <x> <y> <z>");
            } catch (Exception ex) { notifyClient("Ошибка обучения: " + ex.getMessage()); }
            finally { if (temp != null) try { Files.deleteIfExists(temp); } catch (IOException ignored) {} training = false; }
        });
        return 1;
    }
    public int go(int x, int y, int z) {
        Minecraft mc = Minecraft.getInstance();
        if (model == null) { say("Нет обученной модели. Запиши проходы и выполни .npath train"); return 0; }
        if (training || recording != null || running) { say("Сначала останови текущую задачу или дождись обучения."); return 0; }
        if (mc.player == null || mc.level == null) { say("Сначала зайди в мир."); return 0; }
        var pathing = BaritoneAPI.getProvider().getPrimaryBaritone().getPathingBehavior();
        if (pathing.hasPath() || pathing.isPathing() || pathing.getInProgress().isPresent()) {
            say("Сначала останови обычный Baritone."); return 0;
        }
        targetX = x + 0.5; targetY = y; targetZ = z + 0.5;
        activeRoute = findRecordedRoute(mc, targetX, targetY, targetZ); routeIndex = 0;
        activeWorld = mc.level; lastX = mc.player.getX(); lastZ = mc.player.getZ(); stuckTicks = 0; running = true;
        say("Экспериментальное движение к " + x + " " + y + " " + z + (activeRoute.isEmpty() ? ". Модель ведёт напрямую." : ". Найден записанный участок: " + activeRoute.size() + " точек.") + " Остановка: .npath stop"); return 1;
    }

    private void tick(Minecraft mc) {
        if (recording != null) capture(mc);
        if (running) drive(mc);
    }
    private void capture(Minecraft mc) {
        if (mc.player == null || mc.level == null || mc.level != recordingWorld) { stop(); return; }
        if (mc.gui.screen() != null || mc.isPaused()) { frames.clear(); previousRoutePoint = null; return; }
        try {
            var p = mc.player;
            Point point = new Point(p.getX(), p.getY(), p.getZ());
            if (previousRoutePoint == null || previousRoutePoint.distance(point.x, point.y, point.z) >= 0.65) {
                if (previousRoutePoint == null || previousRoutePoint.distance(point.x, point.y, point.z) > 3) {
                    routeWriter.write("@" + routeWorld); routeWriter.newLine();
                }
                routeWriter.write(point.x + " " + point.y + " " + point.z); routeWriter.newLine();
                previousRoutePoint = point;
            }
            frames.addLast(new Frame(p.getX(), p.getY(), p.getZ(), terrain(mc), mc.options.keyJump.isDown(), p.isSprinting()));
            if (frames.size() <= HORIZON) return;
            Frame[] f = frames.toArray(Frame[]::new); frames.removeFirst();
            if ((tick++ & 1) != 0) return;
            double dx = f[SHORT_HORIZON].x - f[0].x, dz = f[SHORT_HORIZON].z - f[0].z;
            double distance = Math.hypot(dx, dz);
            if (distance < 0.08 || Math.hypot(f[HORIZON].x - f[0].x, f[HORIZON].z - f[0].z) < 0.3 || distance > 3) return;
            float[] features = f[0].features;
            goal(features, f[HORIZON].x - f[0].x, f[HORIZON].y - f[0].y, f[HORIZON].z - f[0].z);
            for (float v : features) recording.writeFloat(v);
            recording.writeFloat((float)(dx / distance)); recording.writeFloat((float)(dz / distance));
            recording.writeFloat(f[0].jump ? 1 : -1); recording.writeFloat(f[0].sprint ? 1 : -1);
            count++;
            if (count % 100 == 0) recording.flush();
        } catch (IOException ex) { closeRecording(); say("Ошибка записи: " + ex.getMessage()); }
    }
    private float[] terrain(Minecraft mc) {
        float[] values = new float[MovementModel.INPUTS];
        BlockPos base = mc.player.blockPosition(); int i = 3;
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) for (int y = -1; y <= 1; y++) {
            BlockPos at = base.offset(x, y, z);
            var state = mc.level.getBlockState(at);
            values[i++] = !state.getFluidState().isEmpty() ? -1 : state.getCollisionShape(mc.level, at).isEmpty() ? 0 : 1;
        }
        return values;
    }
    private static void goal(float[] values, double x, double y, double z) {
        values[0] = (float)Mth.clamp(x / 5, -1, 1); values[1] = (float)Mth.clamp(y / 3, -1, 1); values[2] = (float)Mth.clamp(z / 5, -1, 1);
    }
    private static String worldKey(Minecraft mc) {
        String world = mc.getCurrentServer() != null ? "server:" + mc.getCurrentServer().ip
            : mc.getSingleplayerServer() != null ? "single:" + mc.getSingleplayerServer().getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize() : "unknown";
        return Base64.getUrlEncoder().withoutPadding().encodeToString((world + "|" + mc.level.dimension().identifier()).getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }
    private List<Point> findRecordedRoute(Minecraft mc, double x, double y, double z) {
        if (!Files.isRegularFile(routesPath)) return List.of();
        try {
            if (Files.size(routesPath) > 20_000_000) return List.of();
            List<Point> best = List.of(), segment = new ArrayList<>();
            String key = worldKey(mc), line; boolean matches = false;
            try (BufferedReader reader = Files.newBufferedReader(routesPath)) {
                while ((line = reader.readLine()) != null) {
                    if (line.startsWith("@")) {
                        if (matches) best = betterSegment(best, segment, mc, x, y, z);
                        matches = line.substring(1).equals(key); segment = new ArrayList<>();
                    } else if (matches && segment.size() < 30000) {
                        String[] parts = line.split(" ");
                        if (parts.length == 3) {
                            try {
                                Point p = new Point(Double.parseDouble(parts[0]), Double.parseDouble(parts[1]), Double.parseDouble(parts[2]));
                                if (Double.isFinite(p.x) && Double.isFinite(p.y) && Double.isFinite(p.z)) segment.add(p);
                            } catch (NumberFormatException ignored) {}
                        }
                    }
                }
            }
            return matches ? betterSegment(best, segment, mc, x, y, z) : best;
        } catch (IOException ex) { System.err.println("[NeuroPath] " + ex.getMessage()); return List.of(); }
    }
    private static List<Point> betterSegment(List<Point> best, List<Point> segment, Minecraft mc, double x, double y, double z) {
        int start = -1, end = -1; double startDistance = 2.5, endDistance = 2.5;
        for (int i = 0; i < segment.size(); i++) {
            Point p = segment.get(i); double d = p.distance(mc.player.getX(), mc.player.getY(), mc.player.getZ());
            if (d < startDistance) { startDistance = d; start = i; }
        }
        if (start < 0) return best;
        for (int i = start + 1; i < segment.size(); i++) {
            double d = segment.get(i).distance(x, y, z);
            if (d < endDistance) { endDistance = d; end = i; }
        }
        if (end <= start) return best;
        List<Point> route = List.copyOf(segment.subList(start, end + 1));
        return best.isEmpty() || route.size() < best.size() ? route : best;
    }
    private void drive(Minecraft mc) {
        if (mc.player == null || mc.level == null || mc.level != activeWorld) { running = false; release(mc); return; }
        if (mc.gui.screen() != null || mc.isPaused()) { release(mc); return; }
        var p = mc.player;
        if (Math.hypot(targetX - p.getX(), targetZ - p.getZ()) < 1.0 && Math.abs(targetY - p.getY()) < 1.5) {
            running = false; release(mc); say("Цель достигнута."); return;
        }
        var pathing = BaritoneAPI.getProvider().getPrimaryBaritone().getPathingBehavior();
        if (pathing.hasPath() || pathing.isPathing() || pathing.getInProgress().isPresent()) { running = false; release(mc); say("Остановлено: обычный Baritone тоже управляет движением."); return; }
        double goalX = targetX, goalY = targetY, goalZ = targetZ;
        if (!activeRoute.isEmpty()) {
            int nearest = routeIndex;
            double nearestDistance = activeRoute.get(nearest).distance(p.getX(), p.getY(), p.getZ());
            for (int i = routeIndex + 1; i <= Math.min(activeRoute.size() - 1, routeIndex + 4); i++) {
                double distance = activeRoute.get(i).distance(p.getX(), p.getY(), p.getZ());
                if (distance < nearestDistance) { nearestDistance = distance; nearest = i; }
            }
            routeIndex = nearest;
            while (routeIndex < activeRoute.size() - 1 && activeRoute.get(routeIndex).distance(p.getX(), p.getY(), p.getZ()) < 1.2) routeIndex++;
            int lookAhead = Math.min(activeRoute.size() - 1, routeIndex + 2);
            Point waypoint = activeRoute.get(lookAhead);
            goalX = waypoint.x; goalY = waypoint.y; goalZ = waypoint.z;
            if (routeIndex == activeRoute.size() - 1 && waypoint.distance(p.getX(), p.getY(), p.getZ()) < 1.2) activeRoute = List.of();
        }
        float[] features = terrain(mc); goal(features, goalX - p.getX(), goalY - p.getY(), goalZ - p.getZ());
        float[] output = model.predict(features);
        double length = Math.hypot(output[0], output[1]);
        if (!Double.isFinite(length) || length < 0.08) { running = false; release(mc); say("Модель не уверена в направлении. Запиши больше примеров."); return; }
        float wanted = (float)Math.toDegrees(Math.atan2(-output[0], output[1]));
        float turn = Mth.clamp(Mth.wrapDegrees(wanted - p.getYRot()), -12f, 12f);
        p.setYRot(p.getYRot() + turn);
        double radians = Math.toRadians(p.getYRot());
        BlockPos ahead = BlockPos.containing(p.getX() - Math.sin(radians) * 0.8, p.getY(), p.getZ() + Math.cos(radians) * 0.8);
        if (!mc.level.hasChunk(ahead.getX() >> 4, ahead.getZ() >> 4)) { running = false; release(mc); say("Остановка перед незагруженным чанком."); return; }
        var floor = mc.level.getBlockState(ahead.below());
        var feet = mc.level.getBlockState(ahead);
        if (p.onGround() && (floor.getCollisionShape(mc.level, ahead.below()).isEmpty() || !floor.getFluidState().isEmpty() || !feet.getFluidState().isEmpty())) {
            running = false; release(mc); say("Остановка перед краем или жидкостью."); return;
        }
        if (Math.hypot(p.getX() - lastX, p.getZ() - lastZ) < 0.015) stuckTicks++; else stuckTicks = 0;
        lastX = p.getX(); lastZ = p.getZ();
        if (stuckTicks > 80) { running = false; release(mc); say("Похоже, персонаж застрял. Запиши похожие препятствия."); return; }
        controlling = true;
        mc.options.keyUp.setDown(Math.abs(Mth.wrapDegrees(wanted - p.getYRot())) < 75);
        mc.options.keyDown.setDown(false); mc.options.keyLeft.setDown(false); mc.options.keyRight.setDown(false);
        mc.options.keyJump.setDown(output[2] > 0.1f); mc.options.keySprint.setDown(output[3] > 0);
    }
    private void release(Minecraft mc) {
        if (!controlling) return;
        controlling = false;
        for (KeyMapping key : new KeyMapping[]{mc.options.keyUp, mc.options.keyDown, mc.options.keyLeft, mc.options.keyRight, mc.options.keyJump, mc.options.keySprint})
            key.setDown(mc.gui.screen() == null && InputConstants.isKeyDown(mc.getWindow(), key.key.getValue()));
    }
}
