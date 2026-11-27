package dev.dimasik.client.system.feature;

import dev.dimasik.client.system.core.MinecraftContext;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;

public final class AutoWardenComponent implements MinecraftContext {
   private static final Pattern f_25975 = Pattern.compile(AutoWardenComponent.f_25986);
   private final List<BlockPos> f_25976 = new ArrayList<>();
   private final Set<BlockPos> openChests = new HashSet<>();
   // Усі сундуки, які ми колись бачили (не зникають, коли чанк вивантажився)
   private final Set<BlockPos> knownChests = new HashSet<>();
   private final List<AutoWardenComponent.HZs4HwDaM8Wd3CUt> f_25977 = new ArrayList<>();
   private int f_25978;
   private int openChestServer = Integer.MIN_VALUE;
   private net.minecraft.client.multiplayer.ClientLevel openChestLevel;
   private static final int f_25979 = Integer.MIN_VALUE;
   private static final int f_25980 = Integer.MIN_VALUE;
   private static final long f_25981 = -1L;
   private static final long f_25982 = -1L;
   private static final long f_25983 = -1L;
   private static final long f_25984 = 60L;
   private static final long f_25985 = 1000L;
   private static final String f_25986 = "(\\d{2}):(\\d{2})";

   public List<BlockPos> m_7690() {
      return this.f_25976;
   }

   private static long xzKey(int x, int z) {
      return ((long) x << 32) ^ (z & 0xFFFFFFFFL);
   }

   /** true, якщо pos - віртуальна позиція (від ArmorStand), а справжня скриня з тими ж X/Z вже відома. */
   public boolean isSupersededByRealChest(BlockPos pos) {
      if (pos == null || this.knownChests.contains(pos)) {
         return false;
      }
      for (BlockPos c : this.knownChests) {
         if (c.getX() == pos.getX() && c.getZ() == pos.getZ()) {
            return true;
         }
      }
      return false;
   }

   /**
    * Прибирає віртуальні таймери / open-чести, як тільки з'явилась справжня скриня з тими ж X/Z.
    * Таймер переноситься на справжню позицію, щоб відлік не збивався.
    */
   private void pruneVirtual() {
      if (this.knownChests.isEmpty()) {
         return;
      }

      Map<Long, BlockPos> byXZ = new HashMap<>();
      for (BlockPos c : this.knownChests) {
         byXZ.put(xzKey(c.getX(), c.getZ()), c);
      }

      int srv = AutoWardenUtils2.m_9441();
      List<AutoWardenComponent.HZs4HwDaM8Wd3CUt> migrated = new ArrayList<>();

      Iterator<AutoWardenComponent.HZs4HwDaM8Wd3CUt> it = this.f_25977.iterator();
      while (it.hasNext()) {
         AutoWardenComponent.HZs4HwDaM8Wd3CUt t = it.next();
         if (this.knownChests.contains(t.f_25968)) {
            continue;
         }
         BlockPos real = byXZ.get(xzKey(t.f_25968.getX(), t.f_25968.getZ()));
         if (real == null) {
            continue;
         }
         it.remove();

         if (t.f_25971 != srv) {
            continue;
         }
         boolean exists = this.m_7696(real) != null;
         if (!exists) {
            for (AutoWardenComponent.HZs4HwDaM8Wd3CUt m : migrated) {
               if (m.f_25968.equals(real)) {
                  exists = true;
                  break;
               }
            }
         }
         if (!exists) {
            AutoWardenComponent.HZs4HwDaM8Wd3CUt moved = new AutoWardenComponent.HZs4HwDaM8Wd3CUt(real, t.f_25969);
            moved.f_25970 = t.f_25970;
            moved.f_25971 = t.f_25971;
            migrated.add(moved);
         }
      }
      this.f_25977.addAll(migrated);

      List<BlockPos> virtualOpen = new ArrayList<>();
      for (BlockPos p : this.openChests) {
         if (!this.knownChests.contains(p) && byXZ.containsKey(xzKey(p.getX(), p.getZ()))) {
            virtualOpen.add(p);
         }
      }
      for (BlockPos p : virtualOpen) {
         this.openChests.remove(p);
         this.openChests.add(byXZ.get(xzKey(p.getX(), p.getZ())));
      }
   }

