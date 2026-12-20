package dev.dimasik.client.system.chat;

import dev.dimasik.client.system.combat.AimAssistEvent;
import dev.dimasik.client.system.combat.AimAssistUtils2;
import dev.dimasik.client.system.combat.AimbotComponent5;
import dev.dimasik.client.system.core.MinecraftContext;
import dev.dimasik.client.system.graphics.TextureSession;
import dev.dimasik.client.system.graphics.TextureUtils;
import dev.dimasik.client.system.inventory.ArmorDurabilityUtils;
import dev.dimasik.client.system.inventory.ArrowsUtils2;
import dev.dimasik.client.system.inventory.AutoThrowUtils;
import dev.dimasik.client.system.ui.ThemeColorRole;
import dev.dimasik.client.system.ui.ThemeEditor;
import dev.dimasik.client.system.visual.AmbienceUtils;
import dev.dimasik.client.system.world.EntityComponent16;

import com.mojang.blaze3d.textures.GpuTextureView;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.Map.Entry;
import java.util.function.Function;
import lombok.Generated;
import net.minecraft.ChatFormatting;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.Holder;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import java.util.UUID;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.PlayerTeam;
import org.joml.Vector2f;
import org.joml.Vector4f;
import org.joml.Vector4i;

public final class FriendComponent3 implements MinecraftContext {
   private static final long f_12003 = 1000L;
   private static final long f_12004 = 50L;
   private static final long f_12005 = 250L;
   private static final Vector4f f_12006 = new Vector4f(FriendComponent3.f_12103);
   private static final Vector4f f_12007 = new Vector4f(FriendComponent3.f_12104);
   private static final Vector4i f_12008 = new Vector4i(-1);
   private static final EquipmentSlot[] f_12009 = new EquipmentSlot[]{
      EquipmentSlot.OFFHAND, EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND
   };
   private static final Comparator<FriendComponent3.icKfTjIMpkCANDhB> f_12010 = Comparator.comparingDouble(var0 -> -var0.f_11997.f_11968);
   private static final float f_12011 = 26.0F;
   private static final float f_12012 = 22.0F;
   private static final float f_12013 = 24.0F;
   private static final float f_12014 = 28.0F;
   private static final int f_12015 = AmbienceUtils.m_2303(64, 255, 64, FriendComponent3.f_12105);
   private final Function<Entity, EntityComponent16> f_12016;
   private final Map<UUID, EquipmentMemory> equipment = new HashMap<>();

   private static final class EquipmentMemory {
      private static final long TTL = 300_000L;
      private final ItemStack[] items = new ItemStack[f_12009.length];
      private final long[] seen = new long[f_12009.length];
      private long lastUpdate;
      private long visibleSince;

      EquipmentMemory(long now) {
         this.lastUpdate = now;
      }

      void observe(Player player, long now) {
         Boolean visible = null;
         for (int i = 0; i < items.length; i++) {
            ItemStack live = player.getItemBySlot(f_12009[i]);
            if (!live.isEmpty()) {
               if (items[i] == null || !ItemStack.matches(live, items[i])) {
                  items[i] = live.copy();
               }
               seen[i] = lastUpdate = now;
            } else if (items[i] != null) {
               // Allow equipment packets to catch up when a player reappears.
               if (visible == null) {
                  visible = f_11537.player.hasLineOfSight(player);
                  if (!visible) visibleSince = 0;
                  else if (visibleSince == 0) visibleSince = now;
               }
               if (now - seen[i] >= TTL || (visible && now - Math.max(visibleSince, seen[i]) >= 750L)) {
                  items[i] = null;
               }
            }
         }
      }
   }

