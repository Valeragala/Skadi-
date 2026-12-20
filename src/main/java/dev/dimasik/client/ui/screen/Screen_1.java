package dev.dimasik.client.ui.screen;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.DynamicTexture;
import dev.dimasik.client.system.visual.AmbienceUtils;
import dev.dimasik.client.system.combat.AimAssistUtils2;
import dev.dimasik.client.system.ui.ThemeEditor;
import dev.dimasik.client.system.core.MinecraftContext;
import dev.dimasik.client.system.config.ConfigStorage;
import dev.dimasik.client.system.combat.AimbotComponent5;
import dev.dimasik.client.system.ui.ScreenComponent5;
import dev.dimasik.client.system.visual.AmbienceUtils2;
import dev.dimasik.client.system.inventory.ArmorDurabilityUtils;
import dev.dimasik.client.system.ui.ThemeColorRole;
import java.lang.System.Logger.Level;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.AlertScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import dev.dimasik.client.system.ui.LastServer;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.joml.Vector2f;
import org.joml.Vector4f;
import org.joml.Vector4i;

public final class Screen_1 extends Screen implements MinecraftContext {
   private static final Identifier f_3 = AmbienceUtils2.m_9311(Screen_1.f_160);
   private static final Identifier f_4 = AmbienceUtils2.m_9311(Screen_1.f_161);
   private static final Identifier f_5 = AmbienceUtils2.m_9311(Screen_1.f_162);
   private static final Identifier f_6 = AmbienceUtils2.m_9311(Screen_1.f_163);
   private static final Identifier WINTER_BACKGROUND = AmbienceUtils2.m_9311("mainmenu/skadi_winter_valley");
   private static final float WINTER_IMAGE_ASPECT = 1672.0F / 941.0F;
   private static final int ICE_ACCENT = 0xFF9FE9FC;
   private static final float MENU_X = 100.0F;
   private static final float MENU_Y = 457.0F;
   private static final float MENU_BUTTON_WIDTH = 210.0F;
   private static final float MENU_BUTTON_SPACING = 60.0F;
   private static final float SERVER_X = 1440.0F;
   private static final float SERVER_Y = 910.0F;
   private static final float SERVER_WIDTH = 368.0F;
   private static final float SERVER_HEIGHT = 100.0F;
   private static final int STYLE_COUNT = 4;
   // style switcher: only a small tab peeks out at the right edge, hover slides the whole plate out
   private static final float SWITCH_TAB = 44.0F;
   private static final float SWITCH_PEEK = 14.0F;
   private static final float SWITCH_REVEAL_SECONDS = 0.32F;
   private static final float SWITCH_WIDTH = SWITCH_TAB + 240.0F;
   private static final float SWITCH_HEIGHT = 44.0F;
   private static final float SWITCH_MARGIN = 34.0F;
   private static final float SWITCH_SEGMENT_WIDTH = 36.0F;
   private static final float SWITCH_SEGMENT_OFFSET = SWITCH_WIDTH - STYLE_COUNT * SWITCH_SEGMENT_WIDTH - 6.0F;
   // style 3 (star menu): glass panel under the star
   private static final float STAR_PANEL_WIDTH = 300.0F;
   private static final float STAR_PANEL_PADDING = 26.0F;
   private static final float STAR_PANEL_X = 960.0F - STAR_PANEL_WIDTH / 2.0F;
   private static final float STAR_PANEL_Y = 410.0F;
   private static final float STAR_PANEL_RADIUS = 18.0F;
   private static final float STAR_TITLE_SIZE = 22.0F;
   private static final float STAR_ACCENT_Y = STAR_PANEL_Y + STAR_PANEL_PADDING + STAR_TITLE_SIZE + 12.0F;
   private static final float STAR_BUTTON_WIDTH = STAR_PANEL_WIDTH - 2.0F * STAR_PANEL_PADDING;
   private static final float STAR_BUTTON_HEIGHT = 42.0F;
   private static final float STAR_BUTTON_RADIUS = 12.0F;
   private static final float STAR_BUTTON_X = STAR_PANEL_X + STAR_PANEL_PADDING;
   private static final float STAR_BUTTON_Y = STAR_ACCENT_Y + 3.0F + 22.0F;
   private static final float STAR_BUTTON_SPACING = STAR_BUTTON_HEIGHT + 10.0F;
   private static final float STAR_BUTTON_GAP = 10.0F;
   private static final float STAR_LABEL_SIZE = 15.0F;
   private static final float STAR_PANEL_HEIGHT = STAR_BUTTON_Y + 4.0F * STAR_BUTTON_SPACING + STAR_BUTTON_HEIGHT + STAR_PANEL_PADDING - STAR_PANEL_Y;
   private static final String[] STAR_BUTTONS = {"Singleplayer", "Multiplayer", "Accounts", "Changelog", "Options", "Exit"};
   // style 4 (ascii menu): a terminal window under the materialising word-mark
   private static final float ASCII_PANEL_WIDTH = 460.0F;
   private static final float ASCII_PANEL_X = 960.0F - ASCII_PANEL_WIDTH / 2.0F;
   private static final float ASCII_PANEL_Y = 452.0F;
   private static final float ASCII_TITLE_H = 36.0F;
   private static final float ASCII_PAD = 16.0F;
   private static final float ASCII_ROW_H = 46.0F;
   private static final float ASCII_BODY_Y = ASCII_PANEL_Y + ASCII_TITLE_H + 14.0F;
   private static final float ASCII_PANEL_HEIGHT = ASCII_TITLE_H + 14.0F + STAR_BUTTONS.length * ASCII_ROW_H + 14.0F;
   private static final String f_7 = "Keep it simple,";
   private static final String f_8 = "Make it yours.";
   private static final long f_9 = 320L;
   private static final long f_10 = 800L;
   private static final long f_11 = 50L;
   private static final long f_12 = 650L;
   private static final float f_13 = 1920.0F;
   private static final float f_14 = 1080.0F;
   private static final float f_15 = 88.0F;
   private static final float f_16 = 441.45F;
   private static final float f_17 = 48.4F;
   private static final float f_18 = 10.5F;
   private static final float f_19 = 13.125F;
   private static final float f_20 = 18.9F;
   private static final float f_21 = 13.125F;
   private static final float f_22 = 18.9F;
   private static final float f_23 = 88.0F;
   private static final float f_24 = 358.0F;
   private static final float f_25 = 1808.0F;
   private static final float f_26 = 475.2F;
   private static final float f_27 = 58.0F;
   private static final float f_28 = 543.2F;
   private static final float f_29 = 46.0F;
   private static final float f_30 = 40.0F;
   private static final int f_31 = 184549375;
   private static final int f_32 = 419430399;
   private static final int f_33 = 218103807;
   private static final int f_34 = 2063597567;
   private static final int f_35 = -1191182337;
   private static final int f_36 = 2063597567;
   private final List<Screen_1.XXAMKB95tbAwuvmy> f_37 = new ArrayList<>();
   private final Screen_1.IoOeppae4ozhqmnZ[] f_38 = createMenuEntries();
   private final float[] f_39 = new float[this.f_38.length];
   private final BackgroundPreference backgroundPreference = BackgroundPreference.INSTANCE;
   private float winterTransition = this.backgroundPreference.style == 2 ? 1.0F : 0.0F;
   private float winterOpacity = this.winterTransition;
   private float starTransition = this.backgroundPreference.style == 3 ? 1.0F : 0.0F;
   private float starOpacity = this.starTransition;
   private float asciiTransition = this.backgroundPreference.style == 4 ? 1.0F : 0.0F;
   private float asciiOpacity = this.asciiTransition;
   private final float[] asciiHover = new float[STAR_BUTTONS.length];
   private final AsciiMenuBackground asciiBackground = AsciiMenuBackground.INSTANCE;
   private float switchPosition = this.backgroundPreference.style - 1;
   private float textAlpha = 1.0F;
   private float switchReveal;
   private final float[] starHover = new float[STAR_BUTTONS.length];
   private final StarMenuBackground starBackground = StarMenuBackground.INSTANCE;
   private float frameSeconds;
   private WinterMenuSnow winterSnow;
   private ServerData lastServer;
   private static final Identifier LAST_SERVER_ICON = Identifier.fromNamespaceAndPath("dimasik", "last_server_icon");
   private boolean hasLastServerIcon;
   private long f_40;
   private long f_41 = System.nanoTime();
   private float f_42;
   private boolean f_43;
   private static final String f_44 = "Main Menu";
   private static final float f_45 = 0.016666668F;
   private static final int f_46 = -1509949440;
   private static final float f_47 = 88.0F;
   private static final float f_48 = 441.45F;
   private static final float f_49 = 90.0F;
   private static final float f_50 = 360.0F;
   private static final float f_51 = 20.0F;
   private static final float f_52 = 20.0F;
   private static final double f_53 = 235.0;
   private static final String f_54 = "Skadi Recode";
   private static final float f_55 = 120.0F;
   private static final float f_56 = 360.0F;
   private static final double f_57 = 225.0;
   private static final float f_58 = 88.0F;
   private static final float f_59 = 391.0F;
   private static final float f_60 = 11.0F;
   private static final float f_61 = 11.0F;
   private static final double f_62 = 220.0;
   private static final String f_63 = "Version 26.2";
   private static final float f_64 = 103.0F;
   private static final float f_65 = 389.0F;
   private static final double f_66 = 220.0;
   private static final float f_67 = 88.0F;
   private static final float f_68 = 409.0F;
   private static final float f_69 = 11.0F;
   private static final float f_70 = 11.0F;
   private static final double f_71 = 220.0;
   private static final String f_72 = "01.08.26";
   private static final float f_73 = 103.0F;
   private static final float f_74 = 407.0F;
   private static final double f_75 = 220.0;
   private static final float f_76 = 13.125F;
   private static final float f_77 = 95.15F;
   private static final float f_78 = 48.4F;
   private static final double f_79 = 5.0E-4F;
   private static final int f_80 = 184549375;
   private static final int f_81 = 419430399;
   private static final int f_82 = 184549375;
   private static final float f_83 = 0.1F;
   private static final int f_84 = 419430399;
   private static final int f_85 = -1191182337;
   private static final int f_86 = -1191182337;
   private static final float f_87 = 0.2F;
   private static final float f_88 = 0.7F;
   private static final int f_89 = 2063597567;
   private static final float f_90 = 48.4F;
   private static final float f_91 = 18.9F;
   private static final float f_92 = 13.125F;
   private static final float f_93 = 48.4F;
   private static final float f_94 = 13.125F;
   private static final float f_95 = 48.4F;
   private static final float f_96 = 1.05F;
   private static final float f_97 = 13.125F;
   private static final int f_98 = 218103807;
   private static final int f_99 = 419430399;
   private static final float f_100 = 21.0F;
   private static final float f_101 = 1.05F;
   private static final float f_102 = 18.9F;
   private static final float f_103 = 45.15F;
   private static final float f_104 = 16.8F;
   private static final float f_105 = 13.125F;
   private static final float f_106 = 48.4F;
   private static final float f_107 = 58.9F;
   private static final long f_108 = 970L;
   private static final float f_109 = 1808.0F;
   private static final float f_110 = 475.2F;
   private static final float f_111 = 58.0F;
   private static final String f_112 = "Keep it simple,";
   private static final long f_113 = 320L;
   private static final float f_114 = 1808.0F;
   private static final float f_115 = 543.2F;
   private static final float f_116 = 46.0F;
   private static final String f_117 = "Make it yours.";
   private static final float f_118 = 0.22F;
   private static final long f_119 = 50L;
   private static final float f_120 = 800.0F;
   private static final float f_121 = 40.0F;
   private static final float f_122 = 0.5F;
   private static final float f_123 = 1080.0F;
   private static final float f_124 = 1080.0F;
   private static final float f_125 = 1920.0F;
   private static final float f_126 = 0.5F;
   private static final float f_127 = 1.0E9F;
   private static final float f_128 = 0.004166667F;
   private static final float f_129 = 0.05F;
   private static final float f_130 = 1920.0F;
   private static final float f_131 = 1080.0F;
   private static final float f_132 = 1920.0F;
   private static final float f_133 = 0.5F;
   private static final float f_134 = 1080.0F;
   private static final float f_135 = 0.5F;
   private static final float f_136 = 1920.0F;
   private static final float f_137 = 1080.0F;
   private static final String f_138 = "Singleplayer";
   private static final String f_139 = "e";
   private static final String f_140 = "Multiplayer";
   private static final String f_141 = "g";
   private static final String f_142 = "AltManager";
   private static final String f_143 = "h";
   private static final String f_144 = "Settings";
   private static final String f_145 = "i";
   private static final String f_164 = "Changelog";
   private static final String f_165 = "l";
   private static final String f_146 = "replaymod";
   private static final String f_147 = "Replays";
   private static final String f_148 = "e";
   private static final String f_149 = "com.replaymod.replay.ReplayModReplay";
   private static final String f_150 = "com.replaymod.replay.gui.screen.GuiReplayViewer";
   private static final String f_151 = "instance";
   private static final String f_152 = "display";
   private static final String f_153 = "Failed to open Replay Mod viewer";
   private static final String f_154 = "Replay Mod";
   private static final String f_155 = "Could not open the replay viewer. See latest.log for details.";
   private static final long f_156 = 1000000L;
   private static final int f_157 = 16777215;
   private static final long f_158 = 800L;
   private static final long f_159 = 50L;
   private static final String f_160 = "mainmenu/skadi_cave_v2";
   private static final String f_161 = "mainmenu/legacy/main_logo";
   private static final String f_162 = "mainmenu/legacy/version";
   private static final String f_163 = "mainmenu/legacy/date";

