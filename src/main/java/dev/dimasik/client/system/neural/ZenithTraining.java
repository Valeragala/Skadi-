package dev.dimasik.client.system.neural;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.system.feature.AiTesterUtils;
import dev.dimasik.client.system.rotation.zenith.BcCameraNet;
import dev.dimasik.client.system.rotation.zenith.ZenithRotation;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Input;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.concurrent.*;

/** Records the same model inputs that Zenith uses, paired with the next manual mouse movement. */
public final class ZenithTraining {
    private static final ZenithTraining INSTANCE = new ZenithTraining();
    public static ZenithTraining get() { return INSTANCE; }
    private final Path directory = FabricLoader.getInstance().getConfigDir().resolve("skadi/neuro");
    private final ExecutorService worker = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "Skadi-Zenith-Training"); t.setDaemon(true); return t;
    });
    private BufferedWriter writer;
    private Path samples;
    private BcCameraNet model;
    private BcCameraNet.History history;
    private Object world;
    private LivingEntity target;
    private int tick = Integer.MIN_VALUE, count;
    private long time, lastHud;
    private float yaw, pitch, cooldown = 1;
    private double[] pending;
    private boolean pendingStart = true, training;

    public void initialize() {
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
            try { close(); } catch (IOException ex) { System.err.println("[Neuro v2] " + ex); }
            worker.shutdownNow();
        });
    }

    public boolean isRecording() { return writer != null; }
    public boolean hasPending() { return samples != null && !training; }
    public boolean isBusy() { return training || isRecording(); }
    private void message(String value) {
        Minecraft.getInstance().execute(() -> AiTesterUtils.m_6731("[Neuro v2] " + value));
    }

    public int status() {
        message((training ? "Обучение" : isRecording() ? "Идёт запись" : hasPending() ? "Запись готова к обучению" : "Остановлено")
            + "; семплов: " + count + "; минимум: " + NeuroData.MIN_SAMPLES);
        return 1;
    }

    public void list() {
        Path profiles = directory.resolve("zenith");
        try {
            if (!Files.isDirectory(profiles)) { message("Профилей Zenith пока нет."); return; }
            try (var files = Files.list(profiles)) {
                String names = files.map(p -> p.getFileName().toString()).filter(n -> n.endsWith(".json"))
                    .sorted().collect(java.util.stream.Collectors.joining(", "));
                message(names.isEmpty() ? "Профилей Zenith пока нет." : "Модели Zenith: " + names);
            }
        } catch (IOException ex) { message("Ошибка списка моделей: " + ex.getMessage()); }
    }

    public int start() {
        Minecraft mc = Minecraft.getInstance();
        if (isBusy() || NeuroTraining.get().isBusy()) { message("Останови запись или дождись обучения."); return 0; }
        if (mc.player == null || mc.level == null) { message("Сначала зайди в мир."); return 0; }
        try (InputStream in = ZenithTraining.class.getResourceAsStream("/models/bc_camera_testnerv.json")) {
            if (in == null) throw new IOException("В JAR нет базовой модели Zenith");
            BcCameraNet loaded = BcCameraNet.load(in);
            loaded.holdFraction = 0.5;
            Files.createDirectories(directory);
            Path file = Files.createTempFile(directory, "zenith-recording-", ".jsonl");
            BufferedWriter next = Files.newBufferedWriter(file, StandardCharsets.UTF_8, StandardOpenOption.APPEND);
            model = loaded; samples = file; writer = next; count = 0;
            clearObservation();
            var aura = DimasikClient.m_9057().m_9049().m_2801().m_3576();
            if (aura.m_776()) aura.m_777();
            var rotations = DimasikClient.m_9057().m_9052().m_6342();
            rotations.releaseKeepingView(rotations.getActiveStrategy());
            message("Запись начата. Наводись вручную; минимум 1000 семплов. .neuro save <имя> — обучить и включить модель.");
            return 1;
        } catch (Exception ex) { message("Не удалось начать запись: " + ex.getMessage()); return 0; }
    }

    private void clearObservation() {
        history = null; world = null; target = null; tick = Integer.MIN_VALUE;
        time = 0; pending = null; pendingStart = true; cooldown = 1;
    }

    private static int mask(Input i) {
        return (i.forward()?1:0)|(i.backward()?2:0)|(i.left()?4:0)|(i.right()?8:0)
            |(i.jump()?16:0)|(i.shift()?32:0)|(i.sprint()?64:0);
    }

    private LivingEntity findTarget(Minecraft mc) {
        LivingEntity best = null; double bestAngle = 50;
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (!(entity instanceof LivingEntity living) || entity == mc.player || !living.isAlive()
                || living.isRemoved() || living.isSpectator() || mc.player.distanceToSqr(living) > 36
                || !mc.player.hasLineOfSight(living)) continue;
            float[] angles = NeuroTraining.targetAngles(mc, living);
            double angle = Math.hypot(Mth.wrapDegrees(angles[0] - mc.player.getYRot()), angles[1] - mc.player.getXRot());
            if (living == target) angle -= 5;
            if (angle < bestAngle) { bestAngle = angle; best = living; }
        }
        return best;
    }

    private void tick(Minecraft mc) {
        if (writer == null) return;
        if (mc.player == null || mc.level == null) { stop(); return; }
        try {
            if (mc.gui.screen() != null || mc.isPaused()
                || DimasikClient.m_9057().m_9049().m_2801().m_3576().m_776()
                || DimasikClient.m_9057().m_9052().m_6342().getActiveStrategy() != null) {
                clearObservation();
            } else {
                LivingEntity next = findTarget(mc);
                if (next == null) clearObservation();
                else observe(mc, next);
            }
            if (count >= NeuroData.MAX_SAMPLES) {
                close(); message("Достигнут предел " + NeuroData.MAX_SAMPLES + "; .neuro save <имя> — обучить."); return;
            }
            if (System.nanoTime() - lastHud > 1_000_000_000L) {
                lastHud = System.nanoTime();
                mc.gui.hud.setOverlayMessage(Component.literal("Neuro v2: " + count + " семплов | .neuro save <имя>"), false);
                writer.flush();
            }
        } catch (Exception ex) {
            try { close(); } catch (IOException ignored) {}
            message("Ошибка записи: " + ex.getMessage() + "; файл сохранён: " + samples);
        }
    }

    private void observe(Minecraft mc, LivingEntity next) throws IOException {
        int nowTick = mc.player.tickCount;
        long now = System.nanoTime();
        if (world == mc.level && target == next && tick == nowTick) return;
        float nowYaw = mc.player.getYRot(), nowPitch = mc.player.getXRot();
        if (!Float.isFinite(nowYaw) || !Float.isFinite(nowPitch)) { clearObservation(); return; }
        boolean continuous = world == mc.level && target == next && nowTick == tick + 1
            && now > time && now - time < NeuroCaptureSequence.MAX_GAP_NANOS && pending != null;
        float dy = continuous ? NeuroData.wrap(nowYaw - yaw) : 0;
        float dp = continuous ? nowPitch - pitch : 0;
        if (continuous && (Math.abs(dy) > 90 || Math.abs(dp) > 60)) continuous = false;
        if (!continuous) { history = model.createHistory(); pendingStart = true; }
        if (continuous) {
            JsonObject row = new JsonObject(); JsonArray values = new JsonArray();
            for (double value : pending) {
                if (!Double.isFinite(value)) { clearObservation(); return; }
                values.add(value);
            }
            row.add("x", values); row.addProperty("yaw", dy); row.addProperty("pitch", dp);
            row.addProperty("start", pendingStart); writer.write(row.toString()); writer.newLine(); count++;
        }
        var s = new BcCameraNet.TickSample();
        s.playerX=mc.player.getX(); s.playerY=mc.player.getY(); s.playerZ=mc.player.getZ();
        s.inputMask=mask(mc.player.input.keyPresses); s.onGround=mc.player.onGround();
        s.horizontalCollision=mc.player.horizontalCollision;
        float currentCooldown=mc.player.getAttackStrengthScale(0);
        s.attacked=continuous && currentCooldown < cooldown - 1e-4f; cooldown=currentCooldown;
        s.targetX=next.getX(); s.targetY=next.getY(); s.targetZ=next.getZ();
        s.targetId=next.getId(); s.candidateCount=1; s.targetSneaking=next.isShiftKeyDown();
        s.yaw=nowYaw; s.pitch=nowPitch;
        s.yawDelta=continuous ? nowYaw-yaw : 0; s.pitchDelta=continuous ? nowPitch-pitch : 0;
        s.validDelta=continuous && Math.abs(s.yawDelta)<=180;
        history.appendSample(s);
        double sensitivity=mc.options.sensitivity().get()*0.6F+0.2F;
        double[] features=model.buildFeatures(history, sensitivity*sensitivity*sensitivity*8.0*0.15);
        var o=mc.options;
        int pressed=mask(new Input(o.keyUp.isDown(), o.keyDown.isDown(), o.keyLeft.isDown(), o.keyRight.isDown(),
            o.keyJump.isDown(), o.keyShift.isDown(), o.keySprint.isDown()));
        pending=model.appendInputFeatures(features, pressed);
        pendingStart=!continuous;
        world=mc.level; target=next; tick=nowTick; time=now; yaw=nowYaw; pitch=nowPitch;
    }

    private void close() throws IOException {
        BufferedWriter current=writer; writer=null;
        if (current != null) current.close();
        clearObservation();
    }

    public int stop() {
        if (!isRecording()) { message("Запись не идёт."); return 0; }
        try { close(); message("Сохранено " + count + " семплов. .neuro save <имя> — обучить."); return 1; }
        catch (IOException ex) { message("Ошибка сохранения: " + ex.getMessage()); return 0; }
    }

    public int save(String requestedName) {
        if (training || samples == null) { message("Нет записи или обучение уже идёт."); return 0; }
        final String name;
        try { name=NeuroData.profile(requestedName); }
        catch (IllegalArgumentException ex) { message(ex.getMessage()); return 0; }
        if (count < NeuroData.MIN_SAMPLES) { message("Нужно минимум " + NeuroData.MIN_SAMPLES + " семплов; сейчас " + count + "."); return 0; }
        try {
            Path runtime=NeuroPythonTrainer.prepare(directory);
            Path python=NeuroPythonTrainer.pythonExecutable(runtime);
            close(); training=true; Path data=samples;
            message("Python дообучает модель Zenith: " + count + " семплов. Имя: " + name);
            worker.submit(() -> train(runtime, python, data, name));
            return 1;
        } catch (IOException ex) { message("Ошибка: " + ex.getMessage()); return 0; }
    }

    private void train(Path runtime, Path python, Path data, String name) {
        Process process=null;
        try {
            Path job=Files.createTempDirectory(directory, "zenith-job-");
            Path base=job.resolve("base.json"), candidate=job.resolve("candidate.json"), log=job.resolve("training.log");
            if (!Files.isRegularFile(python)) {
                if (!System.getProperty("os.name", "").startsWith("Windows"))
                    throw new IOException("Установи Python/PyTorch через .neuro python и setup.ps1");
                message("Подготавливаю Python/PyTorch; при первой установке нужен интернет.");
                Path setupLog=job.resolve("setup.log");
                process=new ProcessBuilder("powershell.exe", "-NoProfile", "-NonInteractive", "-ExecutionPolicy", "BYPASS",
                    "-File", runtime.resolve("setup.ps1").toString())
                    .directory(runtime.toFile()).redirectErrorStream(true).redirectOutput(setupLog.toFile()).start();
                if (!process.waitFor(30, TimeUnit.MINUTES) || process.exitValue()!=0 || !Files.isRegularFile(python))
                    throw new IOException("Не удалось подготовить Python/PyTorch; лог: " + setupLog);
                process=null;
            }
            try (InputStream in=ZenithTraining.class.getResourceAsStream("/models/bc_camera_testnerv.json")) {
                if (in==null) throw new IOException("Нет базовой модели Zenith");
                Files.copy(in, base);
            }
            ProcessBuilder builder=new ProcessBuilder(python.toString(), "-u", runtime.resolve("zenith_train.py").toString(),
                "--base", base.toString(), "--samples", data.toString(), "--output", candidate.toString());
            builder.directory(runtime.toFile()); builder.redirectErrorStream(true); builder.redirectOutput(log.toFile());
            builder.environment().put("PYTHONIOENCODING", "utf-8"); process=builder.start();
            long deadline=System.nanoTime()+TimeUnit.MINUTES.toNanos(30);
            String last="";
            while (!process.waitFor(1, TimeUnit.SECONDS)) {
                if (System.nanoTime()>=deadline) throw new IOException("Тайм-аут Python; лог: " + log);
                if (Files.exists(log) && Files.size(log)<256_000) {
                    String text=new String(Files.readAllBytes(log), StandardCharsets.UTF_8);
                    String latest="";
                    for (String line : text.split("\\R")) {
                        if (line.startsWith("NEURO ")) latest=line;
                    }
                    if (!latest.isEmpty() && !latest.equals(last)) { last=latest; message(latest.substring(6)); }
                }
            }
            if (process.exitValue()!=0) {
                String detail=Files.readString(log, StandardCharsets.UTF_8);
                if (detail.length()>1200) detail=detail.substring(detail.length()-1200);
                throw new IOException(detail + " | лог: " + log);
            }
            try (InputStream in=Files.newInputStream(candidate)) { BcCameraNet.load(in); }
            Path saved=directory.resolve("zenith").resolve(name + ".json");
            Files.createDirectories(saved.getParent());
            NeuroData.replace(candidate, saved);
            activate(saved);
            Minecraft.getInstance().execute(() -> {
                training=false; samples=null;
                DimasikClient.m_9057().m_9049().m_2813().getZenithRotation().reloadModel();
                message("Модель " + name + " обучена и сохранена. Идёт загрузка для профилей Aura с FuntimeTest или FuntimeTest2. Команда для повторной загрузки — .neuro load " + name);
            });
        } catch (Exception ex) {
            if (ex instanceof InterruptedException) Thread.currentThread().interrupt();
            message("Обучение не завершено: " + ex.getMessage() + "; запись сохранена: " + data);
            Minecraft.getInstance().execute(() -> training=false);
        } finally { if (process!=null && process.isAlive()) process.destroyForcibly(); }
    }

    private static void activate(Path saved) throws IOException {
        Path destination=ZenithRotation.modelDirectory().resolve("bc_camera_testnerv.json");
        Files.createDirectories(destination.getParent());
        Path temp=Files.createTempFile(destination.getParent(), "model-", ".tmp");
        try { Files.copy(saved, temp, StandardCopyOption.REPLACE_EXISTING); NeuroData.replace(temp, destination); }
        finally { Files.deleteIfExists(temp); }
    }

    public boolean loadIfPresent(String requestedName) {
        final String name;
        try { name=NeuroData.profile(requestedName); } catch (IllegalArgumentException ex) { return false; }
        Path file=directory.resolve("zenith").resolve(name + ".json");
        if (!Files.isRegularFile(file)) return false;
        if (isBusy() || NeuroTraining.get().isBusy()) { message("Останови запись или дождись обучения."); return true; }
        try (InputStream in=Files.newInputStream(file)) {
            BcCameraNet.load(in); activate(file);
            DimasikClient.m_9057().m_9049().m_2813().getZenithRotation().reloadModel();
            message("Загружается модель " + name + " для профилей Aura с FuntimeTest или FuntimeTest2.");
        } catch (Exception ex) { message("Не удалось загрузить модель: " + ex.getMessage()); }
        return true;
    }
}
