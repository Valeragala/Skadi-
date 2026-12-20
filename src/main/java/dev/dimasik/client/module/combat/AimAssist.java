package dev.dimasik.client.module.combat;

import dev.dimasik.client.setting.Setting;
import dev.dimasik.client.setting.impl.CheckboxSetting;
import dev.dimasik.client.setting.impl.SliderSetting;
import dev.dimasik.client.setting.impl.MultiChoiceSetting;
import dev.dimasik.client.setting.impl.ItemListSetting;
import dev.dimasik.client.system.core.ModuleEntry;
import dev.dimasik.client.module.Category;
import dev.dimasik.client.module.Module;



import dev.dimasik.client.system.combat.systemaim.AimMode;
import dev.dimasik.client.system.combat.systemaim.AimSupport;
import dev.dimasik.client.system.combat.systemaim.AimSample;
import dev.dimasik.client.system.combat.systemaim.FreeAim;
import dev.dimasik.client.system.combat.systemaim.LegitAim;
import dev.dimasik.client.system.combat.systemaim.RandomUtil;
import dev.dimasik.client.system.combat.systemaim.RotationUtil;
import dev.dimasik.client.system.rotation.RotationSensitivity;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.AABB;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.Level;

public class AimAssist extends Module {
   private static String text = "Дистанция";
   private static String text2 = "Здоровье";
   private static String text3 = "Угол";
   private final List<AimMode> list;
   private final boolean ftAura;
   private LivingEntity frameTarget;
   private SliderSetting ftFreeLook;
   private SliderSetting ftHardLock;
   private SliderSetting ftMaxAim;
   private Entity ftLockEntity;
   private boolean ftFreeZone;
   private boolean ftLocked;
   private boolean ftTrackValid;
   private double ftTrackYaw;
   private double ftTrackPitch;
   private double ftVelYaw;
   private double ftVelPitch;
   private double ftResidYaw;
   private double ftResidPitch;
   private boolean ftWasOnBox;
   private double ftSpeedJitter = 1.0;
   private double ftTrackJitter = 1.0;
   private double ftPrefX = 0.5, ftPrefZ = 0.5;
   private MultiChoiceSetting rotation;
   private MultiChoiceSetting prioritet;
   private SliderSetting range;
   private SliderSetting fov;
   private SliderSetting uderzhanieAfterUdara;
   private CheckboxSetting onlyLasthit;
   private CheckboxSetting navodkaCArbaletom;
   private SliderSetting rangeArbaleta;
   private ItemListSetting targets;
   private ItemListSetting usloviya;
   private Entity entity;
   private long time;
   private final RotationUtil rotationUtil;
   private long time2;
   private double value235;
   private double value236;
   private ResourceKey<Level> registryKey;
   private Vec3 vec3d;
   private Vec3 vec3d2;
   private Entity entity2;
   private double value237;
   private final Map<UUID, AimSample> map;
   private net.minecraft.client.multiplayer.ClientLevel lastWorld;
   private final dev.dimasik.client.system.event.AhEvent2<dev.dimasik.client.system.event.AutoShiftEvent> attackListener = event -> {
      if (event.m_9372() == dev.dimasik.client.system.event.AutoShiftEvent.Class_327mRdjAqNoPaemJ.POST
          && event.m_9371() == f_11537.player && !notInGame()) onAttack(event.m_9370());
   };

   private net.minecraft.client.player.LocalPlayer player() { return f_11537.player; }
   private net.minecraft.client.multiplayer.ClientLevel clientWorld() { return f_11537.level; }
   private net.minecraft.client.multiplayer.ClientLevel world() { return f_11537.level; }
   private net.minecraft.client.gui.screens.Screen currentScreen() { return f_11537.gui.screen(); }
   private boolean notInGame() { return f_11537.player == null || f_11537.level == null; }
   private boolean isFriend(Player player) {
      return dev.dimasik.client.DimasikClient.m_9057().m_9049().m_2804().m_2877(player.getGameProfile().name());
   }

   public AimAssist() { this(false); }

   public AimAssist(boolean ftAura) {
      super("AimAssist", "асист в наводке", Category.COMBAT);
      this.ftAura = ftAura;
      this.list = List.of(new FreeAim(), new LegitAim(ftAura));
      rotation = new MultiChoiceSetting("Ротация", new ModuleEntry("Свободная"), new ModuleEntry("Легит"));
      prioritet = new MultiChoiceSetting(ftAura ? "FTlegit: Приоритет" : "Приоритет", 2, new ModuleEntry(text), new ModuleEntry(text2), new ModuleEntry(text3));
      range = new SliderSetting(ftAura ? "FTlegit: Дистанция" : "Дистанция", 4.5F, 1F, 6F).m_828(0.1F);
      fov = new SliderSetting(ftAura ? "FTlegit: Фов" : "Фов", 360F, 20F, 360F).m_828(1F);
      uderzhanieAfterUdara = new SliderSetting(ftAura ? "FTlegit: Удержание после удара (с)" : "Удержание после удара (с)", 5F, 0F, 30F).m_828(1F);
      onlyLasthit = new CheckboxSetting(ftAura ? "FTlegit: Только ластхит" : "Только ластхит", false);
      navodkaCArbaletom = new CheckboxSetting("Наводка с арбалетом", false);
      rangeArbaleta = new SliderSetting("Дистанция арбалета", 20F, 1F, 100F).m_828(0.5F);
      targets = new ItemListSetting(ftAura ? "FTlegit: Цели" : "Цели", new ModuleEntry("Только игроки", true), new ModuleEntry("Невидимые"),
         new ModuleEntry("Только в броне"), new ModuleEntry("Только в незеритовой"), new ModuleEntry("Голые", ftAura));
      usloviya = new ItemListSetting("Условия", new ModuleEntry("Только с оружием", true),
         new ModuleEntry("Не целить в инвентаре", true), new ModuleEntry("Не целить когда ем", true),
         new ModuleEntry("Проверка стен", true), new ModuleEntry("Только по X", true), new ModuleEntry("Выкл. при смене мира"));
      if (ftAura) rotation.m_1766("Легит");
      rotationUtil = new RotationUtil();
      map = new HashMap<>();
      m_795(rotation);
      for (AimMode mode : list) {
         m_795(mode.getList().toArray(new Setting<?>[0]));
         mode.onStringListSetting(mode.getText(), rotation);
      }
      m_795(prioritet, range, fov, uderzhanieAfterUdara, onlyLasthit, navodkaCArbaletom, rangeArbaleta, targets, usloviya);
      if (ftAura) {
         ftFreeLook = new SliderSetting("FTlegit: Свободный обзор до (бл)", 1.0F, 0F, 3F).m_828(0.1F);
         ftHardLock = new SliderSetting("FTlegit: Лок в хитбокс от (бл)", 3.0F, 1F, 6F).m_828(0.1F);
         ftMaxAim = new SliderSetting("FTlegit: Аим до (бл)", 3.4F, 2F, 6F).m_828(0.1F);
         m_795(ftFreeLook, ftHardLock, ftMaxAim);
      }
      rangeArbaleta.m_822(navodkaCArbaletom::m_8768);
   }

