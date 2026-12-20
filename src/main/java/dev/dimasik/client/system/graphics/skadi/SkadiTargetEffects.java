package dev.dimasik.client.system.graphics.skadi;
import java.util.ArrayList;
import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import net.minecraft.client.Minecraft;
import dev.dimasik.client.system.combat.AimAssistEvent3;
import dev.dimasik.client.system.graphics.skadi.ToshibaRender.*;
public final class SkadiTargetEffects {
   private final Minecraft aM_ = Minecraft.getInstance();
   private final Animation2 size = new Animation2(), alpha = new Animation2(), hurtColorAnimation = new Animation2();
   private static final RenderLayer[] IMAGE_LAYERS = new RenderLayer[4];
   static {
      for (int i = 0; i < IMAGE_LAYERS.length; i++) {
         IMAGE_LAYERS[i] = new RenderLayer("target_image_" + (i + 1), PrimitiveTopology.QUADS,
            Identifier.parse("dimasik:skadi/textures/targetesp/targetesp_" + (i + 1) + ".png"), false, true, 1024);
      }
   }
   private static final RenderLayer IMAGE_GLOW = new RenderLayer("target_image_glow", PrimitiveTopology.QUADS,
      Identifier.parse("dimasik:skadi/textures/targetesp/dashbloom.png"), false, true, 1024);
   private float imageScale, rotationProgress, rotationFrom = -280.0F, rotationTo = 280.0F;
   private long lastRotationUpdate = System.currentTimeMillis();
   private int color;
   private boolean hurtColor;
   private float ringSpeed;
   private String active = "";
   private LivingEntity lastTarget;
   private float animationNurik, spiritsRingAngle;
   private long currentTimeSpirits, spiritsRingLastTime;
   private static final Identifier GLOW_TEXTURE = Identifier.parse("dimasik:skadi/textures/targetesp/glow.png");
   private static final Identifier GLOW_TEXTURE_C = Identifier.parse("dimasik:skadi/textures/targetesp/dashbloom.png");
   private static final Identifier ESP_BLOOM_TEXTURE = Identifier.parse("dimasik:skadi/textures/targetesp/bloom.png");
   private static final RenderLayer RING_STRIP_LAYER = new RenderLayer("ring_strip_layer", PrimitiveTopology.TRIANGLE_STRIP, null, true, true, 1024);
   private static final RenderLayer RING_LINE_LAYER = new RenderLayer("ring_line_layer", PrimitiveTopology.DEBUG_LINE_STRIP, null, true, true, 1024);
    private static final RenderLayer RING2_GLOW_LAYER = new RenderLayer("ring2_glow_layer", PrimitiveTopology.QUADS, GLOW_TEXTURE_C, true, true, 524288);
   private static final RenderLayer SPIRITS_GLOW_LAYER = new RenderLayer("spirits_glow_layer", PrimitiveTopology.QUADS, GLOW_TEXTURE, true, true, 1024);
   private static final RenderLayer SPIRITS_BLOOM_LAYER = new RenderLayer("spirits_bloom_layer", PrimitiveTopology.QUADS, GLOW_TEXTURE_C, true, true, 1024);
   private static final RenderLayer ESP_BLOOM_LAYER = new RenderLayer("esp_bloom_layer", PrimitiveTopology.QUADS, ESP_BLOOM_TEXTURE, true, true, 16384);
   private static final RenderLayer ESP_BLOOM_NO_DEPTH_LAYER = new RenderLayer("esp_bloom_no_depth_layer", PrimitiveTopology.QUADS, ESP_BLOOM_TEXTURE, false, true, 16384);
   private float appearValue = 0.0F;
   private float renderPartialTicks = 0.0F;
   private Vec3 lastTargetPos = null;
   private final ArrayList<GlowPoint> bmwPoints = new ArrayList<>();
   private final SkadiTargetShapes shapes = new SkadiTargetShapes();
   private final SkadiGlowShapes glow = new SkadiGlowShapes();
   private final Matrix4f shellMatrix = new Matrix4f();
   private final SkadiOccluder occluder = new SkadiOccluder();

   private static final int ORBIT_PARTICLE_COUNT = 3;
   private static final float ORBIT_BASE_RADIUS = 0.4F;
   private static final float ORBIT_BASE_MUL = 0.1F;
   private static final float ORBIT_SPEED = 15.0F;
   private static final int ORBIT_TRAIL_LENGTH = 40;
   private static final float[] ORBIT_SCALE_CACHE = new float[101];
   static {
      for (int k = 0; k <= 100; k++) {
         ORBIT_SCALE_CACHE[k] = Math.max(0.28F * (k / 100.0F), 0.15F);
      }
   }
   private final Vec3[] orbitPositions = new Vec3[ORBIT_PARTICLE_COUNT];
   private final Vec3[] orbitMotions = new Vec3[ORBIT_PARTICLE_COUNT];
   @SuppressWarnings("unchecked")
   private final java.util.List<Vec3>[] orbitTrails = new java.util.List[ORBIT_PARTICLE_COUNT];
   private float orbitMovingAngle = 0.0F;
   private long orbitLastTime = 0L;
   private float orbitShrinkValue = 0.0F;
   private LivingEntity orbitLastTarget = null;

   private float compassValue23 = 0.0F;
   private long compassTimestamp4 = System.currentTimeMillis();
   private long compassTimestamp5 = System.nanoTime();

   private final TargetFieldRenderer fields = new TargetFieldRenderer();
   private final BlackHoleRenderer blackHole = new BlackHoleRenderer();
   private String holeBirth = BlackHoleMotion.BIRTH_SINGULARITY, holeDeath = BlackHoleMotion.DEATH_IMPLODE;