   protected void init() {
      this.lastServer = LastServer.load();
      this.hasLastServerIcon = false;
      if (this.lastServer != null && this.lastServer.getIconBytes() != null) {
         try {
            NativeImage icon = NativeImage.read(this.lastServer.getIconBytes());
            this.minecraft.getTextureManager().register(LAST_SERVER_ICON, new DynamicTexture(() -> "Last server icon", icon));
            this.hasLastServerIcon = true;
         } catch (Exception e) {
            System.getLogger(Screen_1.class.getName()).log(Level.WARNING, "Could not load last server icon", e);
         }
      }
      if (this.f_43) {
         this.f_43 = false;
         this.f_41 = System.nanoTime();
      } else {
         this.f_40 = 0L;
         this.f_41 = System.nanoTime();

         for (int var1 = 0; var1 < this.f_39.length; var1++) {
            this.f_39[var1] = 0.0F;
         }
      }
   }

   protected void extractPanorama(GuiGraphicsExtractor var1, float var2) {
   }

   public boolean isPauseScreen() {
      return false;
   }

   public boolean shouldCloseOnEsc() {
      return false;
   }

   private void updateClock() {
      long var1 = System.nanoTime();
      this.frameSeconds = clamp((float)(var1 - this.f_41) / f_127, 0.0F, f_129);
      this.f_42 = Math.max(this.frameSeconds, f_128);
      this.f_41 = var1;
   }

