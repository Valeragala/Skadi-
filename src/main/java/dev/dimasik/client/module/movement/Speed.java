package dev.dimasik.client.module.movement;

import com.mojang.blaze3d.platform.InputConstants;
import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.module.Category;
import dev.dimasik.client.module.Module;
import dev.dimasik.client.module.combat.Aura;
import dev.dimasik.client.setting.impl.CheckboxSetting;
import dev.dimasik.client.setting.impl.MultiChoiceSetting;
import dev.dimasik.client.setting.impl.SliderSetting;
import dev.dimasik.client.system.core.ElapsedTimer;
import dev.dimasik.client.system.core.ModuleEntry;
import dev.dimasik.client.system.feature.AiTesterUtils;
import dev.dimasik.client.system.movement.FlyEvent;
import dev.dimasik.client.system.movement.SpeedEvent;
import dev.dimasik.client.system.aura.AuraUtils5;
import dev.dimasik.client.system.event.AhEvent3;
import dev.dimasik.client.system.event.AntiServerSwapEvent;
import dev.dimasik.client.system.combat.CriticalsUtils;
import dev.dimasik.client.system.combat.AimbotUtils;
import dev.dimasik.client.system.rotation.HitboxAimPoint;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.AABB;
import dev.dimasik.client.system.event.AhEvent2;
import dev.dimasik.client.system.combat.AimbotEvent;
import dev.dimasik.client.system.aura.AuraEvent2;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.boat.Boat;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.ItemAttributeModifiers.Entry;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

public class Speed extends Module {
   private static final String ICE_MODE = "Лед";
   private static final String ICE_NO_ITEM = "Нужен лёд в хотбаре!";
   private static final Item[] ICE_ITEMS = new Item[]{Items.BLUE_ICE, Items.PACKED_ICE, Items.ICE};
   private static final long ICE_HEAD_HOLD_NANOS = 200_000_000L;
   private static final Direction[] ICE_SUPPORT_ORDER = new Direction[]{
      Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST, Direction.UP
   };

   private final CheckboxSetting iceAutoJump;
   private final CheckboxSetting iceOnlyMoving;
   private final CheckboxSetting iceRotation;
   private final SliderSetting iceDelay;
   private final ElapsedTimer iceTimer = new ElapsedTimer();
   private final AhEvent2<AimbotEvent> iceRotationListener;

   private BlockHitResult iceHit;
   private float iceHeadYaw;
   private float iceHeadPitch;
   private long iceHeadUntil;
   private int icePreviousSlot = -1;
   private int iceSelectedSlot = -1;
   private InteractionHand iceHand;
   private int iceSlot = -1;
   private boolean iceJumpForced;
   private boolean icePlacedThisJump;
   private final SliderSetting skadiVanillaSpeed;
   private final SliderSetting skadiGrimMultiplier;
   private final SliderSetting skadiHolyWorldMultiplier;
   private final SliderSetting entitySpeed;
   private final SliderSetting entityRange;
   private final SliderSetting entityExpand;
   private final CheckboxSetting onlyPlayers;
   private final CheckboxSetting requireMoving;
   private int exploitTicks;
   private int groundTicks;
   public final Map<Entity, Vec3> f_12662 = new HashMap<>();
   private final MultiChoiceSetting f_12663;
   private final SliderSetting f_12664;
   private final SliderSetting f_12665;
   private final SliderSetting f_12666;
   private final CheckboxSetting f_12667;
   private final MultiChoiceSetting f_12668;
   private final SliderSetting f_12669;
   private final CheckboxSetting f_12670;
   private final SliderSetting f_12671;
   private final SliderSetting f_12672;
   private final SliderSetting f_12673;
   private int f_12674;
   private int f_12675;
   private long f_12676;
   private double f_12677;
   private double f_12678;
   private boolean f_12679;
   private int f_12680;
   private final AhEvent2<AuraEvent2> f_12681;
   private final AhEvent2<AhEvent3> f_12682;
   private final AhEvent2<AntiServerSwapEvent> f_12683;
   private final AhEvent2<AimbotEvent.Class_13dQBetjQQOBNsco> f_12684;
   private final AhEvent2<SpeedEvent> f_12685;
   private final AhEvent2<FlyEvent> f_12686;
   private static final String f_12687 = "Speed";
   private static final String f_12688 = "Ускоряет скорость передвижения";
   private static final String f_12689 = "Мод";
   private static final String f_12690 = "Grim 72";
   private static final String f_12691 = "Grim колиззия";
   private static final String f_12692 = "MetaHvH";
   private static final String f_12693 = "HVH";
   private static final String f_12694 = "Vanila";
   private static final String f_12695 = "Скорость";
   private static final float f_12696 = 0.4F;
   private static final float f_12697 = 0.1F;
   private static final String f_12698 = "Скорость 2";
   private static final float f_12699 = 3.4F;
   private static final float f_12700 = 5.0F;
   private static final float f_12701 = 0.1F;
   private static final String f_12702 = "HolyWorld скорость";
   private static final float f_12703 = 1.6F;
   private static final float f_12704 = 0.8F;
   private static final float f_12705 = 3.0F;
   private static final float f_12706 = 0.05F;
   private static final String f_12707 = "Авто прыжок";
   private static final String f_12708 = "HVH режим";
   private static final String f_12709 = "Default";
   private static final String f_12710 = "Custom";
   private static final String f_12711 = "HVH скорость";
   private static final float f_12712 = 0.2F;
   private static final float f_12713 = 0.2F;
   private static final float f_12714 = 1.05F;
   private static final float f_12715 = 0.01F;
   private static final String f_12716 = "HVH буст с дамагом";
   private static final String f_12717 = "HVH значение буста";
   private static final float f_12718 = 0.7F;
   private static final float f_12719 = 0.1F;
   private static final float f_12720 = 5.0F;
   private static final float f_12721 = 0.1F;
   private static final String f_12722 = "HVH длительность буста";
   private static final float f_12723 = 700.0F;
   private static final float f_12724 = 100.0F;
   private static final float f_12725 = 2000.0F;
   private static final float f_12726 = 100.0F;
   private static final String f_12727 = "Vanila скорость";
   private static final float f_12728 = 0.5F;
   private static final float f_12729 = 0.3F;
   private static final float f_12730 = 0.1F;
   private static final String f_12731 = "HVH";
   private static final String f_12732 = "MetaHvH";
   private static final String f_12733 = "Grim колиззия";
   private static final double f_12734 = 0.35;
   private static final double f_12735 = 0.067;
   private static final double f_12736 = 5.0;
   private static final double f_12737 = 0.067;
   private static final String f_12738 = "Custom";
   private static final float f_12739 = 0.49665F;
   private static final float f_12740 = 0.41598004F;
   private static final float f_12741 = 0.43F;
   private static final float f_12742 = 0.36F;
   private static final float f_12743 = 0.2924F;
   private static final float f_12744 = 0.24480002F;
   private static final float f_12745 = 0.835F;
   private static final float f_12746 = 1.435F;
   private static final float f_12747 = 10.0F;
   private static final float f_12748 = 1.3F;
   private static final String f_12749 = "Шар Геракла 2";
   private static final String f_12750 = "Шар CHAMPION";
   private static final String f_12751 = "Шар GOD";
   private static final String f_12752 = "Талисман Венома";
   private static final String f_12753 = "КУБИК-РУБИК";
   private static final double f_12754 = 3.0;
   private static final double f_12755 = 3.5;
   private static final String f_12756 = "AttributeModifiers";
   private static final String f_12757 = "AttributeName";
   private static final String f_12758 = "Amount";
   private static final double f_12759 = 3.0;
   private static final double f_12760 = 3.5;
   private static final String f_12761 = "minecraft:generic.armor";
   private static final String f_12762 = "minecraft:armor";
   private static final String f_12763 = "generic.armor";
   private static final String f_12764 = ":armor";
   private static final String f_12765 = ".armor";
   private static final float f_12766 = 0.452154F;
   private static final float f_12767 = 0.520174F;
   private static final float f_12768 = 0.591416F;
   private static final float f_12769 = 0.358F;
   private static final float f_12770 = 0.358F;
   private static final double f_12771 = 20.0;
   private static final float f_12772 = -45.0F;
   private static final float f_12773 = 45.0F;
   private static final float f_12774 = 45.0F;
   private static final float f_12775 = -45.0F;
   private static final float f_12776 = -1.0F;
   private static final float f_12777 = 90.0F;
   private static final float f_12778 = 90.0F;
   private static final String f_12779 = "Vanila";
   private static final double f_12780 = 1.0E-4;
   private static final double f_12781 = 0.97;
   private static final double f_12782 = 0.7;
   private static final double f_12783 = 0.02;
   private static final double f_12784 = 0.08;
   private static final String f_12785 = "Grim 72";
   private static final String f_12786 = "HolyWorld";
   private static final String f_12787 = "Grim 72";
   private static final double f_12788 = 0.03;
   private static final double f_12789 = 0.03;
   private static final double f_12790 = 0.085;
   private static final double f_12791 = 0.03;
   private static final double f_12792 = -0.08;
   private static final String f_12793 = "Grim 72";
   private static final String f_12794 = "HolyWorld";
   private static final String f_12795 = "Grim 72";
   private static final String f_12796 = "HVH";
   private static final String f_12797 = "Grim 72";
   private static final String f_12798 = "HolyWorld";
   private static final String f_12799 = "Grim 72";
   private static final String f_12800 = "HolyWorld";
   private static final String f_12801 = "Vanila";
   private static final String f_12802 = "HVH";
   private static final String f_12803 = "HVH";
   private static final String f_12804 = "HVH";
   private static final String f_12805 = "HVH";
   private static final String f_12806 = "Custom";
   private static final String f_12807 = "HVH";
   private static final String f_12808 = "MetaHvH";
   private static final String f_12809 = "HolyWorld";
   private static final String f_12810 = "Grim 72";
   private static final String f_12811 = "Grim 72";