   public SkadiTargetEffects() {
      for (int i = 0; i < ORBIT_PARTICLE_COUNT; i++) orbitTrails[i] = new ArrayList<>();
   }
   public void clear() {
      if (active.isEmpty()) return;
      if (active.equals("Торус")) TorusReflectionRenderer.getInstance().release();
      if (active.equals("Жидкое стекло")) SkadiShellRenderer.getInstance().release();
      fields.release();
      blackHole.release();
      active = "";
      lastTarget = orbitLastTarget = null;
      lastTargetPos = null;
      bmwPoints.clear();
      for (var trail : orbitTrails) trail.clear();
      currentTimeSpirits = spiritsRingLastTime = orbitLastTime = 0;
      animationNurik = spiritsRingAngle = orbitMovingAngle = orbitShrinkValue = compassValue23 = appearValue = 0;
      compassTimestamp5 = System.nanoTime();
      shapes.reset();
      glow.reset();
      alpha.set(0); size.set(0); hurtColorAnimation.set(0);
   }
   /** Which appear and disappear animation "Черная дыра" plays. */
   public void blackHoleStyle(String birth, String death) {
      holeBirth = birth;
      holeDeath = death;
   }
   public void draw(RenderFrame frame, LivingEntity target, String mode, int color, int second, boolean hurtColor,
         float ringSpeed, float imageSize, boolean throughWalls, boolean throughTarget, float effectSize,
         float effectOpacity, float glowPower) {
      boolean switched = target != null && lastTarget != target;
      if (!active.equals(mode)) {
         clear();
      } else if (switched) {
         // Same effect, new target: the glow modes hand over without restarting their clock, the rest start clean.
         if (SkadiGlowShapes.isGlowMode(mode)) glow.handover();
         else clear();
      }
      if (lastTarget != null && lastTarget.level() != aM_.level) clear();
      boolean live = target != null && target.isAlive();
      if (live) lastTarget = target;
      if (lastTarget == null) return;
      active = mode;
      this.color = color;
      this.hurtColor = hurtColor;
      this.ringSpeed = ringSpeed;
      renderPartialTicks = frame.getTickDelta();
      lastTargetPos = lastTarget.getPosition(renderPartialTicks);
      // With "Сквозь таргета" off, the body itself hides whatever has swung behind it, walls still ignored.
      occluder.configure(!throughTarget, lastTarget);
      if (BlackHoleRenderer.MODE.equals(mode)) {
         // Runs on its own clock: the shared fade below is over long before the hole has finished collapsing.
         blackHole.motion().update(live, ringSpeed, holeBirth, holeDeath);
         if (blackHole.motion().finished()) {
            clear();
            return;
         }
         Vec3 offset = lastTargetPos.add(0, lastTarget.getBbHeight() * 0.5, 0)
            .subtract(aM_.gameRenderer.mainCamera().position());
         Matrix4f model = new Matrix4f(frame.getPoseStack().last().pose())
            .translate((float) offset.x, (float) offset.y, (float) offset.z);
         blackHole.draw(frame.getProjectionMatrix(), model, !throughWalls, throughTarget, color, second,
            hurtPulse(lastTarget), hurtColor, lastTarget.getBbHeight(), lastTarget.getBbWidth(), effectSize,
            effectOpacity, glowPower);
         return;
      }
      alpha.update();
      alpha.run(live ? 1.0 : 0.0, 0.35F, Easings.QUART_OUT);
      appearValue = animateTo(appearValue, live ? 1 : 0, 0.05F);
      imageScale = animateTo(imageScale, live ? 1.0F : 0.5F, 0.05F);
      if (alpha.getValue() <= 0.001) {
         if (!live) clear();
         return;
      }
      if (TargetFieldRenderer.supports(mode)) {
         shapes.update(live, ringSpeed, 0.42F, 0.32F);
         Vec3 center = lastTargetPos.add(0, lastTarget.getBbHeight() * 0.5, 0);
         Vec3 offset = center.subtract(aM_.gameRenderer.mainCamera().position());
         Matrix4f model = new Matrix4f(frame.getPoseStack().last().pose())
            .translate((float) offset.x, (float) offset.y, (float) offset.z);
         fields.draw(mode, frame.getProjectionMatrix(), model, center, !throughWalls, throughTarget,
            color, second, shapes.time(), shapes.env(), hurtPulse(lastTarget), hurtColor,
            lastTarget.getBbHeight(), lastTarget.getBbWidth(), effectSize,
            effectOpacity * (float) alpha.getValue(), glowPower);
         return;
      }
      try (Immediate immediate = new Immediate(frame, throughWalls)) {
         if (mode.startsWith("Картинка ")) {
            renderImage(frame, immediate, lastTarget, Integer.parseInt(mode.substring(9)), imageSize);
         }
         switch (mode) {
            case "Призраки" -> renderSpirits(frame.getPoseStack(), immediate, lastTarget, renderPartialTicks);
            case "Призраки 2" -> renderSpiritsRing(frame.getPoseStack(), immediate, lastTarget, renderPartialTicks);
            case "Призрачные орбиты" -> drawGhostOrbits3D(frame, immediate, lastTarget);
            case "Райдер" -> {
               bmwPoints.removeIf(GlowPoint::shouldRemove);
               if (live) addBMWGhosts(lastTarget, 3, 350, color);
               drawBMW3D(frame, immediate);
            }
            case "Циркуль" -> drawCompass3D(frame, immediate, lastTarget);
            case "Кольцо" -> renderRing(frame.getPoseStack(), immediate, lastTarget, renderPartialTicks);
            case "Торус" -> renderTorusRing(frame, lastTarget);
            case "Небула" -> {
               shapes.update(live, ringSpeed, 0.75F, 0.45F);
               renderNebulaField(frame, lastTarget, throughWalls, color, second);
               shapes.drawNebulaMotes(frame, immediate, lastTarget, lastTargetPos, color, second,
                  getHurtPC(lastTarget), occluder);
            }
            case "Соты" -> {
               shapes.update(live, ringSpeed, 0.55F, 0.32F);
               shapes.drawHoneycomb(frame, immediate, lastTarget, lastTargetPos, color, second,
                  getHurtPC(lastTarget), occluder);
            }
            case "Вихрь" -> {
               shapes.update(live, ringSpeed, 0.70F, 0.38F);
               shapes.drawVortex(frame, immediate, lastTarget, lastTargetPos, color, second,
                  getHurtPC(lastTarget), occluder);
            }
            case "Ртуть" -> {
               shapes.update(live, ringSpeed, 0.60F, 0.42F);
               renderMercuryDrops(frame, lastTarget, throughWalls, color, second, effectSize, effectOpacity, glowPower);
            }
            case "Призма" -> {
               shapes.update(live, ringSpeed, 0.52F, 0.44F);
               renderPrismShell(frame, lastTarget, throughWalls, color, second);
            }
            case "Жидкое стекло" -> {
               shapes.update(live, ringSpeed, 0.50F, 0.42F);
               renderShell(frame, lastTarget, throughWalls, color, second,
                  SkadiShellRenderer.LIQUID_GLASS, 5, 1.35F, 0.42F, 0.26F, 0.0F);
            }
            case "Плазма" -> {
               shapes.update(live, ringSpeed, 0.55F, 0.45F);
               renderShell(frame, lastTarget, throughWalls, color, second,
                  SkadiShellRenderer.PLASMA, 6, 1.45F, 0.34F, 0.30F, 0.0F);
            }
            case SkadiGlowShapes.MODE_SHARDS -> {
               glow.update(live, ringSpeed, hurtPulse(lastTarget));
               glow.draw(frame, lastTarget, lastTargetPos, mode, color, second, getHurtPC(lastTarget),
                  effectSize, effectOpacity, glowPower, throughWalls, occluder);
            }
         }
         immediate.draw();
      }
   }
   private void renderImage(RenderFrame frame, Immediate immediate, LivingEntity target, int image, float imageSize) {
      Vec3 camera = aM_.gameRenderer.mainCamera().position();
      Vec3 position = lastTargetPos.add(0, (target.getBbHeight() + 0.4F) * 0.5F, 0);
      if (camera.distanceToSqr(position) > 10000.0) return;
      float renderSize = Math.min(imageSize * 12.0F * imageScale, 30.0F);
      long now = System.currentTimeMillis();
      float dt = Math.min(Math.max(0.001F, (now - lastRotationUpdate) / 1000.0F), 0.1F);
      lastRotationUpdate = now;
      rotationProgress += dt / (2.2F / 1.2F);
      while (rotationProgress >= 1.0F) {
         rotationProgress--;
         rotationFrom = rotationTo;
         rotationTo = rotationTo > 0 ? -280.0F : 280.0F;
      }
      float rotation = Mth.lerp((float) Easings.SINE_BOTH.ease(rotationProgress), rotationFrom, rotationTo);
      int base = ColorUtil.multAlpha(getESPColor(), appearValue);
      int red = ColorUtil.multAlpha(ColorUtil.getColor(255, 3, 3, 255), appearValue);
      int tint = ColorUtil.overCol(base, red, getHurtPC(target));
      if (image == 4) {
         tint = ColorUtil.overCol(tint, ColorUtil.multAlpha(0xFFFFFFFF, appearValue), 0.2F);
         int glow = ColorUtil.overCol(base, ColorUtil.multAlpha(0xFFFFFFFF, appearValue), 0.2F);
         drawBillboard(immediate.getBuffer(IMAGE_GLOW), frame.getPoseStack(), camera, position.x, position.y, position.z,
            renderSize * 1.25F, ColorUtil.multAlpha(glow, 0.2F), rotation);
      }
      drawBillboard(immediate.getBuffer(IMAGE_LAYERS[image - 1]), frame.getPoseStack(), camera,
         position.x, position.y, position.z, renderSize, tint, rotation);
   }

