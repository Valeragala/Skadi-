package dev.dimasik.client.module.combat;

import com.mojang.authlib.GameProfile;
import dev.dimasik.client.module.Category;
import dev.dimasik.client.module.Module;
import dev.dimasik.client.setting.impl.CheckboxSetting;
import dev.dimasik.client.setting.impl.MultiChoiceSetting;
import dev.dimasik.client.setting.impl.SliderSetting;
import dev.dimasik.client.system.core.ModuleEntry;
import dev.dimasik.client.system.event.AhEvent2;
import dev.dimasik.client.system.event.AhEvent3;
import dev.dimasik.client.system.feature.AiTesterUtils;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.core.UUIDUtil;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;

/**
 * Спавнит клиентских ботов-болванчиков, которые бегают, стрейфят и прыгают вокруг игрока.
 * Нужен для записи семплов нейро-ауры (.neuro / .neurov2 start) без второго аккаунта:
 * бот существует только на клиенте, физику и поведение считает этот модуль.
 */
public final class NeuroTrain extends Module {
   private static final String NAME = "NeuroTrain";
   private static final String DESCRIPTION = "Спавнит бота, который бегает, стрейфит и прыгает — для обучения нейро-ауры";
   private static final String MODE_STRAFE = "Стрейф";
   private static final String MODE_CHAOS = "Хаос";
   private static final String MODE_BURST = "Рывки";
   private static final String MODE_STILL = "Стоять";
   private static final EquipmentSlot[] GEAR = new EquipmentSlot[]{
      EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND
   };

   private static final Set<Integer> BOT_IDS = ConcurrentHashMap.newKeySet();
   private static volatile boolean hidePackets = true;

   private final MultiChoiceSetting behaviour = new MultiChoiceSetting(
      "Поведение", new ModuleEntry(MODE_STRAFE), new ModuleEntry(MODE_CHAOS), new ModuleEntry(MODE_BURST), new ModuleEntry(MODE_STILL)
   );
   private final SliderSetting amount = new SliderSetting("Боты", 1.0F, 1.0F, 4.0F).m_828(1.0F);
   private final SliderSetting speed = new SliderSetting("Скорость", 0.22F, 0.05F, 0.4F).m_828(0.01F);
   private final SliderSetting gap = new SliderSetting("Дистанция", 3.5F, 1.5F, 6.0F).m_828(0.1F);
   private final SliderSetting jumpChance = new SliderSetting("Шанс прыжка", 35.0F, 0.0F, 100.0F).m_828(5.0F);
   private final SliderSetting flipChance = new SliderSetting("Смена направления", 40.0F, 0.0F, 100.0F).m_828(5.0F);
   private final CheckboxSetting sprint = new CheckboxSetting("Спринт", true);
   private final CheckboxSetting follow = new CheckboxSetting("Держаться рядом", true);
   private final CheckboxSetting gearCopy = new CheckboxSetting("Копировать экипировку", true);
   private final CheckboxSetting immortal = new CheckboxSetting("Бессмертие", true);
   private final CheckboxSetting silent = new CheckboxSetting("Не отправлять удары на сервер", true);

   private final AhEvent2<AhEvent3> tickListener = this::onTick;
   private final List<Bot> bots = new ArrayList<>();
   private final Random random = new Random();
   private ClientLevel world;
   private int nextId = -4096;

   public NeuroTrain() {
      super(NAME, DESCRIPTION, Category.COMBAT);
      this.m_795(
         this.behaviour, this.amount, this.speed, this.gap, this.jumpChance, this.flipChance,
         this.sprint, this.follow, this.gearCopy, this.immortal, this.silent
      );
   }

   /** Вызывается из ConnectionMixin: удары по клиентскому боту не должны уходить на сервер. */
   public static boolean isTrainingTarget(int entityId) {
      return hidePackets && BOT_IDS.contains(entityId);
   }