   @Override
   public void m_732() {
      this.m_4599();
   }

   private boolean m_4578() {
      return f_11537.player == null
         || !this.f_12663.m_7568(f_12799) && !this.f_12663.m_7568(f_12800)
         || f_11537.level == null
         || f_11537.getConnection() == null
         || !AuraUtils5.m_4256()
         || f_11537.player.isPassenger()
         || f_11537.player.getAbilities().flying;
   }

   private boolean m_4579() {
      return f_11537.player != null
         && f_11537.level != null
         && f_11537.getConnection() != null
         && AuraUtils5.m_4256()
         && !f_11537.player.isPassenger()
         && !f_11537.player.getAbilities().flying
         && this.m_4584();
   }

   private void m_4580() {
      this.f_12680 = 0;
      this.m_4595();
   }

   public Speed() {
      super(f_12687, f_12688, Category.MOVEMENT);
      this.f_12663 = new MultiChoiceSetting(
         f_12689,
         new ModuleEntry(f_12690),
         new ModuleEntry(f_12691),
         new ModuleEntry(f_12692),
         new ModuleEntry(f_12693),
         new ModuleEntry(f_12694),
         new ModuleEntry("Ваниль"),
         new ModuleEntry("Грим"),
         new ModuleEntry("ФанТайм"),
         new ModuleEntry("ХолиВорлд"),
         new ModuleEntry("ГримЭксплоит"),
         new ModuleEntry("ХолиВорлд-Энтити"),
         new ModuleEntry(ICE_MODE)
      );
      this.f_12664 = new SliderSetting(f_12695, f_12696, 0.0F, 2.0F).m_828(f_12697).m_822(() -> this.f_12663.m_7568(f_12811));
      this.f_12665 = new SliderSetting(f_12698, f_12699, 1.0F, f_12700).m_828(f_12701).m_822(() -> this.f_12663.m_7568(f_12810));
      this.f_12666 = new SliderSetting(f_12702, f_12703, f_12704, f_12705).m_828(f_12706).m_822(() -> this.f_12663.m_7568(f_12809));
      this.f_12667 = new CheckboxSetting(f_12707, true).m_822(() -> this.f_12663.m_7568(f_12808));
      this.f_12668 = new MultiChoiceSetting(f_12708, new ModuleEntry(f_12709), new ModuleEntry(f_12710))
         .m_822(() -> this.f_12663.m_7568(f_12807));
      this.f_12669 = new SliderSetting(f_12711, f_12712, f_12713, f_12714)
         .m_828(f_12715)
         .m_822(() -> this.f_12663.m_7568(f_12805) && this.f_12668.m_7568(f_12806));
      this.f_12670 = new CheckboxSetting(f_12716, false).m_822(() -> this.f_12663.m_7568(f_12804));
      this.f_12671 = new SliderSetting(f_12717, f_12718, f_12719, f_12720).m_828(f_12721).m_822(() -> this.f_12663.m_7568(f_12803) && this.f_12670.m_8768());
      this.f_12672 = new SliderSetting(f_12722, f_12723, f_12724, f_12725).m_828(f_12726).m_822(() -> this.f_12663.m_7568(f_12802) && this.f_12670.m_8768());
      this.f_12673 = new SliderSetting(f_12727, f_12728, f_12729, 2.0F).m_828(f_12730).m_822(() -> this.f_12663.m_7568(f_12801));
      this.skadiVanillaSpeed = new SliderSetting("Скорость Ваниль", 1.5F, 1.0F, 5.0F)
         .m_828(0.1F).m_822(() -> this.f_12663.m_7568("Ваниль"));
      this.skadiGrimMultiplier = new SliderSetting("Множитель Грим", 1.0F, 0.1F, 4.0F)
         .m_828(0.1F).m_822(() -> this.f_12663.m_7568("Грим"));
      this.skadiHolyWorldMultiplier = new SliderSetting("Множитель ХолиВорлд", 1.0F, 0.1F, 4.0F)
         .m_828(0.1F).m_822(() -> this.f_12663.m_7568("ХолиВорлд"));
      this.entitySpeed = new SliderSetting("Скорость энтити", 8.0F, 1.0F, 20.0F)
         .m_828(0.1F).m_822(() -> this.f_12663.m_7568("ХолиВорлд-Энтити"));
      this.entityRange = new SliderSetting("Дальность энтити", 3.0F, 0.5F, 10.0F)
         .m_828(0.1F).m_822(() -> this.f_12663.m_7568("ХолиВорлд-Энтити"));
      this.entityExpand = new SliderSetting("Хитбокс энтити", 0.5F, 0.1F, 2.0F)
         .m_828(0.1F).m_822(() -> this.f_12663.m_7568("ХолиВорлд-Энтити"));
      this.onlyPlayers = new CheckboxSetting("Только игроки", true)
         .m_822(() -> this.f_12663.m_7568("ХолиВорлд-Энтити"));
      this.requireMoving = new CheckboxSetting("Требуется движение", true)
         .m_822(() -> this.f_12663.m_7568("ХолиВорлд-Энтити"));
      this.iceAutoJump = new CheckboxSetting("Авто-прыжок", true)
         .m_822(() -> this.f_12663.m_7568(ICE_MODE));
      this.iceOnlyMoving = new CheckboxSetting("Только при движении", true)
         .m_822(() -> this.f_12663.m_7568(ICE_MODE));
      this.iceRotation = new CheckboxSetting("Ротация льда", true)
         .m_822(() -> this.f_12663.m_7568(ICE_MODE));
      this.iceDelay = new SliderSetting("Задержка льда", 0.0F, 0.0F, 300.0F)
         .m_828(10.0F).m_822(() -> this.f_12663.m_7568(ICE_MODE));
      this.iceRotationListener = this::prepareIce;
      this.f_12675 = -1;
      this.f_12681 = this::m_4601;
      this.f_12682 = this::m_4594;
      this.f_12683 = this::m_4593;
      this.f_12684 = this::m_4607;
      this.f_12685 = this::m_4610;
      this.f_12686 = this::m_4598;
      this.m_795(
         this.f_12663,
         this.f_12664,
         this.f_12665,
         this.f_12666,
         this.f_12667,
         this.f_12668,
         this.f_12669,
         this.f_12670,
         this.f_12671,
         this.f_12672,
         this.f_12673,
         this.skadiVanillaSpeed,
         this.skadiGrimMultiplier,
         this.skadiHolyWorldMultiplier,
         this.entitySpeed,
         this.entityRange,
         this.entityExpand,
         this.onlyPlayers,
         this.requireMoving,
         this.iceAutoJump,
         this.iceOnlyMoving,
         this.iceRotation,
         this.iceDelay
      );
   }