   private boolean isString(String text) {
      return this.usloviya.m_7145(text);
   }

   private static boolean isLivingEntity(LivingEntity livingEntity) {
      return true;
   }

   private static AimSample getAimSampleByUUID(UUID uUID) {
      return new AimSample();
   }

   private boolean check3() {
      return this.player() != null && (this.player().getMainHandItem().getItem() instanceof CrossbowItem) ? CrossbowItem.isCharged(this.player().getMainHandItem()) : false;
   }

   private boolean check4() {
      if (this.player() != null && this.player().isUsingItem()) {
         ItemUseAnimation useaction = this.player().getUseItem().getUseAnimation();
         return useaction == ItemUseAnimation.EAT || useaction == ItemUseAnimation.DRINK;
      } else {
         return false;
      }
   }

   @Override
   public void m_732() {
      lastWorld = null;
      this.update11();
   }

   private static double getDoubleByDouble(double value) {
      return RandomUtil.getDoubleByDouble(value);
   }

   public void onAttack(Entity entity3) {
      if (this.ftAura) {
         if (entity3 instanceof LivingEntity && (this.uderzhanieAfterUdara.m_8768() > 0.0F || this.onlyLasthit.m_8768())) {
            this.entity2 = entity3;
            this.time2 = System.currentTimeMillis();
         }
         return;
      }
      boolean flag5 = this.isString2("Только игроки");
      boolean flag6 = this.isString2("Невидимые");
      boolean flag7 = this.isString2("Только в броне");
      boolean flag8 = this.isString2("Только в незеритовой");
      boolean flag4 = this.isString2("Голые");
      boolean flag3 = flag8;
      boolean flag2 = flag7;
      boolean flag1 = flag6;
      boolean flag = flag5;
      if (this.isBooleanBooleanBooleanEntityBooleanBoolean(flag4, flag, flag1, entity3, flag2, flag3)) {
         if (this.uderzhanieAfterUdara.m_8768().longValue() > 0L || this.onlyLasthit.m_8768()) {
            this.entity2 = entity3;
            this.time2 = System.currentTimeMillis();
         }
      }
   }

   private boolean isString2(String text) {
      return this.targets.m_7145(text);
   }

   private boolean isBooleanBooleanBooleanEntityBooleanBoolean(boolean flag2, boolean flag3, boolean flag4, Entity entity2, boolean flag5, boolean flag6) {
      if (entity2 instanceof LivingEntity livingentity) {
         if (entity2 instanceof ArmorStand) {
            return false;
         } else if (entity2 instanceof Player playerentity && this.isFriend(playerentity)) {
            return false;
         } else if (flag3 && !(entity2 instanceof Player)) {
            return false;
         } else if (!flag4 && livingentity.isInvisible()) {
            return false;
         } else {
            boolean flag = AimSupport.hasArmor(livingentity);
            if (flag6 && !this.isLivingEntity2(livingentity)) {
               return false;
            } else {
               return flag5 && !flag ? false : flag2 || flag;
            }
         }
      } else {
         return false;
      }
   }

   private static boolean isLongEntry(long time2, Entry entry) {
      return time2 - ((AimSample)entry.getValue()).time > 2000L;
   }

   private void update11() {
      this.entity = null;
      this.frameTarget = null;
      this.time = 0L;
      this.rotationUtil.setTime();
      this.value235 = 0.0;
      this.value236 = 0.0;
      this.registryKey = null;
      this.vec3d = null;
      this.vec3d2 = null;
      this.entity2 = null;
      this.time2 = 0L;
      this.value237 = 0.0;
      this.ftLockEntity = null;
      this.ftFreeZone = false;
      this.ftLocked = false;
      this.ftResetMotion();
      this.map.clear();
      for (AimMode mode : list) mode.update2();
   }

   private static AimSample getAimSampleByUUID2(UUID uUID) {
      return new AimSample();
   }

   private static Vec3 getVec3dByFloatFloat(float value, float value2) {
      float f = (float)Math.toRadians(value);
      float f1 = (float)Math.toRadians(value2);
      double d0 = -Mth.sin(f) * Mth.cos(f1);
      double d1 = -Mth.sin(f1);
      double d2 = Mth.cos(f) * Mth.cos(f1);
      return new Vec3(d0, d1, d2).normalize();
   }

