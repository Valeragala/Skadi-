package dev.dimasik.client.system.world;

import dev.dimasik.client.system.scripting.LuaExposed;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public class WorldComponent {
   @LuaExposed("get")
   public Item m_704(String var1) {
      Identifier var2 = Identifier.parse(var1);
      return (Item)BuiltInRegistries.ITEM.getValue(var2);
   }

   @LuaExposed
   public String m_705(ItemStack var1) {
      return var1.getCustomName().toString();
   }
}
