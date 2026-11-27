package dev.dimasik.client.system.combat;

import dev.dimasik.client.system.scripting.LuaExposed;

public class CanDamageComponent {
   @LuaExposed("canDamage")
   public boolean f_16086;
   @LuaExposed("canKnockback")
   public boolean f_16087;
   @LuaExposed("canDismount")
   public boolean f_16088;
   @LuaExposed("hitImpact")
   public boolean f_16089;

   public CanDamageComponent(boolean var1, boolean var2, boolean var3, boolean var4) {
      this.f_16086 = var1;
      this.f_16087 = var2;
      this.f_16088 = var3;
      this.f_16089 = var4;
   }
}