   private final Map<Integer, FriendComponent3.icKfTjIMpkCANDhB> f_12017 = new HashMap<>();
   private final List<FriendComponent3.icKfTjIMpkCANDhB> f_12018 = new ArrayList<>();
   private long f_12019;
   private FriendComponent3.RX6hlk9wrwH9Qtlb f_12020;
   private ClientLevel f_12021;
   private static final float f_12022 = 0.001F;
   private static final float f_12023 = 0.001F;
   private static final float f_12024 = 0.001F;
   private static final long f_12025 = 50L;
   private static final float f_12026 = 100.0F;
   private static final float f_12027 = 0.5F;
   private static final float f_12028 = 256.0F;
   private static final float f_12029 = 0.5F;
   private static final float f_12030 = 26.0F;
   private static final float f_12031 = 24.0F;
   private static final float f_12032 = 18.0F;
   private static final float f_12033 = 26.0F;
   private static final float f_12034 = 0.001F;
   private static final float f_12035 = 0.5F;
   private static final float f_12036 = 0.5F;
   private static final float f_12037 = 7.0F;
   private static final float f_12038 = 7.0F;
   private static final float f_12039 = 0.22F;
   private static final float f_12040 = 5.0F;
   private static final float f_12041 = 4.0F;
   private static final String f_12042 = "N";
   private static final float f_12043 = 3.5F;
   private static final float f_12044 = 7.5F;
   private static final float f_12045 = 6.0F;
   private static final float f_12046 = 6.0F;
   private static final float f_12047 = 8.0F;
   private static final String f_12048 = "E";
   private static final float f_12049 = 5.0F;
   private static final float f_12050 = 3.0F;
   private static final float f_12051 = 6.0F;
   private static final float f_12057 = 0.5F;
   private static final float f_12058 = 11.0F;
   private static final float f_12059 = 22.0F;
   private static final float f_12060 = 4.0F;
   private static final float f_12061 = 5.0F;
   private static final float f_12062 = 3.0F;
   private static final float f_12063 = 28.0F;
   private static final float f_12064 = 24.0F;
   private static final float f_12065 = 0.5F;
   private static final float f_12066 = 24.0F;
   private static final float f_12067 = 6.0F;
   private static final float f_12068 = 28.0F;
   private static final float f_12069 = 24.0F;
   private static final float f_12070 = 24.0F;
   private static final float f_12071 = 12.0F;
   private static final float f_12072 = 12.0F;
   private static final float f_12073 = 10.0F;
   private static final double f_12074 = 255.0;
   private static final float f_12075 = 0.5F;
   private static final float f_12076 = 10.0F;
   private static final float f_12077 = 18.0F;
   private static final String f_12078 = "E";
   private static final float f_12080 = 5.0F;
   private static final float f_12081 = 6.0F;
   private static final float f_12082 = 8.0F;
   private static final float f_12083 = 3.0F;
   private static final float f_12084 = 5.0F;
   private static final float f_12087 = 26.0F;
   private static final long f_12088 = 50L;
   private static final long f_12089 = 250L;
   private static final long f_12090 = 250L;
   private static final String f_12091 = " / ";
   private static final float f_12092 = 10.0F;
   private static final float f_12093 = 10.0F;
   private static final float f_12094 = 1.2F;
   private static final float f_12095 = 1.2F;
   private static final double f_12096 = 0.25;
   private static final double f_12097 = 0.25;
   private static final float f_12098 = 26.0F;
   private static final float f_12099 = 26.0F;
   private static final String f_12100 = "Sh";
   private static final String f_12101 = "Pr";
   private static final float f_12102 = 0.001F;
   private static final float f_12103 = 5.0F;
   private static final float f_12104 = 0.125F;
   private static final double f_12105 = 255.0;
   private static final float ITEM_ICON_SIZE = 16.0F;
   private static final float ITEM_ICON_GAP = 4.0F;

   private long stackLastNanos;
   private static final int STACK_MAX_ITEMS = 48;
   private static final float STACK_STEP = 24.0F;
   private static final float STACK_BASE_OFFSET = 11.0F;

   /**
    * Теги предметов в одной куче накладывались друг на друга. Раскладываем их столбиком:
    * первый (по id, чтобы порядок не прыгал) остаётся на месте, остальные поднимаются вверх,
    * пока не перестанут пересекаться с уже расставленными. Смещение плавно доезжает до цели.
    */
   private void stackItemTags() {
      long now = System.nanoTime();
      float dt = this.stackLastNanos == 0L ? 0.0F : Math.min((float)(now - this.stackLastNanos) / 1.0E9F, 0.1F);
      this.stackLastNanos = now;
      float ease = 1.0F - (float)Math.exp(-dt * 18.0F);

      // f_12018 отсортирован от дальних к ближним: берём ближайшие STACK_MAX_ITEMS предметов
      List<FriendComponent3.RX6hlk9wrwH9Qtlb> items = new ArrayList<>();
      for (FriendComponent3.icKfTjIMpkCANDhB entry : this.f_12018) {
         FriendComponent3.RX6hlk9wrwH9Qtlb state = entry.f_11997;
         if (state.f_11973 && state.f_11972.m_9601().m_8768()) {
            items.add(state);
         }
      }

      int skip = Math.max(0, items.size() - STACK_MAX_ITEMS);
      for (int i = 0; i < skip; i++) {
         items.get(i).stackShift = 0.0F;
      }

      List<FriendComponent3.RX6hlk9wrwH9Qtlb> considered = new ArrayList<>(items.subList(skip, items.size()));
      considered.sort(Comparator.comparingInt(state -> state.f_11957));

      int n = considered.size();
      float[] placedX0 = new float[n];
      float[] placedX1 = new float[n];
      float[] placedY = new float[n];

      for (int i = 0; i < n; i++) {
         FriendComponent3.RX6hlk9wrwH9Qtlb state = considered.get(i);
         float x0 = state.f_11980 - state.f_11966 * 0.5F;
         float x1 = x0 + state.f_11966;
         float baseY = state.f_11981 - STACK_BASE_OFFSET;
         float y = baseY;

         for (int pass = 0; pass <= i; pass++) {
            boolean moved = false;
            for (int j = 0; j < i; j++) {
               if (x0 < placedX1[j] && x1 > placedX0[j] && Math.abs(y - placedY[j]) < STACK_STEP) {
                  y = placedY[j] - STACK_STEP;
                  moved = true;
               }
            }

            if (!moved) {
               break;
            }
         }

         placedX0[i] = x0;
         placedX1[i] = x1;
         placedY[i] = y;

         float target = baseY - y;
         if (!state.stackReady) {
            state.stackReady = true;
            state.stackShift = target;
         } else {
            state.stackShift += (target - state.stackShift) * ease;
         }
      }
   }

   private void m_4309(FriendComponent3.RX6hlk9wrwH9Qtlb var1, LivingEntity var2) {
      EntityComponent16 var3 = var1.f_11972;
      boolean var4 = var3.m_9601().m_8768();
      FriendComponent3.fYnboxEZOKR955Tf var5 = var4
         ? this.m_4312(var1, var2)
         : new FriendComponent3.fYnboxEZOKR955Tf(var1.f_11980, var1.f_11981, 0.0F, 0.0F);
      if (var3.m_9617() != null) {
         float var6 = var4 ? var5.y : var1.f_11981;
         this.m_4320(var1, var2, var6);
      }
   }