   @Override
   public void m_778() {
      hidePackets = this.silent.m_8768();
      if (f_11537.player == null || f_11537.level == null) {
         AiTesterUtils.m_6731("[NeuroTrain] Сначала зайди в мир.");
      } else {
         AiTesterUtils.m_6731("[NeuroTrain] Бот появится рядом. Он есть только на твоём клиенте — "
            + "удары по нему на сервер не уходят. Наводись и бей вручную, запись: .neurov2 start default.");
      }
      super.m_778();
   }

   @Override
   public void m_732() {
      this.despawnAll();
      super.m_732();
   }

   private void onTick(AhEvent3 event) {
      Minecraft mc = f_11537;
      hidePackets = this.silent.m_8768();
      if (mc.player == null || mc.level == null) {
         this.despawnAll();
         return;
      }

      if (this.world != mc.level) {
         this.despawnAll();
         this.world = mc.level;
      }

      this.bots.removeIf(bot -> {
         if (bot.entity.isRemoved()) {
            BOT_IDS.remove(bot.entity.getId());
            return true;
         }
         return false;
      });

      int wanted = Math.max(1, Math.round(this.amount.m_8768()));
      while (this.bots.size() > wanted) {
         this.despawn(this.bots.removeLast());
      }
      for (int index = this.bots.size(); index < wanted; index++) {
         this.bots.add(this.spawn(mc, index + 1));
      }

      for (Bot bot : this.bots) {
         this.drive(mc, bot);
      }
   }

   private Bot spawn(Minecraft mc, int index) {
      String name = NAME + index;
      // Оффлайн-UUID: иначе AntiBot в режиме Matrix примет своего же бота за бота античита.
      RemotePlayer entity = new RemotePlayer(mc.level, new GameProfile(UUIDUtil.createOfflinePlayerUUID(name), name));

      int id = this.nextId;
      while (mc.level.getEntity(id) != null) {
         id--;
      }
      this.nextId = id - 1;
      entity.setId(id);
      entity.setNoGravity(true);
      entity.setHealth(entity.getMaxHealth());
      this.placeNear(mc, entity);
      if (this.gearCopy.m_8768()) {
         this.copyGear(mc, entity);
      }

      mc.level.addEntity(entity);
      BOT_IDS.add(id);
      this.world = mc.level;
      return new Bot(entity);
   }

