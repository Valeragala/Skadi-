package dev.dimasik.client.system.ui;

import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.ProjectionType;
import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.systems.RenderSystem.AutoStorageIndexBuffer;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import dev.dimasik.client.system.combat.AimAssistEvent3;
import dev.dimasik.client.system.combat.AimbotComponent5;
import dev.dimasik.client.system.core.MinecraftContext;
import dev.dimasik.client.system.visual.AmbienceComponent;
import dev.dimasik.client.system.visual.AmbienceSession3;
import dev.dimasik.client.system.visual.AmbienceUtils2;
import java.lang.ref.WeakReference;
import java.util.Optional;
import java.util.OptionalDouble;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.ProjectionMatrixBuffer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

/**
 * Снимок нового ClickGUI, который доигрывает закрытие меню уже без самого экрана.
 *
 * <p>В кадре закрытия окно рисуется в отдельную текстуру ({@link #beginCapture()} / {@link #endCapture}), а потом
 * выводится плоскостью. Плоскость ставится точно по проекции того же кадра, поэтому в момент закрытия она
 * совпадает с окном на экране. Дальше есть два варианта:
 * <ul>
 * <li>в мире: плоскость пару секунд висит на месте, её можно обойти, её закрывают блоки, и только потом играет
 * выбранная анимация ({@link HologramEffect}) или обычное затухание;</li>
 * <li>на экране: анимация начинается сразу и держится перед камерой, под ванильным HUD.</li>
 * </ul>
 */
public final class ClickGuiHologram implements MinecraftContext {
   private static final ClickGuiHologram INSTANCE = new ClickGuiHologram();

   private static final float HOLD_MS = 2000.0F;
   private static final float FADE_MS = 600.0F;
   private static final float VEIL_MS = 260.0F;
   /** Расстояние до плоскости, если перед камерой свободно. */
   private static final float DISTANCE = 2.2F;
   private static final float MIN_DISTANCE = 0.25F;
   /** Сетка лучей по площади окна: по ней плоскость ставится перед стенами и полом, а не внутри них. */
   private static final int PROBES = 5;
   /** Глубже этого пол для осколков не ищем: долететь они не успеют. */
   private static final double FLOOR_DEPTH = 24.0;
   private static final String SAMPLER = "Sampler0";

   private RenderPipeline worldPipeline;
   private RenderPipeline screenPipeline;
   private ProjectionMatrixBuffer screenProjection;
   private TextureTarget texture;
   private static boolean capturing;

   /* камера последнего отрисованного кадра мира */
   private final Matrix4f view = new Matrix4f();
   private final Matrix4f projection = new Matrix4f();
   private Vec3 camera = Vec3.ZERO;
   private WeakReference<ClientLevel> trackedLevel = new WeakReference<>(null);

   private boolean active;
   private boolean inWorld;
   /** Кадр закрытия ещё рисует само окно, на экране снимок появляется со следующего. */
   private boolean justCaptured;
   private long shownAt;
   private int veilColor;
   private WeakReference<ClientLevel> level = new WeakReference<>(null);
   /* камера в момент закрытия */
   private Vec3 anchor = Vec3.ZERO;
   private final Matrix4f shotView = new Matrix4f();
   private final Matrix4f shotProjection = new Matrix4f();
   /** Из координат плоскости в координаты относительно anchor. */
   private final Matrix4f basis = new Matrix4f();
   private HologramPlane plane;
   private ClickGuiComponent.CloseAnimation animation = ClickGuiComponent.CloseAnimation.NONE;
   private HologramEffect effect;
   private float u0;
   private float v0;
   private float u1;
   private float v1;

   private ClickGuiHologram() {
   }

   public static ClickGuiHologram get() {
      return INSTANCE;
   }

   /** Пока идёт съёмка, mainRenderTarget() отдаёт эту текстуру (см. GameRendererMixin). */
   public static RenderTarget captureTarget() {
      return capturing ? INSTANCE.texture : null;
   }