   private double[] getDoubleArrayByEntityAimMode(Entity entity2, AimMode aimMode) {
      Vec3 vec3dx = this.player().getEyePosition();
      double d0 = 0.78;
      double d1 = d0 + aimMode.getDouble2();
      double[] adouble = aimMode.getDoubleArrayByEntity(entity2);
      double d2 = adouble[0];
      double d3 = adouble[1];
      double d4 = adouble[2];
      double d5 = Mth.clamp(d1 + d3, 0.05, 0.95);
      Vec3 vec3d1 = entity2.position().add(d2, entity2.getBbHeight() * d5, d4);
      double d6 = vec3d1.x - vec3dx.x;
      double d7 = vec3d1.y - vec3dx.y;
      double d8 = vec3d1.z - vec3dx.z;
      double d9 = Math.sqrt(d6 * d6 + d8 * d8);
      double d10;
      if (d9 < 0.001) {
         d10 = this.player().getYRot();
      } else {
         d10 = Math.toDegrees(Math.atan2(-d6, d8));
      }

      double d11 = Math.sqrt(d6 * d6 + d7 * d7 + d8 * d8);
      double d12;
      if (d11 < 0.001) {
         d12 = this.player().getXRot();
      } else {
         d12 = -Math.toDegrees(Math.asin(Mth.clamp(d7 / d11, -1.0, 1.0)));
      }

      return new double[]{d10, d12};
   }

   private Vec3 getVec3dByEntity(Entity entity2) {
      Vec3 vec3dx = this.player().getEyePosition();
      Vec3 vec3d1 = entity2.position();
      double d0 = vec3d1.x - vec3dx.x;
      double d1 = vec3d1.z - vec3dx.z;
      double d2 = Math.sqrt(d0 * d0 + d1 * d1);
      double d3;
      if (d2 <= 4.0) {
         d3 = 0.55;
      } else if (d2 <= 12.0) {
         double d4 = (d2 - 4.0) / 8.0;
         d3 = 0.55 + d4 * 0.29999999999999993;
      } else {
         double d6 = Mth.clamp((d2 - 12.0) / 13.0, 0.0, 1.0);
         d3 = 0.85 + d6 * 0.20000000000000007;
      }

      double d7 = vec3d1.y + entity2.getBbHeight() * 0.5 - vec3dx.y;
      if (d2 > 0.5) {
         double d5 = d7 / d2;
         d3 -= Mth.clamp(d5 * 0.15, -0.15, 0.15);
      }

      d3 = Mth.clamp(d3, 0.2, 1.15);
      return vec3d1.add(0.0, entity2.getBbHeight() * d3, 0.0);
   }

   private void onDoubleEntity(double value, Entity entity2) {
      Vec3 vec3dx = this.player().getEyePosition();
      Vec3 vec3d1 = this.getVec3dByEntity(entity2);
      double d0 = vec3d1.x - vec3dx.x;
      double d1 = vec3d1.y - vec3dx.y;
      double d2 = vec3d1.z - vec3dx.z;
      double d3 = Math.sqrt(d0 * d0 + d2 * d2);
      double d4 = Math.sqrt(d0 * d0 + d1 * d1 + d2 * d2);
      if (!(d4 < 0.001)) {
         double d5 = Math.toDegrees(Math.atan2(-d0, d2));
         double d6 = -Math.toDegrees(Math.asin(Mth.clamp(d1 / d4, -1.0, 1.0)));
         if (d3 < 0.001) {
            d5 = this.player().getYRot();
         }

         float f = this.player().getYRot();
         float f1 = this.player().getXRot();
         double d7 = getDoubleByDouble(d5 - f);
         double d8 = d6 - f1;
         double d9 = 1.0 - Math.pow(0.72, Math.max(value, 0.01));
         double d10 = d7 * d9;
         double d11 = d8 * d9;
         if (Math.abs(d7) < 0.02) {
            d10 = d7;
         }

         if (Math.abs(d8) < 0.02) {
            d11 = d8;
         }

         float f2 = f + (float)d10;
         float f3 = Mth.clamp(f1 + (float)d11, -90.0F, 90.0F);
         this.player().setYRot(f2);
         this.player().setXRot(f3);
      }
   }

   private Vec3 getVec3dByAimModeEntity(AimMode aimMode, Entity entity2) {
      double d0 = 0.78;
      double d1 = d0 + aimMode.getDouble2();
      double[] adouble = aimMode.getDoubleArrayByEntity(entity2);
      double d2 = Mth.clamp(d1 + adouble[1], 0.05, 0.95);
      return entity2.position().add(adouble[0], entity2.getBbHeight() * d2, adouble[2]);
   }

   private double getDoubleByVec3dVec3dEntity(Vec3 vec3d, Vec3 vec3d2, Entity entity2) {
      Vec3 vec3dx = entity2.position();
      double d0 = vec3dx.x - vec3d2.x;
      double d1 = vec3dx.y + entity2.getBbHeight() * 0.78 - vec3d2.y;
      double d2 = vec3dx.z - vec3d2.z;
      double d3 = d0 * d0 + d1 * d1 + d2 * d2;
      if (d3 < 1.0E-6) {
         return 1.0;
      } else {
         double d4 = 1.0 / Math.sqrt(d3);
         return vec3d.x * d0 * d4 + vec3d.y * d1 * d4 + vec3d.z * d2 * d4;
      }
   }

   private boolean isLivingEntity2(LivingEntity livingEntity) {
      for (ItemStack itemstack : AimSupport.armorItems(livingEntity)) {
         if (!itemstack.isEmpty()) {
            Item item = itemstack.getItem();
            if (item == Items.NETHERITE_HELMET || item == Items.NETHERITE_CHESTPLATE || item == Items.NETHERITE_LEGGINGS || item == Items.NETHERITE_BOOTS) {
               return true;
            }
         }
      }

      return false;
   }

