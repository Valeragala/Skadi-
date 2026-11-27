package dev.dimasik.client.system.scripting;

import dev.dimasik.client.system.animation.EaseInQuartComponent;
import dev.dimasik.client.system.graphics.ResourceComponent;
import dev.dimasik.client.system.graphics.ResourceComponent4;
import dev.dimasik.client.system.graphics.Texture;
import dev.dimasik.client.system.inventory.ItemComponent2;
import dev.dimasik.client.system.inventory.ItemInHandComponent2;
import dev.dimasik.client.system.visual.ParticleComponent2;
import dev.dimasik.client.system.world.LivingEntityMixinComponent;
import dev.dimasik.client.system.world.PlayerComponent4;
import dev.dimasik.client.system.world.WorldComponent;
import dev.dimasik.client.system.world.WorldComponent10;

import dev.dimasik.client.system.render.RenderComponent4;

import com.mojang.blaze3d.vertex.PoseStack;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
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

public class LuaRuntime {
   public static int f_34161 = 9;
   private final Globals f_34162;
   private final LuaValue f_34163;
   private boolean f_34164 = true;
   private static final PlayerComponent4 f_34165 = new PlayerComponent4();
   private final RenderComponent4 f_34166 = new RenderComponent4();
   private final LuaItemBridge f_34167 = new LuaItemBridge();
   private final ResourceComponent f_34168 = new ResourceComponent();
   private final WorldComponent f_34169 = new WorldComponent();
   private final WorldComponent10 f_34170 = new WorldComponent10();
   private final ItemComponent2 f_34171 = new ItemComponent2();
   private final EaseInQuartComponent f_34172 = new EaseInQuartComponent();
   private final LuaKeyMappingBridge f_34173 = new LuaKeyMappingBridge();
   private final ResourceComponent4 f_34174 = new ResourceComponent4();
   private final LuaRuntimeComponent f_34175 = new LuaRuntimeComponent();
   private final ParticleComponent2 f_34176 = new ParticleComponent2();
   private static final String f_34177 = "M";
   private static final String f_34178 = "I";
   private static final String f_34179 = "Texture";
   private static final String f_34180 = "Items";
   private static final String f_34181 = "Tags";
   private static final String f_34182 = "P";
   private static final String f_34183 = "Easings";
   private static final String f_34184 = "KeyBindManager";
   private static final String f_34185 = "S";
   private static final String f_34186 = "C";
   private static final String f_34187 = "particleManager";
   private static final String f_34188 = "swingSpeed";
   private static final String f_34189 = "registry";
   private static final String f_34190 = "renderAsBlock";
   private static final String f_34191 = "translateItem";
   private static final String f_34192 = "itemSwingSpeed";
   private static final String f_34193 = "animator";
   private static final String f_34194 = "renderAsBlock";
   private static final String f_34195 = "translateItem";
   private static final String f_34196 = "itemSwingSpeed";
   private static final String f_34197 = "useDuration";
   private static final String f_34198 = "usingItem";
   private static final String f_34199 = "debugger";
   private static final String f_34200 = "applyBlockRotation";
   private static final String f_34201 = "context";
   private static final String f_34202 = "HMI Lua Runtime error!";

   public void m_9259(
      PoseStack var1,
      boolean var2,
      HashMap<String, Object> var3,
      float var4,
      ItemStack var5,
      AbstractClientPlayer var6,
      InteractionHand var7,
      boolean var8,
      float var9,
      float var10,
      float var11,
      float var12,
      boolean var13,
      boolean var14,
      boolean var15,
      boolean var16,
      boolean var17,
      boolean var18,
      List<ItemInHandComponent2> var19
   ) {
      if (this.f_34164) {
         f_34165.m_8046(var1, var2, var4, var5, var6, var7, var8, var9, var10, var11, var12, var13, var14, var15, var16, var17, var18, var19);

         try {
            this.f_34163.invoke();
         } catch (Exception var21) {
            System.err.println(var21.getMessage() + "");
            SystemToast.addOrUpdate(
               Minecraft.getInstance().gui.toastManager(), SystemToastId.PACK_LOAD_FAILURE, Component.literal(f_34202), Component.literal(var21.getMessage())
            );
            this.f_34164 = false;
         }
      }
   }

   public LuaRuntime(String var1) throws IOException {
      this.f_34162 = LuaUtils.m_7264().f_23624;
      this.f_34162.set(f_34177, LuaMathLibrary.m_1533(this.f_34166));
      this.f_34162.set(f_34178, LuaMathLibrary.m_1533(this.f_34167));
      this.f_34162.set(f_34179, LuaMathLibrary.m_1533(this.f_34168));
      this.f_34162.set(f_34180, LuaMathLibrary.m_1533(this.f_34169));
      this.f_34162.set(f_34181, LuaMathLibrary.m_1533(this.f_34170));
      this.f_34162.set(f_34182, LuaMathLibrary.m_1533(this.f_34171));
      this.f_34162.set(f_34183, LuaMathLibrary.m_1533(this.f_34172));
      this.f_34162.set(f_34184, LuaMathLibrary.m_1533(this.f_34173));
      this.f_34162.set(f_34185, LuaMathLibrary.m_1533(this.f_34174));
      this.f_34162.set(f_34186, LuaMathLibrary.m_1533(this.f_34175));
      this.f_34162.set(f_34187, LuaMathLibrary.m_1533(this.f_34176));
      this.f_34162.set(f_34188, LuaValue.valueOf(f_34161));
      this.f_34162.set(f_34189, LuaLuaBridge.m_5906(LivingEntityMixinComponent.f_10584));
      this.f_34162.set(f_34190, LuaLuaBridge.m_5906(LivingEntityMixinComponent.f_10578));
      this.f_34162.set(f_34191, LuaLuaBridge.m_5906(LivingEntityMixinComponent.f_10579));
      this.f_34162.set(f_34192, LuaLuaBridge.m_5906(LivingEntityMixinComponent.f_10581));
      this.f_34162.set(f_34193, CoerceJavaToLua.coerce(LivingEntityMixinComponent.f_10586));
      this.f_34162.set(f_34194, LuaLuaBridge.m_5906(LivingEntityMixinComponent.f_10578));
      this.f_34162.set(f_34195, LuaLuaBridge.m_5906(LivingEntityMixinComponent.f_10579));
      this.f_34162.set(f_34196, LuaLuaBridge.m_5906(LivingEntityMixinComponent.f_10581));
      this.f_34162.set(f_34197, LuaLuaBridge.m_5906(LivingEntityMixinComponent.f_10582));
      this.f_34162.set(f_34198, LuaLuaBridge.m_5906(LivingEntityMixinComponent.f_10583));
      this.f_34162.set(f_34199, CoerceJavaToLua.coerce(LivingEntityMixinComponent.f_10587));
      this.f_34162.set(f_34200, LuaLuaBridge.m_5906(LivingEntityMixinComponent.f_10580));
      this.f_34162.set(f_34201, CoerceJavaToLua.coerce(f_34165));
      this.f_34163 = this.f_34162.load(var1);
   }
}