   private void openReplayViewer() {
      try {
         Class var1 = Class.forName(f_149);
         Class var2 = Class.forName(f_150);
         Object var3 = var2.getConstructor(var1).newInstance(var1.getField(f_151).get(null));
         var2.getMethod(f_152).invoke(var3);
      } catch (ReflectiveOperationException | LinkageError var4) {
         System.getLogger(Screen_1.class.getName()).log(Level.ERROR, f_153, var4);
         this.minecraft.gui.setScreen(new AlertScreen(() -> this.minecraft.gui.setScreen(this), Component.literal(f_154), Component.literal(f_155)));
      }
   }

   protected void extractMenuBackground(GuiGraphicsExtractor var1, int var2, int var3, int var4, int var5) {
   }

   private static long elapsedMs(long var0) {
      return (System.nanoTime() - var0) / f_156;
   }

   private void renderMenu(float var1, float var2) {
      int var3 = this.mainColor();
      float var4 = MENU_X;
      float var5 = MENU_Y;
      AimbotComponent5.m_4838(100, 280, 27, 27, 0, AmbienceUtils.m_2303(255, 255, 255, 245), f_4);
      this.drawText(ArmorDurabilityUtils.m_9589(), "SKADI", 100, 320, 48, -1, 0);
      this.drawText(ArmorDurabilityUtils.m_9589(), "RECODE", 269, 335, 20, this.mainColor(), 0);
      this.drawText(ArmorDurabilityUtils.m_9589(), "YOUR WORLD. YOUR RULES.", 102, 382, 12, 0xFFB3B3B3, 0);
      AimbotComponent5.m_4817(101, 416, 45, 2, 1, this.mainColor());

      for (int var6 = 0; var6 < this.f_38.length; var6++) {
         Screen_1.IoOeppae4ozhqmnZ var7 = this.f_38[var6];
         float var9 = MENU_BUTTON_WIDTH;
         boolean var10 = contains(var1, var2, var4, var5, var9, f_78);
         float var11 = var10 ? 1.0F : 0.0F;
         float var12 = 1.0F - (float)Math.pow(f_79, this.f_42);
         this.f_39[var6] = this.f_39[var6] + (var11 - this.f_39[var6]) * var12;
         float var13 = clamp(this.f_39[var6], 0.0F, 1.0F);
         int var14 = mixColor(mixColor(f_80, f_81, var13), mixColor(0xA715263F, 0xD52A4C63, var13), this.winterOpacity);
         int var18 = mixColor(mixColor(f_85, f_86, var13), 0xFFE7F5FF, this.winterOpacity);
         int var20 = mixColor(f_89, var3, var13);
         if (this.textAlpha >= 0.99F) {
            AimbotComponent5.m_4858(var4, var5, var9, f_90, f_91, f_92, -1);
         }
         AimbotComponent5.m_4817(var4, var5, var9, f_93, f_94, var14);
         int outline = mixColor(mixColor(f_98, f_99, var13), mixColor(0x6087ABC9, 0xBB9FE9FC, var13), this.winterOpacity);
         AimbotComponent5.m_4854(var4, var5, var9, f_95, f_96, f_97, outline);
         this.drawText(ArmorDurabilityUtils.m_9587(), var7.icon, var4 + f_100, var5 + f_101, f_102, var20, 0.0F);
         this.drawText(ArmorDurabilityUtils.m_9589(), var7.label, var4 + f_103, var5 + f_104, f_105, var18, 0.0F);
         this.f_37.add(new Screen_1.XXAMKB95tbAwuvmy(var7.action, var4, var5, var9, f_106));
         var5 += MENU_BUTTON_SPACING;
      }
   }

   private static boolean contains(double var0, double var2, float var4, float var5, float var6, float var7) {
      return var0 >= var4 && var2 >= var5 && var0 <= var4 + var6 && var2 <= var5 + var7;
   }

   private static int applyOpacity(int var0, float var1) {
      int var2 = var0 >>> 24 & 0xFF;
      int var3 = Math.round(var2 * clamp(var1, 0.0F, 1.0F));
      return var0 & f_157 | var3 << 24;
   }

   public void extractRenderState(GuiGraphicsExtractor var1, int var2, int var3, float var4) {
      AimbotComponent5.m_4814(new Matrix4f());
      AimbotComponent5.m_4830();
      AimbotComponent5.m_4844();
      Vector2f var5 = this.toLayoutPosition(AimAssistUtils2.m_2693(var2, var3));
      this.updateClock();
      this.f_37.clear();
      if (this.f_40 == 0L) {
         this.f_40 = System.nanoTime();
      }

      float screenWidth = this.minecraft.getWindow().getScreenWidth();
      float screenHeight = this.minecraft.getWindow().getScreenHeight();
      float scale = this.layoutScale();
      float viewLeft = -this.layoutOffsetX() / scale;
      float viewTop = -this.layoutOffsetY() / scale;
      float viewWidth = screenWidth / scale;
      float viewHeight = screenHeight / scale;
      float switchY = viewTop + SWITCH_MARGIN;
      this.updateSwitchReveal(switchY, var5);
      float switchX = this.backgroundSwitchX();
      this.updateWinter(viewLeft, viewTop, viewWidth, viewHeight, switchX, switchY, var5);
      this.updateStar();
      this.updateAscii();
      if (this.starOpacity < 1.0F && this.asciiOpacity < 1.0F) {
         this.renderBackground(screenWidth, screenHeight);
      }
      if (this.minecraft.gui.overlay() == null) {
         this.starBackground.flyToMenu();
      }
      this.starBackground.render(ThemeEditor.m_3820(ThemeColorRole.MAIN), this.starOpacity);
      if (this.winterSnow != null) {
         this.winterSnow.render(false, this.winterOpacity);
      }
      if (this.asciiOpacity > 0.0F) {
         float reveal = power3Out(clamp((float)elapsedMs(this.f_40) / 1400.0F, 0.0F, 1.0F));
         this.asciiBackground.render(screenWidth, screenHeight, ThemeEditor.m_3820(ThemeColorRole.MAIN), this.asciiOpacity, reveal);
      }
      AimbotComponent5.m_4814(this.layoutMatrix());
      float classicAlpha = 1.0F - Math.max(this.starOpacity, this.asciiOpacity);
      if (classicAlpha > 0.0F) {
         this.textAlpha = classicAlpha;
         AimbotComponent5.m_4864(255.0F * classicAlpha);
         this.renderMenu(var5.x, var5.y);
         this.renderHero();
         this.renderLastServer(var5.x, var5.y);
         AimbotComponent5.m_4844();
         this.textAlpha = 1.0F;
      }
      if (this.starOpacity > 0.0F) {
         this.renderStarMenu(var5.x, var5.y);
      }
      if (this.asciiOpacity > 0.0F) {
         this.renderAsciiMenu(var5.x, var5.y);
      }
      this.renderBackgroundSwitch(switchX, switchY, var5.x, var5.y);
      if (this.winterSnow != null) {
         this.winterSnow.render(true, this.winterOpacity);
      }
      AimbotComponent5.m_4814(new Matrix4f());
   }

