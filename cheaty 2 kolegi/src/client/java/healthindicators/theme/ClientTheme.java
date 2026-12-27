package healthindicators.theme;

import healthindicators.render.util.ColorUtil;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class ClientTheme {
   public static final int COLOR_PANEL_BG_RGB = 986900;
   public static final float PANEL_BG_ALPHA = 0.88F;
   public static final int COLOR_PANEL_BG = ColorUtil.rgba(15, 15, 20, Math.round(224.4F));
   public static final int COLOR_HEADER_BG = -15392990;
   public static final int COLOR_ELEMENT_BG = -15195868;
   public static final int COLOR_ELEMENT_HOVER = -14536397;
   public static final float BORDER_ALPHA = 0.06F;
   public static final int COLOR_BORDER = ColorUtil.rgba(255, 255, 255, Math.round(15.299999F));
   public static final float GLASS_HIGHLIGHT = 0.08F;
   public static final int COLOR_GLASS_HIGHLIGHT = ColorUtil.rgba(255, 255, 255, Math.round(20.4F));
   public static final int COLOR_TEXT_PRIMARY = -1576723;
   public static final int COLOR_TEXT_SECONDARY = -7232092;
   public static final int COLOR_TEXT_DISABLED = -11184801;
   public static final int COLOR_ACCENT_DEFAULT = -6562132;
   public static final int COLOR_GRADIENT_END = -10109010;
   public static final float ACTIVE_ALPHA = 0.18F;
   public static final float SHADOW_OFFSET_Y = 4.0F;
   public static final float SHADOW_BLUR_RADIUS = 16.0F;
   public static final float SHADOW_ALPHA = 0.35F;
   public static final int COLOR_SHADOW = ColorUtil.rgba(0, 0, 0, Math.round(89.25F));
   public static final float BACKGROUND_DIM_ALPHA = 0.35F;
   public static final float CURSOR_GLOW_RADIUS = 90.0F;
   public static final float CURSOR_GLOW_ALPHA = 0.04F;
   public static final float RADIUS_PANEL = 10.0F;
   public static final float RADIUS_MODULE = 6.0F;
   public static final float RADIUS_CONTROL = 4.0F;
   public static final float RADIUS_TOGGLE_PILL = 7.0F;
   public static final float RADIUS_SEARCH_BAR = 17.0F;
   public static final float PANEL_PADDING = 8.0F;
   public static final float MODULE_SPACING = 2.0F;
   public static final float MODULE_HEIGHT = 26.0F;
   public static final float HEADER_HEIGHT = 32.0F;
   public static final float SETTING_HEIGHT = 22.0F;
   public static final float PANEL_WIDTH = 184.0F;
   public static final float TOGGLE_WIDTH = 28.0F;
   public static final float TOGGLE_HEIGHT = 14.0F;
   public static final float SLIDER_TRACK_HEIGHT = 3.0F;
   public static final float SCROLLBAR_WIDTH = 2.0F;
   public static final float DURATION_HOVER = 0.12F;
   public static final float DURATION_TOGGLE = 0.18F;
   public static final float DURATION_COLLAPSE = 0.22F;
   public static final float DURATION_EXPAND = 0.25F;
   public static final float DURATION_RIPPLE = 0.3F;
   public static final float DURATION_GUI_ENTER = 0.25F;
   public static final float DURATION_GUI_EXIT = 0.16F;
   public static final float DURATION_TOOLTIP = 0.12F;
   public static final long DELAY_TOOLTIP_MS = 400L;
   public static final float STAGGER_SETTING_DELAY = 0.02F;
   private static int customAccent = -6562132;
   private static int customGradient = -10109010;
   private static boolean gradientMode = true;
   private static float blurIntensity = 1.0F;
   private static boolean blurEnabled = true;
   private static float cornerRadiusMultiplier = 1.0F;
   private static float animationSpeed = 1.0F;
   private static float guiScale = 1.0F;
   private static boolean uiSounds = true;
   private static final long START_TIME = System.currentTimeMillis();

   public static int getAccent() {
      return customAccent;
   }

   public static void setAccent(int var0) {
      customAccent = var0;
   }

   public static int getGradientEnd() {
      return customGradient;
   }

   public static void setGradientEnd(int var0) {
      customGradient = var0;
   }

   public static boolean isGradientEnabled() {
      return gradientMode;
   }

   public static void setGradientEnabled(boolean var0) {
      gradientMode = var0;
   }

   public static int getActiveElementBg() {
      return ColorUtil.withAlpha(customAccent, 0.18F);
   }

   public static int getCursorGlowColor() {
      return ColorUtil.withAlpha(customAccent, 0.04F);
   }

   public static float getShiftingGradientOffset() {
      return !gradientMode ? 0.0F : (float)Math.sin((float)((System.currentTimeMillis() - START_TIME) % 6000L) / 6000.0F * 3.141592653589793 * 2.0) * 0.25F;
   }

   public static float getRadiusPanel() {
      return 10.0F * cornerRadiusMultiplier;
   }

   public static float getRadiusModule() {
      return 6.0F * cornerRadiusMultiplier;
   }

   public static float getRadiusControl() {
      return 4.0F * cornerRadiusMultiplier;
   }

   public static float getAnimationSpeed() {
      return animationSpeed;
   }

   public static void setAnimationSpeed(float var0) {
      animationSpeed = Math.max(0.1F, Math.min(3.0F, var0));
   }

   public static float getBlurIntensity() {
      return blurIntensity;
   }

   public static void setBlurIntensity(float var0) {
      blurIntensity = Math.max(0.0F, Math.min(1.0F, var0));
   }

   public static boolean isBlurEnabled() {
      return blurEnabled;
   }

   public static void setBlurEnabled(boolean var0) {
      blurEnabled = var0;
   }

   public static boolean isUiSounds() {
      return uiSounds;
   }

   public static void setUiSounds(boolean var0) {
      uiSounds = var0;
   }

   public static float getGuiScale() {
      return guiScale;
   }

   public static void setGuiScale(float var0) {
      guiScale = Math.max(0.5F, Math.min(2.0F, var0));
   }
}