   public static boolean capturing() {
      return capturing;
   }

   /** Мир рисуется, и мы знаем камеру: плоскость есть куда поставить. */
   public boolean available() {
      return f_11537.level != null && f_11537.player != null && this.trackedLevel.get() == f_11537.level
         && !UiRenderUtils.m_2883();
   }

   public void beginCapture() {
      this.clear();
      RenderTarget main = f_11537.gameRenderer.mainRenderTarget();
      this.texture = new TextureTarget("clickgui-hologram", main.width, main.height, false, GpuFormat.RGBA8_UNORM);
      RenderSystem.getDevice().createCommandEncoder()
         .createRenderPass(() -> "clickguiHologramClear", this.texture.getColorTextureView(), Optional.of(new Vector4f(0.0F)))
         .close();
      capturing = true;
   }

   /**
    * Снятая область в пикселях экрана.
    *
    * @param margin поля вокруг корпуса, где лежит только тень
    * @param radius скругление корпуса
    * @param focusX точка удара, доля ширины корпуса
    * @param focusY точка удара, доля высоты корпуса сверху вниз
    */
   public record Shot(float x, float y, float width, float height, float margin, float radius, float focusX, float focusY,
                      int veil, int accent) {
   }

   /** Заканчивает съёмку и запускает закрытие. */
   public void endCapture(Shot shot, ClickGuiComponent.CloseAnimation animation, boolean inWorld) {
      capturing = false;
      float x = shot.x();
      float y = shot.y();
      float width = shot.width();
      float height = shot.height();
      float screenW = Math.max(1.0F, f_11537.getWindow().getScreenWidth());
      float screenH = Math.max(1.0F, f_11537.getWindow().getScreenHeight());
      this.u0 = Math.clamp(x / screenW, 0.0F, 1.0F);
      this.u1 = Math.clamp((x + width) / screenW, 0.0F, 1.0F);
      // Начало координат текстуры внизу, экрана — вверху.
      this.v0 = Math.clamp(1.0F - (y + height) / screenH, 0.0F, 1.0F);
      this.v1 = Math.clamp(1.0F - y / screenH, 0.0F, 1.0F);
      this.inWorld = inWorld;
      this.animation = animation;
      if (!this.place(shot, screenW, screenH)) {
         this.clear();
         return;
      }
      this.veilColor = shot.veil();
      this.justCaptured = true;
      this.level = new WeakReference<>(f_11537.level);
      this.shownAt = System.nanoTime();
      this.active = true;
   }

   public void clear() {
      capturing = false;
      this.active = false;
      this.plane = null;
      this.effect = null;
      if (this.texture != null) {
         this.texture.destroyBuffers();
         this.texture = null;
      }
   }