   private void updateWinter(float left, float top, float width, float height, float switchX, float switchY, Vector2f mouse) {
      float direction = this.backgroundPreference.style == 2 ? 1.0F : -1.0F;
      this.winterTransition = clamp(this.winterTransition + direction * this.frameSeconds / 0.48F, 0.0F, 1.0F);
      this.winterOpacity = this.winterTransition * this.winterTransition * (3.0F - 2.0F * this.winterTransition);
      if (this.winterTransition == 0.0F) {
         this.winterSnow = null;
         return;
      }
      if (this.winterSnow == null) {
         this.winterSnow = new WinterMenuSnow(SWITCH_WIDTH - 24.0F);
         for (int i = 0; i < this.f_38.length; i++) {
            this.winterSnow.addLedge(MENU_X + 12.0F, MENU_Y + i * MENU_BUTTON_SPACING, MENU_BUTTON_WIDTH - 24.0F);
         }
         this.winterSnow.addLedge(SERVER_X + 13.0F, SERVER_Y, SERVER_WIDTH - 26.0F);
      }
      this.winterSnow.update(left, top, width, height, switchX + 12.0F, switchY, mouse.x, mouse.y, this.frameSeconds);
   }

   /** True when main menu style 3 (star menu) is selected; the loading screen follows it. */
   public static boolean isStarStyle() {
      return BackgroundPreference.INSTANCE.style == 3;
   }

   /** The main menu style in use: 1 = cave, 2 = winter, 3 = star, 4 = ascii. */
   public static int menuStyle() {
      return BackgroundPreference.INSTANCE.style;
   }

   /** True when main menu style 4 (ascii menu) is selected; the loading screen follows it. */
   public static boolean isAsciiStyle() {
      return BackgroundPreference.INSTANCE.style == 4;
   }

   private void updateAscii() {
      float direction = this.backgroundPreference.style == 4 ? 1.0F : -1.0F;
      this.asciiTransition = clamp(this.asciiTransition + direction * this.frameSeconds / 0.48F, 0.0F, 1.0F);
      this.asciiOpacity = this.asciiTransition * this.asciiTransition * (3.0F - 2.0F * this.asciiTransition);
   }

   private void renderAsciiMenu(float mouseX, float mouseY) {
      float appear = power3Out(clamp((float)elapsedMs(this.f_40) / 450.0F, 0.0F, 1.0F));
      float alpha = this.asciiOpacity * appear;
      if (alpha <= 0.0F) {
         return;
      }
      float lift = 16.0F * (1.0F - appear);
      float x = ASCII_PANEL_X;
      float y = ASCII_PANEL_Y + lift;
      float w = ASCII_PANEL_WIDTH;
      float h = ASCII_PANEL_HEIGHT;
      int accent = ThemeEditor.m_3820(ThemeColorRole.MAIN);
      ScreenComponent5 font = ArmorDurabilityUtils.m_9589();

      // terminal window: drop shadow, near-black body, faint accent-tinted border
      AimbotComponent5.m_4859(x, y + 8.0F, w, h, 30.0F, applyOpacity(0xC0000000, alpha));
      AimbotComponent5.m_4817(x, y, w, h, 12.0F, applyOpacity(0xF2080A0F, alpha));
      AimbotComponent5.m_4854(x, y, w, h, 1.0F, 12.0F, applyOpacity(mixColor(0x33FFFFFF, accent, 0.5F), alpha));

      // title bar with the classic three dots and a shell prompt
      AimbotComponent5.m_4817(x, y, w, ASCII_TITLE_H, 12.0F, applyOpacity(0xFF0D1017, alpha));
      AimbotComponent5.m_4817(x, y + ASCII_TITLE_H - 1.0F, w, 1.0F, 0.0F, applyOpacity(0x1AFFFFFF, alpha));
      float dotY = y + ASCII_TITLE_H * 0.5F;
      int[] dots = {0xFFE5484D, 0xFFF2B03C, 0xFF43C06A};
      for (int i = 0; i < 3; i++) {
         AimbotComponent5.m_4817(x + 16.0F + i * 18.0F - 5.0F, dotY - 5.0F, 10.0F, 10.0F, 5.0F, applyOpacity(dots[i], alpha));
      }
      AimbotComponent5.m_4857(font, "skadi@recode: ~/menu", x + 76.0F, AimbotComponent5.m_4839(font, dotY, 13.0F), 13.0F,
         applyOpacity(0xFF8A93A3, alpha), 0.0F, 0.5F, 1.0F);

      boolean blink = elapsedMs(this.f_40) / 500L % 2L == 0L;
      for (int i = 0; i < STAR_BUTTONS.length; i++) {
         float bx = x + ASCII_PAD;
         float by = ASCII_BODY_Y + lift + i * ASCII_ROW_H;
         float bw = w - 2.0F * ASCII_PAD;
         float bh = ASCII_ROW_H - 6.0F;
         boolean hover = this.backgroundPreference.style == 4 && contains(mouseX, mouseY, bx, by, bw, bh);
         this.asciiHover[i] += ((hover ? 1.0F : 0.0F) - this.asciiHover[i]) * (1.0F - (float)Math.pow(f_79, this.f_42));
         float hv = clamp(this.asciiHover[i], 0.0F, 1.0F);
         boolean exit = i == STAR_BUTTONS.length - 1;
         int rowAccent = exit ? 0xFFE5484D : accent;

         if (hv > 0.01F) {
            AimbotComponent5.m_4817(bx, by, bw, bh, 8.0F, applyOpacity(mixColor(0x00000000, rowAccent, 0.16F * hv), alpha));
            AimbotComponent5.m_4817(bx, by, 3.0F, bh, 1.5F, applyOpacity(rowAccent, alpha * hv));
            AimbotComponent5.m_4854(bx, by, bw, bh, 1.0F, 8.0F, applyOpacity(mixColor(0x00FFFFFF, rowAccent, 0.5F * hv), alpha));
         }
         float textCenterY = by + bh * 0.5F;
         float size = 17.0F;
         String prefix = hv > 0.5F ? "> " : "$ ";
         int prefixColor = mixColor(applyOpacity(rowAccent, 0.7F), rowAccent, hv);
         AimbotComponent5.m_4857(font, prefix, bx + 16.0F, AimbotComponent5.m_4839(font, textCenterY, size), size,
            applyOpacity(prefixColor, alpha), 0.0F, 0.5F, 1.0F);
         String label = STAR_BUTTONS[i].toLowerCase();
         float labelX = bx + 16.0F + this.textWidth(font, prefix, size);
         int labelColor = mixColor(exit ? 0xFFE98C8E : 0xFFB4BCC8, 0xFFFFFFFF, hv);
         AimbotComponent5.m_4857(font, label, labelX, AimbotComponent5.m_4839(font, textCenterY, size), size,
            applyOpacity(labelColor, alpha), 0.0F, 0.5F, 1.0F);
         if (hv > 0.5F && blink) {
            float cx = labelX + this.textWidth(font, label, size) + 4.0F;
            AimbotComponent5.m_4817(cx, textCenterY - size * 0.45F, size * 0.5F, size * 0.9F, 0.0F, applyOpacity(rowAccent, alpha));
         }
      }
   }

