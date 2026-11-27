package dev.dimasik.client.system.world;

import dev.dimasik.client.system.scripting.LuaExposed;

import net.fabricmc.fabric.impl.tag.convention.v2.TagRegistration;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

public class WorldComponent10 {
   @LuaExposed("getVanillaTag")
   public TagKey<Item> m_3881(String var1) {
      return TagKey.create(Registries.ITEM, Identifier.withDefaultNamespace(var1));
   }

   @LuaExposed("getFabricTag")
   public TagKey<Item> m_3882(String var1) {
      return TagRegistration.ITEM_TAG.registerC(var1);
   }
}