   private void m_7691() {
      if (AutoWardenUtils3.m_5864(f_11537.level)) {
         for (Entity var2 : f_11537.level.entitiesForRendering()) {
            if (var2 instanceof ArmorStand var3) {
               if (var3.getCustomName() != null && var3.getCustomName().getString().toLowerCase(Locale.ROOT).contains("сундук открыт")) {
                  BlockPos chest = this.m_7697(var3.blockPosition());
                  if (chest != null) this.openChests.add(chest);
               }
               long var4 = m_7692(var3);
               if (var4 >= 0L) {
                  BlockPos var6 = this.m_7697(var3.blockPosition());
                  if (var6 != null) {
                     AutoWardenComponent.HZs4HwDaM8Wd3CUt var7 = this.m_7696(var6);
                     if (var7 != null) {
                        var7.m_7688(var4);
                     } else {
                        this.f_25977.add(new AutoWardenComponent.HZs4HwDaM8Wd3CUt(var6, var4));
                     }
                  }
               }
            }
         }

         this.f_25977.removeIf(timer -> {
            if (timer.m_7689() > 0L) return false;
            if (timer.f_25971 == this.openChestServer) this.openChests.remove(timer.f_25968);
            return true;
         });
      }
   }

   public AutoWardenComponent() {
      this.f_25978 = f_25979;
   }

   private static long m_7692(ArmorStand var0) {
      String var1 = var0.getCustomName() == null ? "" : var0.getCustomName().getString();
      Matcher var2 = f_25975.matcher(var1);
      return !var2.find() ? f_25983 : (Integer.parseInt(var2.group(1)) * f_25984 + Integer.parseInt(var2.group(2))) * f_25985;
   }