   private int getESPColor() { return color; }
   private void renderRing(PoseStack matrices, Immediate immediate, LivingEntity target, float partialTicks) {
      if (target == null) {
         return;
      }
      // ── Кольцо в стиле Relevant (без шейдера) ─────────────────────────────
      // Порт визуала ru.whylol TargetESP.drawRing3D: переливающийся градиент
      // темы (fade-flow), плавный bounce по телу цели (ease-in-out вверх-вниз),
      // плотность 360 сегментов + вертикальная «шторка» затухания за ярко
      // светящейся линией. Шейдерный диск под кольцом НЕ добавляем (по просьбе).
      Vec3 cameraPos = aM_.gameRenderer.mainCamera().position();
      double x = target.xOld + (target.getX() - target.xOld) * partialTicks;
      double y = target.yOld + (target.getY() - target.yOld) * partialTicks;
      double z = target.zOld + (target.getZ() - target.zOld) * partialTicks;

      matrices.pushPose();
      matrices.translate(x - cameraPos.x, y - cameraPos.y, z - cameraPos.z);
      Matrix4f matrix = matrices.last().pose();

      float alphaPC = (float) alpha.getValue();
      float height = target.getBbHeight();
      double radius = 0.5F;

      // Bounce: тот же расчёт, что в Relevant — прогон по телу с ease-in-out,
      // «шлейф» (eased) тянется за линией в сторону движения.
      double duration = 2000.0 / ringSpeed;
      double elapsed = System.currentTimeMillis() % (long) duration;
      boolean sideFlag = elapsed > duration / 2.0;
      double progress = elapsed / (duration / 2.0);
      if (sideFlag) {
         progress -= 1.0;
      } else {
         progress = 1.0 - progress;
      }
      progress = progress < 0.5 ? 2.0 * progress * progress : 1.0 - Math.pow(-2.0 * progress + 2.0, 2.0) / 2.0;
      double eased = height / 1.2 * (progress > 0.5 ? 1.0 - progress : progress) * (sideFlag ? -1 : 1);

      // Цвет — переливающийся градиент темы (аналог getFlowColor в Relevant).
      // The selected color oscillates between its base and darker shade.
      int baseCol = this.getESPFlowColor(0);
      float hurtPC = getHurtPC(target);
      int redCol = ColorUtil.getColor(255, 3, 3, 255);
      int mainColor = ColorUtil.overCol(baseCol, redCol, hurtPC);
      // Низ шторки (у линии) — почти непрозрачный (0.882), верх — прозрачный.
      int colorBottom = ColorUtil.replAlpha(mainColor, (int) (225.0F * alphaPC));
      int colorTop = ColorUtil.replAlpha(mainColor, (int) alphaPC);
      int colorLine = ColorUtil.replAlpha(mainColor, (int) (255.0F * alphaPC));

      int rb = ColorUtil.red(colorBottom), gb = ColorUtil.green(colorBottom), bb = ColorUtil.blue(colorBottom), ab = ColorUtil.alpha(colorBottom);
      int rt = ColorUtil.red(colorTop), gt = ColorUtil.green(colorTop), bt = ColorUtil.blue(colorTop), at = ColorUtil.alpha(colorTop);

      float ringY = (float) (height * progress);
      float trailY = (float) (height * progress + eased);

      VertexConsumer strip = immediate.getBuffer(RING_STRIP_LAYER);
      for (int i = 0; i <= 360; i++) {
         double rad = Math.toRadians(i);
         float xPos = (float) (Math.cos(rad) * radius);
         float zPos = (float) (Math.sin(rad) * radius);
         strip.addVertex(matrix, xPos, ringY, zPos).setColor(rb, gb, bb, ab);
         strip.addVertex(matrix, xPos, trailY, zPos).setColor(rt, gt, bt, at);
      }

      VertexConsumer line = immediate.getBuffer(RING_LINE_LAYER);
      for (int i = 0; i <= 360; i++) {
         double rad = Math.toRadians(i);
         float xPos = (float) (Math.cos(rad) * radius);
         float zPos = (float) (Math.sin(rad) * radius);
         line.addVertex(matrix, xPos, ringY, zPos).setColor(colorLine);
      }

      matrices.popPose();
   }

   private void renderSpirits(PoseStack matrices, Immediate immediate, LivingEntity target, float partialTicks) {
      if (target != null) {
         long currentTime = System.currentTimeMillis();
         if (this.currentTimeSpirits == 0L) {
            this.currentTimeSpirits = currentTime;
         }

         long timeDiff = currentTime - this.currentTimeSpirits;
         if (timeDiff > 0L) {
            this.animationNurik += (float) (5L * timeDiff) / 1250.0f;
         }

         this.currentTimeSpirits = currentTime;
         Vec3 lerpedPos = target.getPosition(partialTicks);
         Vec3 cameraPos = aM_.gameRenderer.mainCamera().position();
         double x = lerpedPos.x - cameraPos.x;
         double y = lerpedPos.y - cameraPos.y;
         double z = lerpedPos.z - cameraPos.z;
         float alphaPC = (float) alpha.getValue();
         size.update();
         int hurtTicks = hurtColor ? target.hurtTime : 0;
         float hurtPC = (float) Math.sin(hurtTicks * (Math.PI / 20));
         size.run(hurtPC, 0.4F, Easings.QUART_OUT);
         float atts = size.get();
         int fadeColor = this.getESPColor();
         int redColor = ColorUtil.getColor(200, 70, 70, (int) (255.0F * alphaPC));
         int baseColor = ColorUtil.overCol(ColorUtil.multAlpha(fadeColor, alphaPC), redColor, atts);
         VertexConsumer buffer = immediate.getBuffer(SPIRITS_GLOW_LAYER);
         int n2 = 3;
         int n3 = 12;
         int n4 = 3 * n2;
         matrices.pushPose();
         Camera camera = aM_.gameRenderer.mainCamera();

         for (int i = 0; i < n4; i += n2) {
            for (int j = 0; j < n3; j++) {
               float f2 = this.animationNurik + j * 0.1F;
               float f3 = 0.75F;
               float f4 = 0.5F;
               int n5 = (int) Math.pow(i, 2.0);
               matrices.pushPose();
               double particleX = x + f3 * Math.sin(f2 + n5);
               double particleY = y + f4 + 0.3F * Math.sin(this.animationNurik + j * 0.2F) + 0.2F * i;
               double particleZ = z + f3 * Math.cos(f2 - n5);
               matrices.translate(particleX, particleY, particleZ);

               float scale;
               scale = 0.0015F + j / 2000.0F;

               matrices.scale(scale, scale, scale);
               matrices.mulPose(Axis.YP.rotationDegrees(-camera.yRot()));
               matrices.mulPose(Axis.XP.rotationDegrees(camera.xRot()));
               Matrix4f matrix = matrices.last().pose();
               VertexConsumer buffer2 = immediate.getBuffer(SPIRITS_GLOW_LAYER);
               int r = baseColor >> 16 & 0xFF;
               int g = baseColor >> 8 & 0xFF;
               int b = baseColor & 0xFF;
               int a = (int) (alphaPC * 255.0F);
               int n7 = -25;
               int n8 = 50;
               buffer2.addVertex(matrix, n7, n7 + n8, 0.0F)
                       .setColor(r, g, b, a)
                       .setUv(0.0F, 1.0F)
                       .setOverlay(OverlayTexture.NO_OVERLAY)
                       .setLight(15728880)
                       .setNormal(0.0F, 0.0F, 1.0F);
               buffer2.addVertex(matrix, n7 + n8, n7 + n8, 0.0F)
                       .setColor(r, g, b, a)
                       .setUv(1.0F, 1.0F)
                       .setOverlay(OverlayTexture.NO_OVERLAY)
                       .setLight(15728880)
                       .setNormal(0.0F, 0.0F, 1.0F);
               buffer2.addVertex(matrix, n7 + n8, n7, 0.0F)
                       .setColor(r, g, b, a)
                       .setUv(1.0F, 0.0F)
                       .setOverlay(OverlayTexture.NO_OVERLAY)
                       .setLight(15728880)
                       .setNormal(0.0F, 0.0F, 1.0F);
               buffer2.addVertex(matrix, n7, n7, 0.0F)
                       .setColor(r, g, b, a)
                       .setUv(0.0F, 0.0F)
                       .setOverlay(OverlayTexture.NO_OVERLAY)
                       .setLight(15728880)
                       .setNormal(0.0F, 0.0F, 1.0F);
               matrices.popPose();
            }
         }

         for (int i = 0; i < n4; i += n2) {
            for (int j = 0; j < n3; j++) {
               float f2 = this.animationNurik + j * 0.1F;
               float f3 = 0.75F;
               float f4 = 0.5F;
               int n5 = (int) Math.pow(i, 2.0);
               matrices.pushPose();
               double particleX = x + f3 * Math.sin(f2 + n5);
               double particleY = y + f4 + 0.3F * Math.sin(this.animationNurik + j * 0.2F) + 0.2F * i;
               double particleZ = z + f3 * Math.cos(f2 - n5);
               matrices.translate(particleX, particleY, particleZ);

               float bloomScale = (0.005F + j / 2000.0F) * 2;

               matrices.scale(bloomScale, bloomScale, bloomScale);
               matrices.mulPose(Axis.YP.rotationDegrees(-camera.yRot()));
               matrices.mulPose(Axis.XP.rotationDegrees(camera.xRot()));
               Matrix4f bloomMatrix = matrices.last().pose();
               VertexConsumer bloomBuffer = immediate.getBuffer(SPIRITS_BLOOM_LAYER);
               int br = baseColor >> 16 & 0xFF;
               int bg = baseColor >> 8 & 0xFF;
               int bb = baseColor & 0xFF;
               int ba = (int) (alphaPC * 255.0F * 0.2F);
               int bn7 = -25;
               int bn8 = 50;
               bloomBuffer.addVertex(bloomMatrix, bn7, bn7 + bn8, 0.0F)
                       .setColor(br, bg, bb, ba)
                       .setUv(0.0F, 1.0F)
                       .setOverlay(OverlayTexture.NO_OVERLAY)
                       .setLight(15728880)
                       .setNormal(0.0F, 0.0F, 1.0F);
               bloomBuffer.addVertex(bloomMatrix, bn7 + bn8, bn7 + bn8, 0.0F)
                       .setColor(br, bg, bb, ba)
                       .setUv(1.0F, 1.0F)
                       .setOverlay(OverlayTexture.NO_OVERLAY)
                       .setLight(15728880)
                       .setNormal(0.0F, 0.0F, 1.0F);
               bloomBuffer.addVertex(bloomMatrix, bn7 + bn8, bn7, 0.0F)
                       .setColor(br, bg, bb, ba)
                       .setUv(1.0F, 0.0F)
                       .setOverlay(OverlayTexture.NO_OVERLAY)
                       .setLight(15728880)
                       .setNormal(0.0F, 0.0F, 1.0F);
               bloomBuffer.addVertex(bloomMatrix, bn7, bn7, 0.0F)
                       .setColor(br, bg, bb, ba)
                       .setUv(0.0F, 0.0F)
                       .setOverlay(OverlayTexture.NO_OVERLAY)
                       .setLight(15728880)
                       .setNormal(0.0F, 0.0F, 1.0F);
               matrices.popPose();
            }
         }

         matrices.popPose();
      }
   }