   private boolean place(Shot shot, float screenW, float screenH) {
      Matrix4f inverse = new Matrix4f(this.projection).mul(this.view).invert();
      Vector3f forward = new Matrix4f(this.view).invert().transformDirection(new Vector3f(0.0F, 0.0F, -1.0F)).normalize();
      this.anchor = this.camera;
      this.shotView.set(this.view);
      this.shotProjection.set(this.projection);

      float distance = this.inWorld ? this.freeDistance(inverse, forward) : DISTANCE;
      if (!Float.isFinite(distance)) {
         return false;
      }

      Vector3f corner = pointAt(inverse, forward, this.u0, this.v0, distance);
      Vector3f right = pointAt(inverse, forward, this.u1, this.v0, distance).sub(corner);
      Vector3f up = pointAt(inverse, forward, this.u0, this.v1, distance).sub(corner);
      float planeW = right.length();
      float planeH = up.length();
      if (!corner.isFinite() || !(planeW > 1.0E-4F) || !(planeH > 1.0E-4F)) {
         return false;
      }
      right.div(planeW);
      up.div(planeH);
      Vector3f normal = new Vector3f(forward).negate();
      this.basis.identity();
      this.basis.setColumn(0, new Vector4f(right, 0.0F));
      this.basis.setColumn(1, new Vector4f(up, 0.0F));
      this.basis.setColumn(2, new Vector4f(normal, 0.0F));
      this.basis.setColumn(3, new Vector4f(corner, 1.0F));

      // Пиксели экрана в координаты плоскости; окно могло не поместиться на экран целиком.
      float perPixel = planeW / Math.max(1.0E-3F, (this.u1 - this.u0) * screenW);
      float left = shot.x() + shot.margin() - this.u0 * screenW;
      float bottom = screenH - (shot.y() + shot.height() - shot.margin()) - this.v0 * screenH;
      float bodyLeft = Math.clamp(left * perPixel, 0.0F, planeW);
      float bodyRight = Math.clamp((left + shot.width() - shot.margin() * 2.0F) * perPixel, bodyLeft, planeW);
      float bodyBottom = Math.clamp(bottom * perPixel, 0.0F, planeH);
      float bodyTop = Math.clamp((bottom + shot.height() - shot.margin() * 2.0F) * perPixel, bodyBottom, planeH);

      // В мире осколки падают вниз, на экране — к нижнему краю, куда бы ни смотрел игрок.
      Vector3f down = this.inWorld ? new Vector3f(-right.y, -up.y, -normal.y).normalize() : new Vector3f(0.0F, -1.0F, 0.0F);
      this.plane = new HologramPlane(planeW, planeH, distance / DISTANCE, bodyLeft, bodyBottom, bodyRight, bodyTop,
         shot.radius() * perPixel, bodyLeft + (bodyRight - bodyLeft) * shot.focusX(),
         bodyTop - (bodyTop - bodyBottom) * shot.focusY(), down, shot.accent());
      return true;
   }

   /** На какое расстояние можно отставить плоскость, чтобы она не ушла в стену. */
   private float freeDistance(Matrix4f inverse, Vector3f forward) {
      ClipContext.Fluid fluid = f_11537.gameRenderer.mainCamera().getFluidInCamera() == FogType.NONE
         ? ClipContext.Fluid.ANY : ClipContext.Fluid.NONE;
      float distance = DISTANCE;
      for (int row = 0; row < PROBES; row++) {
         for (int column = 0; column < PROBES; column++) {
            float u = this.u0 + (this.u1 - this.u0) * column / (PROBES - 1);
            float v = this.v0 + (this.v1 - this.v0) * row / (PROBES - 1);
            Vec3 from = this.anchor.add(new Vec3(pointAt(inverse, forward, u, v, 0.0F)));
            Vec3 to = this.anchor.add(new Vec3(pointAt(inverse, forward, u, v, DISTANCE)));
            if (!Double.isFinite(to.lengthSqr()) || !Double.isFinite(from.lengthSqr())) {
               return Float.NaN;
            }
            HitResult hit = f_11537.level.clip(
               new ClipContext(from, to, ClipContext.Block.COLLIDER, fluid, f_11537.player));
            if (hit.getType() != HitResult.Type.MISS) {
               Vec3 reach = hit.getLocation().subtract(this.anchor);
               float depth = (float) (reach.x * forward.x + reach.y * forward.y + reach.z * forward.z);
               distance = Math.min(distance, depth * 0.96F - 0.02F);
            }
         }
      }
      return Math.max(MIN_DISTANCE, distance);
   }

   /** Сколько осколку падать до ближайшего блока под ним. */
   private float floorBelow(Vector3f local) {
      ClientLevel world = f_11537.level;
      if (world == null || f_11537.player == null) {
         return Float.POSITIVE_INFINITY;
      }
      Vec3 from = this.anchor.add(new Vec3(this.basis.transformPosition(new Vector3f(local))));
      HitResult hit = world.clip(new ClipContext(from, from.add(0.0, -FLOOR_DEPTH, 0.0), ClipContext.Block.COLLIDER,
         ClipContext.Fluid.NONE, f_11537.player));
      return hit.getType() == HitResult.Type.MISS ? Float.POSITIVE_INFINITY : (float) (from.y - hit.getLocation().y);
   }