   private boolean m_4310(String var1, int var2) {
      return var1.equalsIgnoreCase(f_12100) && var2 > 5 || var1.equalsIgnoreCase(f_12101) && var2 > 4;
   }

   private boolean m_4311(Entity var1) {
      return var1 == f_11537.player && f_11537.options.getCameraType().isFirstPerson();
   }

   public FriendComponent3(Function<Entity, EntityComponent16> var1) {
      this.f_12016 = var1;
   }

   private FriendComponent3.fYnboxEZOKR955Tf m_4312(FriendComponent3.RX6hlk9wrwH9Qtlb var1, LivingEntity var2) {
      FriendComponent3.eumg7bFVzScVOdhZ var3 = var1.f_11962;
      if (var3 == null) {
         var1.f_11962 = var3 = this.m_4319(var1);
      }

      float var4 = var1.f_11980 - var3.width * f_12035;
      float var5 = var1.f_11981 - var3.height * f_12036;
      int var6 = ThemeEditor.m_3820(ThemeColorRole.MAIN);
      int var7 = ThemeEditor.m_3820(ThemeColorRole.WINDOW_TEXT);
      int var8 = var1.m_4295() ? f_12015 : var6;
      boolean simple = var1.f_11972.simpleTag();
      float inset = simple ? 2.0F : 0.0F;
      float top = var5 + inset;
      float height = var3.height - 2 * inset;
      if (simple) {
         ArrowsUtils2.m_5199(var4, top, var3.width, height, 4, 0xDA10141C);
         var7 = var1.f_11989 <= 6 ? 0xFFFF737D : var1.f_11989 <= 12 ? 0xFFFFCB70 : 0xFF79E9AD;
         var8 = var7;
      } else {
         ArrowsUtils2.m_5215(var4, var5, var3.width, var3.height, f_12037);
      }
      if (var1.m_4295()) {
         ArrowsUtils2.m_5199(var4, top, var3.width, height, simple ? 4 : f_12038, AmbienceUtils.m_2306(f_12015, f_12039));
      }

      float var9 = var4 + f_12040;
      GpuTextureView var10 = var1.f_11963;
      if (var2 instanceof Player && var10 != null && !var10.isClosed()) {
         ArrowsUtils2.m_5209(var9, var5 + f_12041, var3.headSize, var3.headSize, f_12006, f_12007, f_12008, var10);
      } else {
         this.m_4326(f_12042, var9 + f_12043, var5 + f_12044, var3.iconSize, var6);
      }

      var9 += var3.headSize + f_12045;
      this.m_4328(var1.f_11976, var9, var5 + f_12046, var3.fontSize, -1);
      var9 += var3.nameWidth + f_12047;
      this.m_4326(f_12048, var9, var5 + f_12049, var3.healthIconSize, var8);
      var9 += var3.healthIconWidth + f_12050;
      this.m_4331(var1.f_11977, var9, var5 + f_12051, var3.fontSize, var7);
      var9 += var3.healthWidth;

      return new FriendComponent3.fYnboxEZOKR955Tf(var4, top, var3.width, height);
   }

   private boolean m_4313(FriendComponent3.RX6hlk9wrwH9Qtlb var1, float var2) {
      Entity var3 = var1.f_11971;
      double var4 = var3.xo + (var3.getX() - var3.xo) * var2;
      double var6 = var3.yo + (var3.getY() - var3.yo) * var2;
      double var8 = var3.zo + (var3.getZ() - var3.zo) * var2;
      if (var3 instanceof ItemEntity) {
         var1.m_4267(var4, var6 + var3.getBbHeight() * f_12094, var8);
         Vector2f var11 = AimAssistUtils2.m_2689(new Vec3(var4, var6 + var3.getBbHeight() * f_12095, var8), false);
         if (var11 == null) {
            return false;
         }

         var1.f_11980 = var11.x;
         var1.f_11981 = var11.y;
         var1.f_11974 = true;
         return true;
      } else {
         var1.m_4267(var4, var6 + var3.getBbHeight() + f_12096, var8);
         Vector2f var10 = AimAssistUtils2.m_2689(new Vec3(var4, var6 + var3.getBbHeight() + f_12097, var8), true);
         if (var10 == null) {
            return false;
         }

         var1.f_11980 = var10.x;
         var1.f_11981 = var10.y - f_12098;
         var1.f_11974 = true;
         return true;
      }
   }

   private boolean m_4314(EntityComponent16 var1) {
      return var1.m_9601().m_8768() ? true : var1.m_9617() != null && var1.m_9617().m_8768();
   }

   private void m_4315(FriendComponent3.ntP9l68AsaBJT5VY var1, float var2, float var3) {
      float var4 = var3;

      for (FriendComponent3.in84jWdYsZmcFqaA var6 : var1.f_12001) {
         int var7 = var6.overLevelled ? AmbienceUtils.m_2303(212, 78, 74, f_12074) : ThemeEditor.m_3820(ThemeColorRole.WINDOW_TEXT);
         ArrowsUtils2.m_5186(ArmorDurabilityUtils.m_9588(), var6.text, var2 - var6.width * f_12075, var4, 10, var7);
         var4 -= f_12076;
      }
   }

