package dev.dimasik.client.system.rotation;

import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.system.rotation.toshibaneuro.*;
import java.io.IOException;
import java.io.InputStream;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector2f;

/** Toshiba's pretrained neural rotation, adapted to Dimasik's rotation manager. */
public final class ToshibaNeuroRotation extends RotationStrategy {
    private final MotionFeaturePipeline pipeline = new MotionFeaturePipeline();
    private NeuroPredictor model;
    private boolean attemptedLoad;
    private LivingEntity target, attackedTarget;
    private Object world, player;
    private long lastUpdate, lastAttack;
    private int lastTick = Integer.MIN_VALUE;
    private float previousYaw, previousPitch;
    private Vector2f cached;

    public ToshibaNeuroRotation() { super(null, Speed.SLOW); }

    private boolean loadModel() {
        if (!attemptedLoad) {
            attemptedLoad = true;
            try (InputStream stream = ToshibaNeuroRotation.class.getResourceAsStream("/assets/dimasik/neuro/toshiba/dgsgs.nrm")) {
                if (stream == null) throw new IOException("Model resource missing");
                model = NeuroPredictor.load(stream);
            } catch (IOException e) {
                System.err.println("[Neurov2] Could not load Toshiba model: " + e.getMessage());
            }
        }
        return model != null;
    }

    private void resetPlayback() {
        if (model != null) model.reset();
        pipeline.reset();
        target = null; player = null; world = null;
        lastTick = Integer.MIN_VALUE; lastUpdate = 0; cached = null;
    }

    @Override public void m_1801() { resetPlayback(); }

    public void recordAttack(LivingEntity entity) {
        attackedTarget = entity;
        lastAttack = System.nanoTime();
    }

    @Override public Vector2f calculateRotation(Vector2f current, Vector2f requested) {
        if (f_25114) { resetPlayback(); return new Vector2f(requested); }
        if (f_11537.player == null || f_11537.level == null || f_11537.gui.screen() != null
                || f_11537.isPaused() || f_11537.player.isBlocking() || !loadModel()) {
            resetPlayback(); return new Vector2f(current);
        }
        LivingEntity next = DimasikClient.m_9057().m_9049().m_2801().m_3576().m_1114();
        if (next == null || !next.isAlive() || next.isRemoved()) {
            resetPlayback(); return new Vector2f(current);
        }
        long now = System.nanoTime();
        int tick = f_11537.player.tickCount;
        if (next != target || world != f_11537.level || player != f_11537.player
                || (lastUpdate != 0 && (now <= lastUpdate || now-lastUpdate > 250_000_000L))) {
            resetPlayback(); target=next; world=f_11537.level; player=f_11537.player;
        }
        if (tick == lastTick && cached != null) return new Vector2f(cached);
        if (lastUpdate != 0 && (tick != lastTick+1
                || Math.abs(Mth.wrapDegrees(current.x-previousYaw)) > 0.01F
                || Math.abs(current.y-previousPitch) > 0.01F)) {
            model.reset(); pipeline.reset();
        }
        AABB box = next.getBoundingBox();
        Vec3 eye = f_11537.player.getEyePosition();
        Vec3 point = CombatContextFeatures.defaultPoint(box, eye);
        float sinceAttack = next == attackedTarget && lastAttack != 0
                ? Mth.clamp((now-lastAttack)/1.0e9F, 0, 3) : 3;
        float gcd = CombatMotionSchema.rotationGcd(f_11537.options.sensitivity().get().floatValue());
        float[] features = CombatContextFeatures.capture(f_11537, next, box, point, current.x, current.y, 0.05F, sinceAttack);
        RotationStep step = pipeline.update(model, features, current.y, gcd,
                new PitchStepBounds(-90-current.y, 90-current.y), AimProjection.from(box, eye, point));
        float yaw = current.x+step.yaw();
        float pitch = Mth.clamp(current.y+step.pitch(), -90, 90);
        pipeline.observe(Mth.wrapDegrees(yaw-current.x), pitch-current.y, gcd, 0.05F);
        previousYaw=yaw; previousPitch=pitch; lastTick=tick; lastUpdate=now;
        cached = new Vector2f(yaw,pitch);
        return new Vector2f(cached);
    }

    public boolean canAttack(LivingEntity entity, Vec3 eye, Vector2f rotation, double reach, boolean throughWalls, int sentTick) {
        if (entity == null || entity != target || model == null || cached == null || eye == null || rotation == null
                || f_11537.player == null || f_11537.level == null || f_11537.gui.screen() != null
                || f_11537.player.isBlocking() || (lastTick != sentTick && lastTick != f_11537.player.tickCount)
                || DimasikClient.m_9057().m_9049().m_2813().getActiveRotation() != this) return false;
        var hit = HitboxAimPoint.rayIntersection(eye, rotation, entity.getBoundingBox(),
                Math.min(reach, f_11537.player.entityInteractionRange()));
        return hit.isPresent() && (throughWalls || f_11537.level.clip(new ClipContext(eye, hit.get(), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, f_11537.player)).getType() == HitResult.Type.MISS);
    }
}
