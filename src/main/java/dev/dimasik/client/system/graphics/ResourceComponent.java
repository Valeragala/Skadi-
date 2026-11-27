package dev.dimasik.client.system.graphics;

import dev.dimasik.client.system.scripting.LuaExposed;

import net.minecraft.resources.Identifier;

public class ResourceComponent {
   @LuaExposed("of")
   public Identifier m_1799(String var1, String var2) {
      return Identifier.fromNamespaceAndPath(var1, var2);
   }
}