   private void renderSpiritsRing(PoseStack matrices, Immediate immediate, LivingEntity target, float partialTicks) {
      if (target == null) return;

      long currentTime = System.currentTimeMillis();
      if (this.spiritsRingLastTime == 0L) {
         this.spiritsRingLastTime = currentTime;
      }
      long timeDiff = currentTime - this.spiritsRingLastTime;
      if (timeDiff > 0L) {
         this.spiritsRingAngle += (float) (5L * timeDiff) / 600;
      }
      this.spiritsRingLastTime = currentTime;

      Vec3 lerpedPos = target.getPosition(partialTicks);
      Vec3 cameraPos = aM_.gameRenderer.mainCamera().position();
      double baseX = lerpedPos.x - cameraPos.x;
      double baseY = lerpedPos.y - cameraPos.y;
      double baseZ = lerpedPos.z - cameraPos.z;

      float alphaPC = (float) alpha.getValue();
      size.update();
      int hurtTicks = hurtColor ? target.hurtTime : 0;
      float hurtPC = (float) Math.sin(hurtTicks * (Math.PI / 20));
      size.run(hurtPC, 0.4F, Easings.QUART_OUT);
      float atts = size.get();
      int fadeColor = this.getESPColor();
      int redColor = ColorUtil.getColor(200, 70, 70, (int) (255.0F * alphaPC));
      int baseColor = ColorUtil.overCol(ColorUtil.multAlpha(fadeColor, alphaPC), redColor, atts);

      Camera camera = aM_.gameRenderer.mainCamera();
      float entityHeight = target.getBbHeight();

      double duration = 2000;
      double elapsed = currentTime % duration;
      double t = elapsed / duration;
      double progress = 0.5 + 0.5 * Math.sin(t * 2.0 * Math.PI - Math.PI / 2.0);
      double eased = entityHeight / 1.0F * 0.3 * Math.cos(t * 2.0 * Math.PI);
      float ringY = (float) (entityHeight * progress + eased);

      int numGroups = 3;
      int particlesPerGroup = 12;
      float ringRadius = 0.65F;
      float arcLength = (float) (2.0 * Math.PI / numGroups * 0.4F);
      float angleStepPerParticle = arcLength / (particlesPerGroup - 1);
      int n7 = -25;
      int n8 = 50;

      matrices.pushPose();

      for (int i = 0; i < numGroups; i++) {
         float groupOffset = (float) (2.0 * Math.PI / numGroups * i);

         for (int j = 0; j < particlesPerGroup; j++) {
            float angle = this.spiritsRingAngle + groupOffset + j * angleStepPerParticle;

            double particleX = baseX + ringRadius * Math.cos(angle);
            double particleZ = baseZ + ringRadius * Math.sin(angle);
            float bobY = 0.1F * (float) Math.sin(this.spiritsRingAngle + j * 0.2F);
            double particleY = baseY + ringY + bobY;

            int c = ColorUtil.overCol(ColorUtil.multAlpha(ColorUtil.gradient(ColorUtil.multDark(fadeColor, 0.5F),ColorUtil.multDark(fadeColor, 1.0F), (i * particlesPerGroup + j) * 4, 1), alphaPC),
                    redColor, atts);

            int r = c >> 16 & 0xFF;
            int g = c >> 8 & 0xFF;
            int b = c & 0xFF;
            int a = (int) (alphaPC * 255.0F);

            float scale = 0.005F + j / 2500.0F;

            matrices.pushPose();
            matrices.translate(particleX, particleY, particleZ);
            matrices.scale(scale, scale, scale);
            matrices.mulPose(Axis.YP.rotationDegrees(-camera.yRot()));
            matrices.mulPose(Axis.XP.rotationDegrees(camera.xRot()));
            Matrix4f matrix = matrices.last().pose();
            VertexConsumer buffer = immediate.getBuffer(SPIRITS_GLOW_LAYER);
            buffer.addVertex(matrix, n7, n7 + n8, 0.0F)
                    .setColor(r, g, b, a)
                    .setUv(0.0F, 1.0F)
                    .setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(15728880)
                    .setNormal(0.0F, 0.0F, 1.0F);
            buffer.addVertex(matrix, n7 + n8, n7 + n8, 0.0F)
                    .setColor(r, g, b, a)
                    .setUv(1.0F, 1.0F)
                    .setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(15728880)
                    .setNormal(0.0F, 0.0F, 1.0F);
            buffer.addVertex(matrix, n7 + n8, n7, 0.0F)
                    .setColor(r, g, b, a)
                    .setUv(1.0F, 0.0F)
                    .setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(15728880)
                    .setNormal(0.0F, 0.0F, 1.0F);
            buffer.addVertex(matrix, n7, n7, 0.0F)
                    .setColor(r, g, b, a)
                    .setUv(0.0F, 0.0F)
                    .setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(15728880)
                    .setNormal(0.0F, 0.0F, 1.0F);
            matrices.popPose();

            float bloomScale = (scale + j / 2000.0F) * 1.5f;
            int ba = (int) (alphaPC * 255.0F * 0.2F);
            matrices.pushPose();
            matrices.translate(particleX, particleY, particleZ);
            matrices.scale(bloomScale, bloomScale, bloomScale);
            matrices.mulPose(Axis.YP.rotationDegrees(-camera.yRot()));
            matrices.mulPose(Axis.XP.rotationDegrees(camera.xRot()));
            Matrix4f bloomMatrix = matrices.last().pose();
            VertexConsumer bloomBuffer = immediate.getBuffer(SPIRITS_BLOOM_LAYER);
            bloomBuffer.addVertex(bloomMatrix, n7, n7 + n8, 0.0F)
                    .setColor(r, g, b, ba)
                    .setUv(0.0F, 1.0F)
                    .setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(15728880)
                    .setNormal(0.0F, 0.0F, 1.0F);
            bloomBuffer.addVertex(bloomMatrix, n7 + n8, n7 + n8, 0.0F)
                    .setColor(r, g, b, ba)
                    .setUv(1.0F, 1.0F)
                    .setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(15728880)
                    .setNormal(0.0F, 0.0F, 1.0F);
            bloomBuffer.addVertex(bloomMatrix, n7 + n8, n7, 0.0F)
                    .setColor(r, g, b, ba)
                    .setUv(1.0F, 0.0F)
                    .setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(15728880)
                    .setNormal(0.0F, 0.0F, 1.0F);
            bloomBuffer.addVertex(bloomMatrix, n7, n7, 0.0F)
                    .setColor(r, g, b, ba)
                    .setUv(0.0F, 0.0F)
                    .setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(15728880)
                    .setNormal(0.0F, 0.0F, 1.0F);
            matrices.popPose();
         }
      }

      matrices.popPose();
   }

