package dev.dimasik.client.system.combat;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import dev.dimasik.client.system.core.MinecraftContext;


public final class PearlTrajectory implements MinecraftContext {
    private static final double DRAG = (double) 0.99f;
    private static final double GRAVITY = 0.03;
    private static final double SPEED = 1.5;
    private static final int MAX_TICKS = 200;

    private PearlTrajectory() {}

    public record Impact(Vec3 position, Vec3 direction) {}
    public record Aim(float yaw, float pitch) {}

    /** Minecraft 26.2 applies gravity and drag BEFORE advancing a throwable. */
    public static Impact trace(Vec3 position, Vec3 velocity, Entity owner, Entity projectile) {
        Entity context = projectile != null ? projectile : f_11537.player;
        for (int tick = 0; tick < MAX_TICKS; tick++) {
            BlockPos block = BlockPos.containing(position);
            if (!f_11537.level.hasChunkAt(block) || position.y < f_11537.level.getMinY()
                    || position.y > f_11537.level.getMinY() + f_11537.level.getHeight()) return null;
            double drag = f_11537.level.getFluidState(block).is(FluidTags.WATER) ? (double) 0.8f : DRAG;
            velocity = velocity.add(0, -GRAVITY, 0).scale(drag);
            Vec3 next = position.add(velocity);
            HitResult blockHit = f_11537.level.clip(new ClipContext(position, next,
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, context));
            Vec3 hit = blockHit.getType() == HitResult.Type.MISS ? null : blockHit.getLocation();
            double distance = hit == null ? Double.POSITIVE_INFINITY : position.distanceToSqr(hit);
            for (Entity entity : f_11537.level.getEntities(projectile, new AABB(position, next).inflate(0.3),
                    e -> e.isAlive() && e.isPickable() && !e.isSpectator())) {
                if (entity == owner && tick < 4) continue;
                var intersection = entity.getBoundingBox().inflate(0.3).clip(position, next);
                if (intersection.isPresent() && position.distanceToSqr(intersection.get()) < distance) {
                    hit = intersection.get();
                    distance = position.distanceToSqr(hit);
                }
            }
            if (hit != null) return new Impact(hit, velocity.normalize());
            position = next;
        }
        return null;
    }

    public static Aim aimAt(Impact impact) {
        Vec3 origin = new Vec3(f_11537.player.getX(), f_11537.player.getEyeY() - 0.1, f_11537.player.getZ());
        Vec3 movement = f_11537.player.getKnownMovement();
        Vec3 inherited = new Vec3(movement.x, f_11537.player.onGround() ? 0 : movement.y, movement.z);
        // Aim just through the impact surface so floating point error cannot miss its edge.
        Vec3 target = impact.position().add(impact.direction().scale(0.05));
        for (Vec3 launch : launchSolutions(target.subtract(origin), inherited)) {
            float yaw = (float) Math.toDegrees(Math.atan2(-launch.x, launch.z));
            float pitch = (float) -Math.toDegrees(Math.atan2(launch.y, Math.hypot(launch.x, launch.z)));
            Impact own = trace(origin, launch.add(inherited), f_11537.player, null);
            if (own != null && own.position().distanceToSqr(impact.position()) <= 0.75 * 0.75) {
                return new Aim(yaw, pitch);
            }
        }
        return null;
    }

    /** Both low and high arcs; fractional time uses the actual per-tick line segment. */
    public static List<Vec3> launchSolutions(Vec3 displacement, Vec3 inherited) {
        List<Vec3> solutions = new ArrayList<>();
        double previousTime = 0.01;
        double previousError = speedError(displacement, inherited, previousTime);
        for (double time = 0.25; time <= MAX_TICKS; time += 0.25) {
            double error = speedError(displacement, inherited, time);
            if (error * previousError <= 0) {
                double low = previousTime;
                double high = time;
                double lowError = previousError;
                for (int i = 0; i < 40; i++) {
                    double middle = (low + high) / 2;
                    double middleError = speedError(displacement, inherited, middle);
                    if (lowError * middleError <= 0) high = middle;
                    else { low = middle; lowError = middleError; }
                }
                solutions.add(requiredLaunch(displacement, inherited, (low + high) / 2));
            }
            previousTime = time;
            previousError = error;
        }
        return solutions;
    }

    private static double speedError(Vec3 displacement, Vec3 inherited, double time) {
        return requiredLaunch(displacement, inherited, time).lengthSqr() - SPEED * SPEED;
    }

    private static Vec3 requiredLaunch(Vec3 displacement, Vec3 inherited, double time) {
        int ticks = (int) time;
        double fraction = time - ticks;
        double sum = DRAG * (1 - Math.pow(DRAG, ticks)) / (1 - DRAG);
        double gravitySum = GRAVITY * DRAG / (1 - DRAG) * (ticks - sum);
        double nextPower = Math.pow(DRAG, ticks + 1);
        double coefficient = sum + fraction * nextPower;
        double drop = gravitySum + fraction * GRAVITY * DRAG * (1 - nextPower) / (1 - DRAG);
        return displacement.add(0, drop, 0).scale(1 / coefficient).subtract(inherited);
    }
}