   private float m_4316(Component var1, int var2) {
      float[] var3 = new float[]{0.0F};
      var1.visit((var2x, var3x) -> {
         var3[0] += ArmorDurabilityUtils.m_9588().m_7383().m_2157(var3x, var2, 0.0F);
         return Optional.empty();
      }, Style.EMPTY);
      return var3[0];
   }

   private Component m_4317(LivingEntity var1) {
      if (var1 instanceof Player var2 && NameProtectComponent.m_993()) {
         String var3 = var2.getGameProfile().name();
         String var4 = NameProtectComponent.m_997(var2);
         boolean var5 = f_11537.player != null && Objects.equals(var2.getUUID(), f_11537.player.getUUID());
         if (!Objects.equals(var3, var4)) {
            MutableComponent var6 = Component.literal(var4).setStyle(var2.getName().getStyle());
            MutableComponent var7 = PlayerTeam.formatNameForTeam(var2.getTeam(), var6);
            return (Component)(var5 ? NameProtectComponent.m_931(var7) : var7);
         } else {
            return var5 ? NameProtectComponent.m_931(var2.getDisplayName()) : var2.getDisplayName();
         }
      } else {
         return NameProtectComponent.m_933(var1.getDisplayName());
      }
   }

   private void m_4318(FriendComponent3.RX6hlk9wrwH9Qtlb var1, LivingEntity var2, boolean var3) {
      if (var1.f_11972.m_9617() != null && var1.f_11972.m_9617().m_8768()) {
         boolean var4 = var1.f_11972.m_9622() != null && var1.f_11972.m_9622().m_8768();
         var1.f_11958.clear();
         var1.f_11967 = 0.0F;

         EquipmentMemory memory = var2 instanceof Player && var1 != this.f_12020 && var2 != f_11537.player && var2.isAlive()
            ? this.equipment.get(var2.getUUID()) : null;
         for (int var5 = 0; var5 < f_12009.length; var5++) {
            ItemStack var6 = var2.getItemBySlot(f_12009[var5]);
            if (var6.isEmpty() && memory != null && memory.items[var5] != null) {
               var6 = memory.items[var5];
            }
            FriendComponent3.ntP9l68AsaBJT5VY var7 = var1.f_11959[var5];
            if (var7 == null) {
               var1.f_11959[var5] = var7 = new FriendComponent3.ntP9l68AsaBJT5VY();
            }

            if (!ItemStack.matches(var6, var7.f_11999)) {
               var7.f_11999 = var6.copy();
               var7.f_12002 = false;
            }

            if (!var6.isEmpty()) {
               var1.f_11958.add(var7.f_11999);
               if (var4) {
                  if (!var7.f_12002 || var3) {
                     var7.f_12001 = this.m_4333(var7.f_11999);
                     var7.f_12002 = true;
                  }

                  var1.f_11967 = Math.max(var1.f_11967, var7.f_12001.size() * f_12093);
               }
            }
         }
      }
   }

   private FriendComponent3.eumg7bFVzScVOdhZ m_4319(FriendComponent3.RX6hlk9wrwH9Qtlb var1) {
      byte var2 = 12;
      byte var3 = 13;
      byte var4 = 14;
      float var5 = f_12077;
      float var6 = this.m_4316(var1.f_11976, var2);
      float var7 = ArmorDurabilityUtils.m_9588().m_7383().m_2157(var1.f_11977, var2, 0.0F);
      float var9 = ArmorDurabilityUtils.m_9591().m_7383().m_2157(f_12078, var3, 0.0F);
      float var11 = f_12080 + var5 + f_12081 + var6 + f_12082 + var9 + f_12083 + var7 + f_12084;

      var1.f_11979 = var6;
      return new FriendComponent3.eumg7bFVzScVOdhZ(var11, f_12087, var2, var3, var4, var5, var6, var7, var9);
   }

   private void m_4320(FriendComponent3.RX6hlk9wrwH9Qtlb var1, LivingEntity var2, float var3) {
      EntityComponent16 var4 = var1.f_11972;
      boolean var5 = var4.m_9617() != null && var4.m_9617().m_8768();
      if (var5) {
         if (!var1.f_11958.isEmpty()) {
            float var6 = (var1.f_11958.size() - 1) * f_12063 + f_12064;
            float var7 = var1.f_11980 - var6 * f_12065;
            float var8 = var3 - f_12066 - f_12067;
            boolean var9 = var4.m_9622() != null && var4.m_9622().m_8768();
            int var10 = 0;

            for (FriendComponent3.ntP9l68AsaBJT5VY var14 : var1.f_11959) {
               if (var14 != null && !var14.f_11999.isEmpty()) {
                  float var15 = var7 + var10++ * f_12068;
                  ArrowsUtils2.m_5206(var15, var8, f_12069, f_12070, var14.f_11999, true, var14.f_12000);
                  if (var9) {
                     this.m_4315(var14, var15 + f_12071, var8 - f_12072);
                  }
               }
            }
         }
      }
   }