   private Entity getEntity() {
      if (this.notInGame()) {
         return null;
      } else {
         boolean flag = this.navodkaCArbaletom.m_8768() && this.check3();
         double d0 = flag ? this.rangeArbaleta.m_8768() : this.range.m_8768();
         double d1 = flag ? 45.0 : this.fov.m_8768() / 2.0;
         double d2 = Math.cos(Math.toRadians(d1));
         String s = flag ? text3 : this.prioritet.m_7564().m_1181();
         LivingEntity livingentity = null;
         double d3 = Double.MAX_VALUE;
         boolean flag1 = this.isString2("Только игроки");
         boolean flag2 = this.isString2("Невидимые");
         boolean flag3 = this.isString2("Только в броне");
         boolean flag4 = this.isString2("Только в незеритовой");
         boolean flag5 = this.isString2("Голые");
         boolean flag6 = this.isString("Проверка стен");
         Vec3 vec3dx = this.player().getEyePosition();
         float f = this.player().getYRot();
         float f1 = this.player().getXRot();
         Vec3 vec3d1 = getVec3dByFloatFloat(f, f1);
         AimMode aimmode = this.getAimMode();
         long i = System.currentTimeMillis();
         this.map.entrySet().removeIf(p0 -> AimAssist.isLongEntry(i, p0));
         if (this.onlyLasthit.m_8768()) {
            Entity entity1 = this.entity2;
            if (!this.isBooleanBooleanBooleanEntityBooleanBoolean(flag5, flag1, flag2, entity1, flag3, flag4)) {
               this.entity2 = null;
               return null;
            } else if (this.entity2 instanceof LivingEntity livingentity3 && livingentity3.isAlive() && livingentity3.getHealth() > 0.0F) {
               double d8 = this.player().distanceTo(this.entity2);
               if (d8 <= d0 && d8 >= 0.5) {
                  Entity entity2x = this.entity2;
                  double d9 = this.getDoubleByVec3dVec3dEntity(vec3d1, vec3dx, entity2x);
                  if (d9 >= d2) {
                     if (!flag6) {
                        return this.entity2;
                     }

                     Entity entity3 = this.entity2;
                     Vec3 vec3d3 = this.getVec3dByAimModeEntity(aimmode, entity3);
                     if (!AimSupport.isBlocked(vec3d3, vec3dx)) {
                        return this.entity2;
                     }
                  }
               }

               return null;
            } else {
               this.entity2 = null;
               return null;
            }
         } else {
            long j = this.uderzhanieAfterUdara.m_8768().longValue() * 1000L;
            Entity entityx = null;
            if (j > 0L) {
               if (this.entity2 != null && this.time2 > 0L && i - this.time2 < j) {
                  entityx = this.entity2;
               } else if (!ftAura && this.entity != null && this.time > 0L && i - this.time < j) {
                  entityx = this.entity;
               }
            }

            if (entityx != null) {
               if (!this.isBooleanBooleanBooleanEntityBooleanBoolean(flag5, flag1, flag2, entityx, flag3, flag4)) {
                  if (entityx == this.entity2) {
                     this.entity2 = null;
                     this.time2 = 0L;
                  }
               } else {
                  if (entityx instanceof LivingEntity livingentity1 && livingentity1.isAlive() && livingentity1.getHealth() > 0.0F) {
                     double d10 = this.player().distanceTo(entityx);
                     if (d10 <= d0 && d10 >= 0.5) {
                        AimSample aimsample2 = this.map.get(entityx.getUUID());
                        boolean flag11 = aimsample2 != null && i < aimsample2.time2;
                        if (!flag11) {
                           double d12 = this.getDoubleByVec3dVec3dEntity(vec3d1, vec3dx, entityx);
                           if (d12 >= d2) {
                              boolean flag14;
                              label207: {
                                 if (flag6) {
                                    Vec3 vec3d4 = this.getVec3dByAimModeEntity(aimmode, entityx);
                                    if (AimSupport.isBlocked(vec3d4, vec3dx)) {
                                       flag14 = false;
                                       break label207;
                                    }
                                 }

                                 flag14 = true;
                              }

                              boolean flag12 = flag14;
                              if (flag12) {
                                 return entityx;
                              }
                           }
                        }
                     }

                     return null;
                  }

                  if (entityx == this.entity2) {
                     this.entity2 = null;
                     this.time2 = 0L;
                  }
               }
            }

            AABB box = this.player().getBoundingBox().inflate(d0);

            for (LivingEntity livingentity2 : this.clientWorld().getEntitiesOfClass(LivingEntity.class, box, AimAssist::isLivingEntity)) {
               if (livingentity2 != this.player()
                  && !livingentity2.isDeadOrDying()
                  && !(livingentity2.getHealth() <= 0.0F)
                  && !(livingentity2 instanceof ArmorStand)
                  && !livingentity2.isSpectator()
                  && livingentity2.isPickable()
                  && (!flag1 || livingentity2 instanceof Player)
                  && !(livingentity2 instanceof Player playerentity && this.isFriend(playerentity))
                  && (flag2 || !livingentity2.isInvisible())) {
                  boolean flag10 = AimSupport.hasArmor(livingentity2);
                  if ((!flag4 || this.isLivingEntity2(livingentity2)) && (!flag3 || flag10) && (flag5 || flag10)) {
                     double d4 = this.player().distanceTo(livingentity2);
                     if (!(d4 > d0) && !(d4 < 0.5)) {
                        Vec3 vec3d2x = livingentity2.position();
                        AimSample aimsample = this.map.computeIfAbsent(livingentity2.getUUID(), AimAssist::getAimSampleByUUID2);
                        if (aimsample.vec3d != null) {
                           double d5 = vec3d2x.distanceTo(aimsample.vec3d);
                           double d6 = Math.max(1L, i - aimsample.time);
                           double d7 = d5 / (d6 / 1000.0);
                           if (d5 > 12.0 || d7 > 60.0) {
                              aimsample.time2 = i + 200L;
                           }
                        }

                        aimsample.vec3d = vec3d2x;
                        aimsample.time = i;
                        if (i >= aimsample.time2) {
                           if (flag6) {
                              Vec3 vec3d6 = this.getVec3dByAimModeEntity(aimmode, livingentity2);
                              if (AimSupport.isBlocked(vec3d6, vec3dx)) {
                                 continue;
                              }
                           }

                           double d14 = this.getDoubleByVec3dVec3dEntity(vec3d1, vec3dx, livingentity2);
                           if (!(d14 < d2)) {
                              double d15;
                              if (text2.equals(s)) {
                                 d15 = livingentity2.getHealth();
                              } else if (text3.equals(s)) {
                                 d15 = Math.toDegrees(Math.acos(Mth.clamp(d14, -1.0, 1.0)));
                              } else {
                                 d15 = d4;
                              }

                              if (d15 < d3) {
                                 d3 = d15;
                                 livingentity = livingentity2;
                              }
                           }
                        }
                     }
                  }
               }
            }

            if (this.entity != null
               && livingentity != null
               && livingentity != this.entity
               && this.entity instanceof LivingEntity livingentity4
               && livingentity4.isAlive()
               && livingentity4.getHealth() > 0.0F) {
               Entity entity4 = this.entity;
               if (this.isBooleanBooleanBooleanEntityBooleanBoolean(flag5, flag1, flag2, entity4, flag3, flag4)) {
                  boolean flag7;
                  boolean flag8;
                  double d11;
                  double d13;
                  boolean flag13;
                  boolean flag15;
                  label229: {
                     AimSample aimsample1 = this.map.get(this.entity.getUUID());
                     flag7 = aimsample1 != null && i < aimsample1.time2;
                     d11 = this.player().distanceTo(this.entity);
                     flag8 = d11 <= d0 && d11 >= 0.5;
                     Entity entity5 = this.entity;
                     d13 = this.getDoubleByVec3dVec3dEntity(vec3d1, vec3dx, entity5);
                     flag13 = d13 >= d2;
                     if (flag6) {
                        Entity entity6 = this.entity;
                        Vec3 vec3d5 = this.getVec3dByAimModeEntity(aimmode, entity6);
                        if (AimSupport.isBlocked(vec3d5, vec3dx)) {
                           flag15 = false;
                           break label229;
                        }
                     }

                     flag15 = true;
                  }

                  boolean flag9 = flag15;
                  if (!flag7 && flag8 && flag13 && flag9) {
                     double d16;
                     if (text2.equals(s)) {
                        d16 = livingentity4.getHealth();
                     } else if (text3.equals(s)) {
                        d16 = Math.toDegrees(Math.acos(Mth.clamp(d13, -1.0, 1.0)));
                     } else {
                        d16 = d11;
                     }

                     double d17 = text3.equals(s) ? 8.0 : (text2.equals(s) ? 4.0 : 0.75);
                     if (d3 > d16 - d17) {
                        return this.entity;
                     }
                  }
               }
            }

            return livingentity;
         }
      }
   }

