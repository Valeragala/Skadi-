package dev.dimasik.client.system.bot.view;

import dev.dimasik.client.system.bot.client.BotClient;
import dev.dimasik.client.system.bot.gui.BotControlScreen;
import dev.dimasik.client.system.bot.modules.BotFullBright;
import dev.dimasik.client.system.bot.net.BotAttach;
import dev.dimasik.client.system.bot.net.BotPlayHandler;
import dev.dimasik.client.system.bot.world.BotPlayer;
import dev.dimasik.client.system.bot.world.BotWorld;
import dev.dimasik.client.system.bot.world.BotWorld_RenderListener;
import dev.dimasik.client.system.bot.BotLog;
import com.mojang.blaze3d.ProjectionType;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.systems.RenderSystem.AutoStorageIndexBuffer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.IndexType;
import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTextureView;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.DynamicUniforms;
import net.minecraft.client.renderer.ProjectionMatrixBuffer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.ItemFrameRenderState;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.client.renderer.fog.FogRenderer.FogMode;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.FrustumIntersection;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.joml.Vector4f;

public final class BotWorldView implements BotWorld_RenderListener {
   private FogRenderer previewFog;
   private final DynamicUniforms terrainUniforms = new DynamicUniforms();
   private final ProjectionMatrixBuffer handProjectionBuffer = new ProjectionMatrixBuffer("Bot preview hand projection");
   public int perspective = 0;
   public static final int RENDER_DISTANCE_CHUNKS = 4;
   public static final int VERTICAL_SECTION_RADIUS = 16;
   public static final int MAX_BUILDS_PER_FRAME = 4;
   public static final int MAX_PENDING_BUILDS = 4;
   public static final double ENTITY_RENDER_DISTANCE_SQ = 9216.0;
   public static final double BLOCK_ENTITY_RENDER_DISTANCE_SQ = 2304.0;
   public static final float FOV_DEGREES = 100.0F;
   public static final float HAND_FOV_DEGREES = 70.0F;
   public final BotClient client;
   public final Map<Long, BotWorldSection> sections = new HashMap<>();
   public final Set<Long> dirty = ConcurrentHashMap.newKeySet();
   public final Queue<BotMeshResult> uploads = new ConcurrentLinkedQueue<>();
   public final AtomicInteger pendingBuilds = new AtomicInteger();
   public final AtomicBoolean entitySnapshotScheduled = new AtomicBoolean();
   public final AtomicBoolean closed = new AtomicBoolean();
   public final ExecutorService meshExecutor;
   public final Map<Integer, Vec3> itemFramePositions = new ConcurrentHashMap<>();
   public volatile List<Entity> entitySnapshot = List.of();
   public final Camera camera = new Camera();
   public final BotLightmap lightmap = new BotLightmap();
   public final BotPlayerRenderer playerRenderer = new BotPlayerRenderer();
   public final BotHeldItemRenderer heldItem = new BotHeldItemRenderer();
   public final Matrix4f projection = new Matrix4f();
   public final Matrix4f handProjection = new Matrix4f();
   public final Matrix4f positionMatrix = new Matrix4f();
   public final Quaternionf rotationConjugate = new Quaternionf();
   public final FrustumIntersection frustum = new FrustumIntersection();
   public final Matrix4f combinedMatrix = new Matrix4f();
   public final CameraRenderState cameraState = new CameraRenderState();
   public final ProjectionMatrixBuffer projectionBuffer = new ProjectionMatrixBuffer("Skadi bot preview");
   public TextureTarget fbo;
   public volatile BotWorld boundWorld;
   public boolean loggedRenderError;
   public volatile String lastError;
   public int lastEyeHeightAge = Integer.MIN_VALUE;
   public int lastSectionX = Integer.MIN_VALUE;
   public int lastSectionY = Integer.MIN_VALUE;
   public int lastSectionZ = Integer.MIN_VALUE;
   public static Minecraft minecraftClient3 = Minecraft.getInstance();
   public volatile int dbgSubmitted;
   private SubmitNodeStorage handStorage;
   public volatile int dbgFeatureEmpty = -1;

   /** Draw the bot scene before the HUD emits both immediate and deferred GUI draw calls. */
   public boolean drawBackground(com.mojang.blaze3d.pipeline.RenderTarget target) {
      if (this.closed.get() || target == null || target.getColorTextureView() == null) return false;
      try {
         if (!this.renderToFbo(target.width, target.height)) return false;
         this.fbo.blitAndBlendToTexture(target.getColorTextureView(), target.getDepthTextureView());
         this.loggedRenderError = false;
         return true;
      } catch (RuntimeException | LinkageError error) {
         this.logRenderFailure(error);
         return false;
      }
   }

   private void logRenderFailure(Throwable error) {
      this.lastError = error.toString();
      if (!this.loggedRenderError) {
         this.loggedRenderError = true;
         System.err.println("[BotWorldView] render failed:");
         BotLog.error(error);
      }
   }