   private void renderTorusRing(RenderFrame event, LivingEntity target) {
      if (target == null) return;

      float alphaPC = (float) alpha.getValue();
      if (alphaPC <= 0.01F) return;

      float tickDelta = event.getTickDelta();
      Vec3 targetPos = target.getPosition(tickDelta);
      Vec3 cameraPos = aM_.gameRenderer.mainCamera().position();
      Vec3 renderPos = targetPos.subtract(cameraPos);

      float entityWidth = target.getBbWidth() * 0.9F;
      float entityHeight = target.getBbHeight();

      // Пульс тела тора + вертикальное «дыхание» кольца.
      double duration = 1800.0;
      double t = (System.currentTimeMillis() % duration) / duration;
      float pulse = 1.0F + (float) Math.sin(t * 2.0 * Math.PI) * 0.15F;
      float ringY = (float) (entityHeight * (0.5 + 0.5 * Math.sin(t * 2.0 * Math.PI - Math.PI / 2.0)));

      // Размер и ширина — с ползунков.
      float outerRad = entityWidth * 1.3F * pulse;
      float innerRad = entityWidth * 0.3F * pulse;

      // Тор лежит горизонтально вокруг цели: View · translate(target+ringY) · rotateX(90).
      PoseStack matrices = event.getPoseStack();
      matrices.pushPose();
      matrices.translate(renderPos.x, renderPos.y + ringY, renderPos.z);
      matrices.mulPose(Axis.XP.rotationDegrees(90.0F));
      Matrix4f mv = new Matrix4f(matrices.last().pose());
      matrices.popPose();

      // «Глубина» — перекрытие геометрией мира. Растворение (dissolve) через
      // opacity = alphaPC: плавное появление/исчезновение по шуму.
      boolean useDepth = false;
      TorusReflectionRenderer renderer = TorusReflectionRenderer.getInstance();
      if (renderer.begin(useDepth, event.getProjectionMatrix(), cameraPos.x, cameraPos.y, cameraPos.z, 0.5F, alphaPC)) {
         try {
            renderer.renderTorus(mv, outerRad, innerRad);
         } finally {
            renderer.end();
         }
      }

      // Свечение: аддитивный bloom-ореол вокруг тора (ползунок «Свечение», 0 = выкл).
      this.renderTorusGlow(event, target, renderPos, outerRad, innerRad, ringY, alphaPC);
   }

   /**
    * «Небула»: три спиральных рукава из авроровых облаков (шейдер взят с HUD Nebula) — оболочка выбрасывается
    * шейдером всюду, кроме рукавов, так что эффект не сплошной. Появление — рукава наматываются от ног к голове
    * плюс упругий рост; исчезновение — эрозия облаков по шуму с горящей кромкой.
    */
   private void renderNebulaField(RenderFrame frame, LivingEntity target, boolean throughWalls, int colorA, int colorB) {
      float appear = shapes.env();
      if (appear <= 0.002F) return;
      Vec3 cameraPos = aM_.gameRenderer.mainCamera().position();
      float bodyHeight = target.getBbHeight();
      float radiusXZ = Math.max(0.45F, target.getBbWidth() * 0.98F);
      float radiusY = Math.max(0.60F, bodyHeight * 0.64F);
      boolean fading = shapes.fading();
      float grow = fading
         ? 1.0F + (1.0F - appear) * 0.22F
         : 0.35F + 0.65F * (float) Easings.ELASTIC_OUT.ease(Math.min(1.0F, appear * 1.12F));

      PoseStack matrices = frame.getPoseStack();
      matrices.pushPose();
      matrices.translate(lastTargetPos.x - cameraPos.x, lastTargetPos.y - cameraPos.y + bodyHeight * 0.5F,
         lastTargetPos.z - cameraPos.z);
      matrices.scale(radiusXZ * grow, radiusY * grow, radiusXZ * grow);
      Matrix4f modelView = new Matrix4f(matrices.last().pose());
      matrices.popPose();

      occluder.space(0.0F, 0.0F, 0.0F);
      NebulaFieldRenderer.getInstance().render(frame.getProjectionMatrix(), modelView, !throughWalls, colorA, colorB,
         Math.min(1.0F, (float) alpha.getValue()), appear, getHurtPC(target), fading ? -1.0F : 1.0F, shapes.time(),
         0.0F, occluder);
   }

   /**
    * «Ртуть»: рой глянцевых капель жидкого металла на орбите вокруг цели. Капли собираются извне с отдачей по
    * одной, а при потере цели растягиваются и стрелой улетают наружу.
    */
   private void renderMercuryDrops(RenderFrame frame, LivingEntity target, boolean throughWalls, int colorA, int colorB, float scale, float opacity, float glow) {
      float appear = shapes.env();
      if (appear <= 0.002F) return;
      Vec3 cameraPos = aM_.gameRenderer.mainCamera().position();
      float bodyHeight = target.getBbHeight();
      float orbit = Math.max(0.58F, target.getBbWidth() * 1.30F);

      PoseStack matrices = frame.getPoseStack();
      matrices.pushPose();
      matrices.translate(lastTargetPos.x - cameraPos.x, lastTargetPos.y - cameraPos.y + bodyHeight * 0.55F,
         lastTargetPos.z - cameraPos.z);
      Matrix4f modelView = new Matrix4f(matrices.last().pose());
      matrices.popPose();

      occluder.space(0.0F, bodyHeight * -0.05F, 0.0F);
      MercuryDropsRenderer.getInstance().render(frame.getProjectionMatrix(), modelView, !throughWalls, colorA, colorB,
         opacity * Math.min(1.0F, (float) alpha.getValue()), appear, hurtPulse(target), shapes.fading(), shapes.time(),
         orbit, bodyHeight, occluder, scale, glow, hurtColor);
   }


   /**
    * «Призма»: кристаллическая клетка из плоских граней. Каждая грань живёт сама по себе: сборка идёт
    * снизу вверх, разбор — сверху вниз, а шейдер даёт иризацию и светящиеся рёбра.
    */
   private void renderPrismShell(RenderFrame frame, LivingEntity target, boolean throughWalls, int colorA, int colorB) {
      float appear = shapes.env();
      if (appear <= 0.002F) return;
      Vec3 cameraPos = aM_.gameRenderer.mainCamera().position();
      float bodyHeight = target.getBbHeight();
      float radiusXZ = Math.max(0.46F, target.getBbWidth() * 0.92F);
      float radiusY = Math.max(0.62F, bodyHeight * 0.60F);
      boolean fading = shapes.fading();

      PoseStack matrices = frame.getPoseStack();
      matrices.pushPose();
      matrices.translate(lastTargetPos.x - cameraPos.x, lastTargetPos.y - cameraPos.y + bodyHeight * 0.5F,
         lastTargetPos.z - cameraPos.z);
      // The cage turns slowly; the facets do the rest of the animation themselves in the vertex shader.
      matrices.mulPose(Axis.YP.rotationDegrees(shapes.time() * 11.0F));
      matrices.scale(radiusXZ, radiusY, radiusXZ);
      Matrix4f modelView = new Matrix4f(matrices.last().pose());
      matrices.popPose();

      occluder.space(0.0F, 0.0F, 0.0F);
      PrismShellRenderer.getInstance().render(frame.getProjectionMatrix(), modelView, !throughWalls, colorA, colorB,
         Math.min(1.0F, (float) alpha.getValue()), appear, getHurtPC(target), fading ? -1.0F : 1.0F, shapes.time(),
         occluder);
   }

   /**
    * The swarm modes, each with its own shader: «Жидкое стекло» refracts the frame through orbiting drops,
    * «Плазма» ray-marches each orb and only burns at its silhouette. The
    * bodies orbit outside the hitbox, so the target itself is never covered.
    */
   private void renderShell(RenderFrame frame, LivingEntity target, boolean throughWalls, int colorA, int colorB,
                            SkadiShellRenderer.Shell shell, int bodies, float orbitMul, float bodyMul,
                            float spreadMul, float extra) {
      float appear = shapes.env();
      if (appear <= 0.002F) return;
      Vec3 cameraPos = aM_.gameRenderer.mainCamera().position();
      float bodyHeight = target.getBbHeight();
      float width = Math.max(0.3F, target.getBbWidth());

      // No scale on the matrix: every body carries its own radius, which is what lets the shaders treat a body's own
      // space as this one, only scaled and shifted.
      PoseStack matrices = frame.getPoseStack();
      matrices.pushPose();
      matrices.translate(lastTargetPos.x - cameraPos.x, lastTargetPos.y - cameraPos.y + bodyHeight * 0.5F,
         lastTargetPos.z - cameraPos.z);
      shellMatrix.set(matrices.last().pose());
      matrices.popPose();

      occluder.space(0.0F, 0.0F, 0.0F);
      SkadiShellRenderer.getInstance().render(shell, frame.getProjectionMatrix(), shellMatrix, !throughWalls,
         colorA, colorB, Math.min(1.0F, (float) alpha.getValue()), appear, shapes.fading(), getHurtPC(target),
         shapes.spin(hurtPulse(target), this.ringSpeed), shapes.time(), extra,
         bodies, width * orbitMul, width * bodyMul, bodyHeight * spreadMul, occluder);
   }