   private void m_4321(long var1) {
      if (var1 >= this.f_12019) {
         this.f_12019 = var1 + f_12025;

         for (FriendComponent3.icKfTjIMpkCANDhB var4 : this.f_12017.values()) {
            var4.f_11998 = false;
         }

         this.equipment.values().removeIf(memory -> var1 - memory.lastUpdate >= EquipmentMemory.TTL);
         for (Entity var8 : f_11537.level.entitiesForRendering()) {
            if (var8 instanceof Player player && player != f_11537.player && !player.isRemoved()) {
               if (player.isAlive()) {
                  this.equipment.computeIfAbsent(player.getUUID(), id -> new EquipmentMemory(var1)).observe(player, var1);
               } else {
                  this.equipment.remove(player.getUUID());
               }
            }
            EntityComponent16 var5 = this.f_12016.apply(var8);
            if (var5 != null && var5.m_9635().m_8768() && this.m_4314(var5) && !var8.isRemoved() && !this.m_4311(var8)) {
               FriendComponent3.icKfTjIMpkCANDhB var6 = this.f_12017.get(var8.getId());
               if (var6 == null || var6.f_11997.f_11971 != var8) {
                  var6 = new FriendComponent3.icKfTjIMpkCANDhB(new FriendComponent3.RX6hlk9wrwH9Qtlb(var8));
                  this.f_12017.put(var8.getId(), var6);
               }

               var6.f_11998 = true;
               var6.f_11997.f_11972 = var5;
            }
         }
      }
   }

   private void m_4322(FriendComponent3.RX6hlk9wrwH9Qtlb var1) {
      if (var1.f_11972.m_9601().m_8768()) {
         float var2 = var1.f_11966;
         float var3 = var1.f_11980 - var2 * f_12057;
         float var4 = var1.f_11981 - f_12058 - var1.stackShift;
         ArrowsUtils2.m_5215(var3, var4, var2, f_12059, f_12060);
         float var5 = var3 + f_12061;
         if (!var1.f_11964.isEmpty()) {
            ArrowsUtils2.m_5206(var5 - 1.0F, var4 + (f_12059 - ITEM_ICON_SIZE) * 0.5F, ITEM_ICON_SIZE, ITEM_ICON_SIZE, var1.f_11964, false, var1.f_11978);
            var5 += ITEM_ICON_SIZE + ITEM_ICON_GAP - 1.0F;
         }

         ArrowsUtils2.m_5192(
            ArmorDurabilityUtils.m_9588(),
            var1.f_11965,
            var5,
            var4 + f_12062,
            12,
            ThemeEditor.m_3820(ThemeColorRole.WINDOW_TEXT)
         );
      }
   }

   private void m_4323(FriendComponent3.RX6hlk9wrwH9Qtlb var1) {
      if (var1.f_11971 instanceof LivingEntity var2) {
         this.m_4309(var1, var2);
      } else {
         if (var1.f_11971 instanceof ItemEntity) {
            this.m_4322(var1);
         }
      }
   }

   private void m_4324(FriendComponent3.RX6hlk9wrwH9Qtlb var1, long var2) {
      Language var4 = Language.getInstance();
      boolean var5 = var1.f_11960 != var4;
      boolean var6 = NameProtectComponent.m_993();
      boolean var7 = var6 != var1.f_11961;
      if (var5 || var7 || var2 >= var1.f_11969) {
         var1.f_11960 = var4;
         var1.f_11961 = var6;
         if (var5) {
            for (FriendComponent3.ntP9l68AsaBJT5VY var11 : var1.f_11959) {
               if (var11 != null) {
                  var11.f_12002 = false;
               }
            }
         }

         var1.f_11969 = var2 + f_12088;
         Entity var14 = var1.f_11971;
         if (var14 instanceof LivingEntity var16) {
            if (var1.f_11972.m_9601().m_8768()) {
               boolean var18 = var5 || var7 || var1.f_11962 == null;
               if (var18 || var2 >= var1.f_11970) {
                  var1.f_11970 = var2 + f_12089;
                  Component var20 = this.m_4317(var16);
                  var18 |= !var1.f_11976.equals(var20);
                  var1.f_11976 = var20;
                  var1.f_11963 = var16 instanceof Player ? TextureUtils.m_1608(var16) : null;
               }

               int var21 = Math.max(0, Math.round(AutoThrowUtils.m_6757(var16)));
               if (var21 != var1.f_11989 || var1.f_11977.isEmpty()) {
                  var1.f_11989 = var21;
                  var1.f_11977 = Integer.toString(var21);
                  var18 = true;
               }

               if (var18) {
                  var1.f_11962 = this.m_4319(var1);
               }
            }

            this.m_4318(var1, var16, var5);
         } else {
            if (var14 instanceof ItemEntity var15) {
               ItemStack var17 = var15.getItem();
               if (var5 || var7 || var2 >= var1.f_11970 || !ItemStack.matches(var17, var1.f_11964)) {
                  var1.f_11970 = var2 + f_12090;
                  var1.f_11964 = var17.copy();
                  var1.f_11976 = NameProtectComponent.m_933(var17.getHoverName());
                  var1.f_11990 = var17.getCount();
                  MutableComponent var19 = var1.f_11976.copy();
                  if (var1.f_11990 > 1) {
                     var19.append(Component.literal(f_12091).setStyle(Style.EMPTY.withColor(ChatFormatting.DARK_GRAY)));
                     var19.append(Component.literal(var1.f_11990 + "").setStyle(Style.EMPTY.withColor(ChatFormatting.RED)));
                  }

                  var1.f_11965 = var19;
                  var1.f_11966 = AimbotComponent5.m_4847(ArmorDurabilityUtils.m_9588(), var19.getString(), 12) + f_12092
                     + (var17.isEmpty() ? 0.0F : ITEM_ICON_SIZE + ITEM_ICON_GAP - 1.0F);
               }
            }
         }
      }
   }