   private double m_4583(Entity var1) {
      Vec3 var2 = var1.position();
      Vec3 var3 = this.f_12662.put(var1, var2);
      if (var3 == null) {
         return 0.0;
      }

      double var4 = var2.x - var3.x;
      double var6 = var2.z - var3.z;
      return Math.sqrt(var4 * var4 + var6 * var6) * f_12771;
   }

   private boolean m_4584() {
      return f_11537.player.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA) || this.m_4587() != -1;
   }

   public static void m_4585(float var0) {
      CriticalsUtils.m_5820(var0);
   }

   private void m_4586() {
      if (this.m_4579() && !f_11537.player.isFallFlying() && !f_11537.player.onGround() && !(f_11537.player.getDeltaMovement().y >= 0.0) && this.f_12680 <= 0) {
         int var1 = this.m_4587();
         if (f_11537.player.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA)) {
            f_11537.getConnection().send(new ServerboundPlayerCommandPacket(f_11537.player, Action.START_FALL_FLYING));
            this.f_12680 = 4;
         } else if (var1 != -1) {
            if (this.f_12675 == -1) {
               this.f_12675 = f_11537.player.getInventory().getSelectedSlot();
            }

            if (f_11537.player.getInventory().getSelectedSlot() != var1) {
               f_11537.player.getInventory().setSelectedSlot(var1);
            } else {
               f_11537.getConnection()
                  .send(
                     new ServerboundPlayerActionPacket(
                        net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action.SWAP_ITEM_WITH_OFFHAND, BlockPos.ZERO, Direction.DOWN
                     )
                  );
               f_11537.getConnection().send(new ServerboundPlayerCommandPacket(f_11537.player, Action.START_FALL_FLYING));
               f_11537.getConnection()
                  .send(
                     new ServerboundPlayerActionPacket(
                        net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action.SWAP_ITEM_WITH_OFFHAND, BlockPos.ZERO, Direction.DOWN
                     )
                  );
               this.m_4595();
               this.f_12680 = 4;
            }
         }
      }
   }

   private int m_4587() {
      for (int var1 = 0; var1 < 9; var1++) {
         if (f_11537.player.getInventory().getItem(var1).is(Items.ELYTRA)) {
            return var1;
         }
      }

      return -1;
   }

   private boolean m_4591(String var1) {
      String var2 = var1 == null ? "" : var1.toLowerCase(Locale.ROOT);
      return var2.equals(f_12761) || var2.equals(f_12762) || var2.equals(f_12763) || var2.endsWith(f_12764) || var2.endsWith(f_12765);
   }

   private void m_4592() {
      if (!this.m_4579()) {
         this.m_4580();
      } else {
         if (this.f_12680 > 0) {
            this.f_12680--;
         }

         if (f_11537.player.isFallFlying()) {
            Vec3 var1 = f_11537.player.getViewVector(1.0F);
            double var2 = this.f_12666.m_8768().floatValue();
            f_11537.player.setDeltaMovement(var1.x * var2, Math.min(var1.y * var2, f_12792), var1.z * var2);
         }
      }
   }

   public void m_4593(AntiServerSwapEvent var1) {
      if (this.f_12663.m_7568("ГримЭксплоит") && var1.m_5619() instanceof ClientboundPlayerPositionPacket) {
         f_11537.execute(() -> {
            if (!m_776() || !this.f_12663.m_7568("ГримЭксплоит")) return;
            if ((exploitTicks & 1) != 0) exploitTicks++;
            m_4585(1.0F);
         });
         return;
      }
      if (this.f_12663.m_7568(f_12796)
         && this.f_12670.m_8768()
         && var1.m_5619() instanceof ClientboundSetEntityMotionPacket var2
         && f_11537.player != null
         && var2.id() == f_11537.player.getId()) {
         this.f_12676 = System.currentTimeMillis();
      }

      if (!this.m_4578()) {
         if (var1.m_5619() instanceof ClientboundPlayerPositionPacket) {
            if (this.f_12663.m_7568(f_12797)) {
               if (this.f_12674 % 2 == 1) {
                  this.f_12674++;
               }

               m_4585(1.0F);
            } else if (this.f_12663.m_7568(f_12798)) {
               this.f_12680 = 5;
               this.m_4595();
            }
         }
      }
   }

   public void m_4594(AhEvent3 var1) {
      if (!this.f_12663.m_7568("ГримЭксплоит") && (exploitTicks != 0 || groundTicks != 0)) {
         resetExploit();
      }
      if (this.f_12663.m_7568(ICE_MODE)) {
         this.tickIce();
         return;
      }
      this.releaseIceJump();
      this.releaseIceSlot();
      if (isSkadiMode()) {
         tickSkadiSpeed();
         return;
      }
      if (this.f_12663.m_7568(f_12731)) {
         this.m_4608();
      } else if (this.f_12663.m_7568(f_12732)) {
         this.m_4600();
      } else if (this.f_12663.m_7568(f_12733)) {
         if (f_11537.player != null && f_11537.level != null && AuraUtils5.m_4256()) {
            double var2 = f_12734;
            List var4 = f_11537.level
               .getEntities(
                  f_11537.player, f_11537.player.getBoundingBox().inflate(var2), var0 -> var0.isAlive() && (var0 instanceof Player || var0 instanceof Boat)
               );
            if (!var4.isEmpty()) {
               double var5 = f_12735;

               for (Entity var8 : (Iterable<Entity>) (Iterable) var4) {
                  if (var8 instanceof Player) {
                     double var9 = this.m_4583(var8);
                     if (var9 >= f_12736) {
                        var5 = f_12737;
                        break;
                     }
                  }
               }

               double[] var11 = this.m_4609(var5);
               f_11537.player.push(var11[0], 0.0, var11[1]);
            }
         }
      }
   }

   private void m_4595() {
      if (this.f_12675 != -1 && f_11537.player != null) {
         f_11537.player.getInventory().setSelectedSlot(this.f_12675);
      }
      this.f_12675 = -1;
   }

   private double[] m_4596(double var1, double var3) {
      Aura var5 = DimasikClient.m_9057().m_9049().m_2801().m_3576();
      return var5 != null && var5.m_1013() ? var5.m_1011(var1, var3) : new double[]{var1, var3};
   }

   @Override
   public void m_778() {
      this.m_4599();
   }

   private void m_4598(FlyEvent var1) {
      if (this.f_12663.m_7568(f_12779) && f_11537.player != null && f_11537.level != null) {
         if (!f_11537.player.getAbilities().flying && !f_11537.player.isFallFlying() && !f_11537.player.isPassenger()) {
            Vec3 var2 = var1.m_2544();
            if (!AuraUtils5.m_4256()) {
               this.f_12679 = false;
               if (f_11537.player.onGround()) {
                  var1.m_2545(new Vec3(0.0, var2.y, 0.0));
               }
            } else {
               double var3 = AuraUtils5.m_4258(true);
               double var5 = this.f_12673.m_8768().floatValue();
               double var7 = -Math.sin(var3);
               double var9 = Math.cos(var3);
               double var11 = var7 * var5;
               double var13 = var9 * var5;
               boolean var15 = f_11537.player.isInWater() || f_11537.player.isInLava();
               if (!f_11537.player.onGround() || var15) {
                  double var16 = this.f_12679 ? this.f_12677 : var2.x;
                  double var18 = this.f_12679 ? this.f_12678 : var2.z;
                  double var20 = Math.hypot(var16, var18);
                  double var22 = var20 < f_12780 ? 1.0 : (var16 * var7 + var18 * var9) / var20;
                  double var24 = var15 ? f_12781 : f_12782;
                  double var26 = var15 ? f_12783 : f_12784;
                  if (var22 < var24) {
                     double var28 = var11 - var16;
                     double var30 = var13 - var18;
                     double var32 = Math.hypot(var28, var30);
                     if (var32 > var26) {
                        var11 = var16 + var28 / var32 * var26;
                        var13 = var18 + var30 / var32 * var26;
                     }
                  }
               }

               this.f_12679 = true;
               double[] var36 = this.m_4596(var11, var13);
               var11 = var36[0];
               var13 = var36[1];
               this.f_12677 = var11;
               this.f_12678 = var13;
               f_11537.player.setDeltaMovement(var11, f_11537.player.getDeltaMovement().y, var13);
               var1.m_2545(new Vec3(var11, var2.y, var13));
            }
         } else {
            this.f_12679 = false;
         }
      }
   }

   private void m_4599() {
      this.clearIcePending();
      this.iceHeadUntil = 0L;
      this.releaseIceJump();
      this.releaseIceSlot();
      this.icePlacedThisJump = false;
      resetExploit();
      this.m_4595();
      this.f_12674 = 0;
      this.f_12680 = 0;
      this.f_12679 = false;
      m_4585(1.0F);
   }

   private void m_4600() {
      if (f_11537.player != null && f_11537.level != null && !f_11537.player.getAbilities().flying) {
         MobEffectInstance var2 = f_11537.player.getEffect(MobEffects.SPEED);
         float var1;
         if (var2 != null) {
            if (var2.getAmplifier() == 0) {
               var1 = f_12766;
            } else if (var2.getAmplifier() == 1) {
               var1 = f_12767;
            } else if (var2.getAmplifier() >= 2) {
               var1 = f_12768;
            } else {
               var1 = f_12769;
            }
         } else {
            var1 = f_12770;
         }

         if (!f_11537.player.isFallFlying() && !f_11537.player.isInWater() && !f_11537.player.isEyeInFluid(FluidTags.WATER) && !f_11537.player.onGround()) {
            AuraUtils5.m_4254(var1);
         }

         if (this.f_12667.m_8768() && AuraUtils5.m_4256() && f_11537.player.onGround() && !f_11537.options.keyJump.isDown()) {
            f_11537.player.jumpFromGround();
         }
      }
   }

   public void m_4601(AuraEvent2 var1) {
   }

   private boolean m_4606() {
      ItemStack var1 = f_11537.player.getItemBySlot(EquipmentSlot.HEAD);
      if (!var1.isEmpty() && var1.is(Items.PLAYER_HEAD)) {
         ItemAttributeModifiers var2 = (ItemAttributeModifiers)var1.get(DataComponents.ATTRIBUTE_MODIFIERS);
         if (var2 != null) {
            for (Entry var4 : var2.modifiers()) {
               if (this.m_4591(var4.attribute().unwrapKey().map(var0 -> var0.identifier().toString()).orElse(""))) {
                  double var5 = var4.modifier().amount();
                  if (var5 == f_12754 || var5 == f_12755) {
                     return true;
                  }
               }
            }
         }

         CustomData var11 = (CustomData)var1.get(DataComponents.CUSTOM_DATA);
         if (var11 == null) {
            return false;
         }

         Optional var12 = var11.copyTag().getList(f_12756);
         if (var12.isEmpty()) {
            return false;
         }

         for (Tag var6 : (ListTag)var12.get()) {
            if (var6 instanceof CompoundTag var7) {
               String var8 = var7.getString(f_12757).orElse("");
               double var9 = var7.getDouble(f_12758).orElse(0.0);
               if (this.m_4591(var8) && (var9 == f_12759 || var9 == f_12760)) {
                  return true;
               }
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public void m_4607(AimbotEvent.Class_13dQBetjQQOBNsco var1) {
      if (this.f_12663.m_7568(ICE_MODE)) {
         this.placeIce(var1);
         return;
      }

      if (this.m_4578() && this.f_12663.m_7568(f_12793)) {
         this.m_4599();
      } else if (this.f_12663.m_7568(f_12794)) {
         this.m_4586();
      } else {
         if (this.f_12663.m_7568(f_12795) && this.f_12674 % 2 == 0) {
            m_4585(this.f_12664.m_8768());
            f_11537.getConnection().send(new ServerboundPlayerCommandPacket(f_11537.player, Action.START_FALL_FLYING));
            f_11537.getConnection().send(new ServerboundPlayerCommandPacket(f_11537.player, Action.START_FALL_FLYING));
         }
      }
   }

   private void m_4608() {
      if (f_11537.player != null && f_11537.level != null && !f_11537.player.getAbilities().flying && !f_11537.player.isFallFlying()) {
         MobEffectInstance var2 = f_11537.player.getEffect(MobEffects.SPEED);
         MobEffectInstance var3 = f_11537.player.getEffect(MobEffects.SLOWNESS);
         String var4 = f_11537.player.getOffhandItem().getHoverName().getString();
         boolean var5 = this.m_4611(var4);
         float var1;
         if (this.f_12668.m_7568(f_12738)) {
            var1 = this.f_12669.m_8768();
         } else if (var2 != null && var2.getAmplifier() == 2) {
            var1 = var5 ? f_12739 : f_12740;
         } else if (var2 != null && var2.getAmplifier() == 1) {
            var1 = var5 ? f_12741 : f_12742;
         } else {
            var1 = var5 ? f_12743 : f_12744;
         }

         if (var3 != null) {
            var1 *= f_12745;
         }

         if (!f_11537.player.onGround()) {
            var1 *= f_12746;
         }

         if (this.f_12670.m_8768() && System.currentTimeMillis() - this.f_12676 <= this.f_12672.m_8768().longValue()) {
            var1 += this.f_12671.m_8768() / f_12747;
         }

         if (this.m_4606()) {
            var1 /= f_12748;
         }

         AuraUtils5.m_4264(var1);
      }
   }

   private double[] m_4609(double var1) {
      float var3 = f_11537.player.zza;
      float var4 = f_11537.player.xxa;
      float var5 = f_11537.player.getYRot();
      if (var3 != 0.0F) {
         if (var4 > 0.0F) {
            var5 += var3 > 0.0F ? f_12772 : f_12773;
         } else if (var4 < 0.0F) {
            var5 += var3 > 0.0F ? f_12774 : f_12775;
         }

         var4 = 0.0F;
         if (var3 > 0.0F) {
            var3 = 1.0F;
         } else if (var3 < 0.0F) {
            var3 = f_12776;
         }
      }

      double var6 = Math.sin(Math.toRadians(var5 + f_12777));
      double var8 = Math.cos(Math.toRadians(var5 + f_12778));
      double var10 = var3 * var1 * var8 + var4 * var1 * var6;
      double var12 = var3 * var1 * var6 - var4 * var1 * var8;
      return new double[]{var10, var12};
   }

   public void m_4610(SpeedEvent var1) {
      if (this.m_4578() && this.f_12663.m_7568(f_12785)) {
         this.m_4599();
      } else if (this.f_12663.m_7568(f_12786)) {
         this.m_4592();
      } else {
         if (this.f_12663.m_7568(f_12787)) {
            m_4585(this.f_12665.m_8768());
            if (this.f_12674 > 3) {
               double var2 = f_12788;
               if (this.f_12674 % 2 == 0) {
                  f_11537.player.setDeltaMovement(f_11537.player.getDeltaMovement().add(0.0, f_12789, 0.0));
                  var2 = f_11537.player.onGround() ? f_12790 : f_12791;
               }

               double var4 = Math.toRadians(AuraUtils5.m_4258(false));
               double var6 = AuraUtils5.m_4257()[0];
               double var8 = AuraUtils5.m_4257()[1];
               f_11537.player.setDeltaMovement(f_11537.player.getDeltaMovement().add(var6 * var2, 0.0, var8 * var2));
            }

            this.f_12674++;
         }
      }
   }

   private boolean m_4611(String var1) {
      return var1.contains(f_12749) || var1.contains(f_12750) || var1.contains(f_12751) || var1.contains(f_12752) || var1.contains(f_12753);
   }

    private boolean isSkadiMode() {
        return this.f_12663.m_7568("Ваниль") || this.f_12663.m_7568("Грим")
                || this.f_12663.m_7568("ФанТайм") || this.f_12663.m_7568("ХолиВорлд")
                || this.f_12663.m_7568("ГримЭксплоит") || this.f_12663.m_7568("ХолиВорлд-Энтити");
    }

    private boolean isSkadiMoving() {
        return f_11537.player.input.getMoveVector().x != 0.0F
                || f_11537.player.input.getMoveVector().y != 0.0F;
    }

    private void tickSkadiSpeed() {
        if (f_11537.player == null || f_11537.level == null) {
            resetExploit();
            return;
        }
        if (this.f_12663.m_7568("ГримЭксплоит")) {
            tickGrimExploit();
            return;
        }
        if (exploitTicks != 0 || groundTicks != 0) {
            resetExploit();
        }
        if (this.f_12663.m_7568("ХолиВорлд-Энтити")) {
            tickEntitySpeed();
            return;
        }
        if (!isSkadiMoving()) {
            return;
        }
        if (this.f_12663.m_7568("Ваниль")) {
            this.setSkadiSpeed(this.skadiVanillaSpeed.m_8768().floatValue() / 3.0f);
            return;
        }
        if (f_11537.player.isSwimming() || f_11537.player.isFallFlying() || f_11537.player.isShiftKeyDown()) {
            return;
        }
        if (this.f_12663.m_7568("ФанТайм")) {
            if (f_11537.player.getBoundingBox().getYsize() < 1.5f) {
                this.setSkadiSpeed(f_11537.player.hasEffect(MobEffects.SPEED) ? 0.32f : 0.28f);
            }
        } else if (this.f_12663.m_7568("Грим")) {
            this.boostSkadiCollisions(0.5f, 0.07d * this.skadiGrimMultiplier.m_8768().floatValue());
        } else if (this.f_12663.m_7568("ХолиВорлд")) {
            this.boostSkadiCollisions(0.35f, 0.0205d * this.skadiHolyWorldMultiplier.m_8768().floatValue());
        }
    }

    private void tickGrimExploit() {
        m_4585(1.7f);
        if (exploitTicks > 3) {
            double boost = 0.03d;
            if ((exploitTicks & 1) == 0) {
                f_11537.player.push(new Vec3(0.0d, 0.03d, 0.0d));
                if (f_11537.player.onGround()) boost = 0.085d;
            }
            float forward = f_11537.player.input.getMoveVector().y;
            float sideways = f_11537.player.input.getMoveVector().x;
            double length = Math.hypot(forward, sideways);
            if (length > 0.0d) {
                double yaw = Math.toRadians(f_11537.player.getYRot());
                double x = -forward * Math.sin(yaw) + sideways * Math.cos(yaw);
                double z = forward * Math.cos(yaw) + sideways * Math.sin(yaw);
                f_11537.player.push(x / length * boost, 0.0d, z / length * boost);
            }
        }
        groundTicks = f_11537.player.verticalCollision ? groundTicks + 1 : 0;
        if (groundTicks >= 1) f_11537.player.jumpFromGround();
        if ((exploitTicks & 1) == 0) {
            m_4585(0.3f);
            if (f_11537.player.connection != null) {
                AimbotUtils.m_1293(
                        new ServerboundPlayerCommandPacket(f_11537.player, ServerboundPlayerCommandPacket.Action.START_FALL_FLYING));
            }
        }
        exploitTicks++;
    }

    private void tickEntitySpeed() {
        AABB box = f_11537.player.getBoundingBox().inflate(entityExpand.m_8768());
        int collisions = 0;
        for (Entity entity : f_11537.level.entitiesForRendering()) {
            if (isEntityTarget(entity) && box.intersects(entity.getBoundingBox())) collisions++;
        }
        if (collisions == 0 || (requireMoving.m_8768() && !isSkadiMoving())) return;
        double power = entitySpeed.m_8768() * 0.01d * collisions;
        double rangeSquared = entityRange.m_8768() * entityRange.m_8768();
        Entity nearest = null;
        double nearestSquared = rangeSquared;
        for (Entity entity : f_11537.level.entitiesForRendering()) {
            if (!isEntityTarget(entity)) continue;
            double dx = entity.getX() - f_11537.player.getX();
            double dz = entity.getZ() - f_11537.player.getZ();
            double squared = dx * dx + dz * dz;
            if (squared <= nearestSquared) {
                nearestSquared = squared;
                nearest = entity;
            }
        }
        if (nearest == null || nearestSquared == 0.0d) return;
        double length = Math.sqrt(nearestSquared);
        f_11537.player.push((nearest.getX() - f_11537.player.getX()) / length * power,
                0.0d, (nearest.getZ() - f_11537.player.getZ()) / length * power);
    }

    private boolean isEntityTarget(Entity entity) {
        if (entity == null || entity == f_11537.player || entity instanceof ArmorStand) return false;
        // Use the shared filter for both collision power and nearest-target selection.
        if (entity instanceof Player player
                && DimasikClient.m_9057().m_9049().m_2804().m_2877(player.getGameProfile().name())) return false;
        if (onlyPlayers.m_8768()) return entity instanceof Player;
        return entity instanceof LivingEntity || entity.getType().toString().toLowerCase(Locale.ROOT).contains("boat");
    }

    private void resetExploit() {
        exploitTicks = 0;
        groundTicks = 0;
        m_4585(1.0F);
    }


    private void setSkadiSpeed(float speed) {
        float forward = f_11537.player.input.getMoveVector().y;
        float sideways = f_11537.player.input.getMoveVector().x;
        double len = Math.hypot(forward, sideways);
        if (len == 0.0d) {
            f_11537.player.setDeltaMovement(0.0d, f_11537.player.getDeltaMovement().y, 0.0d);
            return;
        }
        forward = (float) (forward / len);
        sideways = (float) (sideways / len);
        double rad = Math.toRadians(f_11537.player.getYRot());
        double x = (((double) (-forward)) * Math.sin(rad)) + (((double) sideways) * Math.cos(rad));
        double z = (((double) forward) * Math.cos(rad)) + (((double) sideways) * Math.sin(rad));
        f_11537.player.setDeltaMovement(x * speed, f_11537.player.getDeltaMovement().y, z * speed);
    }


    private void boostSkadiCollisions(float inflate, double power) {
        AABB box = f_11537.player.getBoundingBox().inflate(inflate);
        int collisions = 0;
        for (Entity entity : f_11537.level.entitiesForRendering()) {
            if (entity == null || entity == f_11537.player || (entity instanceof ArmorStand)) {
                continue;
            }
            boolean valid = (entity instanceof LivingEntity) || entity.getType().toString().toLowerCase(Locale.ROOT).contains("boat");
            if (valid && box.intersects(entity.getBoundingBox())) {
                collisions++;
            }
        }
        if (collisions <= 0) {
            return;
        }
        double rad = Math.toRadians(f_11537.player.getYRot());
        f_11537.player.push((-Math.sin(rad)) * power * collisions, 0.0d, Math.cos(rad) * power * collisions);
    }

   // ------------------------------------------------------------------
   //  Режим "Лед": ставит лёд под игрока и прыгает, направление задаёт игрок
   // ------------------------------------------------------------------

   /** Держим прыжок, пока игрок сам идёт — ввод движения не трогаем. */
   private void tickIce() {
      if (f_11537.player == null || f_11537.level == null || f_11537.options == null) {
         return;
      }

      if (f_11537.player.onGround()) {
         this.icePlacedThisJump = false;
      }

      boolean gui = f_11537.gui != null && f_11537.gui.screen() != null;
      if (!gui && this.isIceMoving() && !f_11537.player.isUsingItem()) {
         this.selectIceSlot();
      }
      if (!this.iceAutoJump.m_8768() || gui || !this.isIceMoving()) {
         this.releaseIceJump();
         return;
      }

      f_11537.options.keyJump.setDown(true);
      this.iceJumpForced = true;
   }

   private void releaseIceJump() {
      if (!this.iceJumpForced) {
         return;
      }

      this.iceJumpForced = false;
      if (f_11537.options != null) {
         boolean physical = f_11537.getWindow() != null
            && InputConstants.isKeyDown(f_11537.getWindow(), f_11537.options.keyJump.key.getValue());
         f_11537.options.keyJump.setDown(physical);
      }
   }

   private boolean isIceMoving() {
      if (f_11537.options == null) {
         return false;
      }

      if (!this.iceOnlyMoving.m_8768()) {
         return true;
      }

      return f_11537.options.keyUp.isDown()
         || f_11537.options.keyDown.isDown()
         || f_11537.options.keyLeft.isDown()
         || f_11537.options.keyRight.isDown();
   }

   private void prepareIce(AimbotEvent event) {
      this.clearIcePending();
      if (event.m_1581() || !this.m_776() || !this.f_12663.m_7568(ICE_MODE) || f_11537.player == null
         || f_11537.level == null || f_11537.gameMode == null || !this.isIceMoving() || f_11537.player.isUsingItem()
         || f_11537.player.getAbilities().flying || f_11537.player.isFallFlying() || f_11537.player.isInWater()
         || this.icePlacedThisJump || f_11537.player.onGround() || !this.iceTimer.m_4458(this.iceDelay.m_8768())) {
         return;
      }

      int selected = f_11537.player.getInventory().getSelectedSlot();
      InteractionHand hand = this.isIce(f_11537.player.getMainHandItem()) ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
      int slot = hand == InteractionHand.MAIN_HAND ? selected : -1;
      if (hand == InteractionHand.OFF_HAND && !this.isIce(f_11537.player.getOffhandItem())) {
         AiTesterUtils.m_6731(ICE_NO_ITEM);
         return;
      }

      Vec3 eye = f_11537.player.getEyePosition();
      BlockHitResult hit = this.findIceHit(eye);
      if (hit == null) {
         return;
      }

      this.iceHit = hit;
      this.iceHand = hand;
      this.iceSlot = slot;
      if (this.iceRotation.m_8768()) {
         var aim = HitboxAimPoint.rotationTo(eye, hit.getLocation());
         event.m_7395(Mth.rotLerp(1.0F, event.m_7396(), aim.x));
         event.m_7400(aim.y);
      }
   }

   public boolean hasIceHeadRotation() {
      return this.m_776() && this.f_12663.m_7568(ICE_MODE) && this.iceRotation.m_8768()
         && System.nanoTime() < this.iceHeadUntil;
   }

   public float getIceHeadYaw() {
      return this.iceHeadYaw;
   }

   public float getIceHeadPitch() {
      return this.iceHeadPitch;
   }

   private BlockHitResult findIceHit(Vec3 eye) {
      AABB box = f_11537.player.getBoundingBox();
      Vec3 motion = f_11537.player.getDeltaMovement();
      int top = Mth.floor(box.minY);
      // Выбираем уровень, верх которого ноги пересекут на следующем тике спуска.
      if (motion.y >= 0.0 || box.minY + motion.y > top) {
         return null;
      }

      int level = top - 1;
      double x = f_11537.player.getX();
      double z = f_11537.player.getZ();
      BlockPos underCenter = BlockPos.containing(x, level, z);
      AABB next = box.move(motion.x, 0.0, motion.z);
      if (this.overlapsIceColumn(next, underCenter)) {
         BlockHitResult hit = this.resolveIceSupport(underCenter, eye);
         if (hit != null) {
            return hit;
         }
      }

      // На границе блоков соседняя клетка подходит, если она уже находится под хитбоксом ног.
      BlockPos underEdge = BlockPos.containing(
         Mth.clamp(x + motion.x, box.minX + 1.0E-5, box.maxX - 1.0E-5), level,
         Mth.clamp(z + motion.z, box.minZ + 1.0E-5, box.maxZ - 1.0E-5)
      );
      return !underEdge.equals(underCenter) && this.overlapsIceColumn(next, underEdge)
         ? this.resolveIceSupport(underEdge, eye) : null;
   }

   private boolean overlapsIceColumn(AABB box, BlockPos pos) {
      return box.maxX > pos.getX() && box.minX < pos.getX() + 1.0
         && box.maxZ > pos.getZ() && box.minZ < pos.getZ() + 1.0;
   }

   private boolean canPlaceIceAt(BlockPos pos) {
      BlockState state = f_11537.level.getBlockState(pos);
      AABB box = f_11537.player.getBoundingBox();
      return f_11537.level.isInWorldBounds(pos) && f_11537.level.getWorldBorder().isWithinBounds(pos)
         && state.canBeReplaced() && state.getFluidState().isEmpty()
         && this.overlapsIceColumn(box, pos) && !new AABB(pos).intersects(box);
   }

   private BlockHitResult resolveIceSupport(BlockPos target, Vec3 eye) {
      if (!this.canPlaceIceAt(target)) {
         return null;
      }

      double reach = f_11537.player.blockInteractionRange();
      for (Direction direction : ICE_SUPPORT_ORDER) {
         BlockPos support = target.relative(direction);
         BlockState state = f_11537.level.getBlockState(support);
         if (state.canBeReplaced()) {
            continue;
         }

         VoxelShape shape = state.getCollisionShape(f_11537.level, support);
         Direction side = direction.getOpposite();
         for (AABB part : shape.toAabbs()) {
            Vec3 point = part.getCenter().add(
               support.getX() + side.getStepX() * part.getXsize() * 0.5,
               support.getY() + side.getStepY() * part.getYsize() * 0.5,
               support.getZ() + side.getStepZ() * part.getZsize() * 0.5
            );
            Vec3 delta = point.subtract(eye);
            if (delta.lengthSqr() > reach * reach) {
               continue;
            }
            BlockHitResult hit = this.traceIce(eye, point.add(delta.normalize().scale(1.0E-4)));
            if (hit.getType() == HitResult.Type.BLOCK && hit.getBlockPos().equals(support) && hit.getDirection() == side) {
               return hit;
            }
         }
      }

      return null;
   }

   private BlockHitResult traceIce(Vec3 eye, Vec3 end) {
      return f_11537.level.clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, f_11537.player));
   }

   private void placeIce(AimbotEvent event) {
      BlockHitResult hit = this.iceHit;
      InteractionHand hand = this.iceHand;
      int slot = this.iceSlot;
      this.clearIcePending();
      if (hit == null || f_11537.player == null || f_11537.level == null || f_11537.gameMode == null) {
         return;
      }

      BlockPos support = hit.getBlockPos();
      BlockPos target = support.relative(hit.getDirection());
      if (f_11537.level.getBlockState(support).canBeReplaced() || !this.canPlaceIceAt(target)) {
         return;
      }

      if (this.iceRotation.m_8768()) {
         Vec3 eye = event.m_7399().add(0.0, f_11537.player.getEyeHeight(), 0.0);
         Vec3 look = Vec3.directionFromRotation(event.m_7397(), event.m_7396());
         BlockHitResult aimedHit = this.traceIce(eye, eye.add(look.scale(f_11537.player.blockInteractionRange())));
         if (aimedHit.getType() != HitResult.Type.BLOCK || !aimedHit.getBlockPos().equals(support)
            || aimedHit.getDirection() != hit.getDirection()) {
            return;
         }
         hit = aimedHit;
      }

      ItemStack stack = hand == InteractionHand.OFF_HAND
         ? f_11537.player.getOffhandItem()
         : f_11537.player.getInventory().getItem(slot);
      if (!this.isIce(stack) || !(stack.getItem() instanceof BlockItem iceItem)) {
         return;
      }

      if (hand == InteractionHand.MAIN_HAND && f_11537.player.getInventory().getSelectedSlot() != slot) {
         return;
      }
      InteractionResult interaction = f_11537.gameMode.useItemOn(f_11537.player, hand, hit);
      if (interaction.consumesAction() && f_11537.level.getBlockState(target).is(iceItem.getBlock())) {
         if (this.iceRotation.m_8768()) {
            this.iceHeadYaw = event.m_7396();
            this.iceHeadPitch = event.m_7397();
            this.iceHeadUntil = System.nanoTime() + ICE_HEAD_HOLD_NANOS;
         }
         f_11537.player.swing(hand);
         this.icePlacedThisJump = true;
         this.iceTimer.m_4459();
      }
   }

   private void selectIceSlot() {
      if (f_11537.player == null || f_11537.gameMode == null || this.isIce(f_11537.player.getMainHandItem())) {
         return;
      }
      int slot = this.findIceSlot();
      if (slot == -1) {
         return;
      }
      int previous = f_11537.player.getInventory().getSelectedSlot();
      if (this.icePreviousSlot == -1 || previous != this.iceSelectedSlot) {
         this.icePreviousSlot = previous;
      }
      this.iceSelectedSlot = slot;
      f_11537.player.getInventory().setSelectedSlot(slot);
      f_11537.gameMode.ensureHasSentCarriedItem();
   }

   private void releaseIceSlot() {
      if (f_11537.player != null && this.icePreviousSlot != -1
         && f_11537.player.getInventory().getSelectedSlot() == this.iceSelectedSlot) {
         f_11537.player.getInventory().setSelectedSlot(this.icePreviousSlot);
      }
      this.icePreviousSlot = -1;
      this.iceSelectedSlot = -1;
   }

   private void clearIcePending() {
      this.iceHit = null;
      this.iceHand = null;
      this.iceSlot = -1;
   }

   private int findIceSlot() {
      if (f_11537.player == null) {
         return -1;
      }

      for (Item item : ICE_ITEMS) {
         for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = f_11537.player.getInventory().getItem(slot);
            if (!stack.isEmpty() && stack.is(item)) {
               return slot;
            }
         }
      }

      return -1;
   }

   private boolean isIce(ItemStack stack) {
      if (stack == null || stack.isEmpty()) {
         return false;
      }

      for (Item item : ICE_ITEMS) {
         if (stack.is(item)) {
            return true;
         }
      }

      return false;
   }
}
