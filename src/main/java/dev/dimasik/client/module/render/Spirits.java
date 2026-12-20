package dev.dimasik.client.module.render;

import dev.dimasik.client.system.render.VisualUpload;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.systems.RenderSystem.AutoStorageIndexBuffer;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.MeshData;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.pipeline.RenderPipeline;

import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuSampler;
import com.mojang.blaze3d.textures.GpuTextureView;

import java.awt.Color;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.Random;
import net.minecraft.client.Camera;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.system.MemoryUtil;

import dev.dimasik.client.module.Category;
import dev.dimasik.client.module.Module;
import dev.dimasik.client.setting.impl.*;
import dev.dimasik.client.system.core.ModuleEntry;
import dev.dimasik.client.system.event.AhEvent2;
import dev.dimasik.client.system.event.AntiServerSwapEvent;
import dev.dimasik.client.system.event.AutoShiftEvent;
import dev.dimasik.client.system.combat.AimAssistEvent3;
import dev.dimasik.client.system.visual.AmbienceComponent;
import dev.dimasik.client.system.visual.AmbienceSession3;
import dev.dimasik.client.system.ui.ThemeEditor;
import dev.dimasik.client.system.ui.ThemeColorRole;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;

public class Spirits extends Module {
   private final AhEvent2<AimAssistEvent3> renderEvent = this::onRender3D;
   private final AhEvent2<AntiServerSwapEvent> packetEvent = this::onPacket;
   private final AhEvent2<AutoShiftEvent> attackEvent = this::onAttack;
   private Matrix4f renderMatrix = new Matrix4f();
   private static final float TWO_PI = (float) (Math.PI * 2);
   private static final int MAX_SPARKS = 2600;
   private static final float SUBSTEP = 0.004166667F;
   private static final double MAX_SPIRIT_SPEED = 42.0;
   private static final double TELEPORT_DISTANCE = 12.0;
   private static final float RING_DURATION = 1.25F;
   private static final int MAX_RIBBON_POINTS = 170;
   private static final int MAX_RINGS = 12;
   private static final int MOTES = 3;
   private static final int COLOR_NOVA = 16766042;
   private static final int COLOR_LIFE = 8191899;
   private static final int COLOR_WHITE = 16777215;
   private static final int[] PALETTE_FLAME = new int[]{16774328, 16757820, 16734751, 14163514};
   private static final int[] PALETTE_PHANTOM = new int[]{8255999, 11122943, 15923199, 8255999};
   private static final int[] PALETTE_VOID = new int[]{10181887, 4922326, 16732120, 10181887};
   private static final Identifier TEX_BLOOM = Identifier.fromNamespaceAndPath("dimasik", "spirits/bloom");
   private static final Identifier TEX_SPARKLE = Identifier.fromNamespaceAndPath("dimasik", "spirits/sparkle");
   private static final Identifier TEX_RING = Identifier.fromNamespaceAndPath("dimasik", "spirits/ring");
   private static final Identifier TEX_GLOW = Identifier.fromNamespaceAndPath("dimasik", "spirits/glow");

   private static final int UNIFORM_SIZE = 64;
   private static RenderPipeline pipeline;
   private static GpuBuffer uniformBuffer;
   private static GpuBuffer vbo;
   private static ByteBuffer uniformScratch;
   private static GpuTextureView viewBloom;
   private static GpuTextureView viewSparkle;
   private static GpuTextureView viewRing;
   private static GpuTextureView viewGlow;
   private final SliderSetting count = new SliderSetting("Количество", 10.0F, 3.0F, 24.0F).m_828(1.0F);
   private final CheckboxSetting hideFirstPerson = new CheckboxSetting("Скрывать от первого лица", false);
   private final MultiChoiceSetting palette = new MultiChoiceSetting("Палитра", new ModuleEntry("Тема"), new ModuleEntry("Радуга"), new ModuleEntry("Пламя"), new ModuleEntry("Призрак"), new ModuleEntry("Бездна"), new ModuleEntry("Свой"));
   private final ColorSetting color1 = new ColorSetting("Цвет 1", 0xFF000000 | 8255999);
   private final ColorSetting color2 = new ColorSetting("Цвет 2", 0xFF000000 | 11820287);
   private final SliderSetting size = new SliderSetting("Размер", 1.0F, 0.4F, 2.5F).m_828(0.05F);
   private final SliderSetting speed = new SliderSetting("Скорость", 1.0F, 0.3F, 3.0F).m_828(0.05F);
   private final SliderSetting radius = new SliderSetting("Радиус орбиты", 1.2F, 0.6F, 2.5F).m_828(0.05F);
   private final SliderSetting trailLength = new SliderSetting("Длина шлейфа", 0.8F, 0.0F, 2.0F).m_828(0.05F);
   private final SliderSetting trailWidth = new SliderSetting("Ширина шлейфа", 1.3F, 0.2F, 3.0F).m_828(0.05F);
   private final SliderSetting brightness = new SliderSetting("Яркость", 1.3F, 0.2F, 3.0F).m_828(0.05F);
   private final SliderSetting sparkDensity = new SliderSetting("Плотность искр", 1.5F, 0.1F, 4.0F).m_828(0.1F);
   private final Random random = new Random();
   private final List<Spirits.Spirit> spirits = new ArrayList<>();
   private final List<Spirits.Spark> sparks = new ArrayList<>();
   private final List<Spirits.Ring> rings = new ArrayList<>();
   private Spirits.Mood mood = Spirits.Mood.ORBIT;
   private float moodAge;
   private float time;
   private long lastFrameNanos;
   private boolean hasAnchor;
   private double px;
   private double py;
   private double pz;
   private double pvx;
   private double pvy;
   private double pvz;
   private float bodyHeight = 1.8F;
   private float yawRad;
   private boolean gliding;
   private float idleTime;
   private LivingEntity huntTarget;
   private float huntTimer;
   private float lastAttackAge = 99.0F;
   private int pendingDashes;
   private boolean hasHuntAnchor;
   private double hx;
   private double hy;
   private double hz;
   private double hvx;
   private double hvy;
   private double hvz;
   private float huntRadius = 1.0F;
   private float charge;
   private boolean charging;
   private boolean chargeFullAnnounced;
   private float novaTimer;
   private float novaGlow;
   private float pillar;
   private float pillarPower;
   private float linkAlpha;
   private float linkRange = 1.0F;
   private final float[] ptX = new float[170];
   private final float[] ptY = new float[170];
   private final float[] ptZ = new float[170];
   private final float[] ptT = new float[170];
   private final float[] sideX = new float[170];
   private final float[] sideY = new float[170];
   private final float[] sideZ = new float[170];
   private float rightX;
   private float rightY;
   private float rightZ;
   private float upX;
   private float upY;
   private float upZ;
   private double camX;
   private double camY;
   private double camZ;
   private int cfgCount;
   private String cfgPalette;
   private int cfgColor1;
   private int cfgColor2;
   private float cfgSize;
   private float cfgSpeed;
   private float cfgRadius;
   private float cfgTrailLength;
   private float cfgTrailWidth;
   private float cfgBrightness;
   private float cfgSparkDensity;

   public Spirits() {
      super("Spirits", "Духи-спутники, кружащие вокруг игрока", Category.RENDER);
      this.color1.m_822(() -> this.palette.m_7568("Свой"));
      this.color2.m_822(() -> this.palette.m_7568("Свой"));
      this.trailWidth.m_822(() -> this.trailLength.m_8768() > 0.0);
      this.m_795(
         this.hideFirstPerson,
         this.count,
         this.palette,
         this.color1,
         this.color2,
         this.size,
         this.speed,
         this.radius,
         this.trailLength,
         this.trailWidth,
         this.brightness,
         this.sparkDensity
      );
      this.syncConfig();
   }

   @Override
   public void m_778() {
      this.reset();
      
   }

   @Override
   public void m_732() {
      this.reset();
      
   }

   private void reset() {
      this.spirits.clear();
      this.sparks.clear();
      this.rings.clear();
      this.mood = Spirits.Mood.ORBIT;
      this.moodAge = 0.0F;
      this.time = 0.0F;
      this.lastFrameNanos = 0L;
      this.hasAnchor = false;
      this.pvx = this.pvy = this.pvz = 0.0;
      this.idleTime = 0.0F;
      this.huntTarget = null;
      this.huntTimer = 0.0F;
      this.pendingDashes = 0;
      this.hasHuntAnchor = false;
      this.charge = 0.0F;
      this.charging = false;
      this.chargeFullAnnounced = false;
      this.novaTimer = 0.0F;
      this.novaGlow = 0.0F;
      this.linkAlpha = 0.0F;
   }

   private void onAttack(AutoShiftEvent event) {
      if (event.m_9372() != AutoShiftEvent.Class_327mRdjAqNoPaemJ.POST || event.m_9371() != f_11537.player
            || !(event.m_9370() instanceof LivingEntity target) || target == f_11537.player || !target.isAlive()) return;
      if (this.huntTarget != target) this.hasHuntAnchor = false;
      this.huntTarget = target;
      this.huntTimer = 4.0F;
      this.lastAttackAge = 0.0F;
      this.pendingDashes = Mth.clamp(this.spirits.size() / 2, 1, 6);
   }

   private void onPacket(AntiServerSwapEvent event) {
      if (event.m_5619() instanceof ClientboundEntityEventPacket packet && packet.getEventId() == 35) {
         f_11537.execute(() -> {
            if (this.m_776() && f_11537.level != null && f_11537.player != null && packet.getEntity(f_11537.level) == f_11537.player) this.onTotemPop();
         });
      }
   }

   private void onTotemPop() {
      if (!this.spirits.isEmpty()) {
         this.novaTimer = 1.0F;
         this.novaGlow = 1.0F;
         this.charging = false;
         this.charge = 0.0F;

         for (Spirits.Spirit s : this.spirits) {
            double[] dir = this.randomDirection(0.45);
            double sp = 11.0 + this.random.nextDouble() * 8.0;
            s.vx = dir[0] * sp;
            s.vy = dir[1] * sp;
            s.vz = dir[2] * sp;
            s.stun = 0.55F + this.random.nextFloat() * 0.25F;
            s.recover = 0.0F;
            s.dashTime = 0.0F;
            s.flash = 1.0F;
         }

         this.burst(this.px, this.py + this.bodyHeight * 0.55, this.pz, 420, 11.0F, 16766042, 8191899, 0.35F, true, 2.8F);
         this.spawnRing(this.px, this.py + 0.03, this.pz, 1.6F, 0.0F);
         this.spawnRing(this.px, this.py + 0.03, this.pz, 1.2F, 0.12F);
         this.spawnRing(this.px, this.py + 0.03, this.pz, 0.9F, 0.24F);
      }
   }