   private void drive(Minecraft mc, Bot bot) {
      RemotePlayer entity = bot.entity;
      LocalPlayer player = mc.player;

      if (this.immortal.m_8768()) {
         entity.setHealth(entity.getMaxHealth());
         entity.deathTime = 0;
      }
      if (this.gearCopy.m_8768() && entity.tickCount % 20 == 0) {
         this.copyGear(mc, entity);
      }

      Vec3 position = entity.position();
      double dx = player.getX() - position.x;
      double dz = player.getZ() - position.z;
      double flat = Math.sqrt(dx * dx + dz * dz);
      if (this.follow.m_8768() && (flat > 32.0 || Math.abs(player.getY() - position.y) > 12.0)) {
         this.placeNear(mc, entity);
         bot.velocity = Vec3.ZERO;
         return;
      }

      boolean still = this.behaviour.m_7568(MODE_STILL);
      boolean chaos = this.behaviour.m_7568(MODE_CHAOS);
      if (--bot.decision <= 0) {
         bot.decision = chaos ? 3 + this.random.nextInt(7) : 6 + this.random.nextInt(15);
         if (this.random.nextFloat() * 100.0F < this.flipChance.m_8768()) {
            bot.strafe = -bot.strafe;
         }
         bot.gap = Math.max(1.0F, this.gap.m_8768() + (this.random.nextFloat() - 0.5F) * 2.0F);
         bot.sprinting = this.sprint.m_8768() && this.random.nextFloat() < 0.75F;
         bot.burst = this.behaviour.m_7568(MODE_BURST) ? (this.random.nextFloat() < 0.5F ? 0.15F : 1.35F) : 1.0F;
         if (!still && entity.onGround() && this.random.nextFloat() * 100.0F < this.jumpChance.m_8768()) {
            bot.jump = true;
         }
      }

      double ux = flat > 1.0E-4 ? dx / flat : 0.0;
      double uz = flat > 1.0E-4 ? dz / flat : 0.0;
      double approach = Math.clamp(flat - bot.gap, -1.0, 1.0);
      double side = bot.strafe + (chaos ? (this.random.nextFloat() - 0.5F) * 0.8 : 0.0);
      double wishX = -uz * side + ux * approach;
      double wishZ = ux * side + uz * approach;
      double length = Math.sqrt(wishX * wishX + wishZ * wishZ);
      double wanted = still ? 0.0 : this.speed.m_8768() * (bot.sprinting ? 1.0 : 0.62) * bot.burst;
      if (length > 1.0E-4) {
         wishX = wishX / length * wanted;
         wishZ = wishZ / length * wanted;
      } else {
         wishX = 0.0;
         wishZ = 0.0;
      }

      double vx = bot.velocity.x + (wishX - bot.velocity.x) * 0.3;
      double vz = bot.velocity.z + (wishZ - bot.velocity.z) * 0.3;
      double vy = entity.onGround() ? 0.0 : bot.velocity.y;
      vy = Math.max(-3.0, (vy - 0.08) * 0.98);
      if (entity.onGround() && bot.jump) {
         bot.jump = false;
         vy = 0.42;
         vx += wishX * 0.8;
         vz += wishZ * 0.8;
      }

      entity.move(MoverType.SELF, new Vec3(vx, vy, vz));
      if (entity.verticalCollision) {
         vy = 0.0;
      }
      if (entity.horizontalCollision) {
         bot.strafe = -bot.strafe;
         vx *= 0.3;
         vz *= 0.3;
         if (entity.onGround()) {
            bot.jump = true;
         }
      }
      bot.velocity = new Vec3(vx, vy, vz);
      entity.setDeltaMovement(bot.velocity);

      Vec3 look = player.getEyePosition().subtract(entity.getEyePosition());
      float yaw = (float)Math.toDegrees(Math.atan2(-look.x, look.z));
      float pitch = (float)-Math.toDegrees(Math.atan2(look.y, Math.hypot(look.x, look.z)));
      entity.setYRot(yaw);
      entity.setXRot(Math.clamp(pitch, -90.0F, 90.0F));
      entity.setYHeadRot(yaw);
      entity.yHeadRot = yaw;
      entity.yBodyRot = yaw;
      entity.setSprinting(bot.sprinting && Math.hypot(vx, vz) > 0.08);
   }

   private void placeNear(Minecraft mc, RemotePlayer entity) {
      LocalPlayer player = mc.player;
      double angle = this.random.nextDouble() * Math.PI * 2.0;
      double radius = Math.max(2.0, this.gap.m_8768());
      entity.snapTo(
         player.getX() + Math.cos(angle) * radius,
         player.getY(),
         player.getZ() + Math.sin(angle) * radius,
         player.getYRot() + 180.0F,
         0.0F
      );
      entity.setOldPosAndRot();
   }

   private void copyGear(Minecraft mc, RemotePlayer entity) {
      LocalPlayer player = mc.player;
      for (EquipmentSlot slot : GEAR) {
         entity.setItemSlot(slot, player.getItemBySlot(slot).copy());
      }
   }

   private void despawn(Bot bot) {
      BOT_IDS.remove(bot.entity.getId());
      if (!bot.entity.isRemoved()) {
         bot.entity.remove(RemovalReason.DISCARDED);
      }
   }

   private void despawnAll() {
      for (Bot bot : this.bots) {
         this.despawn(bot);
      }
      this.bots.clear();
      BOT_IDS.clear();
      this.world = null;
   }

   private static final class Bot {
      private final RemotePlayer entity;
      private Vec3 velocity = Vec3.ZERO;
      private int strafe = 1;
      private int decision;
      private float gap = 3.5F;
      private float burst = 1.0F;
      private boolean sprinting = true;
      private boolean jump;

      private Bot(RemotePlayer entity) {
         this.entity = entity;
      }
   }
}
