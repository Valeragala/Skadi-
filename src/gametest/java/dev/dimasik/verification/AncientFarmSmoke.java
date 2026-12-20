package dev.dimasik.verification;

import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.module.misc.AncientFarm;
import dev.dimasik.client.module.render.Xray;
import dev.dimasik.client.setting.impl.MultiChoiceSetting;
import dev.dimasik.client.system.combat.AimAssistEvent3;
import dev.dimasik.client.system.event.AhEvent2;
import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import java.lang.reflect.Field;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket;
import net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * AncientFarm and Xray against a server that masks debris. One charge per run: everything it uncovers has to end up in
 * the inventory, whichever way the server shows it.
 */
public final class AncientFarmSmoke implements FabricClientGameTest {
   /**
    * UPDATE: with the crater. CHUNK: only in a resent chunk. LATE: the whole crater comes 3 s after the charge vanished.
    * SIGHT: when the player sees it. FAKES: with the crater, among fake ore and fake air as in Paper's engine mode 2.
    * LEFT: lies there already, and the dynamite is gone. EDGE: only the side of the debris is visible.
    */
   private enum Reveal { UPDATE, CHUNK, LATE, SIGHT, FAKES, LEFT, EDGE, NOTHING, BRIDGE, OVERHANG, STAIR, WALK }

   private static final int HALF = 56, BOTTOM = 66, TOP = 122;
   private static final BlockState ROCK = Blocks.NETHERRACK.defaultBlockState();
   private static final BlockState DEBRIS = Blocks.ANCIENT_DEBRIS.defaultBlockState();
   private static volatile BlockPos home = BlockPos.ZERO;
   private static volatile Reveal reveal = Reveal.NOTHING;
   private static volatile float power = 4;
   private static volatile BlockPos charge;
   private static volatile int chargeId = -1, blastAge = -1;
   private static final List<BlockPos> hidden = new ArrayList<>();
   private static final Set<BlockPos> shown = new HashSet<>();
   private static final Set<BlockPos> masked = ConcurrentHashMap.newKeySet();