   public void onRender3D(AimAssistEvent3 event) {
      if (f_11537.player != null && f_11537.level != null) {
         try {
            this.syncConfig();
            this.renderMatrix = event.m_5006().last().pose();
            if (!this.ensureResources()) {
               return;
            }

            this.frame(event.m_5005().getGameTimeDeltaPartialTick(true));
            if (this.hideFirstPerson.m_8768() && f_11537.options.getCameraType().isFirstPerson()) {
               return;
            }

            this.draw(f_11537.gameRenderer.mainCamera());
         } catch (Throwable var3) {
            var3.printStackTrace();
         }
      } else {
         this.reset();
      }
   }

   private void syncConfig() {
      this.cfgCount = (int)Math.round(this.count.m_8768());
      if (this.palette.m_7568("Тема")) {
         this.cfgPalette = "Свой";
         int base = ThemeEditor.m_3820(ThemeColorRole.MAIN) & 16777215;
         float[] hsb = Color.RGBtoHSB(base >> 16 & 0xFF, base >> 8 & 0xFF, base & 0xFF, null);
         this.cfgColor1 = base;
         this.cfgColor2 = Color.HSBtoRGB(hsb[0] + 0.12F, Math.min(1.0F, hsb[1] * 0.9F), Math.min(1.0F, hsb[2] * 1.1F + 0.1F)) & 16777215;
      } else {
         this.cfgPalette = this.palette.m_7564().m_1181();
         this.cfgColor1 = this.color1.m_8768() & 16777215;
         this.cfgColor2 = this.color2.m_8768() & 16777215;
      }

      this.cfgSize = (float)this.size.m_8768();
      this.cfgSpeed = (float)this.speed.m_8768();
      this.cfgRadius = (float)this.radius.m_8768();
      this.cfgTrailLength = (float)this.trailLength.m_8768();
      this.cfgTrailWidth = (float)this.trailWidth.m_8768();
      this.cfgBrightness = (float)this.brightness.m_8768();
      this.cfgSparkDensity = (float)this.sparkDensity.m_8768();
   }

   private void onHuntKill() {
      if (this.hasHuntAnchor) {
         for (Spirits.Spirit s : this.spirits) {
            s.flash = 1.0F;
            s.dashTime = 0.0F;
         }

         int n = Math.max(1, this.spirits.size());

         for (int i = 0; i < 240; i++) {
            double a = this.random.nextDouble() * (float) (Math.PI * 2);
            double r = this.random.nextDouble() * 1.8;
            Spirits.Spark p = this.spark(this.hx + Math.cos(a) * 0.2, this.hy - 0.3, this.hz + Math.sin(a) * 0.2);
            if (p == null) {
               break;
            }

            p.vx = Math.cos(a) * r;
            p.vz = Math.sin(a) * r;
            p.vy = 3.5 + this.random.nextDouble() * 6.5;
            p.life = 1.3F + this.random.nextFloat() * 1.0F;
            p.size = 0.06F + this.random.nextFloat() * 0.09F;
            p.gravity = 4.0F;
            p.drag = 1.1F;
            p.star = this.random.nextFloat() < 0.4F;
            p.color = lerpColor(this.spiritColor(this.random.nextInt(n), n), 16777215, this.random.nextFloat() * 0.5F);
         }

         double gy = this.huntTarget != null ? this.hy - this.huntTarget.getBbHeight() * 0.55 + 0.03 : this.hy - 0.9;
         this.spawnRing(this.hx, gy, this.hz, 1.1F, 0.0F);
         this.spawnRing(this.hx, gy, this.hz, 0.7F, 0.15F);
         this.playSound(SoundEvents.AMETHYST_BLOCK_RESONATE, 0.7F, 1.4F);
      }
   }

   private void frame(float tickDelta) {
      LocalPlayer player = f_11537.player;
      long now = System.nanoTime();
      float dt = this.lastFrameNanos == 0L ? 0.0F : (float)(now - this.lastFrameNanos) / 1.0E9F;
      this.lastFrameNanos = now;
      dt = Mth.clamp(dt, 0.0F, 0.05F);
      if (f_11537.isPaused()) {
         dt = 0.0F;
      }

      Vec3 pos = player.getPosition(tickDelta);
      this.bodyHeight = player.getBbHeight();
      this.yawRad = (float)Math.toRadians(player.getViewYRot(tickDelta));
      this.gliding = player.isFallFlying();
      boolean teleported = !this.hasAnchor || sq(pos.x - this.px, pos.y - this.py, pos.z - this.pz) > 144.0;
      if (teleported) {
         this.pvx = this.pvy = this.pvz = 0.0;
      } else if (dt > 0.0F) {
         float a = 1.0F - (float)Math.exp(-dt * 10.0F);
         this.pvx = this.pvx + ((pos.x - this.px) / dt - this.pvx) * a;
         this.pvy = this.pvy + ((pos.y - this.py) / dt - this.pvy) * a;
         this.pvz = this.pvz + ((pos.z - this.pz) / dt - this.pvz) * a;
      }

      this.px = pos.x;
      this.py = pos.y;
      this.pz = pos.z;
      this.hasAnchor = true;
      this.syncCount();
      if (teleported) {
         this.snapAll();
      }

      if (!(dt <= 0.0F)) {
         this.time += dt;
         this.updateHunt(tickDelta, dt);
         this.updateStates(player, dt);
         this.simulate(dt);
         this.updateSparks(dt);
         this.pillar = Math.max(0.0F, this.pillar - dt * 2.6F);
         Iterator<Spirits.Ring> it = this.rings.iterator();

         while (it.hasNext()) {
            Spirits.Ring r = it.next();
            r.age += dt;
            if (r.age > 1.25F) {
               it.remove();
            }
         }
      }
   }

   private void syncCount() {
      int want = Mth.clamp(this.cfgCount, 1, 32);
      boolean fresh = this.spirits.isEmpty();

      while (this.spirits.size() < want) {
         Spirits.Spirit s = new Spirits.Spirit(this.random);
         this.placeAtChest(s);
         s.spawnDelay = fresh ? 0.02F + this.spirits.size() * 0.075F : 0.01F;
         this.spirits.add(s);
      }

      while (this.spirits.size() > want) {
         Spirits.Spirit s = this.spirits.remove(this.spirits.size() - 1);
         if (s.spawn > 0.2F) {
            this.burst(s.x, s.y, s.z, 30, 2.6F, this.spiritColor(this.spirits.size(), want + 1), 16777215, 0.2F, true, 0.9F);
         }
      }
   }

   private void placeAtChest(Spirits.Spirit s) {
      s.x = this.px + (this.random.nextDouble() - 0.5) * 0.1;
      s.y = this.py + this.bodyHeight * 0.6;
      s.z = this.pz + (this.random.nextDouble() - 0.5) * 0.1;
      s.vx = s.vy = s.vz = 0.0;
      s.trail.clear();
   }

   private void snapAll() {
      for (Spirits.Spirit s : this.spirits) {
         this.placeAtChest(s);
         s.dashTime = 0.0F;
         s.stun = 0.0F;
      }

      this.sparks.clear();
   }

   private void updateHunt(float tickDelta, float dt) {
      this.lastAttackAge += dt;
      if (this.huntTarget != null) {
         boolean dead = this.huntTarget.isDeadOrDying() || this.huntTarget.getHealth() <= 0.0F;
         boolean vanishedAfterHit = this.huntTarget.isRemoved() && this.lastAttackAge < 1.0F;
         if (dead || vanishedAfterHit) {
            this.onHuntKill();
            this.huntTarget = null;
         } else if (this.huntTarget.isRemoved() || this.huntTarget.distanceToSqr(f_11537.player) > 576.0) {
            this.huntTarget = null;
         }
      }
      if (this.huntTimer > 0.0F) {
         this.huntTimer -= dt;
      }

      if (this.huntTarget != null && !(this.huntTimer <= 0.0F)) {
         Vec3 tp = this.huntTarget.getPosition(tickDelta);
         double cx = tp.x;
         double cy = tp.y + this.huntTarget.getBbHeight() * 0.55;
         double cz = tp.z;
         if (this.hasHuntAnchor) {
            float a = 1.0F - (float)Math.exp(-dt * 10.0F);
            this.hvx = this.hvx + ((cx - this.hx) / dt - this.hvx) * a;
            this.hvy = this.hvy + ((cy - this.hy) / dt - this.hvy) * a;
            this.hvz = this.hvz + ((cz - this.hz) / dt - this.hvz) * a;
         } else {
            this.hvx = this.hvy = this.hvz = 0.0;
         }

         this.hx = cx;
         this.hy = cy;
         this.hz = cz;
         this.hasHuntAnchor = true;
         this.huntRadius = this.huntTarget.getBbWidth() * 0.7F + 0.5F * this.cfgRadius;
         if (this.pendingDashes > 0) {
            this.launchDashes();
         }
      } else {
         this.huntTarget = null;
         this.hasHuntAnchor = false;
         this.pendingDashes = 0;
      }
   }