   public void m_4325(AimAssistEvent var1) {
      if (f_11537.level != null && f_11537.player != null && var1.m_6083() != null) {
         if (this.f_12021 != f_11537.level) {
            this.m_4335();
            this.f_12021 = f_11537.level;
         }

         long var2 = System.currentTimeMillis();
         float var4 = f_11537.getDeltaTracker().getGameTimeDeltaPartialTick(true);
         this.m_4321(var2);
         this.f_12018.clear();
         Vec3 var5 = f_11537.gameRenderer.mainCamera().position();
         Iterator var6 = this.f_12017.values().iterator();

         while (var6.hasNext()) {
            FriendComponent3.icKfTjIMpkCANDhB var7 = (FriendComponent3.icKfTjIMpkCANDhB)var6.next();
            FriendComponent3.RX6hlk9wrwH9Qtlb var8 = var7.f_11997;
            if (this.m_4311(var8.f_11971)) {
               var8.m_4303();
               if (!var7.f_11998) {
                  var6.remove();
               }
            } else {
               boolean var9 = var7.f_11998 && this.m_4338(var8.f_11971) && var8.f_11972.m_9635().m_8768() && this.m_4314(var8.f_11972);
               boolean var10 = var9 && this.m_4313(var8, var4);
               var8.m_4268(var10, var2);
               var8.m_4299(var2);
               if (!var10 && var8.f_11982 > f_12022 && var8.f_11985) {
                  this.m_4334(var8);
               }

               if (var8.f_11982 > f_12023 && var8.f_11974 && this.m_4327(var8)) {
                  this.m_4324(var8, var2);
                  double var11 = var8.f_11986 - var5.x;
                  double var13 = var8.f_11987 - var5.y;
                  double var15 = var8.f_11988 - var5.z;
                  var8.f_11968 = var11 * var11 + var13 * var13 + var15 * var15;
                  this.f_12018.add(var7);
               }

               if (!var7.f_11998 && var8.f_11982 <= f_12024) {
                  var6.remove();
               }
            }
         }

         if (!this.f_12018.isEmpty()) {
            this.f_12018.sort(f_12010);
            this.stackItemTags();
            AimbotComponent5.m_4871();
            float var25 = AimbotComponent5.m_4821();
            ArrowsUtils2.m_5207();
            ArrowsUtils2.m_5201(ArmorDurabilityUtils.m_9588(), ArmorDurabilityUtils.m_9591());

            try {
               for (FriendComponent3.icKfTjIMpkCANDhB var27 : this.f_12018) {
                  FriendComponent3.RX6hlk9wrwH9Qtlb var28 = var27.f_11997;
                  float var29 = AimbotComponent5.m_4821();
                  AimbotComponent5.m_4864(var29 * var28.f_11982);

                  try {
                     this.m_4323(var28);
                  } finally {
                     AimbotComponent5.m_4864(var29);
                  }
               }
            } finally {
               AimbotComponent5.m_4864(var25);
               ArrowsUtils2.m_5193(ArmorDurabilityUtils.m_9588(), ArmorDurabilityUtils.m_9591());
            }
         }
      } else {
         this.m_4335();
      }
   }

   private void m_4326(String var1, float var2, float var3, int var4, int var5) {
      ArrowsUtils2.m_5186(ArmorDurabilityUtils.m_9591(), var1, var2, var3, var4, var5);
   }

   private boolean m_4327(FriendComponent3.RX6hlk9wrwH9Qtlb var1) {
      float var2 = Math.max(f_12026, var1.f_11973 ? var1.f_11966 * f_12027 : (var1.f_11962 == null ? f_12028 : var1.f_11962.width * f_12029));
      float var3 = var1.f_11981 - f_12030 - f_12031 - f_12032 - var1.f_11967;
      return var1.f_11980 + var2 >= 0.0F
         && var1.f_11980 - var2 <= f_11537.getWindow().getScreenWidth()
         && var1.f_11981 + f_12033 >= 0.0F
         && var3 <= f_11537.getWindow().getScreenHeight();
   }

   private void m_4328(Component var1, float var2, float var3, int var4, int var5) {
      ArrowsUtils2.m_5192(ArmorDurabilityUtils.m_9588(), var1, var2, var3, var4, var5);
   }

   private void m_4331(String var1, float var2, float var3, int var4, int var5) {
      ArrowsUtils2.m_5186(ArmorDurabilityUtils.m_9588(), var1, var2, var3, var4, var5);
   }

   public boolean m_4332(Entity var1) {
      FriendComponent3.icKfTjIMpkCANDhB var2 = var1 == null ? null : this.f_12017.get(var1.getId());
      return var2 != null && var2.f_11997.f_11982 > f_12102;
   }