   private boolean clickAsciiMenu(float mouseX, float mouseY) {
      for (int i = 0; i < STAR_BUTTONS.length; i++) {
         float by = ASCII_BODY_Y + i * ASCII_ROW_H;
         if (contains(mouseX, mouseY, ASCII_PANEL_X + ASCII_PAD, by, ASCII_PANEL_WIDTH - 2.0F * ASCII_PAD, ASCII_ROW_H - 6.0F)) {
            switch (i) {
               case 0 -> this.minecraft.gui.setScreen(new SelectWorldScreen(this));
               case 1 -> this.minecraft.gui.setScreen(new JoinMultiplayerScreen(this));
               case 2 -> this.minecraft.gui.setScreen(new Screen_2(this));
               case 3 -> this.minecraft.gui.setScreen(new ChangelogScreen(this));
               case 4 -> this.minecraft.gui.setScreen(new OptionsScreen(this, this.minecraft.options, this.minecraft.level != null));
               default -> this.minecraft.stop();
            }
            return true;
         }
      }
      return false;
   }

   private void updateStar() {
      float direction = this.backgroundPreference.style == 3 ? 1.0F : -1.0F;
      this.starTransition = clamp(this.starTransition + direction * this.frameSeconds / 0.48F, 0.0F, 1.0F);
      this.starOpacity = this.starTransition * this.starTransition * (3.0F - 2.0F * this.starTransition);
      float target = this.backgroundPreference.style - 1;
      this.switchPosition += (target - this.switchPosition) * (1.0F - (float)Math.pow(f_79, this.f_42));
      if (Math.abs(target - this.switchPosition) < 0.001F) {
         this.switchPosition = target;
      }
   }

   private static final int STAR_SPLIT_ROW = STAR_BUTTONS.length - 2;

   private static float starButtonX(int index) {
      if (index < STAR_SPLIT_ROW) {
         return STAR_BUTTON_X;
      }
      return index == STAR_SPLIT_ROW ? STAR_BUTTON_X : STAR_BUTTON_X + (STAR_BUTTON_WIDTH + STAR_BUTTON_GAP) / 2.0F;
   }

   private static float starButtonY(int index) {
      return STAR_BUTTON_Y + Math.min(index, STAR_SPLIT_ROW) * STAR_BUTTON_SPACING;
   }

   private static float starButtonWidth(int index) {
      return index < STAR_SPLIT_ROW ? STAR_BUTTON_WIDTH : (STAR_BUTTON_WIDTH - STAR_BUTTON_GAP) / 2.0F;
   }

   /** Animated theme gradient corner, like Excellent's getClientColor(offset). */
   private int starCornerColor(int corner) {
      float time = (float)elapsedMs(this.f_40) / 1000.0F;
      float mix = 0.5F + 0.5F * (float)Math.sin(time * 1.6F + corner * Math.PI * 0.5);
      return mixColor(ThemeEditor.m_3820(ThemeColorRole.MAIN), ThemeEditor.m_3820(ThemeColorRole.MAIN_TWO), mix);
   }

   private static int shade(int color, float brightness, float alpha) {
      int r = Math.round((color >>> 16 & 0xFF) * brightness);
      int g = Math.round((color >>> 8 & 0xFF) * brightness);
      int b = Math.round((color & 0xFF) * brightness);
      int a = Math.round(255.0F * clamp(alpha, 0.0F, 1.0F));
      return a << 24 | Math.min(255, r) << 16 | Math.min(255, g) << 8 | Math.min(255, b);
   }

   /** Rect shader corner order: bottom-left, top-left, bottom-right, top-right. */
   private static Vector4i horizontalGradient(int left, int right) {
      return new Vector4i(left, left, right, right);
   }

   private static Vector4i verticalGradient(int top, int bottom) {
      return new Vector4i(bottom, top, bottom, top);
   }

   /** Draws text so its cap height is centred on {@code centerY} and its width on {@code centerX}. */
   private void drawCentered(ScreenComponent5 font, String text, float centerX, float centerY, float size, int color) {
      float x = centerX - this.textWidth(font, text, size) / 2.0F;
      this.drawText(font, text, x, AimbotComponent5.m_4839(font, centerY, size), size, color, 0.0F);
   }

   private void renderStarMenu(float mouseX, float mouseY) {
      float appear = power3Out(clamp((float)elapsedMs(this.f_40) / 450.0F, 0.0F, 1.0F));
      float landed = clamp((this.starBackground.menuPose() - 0.75F) / 0.25F, 0.0F, 1.0F);
      float alpha = this.starOpacity * appear * landed;
      if (alpha <= 0.0F) {
         return;
      }
      float lift = 14.0F * (1.0F - appear * power3Out(landed));
      float x = STAR_PANEL_X;
      float y = STAR_PANEL_Y + lift;
      float w = STAR_PANEL_WIDTH;
      float h = STAR_PANEL_HEIGHT;
      int accentLeft = this.starCornerColor(0);
      int accentRight = this.starCornerColor(2);

      // glass card: soft drop shadow, backdrop blur, dark tinted fill, light top edge
      AimbotComponent5.m_4859(x, y + 6.0F, w, h, 30.0F, applyOpacity(0xA0000000, alpha));
      if (alpha >= 0.99F) {
         AimbotComponent5.m_4858(x, y, w, h, 20.0F, STAR_PANEL_RADIUS, -1);
      }
      int fillTop = mixColor(0xC8141419, shade(accentLeft, 0.35F, 0.8F), 0.12F);
      AimbotComponent5.m_4843(x, y, w, h, STAR_PANEL_RADIUS,
         verticalGradient(applyOpacity(fillTop, alpha), applyOpacity(0xE00A0A0E, alpha)));
      AimbotComponent5.m_4872(x, y, w, h, 1.0F, STAR_PANEL_RADIUS,
         verticalGradient(applyOpacity(0x33FFFFFF, alpha), applyOpacity(0x0AFFFFFF, alpha)));

      // title: SKADI + RECODE in theme colour, accent bar under it
      ScreenComponent5 font = ArmorDurabilityUtils.m_9589();
      String first = "SKADI ";
      String second = "RECODE";
      float titleCenterY = y + STAR_PANEL_PADDING + STAR_TITLE_SIZE / 2.0F;
      float titleWidth = this.textWidth(font, first + second, STAR_TITLE_SIZE);
      float titleX = 960.0F - titleWidth / 2.0F;
      float titleY = AimbotComponent5.m_4839(font, titleCenterY, STAR_TITLE_SIZE);
      this.drawText(font, first, titleX, titleY, STAR_TITLE_SIZE, applyOpacity(0xFFFFFFFF, alpha), 0.0F);
      this.drawText(font, second, titleX + this.textWidth(font, first, STAR_TITLE_SIZE), titleY, STAR_TITLE_SIZE,
         applyOpacity(mixColor(accentLeft, 0xFFFFFFFF, 0.15F), alpha), 0.0F);
      float accentWidth = 40.0F;
      AimbotComponent5.m_4843(960.0F - accentWidth / 2.0F, STAR_ACCENT_Y + lift, accentWidth, 3.0F, 1.5F,
         horizontalGradient(applyOpacity(accentLeft, alpha), applyOpacity(accentRight, alpha)));

      for (int i = 0; i < STAR_BUTTONS.length; i++) {
         float bx = starButtonX(i);
         float by = starButtonY(i) + lift;
         float bw = starButtonWidth(i);
         float bh = STAR_BUTTON_HEIGHT;
         boolean hover = this.backgroundPreference.style == 3 && contains(mouseX, mouseY, bx, by, bw, bh);
         this.starHover[i] += ((hover ? 1.0F : 0.0F) - this.starHover[i]) * (1.0F - (float)Math.pow(f_79, this.f_42));
         float hv = clamp(this.starHover[i], 0.0F, 1.0F);
         boolean exit = i == STAR_BUTTONS.length - 1;
         int left = exit ? 0xFFE5484D : accentLeft;
         int right = exit ? 0xFFB4232A : accentRight;

         if (hv > 0.01F) {
            AimbotComponent5.m_4859(bx, by + 2.0F, bw, bh, 12.0F, applyOpacity(mixColor(left, right, 0.5F), 0.4F * hv * alpha));
         }
         // idle: faint glass, hover: theme gradient
         AimbotComponent5.m_4843(bx, by, bw, bh, STAR_BUTTON_RADIUS, horizontalGradient(
            applyOpacity(mixColor(0x12FFFFFF, shade(left, 0.85F, 0.9F), hv), alpha),
            applyOpacity(mixColor(0x12FFFFFF, shade(right, 0.85F, 0.9F), hv), alpha)));
         AimbotComponent5.m_4854(bx, by, bw, bh, 1.0F, STAR_BUTTON_RADIUS,
            applyOpacity(mixColor(0x1AFFFFFF, 0x40FFFFFF, hv), alpha));
         this.drawCentered(font, STAR_BUTTONS[i], bx + bw / 2.0F, by + bh / 2.0F, STAR_LABEL_SIZE,
            applyOpacity(mixColor(0xB4E6E6EB, 0xFFFFFFFF, hv), alpha));
      }
   }