   private void launchDashes() {
      for (int k = 0; k < this.pendingDashes; k++) {
         Spirits.Spirit best = null;
         double bestDist = Double.MAX_VALUE;

         for (Spirits.Spirit s : this.spirits) {
            if (!(s.dashTime > 0.0F) && !(s.spawn < 0.9F) && !(s.stun > 0.0F)) {
               double d = sq(s.x - this.hx, s.y - this.hy, s.z - this.hz);
               if (d < bestDist) {
                  bestDist = d;
                  best = s;
               }
            }
         }

         if (best == null) {
            break;
         }

         double dx = this.hx - best.x;
         double dy = this.hy - best.y;
         double dz = this.hz - best.z;
         double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
         if (len < 0.2) {
            double[] r = this.randomDirection(0.0);
            dx = r[0];
            dy = r[1];
            dz = r[2];
            len = 1.0;
         }

         dx /= len;
         dy /= len;
         dz /= len;
         double pierce = this.huntRadius * 0.9 + 0.6;
         best.dashX = this.hx + dx * pierce;
         best.dashY = this.hy + dy * pierce * 0.5;
         best.dashZ = this.hz + dz * pierce;
         best.dashTime = 0.32F;
         best.dashHit = false;
         best.vx += dx * 6.0;
         best.vy += dy * 6.0;
         best.vz += dz * 6.0;
      }

      this.pendingDashes = 0;
   }

   private void updateStates(LocalPlayer player, float dt) {
      double horizontal = Math.sqrt(this.pvx * this.pvx + this.pvz * this.pvz);
      boolean grounded = player.onGround();
      if (horizontal < 0.8 && grounded) {
         this.idleTime += dt;
      } else {
         this.idleTime = 0.0F;
      }

      this.updateCharge(player, horizontal, grounded, dt);
      if (this.novaTimer > 0.0F) {
         this.novaTimer -= dt;
      }

      this.novaGlow = Math.max(0.0F, this.novaGlow - dt * 0.5F);
      Spirits.Mood next;
      if (this.novaTimer > 0.0F) {
         next = Spirits.Mood.NOVA;
      } else if (this.charging) {
         next = Spirits.Mood.CHARGE;
      } else if (this.huntTarget != null && this.hasHuntAnchor) {
         next = Spirits.Mood.HUNT;
      } else if ((!player.isSprinting() || !(horizontal > 4.5)) && (!this.gliding || !(horizontal > 3.0)) && !(horizontal > 8.0)) {
         if (this.idleTime > 1.6F) {
            next = Spirits.Mood.HALO;
         } else {
            next = Spirits.Mood.ORBIT;
         }
      } else {
         next = Spirits.Mood.STREAM;
      }

      if (next != this.mood) {
         this.mood = next;
         this.moodAge = 0.0F;
      } else {
         this.moodAge += dt;
      }
      float linkTarget = switch (this.mood) {
         case CHARGE -> 0.9F;
         default -> 0.0F;
         case HALO -> 1.0F;
         case ORBIT -> 0.35F;
      };
      this.linkAlpha = approach(this.linkAlpha, linkTarget, dt * 2.5F);
   }