   private List<FriendComponent3.in84jWdYsZmcFqaA> m_4333(ItemStack var1) {
      Set var2 = EnchantmentHelper.getEnchantmentsForCrafting(var1).entrySet();
      if (var2.isEmpty()) {
         return List.of();
      }

      ArrayList var3 = new ArrayList(var2);
      var3.sort(Entry.comparingByValue(Comparator.reverseOrder()));
      ArrayList var4 = new ArrayList(var3.size());

      for (Object var6Obj : var3) {
         Entry var6 = (Entry) var6Obj;
         String var7 = Enchantment.getFullname((Holder)var6.getKey(), (Integer)var6.getValue()).getString();
         String var8 = var7.substring(0, Math.min(2, var7.length()));
         String var9 = var8 + var6.getValue();
         float var10 = ArmorDurabilityUtils.m_9588().m_7383().m_2157(var9, f_12073, 0.0F);
         var4.add(new FriendComponent3.in84jWdYsZmcFqaA(var9, var10, this.m_4310((String)var8, (Integer)var6.getValue())));
      }

      return var4;
   }

   private void m_4334(FriendComponent3.RX6hlk9wrwH9Qtlb var1) {
      Vector2f var2 = AimAssistUtils2.m_2689(new Vec3(var1.f_11986, var1.f_11987, var1.f_11988), !var1.f_11973);
      if (var2 == null) {
         var1.f_11974 = false;
      } else {
         var1.f_11980 = var2.x;
         var1.f_11981 = var2.y - (var1.f_11973 ? 0.0F : f_12099);
         var1.f_11974 = true;
      }
   }

   public void m_4335() {
      this.equipment.clear();
      this.f_12017.clear();
      this.f_12018.clear();
      this.f_12019 = 0L;
      this.f_12020 = null;
      this.f_12021 = null;
   }

   public void m_4336(Entity var1, EntityComponent16 var2, float var3, float var4, float var5) {
      if (var1 != null && var2 != null && !(var5 <= f_12034)) {
         if (this.f_12020 == null || this.f_12020.f_11971 != var1) {
            this.f_12020 = new FriendComponent3.RX6hlk9wrwH9Qtlb(var1);
         }

         FriendComponent3.RX6hlk9wrwH9Qtlb var6 = this.f_12020;
         var6.f_11971 = var1;
         var6.f_11972 = var2;
         var6.f_11980 = var3;
         var6.f_11981 = var4;
         var6.f_11974 = true;
         var6.f_11982 = Math.clamp(var5, 0.0F, 1.0F);
         this.m_4324(var6, System.currentTimeMillis());
         float var7 = AimbotComponent5.m_4821();
         ArrowsUtils2.m_5207();
         ArrowsUtils2.m_5201(ArmorDurabilityUtils.m_9588(), ArmorDurabilityUtils.m_9591());
         AimbotComponent5.m_4864(var7 * var6.f_11982);

         try {
            this.m_4323(var6);
         } finally {
            AimbotComponent5.m_4864(var7);
            ArrowsUtils2.m_5193(ArmorDurabilityUtils.m_9588(), ArmorDurabilityUtils.m_9591());
         }
      }
   }

   public Collection<FriendComponent3.icKfTjIMpkCANDhB> m_4337() {
      return List.copyOf(this.f_12017.values());
   }

   private boolean m_4338(Entity var1) {
      return !var1.isRemoved();
   }

   public static final class RX6hlk9wrwH9Qtlb {
      public final int f_11957;
      public final List<ItemStack> f_11958 = new ArrayList<>(6);
      public final FriendComponent3.ntP9l68AsaBJT5VY[] f_11959 = new FriendComponent3.ntP9l68AsaBJT5VY[FriendComponent3.f_12009.length];
      public Language f_11960;
      public boolean f_11961;
      public FriendComponent3.eumg7bFVzScVOdhZ f_11962;
      public GpuTextureView f_11963;
      public ItemStack f_11964 = ItemStack.EMPTY;
      public Component f_11965 = Component.empty();
      public float f_11966;
      public float f_11967;
      public double f_11968;
      public long f_11969;
      public long f_11970;
      public Entity f_11971;
      public EntityComponent16 f_11972;
      public boolean f_11973;
      public boolean f_11974;
      public boolean f_11975;
      public Component f_11976 = Component.empty();
      public String f_11977 = "";
      public final TextureSession.Class_6SoEwLZCu5bs5f6U f_11978 = new TextureSession.Class_6SoEwLZCu5bs5f6U();
      public float f_11979;
      public float f_11980;
      public float f_11981;
      public float f_11982;
      public float f_11983;
      public float f_11984;
      public boolean f_11985;
      public double f_11986;
      public double f_11987;
      public double f_11988;
      public int f_11989;
      public int f_11990;
      public float stackShift;
      public boolean stackReady;
      public long f_11991;
      public static final float f_11992 = 1000.0F;
      public static final float f_11993 = 6.0F;
      public static final float f_11994 = 15.0F;
      public static final float f_11995 = 10.0F;
      public static final String f_11996 = "players_friends";

      @Generated
      public float m_4266() {
         return this.f_11966;
      }

      public void m_4267(double var1, double var3, double var5) {
         this.f_11986 = var1;
         this.f_11987 = var3;
         this.f_11988 = var5;
         this.f_11985 = true;
      }

      public void m_4268(boolean var1, long var2) {
         if (var1) {
            this.m_4287();
         } else if (!(this.f_11971 instanceof Player)) {
            this.m_4303();
         } else if (this.f_11975 != var1) {
            this.m_4299(var2);
            this.f_11975 = false;
            this.f_11983 = this.f_11982;
            this.f_11984 = 0.0F;
            this.f_11991 = var2;
         }
      }

      @Generated
      public float m_4269() {
         return this.f_11967;
      }

      @Generated
      public EntityComponent16 m_4270() {
         return this.f_11972;
      }

