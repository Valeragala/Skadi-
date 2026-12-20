package dev.dimasik.client.system.graphics.skadi;

import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.module.render.TargetESP;
import dev.dimasik.client.system.combat.AimAssistUtils2;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.gui.pip.GuiEntityRenderState;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector2f;
import org.joml.Vector3f;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * TargetESP's preview inside the ClickGui: a dummy player with the chosen effect around it, drawn in the settings box
 * instead of on the player in the world.
 *
 * <p>The model goes through the vanilla picture-in-picture entity renderer, which draws it into its own little colour
 * and depth texture. The effects are world-space code, so they are run right after the model, inside that same pass:
 * {@link SkadiSurface} points them at that texture, the pass's own projection is already current, and the camera is
 * briefly moved onto the dummy so "camera relative" means "relative to the dummy". The matrix handed to the effects is
 * the very one the entity renderer used, so effect and model sit in the same place.
 */
public final class TargetEspPreview {
   private static final TargetEspPreview INSTANCE = new TargetEspPreview();
   private static final int DUMMY_ID_BASE = 1_000_000;
   private static final int LIGHT = 15728880;
   private static final float BODY_ROT = 180.0F;
   private static final float MODEL_FEET_LIFT = 0.05F;
   private static final float IDLE_SPIN_PER_SECOND = 7.0F;
   private static final float DRAG_DEGREES_PER_PIXEL = 1.6F;
   private static final float MAX_TILT = 38.0F;
   private static final long ACTIVE_WINDOW_MS = 120L;

   private final Map<EntityRenderState, Angles> pending = new IdentityHashMap<>();
   private RemotePlayer dummy;
   private ClientLevel dummyLevel;
   private float spin;
   private float tilt;
   private boolean dragging;
   private long lastIdleSpin;
   private long lastRequest;

   private TargetEspPreview() {
   }

   public static TargetEspPreview get() {
      return INSTANCE;
   }

   /** True while the ClickGui is showing the box, so the world render steps out of the way. */
   public boolean active() {
      return System.currentTimeMillis() - this.lastRequest <= ACTIVE_WINDOW_MS;
   }

   public void beginDrag() {
      this.dragging = true;
   }

   public void endDrag() {
      this.dragging = false;
   }

   public boolean dragging() {
      return this.dragging;
   }

   public void drag(float dx, float dy) {
      this.spin = wrap(this.spin + dx * DRAG_DEGREES_PER_PIXEL);
      this.tilt = Math.clamp(this.tilt + dy * DRAG_DEGREES_PER_PIXEL, -MAX_TILT, MAX_TILT);
   }

   /** Drops the dummy and the effect state; called when the box goes away. */
   public void close() {
      this.dragging = false;
      this.dummy = null;
      this.dummyLevel = null;
      this.pending.clear();
      TargetESP module = module();
      if (module != null) module.closePreview();
   }

