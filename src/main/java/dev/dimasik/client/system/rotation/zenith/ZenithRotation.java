package dev.dimasik.client.system.rotation.zenith;

import dev.dimasik.client.system.rotation.RotationStrategy;
import java.io.*;
import java.nio.file.*;
import java.util.List;
import java.util.Random;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import dev.dimasik.client.system.feature.AiTesterUtils;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector2f;
import org.slf4j.LoggerFactory;

public final class ZenithRotation extends RotationStrategy {
    private record Models(BcCameraNet camera, KeyFixNet keys) {}
    private CompletableFuture<Models> loading;
    private boolean reloading;
    private final Random random = new Random();
    private ZenithCamera camera;
    private KeyFixNet keys;
    private Object world;
    private Object playerIdentity;
    private boolean attackSinceSample;
    private float previousCooldown = 1;

    public ZenithRotation() { super(Vec3.ZERO); }

    private static InputStream open(String name) throws IOException {
        for (Path path : List.of(modelDirectory().resolve(name), Path.of(name), Path.of("models", name), Path.of("..","models",name))) {
            if (Files.isRegularFile(path)) return Files.newInputStream(path);
        }
        InputStream in = ZenithRotation.class.getResourceAsStream("/models/" + name);
        if (in == null) throw new FileNotFoundException(name);
        return in;
    }

    public static Path modelDirectory() {
        return FabricLoader.getInstance().getConfigDir().resolve("skadi").resolve("zenith");
    }

    public void modelStatus() {
        Models current = loading == null ? null : loading.getNow(null);
        AiTesterUtils.m_6731("[FunTime] " + (reloading ? "Обновление модели..." : current == null
                ? "Модель ещё не загружена." : "Модель загружена: " + current.camera.source));
        AiTesterUtils.m_6731("[FunTime] Совместимая модель: " + modelDirectory().resolve("bc_camera_testnerv.json"));
        AiTesterUtils.m_6731("[FunTime] .neuro zenithreload — обновить; .neuro record/train — отдельная модель Neuro.");
    }

    /** Reload on a worker and keep the running model when validation fails. */
    public void reloadModel() {
        if (reloading) {
            AiTesterUtils.m_6731("[FunTime] Модель уже загружается.");
            return;
        }
        reloading = true;
        AiTesterUtils.m_6731("[FunTime] Проверка модели...");
        CompletableFuture.supplyAsync(ZenithRotation::loadModels).thenAccept(result -> Minecraft.getInstance().execute(() -> {
            reloading = false;
            if (result == null) {
                AiTesterUtils.m_6731("[FunTime] Ошибка загрузки или проверки; прежняя модель сохранена. Подробности в latest.log.");
                return;
            }
            loading = CompletableFuture.completedFuture(result);
            resetContext();
            AiTesterUtils.m_6731("[FunTime] Модель обновлена: " + result.camera.source);
        }));
    }

    private static Models loadModels() {
        try (var in = open("bc_camera_testnerv.json")) {
            BcCameraNet net = BcCameraNet.load(in);
            net.samplingTemperature = 1.0;
            KeyFixNet keys = null;
            try (var keyStream = open("bc_keyfix_4.json")) {
                keys = KeyFixNet.load(keyStream);
            } catch (FileNotFoundException | NoSuchFileException missing) {
                // Optional in Zenith. Variant 4 ships without a key correction model.
            } catch (Exception ex) {
                LoggerFactory.getLogger(ZenithRotation.class).warn("Cannot load optional FunTime key correction", ex);
            }
            return new Models(net, keys);
        } catch (Exception ex) {
            LoggerFactory.getLogger(ZenithRotation.class).error("Cannot load FunTime camera model", ex);
            return null;
        }
    }

    public void resetContext() {
        camera = null;
        world = null;
        playerIdentity = null;
        targetPosition = null;
        attackSinceSample = false;
        previousCooldown = 1;
    }