   private boolean clickStarMenu(float mouseX, float mouseY) {
      for (int i = 0; i < STAR_BUTTONS.length; i++) {
         if (contains(mouseX, mouseY, starButtonX(i), starButtonY(i), starButtonWidth(i), STAR_BUTTON_HEIGHT)) {
            switch (i) {
               case 0 -> this.minecraft.gui.setScreen(new SelectWorldScreen(this));
               case 1 -> this.minecraft.gui.setScreen(new JoinMultiplayerScreen(this));
               case 2 -> this.minecraft.gui.setScreen(new Screen_2(this));
               case 3 -> this.minecraft.gui.setScreen(new ChangelogScreen(this));
               case 4 -> this.minecraft.gui.setScreen(new OptionsScreen(this, this.minecraft.options, this.minecraft.level != null));
               default -> this.minecraft.stop();
            }
            return true;
         }
      }
      return false;
   }

   private float viewRight() {
      return f_13 + this.layoutOffsetX() / this.layoutScale();
   }

   private float backgroundSwitchX() {
      float shown = this.viewRight() - SWITCH_WIDTH - SWITCH_MARGIN;
      float hidden = this.viewRight() - SWITCH_TAB - SWITCH_PEEK;
      float t = clamp(this.switchReveal, 0.0F, 1.0F);
      float eased = t * t * (3.0F - 2.0F * t);
      return hidden + (shown - hidden) * eased;
   }

   /** Slides the plate out while the mouse is over the tab or the plate, back in otherwise. */
   private void updateSwitchReveal(float y, Vector2f mouse) {
      float x = this.backgroundSwitchX();
      boolean hover = contains(mouse.x, mouse.y, x - 10.0F, y - 12.0F, this.viewRight() - x + 10.0F, SWITCH_HEIGHT + 24.0F);
      float step = this.frameSeconds / SWITCH_REVEAL_SECONDS;
      this.switchReveal = clamp(this.switchReveal + (hover ? step : -step), 0.0F, 1.0F);
   }

   private void renderBackgroundSwitch(float x, float y, float mouseX, float mouseY) {
      float reveal = clamp(this.switchReveal, 0.0F, 1.0F);
      int accent = this.mainColor();
      AimbotComponent5.m_4858(x, y, SWITCH_WIDTH, SWITCH_HEIGHT, 16.0F, 12.0F, -1);
      AimbotComponent5.m_4859(x, y + 3.0F, SWITCH_WIDTH, SWITCH_HEIGHT, 14.0F, applyOpacity(0x66000000, 0.4F + 0.6F * reveal));
      AimbotComponent5.m_4817(x, y, SWITCH_WIDTH, SWITCH_HEIGHT, 12.0F,
         mixColor(mixColor(0xCB101216, 0xCF0C1F35, this.winterOpacity), 0xD20E0E13, this.starOpacity));
      AimbotComponent5.m_4854(x, y, SWITCH_WIDTH, SWITCH_HEIGHT, 1.0F, 12.0F,
         mixColor(mixColor(0x597F8790, 0x718EC8E7, this.winterOpacity), 0x2EFFFFFF, this.starOpacity));

      // tab: 2x2 "styles" glyph, the cell of the active style lit with the accent colour
      float iconX = x + SWITCH_TAB * 0.5F;
      float iconY = y + SWITCH_HEIGHT * 0.5F;
      float cell = 7.0F;
      float gap = 3.0F;
      int active = this.backgroundPreference.style - 1;
      for (int i = 0; i < 4; i++) {
         float cx = iconX - cell - gap * 0.5F + (i % 2) * (cell + gap);
         float cy = iconY - cell - gap * 0.5F + (i / 2) * (cell + gap);
         int color = i == active ? accent : 0x73FFFFFF;
         AimbotComponent5.m_4817(cx, cy, cell, cell, 2.0F, color);
      }
      AimbotComponent5.m_4817(x + SWITCH_TAB, y + 11.0F, 1.0F, SWITCH_HEIGHT - 22.0F, 0.0F, applyOpacity(0x26FFFFFF, reveal));

      // the rest fades in as the plate slides out
      float content = clamp((reveal - 0.25F) / 0.6F, 0.0F, 1.0F);
      if (content <= 0.0F) {
         return;
      }
      ScreenComponent5 font = ArmorDurabilityUtils.m_9589();
      this.drawText(font, "STYLE", x + SWITCH_TAB + 12.0F, AimbotComponent5.m_4839(font, iconY, 15.0F), 15.0F,
         applyOpacity(0xFFD2E0EE, content), 0.0F);
      float segmentsX = x + SWITCH_SEGMENT_OFFSET;
      int indicator = mixColor(mixColor(0xFF424650, 0xFF35617B, this.winterOpacity),
         mixColor(ThemeEditor.m_3820(ThemeColorRole.MAIN), 0xFF000000, 0.45F), this.starOpacity);
      AimbotComponent5.m_4817(segmentsX + this.switchPosition * SWITCH_SEGMENT_WIDTH + 2.0F,
         y + 5.0F, SWITCH_SEGMENT_WIDTH - 4.0F, SWITCH_HEIGHT - 10.0F, 8.0F, applyOpacity(indicator, content));
      for (int i = 0; i < STYLE_COUNT; i++) {
         float segmentX = segmentsX + i * SWITCH_SEGMENT_WIDTH;
         boolean hover = contains(mouseX, mouseY, segmentX, y, SWITCH_SEGMENT_WIDTH, SWITCH_HEIGHT);
         String label = String.valueOf(i + 1);
         float selected = clamp(1.0F - Math.abs(this.switchPosition - i), 0.0F, 1.0F);
         int tint = hover ? 0xFFFFFFFF : mixColor(0xFF95A6B8, 0xFFF0FAFF, selected);
         float labelX = segmentX + (SWITCH_SEGMENT_WIDTH - this.textWidth(font, label, 18.0F)) * 0.5F;
         this.drawText(font, label, labelX, AimbotComponent5.m_4839(font, iconY, 18.0F), 18.0F, applyOpacity(tint, content), 0.0F);
      }
   }

