package dev.dimasik.client.system.scripting;

import dev.dimasik.client.system.inventory.ItemInHandComponent2;

import java.util.function.Consumer;
import org.luaj.vm2.LuaFunction;
import org.luaj.vm2.lib.jse.CoerceJavaToLua;

public class LuaComponent implements Consumer<ItemInHandComponent2> {
   private final LuaFunction f_24797;

   public LuaComponent(LuaFunction var1) {
      this.f_24797 = var1;
   }

   @Override
   public void accept(ItemInHandComponent2 var1) {
      this.m_7401(var1);
   }

   public void m_7401(ItemInHandComponent2 var1) {
      try {
         this.f_24797.call(CoerceJavaToLua.coerce(var1));
      } catch (Exception var3) {
         var3.printStackTrace();
      }
   }
}
