package dev.dimasik.client.system.bot.gui;

import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.module.misc.ChatHelper;
import dev.dimasik.client.system.hud.BotHud;
import dev.dimasik.client.system.ui.ThemeColorRole;
import dev.dimasik.mixin.HudScoreboardInvoker;
import dev.dimasik.client.system.ui.ThemeEditor;
import dev.dimasik.client.system.bot.client.BotClient;
import dev.dimasik.client.system.bot.client.BotPhase;
import dev.dimasik.client.system.bot.client.ChatMessage;
import dev.dimasik.client.system.bot.client.HeadlessBots;
import dev.dimasik.client.system.bot.modules.BotChatHelper;
import dev.dimasik.client.system.bot.net.BotCommandSource;
import dev.dimasik.client.system.bot.net.BotAttach;
import dev.dimasik.client.system.bot.net.BotConnection;
import dev.dimasik.client.system.bot.net.BotPlayHandler;
import dev.dimasik.client.system.bot.util.BotText;
import dev.dimasik.client.system.bot.view.BotRemoteControl;
import dev.dimasik.client.system.bot.view.BotWorldView;
import dev.dimasik.client.system.bot.world.BotPlayer;
import dev.dimasik.client.system.bot.BotLog;
import dev.dimasik.client.system.bot.util.BotMouse;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import com.mojang.brigadier.suggestion.Suggestion;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.AbstractFurnaceMenu;
import net.minecraft.world.inventory.BlastFurnaceMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.DispenserMenu;
import net.minecraft.world.inventory.HopperMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.ShulkerBoxMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.SmokerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import org.lwjgl.glfw.GLFW;

public class BotControlScreen extends Screen {
   public final BotControlScreen.CompatFont textRenderer = new BotControlScreen.CompatFont(Minecraft.getInstance().font);
   private float previewOpacity = 1.0F;
   public static final Identifier HOTBAR_TEXTURE = Identifier.withDefaultNamespace("hud/hotbar");
   public static final Identifier HOTBAR_SELECTION_TEXTURE = Identifier.withDefaultNamespace("hud/hotbar_selection");
   public static final Identifier HOTBAR_OFFHAND_LEFT_TEXTURE = Identifier.withDefaultNamespace("hud/hotbar_offhand_left");
   public static final Identifier HEART_CONTAINER_TEXTURE = Identifier.withDefaultNamespace("hud/heart/container");
   public static final Identifier HEART_FULL_TEXTURE = Identifier.withDefaultNamespace("hud/heart/full");
   public static final Identifier HEART_HALF_TEXTURE = Identifier.withDefaultNamespace("hud/heart/half");
   public static final Identifier FOOD_EMPTY_TEXTURE = Identifier.withDefaultNamespace("hud/food_empty");
   public static final Identifier FOOD_FULL_TEXTURE = Identifier.withDefaultNamespace("hud/food_full");
   public static final Identifier FOOD_HALF_TEXTURE = Identifier.withDefaultNamespace("hud/food_half");
   public static final Identifier ARMOR_EMPTY_TEXTURE = Identifier.withDefaultNamespace("hud/armor_empty");
   public static final Identifier ARMOR_FULL_TEXTURE = Identifier.withDefaultNamespace("hud/armor_full");
   public static final Identifier ARMOR_HALF_TEXTURE = Identifier.withDefaultNamespace("hud/armor_half");
   public static final Identifier AIR_TEXTURE = Identifier.withDefaultNamespace("hud/air");
   public static final Identifier AIR_EMPTY_TEXTURE = Identifier.withDefaultNamespace("hud/air_empty");
   public static final Identifier XP_BAR_BACKGROUND_TEXTURE = Identifier.withDefaultNamespace("hud/experience_bar_background");
   public static final Identifier XP_BAR_PROGRESS_TEXTURE = Identifier.withDefaultNamespace("hud/experience_bar_progress");
   public static final Identifier INVENTORY_TEXTURE = Identifier.withDefaultNamespace("textures/gui/container/inventory.png");
   public static final Identifier GENERIC_54_TEXTURE = Identifier.withDefaultNamespace("textures/gui/container/generic_54.png");
   public static final Identifier SHULKER_BOX_TEXTURE = Identifier.withDefaultNamespace("textures/gui/container/shulker_box.png");
   public static final Identifier HOPPER_TEXTURE = Identifier.withDefaultNamespace("textures/gui/container/hopper.png");
   public static final Identifier DISPENSER_TEXTURE = Identifier.withDefaultNamespace("textures/gui/container/dispenser.png");
   public static final Identifier FURNACE_TEXTURE = Identifier.withDefaultNamespace("textures/gui/container/furnace.png");
   public static final Identifier BLAST_FURNACE_TEXTURE = Identifier.withDefaultNamespace("textures/gui/container/blast_furnace.png");
   public static final Identifier SMOKER_TEXTURE = Identifier.withDefaultNamespace("textures/gui/container/smoker.png");
   public static final Identifier CRAFTING_TABLE_TEXTURE = Identifier.withDefaultNamespace("textures/gui/container/crafting_table.png");
   public static final Identifier CROSSHAIR_TEXTURE = Identifier.withDefaultNamespace("hud/crosshair");
   public final String botName;
   public BotClient boundClient;
   public BotRemoteControl control;
   public BotWorldView view;
   public boolean inventoryOpen;
   public boolean cursorLocked;
   public Slot hoveredSlotCache;
   public int wheelSlot = -1;
   public String chatInputText = "";
   public int chatCursorPos = 0;
   public int messageHistoryIndex = -1;
   public String chatLastMessage = "";
   public boolean chatOpen;
   private boolean chatSendPending;
   private String chatError = "";
   private AtomicBoolean chatSendTicket;
   private long chatSendStarted;
   public boolean chatSelectedAll;
   public boolean justOpenedChat;
   public int chatScrollLines;
   public int chatTotalLines;
   public Suggestions currentSuggestions = null;
   public int selectedSuggestionIndex = -1;
   public int suggestionScrollOffset = 0;
   public final Map<ChatMessage, BotControlScreen_CachedChat> chatCache = new IdentityHashMap<>();
   public boolean chatSeeded;
   public boolean keyForward;
   public boolean keyBack;
   public boolean keyLeft;
   public boolean keyRight;
   public boolean keyJump;
   public boolean keySneak;
   public boolean keySprint;
   private double lastRawX = Double.NaN;
   private double lastRawY = Double.NaN;
   private boolean lastRelativeMode = false;
   /** Удар/использование разрешаем лишь после того, как кнопку отпустили при захваченном курсоре. */
   private boolean attackArmed;
   private boolean useArmed;
   public static volatile int dbgKeyCount;
   public static volatile int dbgLastKey;
   public static volatile int dbgCharCount;

   /** Акцент берём из темы Skadi, как остальные её экраны. */
   private static int getAccent() {
      try {
         return ThemeEditor.m_3820(ThemeColorRole.MAIN);
      } catch (RuntimeException broken) {
         return -14119681;
      }
   }

   private int previewColor(int color) {
      return Math.round((color >>> 24) * this.previewOpacity) << 24 | color & 16777215;
   }

   /**
    * HUD и контейнеры бота поверх его уменьшенной картинки (панель бота в ClickGUI). Чат сюда не
    * входит: он закрывал бы половину маленького экрана, панель показывает его отдельно.
    */
   public void renderPreviewOverlay(GuiGraphicsExtractor context, BotClient client, float x, float y, float width, float height, float opacity) {
      BotPlayer player = client.getPlayer();
      if (player != null && !(opacity <= 0.001F)) {
         // Целый масштаб в экранных пикселях, пока в кадр помещается самый высокий контейнер.
         float pixels = width * Math.max(1.0F, Minecraft.getInstance().getWindow().getGuiScale());
         this.width = Math.max(427, Math.round(pixels / Math.max(1, (int)(pixels / 480.0F))));
         this.height = Math.round(this.width * height / width);
         this.boundClient = client;
         this.previewOpacity = Math.clamp(opacity, 0.0F, 1.0F);
         context.pose().pushMatrix();
         context.pose().translate(x, y);
         context.pose().scale(width / this.width, height / this.height);
         // Границы обрезки округляются вниз до пикселя GUI — запас, чтобы справа и снизу не осталась полоска.
         int bleed = Mth.ceil(this.width / width);
         context.enableScissor(0, 0, this.width + bleed, this.height + bleed);

         try {
            synchronized (client.getRenderStateLock()) {
               AbstractContainerMenu menu = this.currentUiHandler(client, player);
               if (menu != null) {
                  context.fill(0, 0, this.width, this.height, this.previewColor(-1728053248));
                  this.renderContainer(context, player, menu, -1000, -1000);
               } else {
                  this.renderHud(context, client, player);
                  this.renderCrosshair(context);
                  this.renderScoreboard(context, client.getPlayHandler());
                  this.renderTitle(context, client.getPlayHandler());
               }
            }
         } finally {
            context.disableScissor();
            context.pose().popMatrix();
            this.previewOpacity = 1.0F;
         }
      }
   }

   private void drawText(GuiGraphicsExtractor context, BotControlScreen.CompatFont font, String text, int x, int y, int color, boolean shadow) {
      context.text(font.get(), text, x, y, this.previewColor(color), shadow);
   }

   private void drawText(GuiGraphicsExtractor context, BotControlScreen.CompatFont font, Component text, int x, int y, int color, boolean shadow) {
      context.text(font.get(), text, x, y, this.previewColor(color), shadow);
   }

   private void drawText(GuiGraphicsExtractor context, BotControlScreen.CompatFont font, FormattedCharSequence text, int x, int y, int color, boolean shadow) {
      context.text(font.get(), text, x, y, this.previewColor(color), shadow);
   }

   private void drawItem(GuiGraphicsExtractor context, ItemStack stack, int x, int y) {
      context.item(stack, x, y);
   }

   private void drawStackOverlay(GuiGraphicsExtractor context, BotControlScreen.CompatFont font, ItemStack stack, int x, int y) {
      context.itemDecorations(font.get(), stack, x, y);
   }

   private void drawItemTooltip(GuiGraphicsExtractor context, BotControlScreen.CompatFont font, ItemStack stack, int x, int y) {
      context.setTooltipForNextFrame(font.get(), stack, x, y);
   }

