package dev.dimasik.client.system.world;

import dev.dimasik.client.system.scripting.LuaExposed;

import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

public class PlayerComponent2 {
   @LuaExposed("bl")
   public boolean f_11634;
   @LuaExposed("swingProgress")
   public float f_11635;
   @LuaExposed("item")
   public ItemStack f_11636;
   @LuaExposed("player")
   public AbstractClientPlayer f_11637;
   @LuaExposed("hand")
   public InteractionHand f_11638;
   @LuaExposed("mainHand")
   public boolean f_11639;
   @LuaExposed("deltaTime")
   public float f_11640;
   @LuaExposed("equipProgress")
   public float f_11641;
   @LuaExposed("mainHandSwingProgress")
   public float f_11642;
   @LuaExposed("offHandSwingProgress")
   public float f_11643;
   @LuaExposed("mainHandSwitchEvent")
   public boolean f_11644;
   @LuaExposed("offHandSwitchEvent")
   public boolean f_11645;
   @LuaExposed("swingMHand")
   public boolean f_11646;
   @LuaExposed("swingOHand")
   public boolean f_11647;
   @LuaExposed("interact")
   public boolean f_11648;
   @LuaExposed("blockBreaking")
   public boolean f_11649;

   public void m_4069(PlayerComponent2 var1) {
      this.f_11634 = var1.f_11634;
      this.f_11635 = var1.f_11635;
      this.f_11637 = var1.f_11637;
      this.f_11638 = var1.f_11638;
      this.f_11639 = var1.f_11639;
      this.f_11640 = var1.f_11640;
      this.f_11641 = var1.f_11641;
      this.f_11642 = var1.f_11642;
      this.f_11643 = var1.f_11643;
      this.f_11644 = var1.f_11644;
      this.f_11645 = var1.f_11645;
      this.f_11646 = var1.f_11646;
      this.f_11647 = var1.f_11647;
      this.f_11648 = var1.f_11648;
      this.f_11649 = var1.f_11649;
      this.f_11636 = var1.f_11636;
   }

   public PlayerComponent2(
      boolean var1,
      float var2,
      AbstractClientPlayer var3,
      InteractionHand var4,
      boolean var5,
      float var6,
      float var7,
      float var8,
      float var9,
      boolean var10,
      boolean var11,
      boolean var12,
      boolean var13,
      boolean var14,
      boolean var15,
      ItemStack var16
   ) {
      this.f_11634 = var1;
      this.f_11635 = var2;
      this.f_11637 = var3;
      this.f_11638 = var4;
      this.f_11639 = var5;
      this.f_11640 = var6;
      this.f_11641 = var7;
      this.f_11642 = var8;
      this.f_11643 = var9;
      this.f_11644 = var10;
      this.f_11645 = var11;
      this.f_11646 = var12;
      this.f_11647 = var13;
      this.f_11648 = var14;
      this.f_11649 = var15;
      this.f_11636 = var16;
   }
}
