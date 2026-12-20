package dev.dimasik.client.system.neural;

import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.module.combat.Aura;
import dev.dimasik.client.system.feature.AiTesterUtils;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Records manual fighting and trains the Neuro model from it, all on this machine.
 *
 * <p>Recording stores raw ticks: where the camera looked, where the eyes were, which hitbox was in
 * front and when the player hit. Training derives the features and labels from that, so a recording
 * stays useful even if the feature layout changes later.
 *
 * <p>Capture runs on the client thread; training runs on one daemon worker and only publishes a
 * model once it has been written to disk.
 */
public final class NeuroTraining {
    private static final NeuroTraining INSTANCE = new NeuroTraining();
    public static NeuroTraining get() { return INSTANCE; }

    /** A target has to be this close and roughly in front to count as the one being fought. */
    private static final double PICK_RANGE = 8.0;
    private static final double PICK_CONE_DEGREES = 45.0;
    private static final double KEEP_CONE_DEGREES = 100.0;

    private final Path directory = FabricLoader.getInstance().getConfigDir().resolve("skadi/neuro");
    private final Path records = directory.resolve("records");
    private final Path models = directory.resolve("models");
    private final ExecutorService worker = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "Skadi-Neuro-Training");
        thread.setDaemon(true);
        return thread;
    });

    private String profile = "default";
    private volatile NeuroModel model;
    private boolean initialized;
    private volatile boolean training;

    private String recording;
    private final List<NeuroFrame> frames = new ArrayList<>();
    private LivingEntity held;
    private boolean pendingAttack;
    private Entity manualAttack;
    private int lastCaptureTick = Integer.MIN_VALUE;
    private long lastHud;
    private String captureStatus = "Остановлено";
    private String lastReport;
    private boolean pendingTraining;

    // ------------------------------------------------------------------ lifecycle

    public void initialize() {
        if (initialized) return;
        initialized = true;
        try {
            Files.createDirectories(records);
            Files.createDirectories(models);
            Path active = directory.resolve("active.txt");
            if (Files.exists(active)) profile = NeuroData.profile(Files.readString(active).trim());
            if (Files.isRegularFile(modelPath(profile))) model = NeuroData.loadModel(modelPath(profile));
        } catch (IOException | IllegalArgumentException ex) {
            System.err.println("[Neuro] Не удалось загрузить профиль: " + ex.getMessage());
        }
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
            if (recording != null) {
                try { NeuroRecordFile.write(recordPath(recording), new ArrayList<>(frames)); }
                catch (IOException ex) { System.err.println("[Neuro] " + ex.getMessage()); }
            }
            worker.shutdownNow();
        });
    }

    private Path recordPath(String name) { return records.resolve(name + ".csv"); }
    private Path modelPath(String name) { return models.resolve(name + ".model"); }

    private void notifyUser(String message) {
        Minecraft.getInstance().execute(() -> AiTesterUtils.m_6731("[Neuro] " + message));
    }

    private void rememberProfile(String name) throws IOException {
        Files.createDirectories(directory);
        Path temporary = Files.createTempFile(directory, "active-", ".tmp");
        try { Files.writeString(temporary, name); NeuroData.replace(temporary, directory.resolve("active.txt")); }
        finally { Files.deleteIfExists(temporary); }
    }

    public boolean isRecording() { return recording != null; }
    public boolean isBusy() { return training || isRecording(); }
    public boolean hasModel() { return model != null; }
    public NeuroModel model() { return model; }
    public boolean hasDefaultPendingTraining() { return pendingTraining; }
    public String profile() { return profile; }

    private boolean otherSystemBusy() {
        return dev.dimasik.client.system.neural.v2.NeuroTraining.anyBusy();
    }

    // ------------------------------------------------------------------ recording

    public int startDefault() {
        int started = start("capture_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12));
        if (started == 1) pendingTraining = true;
        return started;
    }

    public int start(String name) {
        if (isBusy() || otherSystemBusy()) { notifyUser("Сначала останови запись или дождись обучения."); return 0; }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) { notifyUser("Сначала зайди в мир."); return 0; }
        try {
            String selected = NeuroData.profile(name == null ? profile : name);
            Files.createDirectories(records);
            rememberProfile(selected);
            profile = selected;
            recording = selected;
            frames.clear();
            held = null;
            pendingAttack = false;
            lastCaptureTick = Integer.MIN_VALUE;
            captureStatus = "Дерись вручную";
            Aura aura = DimasikClient.m_9057().m_9049().m_2801().m_3576();
            if (aura.m_776()) aura.m_777();
            var manager = DimasikClient.m_9057().m_9052().m_6342();
            manager.releaseKeepingView(manager.getActiveStrategy());
            notifyUser("Запись §e" + selected + "§r начата. Дерись сам: Aura выключена, пишется только ручной аим по цели."
                + " .neuro save <имя> — остановить, обучить и сохранить модель.");
            return 1;
        } catch (IOException | IllegalArgumentException ex) { notifyUser(ex.getMessage()); return 0; }
    }

    /** Writes the recording out and returns its frames, or null when nothing was being recorded. */
    private List<NeuroFrame> closeRecording() throws IOException {
        if (recording == null) return null;
        String name = recording;
        List<NeuroFrame> saved = new ArrayList<>(frames);
        recording = null;
        frames.clear();
        held = null;
        pendingAttack = false;
        captureStatus = "Остановлено";
        NeuroRecordFile.write(recordPath(name), saved);
        return saved;
    }

    public int stop() {
        if (!isRecording()) { notifyUser("Запись уже остановлена."); return 0; }
        String name = recording;
        try {
            List<NeuroFrame> saved = closeRecording();
            long withTarget = saved.stream().filter(NeuroFrame::hasTarget).count();
            long attacks = saved.stream().filter(NeuroFrame::attack).count();
            notifyUser(String.format(Locale.ROOT,
                "Запись §e%s§r сохранена: %d тиков, с целью %d (%.1f с), ударов %d. .neuro save <имя> — обучить.",
                name, saved.size(), withTarget, withTarget / 20.0, attacks));
            return 1;
        } catch (IOException ex) { notifyUser("Ошибка сохранения: " + ex.getMessage()); return 0; }
    }

    public void setManualAttack(Entity entity) {
        manualAttack = isRecording() ? entity : null;
    }

    /** Marks the tick in which the player landed a hit; the attack rhythm is learned from these. */
    public void onAttackCompleted(Entity attacker, Entity victim) {
        if (recording == null) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || attacker != mc.player) return;
        // Only a click the player made themselves; an Aura hit must not shape the rhythm.
        if (!(victim instanceof LivingEntity) || victim != manualAttack) return;
        pendingAttack = true;
    }

    // ------------------------------------------------------------------ capture

    public void captureFrame(Minecraft mc) {
        if (recording == null) return;
        if (mc.player == null || mc.level == null) {
            notifyUser("Мир выгружен — запись остановлена.");
            stop();
            return;
        }
        int tick = mc.player.tickCount;
        if (tick == lastCaptureTick) return;
        lastCaptureTick = tick;
        boolean attack = pendingAttack;
        pendingAttack = false;
        if (mc.gui.screen() != null || mc.isPaused()) {
            captureStatus = "Пауза: закрой меню";
        } else if (DimasikClient.m_9057().m_9049().m_2801().m_3576().m_776()
                || DimasikClient.m_9057().m_9052().m_6342().getActiveStrategy() != null) {
            captureStatus = "Пауза: выключи Aura / автоматическое наведение";
        } else {
            held = pickTarget(mc);
            Vec3 eye = mc.player.getEyePosition();
            if (held != null) {
                AABB box = held.getBoundingBox();
                Vec3 center = box.getCenter();
                frames.add(new NeuroFrame(mc.player.getYRot(), mc.player.getXRot(),
                    eye.x, eye.y, eye.z, true, center.x, center.y, center.z,
                    (float)(box.getXsize() / 2.0), (float)box.getYsize(), attack));
                captureStatus = "Запись: " + held.getName().getString();
            } else {
                frames.add(new NeuroFrame(mc.player.getYRot(), mc.player.getXRot(),
                    eye.x, eye.y, eye.z, false, 0.0, 0.0, 0.0, 0.0F, 0.0F, attack));
                captureStatus = "Ожидание цели в 8 блоках";
            }
        }
        if (System.nanoTime() - lastHud >= 1_000_000_000L) {
            lastHud = System.nanoTime();
            mc.gui.hud.setOverlayMessage(Component.literal(
                "Neuro [" + recording + "] " + frames.size() + " тиков | " + captureStatus), false);
        }
    }

    /** Sticks to the entity already being fought while it stays in view, else takes the closest to the crosshair. */
    private LivingEntity pickTarget(Minecraft mc) {
        if (held != null && valid(mc, held) && offAxis(mc, held) <= KEEP_CONE_DEGREES) return held;
        LivingEntity best = null;
        double bestAngle = PICK_CONE_DEGREES;
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (!(entity instanceof LivingEntity living) || !valid(mc, living)) continue;
            double angle = offAxis(mc, living);
            if (angle < bestAngle) { bestAngle = angle; best = living; }
        }
        return best;
    }

    private boolean valid(Minecraft mc, LivingEntity entity) {
        return entity != mc.player && entity.isAlive() && !entity.isRemoved() && !entity.isSpectator()
            && !(entity instanceof ArmorStand)
            && mc.player.getEyePosition().distanceTo(entity.getBoundingBox().getCenter()) <= PICK_RANGE;
    }

    /** Absolute yaw/pitch that points at the centre of an entity's hitbox. */
    public static float[] targetAngles(Minecraft mc, LivingEntity entity) {
        Vec3 eye = mc.player.getEyePosition();
        Vec3 center = entity.getBoundingBox().getCenter();
        return NeuroFeatures.angles(eye.x, eye.y, eye.z, center.x, center.y, center.z);
    }

    private double offAxis(Minecraft mc, LivingEntity entity) {
        Vec3 view = mc.player.getViewVector(1.0F).normalize();
        Vec3 to = entity.getBoundingBox().getCenter().subtract(mc.player.getEyePosition()).normalize();
        return Math.toDegrees(Math.acos(Mth.clamp(view.dot(to), -1.0, 1.0)));
    }

    // ------------------------------------------------------------------ training

    public int train() { return trainRecord(null, null); }
    public int trainAndSaveCurrent() { return trainAndSave(profile); }

    public int trainAndSave(String name) {
        try { return trainRecord(recording != null ? recording : profile, NeuroData.profile(name)); }
        catch (IllegalArgumentException ex) { notifyUser(ex.getMessage()); return 0; }
    }

    public int retrain(String name) {
        if (isBusy() || otherSystemBusy()) { notifyUser("Сначала останови запись или дождись обучения."); return 0; }
        try {
            String selected = NeuroData.profile(name);
            if (!Files.isRegularFile(modelPath(selected))) { notifyUser("Модель не найдена: " + selected); return 0; }
            String source = NeuroSources.read(directory, selected);
            if (source == null || !Files.isRegularFile(recordPath(source))) {
                notifyUser("Не найдена запись для модели " + selected + "; обучение не запущено.");
                return 0;
            }
            notifyUser("Повторное обучение " + selected + " по записи " + source + ".");
            return trainRecord(source, selected);
        } catch (IOException | IllegalArgumentException ex) {
            notifyUser("Не удалось найти запись: " + ex.getMessage());
            return 0;
        }
    }

    /**
     * Trains on one recording, or on every recording when {@code record} is null, and saves the
     * result as {@code output} (defaulting to the recording's own name, or {@code all}).
     */
    public int trainRecord(String record, String output) {
        if (training || otherSystemBusy()) { notifyUser("Дождись окончания обучения."); return 0; }
        try {
            if (isRecording()) closeRecording();
            List<Path> sources = new ArrayList<>();
            if (record == null) {
                sources.addAll(list(records, ".csv"));
            } else {
                Path single = recordPath(NeuroData.profile(record));
                if (Files.isRegularFile(single)) sources.add(single);
            }
            if (sources.isEmpty()) {
                notifyUser(record == null
                    ? "Записей нет — сначала .neuro start default"
                    : "Запись §e" + record + "§r не найдена");
                return 0;
            }
            String sourceName = record == null ? "all" : NeuroData.profile(record);
            String destination = output == null ? sourceName : NeuroData.profile(output);
            training = true;
            lastReport = null;
            notifyUser("Обучение §e" + destination + "§r на " + sources.size()
                + (sources.size() == 1 ? " записи..." : " записях..."));
            worker.submit(() -> {
                long started = System.currentTimeMillis();
                try {
                    List<List<NeuroFrame>> loaded = new ArrayList<>();
                    for (Path path : sources) loaded.add(NeuroRecordFile.read(path));
                    NeuroTrainer.Trained trained = NeuroTrainer.train(loaded, destination,
                        message -> { lastReport = message; notifyUser("§7" + message); });
                    if (Thread.currentThread().isInterrupted()) return;
                    if (Files.isRegularFile(modelPath(destination))) {
                        Path backup = models.resolve(destination + ".model.backup-"
                            + UUID.randomUUID().toString().substring(0, 8));
                        Files.copy(modelPath(destination), backup);
                    }
                    NeuroData.saveModel(modelPath(destination), trained.model());
                    NeuroSources.write(directory, destination, sourceName);
                    rememberProfile(destination);
                    NeuroTrainingResult result = trained.result();
                    Minecraft.getInstance().execute(() -> {
                        profile = destination;
                        model = trained.model();
                        training = false;
                        pendingTraining = false;
                        notifyUser(String.format(Locale.ROOT,
                            "Модель §e%s§r готова за %.1f с: %d сэмплов, %d эпох, val NLL %.3f, ошибка yaw %.2f°, интервалов ударов %d",
                            destination, (System.currentTimeMillis() - started) / 1000.0, result.samples(),
                            result.epochs(), result.validationNll(), result.yawError(), result.attackIntervals()));
                        notifyUser(String.format(Locale.ROOT,
                            "§7Симуляция: ошибка прицела %.1f°, в хитбоксе %.0f%%",
                            result.simulatedError(), result.simulatedHitRate() * 100.0));
                        if (result.attackIntervals() == 0)
                            notifyUser("§7В записи нет ударов по цели — Aura будет бить по кулдауну");
                        notifyUser("Включить: Aura → Aim mode → Neuro");
                    });
                } catch (Exception ex) {
                    String message = ex.getMessage() == null ? ex.toString() : ex.getMessage();
                    Minecraft.getInstance().execute(() -> {
                        training = false;
                        notifyUser("Обучение не удалось: " + message);
                    });
                }
            });
            return 1;
        } catch (IOException | IllegalArgumentException ex) { notifyUser(ex.getMessage()); return 0; }
    }

    // ------------------------------------------------------------------ models

    public int save(String name) {
        if (training || otherSystemBusy()) { notifyUser("Дождись окончания обучения."); return 0; }
        if (isRecording() || pendingTraining) return trainAndSave(name == null ? profile : name);
        try {
            String selected = NeuroData.profile(name == null ? profile : name);
            NeuroModel current = model;
            if (current == null) {
                notifyUser("Модели нет. Начни запись: .neuro start default, затем .neuro save <имя>.");
                return 0;
            }
            NeuroData.saveModel(modelPath(selected), current.renamed(selected));
            String source = NeuroSources.read(directory, profile);
            if (source != null) NeuroSources.write(directory, selected, source);
            notifyUser("Модель сохранена: " + selected);
            return 1;
        } catch (IOException | IllegalArgumentException ex) { notifyUser(ex.getMessage()); return 0; }
    }

    public int load(String name) {
        if (isBusy() || otherSystemBusy()) { notifyUser("Сначала останови запись или дождись обучения."); return 0; }
        try {
            String selected = NeuroData.profile(name == null ? profile : name);
            Path path = modelPath(selected);
            if (!Files.isRegularFile(path)) {
                List<Path> available = list(models, ".model");
                if (available.isEmpty()) { notifyUser("Моделей нет: обучи через .neuro start default → .neuro save <имя>"); return 0; }
                path = available.get(0);
                selected = stem(path);
                notifyUser("Модель §e" + name + "§r не найдена, загружаю §e" + selected + "§r.");
            }
            NeuroModel loaded = NeuroData.loadModel(path);
            rememberProfile(selected);
            profile = selected;
            model = loaded;
            notifyUser("Нейро-ротация §e" + selected + "§r активна.");
            return 1;
        } catch (IOException | IllegalArgumentException ex) {
            notifyUser("Не удалось загрузить модель: " + ex.getMessage());
            return 0;
        }
    }

    public int list() {
        try {
            List<Path> csv = list(records, ".csv");
            notifyUser("Записи (" + csv.size() + "):");
            for (Path path : csv)
                notifyUser(String.format(Locale.ROOT, " §e%s§r — %.1f КБ", stem(path), Files.size(path) / 1024.0));
            List<Path> onDisk = list(models, ".model");
            NeuroModel current = model;
            notifyUser("Модели (" + onDisk.size() + "):");
            for (Path path : onDisk) {
                String name = stem(path);
                boolean active = current != null && current.name().equals(name);
                notifyUser(" §e" + name + "§r" + (active ? " §a(активна)" : ""));
            }
            notifyUser("Папка: " + directory);
            return 1;
        } catch (IOException ex) { notifyUser(ex.getMessage()); return 0; }
    }

    public int status() {
        NeuroModel current = model;
        if (isRecording()) {
            long withTarget = frames.stream().filter(NeuroFrame::hasTarget).count();
            notifyUser(String.format(Locale.ROOT, "Идёт запись §e%s§r: %d тиков, с целью %d (%.1f с) | %s",
                recording, frames.size(), withTarget, withTarget / 20.0, captureStatus));
        } else {
            notifyUser(profile + " | " + (training ? "обучение" : captureStatus)
                + " | " + (current == null ? "модели нет — Neuro ожидает обучение" : "модель загружена"));
        }
        if (current != null) {
            notifyUser(String.format(Locale.ROOT,
                "Модель §e%s§r: %d сэмплов, val NLL %.3f, ошибка yaw %.2f°, реакция %d тиков, интервалов ударов %d",
                current.name(), current.samples(), current.validationNll(), current.yawError(),
                current.reaction(), current.attackIntervalCount()));
            notifyUser(String.format(Locale.ROOT, "§7Симуляция: ошибка прицела %.1f°, в хитбоксе %.0f%%",
                current.simulatedError(), current.simulatedHitRate() * 100.0));
        }
        if (training && lastReport != null) notifyUser("§7" + lastReport);
        return 1;
    }

    public List<String> recordNames() {
        try { return list(records, ".csv").stream().map(NeuroTraining::stem).toList(); }
        catch (IOException ex) { return List.of(); }
    }

    public List<String> modelNames() {
        try { return list(models, ".model").stream().map(NeuroTraining::stem).toList(); }
        catch (IOException ex) { return List.of(); }
    }

    private static List<Path> list(Path directory, String suffix) throws IOException {
        if (!Files.isDirectory(directory)) return List.of();
        try (var stream = Files.list(directory)) {
            Path[] found = stream.filter(path -> path.getFileName().toString().endsWith(suffix)).toArray(Path[]::new);
            Arrays.sort(found, Comparator.comparing(path -> path.getFileName().toString()));
            return List.of(found);
        }
    }

    private static String stem(Path path) {
        String name = path.getFileName().toString();
        int dot = name.lastIndexOf('.');
        return dot > 0 ? name.substring(0, dot) : name;
    }
}