      @Generated
      public double m_4271() {
         return this.f_11987;
      }

      @Generated
      public float m_4272() {
         return this.f_11982;
      }

      @Generated
      public long m_4273() {
         return this.f_11970;
      }

      @Generated
      public float m_4274() {
         return this.f_11984;
      }

      @Generated
      public int m_4275() {
         return this.f_11990;
      }

      @Generated
      public ItemStack m_4276() {
         return this.f_11964;
      }

      @Generated
      public float m_4277() {
         return this.f_11979;
      }

      @Generated
      public boolean m_4278() {
         return this.f_11985;
      }

      @Generated
      public FriendComponent3.ntP9l68AsaBJT5VY[] m_4279() {
         return this.f_11959;
      }

      @Generated
      public long m_4280() {
         return this.f_11991;
      }

      @Generated
      public FriendComponent3.eumg7bFVzScVOdhZ m_4281() {
         return this.f_11962;
      }

      @Generated
      public Component m_4282() {
         return this.f_11965;
      }

      @Generated
      public boolean m_4283() {
         return this.f_11961;
      }

      @Generated
      public float m_4284() {
         return this.f_11980;
      }

      @Generated
      public boolean m_4285() {
         return this.f_11973;
      }

      @Generated
      public boolean m_4286() {
         return this.f_11974;
      }

      public void m_4287() {
         if (!this.f_11975 || !(this.f_11982 >= 1.0F) || this.f_11991 != 0L) {
            this.f_11975 = true;
            this.f_11982 = 1.0F;
            this.f_11983 = 1.0F;
            this.f_11984 = 1.0F;
            this.f_11991 = 0L;
         }
      }

      @Generated
      public String m_4288() {
         return this.f_11977;
      }

      @Generated
      public int m_4289() {
         return this.f_11957;
      }

      @Generated
      public Entity m_4290() {
         return this.f_11971;
      }

      @Generated
      public float m_4291() {
         return this.f_11981;
      }

      @Generated
      public double m_4292() {
         return this.f_11968;
      }

      @Generated
      public double m_4293() {
         return this.f_11986;
      }

      @Generated
      public double m_4294() {
         return this.f_11988;
      }

      public boolean m_4295() {
         return this.f_11972 != null && f_11996.equals(this.f_11972.m_9602());
      }

      @Generated
      public long m_4296() {
         return this.f_11969;
      }

      @Generated
      public float m_4297() {
         return this.f_11983;
      }

      @Generated
      public List<ItemStack> m_4298() {
         return this.f_11958;
      }

      public void m_4299(long var1) {
         if (this.f_11991 == 0L) {
            this.f_11982 = this.f_11975 ? 1.0F : 0.0F;
         } else {
            float var3 = Math.clamp((float)(var1 - this.f_11991) / f_11992, 0.0F, 1.0F);
            float var4 = var3 * var3 * var3 * (var3 * (var3 * f_11993 - f_11994) + f_11995);
            this.f_11982 = this.f_11983 + (this.f_11984 - this.f_11983) * var4;
            if (var3 >= 1.0F) {
               this.f_11982 = this.f_11984;
               this.f_11991 = 0L;
            }
         }
      }

      @Generated
      public Language m_4300() {
         return this.f_11960;
      }

      @Generated
      public int m_4301() {
         return this.f_11989;
      }

      @Generated
      public GpuTextureView m_4302() {
         return this.f_11963;
      }

      public void m_4303() {
         this.f_11975 = false;
         this.f_11982 = 0.0F;
         this.f_11983 = 0.0F;
         this.f_11984 = 0.0F;
         this.f_11991 = 0L;
      }

      @Generated
      public Component m_4304() {
         return this.f_11976;
      }

      public RX6hlk9wrwH9Qtlb(Entity var1) {
         this.f_11971 = var1;
         this.f_11957 = var1.getId();
         this.f_11973 = var1 instanceof ItemEntity;
      }

      @Generated
      public boolean m_4306() {
         return this.f_11975;
      }
   }

   private record eumg7bFVzScVOdhZ(
      float width,
      float height,
      int fontSize,
      int iconSize,
      int healthIconSize,
      float headSize,
      float nameWidth,
      float healthWidth,
      float healthIconWidth
   ) {
   }

   public record fYnboxEZOKR955Tf(float x, float y, float width, float height) {
   }

   public static final class icKfTjIMpkCANDhB {
      public final FriendComponent3.RX6hlk9wrwH9Qtlb f_11997;
      public boolean f_11998;

      @Generated
      public boolean m_4307() {
         return this.f_11998;
      }

      public icKfTjIMpkCANDhB(FriendComponent3.RX6hlk9wrwH9Qtlb var1) {
         this.f_11997 = var1;
      }

      @Generated
      public FriendComponent3.RX6hlk9wrwH9Qtlb m_4308() {
         return this.f_11997;
      }
   }

   private record in84jWdYsZmcFqaA(String text, float width, boolean overLevelled) {
   }

   private static final class ntP9l68AsaBJT5VY {
      public ItemStack f_11999 = ItemStack.EMPTY;
      public final TextureSession.Class_6SoEwLZCu5bs5f6U f_12000 = new TextureSession.Class_6SoEwLZCu5bs5f6U();
      public List<FriendComponent3.in84jWdYsZmcFqaA> f_12001 = List.of();
      public boolean f_12002;

      public ntP9l68AsaBJT5VY() {
      }
   }
}