    public void sample(Vector2f current, LivingEntity target, double hold) {
        var player = f_11537.player;
        if (player == null || f_11537.level == null) { resetContext(); return; }
        if (loading == null) loading = CompletableFuture.supplyAsync(ZenithRotation::loadModels);
        Models models = loading.getNow(null);
        if (models == null) return;
        if (world != f_11537.level || playerIdentity != player || camera == null) {
            world = f_11537.level;
            playerIdentity = player;
            camera = new ZenithCamera(models.camera, random);
            keys = models.keys;
        }
        var s = new BcCameraNet.TickSample();
        s.playerX = player.getX(); s.playerY = player.getY(); s.playerZ = player.getZ();
        s.inputMask = mask(player.input.keyPresses);
        s.onGround = player.onGround();
        s.horizontalCollision = player.horizontalCollision;
        float cooldown = player.getAttackStrengthScale(0);
        s.attacked = attackSinceSample || cooldown < previousCooldown - 1e-4f;
        attackSinceSample = false;
        previousCooldown = cooldown;
        if (target != null && target.isAlive() && target.level() == world) {
            s.targetX = target.getX(); s.targetY = target.getY(); s.targetZ = target.getZ();
            s.targetId = target.getId(); s.candidateCount = 1;
            s.targetSneaking = target.isShiftKeyDown();
        }
        s.yaw = current.x; s.pitch = current.y;
        var o = f_11537.options;
        int pressed = mask(new Input(o.keyUp.isDown(),o.keyDown.isDown(),o.keyLeft.isDown(),o.keyRight.isDown(),
                o.keyJump.isDown(),o.keyShift.isDown(),o.keySprint.isDown()));
        double sensitivity = o.sensitivity().get() * 0.6F + 0.2F;
        camera.tick(s, pressed, sensitivity*sensitivity*sensitivity*8.0*0.15, hold);
    }

    private static int mask(Input i) {
        return (i.forward()?1:0)|(i.backward()?2:0)|(i.left()?4:0)|(i.right()?8:0)
                |(i.jump()?16:0)|(i.shift()?32:0)|(i.sprint()?64:0);
    }

    public Input correctInput(Input input) {
        if (camera == null || keys == null) return input;
        int original = mask(input), corrected = camera.correctInput(keys, original);
        return corrected == original ? input : new Input((corrected&1)!=0,(corrected&2)!=0,(corrected&4)!=0,
                (corrected&8)!=0,(corrected&16)!=0,input.shift(),(corrected&64)!=0);
    }

    @Override
    public Vector2f calculateRotation(Vector2f current, Vector2f ignored) {
        float[] result = camera == null ? null : camera.apply();
        return result == null ? new Vector2f(current) : new Vector2f(result[0], result[1]);
    }

    private static final float[][] EXPLOIT_OFFSETS = {
        {-0.1248f,-0.1747f},{-0.2745f,-0.2246f},{-0.2995f,-0.0749f},{-0.0749f,0.0499f},
        {0.4243f,0.4991f},{0.6239f,0.3993f},{0.1497f,0f},{-0.025f,-0.0749f},
        {-0.2246f,-0.2246f},{-0.1747f,-0.1747f}
    };

    public void afterAttack(boolean exploit, Vector2f current) {
        attackSinceSample = true;
        if (!exploit || f_11537.player == null || f_11537.gameMode == null) return;
        var player = f_11537.player;
        float yaw = player.getYRot(), pitch = player.getXRot();
        try {
            for (float[] offset : EXPLOIT_OFFSETS) {
                useMainHand(current.x + offset[0], Math.clamp(current.y + offset[1], -90f, 90f));
                useMainHand(current.x, current.y);
            }
        } finally {
            player.setYRot(yaw); player.setXRot(pitch);
        }
    }

    private void useMainHand(float yaw, float pitch) {
        var player = f_11537.player;
        player.setYRot(yaw); player.setXRot(pitch);
        var result = f_11537.gameMode.useItem(player, InteractionHand.MAIN_HAND);
        if (result instanceof InteractionResult.Success s && s.swingSource() == InteractionResult.SwingSource.CLIENT) {
            player.swing(InteractionHand.MAIN_HAND);
        }
    }
}