   private boolean check5() {
      return this.player() == null ? false : AimSupport.isWeapon(this.player().getMainHandItem());
   }

   private AimMode getAimMode() {
      String s = this.rotation.m_7564().m_1181();

      for (AimMode aimmode : list) {
         if (aimmode.getText().equals(s)) {
            return aimmode;
         }
      }

      return list.getFirst();
   }

   public void updateFrame() { updateFrame(false); }

   public List<Setting<?>> ftAuraSettings() {
      return m_780().stream().filter(setting -> setting.m_8764().startsWith("FTlegit: ")
         && setting != this.targets && setting != this.prioritet && setting != this.range).toList();
   }

   public LivingEntity ftAuraTarget() {
      return this.frameTarget != null && this.frameTarget.isAlive() && this.frameTarget.level() == f_11537.level
         ? this.frameTarget : null;
   }

   public boolean isFtAuraTargetEligible(LivingEntity target) {
      if (target == null || this.player() == null) return false;
      if (this.onlyLasthit.m_8768() && target != this.entity2) return false;
      long holdMillis = this.uderzhanieAfterUdara.m_8768().longValue() * 1000L;
      if (holdMillis > 0L && this.entity2 instanceof LivingEntity held && held.isAlive()
            && held.level() == f_11537.level && System.currentTimeMillis() - this.time2 < holdMillis
            && target != held) return false;
      Vec3 view = getVec3dByFloatFloat(this.player().getYRot(), this.player().getXRot());
      double dot = this.getDoubleByVec3dVec3dEntity(view, this.player().getEyePosition(), target);
      return dot >= Math.cos(Math.toRadians(this.fov.m_8768() / 2.0));
   }