   /** Аддитивное bloom-свечение вокруг тора — кольцо мягких билбордов, цвет темы. */
   private void renderTorusGlow(RenderFrame event, LivingEntity target, Vec3 renderPos,
                                float outerRad, float innerRad, float ringY, float alphaPC) {
      this.hurtColorAnimation.update();
      int hurtTicks = hurtColor ? target.hurtTime : 0;
      float hurtPC = (float) Math.sin(hurtTicks * (Math.PI / 20));
      this.hurtColorAnimation.run(hurtPC, 0.4F, Easings.QUART_OUT);
      float hurtBlend = (float) this.hurtColorAnimation.get();
      int baseColor = blendWithHurt(this.getESPColor(), ColorUtil.getColor(255, 0, 0, 255), hurtBlend);
      int cr = ColorUtil.red(baseColor);
      int cg = ColorUtil.green(baseColor);
      int cb = ColorUtil.blue(baseColor);
      float glow = 1.0F;
      // alpha^2 — свечение плавно тает вместе с растворением тора; масштаб от ползунка.
      int glowAlpha = Mth.clamp((int) (alphaPC * alphaPC * 130.0F * Math.min(glow, 1.5F)), 0, 255);
      if (glowAlpha <= 0) return;
      int glowColor = ColorUtil.getColor(cr, cg, cb, glowAlpha);

      float glowSize = innerRad * 2.0F * glow + 0.03F;
      int points = 64;

      Vector3f rightAxis = new Vector3f(1.0F, 0.0F, 0.0F);
      Vector3f upAxis = new Vector3f(0.0F, 1.0F, 0.0F);
      aM_.gameRenderer.mainCamera().rotation().transform(rightAxis);
      aM_.gameRenderer.mainCamera().rotation().transform(upAxis);

      PoseStack matrices = event.getPoseStack();
      matrices.pushPose();
      matrices.translate(renderPos.x, renderPos.y + ringY, renderPos.z);
      Matrix4f matrix = matrices.last().pose();
      matrices.popPose();

      Immediate immediate = new Immediate(event, false);
      try {
         VertexConsumer buffer = immediate.getBuffer(RING2_GLOW_LAYER);
         for (int i = 0; i < points; i++) {
            double ang = 2.0 * Math.PI * i / points;
            float lx = (float) (Math.cos(ang) * outerRad);
            float lz = (float) (Math.sin(ang) * outerRad);
            this.appendBillboardGlowQuad(buffer, matrix, lx, 0.0F, lz, glowSize, rightAxis, upAxis, glowColor);
         }
         immediate.draw();
      } finally {
         immediate.close();
      }
   }
   private void appendBillboardGlowQuad(VertexConsumer buffer, Matrix4f matrix, float centerX, float centerY, float centerZ, float size, Vector3f rightAxis, Vector3f upAxis, int color) {
      if (size <= 0.0F || ((color >> 24) & 0xFF) == 0) return;

      float half = size * 0.5F;
      float rx = rightAxis.x * half;
      float ry = rightAxis.y * half;
      float rz = rightAxis.z * half;
      float ux = upAxis.x * half;
      float uy = upAxis.y * half;
      float uz = upAxis.z * half;

      buffer.addVertex(matrix, centerX - rx + ux, centerY - ry + uy, centerZ - rz + uz)
              .setUv(0.0F, 1.0F)
              .setColor(color)
              .setOverlay(OverlayTexture.NO_OVERLAY)
              .setLight(15728880)
              .setNormal(0.0F, 0.0F, 1.0F);
      buffer.addVertex(matrix, centerX + rx + ux, centerY + ry + uy, centerZ + rz + uz)
              .setUv(1.0F, 1.0F)
              .setColor(color)
              .setOverlay(OverlayTexture.NO_OVERLAY)
              .setLight(15728880)
              .setNormal(0.0F, 0.0F, 1.0F);
      buffer.addVertex(matrix, centerX + rx - ux, centerY + ry - uy, centerZ + rz - uz)
              .setUv(1.0F, 0.0F)
              .setColor(color)
              .setOverlay(OverlayTexture.NO_OVERLAY)
              .setLight(15728880)
              .setNormal(0.0F, 0.0F, 1.0F);
      buffer.addVertex(matrix, centerX - rx - ux, centerY - ry - uy, centerZ - rz - uz)
              .setUv(0.0F, 0.0F)
              .setColor(color)
              .setOverlay(OverlayTexture.NO_OVERLAY)
              .setLight(15728880)
              .setNormal(0.0F, 0.0F, 1.0F);
   }
   private int blendWithHurt(int baseColor, int hurtColor, float hurtBlend) {
      return hurtBlend <= 0.0F ? baseColor : ColorUtil.overCol(baseColor, hurtColor, hurtBlend);
   }

   private float animateTo(float current, float target, float delta) {
      if (current < target) {
         current = Math.min(current + delta, target);
      } else if (current > target) {
         current = Math.max(current - delta, target);
      }
      return current;
   }

   private float getDistanceScale(Vec3 cameraPos, double worldX, double worldY, double worldZ) {
      double dx = worldX - cameraPos.x;
      double dy = worldY - cameraPos.y;
      double dz = worldZ - cameraPos.z;
      double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
      if (!Double.isFinite(distance)) return 0.1F;
      return (float) Mth.clamp(distance * 0.007, 0.1, 0.35);
   }

   private int getESPFlowColor(int index) {
      int base = getESPColor();
      int dark = ColorUtil.multDark(base, 0.5F);
      return ColorUtil.fade(10, index, base, dark);
   }

   private float getHurtPC(LivingEntity target) {
      return this.hurtColor ? this.hurtPulse(target) : 0.0F;
   }

   /**
    * The hit itself, 0..1, whether or not the red tint is switched on: an effect's reaction to a hit is movement, and
    * that should not be tied to a colour setting.
    */
   private float hurtPulse(LivingEntity target) {
      if (target == null) return 0.0F;
      float hurtTicks = Mth.clamp(target.hurtTime - this.renderPartialTicks, 0.0F, 10.0F);
      float progress = hurtTicks / 10.0F;
      return progress * progress * (3.0F - 2.0F * progress);
   }

   private void drawBillboard(VertexConsumer buffer, PoseStack matrices, Vec3 cameraPos,
         double worldX, double worldY, double worldZ, float baseScreenSize, int color, float rotation) {
      float distScale = this.getDistanceScale(cameraPos, worldX, worldY, worldZ);
      float half = baseScreenSize * distScale * 0.5F;
      this.drawBillboardInternal(buffer, matrices, cameraPos, worldX, worldY, worldZ, half, color, rotation);
   }

   private void drawBillboardInternal(VertexConsumer buffer, PoseStack matrices, Vec3 cameraPos,
         double worldX, double worldY, double worldZ, float half, int color, float rotation) {
      int r = color >> 16 & 0xFF;
      int g = color >> 8 & 0xFF;
      int b = color & 0xFF;
      int a = color >> 24 & 0xFF;
      if (a <= 0) return;
      if (!Float.isFinite(half) || half <= 0.0F || half > 5.0F) return;

      matrices.pushPose();
      matrices.translate(worldX - cameraPos.x, worldY - cameraPos.y, worldZ - cameraPos.z);
      matrices.mulPose(Axis.YP.rotationDegrees(-aM_.gameRenderer.mainCamera().yRot()));
      matrices.mulPose(Axis.XP.rotationDegrees(aM_.gameRenderer.mainCamera().xRot()));
      if (rotation != 0.0F) {
         matrices.mulPose(Axis.ZP.rotationDegrees(rotation));
      }
      Matrix4f matrix = matrices.last().pose();
      texVertex(buffer, matrix, -half, -half, 0.0F, 0.0F, 1.0F, r, g, b, a);
      texVertex(buffer, matrix, -half, half, 0.0F, 0.0F, 0.0F, r, g, b, a);
      texVertex(buffer, matrix, half, half, 0.0F, 1.0F, 0.0F, r, g, b, a);
      texVertex(buffer, matrix, half, -half, 0.0F, 1.0F, 1.0F, r, g, b, a);
      matrices.popPose();
   }

