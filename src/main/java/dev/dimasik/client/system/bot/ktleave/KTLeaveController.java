package dev.dimasik.client.system.bot.ktleave;

import dev.dimasik.client.system.bot.util.BotKeybinds;
import dev.dimasik.client.system.bot.setting.BindSetting;
import dev.dimasik.client.system.bot.setting.ModeSetting;
import dev.dimasik.client.system.bot.setting.Setting;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class KTLeaveController {
   private static final Set<KTLeaveController> ACTIVE = ConcurrentHashMap.newKeySet();
   public final ModeSetting mode;
   public final BindSetting trigger = new BindSetting("Бинд телепортации", -1);
   private final AtomicBoolean requested = new AtomicBoolean();
   private boolean keyDown;
   private BlockPos target;
   private Level activeWorld;
   private int clicks;
   private int delay;
   private long lastSignal;

   public KTLeaveController(String defaultMode) {
      this.mode = new ModeSetting("Режим", defaultMode, "Играющий", "Тепающий");
      this.trigger.setVisible(() -> this.mode.is("Играющий"));
      this.mode.onChange(value -> this.reset());
   }

   public Setting<?>[] settings() {
      return new Setting[]{this.mode, this.trigger};
   }

   public void activate() {
      this.reset();
      ACTIVE.add(this);
   }

   public void deactivate() {
      ACTIVE.remove(this);
      this.reset();
   }

   public void reset() {
      this.requested.set(false);
      this.keyDown = true;
      this.target = null;
      this.activeWorld = null;
      this.clicks = 0;
      this.delay = 0;
      this.lastSignal = 0L;
   }

   private boolean requestReceivers() {
      boolean found = false;

      for (KTLeaveController receiver : ACTIVE) {
         if (receiver != this && receiver.mode.is("Тепающий")) {
            receiver.requested.set(true);
            found = true;
         }
      }

      return found;
   }

   public void tick(Player player, Level world, Consumer<BlockHitResult> interact, Consumer<String> feedback) {
      Minecraft mc = Minecraft.getInstance();
      boolean down = mc.gui.screen() == null && mc.isWindowActive() && BotKeybinds.isDown(this.trigger.getKey());
      boolean pressed = down && !this.keyDown;
      this.keyDown = down;
      if (player != null && world != null && player.isAlive()) {
         if (this.activeWorld != null && this.activeWorld != world) {
            this.requested.set(false);
            this.clicks = 0;
            this.target = null;
         }

         this.activeWorld = world;
         if (this.mode.is("Играющий")) {
            this.clicks = 0;
            this.requested.set(false);
            if (pressed && System.currentTimeMillis() - this.lastSignal >= 1000L) {
               this.lastSignal = System.currentTimeMillis();
               if (!this.requestReceivers()) {
                  feedback.accept("KTLeave: включите у бота режим «Тепающий».");
               }
            }
         } else {
            if (this.requested.getAndSet(false) && this.clicks == 0 && System.currentTimeMillis() - this.lastSignal >= 1000L) {
               this.lastSignal = System.currentTimeMillis();
               this.target = this.findTrapdoor(player, world);
               if (this.target == null) {
                  feedback.accept("KTLeave: рядом нет доступного люка.");
               } else {
                  this.clicks = 4;
                  this.delay = 0;
               }
            }

            if (this.clicks != 0 && this.delay-- <= 0) {
               BlockHitResult hit = this.hitTrapdoor(player, world, this.target);
               if (hit != null && !player.isSecondaryUseActive() && !player.isSpectator()) {
                  Vec3 delta = hit.getLocation().subtract(player.getEyePosition());
                  player.setYRot((float)Math.toDegrees(Math.atan2(delta.z, delta.x)) - 90.0F);
                  player.setXRot((float)(-Math.toDegrees(Math.atan2(delta.y, Math.hypot(delta.x, delta.z)))));
                  interact.accept(hit);
                  this.clicks--;
                  this.delay = 1;
               } else {
                  this.clicks = 0;
                  this.target = null;
                  feedback.accept("KTLeave: взаимодействие с люком недоступно.");
               }
            }
         }
      } else {
         this.reset();
      }
   }

   private BlockPos findTrapdoor(Player player, Level world) {
      BlockHitResult looking = world.clip(
         new ClipContext(
            player.getEyePosition(),
            player.getEyePosition().add(player.getViewVector(1.0F).scale(player.blockInteractionRange())),
            Block.OUTLINE,
            Fluid.NONE,
            player
         )
      );
      if (looking.getType() == Type.BLOCK && this.hitTrapdoor(player, world, looking.getBlockPos()) != null) {
         return looking.getBlockPos().immutable();
      } else {
         BlockPos best = null;
         double nearest = Double.MAX_VALUE;
         int range = (int)Math.ceil(player.blockInteractionRange());

         for (BlockPos pos : BlockPos.betweenClosed(player.blockPosition().offset(-range, -range, -range), player.blockPosition().offset(range, range, range))) {
            if (world.getBlockState(pos).getBlock() instanceof TrapDoorBlock) {
               BlockHitResult hit = this.hitTrapdoor(player, world, pos);
               if (hit != null) {
                  double distance = player.getEyePosition().distanceToSqr(hit.getLocation());
                  if (distance < nearest) {
                     nearest = distance;
                     best = pos.immutable();
                  }
               }
            }
         }

         return best;
      }
   }

   private BlockHitResult hitTrapdoor(Player player, Level world, BlockPos pos) {
      if (pos != null && world.getBlockState(pos).getBlock() instanceof TrapDoorBlock) {
         VoxelShape shape = world.getBlockState(pos).getShape(world, pos);
         if (shape.isEmpty()) {
            return null;
         } else {
            Vec3 center = shape.bounds().getCenter().add(pos.getX(), pos.getY(), pos.getZ());
            Vec3 eyes = player.getEyePosition();
            BlockHitResult hit = world.clip(new ClipContext(eyes, center, Block.OUTLINE, Fluid.NONE, player));
            double reach = player.blockInteractionRange();
            return hit.getType() == Type.BLOCK && hit.getBlockPos().equals(pos) && eyes.distanceToSqr(hit.getLocation()) <= reach * reach ? hit : null;
         }
      } else {
         return null;
      }
   }
}