   private void renderLastServer(float mouseX, float mouseY) {
      float x = SERVER_X, y = SERVER_Y, w = SERVER_WIDTH, h = SERVER_HEIGHT;
      boolean hover = contains(mouseX, mouseY, x, y, w, h);
      boolean highlight = hover && lastServer != null;
      if (this.textAlpha >= 0.99F) {
         AimbotComponent5.m_4858(x, y, w, h, 18, 14, -1);
      }
      AimbotComponent5.m_4817(x, y, w, h, 14, mixColor(highlight ? 0xBB29251F : 0xAA151515,
         highlight ? 0xD52A4C63 : 0xC315263F, this.winterOpacity));
      AimbotComponent5.m_4854(x, y, w, h, 1, 14, mixColor(highlight ? 0x99FFA620 : 0x443F3F3F,
         highlight ? 0xBB9FE9FC : 0x6087ABC9, this.winterOpacity));
      AimbotComponent5.m_4817(x + 17, y + 20, 60, 60, 12, 0xCC282828);
      if (hasLastServerIcon) {
         AimbotComponent5.m_4838(x + 21, y + 24, 52, 52, 8, -1, LAST_SERVER_ICON);
      } else {
         drawText(ArmorDurabilityUtils.m_9587(), "g", x + 34, y + 29, 24, 0xFFB5B5B5, 0);
      }
      drawText(ArmorDurabilityUtils.m_9589(), "LAST SERVER", x + 91, y + 15, 11, 0xFF999999, 0);
      String name = lastServer == null ? "No server yet" : lastServer.name;
      String address = lastServer == null ? "Join a server to see it here" : lastServer.ip;
      while (name.length() > 1 && textWidth(ArmorDurabilityUtils.m_9589(), name, 17) > w - 135) name = name.substring(0, name.length() - 1);
      while (address.length() > 1 && textWidth(ArmorDurabilityUtils.m_9589(), address, 12) > w - 135) address = address.substring(0, address.length() - 1);
      drawText(ArmorDurabilityUtils.m_9589(), name, x + 91, y + 34, 17, 0xFFF3F3F3, 0);
      drawText(ArmorDurabilityUtils.m_9589(), address, x + 91, y + 62, 12, 0xFFAAAAAA, 0);
      if (lastServer != null) drawText(ArmorDurabilityUtils.m_9589(), ">", x + w - 28, y + 34, 19, mainColor(), 0);
   }

   private void drawRightAligned(float var1, float var2, float var3, String var4, int var5, float var6) {
      this.drawText(ArmorDurabilityUtils.m_9589(), var4, var1 - this.textWidth(ArmorDurabilityUtils.m_9589(), var4, var3), var2, var3, var5, var6);
   }

   private float layoutScale() {
      float var1 = Math.max(1.0F, this.minecraft.getWindow().getScreenWidth());
      float var2 = Math.max(1.0F, this.minecraft.getWindow().getScreenHeight());
      return Math.min(var1 / f_130, var2 / f_131);
   }

   private static long splitTextDuration(String var0) {
      return f_158 + Math.max(0, var0.length() - 1) * f_159;
   }

   private void renderHero() {
      int var1 = this.mainColor();
      long var2 = elapsedMs(this.f_40);
      long var4 = f_108;
      this.drawTypeLine(f_109, f_110, f_111, f_112, var2 - f_113, -1, 0.0F);
      this.drawTypeLine(f_114, f_115, f_116, f_117, var2 - var4, var1, f_118);
   }

   private Vector2f toLayoutPosition(Vector2f var1) {
      float var2 = this.layoutScale();
      return new Vector2f((var1.x - this.layoutOffsetX()) / var2, (var1.y - this.layoutOffsetY()) / var2);
   }

   private Matrix4f layoutMatrix() {
      float var1 = Math.max(1.0F, this.minecraft.getWindow().getScreenWidth());
      float var2 = Math.max(1.0F, this.minecraft.getWindow().getScreenHeight());
      float var3 = this.layoutScale();
      float var4 = var3 * (1.0F - f_136 / var1);
      float var5 = var3 * (f_137 / var2 - 1.0F);
      return new Matrix4f().translate(var4, var5, 0.0F).scale(var3, var3, 1.0F);
   }

   public Screen_1() {
      super(Component.literal(f_44));
      this.f_42 = f_45;
   }

   private float layoutOffsetY() {
      return (this.minecraft.getWindow().getScreenHeight() - f_134 * this.layoutScale()) * f_135;
   }

   private void drawTypeLine(float var1, float var2, float var3, String var4, long var5, int var7, float var8) {
      if (var5 >= 0L) {
         if (var5 >= splitTextDuration(var4)) {
            this.drawRightAligned(var1, var2, var3, var4, var7, var8);
         } else {
            float var9 = this.textWidth(ArmorDurabilityUtils.m_9589(), var4, var3);
            float var10 = var1 - var9;

            for (int var11 = 0; var11 < var4.length(); var11++) {
               long var12 = var5 - var11 * f_119;
               if (var12 >= 0L) {
                  float var14 = clamp((float)var12 / f_120, 0.0F, 1.0F);
                  float var15 = power3Out(var14);
                  String var16 = var4.substring(var11, var11 + 1);
                  float var17 = var10
                     + this.textWidth(ArmorDurabilityUtils.m_9589(), var4.substring(0, var11 + 1), var3)
                     - this.textWidth(ArmorDurabilityUtils.m_9589(), var16, var3);
                  float var18 = var2 + f_121 * (1.0F - var15);
                  int var19 = applyOpacity(var7, var15);
                  this.drawText(ArmorDurabilityUtils.m_9589(), var16, var17, var18, var3, var19, var8);
               }
            }
         }
      }
   }

   private static float power3Out(float var0) {
      var0 = clamp(var0, 0.0F, 1.0F);
      float var1 = 1.0F - var0;
      return 1.0F - var1 * var1 * var1;
   }

   private void drawText(ScreenComponent5 var1, String var2, float var3, float var4, float var5, int var6, float var7) {
      if (this.textAlpha < 1.0F) {
         var6 = applyOpacity(var6, this.textAlpha);
      }
      if (var7 == 0.0F) {
         AimbotComponent5.m_4857(var1, var2, var3, var4, var5, var6, 0.0F, f_122, 1.0F);
      } else {
         float var8 = 1.0F - (var4 + var5) * 2.0F / f_123;
         float var9 = var7 * f_124 / f_125;
         Matrix4f var10 = new Matrix4f();
         var10.m10(var9);
         var10.m30(-var9 * var8);
         AimbotComponent5.m_4814(new Matrix4f(this.layoutMatrix()).mul(var10));
         AimbotComponent5.m_4857(var1, var2, var3, var4, var5, var6, 0.0F, f_126, 1.0F);
         AimbotComponent5.m_4814(this.layoutMatrix());
      }
   }

   private void renderBackground(float width, float height) {
      if (this.winterOpacity < 1.0F) {
         AimbotComponent5.m_4829(0.0F, 0.0F, width, height, 0.0F, new Vector4f(0.0F, 0.0F, 1.0F, 1.0F), -1, f_3, FilterMode.LINEAR);
      }
      if (this.winterOpacity > 0.0F) {
         float screenAspect = width / height;
         float uvWidth = Math.min(1.0F, screenAspect / WINTER_IMAGE_ASPECT);
         float uvHeight = Math.min(1.0F, WINTER_IMAGE_ASPECT / screenAspect);
         Vector4f crop = new Vector4f((1.0F - uvWidth) * 0.5F, (1.0F - uvHeight) * 0.5F, (1.0F + uvWidth) * 0.5F, (1.0F + uvHeight) * 0.5F);
         AimbotComponent5.m_4829(0.0F, 0.0F, width, height, 0.0F, crop, applyOpacity(-1, this.winterOpacity), WINTER_BACKGROUND, FilterMode.LINEAR);
      }
      AimbotComponent5.m_4817(0.0F, 0.0F, width, height, 0.0F, mixColor(f_46, 0x20040918, this.winterOpacity));
   }