   private static void texVertex(VertexConsumer buffer, Matrix4f matrix, float x, float y, float z,
         float u, float v, int r, int g, int b, int a) {
      buffer.addVertex(matrix, x, y, z)
            .setColor(r, g, b, a)
            .setUv(u, v)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(15728880)
            .setNormal(0.0F, 0.0F, 1.0F);
   }

   private void drawGhostOrbits3D(RenderFrame event, Immediate immediate, LivingEntity target) {
      if (target == null || this.appearValue <= 0.001F || this.lastTargetPos == null) return;

      if (this.orbitLastTarget != target) {
         for (int i = 0; i < ORBIT_PARTICLE_COUNT; i++) {
            this.orbitPositions[i] = null;
            this.orbitMotions[i] = Vec3.ZERO;
            this.orbitTrails[i].clear();
         }
         this.orbitLastTarget = target;
      }

      PoseStack matrices = event.getPoseStack();
      Vec3 camPos = aM_.gameRenderer.mainCamera().position();
      float partialTicks = event.getTickDelta();

      double tx = Mth.lerp(partialTicks, target.xOld, target.getX());
      double ty = Mth.lerp(partialTicks, target.yOld, target.getY());
      double tz = Mth.lerp(partialTicks, target.zOld, target.getZ());
      Vec3 targetCenter = new Vec3(tx, ty + target.getBbHeight() / 2.0, tz);

      long now = System.currentTimeMillis();
      if (this.orbitLastTime == 0L) this.orbitLastTime = now;
      float dtMs = now - this.orbitLastTime;
      this.orbitLastTime = now;
      float fpsFactor = 500.0F / Math.max(aM_.getFps(), 10);
      this.orbitMovingAngle += (20.0F * dtMs / 16.667F) * (ORBIT_SPEED / 55.0F);

      boolean isHurt = target.hurtTime > 7;
      float shrinkTarget = isHurt ? 1.0F : 0.0F;
      this.orbitShrinkValue = this.animateTo(this.orbitShrinkValue, shrinkTarget, 0.06F);

      VertexConsumer buffer = immediate.getBuffer(ESP_BLOOM_NO_DEPTH_LAYER);
      int baseColor = this.getESPColor();
      float hurtPC = this.getHurtPC(target);
      int hurtRed = ColorUtil.getColor(255, 3, 3, 255);

      for (int i = 0; i < ORBIT_PARTICLE_COUNT; i++) {
         float angleOffset = i * 360.0F / ORBIT_PARTICLE_COUNT;
         float currentAngle = this.orbitMovingAngle + angleOffset;
         double radian = Math.toRadians(currentAngle);
         float orbitRadius = ORBIT_BASE_RADIUS - this.orbitShrinkValue * ORBIT_BASE_RADIUS;
         float ox = (float) Math.sin(radian) * orbitRadius;
         float oz = (float) Math.cos(radian) * orbitRadius;
         double oy = 0.3 * Math.sin(Math.toRadians(this.orbitMovingAngle / (i + 1.0F)));

         Vec3 targetGhostPos = targetCenter.add(ox, oy, oz);
         if (this.orbitPositions[i] == null || this.orbitPositions[i].distanceTo(targetGhostPos) > 10) {
            this.orbitPositions[i] = targetGhostPos;
            this.orbitMotions[i] = Vec3.ZERO;
         }

         float mul = ORBIT_BASE_MUL * fpsFactor;
         Vec3 diff = targetGhostPos.subtract(this.orbitPositions[i]);
         this.orbitMotions[i] = diff.multiply(mul, mul, mul);
         this.orbitPositions[i] = this.orbitPositions[i].add(this.orbitMotions[i]);

         java.util.List<Vec3> trail = this.orbitTrails[i];
         if (trail.isEmpty() || trail.get(0).distanceTo(this.orbitPositions[i]) > 0.01) {
            trail.add(0, this.orbitPositions[i]);
            while (trail.size() > ORBIT_TRAIL_LENGTH) trail.remove(trail.size() - 1);
         }

         int trailSize = trail.size();
         for (int j = 0; j < trailSize; j++) {
            Vec3 p = trail.get(j);
            float offset = 1.0F - (float) j / ORBIT_TRAIL_LENGTH;
            float opacity = (float) Math.pow(offset, 1.8) * this.appearValue * 0.7F;
            int color = ColorUtil.replAlpha(baseColor, (int) (opacity * 255));
            color = ColorUtil.overCol(color, ColorUtil.replAlpha(hurtRed, (int) (opacity * 255)), hurtPC);
            int r = color >> 16 & 0xFF, g = color >> 8 & 0xFF, b = color & 0xFF, a = color >> 24 & 0xFF;
            float scale = ORBIT_SCALE_CACHE[Math.min((int) (offset * 100), 100)] * 0.8F;

            matrices.pushPose();
            matrices.translate(p.x - camPos.x, p.y - camPos.y, p.z - camPos.z);
            matrices.mulPose(Axis.YP.rotationDegrees(-aM_.gameRenderer.mainCamera().yRot()));
            matrices.mulPose(Axis.XP.rotationDegrees(aM_.gameRenderer.mainCamera().xRot()));
            Matrix4f matrix = matrices.last().pose();
            texVertex(buffer, matrix, -scale, scale, 0.0F, 0.0F, 1.0F, r, g, b, a);
            texVertex(buffer, matrix, scale, scale, 0.0F, 1.0F, 1.0F, r, g, b, a);
            texVertex(buffer, matrix, scale, -scale, 0.0F, 1.0F, 0.0F, r, g, b, a);
            texVertex(buffer, matrix, -scale, -scale, 0.0F, 0.0F, 0.0F, r, g, b, a);
            matrices.popPose();
         }

         if (!trail.isEmpty()) {
            Vec3 head = trail.get(0);
            float headScale = 0.35F * this.appearValue;
            int headBase = ColorUtil.replAlpha(baseColor, (int) (120 * this.appearValue));
            int headColor = ColorUtil.overCol(headBase, ColorUtil.replAlpha(hurtRed, (int) (120 * this.appearValue)), hurtPC);
            int r = headColor >> 16 & 0xFF, g = headColor >> 8 & 0xFF, b = headColor & 0xFF, a = headColor >> 24 & 0xFF;
            matrices.pushPose();
            matrices.translate(head.x - camPos.x, head.y - camPos.y, head.z - camPos.z);
            matrices.mulPose(Axis.YP.rotationDegrees(-aM_.gameRenderer.mainCamera().yRot()));
            matrices.mulPose(Axis.XP.rotationDegrees(aM_.gameRenderer.mainCamera().xRot()));
            Matrix4f matrix = matrices.last().pose();
            texVertex(buffer, matrix, -headScale, headScale, 0.0F, 0.0F, 1.0F, r, g, b, a);
            texVertex(buffer, matrix, headScale, headScale, 0.0F, 1.0F, 1.0F, r, g, b, a);
            texVertex(buffer, matrix, headScale, -headScale, 0.0F, 1.0F, 0.0F, r, g, b, a);
            texVertex(buffer, matrix, -headScale, -headScale, 0.0F, 0.0F, 0.0F, r, g, b, a);
            matrices.popPose();
         }
      }
   }

   private void addBMWGhosts(LivingEntity entity, int cornersCount, int maxTime, int colorBase) {
      float xzRange = 0.7F;
      float yRange = entity.getBbHeight();
      int delayXZ = 2000;
      int delayY = 1700;
      long time = System.currentTimeMillis();
      float rotateProgress = (float) (time % delayXZ) / delayXZ;
      float xzRotate = rotateProgress * 360.0F;
      float yProgress = (float) (time % delayY) / delayY;
      float yLrpPC = 0.5F - 0.5F * Mth.cos(yProgress * (float) (Math.PI * 2));

      for (int corner = 0; corner < cornersCount; corner++) {
         float cornersPC = (float) corner / cornersCount;
         double yawRad = Math.toRadians(Mth.wrapDegrees(cornersPC * 360.0F + xzRotate));
         float offsetX = -((float) Math.sin(yawRad)) * xzRange;
         float offsetY = yRange * yLrpPC;
         float offsetZ = (float) Math.cos(yawRad) * xzRange;
         this.bmwPoints.add(new GlowPoint(offsetX, offsetY, offsetZ, maxTime, colorBase));
      }
   }

