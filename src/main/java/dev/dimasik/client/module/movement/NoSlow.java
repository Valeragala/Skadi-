package dev.dimasik.client.module.movement;

import dev.dimasik.client.module.Category;
import dev.dimasik.client.module.Module;
import dev.dimasik.client.setting.impl.MultiChoiceSetting;
import dev.dimasik.client.system.core.ModuleEntry;
import dev.dimasik.client.system.core.ElapsedTimer;
import dev.dimasik.client.system.event.AhEvent3;
import dev.dimasik.client.system.event.AhEvent2;
import dev.dimasik.client.system.movement.NoSlowEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Items;

public class NoSlow extends Module {
   public static final MultiChoiceSetting f_14788 = new MultiChoiceSetting(
      NoSlow.f_14807,
      new ModuleEntry(NoSlow.f_14808),
      new ModuleEntry(NoSlow.f_14809),
      new ModuleEntry(NoSlow.f_14810),
      new ModuleEntry(NoSlow.f_14811),
      new ModuleEntry(NoSlow.f_14812),
      new ModuleEntry("SP2"),
      new ModuleEntry("SP3")
   );
   private final ElapsedTimer f_14789 = new ElapsedTimer();
   private final ElapsedTimer f_14790 = new ElapsedTimer();
   private int f_14791 = 0;
   private static int f_14792 = 0;
   private boolean f_14793 = false;
   private final AhEvent2<AhEvent3> f_14794 = this::m_5244;
   private final AhEvent2<NoSlowEvent> f_14795 = this::m_5242;
   private static final String f_14796 = "NoSlow";
   private static final String f_14797 = "Убирает замедление";
   private static final String f_14798 = "Grim New";
   private static final String f_14799 = "Reallyworld";
   private static final String f_14800 = "Grim Ticks";
   private static final long f_14801 = 125L;
   private static final String f_14802 = "Vanilla";
   private static final String f_14803 = "Reallyworld";
   private static final String f_14804 = "Grim Ticks";
   private static final String f_14805 = "Funtime арбалет";
   private static final String f_14806 = "Grim New";
   private static final String f_14807 = "Режим";
   private static final String f_14808 = "Vanilla";
   private static final String f_14809 = "Grim Ticks";
   private static final String f_14810 = "Grim New";
   private static final String f_14811 = "Reallyworld";
   private static final String f_14812 = "Funtime арбалет";

   private void m_5241() {
      if (f_11537.getConnection() != null) {
         if (f_11537.player.getUsedItemHand() == InteractionHand.MAIN_HAND && f_11537.player.getTicksUsingItem() == 1) {
            f_11537.getConnection().send(new ServerboundPlayerActionPacket(Action.DROP_ALL_ITEMS, BlockPos.ZERO, f_11537.player.getDirection()));
         }
      }
   }

   public void m_5242(NoSlowEvent var1) {
      if (f_11537.player != null && f_11537.level != null) {
         if (!f_11537.player.isFallFlying()) {
            if (f_11537.player.isUsingItem()) {
               switch (f_14788.m_7564().m_1181()) {
                  case f_14802:
                     var1.m_1582(true);
                     break;
                  case f_14803:
                  case f_14804:
                     if (this.f_14793) {
                        var1.m_1582(true);
                     }
                     break;
                  case f_14805:
                     this.m_5243(var1);
                     break;
                  case f_14806:
                     if (f_11537.player.getUsedItemHand() == InteractionHand.MAIN_HAND && f_11537.player.getTicksUsingItem() > 1 && this.f_14791 % 2 == 0) {
                        var1.m_1582(true);
                     }
                     break;
                  case "SP2", "SP3":
                     if (f_11537.player.isPassenger()) break;
                     int useTicks = f_11537.player.getTicksUsingItem();
                     boolean fasterFoodMovement = f_14788.m_7568("SP3")
                           && f_11537.player.getUseItem().getUseAnimation() == ItemUseAnimation.EAT;
                     // SP3 keeps one slowdown tick per three eating ticks.
                     boolean skipSlowdown = fasterFoodMovement ? useTicks % 3 != 1 : useTicks % 2 == 0;
                     if (useTicks >= 2 && skipSlowdown) {
                        var1.m_1582(true);
                     }
                     break;
               }
            }
         }
      }
   }

   private void m_5243(NoSlowEvent var1) {
      if ((f_11537.player.getOffhandItem().getItem() == Items.CROSSBOW || f_11537.player.getMainHandItem().getItem() == Items.CROSSBOW)
         && f_11537.player.getUseItem().getItem() == Items.CROSSBOW) {
         var1.m_1582(true);
      }
   }

   public void m_5244(AhEvent3 var1) {
      if (f_11537.player != null && f_11537.level != null && !f_11537.player.isFallFlying()) {
         this.f_14793 = false;
         if (f_14788.m_7568(f_14798)) {
            this.m_5241();
         }

         if (f_14788.m_7568(f_14799)) {
            if (f_11537.player.isUsingItem()) {
               this.f_14791++;
               int[] var2 = new int[]{2, 3, 3};
               int var3 = var2[f_14792 % 3];
               if (this.f_14791 >= var3) {
                  this.f_14793 = true;
                  this.f_14791 = 0;
                  f_14792++;
               }
            } else {
               this.f_14791 = 0;
               f_14792 = 0;
            }
         } else {
            this.f_14791 = 0;
         }

         if (f_14788.m_7568(f_14800) && f_11537.player.isUsingItem() && this.f_14790.m_4463(f_14801)) {
            this.f_14793 = true;
            f_11537.player.connection.send(new ServerboundUseItemPacket(InteractionHand.MAIN_HAND, 0, f_11537.player.getYRot(), f_11537.player.getXRot()));
            this.f_14790.m_4459();
         }

         if (f_11537.player.hurtTime == 10) {
            this.f_14789.m_4459();
         }
      }
   }

   public NoSlow() {
      super(f_14796, f_14797, Category.MOVEMENT);
      this.m_795(f_14788);
   }
}
