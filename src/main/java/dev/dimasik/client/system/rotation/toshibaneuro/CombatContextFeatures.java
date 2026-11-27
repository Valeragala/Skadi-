package dev.dimasik.client.system.rotation.toshibaneuro;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import java.util.Optional;

/** The 39 combat inputs used by Toshiba's embedded model. */
public final class CombatContextFeatures {
    private CombatContextFeatures() {}

    public static Vec3 defaultPoint(AABB box, Vec3 eye) {
        double margin = box.getYsize() * 0.1;
        return new Vec3((box.minX + box.maxX) * 0.5,
                Mth.clamp(eye.y, box.minY + margin, box.maxY - margin),
                (box.minZ + box.maxZ) * 0.5);
    }

    public static float[] capture(Minecraft mc, LivingEntity target, AABB box, Vec3 point,
                                  float yaw, float pitch, float seconds, float sinceAttack) {
        Vec3 eye = mc.player.getEyePosition();
        Vec3 relative = point.subtract(eye);
        float targetYaw = (float)Math.toDegrees(Math.atan2(-relative.x, relative.z));
        float targetPitch = (float)-Math.toDegrees(Math.atan2(relative.y, Math.hypot(relative.x, relative.z)));
        Vec3 look = Vec3.directionFromRotation(pitch, yaw);
        Optional<Vec3> ray = box.clip(eye, eye.add(look.scale(8.0)));
        Vec3 nearestRay = eye.add(look.scale(Math.max(0.0, box.getCenter().subtract(eye).dot(look))));
        Vec3 hit = ray.orElseGet(() -> closest(nearestRay, box));
        float[] targetVelocity = relative(target.getDeltaMovement(), yaw);
        float[] playerVelocity = relative(mc.player.getDeltaMovement(), yaw);
        float[] targetPosition = relative(relative, yaw);
        float distance = (float)relative.length();
        float halfWidth = (float)Math.toDegrees(Math.atan2(Math.hypot(box.getXsize(), box.getZsize()) * 0.5, Math.max(distance, 0.01)));
        float halfHeight = (float)Math.toDegrees(Math.atan2(box.getYsize() * 0.5, Math.max(distance, 0.01)));
        float gcd = CombatMotionSchema.rotationGcd(mc.options.sensitivity().get().floatValue());
        return new float[] { Mth.wrapDegrees(targetYaw-yaw), targetPitch-pitch, distance,
            0,0,0,0,0,0, targetVelocity[0],targetVelocity[1],targetVelocity[2],
            playerVelocity[0],playerVelocity[1],0,sinceAttack,mc.player.getAttackStrengthScale(0),
            fraction(hit.x,box.minX,box.getXsize())-0.5F, fraction(hit.y,box.minY,box.getYsize())-0.5F,
            fraction(hit.z,box.minZ,box.getZsize())-0.5F, ray.isPresent() || box.contains(eye) ? 1 : 0,
            seconds,targetPosition[0],targetPosition[1],targetPosition[2],
            targetVelocity[0]-playerVelocity[0],targetVelocity[1]-playerVelocity[1],targetVelocity[2]-playerVelocity[2],
            playerVelocity[2],halfWidth,halfHeight,(float)eye.distanceTo(closest(eye,box)),
            mc.player.onGround()?1:0,target.onGround()?1:0,mc.player.isFallFlying()?1:0,target.isFallFlying()?1:0,
            mc.player.hurtTime/10.0F,target.hurtTime/10.0F,gcd };
    }
    private static float[] relative(Vec3 v,float yaw) {
        double sin=Math.sin(Math.toRadians(yaw)), cos=Math.cos(Math.toRadians(yaw));
        return new float[]{(float)(-v.x*sin+v.z*cos),(float)(v.x*cos+v.z*sin),(float)v.y};
    }
    private static Vec3 closest(Vec3 v,AABB b) {
        return new Vec3(Mth.clamp(v.x,b.minX,b.maxX),Mth.clamp(v.y,b.minY,b.maxY),Mth.clamp(v.z,b.minZ,b.maxZ));
    }
    private static float fraction(double v,double min,double size) {
        return Mth.clamp((float)((v-min)/Math.max(size,1e-6)),0,1);
    }
}