   private void drawBMW3D(RenderFrame event, Immediate immediate) {
      if (this.bmwPoints.isEmpty() || this.appearValue <= 0.001F) return;
      LivingEntity renderTarget = this.lastTarget;
      if (renderTarget == null && this.lastTargetPos == null) return;

      float partialTicks = event.getTickDelta();
      Vec3 basePos;
      if (renderTarget != null && renderTarget.isAlive()) {
         basePos = new Vec3(
            Mth.lerp(partialTicks, renderTarget.xOld, renderTarget.getX()),
            Mth.lerp(partialTicks, renderTarget.yOld, renderTarget.getY()),
            Mth.lerp(partialTicks, renderTarget.zOld, renderTarget.getZ()));
      } else {
         basePos = this.lastTargetPos;
      }
      if (basePos == null) return;

      Vec3 cam = aM_.gameRenderer.mainCamera().position();
      float hurtPC = this.getHurtPC(renderTarget);
      float fixedScreenSize = 6.0F;
      VertexConsumer buffer = immediate.getBuffer(ESP_BLOOM_NO_DEPTH_LAYER);
      PoseStack matrices = event.getPoseStack();
      int hurtRed = ColorUtil.getColor(255, 3, 3, 255);

      for (GlowPoint point : this.bmwPoints) {
         float timePC = point.getTimeProgress();
         float trailFactor = 1.0F - timePC * 0.6F;
         double worldX = basePos.x + point.x;
         double worldY = basePos.y + point.y;
         double worldZ = basePos.z + point.z;
         float sz = fixedScreenSize * trailFactor;
         int alphaI = (int) (255.0F * this.appearValue * trailFactor * 0.8F);
         alphaI = Math.max(0, Math.min(255, alphaI));
         int col = ColorUtil.replAlpha(point.baseColor, alphaI);
         int redC = ColorUtil.replAlpha(hurtRed, alphaI);
         int finalColor = ColorUtil.overCol(col, redC, hurtPC);
         this.drawBillboard(buffer, matrices, cam, worldX, worldY, worldZ, sz, finalColor, 0.0F);
      }
   }

   private void drawCompass3D(RenderFrame event, Immediate immediate, LivingEntity target) {
      if (target == null || this.appearValue <= 0.001F || this.lastTargetPos == null) return;
      PoseStack matrices = event.getPoseStack();
      Vec3 camPos = aM_.gameRenderer.mainCamera().position();
      float partialTicks = event.getTickDelta();
      double x = Mth.lerp(partialTicks, target.xOld, target.getX()) - camPos.x;
      double y = Mth.lerp(partialTicks, target.yOld, target.getY()) - camPos.y;
      double z = Mth.lerp(partialTicks, target.zOld, target.getZ()) - camPos.z;
      float height = target.getBbHeight();

      final double FLOOR_OFFSET = 0.15;
      short period = 1500;
      double t = System.currentTimeMillis() % (long) period;
      boolean ascending = t > (period / 2);
      float progress = (float) (t / (period / 2.0));
      if (ascending) progress -= 1.0F;
      else progress = 1.0F - progress;
      progress = progress < 0.5F ? 2.0F * progress * progress :
         (float) (1.0 - Math.pow(-2.0F * progress + 2.0F, 2.0) / 2.0);
      double yOffset = height / 2.0F * (progress > 0.5F ? 1.0F - progress : progress) * (ascending ? -1 : 1);

      matrices.pushPose();
      matrices.translate(x, y + height * progress + yOffset + FLOOR_OFFSET, z);

      float hurtPC = this.getHurtPC(target);
      float hurtTime = Mth.clamp((target.hurtTime - (target.hurtTime != 0 ? partialTicks : 0.0F)) / 10.0F, 0.0F, 1.0F);
      long timeMs = (long) ((System.currentTimeMillis() - this.compassTimestamp4) / 2.5F);
      long nanoTime = System.nanoTime();
      float deltaTime = (nanoTime - this.compassTimestamp5) / 2_000_000.0F;
      this.compassTimestamp5 = nanoTime;
      this.compassValue23 += hurtTime * deltaTime;

      VertexConsumer buffer = immediate.getBuffer(ESP_BLOOM_LAYER);
      int baseColor = this.getESPColor();
      int hurtRed = ColorUtil.getColor(255, 3, 3, 255);

      for (int layer = 0; layer < 4; layer++) {
         for (int i = 0; i < 15; i++) {
            matrices.pushPose();
            float particleProgress = i / 14.0F;
            float sizeP = (0.5F * (1.0F - particleProgress) + 0.5F * particleProgress) * this.appearValue;
            float angle = 0.2F * (timeMs + this.compassValue23 - i * 3.5F) / 15.0F;
            boolean firstHalf = particleProgress < 0.5F;
            float wave = firstHalf ? particleProgress * 2.0F : (1.0F - particleProgress) * 2.0F;
            double amplitude = Math.sin(wave * Math.PI) * 2.0;
            java.util.Random random = new java.util.Random(i * 12345L);
            double offsetX = (random.nextDouble() - 0.5) * amplitude;
            double offsetY = (random.nextDouble() - 0.5) * amplitude;
            double offsetZ = (random.nextDouble() - 0.5) * amplitude;
            double animOffsetX = offsetX * this.appearValue - offsetX;
            double animOffsetY = offsetY * this.appearValue - offsetY;
            double animOffsetZ = offsetZ * this.appearValue - offsetZ;
            double radius = 0.7;

            switch (layer) {
               case 0:
                  matrices.translate(Math.cos(angle) * radius + animOffsetX, animOffsetY, Math.sin(angle) * radius + animOffsetZ);
                  break;
               case 1:
                  matrices.translate(-Math.sin(angle) * radius + animOffsetX, animOffsetY, Math.cos(angle) * radius + animOffsetZ);
                  break;
               case 2:
                  matrices.translate(-Math.cos(angle) * radius + animOffsetX, animOffsetY, -Math.sin(angle) * radius + animOffsetZ);
                  break;
               case 3:
                  matrices.translate(Math.sin(angle) * radius + animOffsetX, animOffsetY, -Math.cos(angle) * radius + animOffsetZ);
                  break;
            }

            float particleSize = sizeP * 0.5F;
            int particleColor = ColorUtil.replAlpha(baseColor, (int) (160 * this.appearValue));
            particleColor = ColorUtil.overCol(particleColor, ColorUtil.replAlpha(hurtRed, (int) (160 * this.appearValue)), hurtPC);
            int r = particleColor >> 16 & 0xFF, g = particleColor >> 8 & 0xFF, b = particleColor & 0xFF, a = particleColor >> 24 & 0xFF;

            matrices.mulPose(Axis.YP.rotationDegrees(-aM_.gameRenderer.mainCamera().yRot()));
            matrices.mulPose(Axis.XP.rotationDegrees(aM_.gameRenderer.mainCamera().xRot()));
            Matrix4f matrix = matrices.last().pose();
            texVertex(buffer, matrix, -particleSize, -particleSize, 0.0F, 1.0F, 1.0F, r, g, b, a);
            texVertex(buffer, matrix, particleSize, -particleSize, 0.0F, 0.0F, 1.0F, r, g, b, a);
            texVertex(buffer, matrix, particleSize, particleSize, 0.0F, 0.0F, 0.0F, r, g, b, a);
            texVertex(buffer, matrix, -particleSize, particleSize, 0.0F, 1.0F, 0.0F, r, g, b, a);
            matrices.popPose();
         }
      }
      matrices.popPose();
   }

   private static class GlowPoint {
      final float x;
      final float y;
      final float z;
      final long startTime;
      final int maxLife;
      final int baseColor;

      GlowPoint(float x, float y, float z, int maxLife, int baseColor) {
         this.x = x;
         this.y = y;
         this.z = z;
         this.startTime = System.currentTimeMillis();
         this.maxLife = maxLife;
         this.baseColor = baseColor;
      }

      boolean shouldRemove() {
         return System.currentTimeMillis() - this.startTime >= this.maxLife;
      }

      float getTimeProgress() {
         return Mth.clamp((float) (System.currentTimeMillis() - this.startTime) / this.maxLife, 0.0F, 1.0F);
      }
   }
}
