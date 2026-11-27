package dev.dimasik.client.system.world;

import dev.dimasik.client.system.inventory.ItemInHandComponent2;
import dev.dimasik.client.system.scripting.LuaExposed;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

public class PlayerComponent4 {
   @LuaExposed("matrices")
   public PoseStack f_28163;
   @LuaExposed("bl")
   public boolean f_28164;
   @LuaExposed("swingProgress")
   public float f_28165;
   @LuaExposed("item")
   public ItemStack f_28166;
   @LuaExposed("player")
   public AbstractClientPlayer f_28167;
   @LuaExposed("hand")
   public InteractionHand f_28168;
   @LuaExposed("mainHand")
   public boolean f_28169;
   @LuaExposed("deltaTime")
   public float f_28170;
   @LuaExposed("equipProgress")
   public float f_28171;
   @LuaExposed("mainHandSwingProgress")
   public float f_28172;
   @LuaExposed("offHandSwingProgress")
   public float f_28173;
   @LuaExposed("mainHandSwitchEvent")
   public boolean f_28174;
   @LuaExposed("offHandSwitchEvent")
   public boolean f_28175;
   @LuaExposed("swingMHand")
   public boolean f_28176;
   @LuaExposed("swingOHand")
   public boolean f_28177;
   @LuaExposed("interact")
   public boolean f_28178;
   @LuaExposed("blockBreaking")
   public boolean f_28179;
   @LuaExposed("particles")
   public List<ItemInHandComponent2> f_28180;

   public void m_8046(
      PoseStack var1,
      boolean var2,
      float var3,
      ItemStack var4,
      AbstractClientPlayer var5,
      InteractionHand var6,
      boolean var7,
      float var8,
      float var9,
      float var10,
      float var11,
      boolean var12,
      boolean var13,
      boolean var14,
      boolean var15,
      boolean var16,
      boolean var17,
      List<ItemInHandComponent2> var18
   ) {
      this.f_28163 = var1;
      this.f_28164 = var2;
      this.f_28165 = var3;
      this.f_28166 = var4;
      this.f_28167 = var5;
      this.f_28168 = var6;
      this.f_28169 = var7;
      this.f_28170 = var8;
      this.f_28171 = var9;
      this.f_28172 = var10;
      this.f_28173 = var11;
      this.f_28174 = var12;
      this.f_28175 = var13;
      this.f_28176 = var14;
      this.f_28177 = var15;
      this.f_28178 = var16;
      this.f_28179 = var17;
      this.f_28180 = var18;
   }
}