   private void m_7694() {
      this.f_25976.clear();
      if (AutoWardenUtils3.m_5864(f_11537.level)) {
         short var1 = -130;
         byte var2 = -121;
         short var3 = -130;
         byte var4 = -121;

         for (int var5 = var1; var5 <= var2; var5++) {
            for (int var6 = var3; var6 <= var4; var6++) {
               if (f_11537.level.hasChunk(var5, var6)) {
                  LevelChunk var7 = (LevelChunk)f_11537.level.getChunk(var5, var6, ChunkStatus.FULL, false);
                  if (var7 != null) {
                     for (BlockEntity var9 : var7.getBlockEntities().values()) {
                        BlockPos var10 = var9.getBlockPos();
                        if (AutoWardenUtils3.m_5858(var10)) {
                           BlockEntityType var11 = var9.getType();
                           if (var11 == BlockEntityTypes.CHEST || var11 == BlockEntityTypes.TRAPPED_CHEST) {
                              BlockPos imm = var10.immutable();
                              this.f_25976.add(imm);
                              this.knownChests.add(imm);
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   public void m_7695() {
      if (f_11537.player == null || f_11537.level == null) {
         this.f_25976.clear();
         this.openChests.clear();
         this.knownChests.clear();
         this.f_25977.clear();
         this.f_25978 = f_25980;
         this.openChestLevel = null;
         this.openChestServer = Integer.MIN_VALUE;
      } else if (f_11537.player.tickCount != this.f_25978) {
         this.f_25978 = f_11537.player.tickCount;
         int server = AutoWardenUtils2.m_9441();
         if (this.openChestLevel != f_11537.level || this.openChestServer != server) {
            this.openChests.clear();
            this.knownChests.clear();
            this.openChestLevel = f_11537.level;
            this.openChestServer = server;
         }
         this.m_7694();
         // Одразу прибираємо віртуальні варіанти, якщо справжня скриня вже прогрузилась
         this.pruneVirtual();
         this.m_7691();
         if (AutoWardenUtils3.m_5864(f_11537.level)) {
            for (BlockPos pos : this.openChests) {
               if (!this.f_25976.contains(pos)) this.f_25976.add(pos);
            }
            // Позиції з таймерами теж віддаємо назовні, навіть якщо чанк сундука ще не прогрузився
            int srv = AutoWardenUtils2.m_9441();
            for (AutoWardenComponent.HZs4HwDaM8Wd3CUt timer : this.f_25977) {
               if (timer.f_25971 == srv && !this.f_25976.contains(timer.f_25968)) {
                  this.f_25976.add(timer.f_25968);
               }
            }
         }
      }
   }

   public boolean isOpenChest(BlockPos pos) {
      return this.openChests.contains(pos);
   }

   public AutoWardenComponent.HZs4HwDaM8Wd3CUt m_7696(BlockPos var1) {
      int var2 = AutoWardenUtils2.m_9441();

      for (AutoWardenComponent.HZs4HwDaM8Wd3CUt var4 : this.f_25977) {
         if (var4.f_25968.equals(var1) && var4.f_25971 == var2) {
            return var4;
         }
      }

      return null;
   }

   /**
    * Знаходить позицію, до якої прив'язати ArmorStand:
    * 1) відомий сундук (прогрузжений або запам'ятований) з тими ж X/Z;
    * 2) вже існуючий таймер / open-чест з тими ж X/Z;
    * 3) інакше - позиція самого ArmorStand (сундук ще не прогрузився).
    */
   private BlockPos m_7697(BlockPos var1) {
      for (BlockPos var3 : this.knownChests) {
         if (var1.getX() == var3.getX() && var1.getZ() == var3.getZ()) {
            return var3;
         }
      }

      int srv = AutoWardenUtils2.m_9441();
      for (AutoWardenComponent.HZs4HwDaM8Wd3CUt t : this.f_25977) {
         if (t.f_25971 == srv && t.f_25968.getX() == var1.getX() && t.f_25968.getZ() == var1.getZ()) {
            return t.f_25968;
         }
      }
      for (BlockPos p : this.openChests) {
         if (p.getX() == var1.getX() && p.getZ() == var1.getZ()) {
            return p;
         }
      }

      return var1.immutable();
   }

   public long m_7698(BlockPos var1) {
      if (var1 != null && f_11537.level != null) {
         for (Entity var3 : f_11537.level.entitiesForRendering()) {
            if (var3 instanceof ArmorStand var4 && var4.blockPosition().getX() == var1.getX() && var4.blockPosition().getZ() == var1.getZ()) {
               long var5 = m_7692(var4);
               if (var5 >= 0L) {
                  return var5;
               }
            }
         }

         AutoWardenComponent.HZs4HwDaM8Wd3CUt var7 = this.m_7696(var1);
         return var7 == null ? f_25982 : var7.m_7689();
      } else {
         return f_25981;
      }
   }

   public static final class HZs4HwDaM8Wd3CUt {
      public final BlockPos f_25968;
      public long f_25969;
      public long f_25970;
      public int f_25971;
      public static final long f_25972 = 1000L;
      public static final long f_25973 = 1000L;
      public static final long f_25974 = 5L;

      public void m_7688(long var1) {
         if (Math.abs(var1 / f_25972 - this.m_7689() / f_25973) > f_25974) {
            this.f_25969 = var1;
            this.f_25970 = System.currentTimeMillis();
            this.f_25971 = AutoWardenUtils2.m_9441();
         }
      }

      public long m_7689() {
         return Math.max(0L, this.f_25969 - (System.currentTimeMillis() - this.f_25970));
      }

      public HZs4HwDaM8Wd3CUt(BlockPos var1, long var2) {
         this.f_25968 = var1.immutable();
         this.f_25969 = var2;
         this.f_25970 = System.currentTimeMillis();
         this.f_25971 = AutoWardenUtils2.m_9441();
      }
   }
}