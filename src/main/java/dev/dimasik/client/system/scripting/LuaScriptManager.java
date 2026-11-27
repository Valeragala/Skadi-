package dev.dimasik.client.system.scripting;

import dev.dimasik.client.system.animation.EaseInQuartComponent;
import dev.dimasik.client.system.inventory.ItemComponent2;
import dev.dimasik.client.system.world.LivingEntityMixinComponent;
import dev.dimasik.client.system.world.PlayerComponent2;
import dev.dimasik.client.system.world.WorldComponent;
import dev.dimasik.client.system.world.WorldComponent10;

import dev.dimasik.client.system.hud.HudComponent;
import dev.dimasik.client.system.render.RenderComponent4;
import dev.dimasik.client.system.render.RenderComponent7;

import java.io.IOException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.components.toasts.SystemToast.SystemToastId;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.luaj.vm2.Globals;
import org.luaj.vm2.LuaValue;
import org.luaj.vm2.lib.jse.CoerceJavaToLua;

public class LuaScriptManager {
   private static PlayerComponent2 f_2151 = new PlayerComponent2(
      false,
      0.0F,
      Minecraft.getInstance().player,
      InteractionHand.MAIN_HAND,
      false,
      HudComponent.f_32100,
      0.0F,
      0.0F,
      0.0F,
      false,
      false,
      false,
      false,
      false,
      false,
      ItemStack.EMPTY
   );
   private final Globals f_2152;
   private final LuaValue f_2153;
   private boolean f_2154 = true;
   private final RenderComponent4 f_2155 = new RenderComponent4();
   private final LuaItemBridge f_2156 = new LuaItemBridge();
   private final WorldComponent f_2157 = new WorldComponent();
   private final WorldComponent10 f_2158 = new WorldComponent10();
   private final ItemComponent2 f_2159 = new ItemComponent2();
   private final EaseInQuartComponent f_2160 = new EaseInQuartComponent();
   private final LuaKeyMappingBridge f_2161 = new LuaKeyMappingBridge();
   private static final String f_2162 = "M";
   private static final String f_2163 = "I";
   private static final String f_2164 = "Items";
   private static final String f_2165 = "Tags";
   private static final String f_2166 = "P";
   private static final String f_2167 = "Easings";
   private static final String f_2168 = "KeyBindManager";
   private static final String f_2169 = "registry";
   private static final String f_2170 = "animator";
   private static final String f_2171 = "debugger";
   private static final String f_2172 = "data";
   private static final String f_2173 = "HMI Lua Runtime error!";

   public LuaScriptManager(String var1) throws IOException {
      this.f_2152 = LuaUtils.m_7264().f_23624;
      this.f_2152.set(f_2162, LuaMathLibrary.m_1533(this.f_2155));
      this.f_2152.set(f_2163, LuaMathLibrary.m_1533(this.f_2156));
      this.f_2152.set(f_2164, LuaMathLibrary.m_1533(this.f_2157));
      this.f_2152.set(f_2165, LuaMathLibrary.m_1533(this.f_2158));
      this.f_2152.set(f_2166, LuaMathLibrary.m_1533(this.f_2159));
      this.f_2152.set(f_2167, LuaMathLibrary.m_1533(this.f_2160));
      this.f_2152.set(f_2168, LuaMathLibrary.m_1533(this.f_2161));
      this.f_2152.set(f_2169, LuaLuaBridge.m_5906(LivingEntityMixinComponent.f_10584));
      this.f_2152.set(f_2170, CoerceJavaToLua.coerce(LivingEntityMixinComponent.f_10586));
      this.f_2152.set(f_2171, CoerceJavaToLua.coerce(LivingEntityMixinComponent.f_10587));
      this.f_2152.set(f_2172, CoerceJavaToLua.coerce(f_2151));
      this.f_2153 = this.f_2152.load(var1);
   }

   public void m_1366(PlayerComponent2 var1, ItemStack var2, AbstractClientPlayer var3, RenderComponent7 var4) {
      if (this.f_2154) {
         f_2151.m_4069(var1);

         try {
            this.f_2153.call();
         } catch (Exception var6) {
            System.err.println(var6.getMessage() + "");
            SystemToast.addOrUpdate(
               Minecraft.getInstance().gui.toastManager(), SystemToastId.PACK_LOAD_FAILURE, Component.literal(f_2173), Component.literal(var6.getMessage())
            );
            this.f_2154 = false;
         }
      }
   }
}