   public void updateFrame(boolean embedded) {
      frameTarget = null;
      if (!embedded && !m_776()) return;
      if (notInGame()) {
         if (lastWorld != null && isString("Выкл. при смене мира")) m_777();
         lastWorld = null;
         update11();
         return;
      }
      if (lastWorld != null && lastWorld != f_11537.level) {
         if (isString("Выкл. при смене мира")) {
            m_777();
            return;
         }
         update11();
      }
      lastWorld = f_11537.level;
      if (f_11537.isPaused()) {
         rotationUtil.setTime();
         return;
      }
      if (!this.notInGame() && this.player() != null) {
         var modules = dev.dimasik.client.DimasikClient.m_9057().m_9049().m_2801();
         if (modules.m_3580().m_776() || modules.m_3460().m_776()
               || (!embedded && modules.m_3576().isFtLegitEnabled())) {
            if (this.entity != null) {
               this.update11();
            }
         } else {
            ResourceKey registrykey = this.world().dimension();
            if (this.registryKey == null) {
               this.registryKey = registrykey;
            } else if (!this.registryKey.equals(registrykey)) {
               if (this.isString("Выкл. при смене мира")) {
                  this.m_777();
                  return;
               }

               this.registryKey = registrykey;
               this.update11();
               this.registryKey = registrykey;
               return;
            }

            Vec3 vec3dx = this.player().position();
            if (this.vec3d2 != null && vec3dx.distanceToSqr(this.vec3d2) > 64.0) {
               this.update11();
               this.vec3d2 = vec3dx;
            } else {
               this.vec3d2 = vec3dx;
               boolean flag = this.navodkaCArbaletom.m_8768() && this.check3();
               if (!this.isString("Только с оружием") || this.check5() || flag) {
                  if (!this.isString("Не целить в инвентаре") || !(this.currentScreen() instanceof AbstractContainerScreen)) {
                     if (!this.isString("Не целить когда ем") || !this.check4()) {
                        double d0 = this.rotationUtil.getDouble();
                        Entity entityx = embedded
                           ? modules.m_3576().selectFtLegitTarget(this.entity instanceof LivingEntity living ? living : null)
                           : this.getEntity();
                        if (entityx instanceof LivingEntity living) frameTarget = living;
                        if (entityx == null) {
                           long k = this.uderzhanieAfterUdara.m_8768().longValue() * 1000L;
                           long l = System.currentTimeMillis();
                           boolean flag2 = k > 0L
                              && (this.entity2 != null && this.time2 > 0L && l - this.time2 < k || this.entity != null && this.time > 0L && l - this.time < k);
                           if (!flag2 && this.entity != null) {
                              this.update11();
                           }
                        } else {
                           Vec3 vec3d1 = entityx.position();
                           if (entityx == this.entity && this.vec3d != null) {
                              double d1 = vec3d1.distanceTo(this.vec3d);
                              double d2 = d1 / Math.max(d0, 0.1);
                              if (d2 > 3.0) {
                                 this.value237 += d2 - 3.0;
                              } else {
                                 this.value237 = Math.max(0.0, this.value237 - 3.0 * d0);
                              }

                              if (d1 > 12.0 || this.value237 > 20.0) {
                                 AimSample aimsample = this.map.computeIfAbsent(entityx.getUUID(), AimAssist::getAimSampleByUUID);
                                 aimsample.time2 = System.currentTimeMillis() + 250L;
                                 this.value237 = 0.0;
                                 this.vec3d = vec3d1;
                                 return;
                              }
                           } else {
                              this.value237 = 0.0;
                           }

                           this.vec3d = vec3d1;
                           AimMode aimmode = this.getAimMode();
                           if (entityx != this.entity) {
                              this.entity = entityx;
                              this.time = System.currentTimeMillis();
                              this.vec3d = vec3d1;
                              this.value235 = 0.0;
                              this.value236 = 0.0;
                              aimmode.update();
                           }

                           long i = System.currentTimeMillis();
                           aimmode.onDoubleLongEntity(d0, i, entityx);
                           if (embedded && !flag) {
                              this.ftFrame(entityx, aimmode, d0);
                              return;
                           }
                           if (flag) {
                              this.onDoubleEntity(d0, entityx);
                           } else {
                              double[] adouble = this.getDoubleArrayByEntityAimMode(entityx, aimmode);
                              float f = this.player().getYRot();
                              float f1 = this.player().getXRot();
                              boolean flag1 = this.isString("Только по X") && !flag;
                              double d3 = getDoubleByDouble(adouble[0] - f);
                              double d4 = adouble[1] - f1;
                              double d5;
                              if (flag1) {
                                 ThreadLocalRandom threadlocalrandom = ThreadLocalRandom.current();
                                 double d6 = 8.0 + threadlocalrandom.nextDouble(4.0);
                                 double d8 = Math.abs(d4);
                                 if (d8 > d6) {
                                    double d9 = 0.06 + threadlocalrandom.nextDouble(0.06);
                                    d5 = (d4 - Math.signum(d4) * d6) * d9;
                                 } else {
                                    d5 = 0.0;
                                 }
                              } else {
                                 d5 = d4;
                              }

                              double d15 = flag1 ? Math.abs(d3) : Math.sqrt(d3 * d3 + d5 * d5);
                              if (!(d15 < 0.05)) {
                                 double d7 = aimmode.getDouble();
                                 long i1 = this.time;
                                 Player playerentity1 = this.player();
                                 double d14 = this.value236;
                                 double d13 = this.value235;
                                 Player playerentity = playerentity1;
                                 long j = i1;
                                 double[] adouble1 = aimmode.getDoubleArrayByDoubleLongDoubleDoubleDoubleDoubleDoubleLongPlayerEntityDouble(
                                    d3, j, d13, d5, d15, d14, d7, i, playerentity, d0
                                 );
                                 double d16 = adouble1[0];
                                 double d10 = adouble1[1];
                                 this.value235 = adouble1[2];
                                 this.value236 = adouble1[3];
                                 double d11 = this.player().distanceTo(entityx);
                                 if (d11 < 1.5) {
                                    double d12 = Mth.clamp(d11 - 0.5, 0.05, 1.0);
                                    d16 *= d12;
                                    d10 *= d12;
                                    this.value235 = adouble1[2] * d12;
                                    this.value236 = adouble1[3] * d12;
                                 }

                                 if (!(Math.abs(d16) < 0.003) || !(Math.abs(d10) < 0.003)) {
                                    float f3 = f + (float)d16;
                                    float f2 = Mth.clamp(f1 + (float)d10, -90.0F, 90.0F);
                                    this.player().setYRot(f3);
                                    this.player().setXRot(f2);
                                 }
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   // ---------------- FTlegit aim ----------------
   // Works on the render-interpolated hitbox, so the crosshair moves smoothly at any FPS instead of
   // stepping 20 times a second with the target's tick position.
   //   farther than "Аим до"     : hands off.
   //   up to "Свободный обзор"   : free 360; only finishes the aim when the crosshair is just off the hitbox.
   //   between that and "Лок"    : the pull and target tracking grow with distance.
   //   from "Лок"                : full pull, tracking, and the crosshair is held inside the hitbox.

   /** Pull rate (1/s) and top speed (deg/s) right at the free-look border and at full lock, before the speed slider. */
   private static final double FT_CLOSE_RATE = 6.0, FT_LOCK_RATE = 13.0;
   private static final double FT_CLOSE_MAX_SPEED = 180.0, FT_LOCK_MAX_SPEED = 540.0;
   /** At close range a look farther than this from the target is left alone. */
   private static final double FT_CLOSE_ASSIST_CONE = 75.0;
   /** Share of the target's own angular motion the camera follows at full lock. */
   private static final double FT_TRACK = 0.85;
   /** Tracking works only with the crosshair within this angle of the target's center. */
   private static final double FT_TRACK_CONE = 35.0;
   /** How fast the camera's turn speed catches up with the wanted one (1/s); keeps the start of a turn soft. */
   private static final double FT_ACCEL = 24.0;
   private static final double FT_LOCK_RELEASE_ANGLE = 45.0;
   private static final double FT_DEFAULT_SPEED = 1.1;
   /**
    * How far ahead of the rendered position the aim works, in ticks. The rendered box trails the newest known
    * position by up to a tick; half a tick ahead keeps the crosshair centred on the box Aura checks for the hit.
    */
   private static final double FT_LEAD_TICKS = 0.5;
   /** Pull lands this far from the nearest hitbox point towards the per-acquisition preferred point. */
   private static final double FT_PREF_BIAS = 0.3;

   /** A fresh human-like flavour for each acquisition: speed, how closely the target is followed, where it lands. */
   private void ftReroll() {
      ThreadLocalRandom random = ThreadLocalRandom.current();
      this.ftSpeedJitter = 0.88 + random.nextDouble() * 0.24;
      this.ftTrackJitter = 0.92 + random.nextDouble() * 0.12;
      this.ftPrefX = 0.35 + random.nextDouble() * 0.3;
            this.ftPrefZ = 0.35 + random.nextDouble() * 0.3;
   }

   private void ftResetMotion() {
      this.ftTrackValid = false;
      this.ftVelYaw = 0.0;
      this.ftVelPitch = 0.0;
      this.ftResidYaw = 0.0;
      this.ftResidPitch = 0.0;
      this.ftWasOnBox = false;
   }

   private void ftFrame(Entity target, AimMode mode, double frames) {
      Player player = this.player();
      float pt = f_11537.getDeltaTracker().getGameTimeDeltaPartialTick(true);
      if (target != this.ftLockEntity) {
         this.ftLockEntity = target;
         this.ftFreeZone = false;
         this.ftLocked = false;
         this.ftResetMotion();
         this.ftReroll();
      }
      Vec3 targetPos = target.getPosition(pt);
      double dist = player.getPosition(pt).distanceTo(targetPos);
      if (dist > (this.ftMaxAim != null ? this.ftMaxAim.m_8768() : 3.4)) {
         // Knocked back out of range: hands off the camera entirely.
         this.ftLocked = false;
         this.ftResetMotion();
         return;
      }
      // Lead the target by its last tick of motion (vertical damped: jumps are short and noisy).
      Vec3 vel = target.position().subtract(target.xo, target.yo, target.zo);
      vel = new Vec3(vel.x, vel.y * 0.5, vel.z);
      if (vel.lengthSqr() > 0.64) vel = vel.normalize().scale(0.8);
      Vec3 aimPos = targetPos.add(vel.scale(FT_LEAD_TICKS));
      AABB real = target.getBoundingBox().move(aimPos.subtract(target.position()));
      // Yaw only: everything is solved in the horizontal plane at the hitbox's mid height, with the view level.
      // The player's own pitch is never touched.
      Vec3 eyeFull = player.getEyePosition(pt);
      Vec3 eye = new Vec3(eyeFull.x, real.getCenter().y, eyeFull.z);
      double dt = Math.max(frames, 0.05) / 60.0;
      boolean free = this.ftInFreeZone(dist);
      double scale = free ? 0.0 : this.ftAimScale(dist);
      double yaw = player.getYRot();
      final double pitch = 0.0;

      // 1. Follow the target's own motion (and ours around it), so a strafing target does not slide off the crosshair.
      double[] centerRot = ftRotationTo(eye, real.getCenter(), yaw);
      if (centerRot != null) {
         // Only while actually aiming at the target: a camera turned away is not dragged along with it.
         boolean aiming = Math.abs(centerRot[0] - yaw) <= FT_TRACK_CONE;
         if (this.ftTrackValid && scale > 0.0 && aiming) {
            double dYaw = Mth.wrapDegrees(centerRot[0] - this.ftTrackYaw);
            if (Math.abs(dYaw) < 25.0) {
               yaw += dYaw * Math.min(1.0, FT_TRACK * this.ftTrackJitter) * scale;
            }
         }
         this.ftTrackYaw = centerRot[0];
         this.ftTrackPitch = centerRot[1];
         this.ftTrackValid = true;
      }

      // 2. Off the hitbox: pull onto the nearest point inside it, with a soft start and no overshoot.
      double speed = Mth.clamp(mode.getDouble() / FT_DEFAULT_SPEED, 0.2, 3.0) * this.ftSpeedJitter;
      double rate = Mth.lerp(scale, FT_CLOSE_RATE, FT_LOCK_RATE * speed);
      double maxSpeed = Mth.lerp(scale, FT_CLOSE_MAX_SPEED, FT_LOCK_MAX_SPEED * speed);
      double cone = scale >= 0.5 ? 180.0 : FT_CLOSE_ASSIST_CONE;
      Vec3 dir = getVec3dByFloatFloat((float)yaw, (float)pitch);
      double wantYaw = 0.0, remaining = 0.0;
      boolean onBox = ftRayOnBox(eye, dir, ftShrink(real, 0.04, 0.12));
      // Slipped off after being on it: the next catch lands a little differently, like a real re-aim.
      if (!onBox && this.ftWasOnBox) this.ftReroll();
      this.ftWasOnBox = onBox;
      if (!onBox) {
         AABB inner = ftShrink(real, 0.15, 0.3);
         Vec3 preferred = new Vec3(
            Mth.lerp(this.ftPrefX, inner.minX, inner.maxX),
            eye.y,
            Mth.lerp(this.ftPrefZ, inner.minZ, inner.maxZ));
         double[] rot = ftRotationTo(eye, ftNearestPoint(eye, dir, inner).lerp(preferred, FT_PREF_BIAS), yaw);
         if (rot != null) {
            double dYaw = rot[0] - yaw;
            double angle = Math.abs(dYaw);
            if (angle > 0.05 && angle <= cone) {
               wantYaw = Math.signum(dYaw) * Math.min(angle * rate, maxSpeed);
               remaining = angle;
            }
         }
      }
      if (remaining <= 0.0) {
         this.ftVelYaw = 0.0;
      } else {
         this.ftVelYaw += (wantYaw - this.ftVelYaw) * (1.0 - Math.exp(-dt * FT_ACCEL));
         double stepYaw = this.ftVelYaw * dt;
         // Never past the target point.
         if (Math.abs(stepYaw) > remaining) stepYaw = Math.signum(stepYaw) * remaining;
         yaw += stepYaw;
      }

      // 3. Full lock: once on the hitbox the crosshair cannot be dragged off it.
      double[] locked = this.ftHardLock(eye, real, yaw, pitch, dist, frames);
      if (locked != null) yaw = locked[0];
      this.ftApplyQuantized(player, yaw - player.getYRot(), 0.0);
   }

   /**
    * Applies the turn in whole steps of the player's own mouse sensitivity, as real mouse input would. What does
    * not fit a step carries over to the next frame, so slow motions are not lost.
    */
   private void ftApplyQuantized(Player player, double dYaw, double dPitch) {
      if (!Double.isFinite(dYaw) || !Double.isFinite(dPitch)) return;
      dYaw += this.ftResidYaw;
      dPitch += this.ftResidPitch;
      float qYaw = RotationSensitivity.quantizeDelta((float)dYaw);
      float qPitch = RotationSensitivity.quantizeDelta((float)dPitch);
      this.ftResidYaw = dYaw - qYaw;
      this.ftResidPitch = dPitch - qPitch;
      if (qYaw != 0.0F) player.setYRot(player.getYRot() + qYaw);
      if (qPitch != 0.0F) player.setXRot(Mth.clamp(player.getXRot() + qPitch, -90.0F, 90.0F));
   }

   private boolean ftInFreeZone(double dist) {
      double free = this.ftFreeLook != null ? this.ftFreeLook.m_8768() : 1.0;
      // Small hysteresis so the aim does not flicker on and off at the border.
      this.ftFreeZone = free > 0.0 && dist <= (this.ftFreeZone ? free + 0.3 : free);
      if (this.ftFreeZone) this.ftLocked = false;
      return this.ftFreeZone;
   }

   /** 0 right at the free-look border, 1 from the hard-lock distance on. */
   private double ftAimScale(double dist) {
      double free = this.ftFreeLook != null ? this.ftFreeLook.m_8768() : 1.0;
      double lock = this.ftHardLock != null ? this.ftHardLock.m_8768() : 3.0;
      if (lock <= free) return 1.0;
      double t = Mth.clamp((dist - free) / (lock - free), 0.0, 1.0);
      return t * t * (3.0 - 2.0 * t);
   }

   private static AABB ftShrink(AABB real, double max, double fraction) {
      double smallest = Math.min(real.getXsize(), Math.min(real.getYsize(), real.getZsize()));
      return real.deflate(Math.min(max, smallest * fraction));
   }

   private static boolean ftRayOnBox(Vec3 eye, Vec3 dir, AABB box) {
      return box.contains(eye) || box.clip(eye, eye.add(dir.scale(eye.distanceTo(box.getCenter()) + 4.0))).isPresent();
   }

   /** Yaw (continuous with {@code yaw}) and pitch looking at {@code point}; null when the point is at the eye. */
   private static double[] ftRotationTo(Vec3 eye, Vec3 point, double yaw) {
      Vec3 delta = point.subtract(eye);
      double length = delta.length();
      if (length < 0.001) return null;
      double horizontal = Math.sqrt(delta.x * delta.x + delta.z * delta.z);
      double targetYaw = horizontal < 0.001 ? yaw : Math.toDegrees(Math.atan2(-delta.x, delta.z));
      double targetPitch = -Math.toDegrees(Math.asin(Mth.clamp(delta.y / length, -1.0, 1.0)));
      return new double[]{yaw + Mth.wrapDegrees(targetYaw - yaw), Mth.clamp(targetPitch, -90.0, 90.0)};
   }

   /** The point of {@code box} nearest to where the crosshair looks. */
   private static Vec3 ftNearestPoint(Vec3 eye, Vec3 dir, AABB box) {
      Vec3 probe = eye.add(dir.scale(Math.max(0.2, eye.distanceTo(box.getCenter()))));
      return new Vec3(
         Mth.clamp(probe.x, box.minX, box.maxX),
         Mth.clamp(probe.y, box.minY, box.maxY),
         Mth.clamp(probe.z, box.minZ, box.maxZ));
   }

   /** Rotation onto the point of {@code box} nearest to where the crosshair looks. */
   private static double[] ftRotationOntoBox(Vec3 eye, Vec3 dir, AABB box, double yaw) {
      return ftRotationTo(eye, ftNearestPoint(eye, dir, box), yaw);
   }

   /**
    * From the lock distance on, once the crosshair is on the hitbox it is held there. The pull back is fast but
    * spread over frames, so a strafing target does not make the camera jump. Null when nothing changes.
    */
   private double[] ftHardLock(Vec3 eye, AABB real, double yaw, double pitch, double dist, double frames) {
      double lock = this.ftHardLock != null ? this.ftHardLock.m_8768() : 3.0;
      if (dist < lock - (this.ftLocked ? 0.25 : 0.0)) {
         // Leaving the lock zone drops the lock, so coming back never snaps from wherever the camera is now.
         this.ftLocked = false;
         return null;
      }
      AABB box = ftShrink(real, 0.06, 0.25);
      Vec3 dir = getVec3dByFloatFloat((float)yaw, (float)pitch);
      if (ftRayOnBox(eye, dir, box)) {
         this.ftLocked = true;
         return null;
      }
      // Not caught yet: the pull brings the crosshair in first.
      if (!this.ftLocked) return null;
      double[] rot = ftRotationOntoBox(eye, dir, box, yaw);
      if (rot == null) return null;
      double dYaw = rot[0] - yaw;
      double dPitch = 0.0;
      if (Math.abs(dYaw) > FT_LOCK_RELEASE_ANGLE) {
         // A jump this large is a teleport, a respawned target or a hard flick, not the mouse slipping off.
         this.ftLocked = false;
         return null;
      }
      double k = 1.0 - Math.pow(0.45, frames);
      return new double[]{yaw + dYaw * k, pitch + dPitch * k};
   }

   @Override
   public void m_778() {
      lastWorld = f_11537.level;
      this.update11();
   }
}