   private float textWidth(ScreenComponent5 var1, String var2, float var3) {
      return AimbotComponent5.m_4826(var1, var2, var3, 1.0F);
   }

   private static float clamp(float var0, float var1, float var2) {
      return Math.max(var1, Math.min(var2, var0));
   }

   public void resumeFromOverlay() {
      this.f_43 = true;
   }

   private static Screen_1.IoOeppae4ozhqmnZ[] createMenuEntries() {
      ArrayList var0 = new ArrayList<>(
         List.of(
            new Screen_1.IoOeppae4ozhqmnZ(f_138, f_139, Screen_1.gbZc5sPc3lLLbur4.SINGLEPLAYER),
            new Screen_1.IoOeppae4ozhqmnZ(f_140, f_141, Screen_1.gbZc5sPc3lLLbur4.MULTIPLAYER),
            new Screen_1.IoOeppae4ozhqmnZ(f_142, f_143, Screen_1.gbZc5sPc3lLLbur4.ALT_MANAGER),
            new Screen_1.IoOeppae4ozhqmnZ(f_144, f_145, Screen_1.gbZc5sPc3lLLbur4.SETTINGS),
            new Screen_1.IoOeppae4ozhqmnZ(f_164, f_165, Screen_1.gbZc5sPc3lLLbur4.CHANGELOG)
         )
      );
      if (FabricLoader.getInstance().isModLoaded(f_146)) {
         var0.add(new Screen_1.IoOeppae4ozhqmnZ(f_147, f_148, Screen_1.gbZc5sPc3lLLbur4.REPLAYS));
      }

      return (Screen_1.IoOeppae4ozhqmnZ[])var0.toArray(new Screen_1.IoOeppae4ozhqmnZ[0]);
   }

   private int mainColor() {
      return mixColor(ThemeEditor.m_3820(ThemeColorRole.MAIN), ICE_ACCENT, this.winterOpacity);
   }

   public boolean mouseClicked(MouseButtonEvent var1, boolean var2) {
      if (var1.button() != 0) {
         return false;
      }

      Vector2f var3 = this.toLayoutPosition(AimAssistUtils2.m_2693(var1.x(), var1.y()));

      float switchX = this.backgroundSwitchX() + SWITCH_SEGMENT_OFFSET;
      float switchY = SWITCH_MARGIN - this.layoutOffsetY() / this.layoutScale();
      if (this.switchReveal > 0.6F && contains(var3.x, var3.y, switchX, switchY, STYLE_COUNT * SWITCH_SEGMENT_WIDTH, SWITCH_HEIGHT)) {
         int segment = (int)((var3.x - switchX) / SWITCH_SEGMENT_WIDTH);
         this.backgroundPreference.select(Math.max(0, Math.min(STYLE_COUNT - 1, segment)) + 1);
         return true;
      }

      if (this.backgroundPreference.style == 3) {
         return this.clickStarMenu(var3.x, var3.y);
      }

      if (this.backgroundPreference.style == 4) {
         return this.clickAsciiMenu(var3.x, var3.y);
      }

      if (this.lastServer != null && contains(var3.x, var3.y, SERVER_X, SERVER_Y, SERVER_WIDTH, SERVER_HEIGHT)) {
         ConnectScreen.startConnecting(this, this.minecraft, ServerAddress.parseString(this.lastServer.ip), this.lastServer, false, null);
         return true;
      }

      for (int var4 = this.f_37.size() - 1; var4 >= 0; var4--) {
         Screen_1.XXAMKB95tbAwuvmy var5 = this.f_37.get(var4);
         if (contains(var3.x, var3.y, var5.x, var5.y, var5.w, var5.h)) {
            switch (var5.action) {
               case SINGLEPLAYER:
                  this.minecraft.gui.setScreen(new SelectWorldScreen(this));
                  break;
               case MULTIPLAYER:
                  this.minecraft.gui.setScreen(new JoinMultiplayerScreen(this));
                  break;
               case ALT_MANAGER:
                  this.minecraft.gui.setScreen(new Screen_2(this));
                  break;
               case SETTINGS:
                  this.minecraft.gui.setScreen(new OptionsScreen(this, this.minecraft.options, this.minecraft.level != null));
                  break;
               case CHANGELOG:
                  this.minecraft.gui.setScreen(new ChangelogScreen(this));
                  break;
               case REPLAYS:
                  this.openReplayViewer();
            }

            return true;
         }
      }

      return false;
   }

   private float layoutOffsetX() {
      return (this.minecraft.getWindow().getScreenWidth() - f_132 * this.layoutScale()) * f_133;
   }

   private static int mixColor(int var0, int var1, float var2) {
      var2 = clamp(var2, 0.0F, 1.0F);
      int var3 = Math.round((var0 >>> 24 & 0xFF) + ((var1 >>> 24 & 0xFF) - (var0 >>> 24 & 0xFF)) * var2);
      int var4 = Math.round((var0 >>> 16 & 0xFF) + ((var1 >>> 16 & 0xFF) - (var0 >>> 16 & 0xFF)) * var2);
      int var5 = Math.round((var0 >>> 8 & 0xFF) + ((var1 >>> 8 & 0xFF) - (var0 >>> 8 & 0xFF)) * var2);
      int var6 = Math.round((var0 & 0xFF) + ((var1 & 0xFF) - (var0 & 0xFF)) * var2);
      return var3 << 24 | var4 << 16 | var5 << 8 | var6;
   }

   private static final class BackgroundPreference extends ConfigStorage {
      private static final BackgroundPreference INSTANCE = new BackgroundPreference();
      /** 1 = cave, 2 = winter, 3 = star menu (Excellent style), 4 = ascii menu. */
      private int style = 1;

      private BackgroundPreference() {
         super("config/skadi", "main-menu.json");
         this.m_5560();
      }

      private void select(int style) {
         if (this.style != style) {
            this.style = style;
            this.m_5559();
         }
      }

      @Override
      protected void m_808() {
         String saved = this.m_5557();
         if (!saved.isBlank()) {
            JsonObject config = JsonParser.parseString(saved).getAsJsonObject();
            int background = config.has("background") ? config.get("background").getAsInt() : 1;
            this.style = Math.max(1, Math.min(STYLE_COUNT, background));
         }
      }

      @Override
      protected void m_809() {
         JsonObject config = new JsonObject();
         config.addProperty("background", this.style);
         this.m_5558(config);
      }
   }

   private record IoOeppae4ozhqmnZ(String label, String icon, Screen_1.gbZc5sPc3lLLbur4 action) {
   }

   private record XXAMKB95tbAwuvmy(Screen_1.gbZc5sPc3lLLbur4 action, float x, float y, float w, float h) {
      public float m_681() {
         return this.w;
      }

      public float m_682() {
         return this.h;
      }
   }

   private enum gbZc5sPc3lLLbur4 {
      SINGLEPLAYER,
      MULTIPLAYER,
      ALT_MANAGER,
      SETTINGS,
      CHANGELOG,
      REPLAYS;
   }
}
