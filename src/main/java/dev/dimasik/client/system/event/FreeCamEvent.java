package dev.dimasik.client.system.event;


import lombok.Generated;
import net.minecraft.world.phys.Vec3;

public class FreeCamEvent extends CancellableEvent implements ClientEvent {
   public Vec3 f_1274;
   public final float f_1275;

   @Generated
   public FreeCamEvent(Vec3 var1, float var2) {
      this.f_1274 = var1;
      this.f_1275 = var2;
   }

   @Generated
   public float m_1217() {
      return this.f_1275;
   }

   @Generated
   public Vec3 m_1218() {
      return this.f_1274;
   }

   @Generated
   public void m_1219(Vec3 var1) {
      this.f_1274 = var1;
   }
}