   public boolean renderToFbo(int width, int height) {
      BotWorld world = this.client.getWorld();
      BotPlayer player = this.client.getPlayer();
      if (world == null || player == null || !this.client.isJoined() || width <= 0 || height <= 0) return false;

      this.bindWorld(world);
      this.drainUploads();
      this.refreshSections(world, player);
      this.scheduleBuilds(world, player);
      this.ensureFbo(width, height);
      if (this.fbo == null) return false;

      GpuBufferSlice fog = RenderSystem.getShaderFog();
      GpuBufferSlice lights = RenderSystem.getShaderLights();
      RenderSystem.backupProjectionMatrix();
      Matrix4fStack modelViewStack = RenderSystem.getModelViewStack();
      modelViewStack.pushMatrix();
      modelViewStack.identity();
      try {
         synchronized (this.client.getRenderStateLock()) {
            this.scheduleEntitySnapshot(world);
            float tickDelta = this.client.getTickDelta();
            this.updateCamera(world, player, tickDelta);
            double gamma = Math.clamp(minecraftClient3.options.gamma().get(), 0.0, 1.0);
            BotFullBright fullBright = this.client.getModules().getModule(BotFullBright.class);
            if (BotAttach.getModuleOwner() == this.client) {
               gamma = minecraftClient3.options.gamma().get();
            } else if (fullBright != null && fullBright.isEnabled()) {
               BlockPos pos = player.blockPosition().above();
               double sky = world.getBrightness(LightLayer.SKY, pos) * BotLightmap.getSkyBrightness(world);
               double block = world.getBrightness(LightLayer.BLOCK, pos);
               double darkness = Math.clamp((10.0 - Math.max(sky, block)) / 10.0, 0.0, 1.0);
               darkness = darkness * darkness * (3.0 - 2.0 * darkness);
               gamma = fullBright.gamma(gamma, darkness);
            }
            this.lightmap.update(world, gamma);
            if (this.previewFog == null) this.previewFog = new FogRenderer();
            RenderSystem.setShaderFog(this.previewFog.getBuffer(FogMode.NONE));
            this.terrainUniforms.reset();
            float aspect = (float)width / height;
            float farPlane = 128.0F;
            float fov = minecraftClient3.options.fov().get().floatValue();
            this.projection.setPerspective((float)Math.toRadians(fov), aspect, farPlane, 0.05F, RenderSystem.getDevice().getDeviceInfo().isZZeroToOne());
            this.positionMatrix.rotation(this.camera.rotation().conjugate(this.rotationConjugate));
            this.combinedMatrix.set(this.projection).mul(this.positionMatrix);
            this.frustum.set(this.combinedMatrix);
            RenderSystem.setProjectionMatrix(this.projectionBuffer.getBuffer(this.projection), ProjectionType.PERSPECTIVE);
            float[] sky = skyColor(world, player);
            Vector4f clearColor = new Vector4f(sky[0], sky[1], sky[2], 1.0F);
            RenderSystem.getDevice().createCommandEncoder()
               .clearColorAndDepthTextures(this.fbo.getColorTexture(), clearColor, this.fbo.getDepthTexture(), 0.0);
            Vec3 cameraPosition = this.camera.position();
            this.drawTerrainLayer(ChunkSectionLayer.SOLID, cameraPosition, false);
            this.drawTerrainLayer(ChunkSectionLayer.CUTOUT, cameraPosition, false);
            SubmitNodeStorage storage = new SubmitNodeStorage();
            this.renderEntities(world, player, cameraPosition, tickDelta, storage);
            this.renderBlockEntities(world, cameraPosition, tickDelta, storage);
            this.renderBlockDamageAndOutline(world, player, cameraPosition, tickDelta, storage);
            minecraftClient3.gameRenderer.lighting().setupFor(com.mojang.blaze3d.platform.Lighting.Entry.LEVEL);
            this.flushEntityCommands(storage);
            this.drawTerrainLayer(ChunkSectionLayer.TRANSLUCENT, cameraPosition, true);
            this.renderHand(world, player, tickDelta, aspect, farPlane);
            return true;
         }
      } catch (RuntimeException | LinkageError error) {
         this.logRenderFailure(error);
         return false;
      } finally {
         modelViewStack.popMatrix();
         RenderSystem.restoreProjectionMatrix();
         RenderSystem.setShaderFog(fog);
         RenderSystem.setShaderLights(lights);
         this.restoreDispatchers();
      }
   }

