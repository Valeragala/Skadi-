package dev.dimasik.client.system.combat;

import dev.dimasik.client.system.core.MinecraftContext;

import dev.dimasik.client.module.combat.AutoTotem;
import lombok.Generated;

public abstract class AutoTotemStrategy implements MinecraftContext {
   protected AutoTotem f_34675;

   public abstract boolean m_1753();

   @Generated
   public void m_9437(AutoTotem var1) {
      this.f_34675 = var1;
   }
}