   private void drawGuiTexture(GuiGraphicsExtractor context, RenderPipeline pipeline, Identifier id, int x, int y, int w, int h) {
      context.blitSprite(pipeline, id, x, y, w, h, this.previewColor(-1));
   }

   private void drawGuiTexture(
      GuiGraphicsExtractor context,
      RenderPipeline pipeline,
      Identifier id,
      int uWidth,
      int vHeight,
      int uOffset,
      int vOffset,
      int x,
      int y,
      int width,
      int height
   ) {
      context.blitSprite(pipeline, id, uWidth, vHeight, uOffset, vOffset, x, y, width, height, this.previewColor(-1));
   }

   private void drawTexture(
      GuiGraphicsExtractor context,
      RenderPipeline pipeline,
      Identifier id,
      int x,
      int y,
      float u,
      float v,
      int width,
      int height,
      int textureWidth,
      int textureHeight
   ) {
      context.blit(pipeline, id, x, y, u, v, width, height, textureWidth, textureHeight, -1);
   }

   public BotControlScreen(String var1) {
      super(Component.literal("Bot Control - " + var1));
      this.botName = var1;
   }

   public String getBotName() {
      return this.botName;
   }

   public BotClient ensureBound() {
      BotClient botclient = HeadlessBots.get(this.botName);
      if (botclient != this.boundClient) {
         this.unbind();
         this.boundClient = botclient;
         if (botclient != null) {
            this.control = new BotRemoteControl(botclient);
            this.control.attach();
            this.view = new BotWorldView(botclient);
         }
      }

      return botclient;
   }

   /** Текстуры карт у клиента общие на все миры: перед отрисовкой мира бота в них кладут его карты. */
   public static void uploadMaps(BotClient client) {
      if (client != null && client.getWorld() != null) {
         for (Entry<MapId, MapItemSavedData> entry : client.getWorld().getMapStates().entrySet()) {
            try {
               Minecraft.getInstance().getMapTextureManager().update(entry.getKey(), entry.getValue());
            } catch (Throwable error) {
               BotLog.swallow(error);
            }
         }
      }
   }

   /** Возвращает картам с теми же номерами содержимое мира основного аккаунта. */
   public static void restoreMaps(BotClient client) {
      Minecraft mc = Minecraft.getInstance();
      if (client != null && client.getWorld() != null && mc.level != null) {
         for (MapId id : client.getWorld().getMapStates().keySet()) {
            MapItemSavedData original = mc.level.getMapData(id);
            if (original != null) {
               try {
                  mc.getMapTextureManager().update(id, original);
               } catch (RuntimeException error) {
                  BotLog.swallow(error);
               }
            }
         }
      }
   }

   public void unbind() {
      restoreMaps(this.boundClient);
      if (this.control != null) {
         this.control.detach();
         this.control = null;
      }

      if (this.view != null) {
         this.view.close();
         this.view = null;
      }

      this.boundClient = null;
      this.closeChat();
      this.chatCache.clear();
      this.chatSeeded = false;
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }

   @Override
   public void removed() {
      this.setCursorLocked(false);
      this.unbind();
      super.removed();
   }

   public static boolean isControlContextActive() {
      Minecraft mc = Minecraft.getInstance();
      return mc != null && mc.gui != null && mc.gui.screen() instanceof BotControlScreen;
   }

   public boolean uiOpen() {
      BotClient botclient = this.boundClient;
      return this.inventoryOpen || botclient != null && botclient.getPlayHandler() != null && botclient.getPlayHandler().hasOpenScreen();
   }

   public void setCursorLocked(boolean locked) {
      if (this.cursorLocked != locked || this.lastRelativeMode != locked) {
         this.cursorLocked = locked;
         this.lastRelativeMode = locked;
         this.lastRawX = Double.NaN;
         this.lastRawY = Double.NaN;
         if (locked) {
            // Клик, которым открыли экран, мог остаться зажатым — не бьём им по миру.
            this.attackArmed = false;
            this.useArmed = false;
         }

         Window window = Minecraft.getInstance().getWindow();
         if (window != null) {
            double cx = window.getScreenWidth() / 2.0;
            double cy = window.getScreenHeight() / 2.0;
            InputConstants.grabOrReleaseMouse(window, locked ? GLFW.GLFW_CURSOR_DISABLED : GLFW.GLFW_CURSOR_NORMAL, cx, cy);
         }
      }
   }

   public void onMouseDelta(double xpos, double ypos, double dx, double dy) {
      if (this.cursorLocked && !this.chatOpen && this.control != null) {
         double effectiveDx = dx;
         double effectiveDy = dy;
         if (dx == 0.0 && dy == 0.0 && !Double.isNaN(this.lastRawX) && !Double.isNaN(this.lastRawY)) {
            effectiveDx = xpos - this.lastRawX;
            effectiveDy = ypos - this.lastRawY;
         }

         this.lastRawX = xpos;
         this.lastRawY = ypos;
         if (effectiveDx != 0.0 || effectiveDy != 0.0) {
            Minecraft mc = Minecraft.getInstance();
            double sens = mc.options.sensitivity().get() * 0.6F + 0.2F;
            double mult = sens * sens * sens * 8.0;
            double invertY = mc.options.invertMouseY().get() ? -1.0 : 1.0;
            this.control.turn(effectiveDx * mult, effectiveDy * mult * invertY);
         }
      } else {
         this.lastRawX = xpos;
         this.lastRawY = ypos;
      }
   }

