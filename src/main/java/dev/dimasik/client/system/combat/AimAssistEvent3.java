package dev.dimasik.client.system.combat;

import dev.dimasik.client.system.event.ClientEvent;

import com.mojang.blaze3d.vertex.PoseStack;
import lombok.Generated;
import net.minecraft.client.DeltaTracker;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public class AimAssistEvent3 implements ClientEvent {
   private final DeltaTracker f_14005;
   private final PoseStack f_14006;
   private final GhostHitAccess f_14007;
   private final Vec3 f_14008;
   private final float f_14009;
   private final Matrix4f f_14010;
   private final Matrix4f f_14011;

   @Generated
   public float m_5004() {
      return this.f_14009;
   }

   @Generated
   public DeltaTracker m_5005() {
      return this.f_14005;
   }

   @Generated
   public PoseStack m_5006() {
      return this.f_14006;
   }

   @Generated
   public Matrix4f m_5007() {
      return this.f_14011;
   }

   @Generated
   public AimAssistEvent3(DeltaTracker var1, PoseStack var2, GhostHitAccess var3, Vec3 var4, float var5, Matrix4f var6, Matrix4f var7) {
      this.f_14005 = var1;
      this.f_14006 = var2;
      this.f_14007 = var3;
      this.f_14008 = var4;
      this.f_14009 = var5;
      this.f_14010 = var6;
      this.f_14011 = var7;
   }

   @Generated
   public GhostHitAccess m_5008() {
      return this.f_14007;
   }

   @Generated
   public Matrix4f m_5009() {
      return this.f_14010;
   }

   @Generated
   public Vec3 m_5010() {
      return this.f_14008;
   }
}