   /**
    * Puts the dummy into the ClickGui at the given box, in the client's own gui coordinates, and marks the frame so the
    * effects are drawn on top of it.
    *
    * @param blockSize how many gui pixels one block of the dummy takes
    */
   public void submit(GuiGraphicsExtractor graphics, float x, float y, float width, float height, float blockSize,
                      float partialTick) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null || mc.player == null || graphics == null) return;
      Window window = mc.getWindow();
      if (window.isIconified() || window.getScreenWidth() <= 0 || window.getScreenHeight() <= 0) return;
      float guiScale = window.getGuiScale();
      if (!Float.isFinite(guiScale) || guiScale <= 0.0F || width <= 0.0F || height <= 0.0F) return;

      Vector2f min = AimAssistUtils2.m_2699(x, y);
      Vector2f max = AimAssistUtils2.m_2699(x + width, y + height);
      if (!Float.isFinite(min.x) || !Float.isFinite(min.y) || !Float.isFinite(max.x) || !Float.isFinite(max.y)) return;
      int x0 = Math.round(min.x / guiScale);
      int y0 = Math.round(min.y / guiScale);
      int x1 = Math.round(max.x / guiScale);
      int y1 = Math.round(max.y / guiScale);
      if (x1 <= x0 || y1 <= y0) return;

      RemotePlayer entity = dummy();
      if (entity == null) return;
      this.lastRequest = System.currentTimeMillis();
      this.idleSpin();

      EntityRenderState state = mc.getEntityRenderDispatcher().extractEntity(entity, partialTick);
      state.lightCoords = LIGHT;
      state.shadowPieces.clear();
      state.outlineColor = 0;
      if (state instanceof LivingEntityRenderState living) {
         living.isInvisible = false;
         living.isInvisibleToPlayer = false;
         living.bodyRot = BODY_ROT;
         living.yRot = 0.0F;
         living.xRot = 0.0F;
         living.pose = Pose.STANDING;
         if (living.scale != 0.0F) {
            living.boundingBoxWidth = living.boundingBoxWidth / living.scale;
            living.boundingBoxHeight = living.boundingBoxHeight / living.scale;
         }

         living.scale = 1.0F;
      }

      // Rotation is kept as rotateX(180 + tilt) * rotateY(spin) on purpose: its inverse is a plain yaw/pitch camera,
      // which is what the effects are written against.
      Quaternionf rotation = new Quaternionf()
         .rotateX((float)Math.toRadians(180.0F + this.tilt))
         .rotateY((float)Math.toRadians(this.spin));
      Quaternionf cameraAngle = new Quaternionf().rotateY((float)Math.toRadians(this.spin));
      Vector3f translation = new Vector3f(0.0F, state.boundingBoxHeight / 2.0F + MODEL_FEET_LIFT, 0.0F);
      float ratio = (max.x - min.x) / width;
      float scale = Math.max(1.0F, blockSize * ratio / guiScale);

      this.pending.clear();
      this.pending.put(state, new Angles(this.spin + 180.0F, 180.0F + this.tilt));
      graphics.entity(state, scale, translation, rotation, cameraAngle, x0, y0, x1, y1);
   }

   /** Forgets a submission the picture-in-picture renderer threw away. */
   public void discard(EntityRenderState state) {
      this.pending.remove(state);
   }

   /**
    * Draws the effects into the picture-in-picture pass the model was just rendered in. Called from the renderer's own
    * pass, where the projection is already the box's.
    */
   public void renderInto(GuiEntityRenderState state, GpuTexture texture, GpuTextureView colorView,
                          GpuTextureView depthView, int scaleFactor) {
      Angles angles = this.pending.remove(state.renderState());
      if (angles == null || texture == null || colorView == null) return;
      TargetESP module = module();
      RemotePlayer entity = this.dummy;
      if (module == null || entity == null) return;
      int width = texture.getWidth(0);
      int height = texture.getHeight(0);
      if (width <= 0 || height <= 0) return;

      float scale = Math.max(0.001F, state.scale() * scaleFactor);
      Matrix4f base = new Matrix4f(RenderSystem.getModelViewStack())
         .translate(width * 0.5F, height * 0.5F, 0.0F)
         .scale(scale, scale, -scale)
         .translate(state.translation())
         .rotate(state.rotation());
      if (!base.isFinite()) return;

      Minecraft mc = Minecraft.getInstance();
      Camera camera = mc.gameRenderer.mainCamera();
      Vec3 cameraPos = camera.position();
      float cameraYaw = camera.yRot();
      float cameraPitch = camera.xRot();
      Quaternionf cameraRotation = new Quaternionf(camera.rotation());
      SkadiSurface.begin(texture, colorView, depthView, width, height);

      try {
         camera.setPosition(entity.position());
         camera.setRotation(angles.yaw(), angles.pitch());
         module.renderPreview(entity, base, mc.getDeltaTracker().getGameTimeDeltaPartialTick(false));
      } catch (Throwable ignored) {
         // A preview is never worth taking the frame down with it.
      } finally {
         camera.setPosition(cameraPos);
         camera.setRotation(cameraYaw, cameraPitch);
         camera.rotation().set(cameraRotation);
         SkadiSurface.end();
      }
   }

   private void idleSpin() {
      long now = System.currentTimeMillis();
      long previous = this.lastIdleSpin;
      this.lastIdleSpin = now;
      if (this.dragging || previous == 0L) return;
      float seconds = Math.min(0.25F, (now - previous) / 1000.0F);
      this.spin = wrap(this.spin + seconds * IDLE_SPIN_PER_SECOND);
   }

   private RemotePlayer dummy() {
      Minecraft mc = Minecraft.getInstance();
      ClientLevel level = mc.level;
      if (level == null || mc.player == null) return null;
      if (this.dummy == null || this.dummyLevel != level) {
         final PlayerSkin skin = mc.player.getSkin();
         this.dummy = new RemotePlayer(level, new GameProfile(UUID.randomUUID(), "Target")) {
            @Override
            public PlayerSkin getSkin() {
               return skin;
            }
         };
         this.dummy.setHealth(20.0F);
         int id = DUMMY_ID_BASE;
         while (level.getEntity(id) != null) {
            id++;
         }

         this.dummy.setId(id);
         this.dummyLevel = level;
      }

      Vec3 at = mc.player.position();
      this.dummy.setPos(at.x, at.y, at.z);
      this.dummy.setOldPosAndRot();
      return this.dummy;
   }

   private static float wrap(float degrees) {
      float wrapped = degrees % 360.0F;
      return wrapped < 0.0F ? wrapped + 360.0F : wrapped;
   }

   private static TargetESP module() {
      DimasikClient client = DimasikClient.m_9057();
      if (client == null || client.m_9049() == null || client.m_9049().m_2801() == null) return null;
      return client.m_9049().m_2801().getTargetESP();
   }

   /** The dummy's angles, as the camera the effects are drawn with. */
   private record Angles(float yaw, float pitch) {
   }
}
