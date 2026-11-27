package dev.dimasik.client.module.misc;

import dev.dimasik.client.system.inventory.ItemUseNotice;
import dev.dimasik.client.module.Category;
import dev.dimasik.client.module.Module;
import dev.dimasik.client.setting.impl.IntegerSetting;
import dev.dimasik.client.system.inventory.LegitItemUse;
import dev.dimasik.client.system.aura.AuraEvent2;
import dev.dimasik.client.system.event.AhEvent;
import dev.dimasik.client.system.movement.AirStuckComponent2;
import dev.dimasik.client.system.event.AhEvent3;
import dev.dimasik.client.system.event.AhEvent2;
import net.minecraft.world.item.Items;

public class ClickPearl extends Module {
   private final IntegerSetting f_29816;
   private final LegitItemUse legitUse = new LegitItemUse(2);
   private final AhEvent2<AuraEvent2> legitInput = new AhEvent2<>() {
      public void m_1781(AuraEvent2 event) { legitUse.onInput(event); }
      public int m_1780() { return Integer.MIN_VALUE; }
   };
   private int f_29818;
   private boolean f_29819;
   private final AhEvent2<AhEvent3> f_29820;
   private final AhEvent2<AhEvent> f_29821;
   private static final String f_29822 = "ClickPearl";
   private static final String f_29823 = "Кидает пёрл по бинду";
   private static final String f_29824 = "Клавиша бросания";
   private static final String f_29825 = "Легитный";
   private static final String f_29826 = "pearl";
   private static final String f_29827 = "pearl";

   public void m_8313(AhEvent3 var1) {
      this.legitUse.tick();
      if (!this.legitUse.busy() && this.m_8314()) {
         this.legitUse.begin(Items.ENDER_PEARL, AirStuckComponent2.m_2127(this.f_29818), true);
      }
   }

   @Override
   public void m_732() {
      this.legitUse.cancel();
      this.f_29819 = false;
   }

   private boolean m_8314() {
      if (!this.f_29819) {
         return false;
      }

      this.f_29818 = AirStuckComponent2.m_2128(Items.ENDER_PEARL);
      this.f_29819 = false;
      if (f_11537.player == null) return false;
      if (this.f_29818 < 0) {
         ItemUseNotice.missing("Эндер-жемчуг", Items.ENDER_PEARL.getDefaultInstance());
         return false;
      }
      var stack = f_11537.player.getInventory().getItem(AirStuckComponent2.m_2127(this.f_29818));
      if (f_11537.player.getCooldowns().isOnCooldown(stack)) {
         ItemUseNotice.cooldown("Эндер-жемчуг", stack.copy());
         return false;
      }
      return true;
   }

   public ClickPearl() {
      super(f_29822, f_29823, Category.MISC);
      this.f_29816 = new IntegerSetting(f_29824, -1);
      this.f_29818 = -1;
      this.f_29819 = false;
      this.f_29820 = this::m_8313;
      this.f_29821 = this::m_8317;
      this.m_795(this.f_29816);
   }

   public boolean isUsingBoundItem() {
      return this.m_776() && (this.f_29819 || this.legitUse.busy());
   }

   public void m_8317(AhEvent var1) {
      if (!this.legitUse.busy() && f_11537.gui.screen() == null && var1.m_2116() == 1 && var1.m_2117() == this.f_29816.m_8768()) {
         this.f_29819 = true;
      }
   }

}
