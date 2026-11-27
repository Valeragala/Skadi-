package dev.dimasik.client.system.combat;

import dev.dimasik.client.system.world.EntityTotemStrategy;
import dev.dimasik.client.system.world.WorldTotemStrategy;
import dev.dimasik.client.system.world.WorldTotemStrategy2;
import dev.dimasik.client.system.world.WorldTotemStrategy3;

import dev.dimasik.client.module.combat.AutoTotem;
import java.util.concurrent.CopyOnWriteArrayList;

public class AutoTotemTotemStrategy extends CopyOnWriteArrayList<AutoTotemStrategy> {
   public AutoTotemTotemStrategy(AutoTotem var1) {
      this.add(new WorldTotemStrategy());
      this.add(new AutoTotemTotemStrategyTotemStrategy());
      this.add(new CrystalTotemStrategy());
      this.add(new EntityTotemStrategy());
      this.add(new TridentTotemStrategy());
      this.add(new WorldTotemStrategy2());
      this.add(new WorldTotemStrategy3());

      for (AutoTotemStrategy var3 : this) {
         var3.m_9437(var1);
      }
   }

   public boolean m_9059() {
      for (AutoTotemStrategy var2 : this) {
         if (var2.m_1753()) {
            return true;
         }
      }

      return false;
   }
}