   /** Точка на луче через пиксель (u, v), лежащая на заданной глубине перед камерой; координаты относительно камеры. */
   private static Vector3f pointAt(Matrix4f inverse, Vector3f forward, float u, float v, float depth) {
      float x = u * 2.0F - 1.0F;
      float y = v * 2.0F - 1.0F;
      Vector3f a = inverse.transformProject(new Vector3f(x, y, 0.9F));
      Vector3f step = inverse.transformProject(new Vector3f(x, y, 0.1F)).sub(a);
      return a.fma((depth - a.dot(forward)) / step.dot(forward), step);
   }

   /** Вызывается каждый кадр после мира, до рук и HUD. */
   public void render(AimAssistEvent3 event) {
      this.view.set(event.m_5007());
      this.projection.set(event.m_5009());
      this.camera = event.m_5010();
      if (this.trackedLevel.get() != f_11537.level) {
         this.trackedLevel = new WeakReference<>(f_11537.level);
      }
      if (!this.active || !this.inWorld) {
         return;
      }

      float elapsed = (System.nanoTime() - this.shownAt) / 1.0E6F;
      if (this.level.get() != f_11537.level || this.finished(elapsed - HOLD_MS)) {
         this.clear();
         return;
      }

      if (elapsed < VEIL_MS) {
         this.drawVeil(1.0F - elapsed / VEIL_MS);
      }
      Matrix4f pose = new Matrix4f(this.view).translate(
         (float) (this.anchor.x - this.camera.x),
         (float) (this.anchor.y - this.camera.y),
         (float) (this.anchor.z - this.camera.z)).mul(this.basis);
      this.draw(pose, elapsed - HOLD_MS);
   }

   /** Вызывается каждый кадр поверх HUD клиента, но до ванильного: там же, где рисовалось само меню. */
   public void renderOnScreen() {
      if (!this.active || this.inWorld) {
         return;
      }
      if (this.justCaptured) {
         this.justCaptured = false;
         this.shownAt = System.nanoTime();
         return;
      }

      float elapsed = (System.nanoTime() - this.shownAt) / 1.0E6F;
      if (this.level.get() != f_11537.level || UiRenderUtils.m_2883() || this.finished(elapsed)) {
         this.clear();
         return;
      }

      if (elapsed < VEIL_MS) {
         this.drawVeil(1.0F - elapsed / VEIL_MS);
      }
      if (this.screenProjection == null) {
         this.screenProjection = new ProjectionMatrixBuffer("clickgui-hologram");
      }
      GpuBufferSlice previous = RenderSystem.getProjectionMatrixBuffer();
      ProjectionType previousType = RenderSystem.getProjectionType();
      RenderSystem.setProjectionMatrix(this.screenProjection.getBuffer(this.shotProjection), ProjectionType.PERSPECTIVE);
      try {
         this.draw(new Matrix4f(this.shotView).mul(this.basis), elapsed);
      } finally {
         RenderSystem.setProjectionMatrix(previous, previousType);
      }
   }

   /** Время отсчитывается от начала самой анимации: пока меню просто висит, оно отрицательное. */
   private boolean finished(float ms) {
      if (ms < 0.0F) {
         return false;
      }
      if (this.animation == ClickGuiComponent.CloseAnimation.NONE) {
         return ms >= FADE_MS;
      }
      if (this.effect == null) {
         this.effect = HologramEffect.create(this.animation, this.plane,
            this.inWorld ? this::floorBelow : HologramPlane.Floor.NONE, this.inWorld);
      }
      return this.effect.finished(ms);
   }

   /** Затемнение за меню не пропадает рывком, а гаснет уже под плоскостью. */
   private void drawVeil(float strength) {
      int color = Math.round((this.veilColor >>> 24) * strength) << 24 | this.veilColor & 0xFFFFFF;
      AimbotComponent5.m_4814(new Matrix4f());
      AimbotComponent5.m_4830();
      AimbotComponent5.m_4844();
      AimbotComponent5.m_4817(0.0F, 0.0F, f_11537.getWindow().getScreenWidth(), f_11537.getWindow().getScreenHeight(), 0.0F, color);
   }