   @Override
   public void runTest(ClientGameTestContext ctx) {
      // The bundled world cache starts non-daemon workers even when the test never uses Baritone.
      ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> ((ExecutorService)baritone.Baritone.getExecutor()).shutdownNow());
      ServerChunkEvents.CHUNK_LOAD.register((level, chunk, generated) -> {
         if (level.dimension() == Level.NETHER) prepare(chunk);
      });
      ServerTickEvents.END_SERVER_TICK.register(AncientFarmSmoke::maskedServer);
      List<String> report = new ArrayList<>(), failures = new ArrayList<>();
      try (var session = ctx.worldBuilder().create()) {
         var server = session.getServer();
         ctx.runOnClient(mc -> mc.options.renderDistance().set(6));
         int place = 0;
         for (Reveal mode : Reveal.values()) {
            // A plain charge and the tenfold dynamite of the server this farm is used on.
            for (float strength : mode == Reveal.UPDATE || mode == Reveal.NOTHING || mode == Reveal.WALK ? new float[]{4, 20} : new float[]{20}) {
               enter(ctx, server, ++place * 512);
               String line = farm(ctx, server, mode, strength, failures);
               report.add(line);
               System.out.println("[AncientFarmSmoke] " + line);
            }
         }
         enter(ctx, server, ++place * 512);
         xray(ctx, server, report, failures);
         // Closing the world deadlocks the test threads when the server is behind and has no idle time in its tick.
         server.runOnServer(s -> set(s, "nextTickTimeNanos", Util.getNanos()));
      }
      report.forEach(line -> System.out.println("[AncientFarmSmoke] summary: " + line));
      ctx.runOnClient(mc -> {
         var title = new net.minecraft.client.gui.screens.TitleScreen();
         mc.gui.screen = title;
         title.added();
         title.init(mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight());
      });
      if (!failures.isEmpty()) throw new AssertionError(String.join("\n", failures));
   }

   /** Solid netherrack without natural debris, so that every find in a run comes from the test. */
   private static void prepare(LevelChunk chunk) {
      LevelChunkSection[] sections = chunk.getSections();
      for (int index = 0; index < sections.length; index++) {
         int bottom = SectionPos.sectionToBlockCoord(chunk.getSectionYFromSectionIndex(index));
         for (int cell = 0; cell < 4096; cell++) {
            BlockPos pos = chunk.getPos().getBlockAt(cell & 15, bottom + (cell >> 8), cell >> 4 & 15);
            BlockPos from = pos.subtract(home);
            boolean inside = Math.abs(from.getX()) <= HALF && Math.abs(from.getZ()) <= HALF && pos.getY() >= BOTTOM && pos.getY() <= TOP;
            boolean room = Math.abs(from.getX()) <= 3 && Math.abs(from.getZ()) <= 3 && from.getY() >= 0 && from.getY() <= 2;
            if (room) sections[index].setBlockState(cell & 15, cell >> 8, cell >> 4 & 15, Blocks.AIR.defaultBlockState());
            else if (inside || sections[index].getBlockState(cell & 15, cell >> 8, cell >> 4 & 15).is(Blocks.ANCIENT_DEBRIS)) {
               sections[index].setBlockState(cell & 15, cell >> 8, cell >> 4 & 15, ROCK);
            }
         }
      }
   }

   private static void enter(ClientGameTestContext ctx, TestServerContext server, int x) {
      charge = null;
      chargeId = blastAge = -1;
      reveal = Reveal.NOTHING;
      hidden.clear();
      shown.clear();
      server.runOnServer(s -> {
         ServerLevel nether = s.getLevel(Level.NETHER);
         BlockPos spot = new BlockPos(x, 104, 0);
         // The survey avoids these biomes.
         search:
         for (int z = 0; ; z += 64) {
            spot = new BlockPos(x, 104, z);
            for (int dx = -64; dx <= 64; dx += 16) for (int dz = -64; dz <= 64; dz += 16) for (int y = 80; y <= 120; y += 10) {
               var biome = nether.getUncachedNoiseBiome(spot.getX() + dx >> 2, y >> 2, spot.getZ() + dz >> 2);
               if (biome.is(Biomes.BASALT_DELTAS) || biome.is(Biomes.WARPED_FOREST)) continue search;
            }
            break;
         }
         home = spot;
         ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
         s.getCommands().performPrefixedCommand(s.createCommandSourceStack(), "gamemode survival @a");
         s.getCommands().performPrefixedCommand(s.createCommandSourceStack(), "clear @a");
         s.getCommands().performPrefixedCommand(s.createCommandSourceStack(),
            "execute in minecraft:the_nether run tp @a " + (spot.getX() + 0.5) + " " + spot.getY() + " " + (spot.getZ() + 0.5) + " 0 0");
         for (String command : List.of(
            "effect give @a fire_resistance infinite 0 true", "effect give @a resistance infinite 4 true",
            "effect give @a saturation infinite 0 true", "effect give @a night_vision infinite 0 true",
            "item replace entity @a hotbar.0 with diamond_pickaxe[enchantments={efficiency:5}]",
            "item replace entity @a hotbar.1 with tnt 1", "item replace entity @a hotbar.2 with flint_and_steel")) {
            s.getCommands().performPrefixedCommand(s.createCommandSourceStack(), command);
         }
         player.getAbilities().mayfly = player.getAbilities().flying = true;
         player.onUpdateAbilities();
      });
      BlockPos corner = server.computeOnServer(s -> home.offset(HALF, 0, HALF));
      ctx.waitFor(mc -> mc.level != null && mc.level.dimension() == Level.NETHER && mc.player.distanceToSqr(Vec3.atCenterOf(home)) < 9
         && mc.level.getBlockState(corner).is(Blocks.NETHERRACK) && mc.level.getBlockState(corner.offset(-2 * HALF, 0, -2 * HALF)).is(Blocks.NETHERRACK), 1200);
      ctx.waitTicks(40);
   }

   /** Sample the rendered camera after alignment. A tick can contain several frames or extra render passes. */
   private static final class CameraCheck {
      private final AhEvent2<AimAssistEvent3> render = event -> sample();
      private int lastTick = -1, frames, reversals, overshoots;
      private float lastYaw, lastPitch, peakTurn;

      private void sample() {
         Minecraft mc = Minecraft.getInstance();
         Object pilot = field(farm(), "pilot");
         if (pilot == null || mc.player == null) return;
         var camera = mc.gameRenderer.mainCamera();
         int tick = mc.player.tickCount;
         if ((int)field(pilot, "turnedAt") != tick) return;
         float yaw = camera.yRot(), pitch = camera.xRot();
         float turn = (float)field(pilot, "turn"), tilt = (float)field(pilot, "tilt");
         if (Math.max(Math.abs(turn), Math.abs(tilt)) < 0.1f) return;
         peakTurn = Math.max(peakTurn, (float)Math.hypot(turn, tilt));
         float remainingYaw = Mth.wrapDegrees(mc.player.getYRot() - yaw);
         float remainingPitch = mc.player.getXRot() - pitch;
         if (outside(remainingYaw, turn) || outside(remainingPitch, tilt)) overshoots++;
         if (lastTick == tick && (Mth.wrapDegrees(yaw - lastYaw) * Math.signum(turn) < -0.001f
            || (pitch - lastPitch) * Math.signum(tilt) < -0.001f)) {
            if (reversals++ == 0) System.out.println("[AncientFarmSmoke] reversed on tick " + tick + " from "
               + lastYaw + "/" + lastPitch + " to " + yaw + "/" + pitch + " during " + turn + "/" + tilt);
         }
         lastYaw = yaw;
         lastPitch = pitch;
         lastTick = tick;
         frames++;
      }

      private static boolean outside(float remaining, float step) {
         return remaining < Math.min(0, step) - 0.002f || remaining > Math.max(0, step) + 0.002f;
      }
   }

   private static String farm(ClientGameTestContext ctx, TestServerContext server, Reveal mode, float strength, List<String> failures) {
      reveal = mode;
      power = strength;
      if (mode == Reveal.LATE) ctx.runOnClient(AncientFarmSmoke::slowBlast);
      boolean bridge = mode == Reveal.BRIDGE || mode == Reveal.OVERHANG;
      boolean walking = bridge || mode == Reveal.STAIR || mode == Reveal.WALK;
      if (walking) {
         server.runOnServer(s -> {
            var player = s.getPlayerList().getPlayers().getFirst();
            player.getAbilities().mayfly = player.getAbilities().flying = false;
            player.onUpdateAbilities();
         });
         server.runCommand("item replace entity @a hotbar.3 with netherrack 32");
         ctx.waitFor(mc -> !mc.player.getAbilities().mayfly && mc.player.onGround(), 100);
      }
      boolean existing = mode == Reveal.LEFT || mode == Reveal.EDGE || bridge || mode == Reveal.STAIR;
      if (existing) {
         server.runCommand("clear @a tnt");
         server.runOnServer(s -> {
            ServerLevel level = s.getLevel(Level.NETHER);
            if (bridge) {
               for (BlockPos p : BlockPos.betweenClosed(home.offset(1, -5, -4), home.offset(3, 2, 4))) {
                  level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
               }
               // One start requires landing on a ledge, the other clearing the overhang above a gap.
               level.setBlock(home.offset(1, mode == Reveal.BRIDGE ? 0 : 1, 0), ROCK, Block.UPDATE_ALL);
               for (BlockPos p : BlockPos.betweenClosed(home.offset(4, 0, 0), home.offset(7, 1, 0))) {
                  level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
               }
               hidden.add(home.offset(8, 1, 0));
            } else if (mode == Reveal.STAIR) {
               for (BlockPos p : BlockPos.betweenClosed(home.offset(1, 2, -2), home.offset(8, 4, 2))) {
                  level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
               }
               for (BlockPos p : BlockPos.betweenClosed(home.offset(3, 0, -4), home.offset(3, 1, 4))) {
                  level.setBlock(p, Blocks.BEDROCK.defaultBlockState(), Block.UPDATE_ALL);
               }
               hidden.add(home.offset(8, 3, 0));
            } else if (mode == Reveal.EDGE) {
               hidden.add(home.offset(3, 1, 1));
               s.getLevel(Level.NETHER).setBlock(home.offset(2, 1, 1), ROCK, Block.UPDATE_ALL);
            } else hidden.addAll(List.of(home.offset(9, 2, 3), home.offset(-4, 1, 2), home.offset(-2, -11, 12)));
            for (BlockPos pos : hidden) s.getLevel(Level.NETHER).setBlock(pos, DEBRIS, Block.UPDATE_ALL);
         });
         ctx.waitTicks(10);
      }
      if (mode == Reveal.FAKES) {
         ctx.runOnClient(AncientFarmSmoke::fakeClosedBlocks);
         ctx.runOnClient(AncientFarmSmoke::correctFakes);
      }
      CameraCheck camera = new CameraCheck();
      ctx.runOnClient(mc -> {
         DimasikClient.m_9057().m_9051().m_9713(camera);
         ((MultiChoiceSetting)field(farm(), "movement")).m_1766(walking ? "Без флая" : "Полёт");
         ((MultiChoiceSetting)field(farm(), "aiming")).m_1766("Живое");
         farm().m_792();
      });
      String phase = "";
      StringBuilder phases = new StringBuilder();
      Set<Integer> sides = new LinkedHashSet<>();
      int ticks = 0, inspecting = 0;
      double nearest = Double.MAX_VALUE, farthest = 0;
      double highest = Double.NEGATIVE_INFINITY, lastHeight = 0;
      boolean movedForEdge = false, flew = false, fell = false;
      for (; ticks < 2400 && ctx.computeOnClient(mc -> farm().m_776()); ticks++) {
         String now = ctx.computeOnClient(mc -> String.valueOf(field(farm(), "phase")));
         if (!now.equals(phase)) phases.append(phases.isEmpty() ? "" : " ").append(now).append('@').append(ticks);
         phase = now;
         if (walking) {
            flew |= ctx.computeOnClient(mc -> mc.player.getAbilities().flying || mc.player.getAbilities().mayfly);
            if (bridge) fell |= ctx.computeOnClient(mc -> mc.player.getY() < home.getY() - 0.1);
         }
         if (mode == Reveal.EDGE && now.equals("MINE")) {
            movedForEdge |= ctx.computeOnClient(mc -> mc.level.getBlockState(home.offset(3, 1, 1)).is(Blocks.ANCIENT_DEBRIS)
               && (mc.player.position().distanceTo(Vec3.atBottomCenterOf(home)) > 0.4
                  || !mc.level.getBlockState(home.offset(2, 1, 1)).is(Blocks.NETHERRACK)));
         }
         if (now.equals("INSPECT") && charge != null) {
            Vec3 from = ctx.computeOnClient(mc -> mc.player.position()).subtract(Vec3.atBottomCenterOf(charge));
            sides.add((int)Math.floor((Math.atan2(from.z, from.x) + Math.PI) / (Math.PI / 4)) % 8);
            if (++inspecting == 60) ctx.takeScreenshot("ancientfarm-lap-" + (int)strength);
            highest = Math.max(highest, from.y);
            lastHeight = from.y;
            nearest = Math.min(nearest, from.length());
            farthest = Math.max(farthest, from.length());
         }
         ctx.waitTick();
      }
      boolean finished = ctx.computeOnClient(mc -> !farm().m_776());
      ctx.waitTicks(10);
      int mined = ctx.computeOnClient(mc -> mc.player.getInventory().countItem(Items.ANCIENT_DEBRIS));
      int planted = hidden.size();
      boolean alive = ctx.computeOnClient(mc -> mc.player.isAlive());
      ctx.runOnClient(mc -> {
         DimasikClient.m_9057().m_9051().m_9715(camera);
         if (farm().m_776()) farm().m_777();
      });
      String line = mode + " power " + (int)strength + ": debris " + mined + "/" + planted + ", " + ticks + " ticks, lap " + inspecting
         + " ticks over " + sides.size() + "/8 sides" + (inspecting > 0 ? String.format(java.util.Locale.ROOT, " at %.1f..%.1f blocks", nearest, farthest) : "")
         + (inspecting > 0 ? String.format(java.util.Locale.ROOT, ", peak/end Y offsets %.1f/%.1f", highest, lastHeight) : "")
         + ", turning frames " + camera.frames + ", peak degrees/tick " + camera.peakTurn
         + ", reversals " + camera.reversals + ", overshoots " + camera.overshoots
         + ", blast seen: " + (blastAge >= 0) + " | " + phases;
      if (!finished || !alive || (blastAge < 0) != existing) failures.add("did not finish: " + line);
      if (camera.frames == 0 || camera.peakTurn > 24 || camera.reversals != 0 || camera.overshoots != 0) failures.add("camera: " + line);
      if (movedForEdge) failures.add("missed exposed face: " + line);
      if (flew || fell) failures.add("left the ground route: " + line);
      if (bridge && !server.computeOnServer(s -> {
         int y = s.getLevel(Level.NETHER).getBlockState(home.offset(1, 0, 0)).is(Blocks.NETHERRACK) ? 0 : -1;
         for (int x = 1; x <= 3; x++) if (!s.getLevel(Level.NETHER).getBlockState(home.offset(x, y, 0)).is(Blocks.NETHERRACK)) return false;
         return true;
      })) failures.add("missing bridge: " + line);
      if (mode == Reveal.STAIR && !server.computeOnServer(s -> s.getLevel(Level.NETHER).getBlockState(home.offset(2, 0, 0)).is(Blocks.NETHERRACK))) {
         failures.add("missing step: " + line);
      }
      if (mode == Reveal.NOTHING && strength > 10 && (highest < 4 || lastHeight > -4)) failures.add("incomplete descent: " + line);
      if (mined != planted) failures.add("debris left behind: " + line);
      if (phases.toString().split("MINE@", -1).length - 1 > planted) failures.add("went for debris that is not there: " + line);
      if (mode == Reveal.NOTHING && sides.size() < 8) failures.add("no full lap: " + line);
      return line;
   }

   /** Runs on the server thread: strengthens the charge and shows the debris the way the current run asks for. */
   private static void maskedServer(MinecraftServer server) {
      ServerLevel nether = server.getLevel(Level.NETHER);
      if (nether == null || server.getPlayerList().getPlayers().isEmpty()) return;
      ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
      PrimedTnt burning = null;
      for (var entity : nether.getAllEntities()) if (entity instanceof PrimedTnt tnt) burning = tnt;
      if (burning != null) {
         if (charge == null) {
            charge = burning.blockPosition();
            chargeId = burning.getId();
            set(burning, "explosionPower", power);
            if (reveal != Reveal.NOTHING && reveal != Reveal.SIGHT) {
               // The real craters are 18 blocks wide and keep debris far from the charge.
               int far = power > 10 ? 12 : 3;
               for (BlockPos pos : List.of(charge.offset(far - 1, 1, 2), charge.offset(-2, 1 - far, 1), charge.offset(1, far - 2, -far + 1))) hidden.add(pos);
            }
         }
         return;
      }
      if (charge == null) return;
      if (++blastAge == 0 && reveal == Reveal.SIGHT) hideBehindCorners(nether, player);
      for (BlockPos pos : hidden) {
         if (shown.contains(pos)) continue;
         switch (reveal) {
            case UPDATE, LATE, FAKES, WALK -> nether.setBlock(pos, DEBRIS, Block.UPDATE_ALL);
            case CHUNK -> {
               // After the crater has been sent, so the resent chunk is the only source.
               if (blastAge < 2) continue;
               LevelChunk chunk = nether.getChunkAt(pos);
               chunk.setBlockState(pos, DEBRIS, 0);
               player.connection.send(new ClientboundLevelChunkWithLightPacket(chunk, nether.getLightEngine(), null, null));
            }
            case SIGHT -> {
               if (!sees(nether, player, pos)) continue;
               nether.setBlock(pos, DEBRIS, Block.UPDATE_ALL);
            }
            default -> { }
         }
         shown.add(pos);
      }
   }

   private static boolean sees(ServerLevel level, ServerPlayer player, BlockPos pos) {
      var hit = level.clip(new ClipContext(player.getEyePosition(), Vec3.atCenterOf(pos), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
      return hit.getType() == HitResult.Type.MISS || hit.getBlockPos().equals(pos);
   }

   /** Three spots of the fresh crater that cannot be seen from the place where the player waited for the blast. */
   private static void hideBehindCorners(ServerLevel level, ServerPlayer player) {
      Random random = new Random(5);
      for (int tries = 0; hidden.size() < 3 && tries < 20000; tries++) {
         BlockPos pos = charge.offset(random.nextInt(25) - 12, random.nextInt(19) - 9, random.nextInt(25) - 12);
         boolean open = false;
         for (Direction side : Direction.values()) open |= level.getBlockState(pos.relative(side)).isAir();
         if (open && pos.distSqr(charge) > 36 && pos.distSqr(charge) < 144 && !sees(level, player, pos)
            && hidden.stream().allMatch(other -> other.distSqr(pos) > 64)) hidden.add(pos);
      }
   }

   /** The entity is gone at once, the blocks of a large explosion follow when the server has worked through it. */
   private static void slowBlast(Minecraft mc) {
      Channel channel = (Channel)field(mc.getConnection().getConnection(), "channel");
      channel.pipeline().addBefore("packet_handler", "slow_blast", new ChannelInboundHandlerAdapter() {
         private final Queue<Object> held = new ArrayDeque<>();
         private boolean holding;

         @Override
         public void channelRead(ChannelHandlerContext context, Object message) {
            if (!holding && message instanceof ClientboundRemoveEntitiesPacket removed && removed.getEntityIds().contains(chargeId)) {
               holding = true;
               context.executor().schedule(() -> {
                  while (!held.isEmpty()) context.fireChannelRead(held.remove());
                  context.pipeline().remove(this);
               }, 3, TimeUnit.SECONDS);
            }
            if (holding && (message instanceof ClientboundSectionBlocksUpdatePacket || message instanceof ClientboundBlockUpdatePacket
               || message instanceof ClientboundLevelChunkWithLightPacket)) held.add(message);
            else context.fireChannelRead(message);
         }
      });
   }

   /** Every closed block may turn into fake ore or fake air. Returns the number of ores. */
   private static int fakeClosedBlocks(Minecraft mc) {
      Random random = new Random(7);
      masked.clear();
      for (BlockPos pos : BlockPos.betweenClosed(home.offset(-HALF + 1, 0, -HALF + 1).atY(BOTTOM + 1), home.offset(HALF - 1, 0, HALF - 1).atY(TOP - 1))) {
         boolean shut = mc.level.getBlockState(pos).is(Blocks.NETHERRACK);
         for (Direction side : Direction.values()) shut &= mc.level.getBlockState(pos.relative(side)).isRedstoneConductor(mc.level, pos);
         if (shut) masked.add(pos.immutable());
      }
      int ores = 0;
      for (var cells = masked.iterator(); cells.hasNext(); ) {
         BlockPos pos = cells.next();
         int roll = random.nextInt(9);
         if (roll < 2) clientBlock(mc, pos, roll == 0 ? DEBRIS : Blocks.AIR.defaultBlockState());
         else cells.remove();
         if (roll == 0) ores++;
      }
      return ores;
   }

   /** Whatever is opened gets its real neighbours two blocks deep, like on a server with the anti-xray. */
   private static void correctFakes(Minecraft mc) {
      Channel channel = (Channel)field(mc.getConnection().getConnection(), "channel");
      channel.pipeline().addBefore("packet_handler", "correct_fakes", new ChannelInboundHandlerAdapter() {
         @Override
         public void channelRead(ChannelHandlerContext context, Object message) {
            Set<BlockPos> opened = new HashSet<>();
            if (message instanceof ClientboundSectionBlocksUpdatePacket section) section.runUpdates((pos, state) -> {
               masked.remove(pos);
               if (state.isAir()) opened.add(pos.immutable());
            });
            if (message instanceof ClientboundBlockUpdatePacket block) {
               masked.remove(block.getPos());
               if (block.getBlockState().isAir()) opened.add(block.getPos());
            }
            context.fireChannelRead(message);
            for (BlockPos pos : opened) for (BlockPos near : BlockPos.withinManhattan(pos, 2, 2, 2)) {
               if (near.distManhattan(pos) <= 2 && masked.remove(near)) {
                  context.fireChannelRead(new ClientboundBlockUpdatePacket(near.immutable(), ROCK));
               }
            }
         }
      });
   }

   private static void xray(ClientGameTestContext ctx, TestServerContext server, List<String> report, List<String> failures) {
      BlockPos open = home.offset(4, 1, 0), closed = home.offset(12, 4, 6), resent = home.offset(-9, 3, 5), bundled = home.offset(5, -6, -8);
      server.runOnServer(s -> {
         s.getLevel(Level.NETHER).setBlock(open, DEBRIS, Block.UPDATE_ALL);
         s.getLevel(Level.NETHER).setBlock(closed, DEBRIS, Block.UPDATE_ALL);
      });
      ctx.waitTicks(5);
      ctx.runOnClient(mc -> {
         if (xray().m_776()) xray().m_777();
         xray().m_792();
      });
      ctx.waitTicks(100);
      expect(ctx, "without masking", Set.of(open, closed), report, failures);

      server.runOnServer(s -> {
         s.getLevel(Level.NETHER).setBlock(resent, DEBRIS, Block.UPDATE_ALL);
         s.getPlayerList().getPlayers().getFirst().connection.send(new ClientboundBundlePacket(List.of(new ClientboundBlockUpdatePacket(bundled, DEBRIS))));
      });
      ctx.waitTicks(10);
      // The server hides closed debris again when it resends the chunk.
      ctx.runOnClient(mc -> clientBlock(mc, resent, ROCK));
      ctx.waitTicks(100);
      expect(ctx, "updates, a bundle and a masked resend", Set.of(open, closed, resent, bundled), report, failures);

      server.runOnServer(s -> {
         for (BlockPos pos : List.of(closed, resent, bundled)) s.getLevel(Level.NETHER).setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
         // The client alone knows about the bundled one.
         s.getPlayerList().getPlayers().getFirst().connection.send(new ClientboundBlockUpdatePacket(bundled, ROCK));
      });
      ctx.waitTicks(10);
      expect(ctx, "after they were mined", Set.of(open), report, failures);

      long nanos = ctx.computeOnClient(mc -> {
         long start = System.nanoTime();
         for (int i = 0; i < 400; i++) {
            set(xray(), "ticks", i);
            call(xray(), "scanChunks");
         }
         return (System.nanoTime() - start) / 400;
      });
      report.add("xray scan: " + nanos / 1000 + " us per tick");
      int fakes = ctx.computeOnClient(mc -> {
         xray().m_777();
         int ores = fakeClosedBlocks(mc);
         xray().m_792();
         return ores;
      });
      ctx.waitTicks(100);
      server.runOnServer(s -> s.getLevel(Level.NETHER).setBlock(closed, DEBRIS, Block.UPDATE_ALL));
      ctx.waitTicks(100);
      expect(ctx, "with an update among " + fakes + " fakes", Set.of(closed), report, failures);
      ctx.runOnClient(mc -> xray().m_777());
   }

   private static void expect(ClientGameTestContext ctx, String state, Set<BlockPos> wanted, List<String> report, List<String> failures) {
      Set<BlockPos> known = ctx.computeOnClient(mc -> new HashSet<>(xray().debrisPositions()));
      String line = "xray " + state + ": " + known.size() + " known, " + wanted.size() + " wanted";
      report.add(line);
      System.out.println("[AncientFarmSmoke] " + line);
      if (!known.equals(wanted)) failures.add(line + (known.size() < 10 ? " " + known + " instead of " + wanted : ""));
   }

   /** Writes past the level, the way a chunk packet does. */
   private static void clientBlock(Minecraft mc, BlockPos pos, BlockState state) {
      LevelChunk chunk = mc.level.getChunkAt(pos);
      chunk.getSection(chunk.getSectionIndex(pos.getY())).setBlockState(pos.getX() & 15, pos.getY() & 15, pos.getZ() & 15, state);
   }

   private static AncientFarm farm() {
      return DimasikClient.m_9057().m_9049().m_2801().getAncientFarm();
   }

   private static Xray xray() {
      return (Xray)field(farm(), "xray");
   }

   private static Field find(Object owner, String name) {
      for (Class<?> type = owner.getClass(); type != null; type = type.getSuperclass()) {
         for (Field field : type.getDeclaredFields()) {
            if (!field.getName().equals(name)) continue;
            field.setAccessible(true);
            return field;
         }
      }
      throw new AssertionError("No field " + name);
   }

   private static Object field(Object owner, String name) {
      try {
         return find(owner, name).get(owner);
      } catch (IllegalAccessException error) {
         throw new AssertionError(error);
      }
   }

   private static void set(Object owner, String name, Object value) {
      try {
         find(owner, name).set(owner, value);
      } catch (IllegalAccessException error) {
         throw new AssertionError(error);
      }
   }

   private static void call(Object owner, String name) {
      try {
         var method = owner.getClass().getDeclaredMethod(name);
         method.setAccessible(true);
         method.invoke(owner);
      } catch (ReflectiveOperationException error) {
         throw new AssertionError(error);
      }
   }
}