   private boolean isBindingDown(net.minecraft.client.KeyMapping binding) {
      if (binding == null || binding.isUnbound()) return false;
      InputConstants.Key key = InputConstants.getKey(binding.saveString());
      return key.getType() == InputConstants.Type.KEYSYM
         && key.getValue() >= GLFW.GLFW_KEY_SPACE && key.getValue() <= GLFW.GLFW_KEY_LAST
         && InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), key.getValue());
   }

   public void pollDirectMovement() {
      Minecraft mc = Minecraft.getInstance();
      if (!this.chatOpen && this.control != null) {
         double turnSpeed = 3.5;
         double arrowYaw = (InputConstants.isKeyDown(mc.getWindow(), GLFW.GLFW_KEY_RIGHT) ? turnSpeed : 0.0)
            - (InputConstants.isKeyDown(mc.getWindow(), GLFW.GLFW_KEY_LEFT) ? turnSpeed : 0.0);
         double arrowPitch = (InputConstants.isKeyDown(mc.getWindow(), GLFW.GLFW_KEY_DOWN) ? turnSpeed : 0.0)
            - (InputConstants.isKeyDown(mc.getWindow(), GLFW.GLFW_KEY_UP) ? turnSpeed : 0.0);
         if (arrowYaw != 0.0 || arrowPitch != 0.0) this.control.turn(arrowYaw, arrowPitch);
      }

      boolean f = false, b = false, l = false, r = false, jump = false, sneak = false, sprint = false;
      if (mc.options != null) {
         f = this.isBindingDown(mc.options.keyUp);
         b = this.isBindingDown(mc.options.keyDown);
         l = this.isBindingDown(mc.options.keyLeft);
         r = this.isBindingDown(mc.options.keyRight);
         jump = this.isBindingDown(mc.options.keyJump);
         sneak = this.isBindingDown(mc.options.keyShift);
         sprint = this.isBindingDown(mc.options.keySprint);
      }

      this.keyForward = f;
      this.keyBack = b;
      this.keyLeft = l;
      this.keyRight = r;
      this.keyJump = jump;
      this.keySneak = sneak;
      this.keySprint = sprint;
      boolean rawAttack = BotMouse.isLeftDown();
      boolean rawUse = BotMouse.isRightDown();
      // Пока кнопку, зажатую ещё до захвата курсора, не отпустят, ударом она не считается:
      // иначе бот «сам бьёт» по миру (и сбивает капчу) сразу при открытии экрана.
      if (!rawAttack) this.attackArmed = true;
      if (!rawUse) this.useArmed = true;
      boolean attackHeld = rawAttack && this.attackArmed;
      boolean useHeld = rawUse && this.useArmed;
      if (this.control != null) {
         this.control.attackHeld = attackHeld;
         this.control.useHeld = useHeld;
         this.control.setMovement(f, b, l, r, jump, sneak, sprint);
      }
   }

   @Override
   public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
      Minecraft mc = Minecraft.getInstance();
      BotClient botclient = this.ensureBound();
      boolean connected = botclient != null && botclient.getPhase() == BotPhase.PLAY && botclient.getWorld() != null;
      BotPlayer botplayer = botclient != null ? botclient.getPlayer() : null;
      AbstractContainerMenu screenhandler = botplayer != null ? this.currentUiHandler(botclient, botplayer) : null;
      boolean uiActive = screenhandler != null;
      if (this.control != null) {
         this.control.setUiScreenOpen(uiActive || this.chatOpen);
      }

      boolean shouldLock = connected && mc.isWindowActive() && !uiActive && !this.chatOpen;
      this.setCursorLocked(shouldLock);
      if (shouldLock) {
         this.pollDirectMovement();
      } else {
         this.clearMovementKeys();
      }

      uploadMaps(botclient);

      if (!connected) {
         context.fill(0, 0, this.width, this.height, -16119282);
         String s1 = "Бот не в игре";
         this.drawText(context, this.textRenderer, s1, (this.width - this.textRenderer.getWidth(s1)) / 2, this.height / 2 - 4, -1, true);
         String s2 = "Esc — назад";
         this.drawText(context, this.textRenderer, s2, (this.width - this.textRenderer.getWidth(s2)) / 2, this.height / 2 + 8, -6643542, true);
      } else {
         boolean rendered = this.view != null && this.view.drawBackground(mc.gameRenderer.mainRenderTarget());
         if (!rendered) {
            context.fill(0, 0, this.width, this.height, -16119282);
            String s = this.view != null && this.view.loggedRenderError
               ? "Ошибка отображения мира бота (см. latest.log)" : "Загрузка мира бота...";
            this.drawText(context, this.textRenderer, s, (this.width - this.textRenderer.getWidth(s)) / 2, this.height / 2 - 4, -1, true);
         }

         if (rendered && botplayer != null) {
            synchronized (botclient.getRenderStateLock()) {
               BotHud.render(context, botplayer);
               Objective sidebar = this.sidebarObjective(botclient.getPlayHandler());
               if (sidebar != null && !mc.gui.hud.isHidden()) {
                  ((HudScoreboardInvoker)mc.gui.hud).skadi$renderScoreboard(context, sidebar);
               }
            }
         }
         this.renderCaptchaMaps(context, botclient, botplayer);
         if (uiActive) {
            this.renderContainer(context, botplayer, screenhandler, mouseX, mouseY);
         } else {
            this.renderHud(context, botclient, botplayer);
            this.hoveredSlotCache = null;
            this.renderCrosshair(context);
         }

         this.renderTitle(context, botclient.getPlayHandler());
         this.renderTopBanner(context);
         this.renderChat(context, botclient);
         if (this.isTabDown() && !uiActive && !this.chatOpen) {
            this.renderTabList(context, botclient);
         }
      }

      super.extractRenderState(context, mouseX, mouseY, delta);
   }

   @Override
   public void extractBackground(GuiGraphicsExtractor context, int mouseX, int mouseY, float deltaTicks) {
   }

   public void renderTitle(GuiGraphicsExtractor context, BotPlayHandler handler) {
      if (handler != null && handler.titleReceivedTime != 0L) {
         long elapsed = System.currentTimeMillis() - handler.titleReceivedTime;
         long totalMs = handler.titleTotalTicks * 50L;
         if (elapsed <= totalMs) {
            float alpha = 1.0F;
            long fadeInMs = handler.titleFadeInTicks * 50L;
            long fadeOutMs = handler.titleFadeOutTicks * 50L;
            if (elapsed < fadeInMs && fadeInMs > 0L) {
               alpha = (float)elapsed / (float)fadeInMs;
            } else if (elapsed > totalMs - fadeOutMs && fadeOutMs > 0L) {
               alpha = (float)(totalMs - elapsed) / (float)fadeOutMs;
            }

            alpha = Mth.clamp(alpha, 0.0F, 1.0F);
            int a = (int)(alpha * 255.0F);
            if (a > 5) {
               int color = a << 24 | 16777215;
               if (handler.title != null) {
                  context.pose().pushMatrix();
                  float scale = 3.0F;
                  context.pose().scale(scale, scale);
                  int tw = this.textRenderer.getWidth(handler.title);
                  float x = (this.width / scale - tw) / 2.0F;
                  float y = this.height / scale / 2.0F - 25.0F;
                  this.drawText(context, this.textRenderer, handler.title, (int)x, (int)y, color, true);
                  context.pose().popMatrix();
               }

               if (handler.subtitle != null) {
                  context.pose().pushMatrix();
                  float scale = 1.5F;
                  context.pose().scale(scale, scale);
                  int sw = this.textRenderer.getWidth(handler.subtitle);
                  float x = (this.width / scale - sw) / 2.0F;
                  float y = this.height / scale / 2.0F - 4.0F;
                  this.drawText(context, this.textRenderer, handler.subtitle, (int)x, (int)y, color, true);
                  context.pose().popMatrix();
               }
            }
         }
      }
   }

   public AbstractContainerMenu currentUiHandler(BotClient var1, BotPlayer var2) {
      BotPlayHandler botplayhandler = var1.getPlayHandler();
      if (botplayhandler != null && botplayhandler.hasOpenScreen()) {
         this.inventoryOpen = false;
         return var2.containerMenu;
      } else {
         return this.inventoryOpen ? var2.inventoryMenu : null;
      }
   }

   public void renderCrosshair(GuiGraphicsExtractor context) {
      int cx = (this.width - 15) / 2;
      int cy = (this.height - 15) / 2;
      this.drawGuiTexture(context, RenderPipelines.CROSSHAIR, CROSSHAIR_TEXTURE, cx, cy, 15, 15);
   }

   public void renderHud(GuiGraphicsExtractor context, BotClient client, BotPlayer player) {
      if (player != null) {
         int cx = this.width / 2;
         int bY = this.height;
         this.drawGuiTexture(context, RenderPipelines.GUI_TEXTURED, HOTBAR_TEXTURE, cx - 91, bY - 22, 182, 22);
         int slot = player.getInventory().getSelectedSlot();
         this.drawGuiTexture(context, RenderPipelines.GUI_TEXTURED, HOTBAR_SELECTION_TEXTURE, cx - 91 - 1 + slot * 20, bY - 22 - 1, 24, 23);
         ItemStack offhand = player.getOffhandItem();
         if (!offhand.isEmpty()) {
            this.drawGuiTexture(context, RenderPipelines.GUI_TEXTURED, HOTBAR_OFFHAND_LEFT_TEXTURE, cx - 91 - 29, bY - 23, 29, 24);
         }

         int itemY = bY - 16 - 3;

         for (int i = 0; i < 9; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            int x = cx - 90 + i * 20 + 2;
            this.drawItem(context, stack, x, itemY);
            this.drawStackOverlay(context, this.textRenderer, stack, x, itemY);
         }

         if (!offhand.isEmpty()) {
            this.drawItem(context, offhand, cx - 91 - 26, itemY);
            this.drawStackOverlay(context, this.textRenderer, offhand, cx - 91 - 26, itemY);
         }

         int leftX = cx - 91;
         int rightX = cx + 91;
         int statusY = bY - 39;
         int health = Mth.ceil(player.getHealth());
         int maxHealthHalves = Mth.ceil(player.getMaxHealth() / 2.0F);

         for (int i = 0; i < Math.min(maxHealthHalves, 10); i++) {
            int hX = leftX + i * 8;
            this.drawGuiTexture(context, RenderPipelines.GUI_TEXTURED, HEART_CONTAINER_TEXTURE, hX, statusY, 9, 9);
            if (i * 2 + 1 < health) {
               this.drawGuiTexture(context, RenderPipelines.GUI_TEXTURED, HEART_FULL_TEXTURE, hX, statusY, 9, 9);
            } else if (i * 2 + 1 == health) {
               this.drawGuiTexture(context, RenderPipelines.GUI_TEXTURED, HEART_HALF_TEXTURE, hX, statusY, 9, 9);
            }
         }

         int food = player.getFoodData().getFoodLevel();

         for (int ix = 0; ix < 10; ix++) {
            int fX = rightX - ix * 8 - 9;
            this.drawGuiTexture(context, RenderPipelines.GUI_TEXTURED, FOOD_EMPTY_TEXTURE, fX, statusY, 9, 9);
            if (ix * 2 + 1 < food) {
               this.drawGuiTexture(context, RenderPipelines.GUI_TEXTURED, FOOD_FULL_TEXTURE, fX, statusY, 9, 9);
            } else if (ix * 2 + 1 == food) {
               this.drawGuiTexture(context, RenderPipelines.GUI_TEXTURED, FOOD_HALF_TEXTURE, fX, statusY, 9, 9);
            }
         }

         int armor = player.getArmorValue();
         if (armor > 0) {
            int aY = statusY - 10;

            for (int ixx = 0; ixx < 10; ixx++) {
               int aX = leftX + ixx * 8;
               if (ixx * 2 + 1 < armor) {
                  this.drawGuiTexture(context, RenderPipelines.GUI_TEXTURED, ARMOR_FULL_TEXTURE, aX, aY, 9, 9);
               } else if (ixx * 2 + 1 == armor) {
                  this.drawGuiTexture(context, RenderPipelines.GUI_TEXTURED, ARMOR_HALF_TEXTURE, aX, aY, 9, 9);
               } else {
                  this.drawGuiTexture(context, RenderPipelines.GUI_TEXTURED, ARMOR_EMPTY_TEXTURE, aX, aY, 9, 9);
               }
            }
         }

         int xpBarY = bY - 32 + 3;
         this.drawGuiTexture(context, RenderPipelines.GUI_TEXTURED, XP_BAR_BACKGROUND_TEXTURE, leftX, xpBarY, 182, 5);
         int xpW = (int)(player.experienceProgress * 183.0F);
         if (xpW > 0) {
            this.drawGuiTexture(context, RenderPipelines.GUI_TEXTURED, XP_BAR_PROGRESS_TEXTURE, 182, 5, 0, 0, leftX, xpBarY, xpW, 5);
         }

         if (player.experienceLevel > 0) {
            String lvl = String.valueOf(player.experienceLevel);
            int lvlX = (this.width - this.textRenderer.getWidth(lvl)) / 2;
            int lvlY = bY - 31 - 4;
            this.drawText(context, this.textRenderer, lvl, lvlX + 1, lvlY, -16777216, false);
            this.drawText(context, this.textRenderer, lvl, lvlX - 1, lvlY, -16777216, false);
            this.drawText(context, this.textRenderer, lvl, lvlX, lvlY + 1, -16777216, false);
            this.drawText(context, this.textRenderer, lvl, lvlX, lvlY - 1, -16777216, false);
            this.drawText(context, this.textRenderer, lvl, lvlX, lvlY, -8323296, false);
         }
      }
   }

   public void renderChat(GuiGraphicsExtractor context, BotClient client) {
      if (client != null) {
         List<ChatMessage> list = client.getChatLog();
         int chatX = 4;
         int maxLines = this.chatOpen ? 16 : 8;
         int maxChatW = Math.min(360, this.width - 20);
         List<FormattedCharSequence> allLines = new ArrayList<>();

         for (ChatMessage msg : list) {
            allLines.addAll(this.textRenderer.wrapLines(msg.text(), maxChatW));
         }

         int total = allLines.size();
         if (this.chatScrollLines > Math.max(0, total - maxLines)) {
            this.chatScrollLines = Math.max(0, total - maxLines);
         }

         int startIdx = Math.max(0, total - maxLines - this.chatScrollLines);
         int endIdx = Math.min(total, startIdx + maxLines);
         int chatY = this.height - (this.chatOpen ? 32 : 48);
         int renderedCount = endIdx - startIdx;

         for (int i = 0; i < renderedCount; i++) {
            FormattedCharSequence line = allLines.get(startIdx + i);
            int lineY = chatY - (renderedCount - 1 - i) * 10;
            context.fill(chatX - 2, lineY - 1, chatX + maxChatW + 4, lineY + 9, this.previewColor(this.chatOpen ? -1727395312 : 1711276032));
            this.drawText(context, this.textRenderer, line, chatX, lineY, -1, true);
         }

         if (this.chatOpen) {
            int inputY = this.height - 15;
            int accent = getAccent();
            context.fill(2, inputY - 3, this.width - 2, inputY + 12, -586544624);
            context.fill(2, inputY + 11, this.width - 2, inputY + 12, accent);
            String prefix = "> ";
            int prefixW = this.textRenderer.getWidth(prefix);
            this.drawText(context, this.textRenderer, prefix, 4, inputY, -5592406, false);
            if (this.chatSelectedAll && !this.chatInputText.isEmpty()) {
               int tw = this.textRenderer.getWidth(this.chatInputText);
               context.fill(4 + prefixW, inputY - 1, 4 + prefixW + tw, inputY + 9, 1711276032 | accent & 16777215);
            }

            this.drawText(context, this.textRenderer, this.chatInputText, 4 + prefixW, inputY, -1, true);
            if (this.boundClient != null) {
               BotChatHelper helper = this.boundClient.getModules().getModule(BotChatHelper.class);
               Long price = helper == null ? null : helper.salePricePreview(this.chatInputText);
               if (price != null) {
                  String formatted = BotText.formatPrice(price);
                  int previewWidth = this.textRenderer.getWidth(formatted) + 8;
                  context.fill(4, inputY - 19, 4 + previewWidth, inputY - 6, -602992360);
                  this.drawText(context, this.textRenderer, formatted, 8, inputY - 16, -657926, false);
               }
            }

            long time = System.currentTimeMillis();
            if (time / 500L % 2L == 0L) {
               int safePos = Mth.clamp(this.chatCursorPos, 0, this.chatInputText.length());
               int cursorX = 4 + prefixW + this.textRenderer.getWidth(this.chatInputText.substring(0, safePos));
               context.fill(cursorX, inputY - 1, cursorX + 1, inputY + 9, -1);
            }

            if (this.chatSendPending && this.chatSendTicket != null
                  && (!client.isJoined() || System.currentTimeMillis() - this.chatSendStarted > 5000L)
                  && this.chatSendTicket.compareAndSet(true, false)) {
               this.chatSendPending = false;
               this.chatError = "Не удалось отправить: бот отключён или не отвечает";
            }
            String status = this.chatSendPending ? "Отправка..." : this.chatError;
            if (!status.isEmpty()) {
               int statusWidth = this.textRenderer.getWidth(status) + 8;
               context.fill(4, inputY - 19, 4 + statusWidth, inputY - 6, -602992360);
               this.drawText(context, this.textRenderer, status, 8, inputY - 16, -1, true);
            }
            this.renderSuggestions(context);
         }
      }
   }

   public void renderContainer(GuiGraphicsExtractor context, BotPlayer player, AbstractContainerMenu handler, int mouseX, int mouseY) {
      BotControlScreen_ContainerLayout layout = this.resolveLayout(handler);
      int cX = (this.width - layout.width()) / 2;
      int cY = (this.height - layout.height()) / 2;
      if (handler instanceof ChestMenu generic) {
         int rows = generic.getRowCount();
         int topH = rows * 18 + 17;
         this.drawTexture(context, RenderPipelines.GUI_TEXTURED, layout.texture(), cX, cY, 0.0F, 0.0F, layout.width(), topH, 256, 256);
         this.drawTexture(context, RenderPipelines.GUI_TEXTURED, layout.texture(), cX, cY + topH, 0.0F, 126.0F, layout.width(), 96, 256, 256);
      } else {
         this.drawTexture(context, RenderPipelines.GUI_TEXTURED, layout.texture(), cX, cY, 0.0F, 0.0F, layout.width(), layout.height(), 256, 256);
      }

      if (handler instanceof InventoryMenu && player != null) {
         try {
            InventoryScreen.extractEntityInInventoryFollowsMouse(context, cX + 26, cY + 8, cX + 75, cY + 78, 30, 0.0625F, mouseX, mouseY, player);
         } catch (Throwable var18) {
            BotLog.swallow(var18);
         }
      }

      Slot hovered = null;

      for (Slot slot : handler.slots) {
         int sx = cX + slot.x;
         int sy = cY + slot.y;
         ItemStack stack = slot.getItem();
         if (!stack.isEmpty()) {
            this.drawItem(context, stack, sx, sy);
            this.drawStackOverlay(context, this.textRenderer, stack, sx, sy);
         }

         if (mouseX >= sx && mouseX < sx + 16 && mouseY >= sy && mouseY < sy + 16) {
            hovered = slot;
            context.fill(sx, sy, sx + 16, sy + 16, -2130706433);
         }
      }

      if (this.boundClient != null && this.boundClient.getPlayHandler() != null && handler != player.inventoryMenu) {
         this.drawText(context, this.textRenderer, this.boundClient.getPlayHandler().getCurrentScreenTitle(), cX + 8, cY + 6, -12566464, false);
      }

      this.hoveredSlotCache = hovered;
      if (hovered != null && !hovered.getItem().isEmpty()) {
         this.drawItemTooltip(context, this.textRenderer, hovered.getItem(), mouseX, mouseY);
      }

      ItemStack cursorStack = handler.getCarried();
      if (!cursorStack.isEmpty()) {
         this.drawItem(context, cursorStack, mouseX - 8, mouseY - 8);
         this.drawStackOverlay(context, this.textRenderer, cursorStack, mouseX - 8, mouseY - 8);
      }
   }

   public BotControlScreen_ContainerLayout resolveLayout(AbstractContainerMenu handler) {
      if (handler instanceof ChestMenu generic) {
         int rows = generic.getRowCount();
         return new BotControlScreen_ContainerLayout(GENERIC_54_TEXTURE, 176, 114 + rows * 18, rows, 8, false, true);
      } else if (handler instanceof ShulkerBoxMenu) {
         return new BotControlScreen_ContainerLayout(SHULKER_BOX_TEXTURE, 176, 166, 3, 8, false, true);
      } else if (handler instanceof HopperMenu) {
         return new BotControlScreen_ContainerLayout(HOPPER_TEXTURE, 176, 133, 1, 8, false, true);
      } else if (handler instanceof DispenserMenu) {
         return new BotControlScreen_ContainerLayout(DISPENSER_TEXTURE, 176, 166, 3, 8, true, true);
      } else if (handler instanceof BlastFurnaceMenu) {
         return new BotControlScreen_ContainerLayout(BLAST_FURNACE_TEXTURE, 176, 166, 0, 8, true, true);
      } else if (handler instanceof SmokerMenu) {
         return new BotControlScreen_ContainerLayout(SMOKER_TEXTURE, 176, 166, 0, 8, true, true);
      } else if (handler instanceof AbstractFurnaceMenu) {
         return new BotControlScreen_ContainerLayout(FURNACE_TEXTURE, 176, 166, 0, 8, true, true);
      } else {
         return handler instanceof CraftingMenu
            ? new BotControlScreen_ContainerLayout(CRAFTING_TABLE_TEXTURE, 176, 166, 0, 28, false, true)
            : new BotControlScreen_ContainerLayout(INVENTORY_TEXTURE, 176, 166, 0, 97, false, false);
      }
   }

   public void renderScoreboard(GuiGraphicsExtractor context, BotPlayHandler handler) {
      if (handler != null) {
         Scoreboard scoreboard = handler.getScoreboard();
         if (scoreboard != null) {
            Objective objective = scoreboard.getDisplayObjective(DisplaySlot.SIDEBAR);
            BotPlayer player = this.boundClient == null ? null : this.boundClient.getPlayer();
            PlayerTeam playerTeam = player == null ? null : scoreboard.getPlayersTeam(player.getScoreboardName());
            if (playerTeam != null && playerTeam.getColor().isPresent()) {
               Objective teamObjective = scoreboard.getDisplayObjective(playerTeam.getColor().get().displaySlot());
               if (teamObjective != null) {
                  objective = teamObjective;
               }
            }

            if (objective != null) {
               List<PlayerScoreEntry> entries = new ArrayList<>(scoreboard.listPlayerScores(objective));

               record ScoreboardLine(Component name, String score) {
               }

               entries.removeIf(PlayerScoreEntry::isHidden);
               if (!entries.isEmpty()) {
                  entries.sort(Comparator.comparing(PlayerScoreEntry::value).reversed().thenComparing(PlayerScoreEntry::owner, String.CASE_INSENSITIVE_ORDER));
                  if (entries.size() > 15) {
                     entries = entries.subList(0, 15);
                  }

                  Component title = objective.getDisplayName();
                  int titleWidth = this.textRenderer.getWidth(title);
                  int maxWidth = titleWidth;
                  List<ScoreboardLine> lines = new ArrayList<>();

                  for (PlayerScoreEntry entry : entries) {
                     PlayerTeam team = scoreboard.getPlayersTeam(entry.owner());
                     Component name = PlayerTeam.formatNameForTeam(team, entry.ownerName());
                     String scoreStr = String.valueOf(entry.value());
                     int w = this.textRenderer.getWidth(name) + this.textRenderer.getWidth(scoreStr) + 12;
                     maxWidth = Math.max(maxWidth, w);
                     lines.add(new ScoreboardLine(name, scoreStr));
                  }

                  int totalHeight = (lines.size() + 1) * 9 + 2;
                  int startY = (this.height - totalHeight) / 2;
                  int right = this.width - 3;
                  int left = right - maxWidth - 6;
                  context.fill(left, startY - 1, right, startY + 9, this.previewColor(1711276032));
                  this.drawText(context, this.textRenderer, title, left + (maxWidth + 6 - titleWidth) / 2, startY, -1, false);
                  int curY = startY + 10;

                  for (ScoreboardLine line : lines) {
                     context.fill(left, curY - 1, right, curY + 8, this.previewColor(1342177280));
                     this.drawText(context, this.textRenderer, line.name(), left + 3, curY, -1, false);
                     this.drawText(context, this.textRenderer, line.score(), right - 3 - this.textRenderer.getWidth(line.score()), curY, -43691, false);
                     curY += 9;
                  }
               }
            }
         }
      }
   }

   private Objective sidebarObjective(BotPlayHandler handler) {
      if (handler == null || this.boundClient == null) return null;
      Scoreboard scoreboard = handler.getScoreboard();
      BotPlayer player = this.boundClient.getPlayer();
      if (player != null) {
         PlayerTeam team = scoreboard.getPlayersTeam(player.getScoreboardName());
         if (team != null && team.getColor().isPresent()) {
            Objective objective = scoreboard.getDisplayObjective(team.getColor().get().displaySlot());
            if (objective != null) return objective;
         }
      }
      return scoreboard.getDisplayObjective(DisplaySlot.SIDEBAR);
   }

   public void renderTopBanner(GuiGraphicsExtractor context) {
      String text = "Переключиться с бота — ESC";
      if (this.boundClient != null) {
         String an = this.boundClient.getAnarchyString();
         String coins = this.boundClient.getCoinsString();
         if (coins != null) {
            an = an == null ? coins : an + " | " + coins;
         }

         if (an != null) {
            text = this.boundClient.getConfig().name() + " (" + an + ") | ESC - назад";
         } else {
            text = this.boundClient.getConfig().name() + " | ESC - назад";
         }
      }

      int textW = this.textRenderer.getWidth(text);
      int pillW = textW + 16;
      int pillH = 14;
      int pillX = (this.width - pillW) / 2;
      int pillY = 6;
      int accent = getAccent();
      context.fill(pillX, pillY, pillX + pillW, pillY + pillH, -1727395312);
      context.fill(pillX, pillY + pillH - 1, pillX + pillW, pillY + pillH, accent);
      this.drawText(context, this.textRenderer, text, pillX + 8, pillY + 3, -1, false);
   }

   private boolean isTabDown() {
      Minecraft mc = Minecraft.getInstance();
      if (InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), GLFW.GLFW_KEY_TAB)) {
         return true;
      } else {
         return mc.options != null && mc.options.keyPlayerList != null ? mc.options.keyPlayerList.isDown() : false;
      }
   }

   public void renderTabList(GuiGraphicsExtractor context, BotClient client) {
      BotPlayHandler handler = client.getPlayHandler();
      if (handler != null) {
         List<PlayerInfo> entries = new ArrayList<>();

         for (PlayerInfo entry : handler.getOnlinePlayers()) {
            if (entry != null && entry.getProfile() != null && entry.getProfile().name() != null) {
               entries.add(entry);
            }
         }

         if (!entries.isEmpty() || handler.playerListHeader != null || handler.playerListFooter != null) {
            entries.sort(
               Comparator.<PlayerInfo>comparingInt(e -> e.getGameMode() == GameType.SPECTATOR ? 1 : 0)
                  .thenComparing(e -> e.getTeam() != null ? e.getTeam().getName() : "")
                  .thenComparing(e -> e.getProfile().name(), String.CASE_INSENSITIVE_ORDER)
            );
            int count = entries.size();
            int maxRows = Math.max(10, (this.height - 100) / 10);
            int columns = Math.max(1, Math.min(4, (count + maxRows - 1) / maxRows));
            int rows = columns > 0 ? (count + columns - 1) / columns : 0;
            if (rows > maxRows) {
               rows = maxRows;
            }

            int maxNameWidth = 0;
            int maxPingWidth = 0;

            for (PlayerInfo entryx : entries) {
               Component name = entryx.getTabListDisplayName() != null
                  ? PlayerTeam.formatNameForTeam(entryx.getTeam(), entryx.getTabListDisplayName().copy())
                  : PlayerTeam.formatNameForTeam(entryx.getTeam(), Component.literal(entryx.getProfile().name()));
               maxNameWidth = Math.max(maxNameWidth, this.textRenderer.getWidth(name));
               int lat = entryx.getLatency();
               String latStr = lat >= 0 ? lat + "ms" : "-";
               maxPingWidth = Math.max(maxPingWidth, this.textRenderer.getWidth(latStr));
            }

            int colW = Math.max(90, 11 + maxNameWidth + 6 + maxPingWidth + 4);
            int gridW = columns * colW + (columns - 1) * 2;
            Component header = handler.playerListHeader;
            List<FormattedCharSequence> headerLines = header != null && !header.getString().isEmpty()
               ? this.textRenderer.wrapLines(header, Math.max(gridW, 200))
               : List.of();
            int headerH = headerLines.size() * (this.textRenderer.fontHeight + 1);
            Component footer = handler.playerListFooter;
            List<FormattedCharSequence> footerLines = footer != null && !footer.getString().isEmpty()
               ? this.textRenderer.wrapLines(footer, Math.max(gridW, 200))
               : List.of();
            int footerH = footerLines.size() * (this.textRenderer.fontHeight + 1);
            int maxLineW = gridW;

            for (FormattedCharSequence ot : headerLines) {
               maxLineW = Math.max(maxLineW, this.textRenderer.getWidth(ot));
            }

            for (FormattedCharSequence ot : footerLines) {
               maxLineW = Math.max(maxLineW, this.textRenderer.getWidth(ot));
            }

            int boxW = maxLineW + 12;
            int boxH = (headerH > 0 ? headerH + 3 : 0) + rows * 10 + (footerH > 0 ? footerH + 3 : 0) + 6;
            int boxX = (this.width - boxW) / 2;
            int boxY = 24;
            int accent = getAccent();
            context.fill(boxX, boxY, boxX + boxW, boxY + boxH, -2012607982);
            context.fill(boxX, boxY, boxX + boxW, boxY + 1, accent);
            int curY = boxY + 3;

            for (FormattedCharSequence line : headerLines) {
               int lineW = this.textRenderer.getWidth(line);
               int hx = boxX + (boxW - lineW) / 2;
               this.drawText(context, this.textRenderer, line, hx, curY, -1, true);
               curY += this.textRenderer.fontHeight + 1;
            }

            if (headerH > 0) {
               curY += 2;
            }

            int gridStartX = boxX + (boxW - gridW) / 2;

            for (int i = 0; i < count && i < columns * rows; i++) {
               int c = i / rows;
               int r = i % rows;
               int itemX = gridStartX + c * (colW + 2);
               int itemY = curY + r * 10;
               context.fill(itemX, itemY - 1, itemX + colW, itemY + 9, 855638016);
               PlayerInfo entryx = entries.get(i);

               try {
                  PlayerFaceExtractor.extractRenderState(context, entryx.getSkin(), itemX + 1, itemY, 8);
               } catch (Throwable var38) {
                  BotLog.swallow(var38);
               }

               Component name = entryx.getTabListDisplayName() != null
                  ? PlayerTeam.formatNameForTeam(entryx.getTeam(), entryx.getTabListDisplayName().copy())
                  : PlayerTeam.formatNameForTeam(entryx.getTeam(), Component.literal(entryx.getProfile().name()));
               this.drawText(context, this.textRenderer, name, itemX + 11, itemY, -1, false);
               int lat = entryx.getLatency();
               String latStr = lat >= 0 ? lat + "ms" : "-";
               int latColor = lat < 0 ? -5592406 : (lat < 150 ? -11141291 : (lat < 300 ? -171 : -43691));
               int pingX = itemX + colW - 2 - this.textRenderer.getWidth(latStr);
               this.drawText(context, this.textRenderer, latStr, pingX, itemY, latColor, false);
            }

            if (footerH > 0) {
               int fy = curY + rows * 10 + 2;

               for (FormattedCharSequence line : footerLines) {
                  int lineW = this.textRenderer.getWidth(line);
                  int fx = boxX + (boxW - lineW) / 2;
                  this.drawText(context, this.textRenderer, line, fx, fy, -3355444, true);
                  fy += this.textRenderer.fontHeight + 1;
               }
            }
         }
      }
   }

   public void openChat(String initial) {
      this.chatOpen = true;
      this.chatError = "";
      this.chatInputText = initial != null ? initial : "";
      this.chatCursorPos = this.chatInputText.length();
      this.chatSelectedAll = false;
      this.messageHistoryIndex = -1;
      this.chatLastMessage = "";
      this.justOpenedChat = true;
      this.clearMovementKeys();
      this.updateSuggestions();
   }

   public void closeChat() {
      this.chatOpen = false;
      this.chatError = "";
      this.chatInputText = "";
      this.chatCursorPos = 0;
      this.chatSelectedAll = false;
      this.messageHistoryIndex = -1;
      this.justOpenedChat = false;
      this.currentSuggestions = null;
      this.selectedSuggestionIndex = -1;
      this.suggestionScrollOffset = 0;
   }

   public void updateSuggestions() {
      if (this.chatOpen && this.chatInputText != null && (this.chatInputText.startsWith("/") || this.chatInputText.startsWith("."))) {
         if (this.chatInputText.startsWith(".")) {
            this.currentSuggestions = null;
            this.selectedSuggestionIndex = -1;
         } else {
            BotClient client = this.boundClient;
            if (client != null && client.getPlayHandler() != null) {
               BotPlayHandler playHandler = client.getPlayHandler();
               BotCommandSource source = playHandler.getCommandSource();
               if (source != null) {
                  source.onSuggestionsReceived = suggestions -> {
                     this.currentSuggestions = suggestions;
                     if (suggestions != null && !suggestions.isEmpty()) {
                        if (this.selectedSuggestionIndex < 0 || this.selectedSuggestionIndex >= suggestions.getList().size()) {
                           this.selectedSuggestionIndex = 0;
                        }
                     } else {
                        this.selectedSuggestionIndex = -1;
                     }
                  };
                  source.requestSuggestions(this.chatInputText);
               }
            }
         }
      } else {
         this.currentSuggestions = null;
         this.selectedSuggestionIndex = -1;
         this.suggestionScrollOffset = 0;
      }
   }

   public void applySelectedSuggestion() {
      if (this.currentSuggestions != null && !this.currentSuggestions.isEmpty() && this.selectedSuggestionIndex >= 0) {
         List<Suggestion> list = this.currentSuggestions.getList();
         if (this.selectedSuggestionIndex < list.size()) {
            Suggestion s = list.get(this.selectedSuggestionIndex);
            String applied = s.apply(this.chatInputText);
            if (!applied.endsWith(" ")) {
               applied = applied + " ";
            }

            this.chatInputText = applied;
            this.chatCursorPos = this.chatInputText.length();
            this.chatSelectedAll = false;
            this.updateSuggestions();
         }
      }
   }

   public void renderSuggestions(GuiGraphicsExtractor context) {
      if (this.chatOpen && this.currentSuggestions != null && !this.currentSuggestions.isEmpty()) {
         List<Suggestion> list = this.currentSuggestions.getList();
         if (!list.isEmpty()) {
            int sugStart = this.currentSuggestions.getRange().getStart();
            String prefix = "> ";
            int prefixW = this.textRenderer.getWidth(prefix);
            int clampedStart = Mth.clamp(sugStart, 0, this.chatInputText.length());
            int startX = 4 + prefixW + this.textRenderer.getWidth(this.chatInputText.substring(0, clampedStart));
            int maxItemW = 80;

            for (Suggestion s : list) {
               String label = s.getText();
               if (s.getTooltip() != null) {
                  label = label + " - " + s.getTooltip().getString();
               }

               maxItemW = Math.max(maxItemW, this.textRenderer.getWidth(label) + 12);
            }

            int boxW = Math.min(maxItemW, this.width - 10);
            int boxX = Mth.clamp(startX - 2, 4, this.width - boxW - 4);
            int maxVisible = Math.min(10, list.size());
            int boxH = maxVisible * 12 + 4;
            int inputY = this.height - 15;
            int boxY = inputY - 4 - boxH;
            if (this.selectedSuggestionIndex >= 0) {
               if (this.selectedSuggestionIndex < this.suggestionScrollOffset) {
                  this.suggestionScrollOffset = this.selectedSuggestionIndex;
               } else if (this.selectedSuggestionIndex >= this.suggestionScrollOffset + maxVisible) {
                  this.suggestionScrollOffset = this.selectedSuggestionIndex - maxVisible + 1;
               }
            }

            this.suggestionScrollOffset = Mth.clamp(this.suggestionScrollOffset, 0, Math.max(0, list.size() - maxVisible));
            context.fill(boxX, boxY, boxX + boxW, boxY + boxH, -301133542);
            context.fill(boxX, boxY, boxX + boxW, boxY + 1, 1442840575);
            context.fill(boxX, boxY + boxH - 1, boxX + boxW, boxY + boxH, 1442840575);
            context.fill(boxX, boxY, boxX + 1, boxY + boxH, 1442840575);
            context.fill(boxX + boxW - 1, boxY, boxX + boxW, boxY + boxH, 1442840575);

            for (int i = 0; i < maxVisible; i++) {
               int idx = this.suggestionScrollOffset + i;
               if (idx >= list.size()) {
                  break;
               }

               Suggestion s = list.get(idx);
               int itemY = boxY + 2 + i * 12;
               boolean isSel = idx == this.selectedSuggestionIndex;
               if (isSel) {
                  int accent = getAccent();
                  context.fill(boxX + 2, itemY, boxX + boxW - 2, itemY + 12, 1711276032 | accent & 16777215);
               }

               String txt = s.getText();
               int col = isSel ? -1 : -2236963;
               this.drawText(context, this.textRenderer, txt, boxX + 4, itemY + 2, col, true);
               if (s.getTooltip() != null) {
                  String tt = " - " + s.getTooltip().getString();
                  int txtW = this.textRenderer.getWidth(txt);
                  this.drawText(context, this.textRenderer, tt, boxX + 4 + txtW, itemY + 2, -5592406, false);
               }
            }
         }
      }
   }

   private String getClipboard() {
      try {
         return Minecraft.getInstance().keyboardHandler.getClipboard();
      } catch (Exception var2) {
         return "";
      }
   }

   private void setClipboard(String str) {
      if (str != null) {
         try {
            Minecraft.getInstance().keyboardHandler.setClipboard(str);
         } catch (Exception var3) {
         }
      }
   }

   public void clearMovementKeys() {
      this.keyForward = this.keyBack = this.keyLeft = this.keyRight = this.keyJump = this.keySneak = this.keySprint = false;
      if (this.control != null) {
         this.control.setMovement(false, false, false, false, false, false, false);
      }
   }

   public boolean updateMovementKey(int keyCode, boolean pressed) {
      boolean handled = true;
      if (keyCode == GLFW.GLFW_KEY_W) {
         this.keyForward = pressed;
      } else if (keyCode == GLFW.GLFW_KEY_S) {
         this.keyBack = pressed;
      } else if (keyCode == GLFW.GLFW_KEY_A) {
         this.keyLeft = pressed;
      } else if (keyCode == GLFW.GLFW_KEY_D) {
         this.keyRight = pressed;
      } else if (keyCode == GLFW.GLFW_KEY_SPACE) {
         this.keyJump = pressed;
      } else if (keyCode == GLFW.GLFW_KEY_LEFT_SHIFT) {
         this.keySneak = pressed;
      } else if (keyCode == GLFW.GLFW_KEY_LEFT_CONTROL) {
         this.keySprint = pressed;
      } else {
         handled = false;
      }

      if (handled && this.control != null) {
         this.control.setMovement(this.keyForward, this.keyBack, this.keyLeft, this.keyRight, this.keyJump, this.keySneak, this.keySprint);
      }

      return handled;
   }

   @Override
   public boolean keyPressed(KeyEvent input) {
      int keyCode = input.key();
      dbgKeyCount++;
      dbgLastKey = keyCode;
      BotClient botclient = this.boundClient;
      boolean hasScreen = botclient != null && botclient.getPlayHandler() != null && botclient.getPlayHandler().hasOpenScreen();
      if (this.chatOpen) {
         this.justOpenedChat = false;
         if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            if (this.currentSuggestions != null && !this.currentSuggestions.isEmpty()) {
               this.currentSuggestions = null;
               this.selectedSuggestionIndex = -1;
               return true;
            } else {
               this.closeChat();
               return true;
            }
         } else if (keyCode == GLFW.GLFW_KEY_TAB && this.currentSuggestions != null && !this.currentSuggestions.isEmpty()) {
            this.applySelectedSuggestion();
            return true;
         } else if (!isChatSubmitKey(keyCode)) {
            if (this.isControlDown()) {
               if (keyCode == GLFW.GLFW_KEY_A) {
                  this.chatSelectedAll = true;
                  return true;
               }

               if (keyCode == GLFW.GLFW_KEY_C) {
                  this.setClipboard(this.chatInputText);
                  return true;
               }

               if (keyCode == GLFW.GLFW_KEY_X) {
                  this.setClipboard(this.chatInputText);
                  this.chatInputText = "";
                  this.chatCursorPos = 0;
                  this.chatSelectedAll = false;
                  this.updateSuggestions();
                  return true;
               }

               if (keyCode == GLFW.GLFW_KEY_V) {
                  String clip = this.getClipboard();
                  if (clip != null) {
                     clip = clip.replace("\r", "").replace("\n", "");
                     if (this.chatSelectedAll) {
                        this.chatInputText = clip;
                        this.chatCursorPos = this.chatInputText.length();
                        this.chatSelectedAll = false;
                     } else {
                        int pos = Mth.clamp(this.chatCursorPos, 0, this.chatInputText.length());
                        this.chatInputText = this.chatInputText.substring(0, pos) + clip + this.chatInputText.substring(pos);
                        this.chatCursorPos = pos + clip.length();
                     }

                     this.updateSuggestions();
                  }

                  return true;
               }
            }

            if (keyCode == GLFW.GLFW_KEY_BACKSPACE) {
               if (this.chatSelectedAll) {
                  this.chatInputText = "";
                  this.chatCursorPos = 0;
                  this.chatSelectedAll = false;
               } else if (this.chatCursorPos > 0 && !this.chatInputText.isEmpty()) {
                  int pos = Mth.clamp(this.chatCursorPos, 1, this.chatInputText.length());
                  this.chatInputText = this.chatInputText.substring(0, pos - 1) + this.chatInputText.substring(pos);
                  this.chatCursorPos = pos - 1;
               }

               this.updateSuggestions();
               return true;
            } else if (keyCode == GLFW.GLFW_KEY_DELETE) {
               if (this.chatSelectedAll) {
                  this.chatInputText = "";
                  this.chatCursorPos = 0;
                  this.chatSelectedAll = false;
               } else if (this.chatCursorPos < this.chatInputText.length()) {
                  int pos = Mth.clamp(this.chatCursorPos, 0, this.chatInputText.length() - 1);
                  this.chatInputText = this.chatInputText.substring(0, pos) + this.chatInputText.substring(pos + 1);
               }

               this.updateSuggestions();
               return true;
            } else if (keyCode == GLFW.GLFW_KEY_LEFT) {
               this.chatSelectedAll = false;
               if (this.chatCursorPos > 0) {
                  this.chatCursorPos--;
               }

               return true;
            } else if (keyCode == GLFW.GLFW_KEY_RIGHT) {
               this.chatSelectedAll = false;
               if (this.chatCursorPos < this.chatInputText.length()) {
                  this.chatCursorPos++;
               }

               return true;
            } else if (keyCode == GLFW.GLFW_KEY_HOME) {
               this.chatSelectedAll = false;
               this.chatCursorPos = 0;
               return true;
            } else if (keyCode == GLFW.GLFW_KEY_END) {
               this.chatSelectedAll = false;
               this.chatCursorPos = this.chatInputText.length();
               return true;
            } else if (keyCode == GLFW.GLFW_KEY_UP) {
               if (this.currentSuggestions != null && !this.currentSuggestions.isEmpty()) {
                  int count = this.currentSuggestions.getList().size();
                  this.selectedSuggestionIndex = (this.selectedSuggestionIndex - 1 + count) % count;
                  return true;
               } else {
                  List<String> sent = botclient != null ? botclient.getSentMessages() : List.of();
                  if (!sent.isEmpty()) {
                     if (this.messageHistoryIndex == -1) {
                        this.chatLastMessage = this.chatInputText;
                        this.messageHistoryIndex = sent.size() - 1;
                     } else if (this.messageHistoryIndex > 0) {
                        this.messageHistoryIndex--;
                     }

                     this.chatInputText = sent.get(this.messageHistoryIndex);
                     this.chatCursorPos = this.chatInputText.length();
                     this.chatSelectedAll = false;
                     this.updateSuggestions();
                  }

                  return true;
               }
            } else if (keyCode == GLFW.GLFW_KEY_DOWN) {
               if (this.currentSuggestions != null && !this.currentSuggestions.isEmpty()) {
                  int count = this.currentSuggestions.getList().size();
                  this.selectedSuggestionIndex = (this.selectedSuggestionIndex + 1) % count;
                  return true;
               } else {
                  List<String> sent = botclient != null ? botclient.getSentMessages() : List.of();
                  if (this.messageHistoryIndex != -1) {
                     if (this.messageHistoryIndex < sent.size() - 1) {
                        this.messageHistoryIndex++;
                        this.chatInputText = sent.get(this.messageHistoryIndex);
                     } else {
                        this.messageHistoryIndex = -1;
                        this.chatInputText = this.chatLastMessage;
                     }

                     this.chatCursorPos = this.chatInputText.length();
                     this.chatSelectedAll = false;
                     this.updateSuggestions();
                  }

                  return true;
               }
            } else if (keyCode == GLFW.GLFW_KEY_PAGE_UP) {
               this.chatScrollLines += 8;
               return true;
            } else if (keyCode == GLFW.GLFW_KEY_PAGE_DOWN) {
               this.chatScrollLines = Math.max(0, this.chatScrollLines - 8);
               return true;
            } else {
               return true;
            }
         } else {
            this.submitChat(botclient);
            return true;
         }
      } else if (keyCode == GLFW.GLFW_KEY_T) {
         this.openChat("");
         return true;
      } else if (keyCode == GLFW.GLFW_KEY_SLASH) {
         this.openChat("/");
         return true;
      } else if (!isChatSubmitKey(keyCode)) {
         Minecraft mcInstance = Minecraft.getInstance();
         if (mcInstance.options != null && mcInstance.options.keyChat.matches(input)) {
            this.openChat("");
            return true;
         } else {
            if (mcInstance.options != null ? mcInstance.options.keyTogglePerspective.matches(input) : keyCode == GLFW.GLFW_KEY_F5) {
               if (this.view != null) {
                  this.view.perspective = (this.view.perspective + 1) % 3;
               }

               return true;
            } else {
               if (this.uiOpen() && this.control != null) {
                  Slot slot = this.hoveredSlotCache;
                  if (slot != null) {
                     if (this.isDropKey(input) && !slot.getItem().isEmpty()) {
                        boolean ctrl = (input.modifiers() & GLFW.GLFW_MOD_CONTROL) != 0 || this.isControlDown();
                        int button = ctrl ? 1 : 0;
                        this.control.handleContainerInput(slot.index, button, ContainerInput.THROW);
                        return true;
                     }

                     Minecraft mc = Minecraft.getInstance();
                     int hotbarSlot = -1;
                     if (mc.options != null && mc.options.keyHotbarSlots != null) {
                        for (int i = 0; i < mc.options.keyHotbarSlots.length && i < 9; i++) {
                           if (mc.options.keyHotbarSlots[i].matches(input)) {
                              hotbarSlot = i;
                              break;
                           }
                        }
                     }

                     if (hotbarSlot != -1) {
                        this.control.handleContainerInput(slot.index, hotbarSlot, ContainerInput.SWAP);
                        return true;
                     }

                     if (mc.options != null ? mc.options.keySwapOffhand.matches(input) : keyCode == GLFW.GLFW_KEY_F) {
                        this.control.handleContainerInput(slot.index, 40, ContainerInput.SWAP);
                        return true;
                     }
                  }
               }

               if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                  if (hasScreen && this.control != null) {
                     this.control.closeScreen();
                     return true;
                  } else if (this.inventoryOpen) {
                     this.inventoryOpen = false;
                     if (this.control != null) {
                        this.control.closeScreen();
                     }

                     return true;
                  } else {
                     // в Brokke здесь открывался список ботов в ClickGUI; у нас экран просто закрывается
                     Minecraft.getInstance().setScreenAndShow(null);
                     return true;
                  }
               } else if (mcInstance.options != null ? mcInstance.options.keyInventory.matches(input) : keyCode == GLFW.GLFW_KEY_E) {
                  if (this.control != null) {
                     if (hasScreen) {
                        this.control.closeScreen();
                     } else if (this.inventoryOpen) {
                        this.inventoryOpen = false;
                        this.control.closeScreen();
                     } else {
                        this.inventoryOpen = true;
                     }
                  }

                  return true;
               } else {
                  if (this.control != null && !this.uiOpen()) {
                     int hotbarSlot = this.hotbarSlot(input);
                     if (hotbarSlot >= 0) {
                        this.wheelSlot = hotbarSlot;
                        this.control.requestSlot(this.wheelSlot);
                        if (this.view != null && this.view.heldItem != null) {
                           this.view.heldItem.resetEquipProgress(InteractionHand.MAIN_HAND);
                        }

                        return true;
                     }

                     if (this.isDropKey(input)) {
                        boolean ctrl = (input.modifiers() & GLFW.GLFW_MOD_CONTROL) != 0 || this.isControlDown();
                        this.control.requestDrop(ctrl);
                        return true;
                     }

                     if (mcInstance.options != null ? mcInstance.options.keySwapOffhand.matches(input) : keyCode == GLFW.GLFW_KEY_F) {
                        this.control.requestSwapHands();
                        return true;
                     }

                  }

                  return this.updateMovementKey(keyCode, true) ? true : super.keyPressed(input);
               }
            }
         }
      } else {
         this.openChat("");
         this.justOpenedChat = false;
         return true;
      }
   }

   public static boolean isChatSubmitKey(int keyCode) {
      return keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER;
   }

   private void submitChat(BotClient bot) {
      if (this.chatSendPending) return;
      String input = this.chatInputText.trim();
      if (input.isEmpty()) { this.closeChat(); return; }
      if (bot == null) { this.chatError = "Бот не подключён"; return; }
      BotChatHelper helper = bot.getModules().getModule(BotChatHelper.class);
      String message = helper == null ? input : helper.message(input);
      if (message.startsWith(".")) {
         bot.addSentMessage(message);
         bot.systemMessage("§b" + message);
         DimasikClient.m_9057().m_9049().m_2809().m_6134(message);
         this.closeChat();
         return;
      }
      BotConnection connection = bot.getConnection();
      if (!bot.isJoined() || connection == null || !connection.isOpen() || bot.getPlayHandler() == null) {
         this.chatError = "Бот не в сети — текст сохранён";
         return;
      }
      if (BotAttach.isAttached(bot)) {
         var bridge = BotAttach.getActive();
         var listener = Minecraft.getInstance().getConnection();
         if (bridge == null || listener == null || bridge.listener != listener || !bridge.isConnected()) {
            this.chatError = "Соединение бота недоступно — текст сохранён";
            return;
         }
         try {
            if (message.startsWith("/")) listener.sendCommand(message.substring(1));
            else listener.sendChat(message);
            bot.addSentMessage(message);
            bot.systemMessage("§r" + message);
            this.closeChat();
         } catch (RuntimeException e) {
            this.chatError = "Не удалось отправить — текст сохранён";
         }
         return;
      }
      this.chatError = "";
      this.chatSendPending = true;
      this.chatSendStarted = System.currentTimeMillis();
      AtomicBoolean ticket = new AtomicBoolean(true);
      this.chatSendTicket = ticket;
      try {
         bot.execute(() -> {
            if (!ticket.compareAndSet(true, false)) return;
            boolean sent = false;
            try {
               BotConnection active = bot.getConnection();
               var handler = bot.getPlayHandler();
               if (bot.isJoined() && active != null && active.isOpen() && handler != null
                     && active.getPacketListener() == handler && (active.bridge == null || active.bridge.closed)) {
                  sent = bot.sendChat(message);
                  if (sent) {
                     bot.addSentMessage(message);
                     bot.systemMessage("§r" + message);
                  }
               }
            } catch (RuntimeException e) {
               BotLog.swallow(e);
            }
            boolean result = sent;
            Minecraft.getInstance().execute(() -> {
               if (this.chatSendTicket != ticket) return;
               this.chatSendPending = false;
               this.chatSendTicket = null;
               if (result) {
                  if (this.chatOpen && this.chatInputText.trim().equals(input)) this.closeChat();
               } else if (this.chatOpen) {
                  this.chatError = "Не удалось отправить — текст сохранён";
               }
            });
         });
      } catch (RuntimeException e) {
         ticket.set(false);
         this.chatSendPending = false;
         this.chatSendTicket = null;
         this.chatError = "Не удалось отправить — текст сохранён";
      }
   }

   private int hotbarSlot(KeyEvent input) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.options != null && mc.options.keyHotbarSlots != null) {
         for (int i = 0; i < mc.options.keyHotbarSlots.length && i < 9; i++) {
            if (mc.options.keyHotbarSlots[i].matches(input)) return i;
         }
         return -1;
      }
      return input.key() >= GLFW.GLFW_KEY_1 && input.key() <= GLFW.GLFW_KEY_9 ? input.key() - GLFW.GLFW_KEY_1 : -1;
   }

   private boolean isShiftDown() {
      return InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), GLFW.GLFW_KEY_LEFT_SHIFT)
         || InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), GLFW.GLFW_KEY_RIGHT_SHIFT);
   }

   private boolean isControlDown() {
      return InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), GLFW.GLFW_KEY_LEFT_CONTROL)
         || InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), GLFW.GLFW_KEY_RIGHT_CONTROL);
   }

   private boolean isDropKey(KeyEvent input) {
      Minecraft mc = Minecraft.getInstance();
      return mc.options != null ? mc.options.keyDrop.matches(input) : input.key() == GLFW.GLFW_KEY_Q;
   }

   @Override
   public boolean keyReleased(KeyEvent input) {
      return this.updateMovementKey(input.key(), false) ? true : super.keyReleased(input);
   }

   @Override
   public boolean charTyped(CharacterEvent input) {
      dbgCharCount++;
      if (!this.chatOpen) {
         return super.charTyped(input);
      } else {
         String str = input.codepointAsString();
         if (this.justOpenedChat) {
            this.justOpenedChat = false;
            if (str.equalsIgnoreCase("t") || str.equals("/")) {
               return true;
            }
         }

         if (!input.isAllowedChatCharacter()) {
            return false;
         } else {
            if (this.chatSelectedAll) {
               this.chatInputText = str;
               this.chatCursorPos = this.chatInputText.length();
               this.chatSelectedAll = false;
            } else {
               int pos = Mth.clamp(this.chatCursorPos, 0, this.chatInputText.length());
               this.chatInputText = this.chatInputText.substring(0, pos) + str + this.chatInputText.substring(pos);
               this.chatCursorPos = pos + str.length();
            }

            this.updateSuggestions();
            return true;
         }
      }
   }

   @Override
   public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
      double mx = click.x();
      double my = click.y();
      int button = click.button();
      if (this.chatOpen || !(my >= this.height - 28) && (!(mx >= 4.0) || !(mx <= 360.0) || !(my >= this.height - 60))) {
         if (this.chatOpen && this.currentSuggestions != null && !this.currentSuggestions.isEmpty()) {
            List<Suggestion> list = this.currentSuggestions.getList();
            int sugStart = this.currentSuggestions.getRange().getStart();
            String prefix = "> ";
            int prefixW = this.font.width(prefix);
            int clampedStart = Mth.clamp(sugStart, 0, this.chatInputText.length());
            int startX = 4 + prefixW + this.font.width(this.chatInputText.substring(0, clampedStart));
            int maxItemW = 80;

            for (Suggestion s : list) {
               String label = s.getText();
               if (s.getTooltip() != null) {
                  label = label + " - " + s.getTooltip().getString();
               }

               maxItemW = Math.max(maxItemW, this.font.width(label) + 12);
            }

            int boxW = Math.min(maxItemW, this.width - 10);
            int boxX = Mth.clamp(startX - 2, 4, this.width - boxW - 4);
            int maxVisible = Math.min(10, list.size());
            int boxH = maxVisible * 12 + 4;
            int inputY = this.height - 15;
            int boxY = inputY - 4 - boxH;
            if (mx >= boxX && mx < boxX + boxW && my >= boxY && my < boxY + boxH) {
               int idx = (int)((my - boxY - 2.0) / 12.0) + this.suggestionScrollOffset;
               if (idx >= 0 && idx < list.size()) {
                  this.selectedSuggestionIndex = idx;
                  this.applySelectedSuggestion();
                  return true;
               }
            }
         }

         if (this.uiOpen() && this.control != null) {
            Slot slot = this.hoveredSlotCache;
            if (slot != null) {
               ContainerInput actionType = this.isShiftDown() ? ContainerInput.QUICK_MOVE : (doubled ? ContainerInput.PICKUP_ALL : ContainerInput.PICKUP);
               this.control.handleContainerInput(slot.index, button, actionType);
               return true;
            }

            BotClient botclient = this.boundClient;
            BotPlayer botplayer = botclient != null ? botclient.getPlayer() : null;
            AbstractContainerMenu screenhandler = botplayer != null ? this.currentUiHandler(botclient, botplayer) : null;
            if (screenhandler != null && !screenhandler.getCarried().isEmpty()) {
               BotControlScreen_ContainerLayout layout = this.resolveLayout(screenhandler);
               int cX = (this.width - layout.width()) / 2;
               int cY = (this.height - layout.height()) / 2;
               boolean outside = mx < cX || my < cY || mx >= cX + layout.width() || my >= cY + layout.height();
               if (outside) {
                  this.control.handleContainerInput(-999, button, ContainerInput.PICKUP);
                  return true;
               }
            }
         }

         if (!this.uiOpen() && !this.chatOpen && this.control != null) {
            this.setCursorLocked(true);
            if (button == 0) {
               this.control.pressAttack();
            } else if (button == 1) {
               this.control.pressUse();
            }

            return true;
         } else {
            return super.mouseClicked(click, doubled);
         }
      } else {
         this.openChat("");
         this.justOpenedChat = false;
         return true;
      }
   }

   @Override
   public boolean mouseDragged(MouseButtonEvent click, double deltaX, double deltaY) {
      if (this.cursorLocked && !this.chatOpen && !this.uiOpen()) return true;
      return super.mouseDragged(click, deltaX, deltaY);
   }

   @Override
   public boolean mouseReleased(MouseButtonEvent click) {
      if (this.uiOpen() && this.control != null) {
         BotClient botclient = this.boundClient;
         BotPlayer botplayer = botclient != null ? botclient.getPlayer() : null;
         AbstractContainerMenu screenhandler = botplayer != null ? this.currentUiHandler(botclient, botplayer) : null;
         if (screenhandler != null && !screenhandler.getCarried().isEmpty()) {
            BotControlScreen_ContainerLayout layout = this.resolveLayout(screenhandler);
            int cX = (this.width - layout.width()) / 2;
            int cY = (this.height - layout.height()) / 2;
            boolean outside = click.x() < cX || click.y() < cY || click.x() >= cX + layout.width() || click.y() >= cY + layout.height();
            if (outside) {
               this.control.handleContainerInput(-999, click.button(), ContainerInput.PICKUP);
               return true;
            }
         }
      }

      if (this.control != null) {
         if (click.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT) this.control.releaseAttack();
         else if (click.button() == GLFW.GLFW_MOUSE_BUTTON_RIGHT) this.control.releaseUse();
      }

      return super.mouseReleased(click);
   }

   @Override
   public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
      if (this.chatOpen && verticalAmount != 0.0) {
         if (this.currentSuggestions != null && !this.currentSuggestions.isEmpty()) {
            this.suggestionScrollOffset = Mth.clamp(
               this.suggestionScrollOffset - (int)verticalAmount, 0, Math.max(0, this.currentSuggestions.getList().size() - 10)
            );
            return true;
         } else {
            this.chatScrollLines = Math.max(0, this.chatScrollLines + (int)(verticalAmount * 2.0));
            return true;
         }
      } else if (this.control != null && !this.uiOpen() && !this.chatOpen && verticalAmount != 0.0) {
         int dir = verticalAmount > 0.0 ? -1 : 1;
         int cur = this.boundClient != null && this.boundClient.getPlayer() != null ? this.boundClient.getPlayer().getInventory().getSelectedSlot() : 0;
         int next = Math.floorMod(cur + dir, 9);
         this.control.requestSlot(next);
         if (this.view != null && this.view.heldItem != null) {
            this.view.heldItem.resetEquipProgress(InteractionHand.MAIN_HAND);
         }

         return true;
      } else {
         return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
      }
   }

   public void renderCaptchaMaps(GuiGraphicsExtractor context, BotClient botclient, BotPlayer botplayer) {
      if (botclient != null && botplayer != null && botclient.getWorld() != null) {
         Minecraft mc = Minecraft.getInstance();
         List<ItemFrame> frames = new ArrayList<>();

         try {
            for (Entity entity : botclient.getWorld().entitiesForRendering()) {
               if (entity instanceof ItemFrame frame && !frame.isRemoved() && frame.distanceToSqr(botplayer) <= 576.0) {
                  ItemStack stack = frame.getItem();
                  if (!stack.isEmpty() && frame.getFramedMapId(stack) != null) {
                     frames.add(frame);
                  }
               }
            }
         } catch (Throwable var29) {
            return;
         }

         if (!frames.isEmpty()) {
            Map<Direction, Integer> counts = new EnumMap<>(Direction.class);

            for (ItemFrame framex : frames) {
               counts.merge(framex.getDirection(), 1, Integer::sum);
            }

            Direction facing = counts.entrySet().stream().max(Entry.comparingByValue()).get().getKey();
            int minA = Integer.MAX_VALUE;
            int maxA = Integer.MIN_VALUE;
            int minY = Integer.MAX_VALUE;
            int maxY = Integer.MIN_VALUE;
            List<ItemFrame> wall = new ArrayList<>();

            for (ItemFrame framex : frames) {
               if (framex.getDirection() == facing) {
                  wall.add(framex);
                  BlockPos pos = framex.getPos();
                  int a = facing.getAxis() == Axis.Z ? pos.getX() : pos.getZ();
                  minA = Math.min(minA, a);
                  maxA = Math.max(maxA, a);
                  minY = Math.min(minY, pos.getY());
                  maxY = Math.max(maxY, pos.getY());
               }
            }

            boolean reverse = facing == Direction.NORTH || facing == Direction.EAST;
            int cols = maxA - minA + 1;
            int rows = maxY - minY + 1;
            if (cols <= 16 && rows <= 16) {
               List<BotControlScreen.CaptchaCell> cells = new ArrayList<>();

               for (ItemFrame framexx : wall) {
                  ItemStack stack = framexx.getItem();
                  MapId mapId = framexx.getFramedMapId(stack);
                  MapItemSavedData data = botclient.getWorld().getMapData(mapId);
                  if (data != null) {
                     Identifier texture;
                     try {
                        texture = mc.getMapTextureManager().prepareMapTexture(mapId, data);
                     } catch (Throwable var28) {
                        continue;
                     }

                     BlockPos pos = framexx.getPos();
                     int a = facing.getAxis() == Axis.Z ? pos.getX() : pos.getZ();
                     int col = reverse ? maxA - a : a - minA;
                     int row = maxY - pos.getY();
                     cells.add(new BotControlScreen.CaptchaCell(col, row, texture, framexx.getRotation() % 4));
                  }
               }

               if (!cells.isEmpty()) {
                  int maxW = this.width - 40;
                  int maxH = this.height - 120;
                  int cell = Math.max(16, Math.min(128, Math.min(maxW / cols, maxH / rows)));
                  int panelW = cols * cell;
                  int panelH = rows * cell;
                  int x0 = (this.width - panelW) / 2;
                  int y0 = Math.max(30, (this.height - panelH) / 2 - 20);
                  context.fill(x0 - 4, y0 - 4, x0 + panelW + 4, y0 + panelH + 4, -535818216);

                  for (BotControlScreen.CaptchaCell c : cells) {
                     int cx = x0 + c.col() * cell;
                     int cy = y0 + c.row() * cell;
                     context.pose().pushMatrix();
                     context.pose().translate(cx + cell / 2.0F, cy + cell / 2.0F);
                     context.pose().rotate((float)(c.rotation() * Math.PI / 2.0));
                     this.drawTexture(context, RenderPipelines.GUI_TEXTURED, c.texture(), -cell / 2, -cell / 2, 0.0F, 0.0F, cell, cell, cell, cell);
                     context.pose().popMatrix();
                  }

                  String hint = "Капча: " + cells.size() + " карт — T чтобы ввести ответ";
                  this.drawText(context, this.textRenderer, hint, (this.width - this.textRenderer.getWidth(hint)) / 2, y0 + panelH + 8, -1, true);
               }
            }
         }
      }
   }

   private record CaptchaCell(int col, int row, Identifier texture, int rotation) {
   }

   public static class CompatFont {
      private final Font font;
      public final int fontHeight;

      public CompatFont(Font font) {
         this.font = font;
         this.fontHeight = 9;
      }

      public int getWidth(String s) {
         return this.font.width(s);
      }

      public int getWidth(Component c) {
         return this.font.width(c);
      }

      public int getWidth(FormattedCharSequence fcs) {
         return this.font.width(fcs);
      }

      public List<FormattedCharSequence> wrapLines(Component c, int width) {
         return this.font.split(c, width);
      }

      public Font get() {
         return this.font;
      }
   }
}