   /** @param pose из координат плоскости в координаты камеры */
   private void draw(Matrix4f pose, float ms) {
      BufferBuilder builder = AmbienceSession3.m_4161().m_4162(PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
      HologramMesh shape = new HologramMesh(this.plane) {
         @Override
         protected void vertex(float x, float y, float z, float u, float v, float r, float g, float b, float a) {
            float textureU = ClickGuiHologram.this.u0 + (ClickGuiHologram.this.u1 - ClickGuiHologram.this.u0) * u;
            float textureV = ClickGuiHologram.this.v0 + (ClickGuiHologram.this.v1 - ClickGuiHologram.this.v0) * v;
            builder.addVertex(pose, x, y, z).setUv(u > 1.5F ? u : textureU, u > 1.5F ? v : textureV).setColor(r, g, b, a);
         }
      };
      if (ms < 0.0F) {
         shape.whole(1.0F, 1.0F);
      } else if (this.effect != null) {
         this.effect.draw(shape, ms, new Matrix4f(pose).invert().transformPosition(new Vector3f()));
      } else {
         float eased = HologramEffect.smooth(ms / FADE_MS);
         shape.whole(1.0F - eased, 1.0F - 0.08F * eased);
      }
      this.submit(builder.build());
   }

   private void submit(MeshData mesh) {
      if (mesh == null) {
         return;
      }
      RenderTarget main = f_11537.gameRenderer.mainRenderTarget();
      try (mesh) {
         int indices = mesh.drawState().indexCount();
         AutoStorageIndexBuffer sequential = RenderSystem.getSequentialBuffer(mesh.drawState().primitiveTopology());
         GpuBuffer indexBuffer = sequential.getBuffer(indices);
         try (GpuBuffer vertices = RenderSystem.getDevice().createBuffer(() -> "clickguiHologramVertices", 32, mesh.vertexBuffer());
              RenderPass pass = this.inWorld
                 ? RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "clickguiHologram",
                    main.getColorTextureView(), Optional.empty(), main.getDepthTextureView(), OptionalDouble.empty())
                 : RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "clickguiHologramScreen",
                    main.getColorTextureView(), Optional.empty())) {
            RenderSystem.bindDefaultUniforms(pass);
            pass.setPipeline(this.pipeline());
            pass.bindTexture(SAMPLER, this.texture.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
            pass.setVertexBuffer(0, vertices.slice());
            pass.setIndexBuffer(indexBuffer, sequential.type());
            pass.drawIndexed(indices, 1, 0, 0, 0);
         }
      }
   }

   private RenderPipeline pipeline() {
      if (this.inWorld) {
         if (this.worldPipeline == null) {
            this.worldPipeline = pipeline("dimasik/clickgui_hologram", CompareOp.GREATER_THAN_OR_EQUAL);
         }
         return this.worldPipeline;
      }
      if (this.screenPipeline == null) {
         this.screenPipeline = pipeline("dimasik/clickgui_hologram_screen", CompareOp.ALWAYS_PASS);
      }
      return this.screenPipeline;
   }

   private static RenderPipeline pipeline(String location, CompareOp depth) {
      return AmbienceComponent.m_2718(AmbienceComponent.f_7671)
         .m_2726(location)
         .m_2734(AmbienceUtils2.m_9312("dead_chams"))
         .m_2740(AmbienceUtils2.m_9312("clickgui_hologram"))
         .m_2719(depth)
         .m_2737(false)
         .m_2725(false)
         .m_2732(BlendFunction.TRANSLUCENT_PREMULTIPLIED_ALPHA)
         .m_2739(DefaultVertexFormat.POSITION_TEX_COLOR, PrimitiveTopology.QUADS)
         .m_2741(SAMPLER)
         .m_2722();
   }
}