   public void refreshSections(BotWorld var1, BotPlayer var2) {
      int i = SectionPos.blockToSectionCoord(Mth.floor(var2.getX()));
      int j = SectionPos.blockToSectionCoord(Mth.floor(var2.getEyeY()));
      int k = SectionPos.blockToSectionCoord(Mth.floor(var2.getZ()));
      if (i != this.lastSectionX || j != this.lastSectionY || k != this.lastSectionZ) {
         this.lastSectionX = i;
         this.lastSectionY = j;
         this.lastSectionZ = k;
         int l = SectionPos.blockToSectionCoord(var1.getMinY());
         int i1 = SectionPos.blockToSectionCoord(var1.getMaxY());
         int r = 4;
         int rSq = r * r;
         int vr = 16;
         this.sections.entrySet().removeIf(var3x -> {
            long l2 = var3x.getKey();
            int sx = SectionPos.x(l2) - i;
            int sz = SectionPos.z(l2) - k;
            int sy = Math.abs(SectionPos.y(l2) - j);
            int secY = SectionPos.y(l2);
            boolean outOfBounds = sx * sx + sz * sz > rSq;
            if (outOfBounds) {
               var3x.getValue().closeBuffers();
               return true;
            } else {
               boolean flag = sy > vr && (secY < l || secY > i1);
               if (flag) {
                  var3x.getValue().closeBuffers();
               }

               return flag;
            }
         });

         for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
               if (dx * dx + dz * dz <= rSq) {
                  int j1 = i + dx;
                  int k1 = k + dz;
                  int l1 = Math.max(j - vr, l);
                  int i2 = Math.min(j + vr, i1);
                  if (l1 <= i2) {
                     for (int j2 = l1; j2 <= i2; j2++) {
                        long k2 = SectionPos.asLong(j1, j2, k1);
                        if (!this.sections.containsKey(k2)) {
                           this.sections.put(k2, new BotWorldSection(k2));
                           this.dirty.add(k2);
                        }
                     }
                  }

                  if (j > i1) {
                     for (int j2x = j - 4; j2x <= j + 4; j2x++) {
                        long k2 = SectionPos.asLong(j1, j2x, k1);
                        if (!this.sections.containsKey(k2)) {
                           this.sections.put(k2, new BotWorldSection(k2));
                           this.dirty.add(k2);
                        }
                     }

                     for (int j2xx = Math.max(l, i1 - 8); j2xx <= i1; j2xx++) {
                        long k2 = SectionPos.asLong(j1, j2xx, k1);
                        if (!this.sections.containsKey(k2)) {
                           this.sections.put(k2, new BotWorldSection(k2));
                           this.dirty.add(k2);
                        }
                     }
                  } else if (j < l) {
                     for (int j2xxx = j - 4; j2xxx <= j + 4; j2xxx++) {
                        long k2 = SectionPos.asLong(j1, j2xxx, k1);
                        if (!this.sections.containsKey(k2)) {
                           this.sections.put(k2, new BotWorldSection(k2));
                           this.dirty.add(k2);
                        }
                     }

                     for (int j2xxxx = l; j2xxxx <= Math.min(i1, l + 8); j2xxxx++) {
                        long k2 = SectionPos.asLong(j1, j2xxxx, k1);
                        if (!this.sections.containsKey(k2)) {
                           this.sections.put(k2, new BotWorldSection(k2));
                           this.dirty.add(k2);
                        }
                     }
                  }
               }
            }
         }
      }
   }

   public void scheduleBuilds(BotWorld var1, BotPlayer var2) {
      if (!this.dirty.isEmpty() && this.pendingBuilds.get() < 4) {
         List<BotWorldSection> arraylist = new ArrayList<>();

         for (Long olong : this.dirty) {
            BotWorldSection botworldview_section = this.sections.get(olong);
            if (botworldview_section == null) {
               this.dirty.remove(olong);
            } else if (!botworldview_section.building) {
               arraylist.add(botworldview_section);
            }
         }

         if (!arraylist.isEmpty()) {
            double d1 = var2.getX();
            double d2 = var2.getY();
            double d0 = var2.getZ();
            arraylist.sort((var6x, var7) -> Double.compare(var6x.squaredDistanceTo(d1, d2, d0), var7.squaredDistanceTo(d1, d2, d0)));
            int i = 0;

            for (BotWorldSection botworldview_section1 : arraylist) {
               if (i >= 4 || this.pendingBuilds.get() >= 4) {
                  break;
               }

               long j = botworldview_section1.pos;
               if (this.dirty.remove(j)) {
                  botworldview_section1.building = true;
                  this.pendingBuilds.incrementAndGet();
                  i++;
                  this.meshExecutor.execute(() -> {
                     try {
                        BotMeshResult botsectionmesher_meshresult = BotSectionMesher.build(var1, j);
                        if (!this.closed.get() && this.boundWorld == var1) {
                           this.uploads.add(botsectionmesher_meshresult);
                        } else {
                           discardResult(botsectionmesher_meshresult);
                        }
                     } catch (Throwable var8x) {
                        this.lastError = "mesh: " + var8x;
                        System.err.println("[BotWorldView] Section " + j + " meshing failed: " + var8x);
                        BotLog.error(var8x);
                        if (!this.closed.get() && this.boundWorld == var1) {
                           this.uploads.add(new BotMeshResult(j, List.of(), List.of(), true));
                           this.dirty.add(j);
                        }
                     } finally {
                        this.pendingBuilds.decrementAndGet();
                     }
                  });
               }
            }
         }
      }
   }

   public void drawTerrainLayer(ChunkSectionLayer layer, Vec3 cameraPos, boolean reverseOrder) {
      List<BotWorldSection> visibleSections = new ArrayList<>();
      int maxIndexCount = 0;
      float cx = (float)cameraPos.x;
      float cy = (float)cameraPos.y;
      float cz = (float)cameraPos.z;

      for (BotWorldSection section : this.sections.values()) {
         BotWorldSection.TerrainBuffer buffer = section.buffers.get(layer);
         if (buffer != null) {
            float minX = section.originX - cx;
            float minY = section.originY - cy;
            float minZ = section.originZ - cz;
            if (section.squaredDistanceTo(cameraPos.x, cameraPos.y, cameraPos.z) <= 1024.0
               || this.frustum.testAab(minX, minY, minZ, minX + 16.0F, minY + 16.0F, minZ + 16.0F)) {
               visibleSections.add(section);
               maxIndexCount = Math.max(maxIndexCount, buffer.indexCount());
            }
         }
      }

      if (!visibleSections.isEmpty()) {
         if (reverseOrder || layer == ChunkSectionLayer.TRANSLUCENT) {
            visibleSections.sort(
               (left, right) -> Double.compare(
                  left.squaredDistanceTo(cameraPos.x, cameraPos.y, cameraPos.z), right.squaredDistanceTo(cameraPos.x, cameraPos.y, cameraPos.z)
               )
            );
            if (reverseOrder) {
               Collections.reverse(visibleSections);
            }
         }
         RenderPipeline pipeline = switch (layer) {
            case SOLID -> RenderPipelines.SOLID_BLOCK;
            case CUTOUT -> RenderPipelines.CUTOUT_BLOCK;
            case TRANSLUCENT -> RenderPipelines.TRANSLUCENT_BLOCK;
         };
         AutoStorageIndexBuffer sequentialIndices = RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS);
         GpuBuffer indexBuffer = sequentialIndices.getBuffer(maxIndexCount);
         IndexType indexType = sequentialIndices.type();
         GpuTextureView blockAtlas = minecraftClient3.getTextureManager().getTexture(TextureAtlas.LOCATION_BLOCKS).getTextureView();
         List<BotWorldView.TerrainDraw> terrainDraws = new ArrayList<>(visibleSections.size());

         for (BotWorldSection sectionx : visibleSections) {
            BotWorldSection.TerrainBuffer terrainBuffer = sectionx.buffers.get(layer);
            Matrix4f modelView = new Matrix4f(this.positionMatrix)
               .translate((float)(sectionx.originX - cameraPos.x), (float)(sectionx.originY - cameraPos.y), (float)(sectionx.originZ - cameraPos.z));
            GpuBufferSlice transforms = this.terrainUniforms.writeTransform(modelView, new Vector4f(1.0F), new Vector3f(), new Matrix4f());
            terrainDraws.add(new BotWorldView.TerrainDraw(terrainBuffer, transforms));
         }

         try (RenderPass pass = RenderSystem.getDevice()
               .createCommandEncoder()
               .createRenderPass(
                  () -> "Skadi bot terrain " + layer.label(),
                  this.fbo.getColorTextureView(),
                  Optional.empty(),
                  this.fbo.getDepthTextureView(),
                  OptionalDouble.empty()
               )) {
            pass.setPipeline(pipeline);
            RenderSystem.bindDefaultUniforms(pass);
            pass.bindTexture("Sampler0", blockAtlas, minecraftClient3.getTextureManager().getTexture(TextureAtlas.LOCATION_BLOCKS).getSampler());
            pass.bindTexture("Sampler2", this.lightmap.getTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
            pass.setIndexBuffer(indexBuffer, indexType);

            for (BotWorldView.TerrainDraw draw : terrainDraws) {
               pass.setUniform("DynamicTransforms", draw.transforms());
               pass.setVertexBuffer(0, draw.buffer().vertexBuffer().slice());
               pass.drawIndexed(draw.buffer().indexCount(), 1, 0, 0, 0);
            }
         }
      }
   }

   public void renderEntities(BotWorld var1, BotPlayer var2, Vec3 var3, float var4, SubmitNodeStorage queue) {
      int submitted = 0;
      EntityRenderDispatcher entityrenderdispatcher = minecraftClient3.getEntityRenderDispatcher();
      entityrenderdispatcher.prepare(this.camera, null);
      BotPlayHandler botplayhandler = this.client.getPlayHandler();
      if (this.perspective != 0) {
         try {
            int i = LightCoordsUtil.getLightCoords(var1, var2.blockPosition());
            PoseStack matrixstack = new PoseStack();
            matrixstack.mulPose(this.positionMatrix);
            this.playerRenderer.render(var2, botplayhandler, var3.x, var3.y, var3.z, var4, matrixstack, queue, this.cameraState, i, false);
         } catch (Throwable var38) {
            BotLog.swallow(var38);
         }
      }

      float cx = (float)var3.x;
      float cy = (float)var3.y;
      float cz = (float)var3.z;

      for (Entity entity : this.entitySnapshot) {
         if (entity != var2 && !entity.isRemoved() && entity.level() == var1 && !(entity.distanceToSqr(var3) > 9216.0)) {
            AABB box = entity.getBoundingBox();
            if (!(entity.distanceToSqr(var3) > 1024.0)
               || this.frustum
                  .testAab((float)box.minX - cx, (float)box.minY - cy, (float)box.minZ - cz, (float)box.maxX - cx, (float)box.maxY - cy, (float)box.maxZ - cz)) {
               try {
                  PoseStack matrixstack = new PoseStack();
                  matrixstack.mulPose(this.positionMatrix);
                  if (entity instanceof Player playerentity) {
                     int i = LightCoordsUtil.getLightCoords(var1, playerentity.blockPosition());
                     this.playerRenderer.render(playerentity, botplayhandler, var3.x, var3.y, var3.z, var4, matrixstack, queue, this.cameraState, i, true);
                  } else {
                     double ex = entity.getX();
                     double ey = entity.getY();
                     double ez = entity.getZ();
                     double lx = entity.xOld == 0.0 ? ex : entity.xOld;
                     double ly = entity.yOld == 0.0 ? ey : entity.yOld;
                     double lz = entity.zOld == 0.0 ? ez : entity.zOld;
                     double d0 = entity instanceof ItemFrame ? ex : Mth.lerp((double)var4, lx, ex);
                     double d1 = entity instanceof ItemFrame ? ey : Mth.lerp((double)var4, ly, ey);
                     double d2 = entity instanceof ItemFrame ? ez : Mth.lerp((double)var4, lz, ez);
                     EntityRenderState state = entityrenderdispatcher.extractEntity(entity, var4);
                     if (state instanceof ItemFrameRenderState frameState) {
                        frameState.lightCoords = 15728880;
                     }

                     submitted++;
                     entityrenderdispatcher.submit(state, this.cameraState, d0 - var3.x, d1 - var3.y, d2 - var3.z, matrixstack, queue);
                  }
               } catch (Throwable var37) {
                  this.lastError = "entity: " + var37;
                  System.err.println("[BotWorldView] Entity " + entity + " render failed: " + var37);
                  BotLog.error(var37);
               }
            }
         }
      }

      this.dbgSubmitted = submitted;
   }

   public void renderBlockEntities(BotWorld var1, Vec3 var2, float var3, SubmitNodeCollector queue) {
      BlockEntityRenderDispatcher blockentityrenderdispatcher = minecraftClient3.getBlockEntityRenderDispatcher();
      blockentityrenderdispatcher.prepare(var2);
      float cx = (float)var2.x;
      float cy = (float)var2.y;
      float cz = (float)var2.z;

      for (BotWorldSection botworldview_section : this.sections.values()) {
         if (!botworldview_section.blockEntities.isEmpty()) {
            float minX = botworldview_section.originX - cx;
            float minY = botworldview_section.originY - cy;
            float minZ = botworldview_section.originZ - cz;
            if (!(botworldview_section.squaredDistanceTo(var2.x, var2.y, var2.z) > 1024.0)
               || this.frustum.testAab(minX, minY, minZ, minX + 16.0F, minY + 16.0F, minZ + 16.0F)) {
               for (BlockEntity blockentity : botworldview_section.blockEntities) {
                  if (!blockentity.isRemoved() && blockentity.getLevel() == var1) {
                     BlockPos blockpos = blockentity.getBlockPos();
                     if (!(blockpos.distToCenterSqr(var2) > 2304.0)) {
                        try {
                           PoseStack matrixstack = new PoseStack();
                           matrixstack.mulPose(this.positionMatrix);
                           matrixstack.pushPose();
                           matrixstack.translate(blockpos.getX() - var2.x, blockpos.getY() - var2.y, blockpos.getZ() - var2.z);
                           BlockEntityRenderState state = blockentityrenderdispatcher.tryExtractRenderState(blockentity, var3, null, false);
                           if (state != null) {
                              blockentityrenderdispatcher.submit(state, matrixstack, queue, this.cameraState);
                           }

                           matrixstack.popPose();
                        } catch (Throwable var19) {
                           BotLog.swallow(var19);
                        }
                     }
                  }
               }
            }
         }
      }
   }

   public void renderBlockDamageAndOutline(BotWorld var1, BotPlayer var2, Vec3 var3, float var4, SubmitNodeStorage storage) {
      HitResult hit = var2.pick(4.5, var4, false);
      if (hit instanceof BlockHitResult blockHit && hit.getType() == Type.BLOCK) {
         BlockPos hitPos = blockHit.getBlockPos();
         BlockState state = var1.getBlockState(hitPos);
         if (!state.isAir() && var1.getWorldBorder().isWithinBounds(hitPos)) {
            PoseStack matrixstack = new PoseStack();
            matrixstack.mulPose(this.positionMatrix);
            matrixstack.translate(hitPos.getX() - var3.x, hitPos.getY() - var3.y, hitPos.getZ() - var3.z);
            VoxelShape shape = state.getShape(var1, hitPos, CollisionContext.of(var2));
            storage.submitShapeOutline(matrixstack, shape, RenderTypes.lines(), -16777216, 0.4F, false);
         }
      }
   }

   private void flushEntityCommands(SubmitNodeStorage storage) {
      // В 26.2 диспетчер фич сам открывает проход рендера, поэтому вместо передачи
      // RenderPass подменяем цель вывода на FBO бота и возвращаем её обратно.
      GpuTextureView previousColor = RenderSystem.outputColorTextureOverride;
      GpuTextureView previousDepth = RenderSystem.outputDepthTextureOverride;
      RenderSystem.outputColorTextureOverride = this.fbo.getColorTextureView();
      RenderSystem.outputDepthTextureOverride = this.fbo.getDepthTextureView();

      try {
         minecraftClient3.gameRenderer.featureRenderDispatcher().renderAllFeatures(storage);
         if (storage != this.handStorage) {
            this.dbgFeatureEmpty = 0;
         }
      } finally {
         RenderSystem.outputColorTextureOverride = previousColor;
         RenderSystem.outputDepthTextureOverride = previousDepth;
      }
   }

   public BotWorldView(BotClient var1) {
      this.client = var1;
      ThreadFactory threadfactory = var2x -> {
         Thread thread = new Thread(var2x, "bot-mesher-" + var1.getName());
         thread.setDaemon(true);
         return thread;
      };
      int threads = Math.min(2, Math.max(1, Runtime.getRuntime().availableProcessors() / 4));
      this.meshExecutor = Executors.newFixedThreadPool(threads, threadfactory);
   }

   public GpuTextureView getColorAttachment() {
      return this.fbo != null ? this.fbo.getColorTextureView() : null;
   }

   public void updateCamera(BotWorld var1, BotPlayer var2, float var3) {
      this.camera.setEntity(var2);
      this.camera.level = var1;
      float yaw = var2.getViewYRot(var3);
      float pitch = var2.getViewXRot(var3);
      if (this.perspective == 2) {
         yaw += 180.0F;
         pitch = -pitch;
      }

      this.camera.setRotation(yaw, pitch);
      double px = Mth.lerp((double)var3, var2.xo, var2.getX());
      double py = Mth.lerp((double)var3, var2.yo, var2.getY()) + var2.getEyeHeight();
      double pz = Mth.lerp((double)var3, var2.zo, var2.getZ());
      this.camera.setPosition(new Vec3(px, py, pz));
      if (this.perspective != 0) {
         this.camera.move(-this.camera.getMaxZoom(4.0F), 0.0F, 0.0F);
      }

      this.heldItem.snap(var2);
      this.cameraState.initialized = true;
      this.cameraState.pos = this.camera.position();
      this.cameraState.blockPos = this.camera.blockPosition();
      this.cameraState.orientation = new Quaternionf(this.camera.rotation());
      this.cameraState.xRot = this.camera.xRot();
      this.cameraState.yRot = this.camera.yRot();
   }

   public String getDebugStatus() {
      int i = 0;

      for (BotWorldSection botworldview_section : this.sections.values()) {
         if (!botworldview_section.buffers.isEmpty()) {
            i++;
         }
      }

      StringBuilder stringbuilder = new StringBuilder("mesh ")
         .append(i)
         .append('/')
         .append(this.sections.size())
         .append(" | dirty ")
         .append(this.dirty.size())
         .append(" | pending ")
         .append(this.pendingBuilds.get())
         .append(" | key ")
         .append(BotControlScreen.dbgKeyCount)
         .append('/')
         .append(BotControlScreen.dbgLastKey)
         .append(" ch ")
         .append(BotControlScreen.dbgCharCount)
         .append(" | sub ")
         .append(this.dbgSubmitted)
         .append(" fe ")
         .append(this.dbgFeatureEmpty)
         .append(" | ent ")
         .append(this.entitySnapshot.size())
         .append(" | frames ")
         .append(this.itemFramePositions.size())
         .append(" | maps ")
         .append(this.client.getWorld() != null ? this.client.getWorld().mapStates.size() : 0);
      BotPlayer dbgPlayer = this.client.getPlayer();
      Entity nearest = null;
      double best = Double.MAX_VALUE;

      for (Entity e : this.entitySnapshot) {
         if (e instanceof ItemFrame && dbgPlayer != null) {
            double d = e.distanceToSqr(dbgPlayer);
            if (d < best) {
               best = d;
               nearest = e;
            }
         }
      }

      if (dbgPlayer != null) {
         stringbuilder.append(" | yaw ").append(Mth.floor(dbgPlayer.getYRot())).append(" pitch ").append(Mth.floor(dbgPlayer.getXRot()));
      }

      if (this.client.getPlayHandler() != null) {
         stringbuilder.append(" | tp ").append(this.client.getPlayHandler().teleportCount);
      }

      if (nearest instanceof ItemFrame nf) {
         stringbuilder.append(" | nf ")
            .append(Mth.floor(nf.getX()))
            .append(',')
            .append(Mth.floor(nf.getY()))
            .append(',')
            .append(Mth.floor(nf.getZ()))
            .append(' ')
            .append(nf.getDirection())
            .append(nf.isInvisible() ? " inv" : "")
            .append(nf.getItem().isEmpty() ? " empty" : " item")
            .append(nf.level() == this.client.getWorld() ? "" : " otherLvl")
            .append(nf.isRemoved() ? " removed" : "");
      }

      String s = this.lastError;
      if (s != null) {
         stringbuilder.append(" | err: ").append(s);
      }

      return stringbuilder.toString();
   }

   public void close() {
      this.closed.set(true);
      this.meshExecutor.shutdownNow();

      for (BotWorldSection botworldview_section : this.sections.values()) {
         botworldview_section.closeBuffers();
      }

      this.sections.clear();
      this.dirty.clear();
      this.itemFramePositions.clear();
      this.drainUploadsDiscarding();
      if (this.fbo != null) {
         this.fbo.destroyBuffers();
         this.fbo = null;
      }

      this.lightmap.close();
      this.projectionBuffer.close();
      this.handProjectionBuffer.close();
      this.terrainUniforms.close();
      if (this.previewFog != null) {
         this.previewFog.close();
      }

      if (this.boundWorld != null) {
         if (this.boundWorld.getRenderListener() == this) {
            this.boundWorld.setRenderListener(null);
         }

         this.boundWorld = null;
      }
   }

   private void markDirtyIfPresent(int x, int y, int z) {
      long key = SectionPos.asLong(x, y, z);
      if (this.sections.containsKey(key)) {
         this.dirty.add(key);
      }
   }

   @Override
   public void onBlockChanged(BlockPos var1) {
      int secX = SectionPos.blockToSectionCoord(var1.getX());
      int secY = SectionPos.blockToSectionCoord(var1.getY());
      int secZ = SectionPos.blockToSectionCoord(var1.getZ());
      this.markDirtyIfPresent(secX, secY, secZ);
      int bx = var1.getX() & 15;
      int by = var1.getY() & 15;
      int bz = var1.getZ() & 15;
      if (bx == 0) {
         this.markDirtyIfPresent(secX - 1, secY, secZ);
      }

      if (bx == 15) {
         this.markDirtyIfPresent(secX + 1, secY, secZ);
      }

      if (by == 0) {
         this.markDirtyIfPresent(secX, secY - 1, secZ);
      }

      if (by == 15) {
         this.markDirtyIfPresent(secX, secY + 1, secZ);
      }

      if (bz == 0) {
         this.markDirtyIfPresent(secX, secY, secZ - 1);
      }

      if (bz == 15) {
         this.markDirtyIfPresent(secX, secY, secZ + 1);
      }
   }

   @Override
   public void onChunkChanged(int var1, int var2) {
      BotWorld botworld = this.client.getWorld();
      if (botworld != null) {
         int i = SectionPos.blockToSectionCoord(botworld.getMinY());
         int j = SectionPos.blockToSectionCoord(botworld.getMaxY());

         for (int k = i; k <= j; k++) {
            long key = SectionPos.asLong(var1, k, var2);
            if (this.sections.containsKey(key)) {
               this.dirty.add(key);
            }
         }
      }
   }

   @Override
   public void onSectionChanged(int var1, int var2, int var3) {
      this.markDirtyIfPresent(var1, var2, var3);
   }

   public void bindWorld(BotWorld var1) {
      if (this.boundWorld != var1) {
         if (this.boundWorld != null && this.boundWorld.getRenderListener() == this) {
            this.boundWorld.setRenderListener(null);
         }

         for (BotWorldSection botworldview_section : this.sections.values()) {
            botworldview_section.closeBuffers();
         }

         this.sections.clear();
         this.dirty.clear();
         this.lastSectionX = this.lastSectionY = this.lastSectionZ = Integer.MIN_VALUE;
         this.drainUploadsDiscarding();
         this.boundWorld = var1;
         var1.setRenderListener(this);
      }
   }

   public void drainUploads() {
      int uploaded = 0;

      BotMeshResult botsectionmesher_meshresult;
      while (uploaded < 16 && (botsectionmesher_meshresult = this.uploads.poll()) != null) {
         uploaded++;
         BotWorldSection botworldview_section = this.sections.get(botsectionmesher_meshresult.sectionPos());
         if (botworldview_section == null) {
            discardResult(botsectionmesher_meshresult);
         } else {
            botworldview_section.building = false;
            if (botsectionmesher_meshresult.chunkMissing()) {
               BotWorld world = this.boundWorld;
               if (world != null && world.getChunkSource().getChunk(botworldview_section.originX >> 4, botworldview_section.originZ >> 4, false) != null) {
                  this.dirty.add(botworldview_section.pos);
               }

               discardResult(botsectionmesher_meshresult);
            } else {
               botworldview_section.closeBuffers();
               botworldview_section.blockEntities = botsectionmesher_meshresult.blockEntities();

               for (BotLayerMesh botsectionmesher_layermesh : botsectionmesher_meshresult.layers()) {
                  String bufferLabel = "Skadi bot section " + botsectionmesher_meshresult.sectionPos() + " / " + botsectionmesher_layermesh.layer().label();
                  GpuBuffer vertexbuffer = RenderSystem.getDevice().createBuffer(() -> bufferLabel, 40, botsectionmesher_layermesh.buffer().vertexBuffer());
                  int indexCount = botsectionmesher_layermesh.buffer().drawState().indexCount();
                  botsectionmesher_layermesh.buffer().close();
                  botsectionmesher_layermesh.allocator().close();
                  botworldview_section.buffers.put(botsectionmesher_layermesh.layer(), new BotWorldSection.TerrainBuffer(vertexbuffer, indexCount));
               }
            }
         }
      }
   }

   public void drainUploadsDiscarding() {
      BotMeshResult botsectionmesher_meshresult;
      while ((botsectionmesher_meshresult = this.uploads.poll()) != null) {
         discardResult(botsectionmesher_meshresult);
      }
   }

   public static void discardResult(BotMeshResult var0) {
      for (BotLayerMesh botsectionmesher_layermesh : var0.layers()) {
         botsectionmesher_layermesh.buffer().close();
         botsectionmesher_layermesh.allocator().close();
      }
   }

   public void scheduleEntitySnapshot(BotWorld var1) {
      try {
         ArrayList<Entity> arraylist = new ArrayList<>();
         HashSet<Integer> hashset = new HashSet<>();

         for (Entity entity : var1.entitiesForRendering()) {
            arraylist.add(entity);
            if (entity instanceof ItemFrame) {
               hashset.add(entity.getId());
               this.itemFramePositions.put(entity.getId(), entity.position());
            }
         }

         this.entitySnapshot = arraylist;
         this.itemFramePositions.keySet().retainAll(hashset);
      } catch (Throwable var6) {
         this.lastError = "snapshot: " + var6;
      }
   }

   public void ensureFbo(int var1, int var2) {
      if (this.fbo == null || this.fbo.width != var1 || this.fbo.height != var2) {
         if (this.fbo != null) {
            this.fbo.destroyBuffers();
         }

         this.fbo = new TextureTarget("Skadi bot preview", var1, var2, true, GpuFormat.RGBA8_UNORM);
      }
   }

   public void renderHand(BotWorld var1, BotPlayer var2, float var3, float var4, float var5) {
      if (this.perspective == 0) {
         RenderSystem.getDevice().createCommandEncoder().clearDepthTexture(this.fbo.getDepthTexture(), 0.0);
         this.handProjection.setPerspective((float)Math.toRadians(70.0), var4, var5, 0.05F, RenderSystem.getDevice().getDeviceInfo().isZZeroToOne());
         RenderSystem.setProjectionMatrix(this.handProjectionBuffer.getBuffer(this.handProjection), ProjectionType.PERSPECTIVE);
         SubmitNodeStorage queue = new SubmitNodeStorage();
         this.handStorage = queue;
         PoseStack matrixstack = new PoseStack();
         int i = LightCoordsUtil.getLightCoords(var1, BlockPos.containing(var2.getEyePosition(var3)));
         this.heldItem.render(var2, this.client.getPlayHandler(), var3, matrixstack, queue, i);
         this.flushEntityCommands(queue);
      }
   }

   public GpuTextureView getColorTexture() {
      return this.fbo != null ? this.fbo.getColorTextureView() : null;
   }

   public void restoreDispatchers() {
      Camera mainCamera = minecraftClient3.gameRenderer.mainCamera();
      minecraftClient3.getEntityRenderDispatcher().prepare(mainCamera, minecraftClient3.crosshairPickEntity);
      minecraftClient3.getBlockEntityRenderDispatcher().prepare(mainCamera.position());
   }

   public static float[] skyColor(BotWorld var0, BotPlayer var1) {
      float f = BotLightmap.getSkyBrightness(var0);

      try {
         // В 26.2 цвет неба — упакованный ARGB, а не вектор, как в 26.3
         int sky = var0.environmentAttributes().getValue(EnvironmentAttributes.SKY_COLOR, var1.blockPosition());
         return new float[]{ARGB.red(sky) / 255.0F * f, ARGB.green(sky) / 255.0F * f, ARGB.blue(sky) / 255.0F * f};
      } catch (Exception var5) {
         int i = 7907327;
         return new float[]{ARGB.red(i) / 255.0F * f, ARGB.green(i) / 255.0F * f, ARGB.blue(i) / 255.0F * f};
      }
   }

   private record TerrainDraw(BotWorldSection.TerrainBuffer buffer, GpuBufferSlice transforms) {
   }
}