   private void updateCharge(LocalPlayer player, double horizontal, boolean grounded, float dt) {
      boolean want = player.isShiftKeyDown() && grounded && horizontal < 1.2 && this.novaTimer <= 0.0F;
      if (want) {
         this.charging = true;
         this.charge = Math.min(1.0F, this.charge + dt / 1.25F);
         if (this.charge >= 1.0F && !this.chargeFullAnnounced) {
            this.chargeFullAnnounced = true;

            for (Spirits.Spirit s : this.spirits) {
               s.flash = Math.max(s.flash, 0.5F);
            }

            this.spawnRing(this.px, this.py + 0.03, this.pz, this.chargeRadius() * 0.55F, 0.0F);
            this.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.9F, 1.6F);
         }

         if (this.random.nextFloat() < dt * 22.0F * this.charge * this.cfgSparkDensity) {
            double a = this.random.nextDouble() * (float) (Math.PI * 2);
            double r = this.chargeRadius() + 0.9 + this.random.nextDouble() * 0.6;
            Spirits.Spark p = this.spark(this.px + Math.cos(a) * r, this.py + 0.06, this.pz + Math.sin(a) * r);
            if (p != null) {
               double in = 1.6 + this.charge * 1.4;
               p.vx = -Math.cos(a) * in - Math.sin(a) * 0.8;
               p.vz = -Math.sin(a) * in + Math.cos(a) * 0.8;
               p.vy = 0.05;
               p.life = 0.55F;
               p.size = 0.025F + this.random.nextFloat() * 0.02F;
               p.gravity = 0.0F;
               p.drag = 0.3F;
               p.star = false;
               p.color = lerpColor(this.spiritColor(this.random.nextInt(Math.max(1, this.spirits.size())), this.spirits.size()), 16777215, 0.3F);
            }
         }
      } else {
         if (this.charging && this.charge > 0.3F) {
            this.release(this.charge);
         }

         this.charging = false;
         this.chargeFullAnnounced = false;
         this.charge = Math.max(0.0F, this.charge - dt * 4.0F);
      }
   }

   private void release(float power) {
      int n = this.spirits.size();

      for (int i = 0; i < n; i++) {
         Spirits.Spirit s = this.spirits.get(i);
         double a = Math.atan2(s.z - this.pz, s.x - this.px);
         double out = 7.0 + power * 13.0;
         s.vx = Math.cos(a) * out;
         s.vz = Math.sin(a) * out;
         s.vy = 1.5 + power * 2.5;
         s.stun = 0.25F + power * 0.2F;
         s.recover = 0.0F;
         s.flash = 1.0F;
         s.dashTime = 0.0F;
      }

      int amount = (int)((24.0F + 40.0F * power) * this.cfgSparkDensity);

      for (int i = 0; i < amount; i++) {
         double a = (float) (Math.PI * 2) * i / Math.max(1, amount) + this.random.nextDouble() * 0.15;
         double sp = (3.5 + this.random.nextDouble() * 1.5) * (0.6 + power * 0.6);
         Spirits.Spark p = this.spark(this.px + Math.cos(a) * 0.25, this.py + 0.06, this.pz + Math.sin(a) * 0.25);
         if (p == null) {
            break;
         }

         p.vx = Math.cos(a) * sp;
         p.vz = Math.sin(a) * sp;
         p.vy = 0.15 + this.random.nextDouble() * 0.3;
         p.life = 0.45F + this.random.nextFloat() * 0.2F;
         p.size = 0.03F + this.random.nextFloat() * 0.02F;
         p.gravity = 0.0F;
         p.drag = 3.0F;
         p.star = false;
         p.color = lerpColor(this.spiritColor(this.random.nextInt(Math.max(1, n)), n), 16777215, 0.35F);
      }

      this.spawnRing(this.px, this.py + 0.03, this.pz, 0.5F + power * 0.7F, 0.0F);
      this.pillar = 1.0F;
      this.pillarPower = power;
      this.playSound(SoundEvents.EVOKER_CAST_SPELL, 0.6F + power * 0.4F, 1.5F - power * 0.4F);
      this.charge = 0.0F;
   }

   private void simulate(float dt) {
      int n = this.spirits.size();
      if (n != 0) {
         float baseK = 46.0F * (0.55F + 0.45F * this.cfgSpeed);
         float ramp = 0.3F + 0.7F * smooth(Math.min(1.0F, this.moodAge / 0.6F));
         float separation = 0.28F * this.cfgSize * (1.0F - this.charge * 0.6F);
         float sepSq = separation * separation;

         for (int i = 0; i < n; i++) {
            this.formation(this.spirits.get(i), i, n);
         }

         this.linkRange = this.computeLinkRange(n);
         int steps = Math.max(1, Math.min(12, (int)Math.ceil(dt / 0.004166667F)));
         float h = dt / steps;

         for (int step = 0; step < steps; step++) {
            for (int i = 0; i < n; i++) {
               Spirits.Spirit s = this.spirits.get(i);
               if (!(s.spawnDelay > 0.0F)) {
                  double ax;
                  double ay;
                  double az;
                  if (s.dashTime > 0.0F) {
                     float k = 380.0F;
                     float c = 2.0F * Mth.sqrt(k) * 0.42F;
                     ax = k * (s.dashX - s.x) - c * s.vx;
                     ay = k * (s.dashY - s.y) - c * s.vy;
                     az = k * (s.dashZ - s.z) - c * s.vz;
                  } else if (s.stun > 0.0F) {
                     ax = -1.2 * s.vx;
                     ay = -1.2 * s.vy - 6.0;
                     az = -1.2 * s.vz;
                  } else {
                     float k = baseK * s.kMul * ramp * (0.12F + 0.88F * s.recover);
                     float c = 2.0F * Mth.sqrt(k) * 0.7F;
                     ax = k * (s.tx - s.x) + c * (s.tvx - s.vx);
                     ay = k * (s.ty - s.y) + c * (s.tvy - s.vy);
                     az = k * (s.tz - s.z) + c * (s.tvz - s.vz);
                  }

                  for (int j = 0; j < n; j++) {
                     if (j != i) {
                        Spirits.Spirit o = this.spirits.get(j);
                        if (!(o.spawnDelay > 0.0F)) {
                           double dx = s.x - o.x;
                           double dy = s.y - o.y;
                           double dz = s.z - o.z;
                           double d2 = dx * dx + dy * dy + dz * dz;
                           if (!(d2 >= sepSq) && !(d2 < 1.0E-8)) {
                              double d = Math.sqrt(d2);
                              double f = (separation - d) / separation * 14.0 / d;
                              ax += dx * f;
                              ay += dy * f;
                              az += dz * f;
                           }
                        }
                     }
                  }

                  s.vx += ax * h;
                  s.vy += ay * h;
                  s.vz += az * h;
                  double v = s.speed();
                  if (v > 42.0) {
                     double scale = 42.0 / v;
                     s.vx *= scale;
                     s.vy *= scale;
                     s.vz *= scale;
                  }

                  s.x = s.x + s.vx * h;
                  s.y = s.y + s.vy * h;
                  s.z = s.z + s.vz * h;
                  if (s.dashTime > 0.0F && !s.dashHit && this.hasHuntAnchor) {
                     double hitR = Math.max(0.45, this.huntRadius * 0.45);
                     if (sq(s.x - this.hx, s.y - this.hy, s.z - this.hz) < hitR * hitR) {
                        s.dashHit = true;
                        s.flash = 1.0F;
                        this.dashImpact(s, i, n);
                     }
                  }
               }
            }
         }

         for (int ix = 0; ix < n; ix++) {
            Spirits.Spirit s = this.spirits.get(ix);
            if (s.spawnDelay > 0.0F) {
               s.spawnDelay -= dt;
               this.placeAtChest(s);
               if (s.spawnDelay <= 0.0F) {
                  double[] dir = this.randomDirection(0.5);
                  s.vx = dir[0] * 4.0;
                  s.vy = dir[1] * 4.0;
                  s.vz = dir[2] * 4.0;
                  s.flash = 1.0F;
                  this.burst(s.x, s.y, s.z, 18, 2.2F, this.spiritColor(ix, n), 16777215, 0.3F, true, 0.7F);
               }
            } else {
               s.spawn = Math.min(1.0F, s.spawn + dt * 2.2F);
               s.dashTime = Math.max(0.0F, s.dashTime - dt);
               if (s.stun > 0.0F) {
                  s.stun -= dt;
               } else if (s.recover < 1.0F) {
                  s.recover = Math.min(1.0F, s.recover + dt / 0.9F);
               }

               s.flash = Math.max(0.0F, s.flash - dt * 2.0F);
               s.flareRot = s.flareRot + dt * (s.flareSpin + (float)s.speed() * 0.25F);
               s.trail.push(s.x, s.y, s.z, this.time);
               s.trail.trim(this.time, this.cfgTrailLength);
               this.emitEmbers(s, ix, n, dt);
            }
         }
      }
   }

   private void formation(Spirits.Spirit s, int i, int n) {
      float sp = this.cfgSpeed;
      float rad = this.cfgRadius;
      float t = this.time;
      float base = (float) (Math.PI * 2) * i / n;
      double cx = this.px;
      double cy = this.py + this.bodyHeight * 0.55;
      double cz = this.pz;
      s.tvx = this.pvx;
      s.tvy = this.pvy;
      s.tvz = this.pvz;
      s.kMul = 1.0F;
      switch (this.mood) {
         case NOVA:
         case ORBIT: {
            float a = t * 1.35F * sp * s.speedMul + base;
            orbit(s, cx, cy, cz, a, rad * s.radiusMul, s.tilt, s.azimuth + t * 0.25F * sp);
            s.ty = s.ty + Mth.sin(t * 1.6F + s.phase) * 0.12F;
            s.kMul = this.mood == Spirits.Mood.NOVA ? 0.6F : 1.0F;
            break;
         }
         case CHARGE: {
            float c = smooth(Mth.clamp(this.charge * 1.15F, 0.0F, 1.0F));
            float a = t * sp * (1.2F + c * 6.5F) + base;
            float r = this.chargeRadius();
            float descend = smooth(Mth.clamp(this.charge * 2.2F, 0.0F, 1.0F));
            double high = cy + Mth.sin(t * 1.6F + s.phase) * 0.1F;
            s.tx = this.px + Mth.cos(a) * r;
            s.ty = high + (this.py + 0.12 - high) * descend;
            s.tz = this.pz + Mth.sin(a) * r;
            s.kMul = 2.0F;
            break;
         }
         case HUNT: {
            float dir = (i & 1) == 0 ? 1.0F : -1.0F;
            float a = dir * t * 3.4F * sp * s.speedMul + base;
            orbit(s, this.hx, this.hy, this.hz, a, this.huntRadius * s.radiusMul, 0.35F + s.tilt * 1.2F, s.azimuth + t * 0.9F);
            s.tvx = this.hvx;
            s.tvy = this.hvy;
            s.tvz = this.hvz;
            s.kMul = 1.7F;
            break;
         }
         case STREAM: {
            double horizontal = Math.sqrt(this.pvx * this.pvx + this.pvz * this.pvz);
            double dy;
            double dz;
            double dx;
            if (this.gliding) {
               double len = Math.sqrt(this.pvx * this.pvx + this.pvy * this.pvy + this.pvz * this.pvz);
               if (len < 0.1) {
                  dx = -Math.sin(this.yawRad);
                  dy = 0.0;
                  dz = Math.cos(this.yawRad);
               } else {
                  dx = this.pvx / len;
                  dy = this.pvy / len;
                  dz = this.pvz / len;
               }
            } else if (horizontal > 0.1) {
               dx = this.pvx / horizontal;
               dy = 0.0;
               dz = this.pvz / horizontal;
            } else {
               dx = -Math.sin(this.yawRad);
               dy = 0.0;
               dz = Math.cos(this.yawRad);
            }

            double rx = -dz;
            double ry = 0.0;
            double rz = dx;
            double rl = Math.sqrt(rx * rx + dx * dx);
            if (rl < 1.0E-4) {
               rx = 1.0;
               rz = 0.0;
               rl = 1.0;
            }

            rx /= rl;
            rz /= rl;
            double ux = dy * rz - dz * ry;
            double uy = dz * rx - dx * rz;
            double uz = dx * ry - dy * rx;
            int k = i + 1;
            double back = 0.45 + k * 0.3 * (0.65 + rad * 0.3);
            float ang = t * 7.5F * sp + i * 1.7F;
            float rr = 0.1F + 0.045F * k;
            float c = Mth.cos(ang) * rr;
            float si = Mth.sin(ang) * rr;
            s.tx = cx - dx * back + rx * c + ux * si;
            s.ty = cy - 0.05 - dy * back + ry * c + uy * si;
            s.tz = cz - dz * back + rz * c + uz * si;
            s.kMul = 1.6F;
            break;
         }
         case HALO: {
            float a = t * 0.85F * sp + base;
            float r = 0.34F + 0.025F * n;
            s.tx = this.px + Mth.cos(a) * r;
            s.ty = this.py + this.bodyHeight + 0.3F + Mth.sin(t * 2.4F + base * 2.0F) * 0.035F;
            s.tz = this.pz + Mth.sin(a) * r;
            s.kMul = 0.9F;
         }
      }

      float w = s.wander * (this.mood == Spirits.Mood.HALO ? 0.4F : 1.0F);
      s.tx = s.tx + Mth.sin(t * 1.9F + s.phase * 5.0F) * 0.05F * w;
      s.ty = s.ty + Mth.sin(t * 2.3F + s.phase * 3.0F) * 0.04F * w;
      s.tz = s.tz + Mth.cos(t * 1.7F + s.phase * 4.0F) * 0.05F * w;
   }

   private float chargeRadius() {
      float c = smooth(Mth.clamp(this.charge * 1.15F, 0.0F, 1.0F));
      return this.cfgRadius * (1.0F - c * 0.72F);
   }

   private static void orbit(Spirits.Spirit s, double cx, double cy, double cz, float angle, float r, float tilt, float azimuth) {
      double lx = Mth.cos(angle) * r;
      double lz = Mth.sin(angle) * r;
      double y1 = lz * Mth.sin(tilt);
      double z1 = lz * Mth.cos(tilt);
      float ca = Mth.cos(azimuth);
      float sa = Mth.sin(azimuth);
      s.tx = cx + lx * ca - z1 * sa;
      s.ty = cy + y1;
      s.tz = cz + lx * sa + z1 * ca;
   }

   private float computeLinkRange(int n) {
      return switch (this.mood) {
         case CHARGE -> 2.0F * this.chargeRadius() * Mth.sin((float) Math.PI / n) * 1.25F + 0.05F;
         default -> this.linkRange;
         case HALO -> 2.0F * (0.34F + 0.025F * n) * Mth.sin((float) Math.PI / n) * 1.45F + 0.05F;
         case ORBIT -> this.cfgRadius * 1.1F;
      };
   }

   private void dashImpact(Spirits.Spirit s, int i, int n) {
      double v = Math.max(0.1, s.speed());
      int amount = (int)(48.0F * this.cfgSparkDensity);

      for (int k = 0; k < amount; k++) {
         Spirits.Spark p = this.spark(s.x, s.y, s.z);
         if (p == null) {
            break;
         }

         double[] r = this.randomDirection(0.0);
         p.vx = s.vx / v * 3.5 + r[0] * 3.5;
         p.vy = s.vy / v * 3.5 + r[1] * 3.5 + 1.0;
         p.vz = s.vz / v * 3.5 + r[2] * 3.5;
         p.life = 0.4F + this.random.nextFloat() * 0.45F;
         p.size = 0.05F + this.random.nextFloat() * 0.06F;
         p.gravity = 5.0F;
         p.drag = 2.5F;
         p.star = this.random.nextFloat() < 0.35F;
         p.color = lerpColor(this.spiritColor(i, n), 16777215, this.random.nextFloat() * 0.6F);
      }

      this.spawnRing(s.x, s.y, s.z, 0.35F, 0.0F).vertical = true;
   }

   private void emitEmbers(Spirits.Spirit s, int i, int n, float dt) {
      if (!(s.spawn < 0.5F)) {
         float rate = (4.5F + (float)s.speed() * 2.7F) * this.cfgSparkDensity;
         s.sparkAccumulator += rate * dt;

         while (s.sparkAccumulator >= 1.0F) {
            s.sparkAccumulator--;
            Spirits.Spark p = this.spark(
               s.x + (this.random.nextDouble() - 0.5) * 0.12, s.y + (this.random.nextDouble() - 0.5) * 0.12, s.z + (this.random.nextDouble() - 0.5) * 0.12
            );
            if (p == null) {
               return;
            }

            p.vx = -s.vx * 0.05 + (this.random.nextDouble() - 0.5) * 0.45;
            p.vy = -s.vy * 0.05 + (this.random.nextDouble() - 0.5) * 0.45 + 0.3;
            p.vz = -s.vz * 0.05 + (this.random.nextDouble() - 0.5) * 0.45;
            p.life = 0.55F + this.random.nextFloat() * 0.6F;
            p.size = (0.035F + this.random.nextFloat() * 0.04F) * this.cfgSize;
            p.gravity = -0.35F;
            p.drag = 2.2F;
            p.star = this.random.nextFloat() < 0.18F;
            p.color = lerpColor(this.spiritColor(i, n), 16777215, this.random.nextFloat() * 0.35F);
         }
      }
   }

   private void updateSparks(float dt) {
      Iterator<Spirits.Spark> it = this.sparks.iterator();

      while (it.hasNext()) {
         Spirits.Spark p = it.next();
         p.age += dt;
         if (p.age >= p.life) {
            it.remove();
         } else {
            double damp = Math.exp(-p.drag * dt);
            p.vx *= damp;
            p.vy = p.vy * damp - p.gravity * dt;
            p.vz *= damp;
            p.x = p.x + p.vx * dt;
            p.y = p.y + p.vy * dt;
            p.z = p.z + p.vz * dt;
            p.rot = p.rot + p.spin * dt;
         }
      }
   }

   private void burst(double x, double y, double z, int amount, float sp, int colorA, int colorB, float upBias, boolean stars, float life) {
      amount = (int)(amount * this.cfgSparkDensity);

      for (int i = 0; i < amount; i++) {
         Spirits.Spark p = this.spark(x, y, z);
         if (p == null) {
            return;
         }

         double[] dir = this.randomDirection(upBias);
         double v = sp * (0.35 + this.random.nextDouble() * 0.65);
         p.vx = dir[0] * v;
         p.vy = dir[1] * v;
         p.vz = dir[2] * v;
         p.life = life * (0.6F + this.random.nextFloat() * 0.6F);
         p.size = 0.05F + this.random.nextFloat() * 0.07F;
         p.gravity = 2.5F;
         p.drag = 1.8F;
         p.star = stars && this.random.nextFloat() < 0.45F;
         p.color = lerpColor(colorA, colorB, this.random.nextFloat() * 0.6F);
      }
   }

   private Spirits.Spark spark(double x, double y, double z) {
      if (this.sparks.size() >= 2600) {
         return null;
      } else {
         Spirits.Spark p = new Spirits.Spark();
         p.x = x;
         p.y = y;
         p.z = z;
         p.life = 0.5F;
         p.rot = this.random.nextFloat() * (float) (Math.PI * 2);
         p.spin = (this.random.nextFloat() - 0.5F) * 8.0F;
         this.sparks.add(p);
         return p;
      }
   }

   private Spirits.Ring spawnRing(double x, double y, double z, float power, float delay) {
      while (this.rings.size() >= 12) {
         this.rings.remove(0);
      }

      Spirits.Ring r = new Spirits.Ring();
      r.x = x;
      r.y = y;
      r.z = z;
      r.power = power;
      r.age = -delay;
      this.rings.add(r);
      return r;
   }

   private double[] randomDirection(double upBias) {
      double u = this.random.nextDouble() * (float) (Math.PI * 2);
      double v = this.random.nextDouble() * 2.0 - 1.0;
      double r = Math.sqrt(1.0 - v * v);
      double x = r * Math.cos(u);
      double y = v + upBias;
      double z = r * Math.sin(u);
      double len = Math.sqrt(x * x + y * y + z * z);
      return new double[]{x / len, y / len, z / len};
   }

   private void playSound(SoundEvent sound, float volume, float pitch) {
      if (f_11537.level != null && f_11537.player != null) {
         f_11537.level.playLocalSound(this.px, this.py, this.pz, sound, SoundSource.PLAYERS, volume, pitch, false);
      }
   }

   private int spiritColor(int i, int n) {
      float pos = n <= 1 ? 0.0F : (float)i / n;
      int c = this.paletteColor(pos);
      if (this.novaGlow > 0.001F) {
         c = lerpColor(c, 16766042, this.novaGlow * 0.8F);
      }

      return c;
   }

   private int tailColor(int i, int n) {
      float pos = (n <= 1 ? 0.0F : (float)i / n) + 0.35F;
      int c = this.paletteColor(pos);
      if (this.novaGlow > 0.001F) {
         c = lerpColor(c, 8191899, this.novaGlow * 0.6F);
      }

      return c;
   }

   private int paletteColor(float pos) {
      String m = this.cfgPalette == null ? "" : this.cfgPalette;

      return switch (m) {
         case "Радуга" -> hsv(fract(pos + this.time * 0.12F), 0.62F, 1.0F);
         case "Пламя" -> gradient(PALETTE_FLAME, pingPong(pos + this.time * 0.2F + Mth.sin(this.time * 3.1F + pos * 9.0F) * 0.08F));
         case "Призрак" -> gradient(PALETTE_PHANTOM, fract(pos * 0.7F + this.time * 0.08F));
         case "Бездна" -> gradient(PALETTE_VOID, fract(pos + this.time * 0.1F));
         default -> lerpColor(this.cfgColor1, this.cfgColor2, pingPong(pos + this.time * 0.15F));
      };
   }

   private static int lerpColor(int a, int b, float t) {
      t = Mth.clamp(t, 0.0F, 1.0F);
      int r = (int)((a >> 16 & 0xFF) + ((b >> 16 & 0xFF) - (a >> 16 & 0xFF)) * t);
      int g = (int)((a >> 8 & 0xFF) + ((b >> 8 & 0xFF) - (a >> 8 & 0xFF)) * t);
      int bl = (int)((a & 0xFF) + ((b & 0xFF) - (a & 0xFF)) * t);
      return r << 16 | g << 8 | bl;
   }

   private static int gradient(int[] stops, float t) {
      t = Mth.clamp(t, 0.0F, 1.0F) * (stops.length - 1);
      int i = Math.min((int)t, stops.length - 2);
      return lerpColor(stops[i], stops[i + 1], t - i);
   }

   private static int hsv(float h, float s, float v) {
      float c = v * s;
      float hp = h * 6.0F;
      float x = c * (1.0F - Math.abs(hp % 2.0F - 1.0F));
      float r;
      float g;
      float b;
      if (hp < 1.0F) {
         r = c;
         g = x;
         b = 0.0F;
      } else if (hp < 2.0F) {
         r = x;
         g = c;
         b = 0.0F;
      } else if (hp < 3.0F) {
         r = 0.0F;
         g = c;
         b = x;
      } else if (hp < 4.0F) {
         r = 0.0F;
         g = x;
         b = c;
      } else if (hp < 5.0F) {
         r = x;
         g = 0.0F;
         b = c;
      } else {
         r = c;
         g = 0.0F;
         b = x;
      }

      float m = v - c;
      return (int)((r + m) * 255.0F) << 16 | (int)((g + m) * 255.0F) << 8 | (int)((b + m) * 255.0F);
   }

   private void draw(Camera camera) {
      if (camera != null) {
         Vec3 cam = camera.position();
         this.camX = cam.x;
         this.camY = cam.y;
         this.camZ = cam.z;
         Vector3f right = new Vector3f(1.0F, 0.0F, 0.0F).rotate(camera.rotation());
         Vector3f up = new Vector3f(0.0F, 1.0F, 0.0F).rotate(camera.rotation());
         this.rightX = right.x;
         this.rightY = right.y;
         this.rightZ = right.z;
         this.upX = up.x;
         this.upY = up.y;
         this.upZ = up.z;
         
         float bright = this.cfgBrightness;
         BufferBuilder buf = this.begin();
         this.drawGroundGlow(buf, bright);
         this.flush(buf, viewGlow);
         buf = this.begin();
         this.drawGroundRings(buf, bright);
         this.drawHaloRings(buf, bright);
         this.flush(buf, viewRing);
         buf = this.begin();
         this.drawTrails(buf, bright);
         this.drawLinks(buf, bright);
         this.drawBodies(buf, bright);
         this.drawMotes(buf, bright, false);
         this.drawSparks(buf, bright, false);
         this.flush(buf, viewBloom);
         buf = this.begin();
         this.drawFlares(buf, bright);
         this.drawMotes(buf, bright, true);
         this.drawSparks(buf, bright, true);
         this.flush(buf, viewSparkle);
      }
   }

   private void drawGroundGlow(BufferBuilder buf, float bright) {
      int n = Math.max(1, this.spirits.size());
      float gx = (float)(this.px - this.camX);
      float gy = (float)(this.py + 0.02 - this.camY);
      float gz = (float)(this.pz - this.camZ);
      if (this.charge > 0.01F) {
         float c = smooth(this.charge);
         this.flat(buf, gx, gy, gz, this.chargeRadius() * 0.9F + 0.15F, 0.0F, this.spiritColor(0, n), c * 0.22F * bright);
         this.flat(buf, gx, gy + 0.002F, gz, 0.22F + c * 0.18F, 0.0F, lerpColor(this.spiritColor(0, n), 16777215, 0.6F), c * c * 0.35F * bright);
      }

      if (this.pillar > 0.01F) {
         this.flat(buf, gx, gy, gz, 0.4F + (1.0F - this.pillar) * 1.2F, 0.0F, this.spiritColor(0, n), this.pillar * this.pillar * 0.3F * bright);
      }
   }

   private void drawGroundRings(BufferBuilder buf, float bright) {
      int n = Math.max(1, this.spirits.size());
      float gx = (float)(this.px - this.camX);
      float gy = (float)(this.py + 0.025 - this.camY);
      float gz = (float)(this.pz - this.camZ);
      if (this.charge > 0.01F) {
         float c = smooth(this.charge);
         float r = this.chargeRadius() + 0.14F;
         float lock = this.charge >= 1.0F ? 0.25F + 0.1F * Mth.sin(this.time * 6.0F) : 0.0F;
         this.flat(buf, gx, gy + 0.004F, gz, r, 0.0F, lerpColor(this.spiritColor(0, n), 16777215, 0.25F), (0.25F + c * 0.45F + lock) * bright);
         this.flat(buf, gx, gy + 0.006F, gz, r + 0.9F * (1.0F - c) + 0.12F, 0.0F, this.spiritColor(0, n), c * 0.18F * bright);
      }

      for (Spirits.Ring r : this.rings) {
         if (!(r.age < 0.0F)) {
            float t = r.age / 1.25F;
            float x = (float)(r.x - this.camX);
            float y = (float)(r.y + 0.01 - this.camY);
            float z = (float)(r.z - this.camZ);
            float sz = (0.4F + easeOut(t) * 4.5F) * r.power;
            float a = (1.0F - t) * (1.0F - t) * Math.min(1.0F, r.power) * 0.75F * bright;
            if (r.vertical) {
               this.billboard(buf, x, y, z, sz * 1.4F, 0.0F, lerpColor(this.spiritColor(0, n), 16777215, 0.3F), a * 0.8F);
            } else {
               this.flat(buf, x, y, z, sz, 0.0F, lerpColor(this.spiritColor(0, n), 16777215, 0.3F), a);
            }
         }
      }
   }

   private void drawPillar(BufferBuilder buf, float bright) {
      if (!(this.pillar <= 0.01F)) {
         int n = Math.max(1, this.spirits.size());
         float k = this.pillar * this.pillar;
         float h = (1.5F + this.pillarPower * 2.5F) * (0.4F + 0.6F * easeOut(1.0F - this.pillar));
         float gx = (float)(this.px - this.camX);
         float gy = (float)(this.py - this.camY);
         float gz = (float)(this.pz - this.camZ);
         int col = this.spiritColor(0, n);
         this.line(buf, gx, gy, gz, gx, gy + h, gz, 0.35F * k + 0.05F, col, col, 0.25F * k * bright);
         this.line(buf, gx, gy, gz, gx, gy + h * 0.8F, gz, 0.06F * k + 0.01F, 16777215, lerpColor(col, 16777215, 0.5F), 0.7F * k * bright);
      }
   }

   private void drawHaloRings(BufferBuilder buf, float bright) {
      int n = this.spirits.size();

      for (int i = 0; i < n; i++) {
         Spirits.Spirit s = this.spirits.get(i);
         if (!(s.spawnDelay > 0.0F) && !(s.spawn <= 0.01F)) {
            float x = (float)(s.x - this.camX);
            float y = (float)(s.y - this.camY);
            float z = (float)(s.z - this.camZ);
            float fade = nearFade(x, y, z);
            if (!(fade <= 0.01F)) {
               float scale = this.cfgSize * s.sizeMul * popScale(s.spawn);
               float breath = 0.85F + 0.15F * Mth.sin(this.time * 3.0F + s.phase * 2.0F);
               float a = bright * fade * s.spawn;
               int col = this.spiritColor(i, n);
               this.billboard(buf, x, y, z, 0.62F * scale * breath * (1.0F + s.flash * 1.2F), s.flareRot * 0.5F, col, 0.45F * a + s.flash * 0.5F * a);
               if (s.flash > 0.02F) {
                  this.billboard(buf, x, y, z, (0.6F + (1.0F - s.flash) * 1.6F) * scale, -s.flareRot, lerpColor(col, 16777215, 0.5F), s.flash * 0.9F * a);
               }
            }
         }
      }
   }

   private void drawTrails(BufferBuilder buf, float bright) {
      float maxAge = this.cfgTrailLength;
      if (!(maxAge <= 0.01F)) {
         float width = 0.15F * this.cfgTrailWidth * this.cfgSize;
         int n = this.spirits.size();

         for (int i = 0; i < n; i++) {
            Spirits.Spirit s = this.spirits.get(i);
            if (!(s.spawnDelay > 0.0F) && !(s.spawn <= 0.01F)) {
               int pts = this.collectRibbon(s, maxAge);
               if (pts >= 2) {
                  int head = this.spiritColor(i, n);
                  int tail = this.tailColor(i, n);
                  float w = width * s.sizeMul * s.spawn * (1.0F + s.flash * 0.8F);
                  this.ribbon(buf, pts, w * 2.4F, head, tail, 0.22F * bright);
                  this.ribbon(buf, pts, w, head, tail, 0.6F * bright);
                  this.ribbon(buf, pts, w * 0.35F, lerpColor(head, 16777215, 0.75F), lerpColor(tail, 16777215, 0.35F), bright);
               }
            }
         }
      }
   }

   private int collectRibbon(Spirits.Spirit s, float maxAge) {
      int c = 0;
      this.ptX[0] = (float)(s.x - this.camX);
      this.ptY[0] = (float)(s.y - this.camY);
      this.ptZ[0] = (float)(s.z - this.camZ);
      this.ptT[0] = 0.0F;
      c++;
      Spirits.Trail trail = s.trail;

      for (int k = 0; k < trail.size() && c < 170; k++) {
         float x = (float)(trail.x(k) - this.camX);
         float y = (float)(trail.y(k) - this.camY);
         float z = (float)(trail.z(k) - this.camZ);
         float dx = x - this.ptX[c - 1];
         float dy = y - this.ptY[c - 1];
         float dz = z - this.ptZ[c - 1];
         if (!(dx * dx + dy * dy + dz * dz < 1.0E-4F)) {
            float t = Mth.clamp(trail.age(k, this.time) / maxAge, 0.0F, 1.0F);
            this.ptX[c] = x;
            this.ptY[c] = y;
            this.ptZ[c] = z;
            this.ptT[c] = t;
            c++;
            if (t >= 1.0F) {
               break;
            }
         }
      }

      return c;
   }

   private void ribbon(BufferBuilder buf, int pts, float width, int headColor, int tailColor, float alpha) {
      float lastX = 0.0F;
      float lastY = 1.0F;
      float lastZ = 0.0F;

      for (int k = 0; k < pts; k++) {
         int a = Math.max(0, k - 1);
         int b = Math.min(pts - 1, k + 1);
         float tx = this.ptX[a] - this.ptX[b];
         float ty = this.ptY[a] - this.ptY[b];
         float tz = this.ptZ[a] - this.ptZ[b];
         float cx = ty * this.ptZ[k] - tz * this.ptY[k];
         float cy = tz * this.ptX[k] - tx * this.ptZ[k];
         float cz = tx * this.ptY[k] - ty * this.ptX[k];
         float len = Mth.sqrt(cx * cx + cy * cy + cz * cz);
         if (len > 1.0E-6F) {
            lastX = cx / len;
            lastY = cy / len;
            lastZ = cz / len;
         }

         float w = width * (float)Math.pow(1.0F - this.ptT[k], 0.7F);
         this.sideX[k] = lastX * w;
         this.sideY[k] = lastY * w;
         this.sideZ[k] = lastZ * w;
      }

      for (int k = 0; k < pts - 1; k++) {
         float t0 = this.ptT[k];
         float t1 = this.ptT[k + 1];
         int c0 = lerpColor(headColor, tailColor, t0);
         int c1 = lerpColor(headColor, tailColor, t1);
         float a0 = alpha * (float)Math.pow(1.0F - t0, 1.4F) * nearFade(this.ptX[k], this.ptY[k], this.ptZ[k]);
         float a1 = alpha * (float)Math.pow(1.0F - t1, 1.4F) * nearFade(this.ptX[k + 1], this.ptY[k + 1], this.ptZ[k + 1]);
         if (!(a0 <= 0.004F) || !(a1 <= 0.004F)) {
            this.vertex(buf, this.ptX[k] - this.sideX[k], this.ptY[k] - this.sideY[k], this.ptZ[k] - this.sideZ[k], 0.0F, 0.5F, c0, a0);
            this.vertex(buf, this.ptX[k] + this.sideX[k], this.ptY[k] + this.sideY[k], this.ptZ[k] + this.sideZ[k], 1.0F, 0.5F, c0, a0);
            this.vertex(buf, this.ptX[k + 1] + this.sideX[k + 1], this.ptY[k + 1] + this.sideY[k + 1], this.ptZ[k + 1] + this.sideZ[k + 1], 1.0F, 0.5F, c1, a1);
            this.vertex(buf, this.ptX[k + 1] - this.sideX[k + 1], this.ptY[k + 1] - this.sideY[k + 1], this.ptZ[k + 1] - this.sideZ[k + 1], 0.0F, 0.5F, c1, a1);
         }
      }
   }

   private void drawLinks(BufferBuilder buf, float bright) {
      if (!(this.linkAlpha <= 0.01F) && !(this.linkRange <= 0.01F)) {
         int n = this.spirits.size();

         for (int i = 0; i < n; i++) {
            Spirits.Spirit a = this.spirits.get(i);
            if (!(a.spawn < 0.5F)) {
               for (int j = i + 1; j < n; j++) {
                  Spirits.Spirit b = this.spirits.get(j);
                  if (!(b.spawn < 0.5F)) {
                     double dx = b.x - a.x;
                     double dy = b.y - a.y;
                     double dz = b.z - a.z;
                     float d = (float)Math.sqrt(dx * dx + dy * dy + dz * dz);
                     if (!(d > this.linkRange) && !(d < 0.01F)) {
                        float strength = Mth.sqrt(1.0F - d / this.linkRange) * this.linkAlpha * Math.min(a.spawn, b.spawn);
                        float alpha = strength * 0.6F * bright;
                        int ca = this.spiritColor(i, n);
                        int cb = this.spiritColor(j, n);
                        float ax = (float)(a.x - this.camX);
                        float ay = (float)(a.y - this.camY);
                        float az = (float)(a.z - this.camZ);
                        float bx = (float)(b.x - this.camX);
                        float by = (float)(b.y - this.camY);
                        float bz = (float)(b.z - this.camZ);
                        this.line(buf, ax, ay, az, bx, by, bz, 0.07F, ca, cb, alpha * 0.35F);
                        this.line(buf, ax, ay, az, bx, by, bz, 0.026F, lerpColor(ca, 16777215, 0.3F), lerpColor(cb, 16777215, 0.3F), alpha);

                        for (int q = 0; q < 2; q++) {
                           float f = fract(this.time * (0.7F + q * 0.35F) + (i * 7 + j * 13) * 0.137F + q * 0.5F);
                           float fx = ax + (bx - ax) * f;
                           float fy = ay + (by - ay) * f;
                           float fz = az + (bz - az) * f;
                           float pulse = Mth.sin(f * (float) Math.PI);
                           this.billboard(buf, fx, fy, fz, 0.16F, 0.0F, lerpColor(lerpColor(ca, cb, f), 16777215, 0.5F), alpha * 1.8F * pulse);
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private void line(BufferBuilder buf, float ax, float ay, float az, float bx, float by, float bz, float width, int ca, int cb, float alpha) {
      float tx = bx - ax;
      float ty = by - ay;
      float tz = bz - az;
      float mx = (ax + bx) * 0.5F;
      float my = (ay + by) * 0.5F;
      float mz = (az + bz) * 0.5F;
      float sx = ty * mz - tz * my;
      float sy = tz * mx - tx * mz;
      float sz = tx * my - ty * mx;
      float len = Mth.sqrt(sx * sx + sy * sy + sz * sz);
      if (!(len < 1.0E-6F)) {
         sx = sx / len * width;
         sy = sy / len * width;
         sz = sz / len * width;
         float fa = alpha * nearFade(ax, ay, az);
         float fb = alpha * nearFade(bx, by, bz);
         this.vertex(buf, ax - sx, ay - sy, az - sz, 0.0F, 0.5F, ca, fa);
         this.vertex(buf, ax + sx, ay + sy, az + sz, 1.0F, 0.5F, ca, fa);
         this.vertex(buf, bx + sx, by + sy, bz + sz, 1.0F, 0.5F, cb, fb);
         this.vertex(buf, bx - sx, by - sy, bz - sz, 0.0F, 0.5F, cb, fb);
      }
   }

   private void drawBodies(BufferBuilder buf, float bright) {
      int n = this.spirits.size();
      float chargeBoost = 1.0F - this.charge * 0.15F;

      for (int i = 0; i < n; i++) {
         Spirits.Spirit s = this.spirits.get(i);
         if (!(s.spawnDelay > 0.0F) && !(s.spawn <= 0.01F)) {
            float x = (float)(s.x - this.camX);
            float y = (float)(s.y - this.camY);
            float z = (float)(s.z - this.camZ);
            float fade = nearFade(x, y, z);
            if (!(fade <= 0.01F)) {
               int col = this.spiritColor(i, n);
               int tail = this.tailColor(i, n);
               float flicker = 0.88F + 0.12F * Mth.sin(this.time * 13.0F + s.phase * 7.0F) * Mth.sin(this.time * 7.3F + s.phase);
               float scale = this.cfgSize * s.sizeMul * popScale(s.spawn) * chargeBoost;
               float a = bright * fade * Math.min(1.0F, s.spawn * 1.5F) * (1.0F + this.charge * 0.15F);
               this.billboard(buf, x, y, z, 2.8F * scale * (1.0F + s.flash * 0.6F), 0.0F, lerpColor(col, tail, 0.4F), 0.08F * a);
               this.billboard(buf, x, y, z, 1.5F * scale, 0.0F, col, 0.18F * a);
               this.billboard(buf, x, y, z, 0.75F * scale * (1.0F + s.flash * 1.1F) * flicker, 0.0F, col, 0.65F * a);
               this.billboard(buf, x, y, z, 0.34F * scale * (1.0F + s.flash * 0.6F), 0.0F, lerpColor(col, 16777215, 0.55F), Math.min(1.0F, 0.9F * a));
               this.billboard(buf, x, y, z, 0.16F * scale * (1.0F + s.flash * 0.5F), 0.0F, 16777215, Math.min(1.0F, a));
            }
         }
      }
   }

   private void drawMotes(BufferBuilder buf, float bright, boolean stars) {
      int n = this.spirits.size();

      for (int i = 0; i < n; i++) {
         Spirits.Spirit s = this.spirits.get(i);
         if (!(s.spawnDelay > 0.0F) && !(s.spawn < 0.3F)) {
            float scale = this.cfgSize * s.sizeMul * popScale(s.spawn);
            int col = lerpColor(this.tailColor(i, n), 16777215, 0.3F);

            for (int m = 0; m < 3; m++) {
               float ang = this.time * (3.2F + m * 1.1F) * s.flareSpin + s.phase + m * (float) (Math.PI * 2) / 3.0F;
               float r = (0.2F + m * 0.07F) * scale;
               float tilt = s.tilt + m * 1.1F;
               float lz = Mth.sin(ang) * r;
               float ox = Mth.cos(ang) * r;
               float oy = lz * Mth.sin(tilt);
               float oz = lz * Mth.cos(tilt);
               float x = (float)(s.x - this.camX) + ox;
               float y = (float)(s.y - this.camY) + oy;
               float z = (float)(s.z - this.camZ) + oz;
               float fade = nearFade(x, y, z);
               float a = bright * fade * s.spawn * (0.6F + 0.4F * Mth.sin(this.time * 6.0F + m + s.phase));
               if (stars) {
                  this.billboard(buf, x, y, z, 0.12F * scale, ang, col, 0.8F * a);
               } else {
                  this.billboard(buf, x, y, z, 0.16F * scale, 0.0F, col, 0.55F * a);
               }
            }
         }
      }
   }

   private void drawFlares(BufferBuilder buf, float bright) {
      int n = this.spirits.size();

      for (int i = 0; i < n; i++) {
         Spirits.Spirit s = this.spirits.get(i);
         if (!(s.spawnDelay > 0.0F) && !(s.spawn <= 0.01F)) {
            float x = (float)(s.x - this.camX);
            float y = (float)(s.y - this.camY);
            float z = (float)(s.z - this.camZ);
            float fade = nearFade(x, y, z);
            if (!(fade <= 0.01F)) {
               int col = lerpColor(this.spiritColor(i, n), 16777215, 0.5F);
               float scale = this.cfgSize * s.sizeMul * popScale(s.spawn) * (1.0F - this.charge * 0.2F);
               float twinkle = 0.6F + 0.4F * Mth.sin(this.time * 5.0F + s.phase * 3.0F);
               float a = bright * fade * s.spawn;
               this.billboard(buf, x, y, z, 0.8F * scale * (1.0F + s.flash * 1.6F), s.flareRot, col, 0.7F * a * twinkle + s.flash * 0.6F * a);
               this.billboard(buf, x, y, z, 0.5F * scale * (1.0F + s.flash), -s.flareRot * 1.6F + 0.785F, col, 0.45F * a);
               this.billboard(buf, x, y, z, 1.3F * scale * (0.8F + 0.2F * twinkle), 0.0F, lerpColor(col, 16777215, 0.3F), 0.18F * a);
               this.stretched(buf, x, y, z, 2.2F * scale * (1.0F + s.flash), 0.09F * scale, this.spiritColor(i, n), (0.35F + s.flash * 0.5F) * a * twinkle);
            }
         }
      }
   }

   private void drawSparks(BufferBuilder buf, float bright, boolean stars) {
      for (Spirits.Spark p : this.sparks) {
         if (p.star == stars) {
            float t = p.age / p.life;
            float a = (t < 0.1F ? t / 0.1F : (float)Math.pow(1.0F - t, 1.3F)) * bright;
            if (!(a <= 0.01F)) {
               float x = (float)(p.x - this.camX);
               float y = (float)(p.y - this.camY);
               float z = (float)(p.z - this.camZ);
               a *= nearFade(x, y, z);
               float sz = p.size * (stars ? 3.6F : 2.4F) * (0.6F + 0.4F * (1.0F - t));
               this.billboard(buf, x, y, z, sz, stars ? p.rot : 0.0F, p.color, a * (stars ? 1.0F : 0.9F));
               if (!stars) {
                  this.billboard(buf, x, y, z, sz * 0.4F, 0.0F, lerpColor(p.color, 16777215, 0.6F), a * 0.8F);
               }
            }
         }
      }
   }

   private void billboard(BufferBuilder buf, float x, float y, float z, float sz, float roll, int color, float alpha) {
      if (!(alpha <= 0.004F) && !(sz <= 0.001F)) {
         float half = sz * 0.5F;
         float rx;
         float ry;
         float rz;
         float ux;
         float uy;
         float uz;
         if (roll != 0.0F) {
            float c = Mth.cos(roll);
            float s = Mth.sin(roll);
            rx = (this.rightX * c + this.upX * s) * half;
            ry = (this.rightY * c + this.upY * s) * half;
            rz = (this.rightZ * c + this.upZ * s) * half;
            ux = (-this.rightX * s + this.upX * c) * half;
            uy = (-this.rightY * s + this.upY * c) * half;
            uz = (-this.rightZ * s + this.upZ * c) * half;
         } else {
            rx = this.rightX * half;
            ry = this.rightY * half;
            rz = this.rightZ * half;
            ux = this.upX * half;
            uy = this.upY * half;
            uz = this.upZ * half;
         }

         this.vertex(buf, x - rx - ux, y - ry - uy, z - rz - uz, 0.0F, 1.0F, color, alpha);
         this.vertex(buf, x - rx + ux, y - ry + uy, z - rz + uz, 0.0F, 0.0F, color, alpha);
         this.vertex(buf, x + rx + ux, y + ry + uy, z + rz + uz, 1.0F, 0.0F, color, alpha);
         this.vertex(buf, x + rx - ux, y + ry - uy, z + rz - uz, 1.0F, 1.0F, color, alpha);
      }
   }

   private void stretched(BufferBuilder buf, float x, float y, float z, float w, float h, int color, float alpha) {
      if (!(alpha <= 0.004F)) {
         float rx = this.rightX * w * 0.5F;
         float ry = this.rightY * w * 0.5F;
         float rz = this.rightZ * w * 0.5F;
         float ux = this.upX * h * 0.5F;
         float uy = this.upY * h * 0.5F;
         float uz = this.upZ * h * 0.5F;
         this.vertex(buf, x - rx - ux, y - ry - uy, z - rz - uz, 0.0F, 1.0F, color, alpha);
         this.vertex(buf, x - rx + ux, y - ry + uy, z - rz + uz, 0.0F, 0.0F, color, alpha);
         this.vertex(buf, x + rx + ux, y + ry + uy, z + rz + uz, 1.0F, 0.0F, color, alpha);
         this.vertex(buf, x + rx - ux, y + ry - uy, z + rz - uz, 1.0F, 1.0F, color, alpha);
      }
   }

   private void flat(BufferBuilder buf, float x, float y, float z, float sz, float rotation, int color, float alpha) {
      if (!(alpha <= 0.004F) && !(sz <= 0.001F)) {
         float c = Mth.cos(rotation) * sz;
         float s = Mth.sin(rotation) * sz;
         this.vertex(buf, x - c + s, y, z - s - c, 0.0F, 0.0F, color, alpha);
         this.vertex(buf, x - c - s, y, z - s + c, 0.0F, 1.0F, color, alpha);
         this.vertex(buf, x + c - s, y, z + s + c, 1.0F, 1.0F, color, alpha);
         this.vertex(buf, x + c + s, y, z + s - c, 1.0F, 0.0F, color, alpha);
      }
   }

   private void vertex(BufferBuilder buf, float x, float y, float z, float u, float v, int color, float alpha) {
      int a = Mth.clamp((int)(alpha * 255.0F), 0, 255);
      buf.addVertex(this.renderMatrix, x, y, z).setUv(u, v).setColor(color >> 16 & 0xFF, color >> 8 & 0xFF, color & 0xFF, a);
   }

   private static float nearFade(float x, float y, float z) {
      float d = Mth.sqrt(x * x + y * y + z * z);
      float t = Mth.clamp((d - 0.3F) / 0.8F, 0.0F, 1.0F);
      return t * t * (3.0F - 2.0F * t);
   }

   private static float popScale(float spawn) {
      float t = Mth.clamp(spawn, 0.0F, 1.0F);
      float c = 2.382212F;
      return 1.0F + (c + 1.0F) * (float)Math.pow(t - 1.0F, 3.0) + c * (float)Math.pow(t - 1.0F, 2.0);
   }

   private BufferBuilder begin() {
      return AmbienceSession3.m_4161().m_4162(PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
   }

   private void flush(BufferBuilder buffer, GpuTextureView texture) {
      MeshData built = buffer.build();
      if (built == null) return;
      try (built) {
         if (texture == null || built.drawState().indexCount() == 0) return;
         int count = built.drawState().indexCount();
         AutoStorageIndexBuffer indices = RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS);
         try (VisualUpload vertices = VisualUpload.upload(() -> "Spirits", 32, built.vertexBuffer())) {
            RenderTarget target = f_11537.gameRenderer.mainRenderTarget();
            try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "Spirits", target.getColorTextureView(), Optional.empty(), target.getDepthTextureView(), OptionalDouble.empty())) {
               RenderSystem.bindDefaultUniforms(pass);
               pass.setPipeline(pipeline);
               pass.setVertexBuffer(0, vertices.slice());
               pass.setIndexBuffer(indices.getBuffer(count), indices.type());
               pass.bindTexture("Sampler0", texture, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
               pass.drawIndexed(count, 1, 0, 0, 0);
            }
         }
      }
   }

   private boolean ensureResources() {
      {
         try {
            if (pipeline == null) {
               pipeline = AmbienceComponent.m_2718(AmbienceComponent.f_7671)
                  .m_2726("dimasik/spirits").m_2734(Identifier.fromNamespaceAndPath("dimasik", "core/spirits"))
                  .m_2740(Identifier.fromNamespaceAndPath("dimasik", "core/spirits"))
                  .m_2741("Sampler0").m_2719(CompareOp.GREATER_THAN_OR_EQUAL)
                  .m_2737(false).m_2725(false).m_2732(BlendFunction.ADDITIVE)
                  .m_2739(DefaultVertexFormat.POSITION_TEX_COLOR, PrimitiveTopology.QUADS).m_2722();
            }

            if (viewBloom == null) {
               viewBloom = this.register(TEX_BLOOM, 128, (x, y, r) -> {
                  float g = (float)((Math.exp(-r * r * 5.0) - Math.exp(-5.0)) / (1.0 - Math.exp(-5.0)));
                  return Math.max(0.0F, g);
               });
               viewGlow = this.register(TEX_GLOW, 128, (x, y, r) -> {
                  float g = 1.0F - r;
                  return g <= 0.0F ? 0.0F : (float)Math.pow(g, 2.2);
               });
               viewSparkle = this.register(
                  TEX_SPARKLE,
                  128,
                  (x, y, r) -> {
                     float beamX = (float)(Math.exp(-y * y * 600.0) * Math.pow(Math.max(0.0F, 1.0F - Math.abs(x)), 2.0));
                     float beamY = (float)(Math.exp(-x * x * 600.0) * Math.pow(Math.max(0.0F, 1.0F - Math.abs(y)), 2.0));
                     float d1 = (x + y) * 0.7071F;
                     float d2 = (x - y) * 0.7071F;
                     float diag = (float)(
                           Math.exp(-d1 * d1 * 900.0) * Math.pow(Math.max(0.0F, 1.0F - Math.abs(d2) * 1.6F), 3.0)
                              + Math.exp(-d2 * d2 * 900.0) * Math.pow(Math.max(0.0F, 1.0F - Math.abs(d1) * 1.6F), 3.0)
                        )
                        * 0.45F;
                     float core = (float)Math.exp(-r * r * 40.0);
                     float halo = (float)Math.exp(-r * r * 8.0) * 0.3F;
                     return Math.min(1.0F, beamX + beamY + diag + core + halo) * (r < 1.0F ? 1.0F : 0.0F);
                  }
               );
               viewRing = this.register(TEX_RING, 128, (x, y, r) -> {
                  float d = (r - 0.9F) / 0.018F;
                  float line = (float)Math.exp(-d * d);
                  float g = (r - 0.9F) / 0.07F;
                  float glow = (float)Math.exp(-g * g) * 0.35F;
                  float inside = r < 0.9F ? (float)Math.pow(r / 0.9F, 6.0) * 0.12F : 0.0F;
                  return Math.min(1.0F, line + glow + inside);
               });
            }
         } catch (Exception var2) {
            return false;
         }

         return pipeline != null;
      }
   }

   private GpuTextureView register(Identifier id, int sz, Spirits.AlphaShape shape) {
      NativeImage image = new NativeImage(sz, sz, false);

      for (int iy = 0; iy < sz; iy++) {
         for (int ix = 0; ix < sz; ix++) {
            float x = (ix + 0.5F) / sz * 2.0F - 1.0F;
            float y = (iy + 0.5F) / sz * 2.0F - 1.0F;
            float r = Mth.sqrt(x * x + y * y);
            int a = Mth.clamp((int)(shape.alpha(x, y, r) * 255.0F), 0, 255);
            image.setPixel(ix, iy, a << 24 | 16777215);
         }
      }

      DynamicTexture texture = new DynamicTexture(id::toString, image);
      texture.upload();
      f_11537.getTextureManager().register(id, texture);
      return texture.getTextureView();
   }

   private static float smoothstep(float edge0, float edge1, float x) {
      float t = Mth.clamp((x - edge0) / (edge1 - edge0), 0.0F, 1.0F);
      return t * t * (3.0F - 2.0F * t);
   }

   private static float fract(float x) {
      return x - Mth.floor(x);
   }

   private static float pingPong(float x) {
      x = fract(x);
      return x < 0.5F ? x * 2.0F : 2.0F - x * 2.0F;
   }

   private static float approach(float value, float target, float step) {
      return value < target ? Math.min(target, value + step) : Math.max(target, value - step);
   }

   private static float smooth(float x) {
      return x * x * (3.0F - 2.0F * x);
   }

   private static float easeOut(float t) {
      float r = 1.0F - t;
      return 1.0F - r * r * r;
   }

   private static double sq(double x, double y, double z) {
      return x * x + y * y + z * z;
   }

   private interface AlphaShape {
      float alpha(float var1, float var2, float var3);
   }

   private static enum Mood {
      NOVA,
      CHARGE,
      HUNT,
      STREAM,
      HALO,
      ORBIT;
   }

   private static final class Ring {
      double x;
      double y;
      double z;
      float age;
      float power;
      boolean vertical;
   }

   private static final class Spark {
      double x;
      double y;
      double z;
      double vx;
      double vy;
      double vz;
      float age;
      float life;
      float size;
      float gravity;
      float drag;
      float rot;
      float spin;
      int color;
      boolean star;
   }

   private static final class Spirit {
      final float phase;
      final float tilt;
      final float azimuth;
      final float radiusMul;
      final float speedMul;
      final float flareSpin;
      final float wander;
      final float sizeMul;
      double x;
      double y;
      double z;
      double vx;
      double vy;
      double vz;
      double tx;
      double ty;
      double tz;
      double tvx;
      double tvy;
      double tvz;
      float kMul = 1.0F;
      float spawn;
      float spawnDelay;
      float flash;
      float dashTime;
      double dashX;
      double dashY;
      double dashZ;
      boolean dashHit;
      float stun;
      float recover = 1.0F;
      float flareRot;
      float sparkAccumulator;
      final Spirits.Trail trail = new Spirits.Trail();

      Spirit(Random random) {
         this.phase = random.nextFloat() * (float) (Math.PI * 2);
         this.tilt = 0.25F + random.nextFloat() * 0.55F;
         this.azimuth = random.nextFloat() * (float) (Math.PI * 2);
         this.radiusMul = 0.85F + random.nextFloat() * 0.3F;
         this.speedMul = 0.8F + random.nextFloat() * 0.45F;
         this.flareSpin = (random.nextBoolean() ? 1.0F : -1.0F) * (0.6F + random.nextFloat() * 1.4F);
         this.wander = 0.6F + random.nextFloat() * 0.8F;
         this.sizeMul = 0.85F + random.nextFloat() * 0.3F;
         this.flareRot = random.nextFloat() * (float) (Math.PI * 2);
      }

      double speed() {
         return Math.sqrt(this.vx * this.vx + this.vy * this.vy + this.vz * this.vz);
      }
   }

   private static final class Trail {
      private static final int CAPACITY = 200;
      private static final double MIN_SPACING_SQ = 6.250000000000001E-4;
      private final double[] xs = new double[200];
      private final double[] ys = new double[200];
      private final double[] zs = new double[200];
      private final float[] times = new float[200];
      private int head = -1;
      private int size;

      void clear() {
         this.head = -1;
         this.size = 0;
      }

      void push(double x, double y, double z, float time) {
         if (this.size > 0) {
            double dx = x - this.xs[this.head];
            double dy = y - this.ys[this.head];
            double dz = z - this.zs[this.head];
            if (dx * dx + dy * dy + dz * dz < 6.250000000000001E-4) {
               return;
            }
         }

         this.head = (this.head + 1) % 200;
         this.xs[this.head] = x;
         this.ys[this.head] = y;
         this.zs[this.head] = z;
         this.times[this.head] = time;
         if (this.size < 200) {
            this.size++;
         }
      }

      void trim(float now, float maxAge) {
         while (this.size > 0 && now - this.times[this.index(this.size - 1)] > maxAge) {
            this.size--;
         }
      }

      int size() {
         return this.size;
      }

      double x(int i) {
         return this.xs[this.index(i)];
      }

      double y(int i) {
         return this.ys[this.index(i)];
      }

      double z(int i) {
         return this.zs[this.index(i)];
      }

      float age(int i, float now) {
         return now - this.times[this.index(i)];
      }

      private int index(int i) {
         return Math.floorMod(this.head - i, 200);
      }
   }
}
