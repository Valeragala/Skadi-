package dev.dimasik.client.module.render;

import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.Level;
import net.minecraft.core.SectionPos;
import java.util.Set;
import java.util.HashSet;
import dev.dimasik.client.system.render.ViewCull;
import dev.dimasik.client.module.misc.Optimization;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.module.Category;
import dev.dimasik.client.module.Module;
import dev.dimasik.client.setting.impl.CheckboxSetting;
import dev.dimasik.client.setting.impl.ItemListSetting;
import dev.dimasik.client.setting.impl.SliderSetting;
import dev.dimasik.client.system.combat.AimAssistComponent;
import dev.dimasik.client.system.combat.AimAssistUtils;
import dev.dimasik.client.system.core.ModuleEntry;
import dev.dimasik.client.system.world.BlockComponent3;
import dev.dimasik.client.system.combat.AimAssistEvent3;
import dev.dimasik.client.system.event.AhEvent3;
import dev.dimasik.client.system.render.BoxHighlightRenderer;
import dev.dimasik.client.system.event.AhEvent2;
import dev.dimasik.client.system.event.AntiServerSwapEvent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.ArrayDeque;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientChunkEvents;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class BlockESP extends Module {
   private final SliderSetting f_4522;
   private final CheckboxSetting tracerSetting;
   private final List<PresetBlock> presetBlocks;
   private final ItemListSetting blockSelection;
   private final Map<BlockPos, Integer> f_4523;
   private final Queue<BlockUpdate> pendingUpdates = new ConcurrentLinkedQueue<>();
   private final Queue<ChunkToScan> pendingChunks = new ArrayDeque<>();
   private final AhEvent2<AntiServerSwapEvent> packetListener = this::onPacket;
   private ClientLevel currentLevel;
   private int rescanCooldown;
   private int lastSectionY = Integer.MIN_VALUE;
   private BlockESP.brB0V8gxekb7i1CY chunkScan;
   private final Map<Block, Integer> f_4524;
   private final Map<EntityType<?>, Integer> f_4525;
   private final AhEvent2<AhEvent3> f_4526;
   private final AhEvent2<AimAssistEvent3> f_4527;
   private BlockESP.brB0V8gxekb7i1CY f_4528;
   private int lastTargetSelection;
   private int f_4530;
   private int f_4531;
   private int f_4532;
   private static final String f_4533 = "BlockESP";
   private static final String f_4534 = "Подсвечивает выбранные блоки и сущности";
   private static final String f_4535 = "Радиус";
   private static final float f_4536 = 48.0F;
   private static final float f_4537 = 8.0F;
   private static final float f_4538 = 64.0F;
   private static final int f_4540 = Integer.MIN_VALUE;
   private static final int f_4541 = Integer.MIN_VALUE;
   private static final int f_4542 = 16777215;
   private static final int f_4543 = 70000;
   private static final int f_4544 = -16777216;
   private static final double f_4545 = 0.002;
   private static final double f_4546 = 0.002;
   private static final double f_4547 = 0.002;
   private static final double f_4548 = 0.002;
   private static final double f_4549 = 0.002;
   private static final double f_4550 = 0.002;
   private static final double f_4551 = 0.002;
   private static final int f_4552 = -16777216;
   private static final int f_4554 = Integer.MIN_VALUE;
   private static final int f_4555 = Integer.MIN_VALUE;

   /** Borders are thinner than half a pixel from here on. */
   private static final double BORDER_DISTANCE_SQR = 24.0 * 24.0;
   private static final int FAST_BUDGET = 30000;
   private static final int[][] FACE_OFFSETS = {{0, -1, 0}, {0, 1, 0}, {-1, 0, 0}, {1, 0, 0}, {0, 0, -1}, {0, 0, 1}};
   private final List<CachedBox> cachedBoxes = new ArrayList<>();
   private final ViewCull viewCull = new ViewCull();
   private boolean boxesDirty = true;

   private record CachedBox(AABB box, Vec3 center, double radius, int color, int faces) {}

   /** Found blocks are checked once a tick, so drawing only walks ready boxes. */
   private void removeStaleBlocks() {
      BlockPos center = f_11537.player.blockPosition();
      int radius = this.f_4522.m_8768().intValue();
      if (this.f_4523.entrySet().removeIf(entry -> {
         BlockPos pos = entry.getKey();
         return Math.abs(pos.getX() - center.getX()) > radius
            || Math.abs(pos.getY() - center.getY()) > radius
            || Math.abs(pos.getZ() - center.getZ()) > radius
            || !entry.getValue().equals(this.f_4524.get(f_11537.level.getBlockState(pos).getBlock()));
      })) {
         this.boxesDirty = true;
      }
   }

   private void rebuildBoxes() {
      this.boxesDirty = false;
      this.cachedBoxes.clear();
      Map<BlockPos, AABB> shapes = new HashMap<>();
      Set<BlockPos> cubes = new HashSet<>();
      for (BlockPos pos : this.f_4523.keySet()) {
         VoxelShape shape = f_11537.level.getBlockState(pos).getShape(f_11537.level, pos);
         AABB bounds = shape.isEmpty() ? new AABB(0.0, 0.0, 0.0, 1.0, 1.0, 1.0) : shape.bounds();
         if (bounds.minX <= 0.0 && bounds.minY <= 0.0 && bounds.minZ <= 0.0 && bounds.maxX >= 1.0 && bounds.maxY >= 1.0 && bounds.maxZ >= 1.0) {
            cubes.add(pos);
         }

         shapes.put(pos, bounds.move(pos.getX(), pos.getY(), pos.getZ()).inflate(f_4545));
      }

      MutableBlockPos neighbor = new MutableBlockPos();
      for (Entry<BlockPos, Integer> entry : this.f_4523.entrySet()) {
         BlockPos pos = entry.getKey();
         int faces = BoxHighlightRenderer.ALL_FACES;
         if (cubes.contains(pos)) {
            for (int side = 0; side < FACE_OFFSETS.length; side++) {
               int[] offset = FACE_OFFSETS[side];
               neighbor.set(pos.getX() + offset[0], pos.getY() + offset[1], pos.getZ() + offset[2]);
               // A face between two blocks of one vein is inside the highlight.
               if (entry.getValue().equals(this.f_4523.get(neighbor)) && cubes.contains(neighbor)) {
                  faces &= ~(1 << side);
               }
            }
         }

         AABB box = shapes.get(pos);
         double radius = 0.5 * Math.sqrt(box.getXsize() * box.getXsize() + box.getYsize() * box.getYsize() + box.getZsize() * box.getZsize());
         this.cachedBoxes.add(new CachedBox(box, box.getCenter(), radius, f_4544 | entry.getValue(), faces));
      }
   }

   private void drawCachedBoxes(AimAssistEvent3 event, VertexConsumer vertices, Vec3 camera, List<TracerTarget> tracerTargets) {
      if (this.boxesDirty) {
         this.rebuildBoxes();
      }

      this.viewCull.update(event, true);
      double seconds = System.nanoTime() * 1.0E-9;
      for (CachedBox cached : this.cachedBoxes) {
         Vec3 center = cached.center();
         double x = center.x - camera.x;
         double y = center.y - camera.y;
         double z = center.z - camera.z;
         if (cached.faces() != 0 && this.viewCull.sphere(x, y, z, cached.radius())) {
            boolean borders = x * x + y * y + z * z < BORDER_DISTANCE_SQR;
            BoxHighlightRenderer.drawWildStyle(event.m_5006(), vertices, camera, cached.box(), cached.color(), seconds, cached.faces(), borders);
         }

         if (tracerTargets != null) tracerTargets.add(new TracerTarget(center, cached.color()));
      }
   }

   /** Walks whole runs inside a chunk section and skips sections without a single wanted block. */
   private int scanRun(BlockESP.brB0V8gxekb7i1CY scan) {
      int plane = scan.f_4514 * scan.f_4515;
      int index = scan.f_4519;
      int offset = index % scan.f_4515;
      int x = scan.f_4510 + index / plane;
      int y = scan.f_4511 + index % plane / scan.f_4515;
      int z = scan.f_4512 + offset;
      int run = Math.min(16 - (z & 15), scan.f_4515 - offset);
      scan.f_4519 += run;
      LevelChunkSection section = scan.section(f_11537.level, x, y, z, this.f_4524);
      if (section == null) {
         return 1;
      }

      for (int end = z + run; z < end; z++) {
         Integer color = this.f_4524.get(section.getBlockState(x & 15, y & 15, z & 15).getBlock());
         if (color != null && !color.equals(this.f_4523.put(new BlockPos(x, y, z), color))) {
            this.boxesDirty = true;
         }
      }

      return run;
   }

   private void m_1908() {
      boolean fast = Optimization.fastBlockEsp();
      int budget = fast ? FAST_BUDGET : f_4543;
      MutableBlockPos pos = new MutableBlockPos();
      while (budget > 0) {
         if (this.chunkScan == null && !this.pendingChunks.isEmpty()) {
            ChunkToScan chunk = this.pendingChunks.poll();
            BlockPos center = f_11537.player.blockPosition();
            int radius = this.f_4522.m_8768().intValue();
            int minX = Math.max(center.getX() - radius, chunk.x() << 4);
            int maxX = Math.min(center.getX() + radius, (chunk.x() << 4) + 15);
            int minZ = Math.max(center.getZ() - radius, chunk.z() << 4);
            int maxZ = Math.min(center.getZ() + radius, (chunk.z() << 4) + 15);
            int minY = Math.max(f_11537.level.getMinY(), center.getY() - radius);
            int maxY = Math.min(f_11537.level.getMaxY(), center.getY() + radius);
            if (minX <= maxX && minZ <= maxZ) {
               this.chunkScan = new BlockESP.brB0V8gxekb7i1CY(minX, minY, minZ,
                  maxX - minX + 1, maxY - minY + 1, maxZ - minZ + 1);
            }
            continue;
         }
         BlockESP.brB0V8gxekb7i1CY scan = this.chunkScan != null ? this.chunkScan : this.f_4528;
         if (scan == null) break;
         if (fast) {
            budget -= this.scanRun(scan);
         } else {
            int index = scan.f_4519++;
            int plane = scan.f_4514 * scan.f_4515;
            pos.set(scan.f_4510 + index / plane, scan.f_4511 + (index % plane) / scan.f_4515,
               scan.f_4512 + index % scan.f_4515);
            this.updatePosition(pos);
            budget--;
         }
         if (scan.f_4519 >= scan.f_4516) {
            if (scan == this.chunkScan) this.chunkScan = null;
            else this.f_4528 = null;
         }
      }
   }

   private void onPacket(AntiServerSwapEvent event) {
      if (event.m_5619() instanceof ClientboundBlockUpdatePacket packet) {
         this.pendingUpdates.add(new BlockUpdate(packet.getPos().immutable(), packet.getBlockState(), 0));
      } else if (event.m_5619() instanceof ClientboundSectionBlocksUpdatePacket packet) {
         packet.runUpdates((pos, state) -> this.pendingUpdates.add(new BlockUpdate(pos.immutable(), state, 0)));
      }
   }

   private void updatePosition(BlockPos pos) {
      BlockPos center = f_11537.player.blockPosition();
      int radius = this.f_4522.m_8768().intValue();
      Integer color = Math.abs(pos.getX() - center.getX()) <= radius
         && Math.abs(pos.getY() - center.getY()) <= radius
         && Math.abs(pos.getZ() - center.getZ()) <= radius
         ? this.f_4524.get(f_11537.level.getBlockState(pos).getBlock()) : null;
      if (color == null) this.boxesDirty |= this.f_4523.remove(pos) != null;
      else this.boxesDirty |= !color.equals(this.f_4523.put(pos.immutable(), color));
   }

   private record ChunkToScan(int x, int z) {}
   private record BlockUpdate(BlockPos pos, BlockState state, int attempts) {}

   private record PresetBlock(ModuleEntry option, Block block, int color) {
      private PresetBlock(String label, Block block, int color) {
         this(new ModuleEntry(label, true), block, color);
      }
   }

   public BlockESP() {
      this(f_4533, f_4534, f_4536, List.of());
   }

   public static BlockESP mineHelper() {
      return new BlockESP("MineHelper", "Подсвечивает руды, древние обломки и глину", 24.0F, List.of(
         new PresetBlock("Алмазная руда", Blocks.DIAMOND_ORE, 0x32E6F3),
         new PresetBlock("Глубинная алмазная руда", Blocks.DEEPSLATE_DIAMOND_ORE, 0x32E6F3),
         new PresetBlock("Глина", Blocks.CLAY, 0x91A6C2),
         new PresetBlock("Изумрудная руда", Blocks.EMERALD_ORE, 0x36E880),
         new PresetBlock("Глубинная изумрудная руда", Blocks.DEEPSLATE_EMERALD_ORE, 0x36E880),
         new PresetBlock("Угольная руда", Blocks.COAL_ORE, 0x515660),
         new PresetBlock("Глубинная угольная руда", Blocks.DEEPSLATE_COAL_ORE, 0x515660),
         new PresetBlock("Медная руда", Blocks.COPPER_ORE, 0xF48438),
         new PresetBlock("Глубинная медная руда", Blocks.DEEPSLATE_COPPER_ORE, 0xF48438),
         new PresetBlock("Железная руда", Blocks.IRON_ORE, 0xEAB8A3),
         new PresetBlock("Глубинная железная руда", Blocks.DEEPSLATE_IRON_ORE, 0xEAB8A3),
         new PresetBlock("Золотая руда", Blocks.GOLD_ORE, 0xFFDB33),
         new PresetBlock("Глубинная золотая руда", Blocks.DEEPSLATE_GOLD_ORE, 0xFFDB33),
         new PresetBlock("Редстоуновая руда", Blocks.REDSTONE_ORE, 0xF33D4A),
         new PresetBlock("Глубинная редстоуновая руда", Blocks.DEEPSLATE_REDSTONE_ORE, 0xF33D4A),
         new PresetBlock("Лазуритовая руда", Blocks.LAPIS_ORE, 0x406BFF),
         new PresetBlock("Глубинная лазуритовая руда", Blocks.DEEPSLATE_LAPIS_ORE, 0x406BFF),
         new PresetBlock("Незерская золотая руда", Blocks.NETHER_GOLD_ORE, 0xC9971C),
         new PresetBlock("Незерская кварцевая руда", Blocks.NETHER_QUARTZ_ORE, 0xF6F2EB),
         new PresetBlock("Древние обломки", Blocks.ANCIENT_DEBRIS, 0xAB7056)
      ));
   }

   private BlockESP(String name, String description, float defaultRadius, List<PresetBlock> presetBlocks) {
      super(name, description, Category.RENDER);
      this.presetBlocks = presetBlocks;
      this.blockSelection = presetBlocks.isEmpty() ? null : new ItemListSetting("Блоки",
         presetBlocks.stream().map(PresetBlock::option).toArray(ModuleEntry[]::new));
      this.f_4522 = new SliderSetting(f_4535, defaultRadius, f_4537, f_4538).m_828(1.0F);
      this.tracerSetting = new CheckboxSetting("Линии", false);
      this.f_4523 = new HashMap<>();
      this.f_4524 = new IdentityHashMap<>();
      this.f_4525 = new IdentityHashMap<>();
      this.f_4526 = this::m_1914;
      this.f_4527 = this::m_1911;
      this.lastTargetSelection = Integer.MIN_VALUE;
      this.f_4530 = f_4540;
      this.f_4531 = f_4541;
      this.f_4532 = -1;
      if (this.blockSelection != null) {
         this.m_795(this.blockSelection);
      }
      this.m_795(this.f_4522, this.tracerSetting);
      ClientChunkEvents.CHUNK_LOAD.register((world, chunk) -> {
         if (this.m_776() && world == this.currentLevel && f_11537.player != null && !this.f_4524.isEmpty()) {
            this.pendingChunks.add(new ChunkToScan(chunk.getPos().x(), chunk.getPos().z()));
         }
      });
   }

   @Override
   public void m_791(JsonObject config) {
      if (this.blockSelection != null && config != null
         && (!(config.get("Settings") instanceof JsonObject settings) || !settings.has(this.blockSelection.m_8764()))) {
         this.blockSelection.m_7146();
      }
      super.m_791(config);
   }

   @Override
   public void m_778() {
      this.m_1909();
      super.m_778();
   }

   private void m_1909() {
      this.lastTargetSelection = Integer.MIN_VALUE;
      this.f_4530 = f_4554;
      this.f_4531 = f_4555;
      this.f_4532 = -1;
      this.f_4528 = null;
      this.chunkScan = null;
      this.pendingChunks.clear();
      this.pendingUpdates.clear();
      this.rescanCooldown = 100;
      this.lastSectionY = Integer.MIN_VALUE;
   }

   private int presetSelectionMask() {
      int mask = 0;
      for (int index = 0; index < this.presetBlocks.size(); index++) {
         if (this.presetBlocks.get(index).option().m_1187()) {
            mask |= 1 << index;
         }
      }
      return mask;
   }

   private void m_1910(BlockComponent3 customTargets, BlockPos var2, int var3) {
      this.f_4524.clear();
      this.f_4525.clear();
      this.chunkScan = null;
      this.pendingChunks.clear();

      if (customTargets == null) {
         for (PresetBlock target : this.presetBlocks) {
            if (target.option().m_1187()) {
               this.f_4524.put(target.block(), target.color());
            }
         }
      } else {
         for (BlockComponent3.Oybn1scxKSxj8sN9 var5 : customTargets.m_3166()) {
            Identifier var6 = Identifier.tryParse(var5.target());
            if (var6 != null) {
               int var7 = var5.color() & f_4542;
               if (BuiltInRegistries.BLOCK.containsKey(var6)) {
                  this.f_4524.put((Block)BuiltInRegistries.BLOCK.getValue(var6), var7);
               }

               if (BuiltInRegistries.ENTITY_TYPE.containsKey(var6)) {
                  this.f_4525.put((EntityType<?>)BuiltInRegistries.ENTITY_TYPE.getValue(var6), var7);
               }
            }
         }
      }

      this.f_4523.entrySet().removeIf(entry -> !entry.getValue().equals(
         this.f_4524.get(f_11537.level.getBlockState(entry.getKey()).getBlock())));
      this.boxesDirty = true;
      if (this.f_4524.isEmpty()) {
         this.f_4523.clear();
         this.f_4528 = null;
      } else {
         int var8 = Math.max(f_11537.level.getMinY(), var2.getY() - var3);
         int var9 = Math.min(f_11537.level.getMaxY(), var2.getY() + var3);
         int var10 = var3 * 2 + 1;
         this.f_4528 = new BlockESP.brB0V8gxekb7i1CY(
            var2.getX() - var3, var8, var2.getZ() - var3, var10, var9 - var8 + 1, var10
         );
      }
   }

   private void m_1911(AimAssistEvent3 var1) {
      if (f_11537.player != null && f_11537.level != null) {
         if (!this.f_4523.isEmpty() || !this.f_4525.isEmpty()) {
            VertexConsumer var2 = var1.m_5008().m_881(AimAssistComponent.f_3818);
            Vec3 var3 = var1.m_5010();
            List<TracerTarget> tracerTargets = this.tracerSetting.m_8768() ? new ArrayList<>() : null;
            if (Optimization.fastBlockEsp()) {
               this.drawCachedBoxes(var1, var2, var3, tracerTargets);
            } else {
               this.boxesDirty = true;
               this.m_1917(var1, var2, var3, tracerTargets);
            }
            this.m_1913(var1, var2, var3);
            if (tracerTargets != null && !tracerTargets.isEmpty()) {
               this.renderTracers(var1, var3, tracerTargets);
            }
         }
      }
   }

   private void m_1912() {
      this.f_4523.clear();
      this.cachedBoxes.clear();
      this.boxesDirty = true;
      this.f_4524.clear();
      this.f_4525.clear();
      this.m_1909();
   }

   private void m_1913(AimAssistEvent3 var1, VertexConsumer var2, Vec3 var3) {
      if (!this.f_4525.isEmpty()) {
         float var4 = var1.m_5004();

         for (Entity var6 : f_11537.level.entitiesForRendering()) {
            if (var6 != f_11537.player && !var6.isRemoved()) {
               Integer var7 = this.f_4525.get(var6.getType());
               if (var7 != null) {
                  Vec3 var8 = new Vec3(Mth.lerp(var4, var6.xo, var6.getX()), Mth.lerp(var4, var6.yo, var6.getY()), Mth.lerp(var4, var6.zo, var6.getZ()));
                  AABB var9 = var6.getBoundingBox().move(var8.x - var6.getX(), var8.y - var6.getY(), var8.z - var6.getZ()).inflate(f_4551);
                  BoxHighlightRenderer.drawWildStyle(var1.m_5006(), var2, var3, var9, var7, System.nanoTime() * 1.0E-9);
               }
            }
         }
      }
   }

   private void m_1914(AhEvent3 var1) {
      if (f_11537.player != null && f_11537.level != null) {
         if (this.currentLevel != f_11537.level) {
            this.m_1912();
            this.currentLevel = f_11537.level;
         }
         BlockComponent3 customTargets = this.blockSelection == null ? this.m_1915() : null;
         int targetSelection = customTargets == null ? this.presetSelectionMask() : customTargets.m_3165();
         int var4 = this.f_4522.m_8768().intValue();
         BlockPos var5 = f_11537.player.blockPosition();
         int var6 = var5.getX() >> 4;
         int var7 = var5.getZ() >> 4;
         if (targetSelection != this.lastTargetSelection || var6 != this.f_4530 || var7 != this.f_4531
            || var4 != this.f_4532 || (var5.getY() >> 4) != this.lastSectionY) {
            this.m_1910(customTargets, var5, var4);
            this.lastTargetSelection = targetSelection;
            this.f_4530 = var6;
            this.f_4531 = var7;
            this.f_4532 = var4;
            this.lastSectionY = var5.getY() >> 4;
            this.rescanCooldown = 100;
         }

         if (this.f_4528 == null && this.chunkScan == null && this.pendingChunks.isEmpty()
            && !this.f_4524.isEmpty() && --this.rescanCooldown <= 0) {
            this.m_1910(customTargets, var5, var4);
            this.rescanCooldown = 100;
         }
         this.m_1908();
         int updateCount = this.pendingUpdates.size();
         for (int i = 0; i < updateCount; i++) {
            BlockUpdate update = this.pendingUpdates.poll();
            if (update == null) break;
            if (f_11537.level.getBlockState(update.pos()).equals(update.state())) {
               this.updatePosition(update.pos());
            } else if (update.attempts() < 40) {
               this.pendingUpdates.add(new BlockUpdate(update.pos(), update.state(), update.attempts() + 1));
            }
         }

         if (Optimization.fastBlockEsp()) {
            this.removeStaleBlocks();
         }
      } else {
         this.m_1912();
         this.currentLevel = null;
      }
   }

   private BlockComponent3 m_1915() {
      return DimasikClient.m_9057().m_9049().m_2810();
   }

   private void m_1917(AimAssistEvent3 var1, VertexConsumer var2, Vec3 var3, List<TracerTarget> tracerTargets) {
      Iterator<Entry<BlockPos, Integer>> entries = this.f_4523.entrySet().iterator();
      while (entries.hasNext()) {
         Entry<BlockPos, Integer> entry = entries.next();
         BlockPos pos = entry.getKey();
         BlockState state = f_11537.level.getBlockState(pos);
         Integer color = this.f_4524.get(state.getBlock());
         BlockPos center = f_11537.player.blockPosition();
         int radius = this.f_4522.m_8768().intValue();
         if (color == null || !color.equals(entry.getValue())
            || Math.abs(pos.getX() - center.getX()) > radius
            || Math.abs(pos.getY() - center.getY()) > radius
            || Math.abs(pos.getZ() - center.getZ()) > radius) {
            entries.remove();
            continue;
         }
         int argb = f_4544 | color;
         VoxelShape shape = state.getShape(f_11537.level, pos);
         AABB box = (shape.isEmpty() ? new AABB(pos) : shape.bounds().move(pos.getX(), pos.getY(), pos.getZ())).inflate(f_4545);
         BoxHighlightRenderer.drawWildStyle(var1.m_5006(), var2, var3, box, argb, System.nanoTime() * 1.0E-9);
         if (tracerTargets != null) tracerTargets.add(new TracerTarget(box.getCenter(), argb));
      }
   }

   private void renderTracers(AimAssistEvent3 event, Vec3 cameraPos, List<TracerTarget> targets) {
      Camera camera = f_11537.gameRenderer.mainCamera();
      Vec3 start = new Vec3(0.0, 0.0, 0.15)
         .xRot((float)-Math.toRadians(camera.xRot()))
         .yRot((float)-Math.toRadians(camera.yRot()));
      VertexConsumer vertices = event.m_5008().m_881(AimAssistComponent.f_3816);
      for (TracerTarget target : targets) {
         Vec3 end = target.center().subtract(cameraPos);
         AimAssistUtils.m_6086(event.m_5006().last(), vertices,
            (float)start.x, (float)start.y, (float)start.z,
            (float)end.x, (float)end.y, (float)end.z, target.color());
      }
   }

   private record TracerTarget(Vec3 center, int color) {}

   @Override
   public void m_732() {
      this.m_1912();
      this.currentLevel = null;
      super.m_732();
   }

   private static final class brB0V8gxekb7i1CY {
      public final int f_4510;
      public final int f_4511;
      public final int f_4512;
      public final int f_4513;
      public final int f_4514;
      public final int f_4515;
      public final int f_4516;
      public int f_4519;
      private final Map<Long, LevelChunkSection> sections = new HashMap<>();
      private long sectionKey = Long.MIN_VALUE;
      private LevelChunkSection section;

      /** The section of a block, or null when it has none of the targets. */
      public LevelChunkSection section(Level level, int x, int y, int z, Map<Block, Integer> targets) {
         long key = SectionPos.asLong(x >> 4, y >> 4, z >> 4);
         if (key != this.sectionKey) {
            this.sectionKey = key;
            if (this.sections.containsKey(key)) {
               this.section = this.sections.get(key);
            } else {
               LevelChunk chunk = level.getChunk(x >> 4, z >> 4);
               int at = chunk.getSectionIndex(y);
               LevelChunkSection found = at >= 0 && at < chunk.getSectionsCount() ? chunk.getSection(at) : null;
               this.section = found != null && !found.hasOnlyAir() && found.maybeHas(state -> targets.containsKey(state.getBlock())) ? found : null;
               this.sections.put(key, this.section);
            }
         }

         return this.section;
      }

      public brB0V8gxekb7i1CY(int var1, int var2, int var3, int var4, int var5, int var6) {
         this.f_4510 = var1;
         this.f_4511 = var2;
         this.f_4512 = var3;
         this.f_4513 = var4;
         this.f_4514 = var5;
         this.f_4515 = var6;
         this.f_4516 = var4 * var5 * var6;
      }
   }
}
