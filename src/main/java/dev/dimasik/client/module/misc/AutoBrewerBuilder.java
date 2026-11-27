package dev.dimasik.client.module.misc;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.dimasik.client.module.Category;
import dev.dimasik.client.module.Module;
import dev.dimasik.client.setting.impl.CheckboxSetting;
import dev.dimasik.client.setting.impl.IntegerSetting;
import dev.dimasik.client.setting.impl.MultiChoiceSetting;
import dev.dimasik.client.system.core.ModuleEntry;
import dev.dimasik.client.system.combat.AimAssistComponent;
import dev.dimasik.client.system.event.AhEvent;
import dev.dimasik.client.system.world.BlockComponent4;
import dev.dimasik.client.system.combat.AimAssistEvent3;
import dev.dimasik.client.system.event.AhEvent3;
import dev.dimasik.client.system.combat.AimAssistUtils;
import dev.dimasik.client.system.feature.AiTesterUtils;
import dev.dimasik.client.system.event.AhEvent2;
import dev.dimasik.client.system.core.AutoBrewerBuilderUtils;
import java.util.ArrayList;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RepeaterBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class AutoBrewerBuilder extends Module {
   public static volatile boolean f_35031 = false;
   public static volatile boolean f_35032 = false;
   private static final int f_35033 = -16718337;
   private static final int f_35034 = -26624;
   private static final int f_35035 = -2080517;
   private final CheckboxSetting f_35036;
   private final IntegerSetting f_35037;
   private final MultiChoiceSetting f_35072;
   private final AhEvent2<AhEvent3> f_35038;
   private final AhEvent2<AhEvent> f_35039;
   private final AhEvent2<AimAssistEvent3> f_35040;
   private AutoBrewerBuilder.Class_8PQxylopfZAapUNb f_35041;
   private BlockComponent4 f_35042;
   private BlockPos f_35043;
   private int f_35044;
   private int lastRemaining = -1;
   private boolean f_35045;
   private String f_35046;
   private boolean f_35047;
   private static final String f_35049 = "AutoBrewerBuilder";
   private static final String f_35050 = "Автозельеварка по схеме через Baritone";
   private static final String f_35051 = "Заменять траву/снег";
   private static final String f_35052 = "Клавиша отключения";
   private static final String f_35053 = "Выключено биндом.";
   private static final int f_35054 = -16718337;
   private static final int f_35055 = -2080517;
   private static final String f_35056 = "Нет игрока или мира";
   private static final String f_35057 = "Нужен Baritone в mods";
   private static final String f_35058 = "allowBreak";
   private static final String f_35059 = "allowPlace";
   private static final String f_35060 = "allowInventory";
   private static final String f_35061 = "buildInLayers";
   private static final String f_35062 = "layerOrder";
   private static final String f_35063 = "distanceTrim";
   private static final String f_35064 = "rightClickContainerOnArrival";
   private static final String f_35065 = "AutoBrewer";
   private static final String f_35066 = "Схема по видео: 24 стойки. Сзади подключи внешний таймер к линии редстоуна.";
   private static final String f_35067 = "После постройки проверь ориентацию блоков и задержки повторителей, затем заполни контейнеры.";
   private static final String f_35068 = "AutoBrewer";
   private static final String f_35069 = "?";
   private static final String f_35070 = "Блоки поставлены. Подключи внешний таймер к задней линии редстоуна и загрузи стойки и сундуки.";
   private static final String f_35071 = ", ";
   private static final String f_35073 = "Схема";
   private static final String f_35074 = "Старая";
   private static final String f_35075 = "Новая";
   private static final String f_35076 = "Baritone строит всю схему, включая сундуки, воронки и зельеварки.";
   private static final String f_35077 = "Подготовь материалы; цветные метки показывают оставшиеся контейнеры и стойки.";
   private static final String f_35078 = "Блоки старой схемы установлены. Проверь сундуки и загрузи зельеварки.";

   private void m_9476() {
      if (!AutoBrewerBuilderUtils.m_6800()) {
         this.m_9482(f_35057);
      } else {
         BlockComponent4.YUyDnrU2lUsT07Dz var1 = this.f_35072.m_7568(f_35074)
            ? BlockComponent4.YUyDnrU2lUsT07Dz.OBYCHNAYA_PITEVYE
            : BlockComponent4.YUyDnrU2lUsT07Dz.AUTO_BREWER_1WIDE;
         Direction var2 = f_11537.player.getDirection();

         try {
            this.f_35042 = BlockComponent4.m_4974(var1, f_11537.player.blockPosition(), var2);
            this.f_35043 = this.f_35042.m_4956();
         } catch (Throwable var5) {
            var5.printStackTrace();
            this.m_9482(var5.getMessage() + "");
            return;
         }

         String var3 = this.m_9491();
         if (var3 != null) {
            this.m_9482(var3);
         } else {
            var3 = this.m_9490();
            if (var3 != null) {
               this.m_9482(var3);
            } else {
               try {
                  AutoBrewerBuilderUtils.m_6789();
                  AutoBrewerBuilderUtils.m_6798(f_35058, true);
                  AutoBrewerBuilderUtils.m_6798(f_35059, true);
                  AutoBrewerBuilderUtils.m_6798(f_35060, true);
                  AutoBrewerBuilderUtils.m_6798(f_35061, true);
                  AutoBrewerBuilderUtils.m_6798(f_35062, false);
                  AutoBrewerBuilderUtils.m_6798(f_35063, false);
                  AutoBrewerBuilderUtils.m_6798(f_35064, false);
                  AutoBrewerBuilderUtils.m_6802();
                  var3 = AutoBrewerBuilderUtils.m_6810(f_35065, this.f_35042, this.f_35043);
                  if (var3 != null) {
                     this.m_9482(var3);
                     return;
                  }

                  AutoBrewerBuilderUtils.m_6819();
               } catch (Throwable var6) {
                  var6.printStackTrace();
                  this.m_9482(var6.getMessage() + "");
                  return;
               }

               this.f_35045 = true;
               this.f_35044 = 0;
               this.f_35041 = AutoBrewerBuilder.Class_8PQxylopfZAapUNb.BUILD_STRUCTURE;
               this.m_9492(var1.f_13960 + var2.name() + this.f_35042.m_4967() + this.f_35042.m_4971() + this.f_35042.m_4953());
               if (var1 == BlockComponent4.YUyDnrU2lUsT07Dz.OBYCHNAYA_PITEVYE) {
                  this.m_9492(f_35076);
                  this.m_9492(f_35077);
               } else {
                  this.m_9492(f_35066);
                  this.m_9492(f_35067);
               }
            }
         }
      }
   }

   private boolean m_9477(BlockState actual, BlockState desired) {
      if (desired.is(Blocks.REDSTONE_WALL_TORCH) || desired.is(Blocks.REPEATER) || desired.is(Blocks.HOPPER)) {
         return BlockComponent4.m_4977(desired, actual);
      }
      return desired.getBlock() == actual.getBlock()
         || BlockComponent4.m_4954(desired) && BlockComponent4.m_4954(actual);
   }

   private boolean m_9478(BlockPos var1, Block var2) {
      return f_11537.level.getBlockState(var1).is(var2);
   }

   @Override
   public void m_732() {
      f_35031 = false;
      f_35032 = false;
      if (this.f_35045) {
         try {
            AutoBrewerBuilderUtils.m_6809();
            AutoBrewerBuilderUtils.m_6802();
         } catch (Throwable var2) {
         }
      }

      this.m_9481();
      super.m_732();
   }

   public AutoBrewerBuilder() {
      super(f_35049, f_35050, Category.MISC);
      this.f_35036 = new CheckboxSetting(f_35051, true);
      this.f_35037 = new IntegerSetting(f_35052, -1);
      this.f_35072 = new MultiChoiceSetting(f_35073, new ModuleEntry(f_35074), new ModuleEntry(f_35075));
      this.f_35038 = this::m_9485;
      this.f_35039 = this::m_9480;
      this.f_35040 = this::m_9484;
      this.f_35041 = AutoBrewerBuilder.Class_8PQxylopfZAapUNb.IDLE;
      this.m_795(this.f_35072, this.f_35036, this.f_35037);
   }

   private void m_9480(AhEvent var1) {
      int var2 = this.f_35037.m_8768();
      if (var2 != -1 && var2 == var1.m_2117() && var1.m_2116() == 1) {
         if (this.m_776()) {
            this.m_9492(f_35053);
            this.m_9482(null);
         }
      }
   }

   private void m_9481() {
      f_35031 = false;
      f_35032 = false;
      this.f_35041 = AutoBrewerBuilder.Class_8PQxylopfZAapUNb.IDLE;
      this.f_35042 = null;
      this.f_35043 = null;
      this.f_35044 = 0;
      this.lastRemaining = -1;
      this.f_35045 = false;
      this.f_35046 = null;
      this.f_35047 = false;
   }

   private void m_9482(String var1) {
      f_35031 = false;
      f_35032 = false;
      this.f_35046 = var1;
      this.f_35041 = AutoBrewerBuilder.Class_8PQxylopfZAapUNb.STOP_PENDING;
   }

   private int m_9483(Item var1) {
      int var2 = 0;

      for (int var3 = 0; var3 < 36; var3++) {
         ItemStack var4 = f_11537.player.getInventory().getItem(var3);
         if (var4.is(var1)) {
            var2 += var4.getCount();
         }
      }

      return var2;
   }

   private void m_9484(AimAssistEvent3 var1) {
      if (this.m_776() && this.f_35042 != null && f_11537.level != null) {
         try {
            VertexConsumer var2 = var1.m_5008().m_881(AimAssistComponent.f_3816);
            Vec3 var3 = var1.m_5010();

            for (BlockPos var5 : this.f_35042.m_4965()) {
               if (!this.m_9478(var5, Blocks.CHEST)) {
                  this.m_9488(var1, var2, var3, var5, f_35054);
               }
            }

            for (BlockPos var9 : this.f_35042.m_4947()) {
               if (!this.m_9478(var9, Blocks.HOPPER)) {
                  this.m_9488(var1, var2, var3, var9, -26624);
               }
            }

            for (BlockPos var10 : this.f_35042.m_4960()) {
               if (!this.m_9478(var10, Blocks.BREWING_STAND)) {
                  this.m_9488(var1, var2, var3, var10, f_35055);
               }
            }
         } catch (Throwable var6) {
         }
      }
   }

   private void m_9485(AhEvent3 var1) {
      if (!this.f_35047 && this.m_776()) {
         try {
            if (f_11537.player == null || f_11537.level == null) {
               this.m_9482(f_35056);
               return;
            }

            switch (this.f_35041) {
               case START_PENDING:
                  this.m_9476();
                  break;
               case BUILD_STRUCTURE:
                  this.m_9489();
                  break;
               case STOP_PENDING:
                  this.m_9486();
            }
         } catch (Throwable var3) {
            var3.printStackTrace();
            this.m_9482(var3.getClass().getSimpleName() + var3.getMessage());
         }
      }
   }

   private void m_9486() {
      if (!this.f_35047) {
         this.f_35047 = true;
         f_35031 = false;
         f_35032 = false;

         try {
            if (this.f_35045) {
               AutoBrewerBuilderUtils.m_6809();
               AutoBrewerBuilderUtils.m_6802();
            }
         } catch (Throwable var2) {
         }

         if (this.f_35046 != null && !this.f_35046.isEmpty()) {
            this.m_9492(this.f_35046 + "");
         }

         if (this.m_776()) {
            this.m_777();
         }
      }
   }

   private List<BlockPos> m_9487(int var1) {
      ArrayList var2 = new ArrayList();

      for (BlockPos var4 : this.f_35042.m_4962()) {
         BlockState var5 = this.f_35042.m_4968(var4);
         if (var5 != null && !this.m_9477(f_11537.level.getBlockState(var4), var5)) {
            var2.add(var4.immutable());
            if (var2.size() >= var1) {
               break;
            }
         }
      }

      return var2;
   }

   private void m_9488(AimAssistEvent3 var1, VertexConsumer var2, Vec3 var3, BlockPos var4, int var5) {
      AimAssistUtils.m_6088(
         var1.m_5006(), var2, var3, var4.getX(), var4.getY(), var4.getZ(), var4.getX() + 1, var4.getY() + 1, var4.getZ() + 1, var5, false
      );
   }

   private void m_9489() {
      boolean paused = AutoBrewerBuilderUtils.m_6792();
      List<BlockPos> remaining = this.m_9487(Integer.MAX_VALUE);
      if (!remaining.isEmpty()) {
         if (remaining.size() != this.lastRemaining) {
            this.lastRemaining = remaining.size();
            this.f_35044 = 0;
         } else {
            this.f_35044++;
         }

         if (this.f_35044 > 900) {
            BlockPos position = remaining.get(0);
            BlockState target = this.f_35042.m_4968(position);
            this.m_9482("Baritone не может продолжить: " + target.getBlock().getName().getString()
               + " " + position.toShortString() + ". Проверь материалы, опору и доступ к блоку.");
            return;
         }
         if (this.f_35044 > 0 && this.f_35044 % 100 == 0) {
            if (paused) {
               AutoBrewerBuilderUtils.m_6819();
            } else if (!AutoBrewerBuilderUtils.m_6815()) {
               String error = AutoBrewerBuilderUtils.m_6810(f_35068, this.f_35042, this.f_35043);
               if (error != null) this.m_9482(error);
            }
         }
      } else {
         AutoBrewerBuilderUtils.m_6802();
         AutoBrewerBuilderUtils.m_6809();
         boolean old = this.f_35042.m_4972() == BlockComponent4.YUyDnrU2lUsT07Dz.OBYCHNAYA_PITEVYE;
         this.m_9492(old ? f_35078 : f_35070);
         for (BlockPos position : this.f_35042.m_4962()) {
            BlockState target = this.f_35042.m_4968(position);
            BlockState actual = f_11537.level.getBlockState(position);
            if (target != null && !BlockComponent4.m_4977(target, actual)) {
               this.m_9492(target.getBlock().getName().getString() + " " + position.toShortString() + ": проверь направление/состояние");
            }
            if (target != null && target.is(Blocks.REPEATER)
               && !target.getValue(RepeaterBlock.DELAY).equals(actual.getValue(RepeaterBlock.DELAY))) {
               this.m_9492("Повторитель " + position.toShortString() + ": задержка " + target.getValue(RepeaterBlock.DELAY));
            }
         }
         this.m_9482(null);
      }
   }

   private String m_9490() {
      Map<Item, Integer> needed = new LinkedHashMap<>();
      for (BlockPos position : this.f_35042.m_4962()) {
         BlockState desired = this.f_35042.m_4968(position);
         if (desired == null || this.m_9477(f_11537.level.getBlockState(position), desired)) {
            continue;
         }
         Item item = BlockComponent4.m_4949(desired);
         if (item != Items.AIR) needed.merge(item, 1, Integer::sum);
      }

      List<String> missing = new ArrayList<>();
      for (Map.Entry<Item, Integer> entry : needed.entrySet()) {
         int count = entry.getValue() - this.m_9483(entry.getKey());
         if (count > 0) missing.add(entry.getKey().getDefaultInstance().getItemName().getString() + " x" + count);
      }
      return missing.isEmpty() ? null : "Не хватает: " + String.join(f_35071, missing);
   }

   private String m_9491() {
      for (BlockPos var2 : this.f_35042.m_4962()) {
         BlockState var3 = f_11537.level.getBlockState(var2);
         if (!var3.isAir() && (!this.f_35036.m_8768() || !var3.canBeReplaced())) {
            BlockState var4 = this.f_35042.m_4968(var2);
            if (var4 == null || var3.getBlock() != var4.getBlock()) {
               return var3.getBlock().getName().getString() + var2.toShortString();
            }
         }
      }

      return null;
   }

   private void m_9492(String var1) {
      try {
         if (f_11537.player != null) {
            AiTesterUtils.m_6731(var1);
         }
      } catch (Throwable var3) {
      }
   }

   @Override
   public void m_778() {
      super.m_778();
      this.m_9481();
      this.f_35041 = AutoBrewerBuilder.Class_8PQxylopfZAapUNb.START_PENDING;
   }

   private enum Class_8PQxylopfZAapUNb {
      IDLE,
      START_PENDING,
      BUILD_STRUCTURE,
      STOP_PENDING;
   }
}
