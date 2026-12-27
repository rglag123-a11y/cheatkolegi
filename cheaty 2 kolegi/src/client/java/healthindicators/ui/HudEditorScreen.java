package healthindicators.ui;

import healthindicators.gui.StudioClickGuiScreen;
import healthindicators.utils.WallpaperManager;
import healthindicators.utils.PaletteColorHelper;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;

@Environment(EnvType.CLIENT)
public final class HudEditorScreen extends Screen {
   private static final List<String> IDS = List.of("watermark", "array-right", "keybinds", "soup-potions", "target", "cooldowns", "lyrics", "island");
   private static final List<String> NAMES = List.of(
      "Watermark", "Active modules", "Keybinds", "Potions", "Target HUD", "Cooldowns", "Spotify Lyrics", "Dynamic Island"
   );
   private static final int TEXT = -854785;
   private static final int MUTED = -4670765;
   private static final int ACCENT = -3032065;
   private static final int DOCK_HEIGHT = 33;
   private final Screen parent;
   private final long opened = System.nanoTime();
   private int selected = -1;
   private boolean dragging;
   private boolean snap;
   private boolean dockAtTop;
   private float shine = 0.35F;
   private final float[] focus = new float[IDS.size()];
   private long rendered;

   public HudEditorScreen(Screen var1) {
      super(Text.literal("HUD Editor"));
      this.parent = var1;
   }

   @Override
   protected final void init() {
      HudLayoutManager.preview("watermark", 8.0F, 8.0F, 155.0F, 22.0F, false);
      HudLayoutManager.preview("array-right", this.width - 8, 8.0F, 100.0F, 54.0F, true);
      HudLayoutManager.preview("keybinds", 8.0F, this.height * 0.32F, 106.0F, 38.0F, false);
      HudLayoutManager.preview("soup-potions", 8.0F, this.height * 0.5F, 94.0F, 39.0F, false);
      HudLayoutManager.preview("target", this.width * 0.5F - 72.0F, this.height * 0.66F, 144.0F, 45.0F, false);
      HudLayoutManager.preview("cooldowns", 8.0F, this.height * 0.7F, 106.0F, 31.0F, false);
      HudLayoutManager.preview("lyrics", this.width * 0.5F - 80.0F, this.height * 0.4F, 160.0F, 30.0F, false);
      HudLayoutManager.preview("island", this.width * 0.5F - 70.0F, 42.0F, 140.0F, 27.0F, false);
      this.placeDock();
   }

   @Override
   public final void renderBackground(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
      context.fillGradient(0, 0, this.width, this.height, 537990178, 1074861090);
   }

   @Override
   public final void render(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
      long var5 = System.nanoTime();
      double var7 = this.rendered == 0L ? 0.016666666666666666 : Math.clamp((var5 - this.rendered) / 1.0E9, 0.0, 0.05);
      this.rendered = var5;
      boolean var11 = WallpaperManager.animations;
      float var12 = var11 ? (float)Math.clamp((var5 - this.opened) / 2.0E8, 0.0, 1.0) : 1.0F;
      float var6 = Math.clamp((float)(mouseX - this.dockX()) / this.dockWidth(), 0.0F, 1.0F);
      this.shine = this.shine + (var6 - this.shine) * (float)(var11 ? -Math.expm1(-var7 * 11.0) : 1.0);
      if (this.snap) {
         for (byte var13 = 0; var13 < this.width; var13 += 16) {
            context.fill(var13, 0, var13 + 1, this.height, 433968372);
         }

         for (byte var14 = 0; var14 < this.height; var14 += 16) {
            context.fill(0, var14, this.width, var14 + 1, 433968372);
         }
      }

      int var15 = this.dock().contains(mouseX, mouseY) ? -1 : this.widgetAt(mouseX, mouseY);

      for (int var9 = 0; var9 < IDS.size(); var9++) {
         float var10 = var9 == this.selected ? 1.0F : (var9 == var15 ? 0.72F : 0.0F);
         this.focus[var9] = this.focus[var9] + (var10 - this.focus[var9]) * (float)(var11 ? -Math.expm1(-var7 * 22.0) : 1.0);
         if (var9 != this.selected) {
            this.drawWidget(context, var9, this.focus[var9], var12);
         }
      }

      if (this.selected >= 0) {
         this.drawWidget(context, this.selected, this.focus[this.selected], var12);
      }

      this.drawDock(context, mouseX, mouseY, var12);
   }

   private void drawWidget(DrawContext var1, int var2, float var3, float var4) {
      HudLayoutManager.HudBounds var5;
      float var6 = (var5 = this.widget(var2)).x();
      float var7 = var5.y();
      float var8 = var5.width();
      float var12 = var5.height();
      if (!HudLayoutManager.visibleInHud(IDS.get(var2))) {
         panel(var1, var6, var7, var8, var12, 6.0F, PaletteColorHelper.mix(1730158898, -1455606697, var3), var4);
         panel(var1, var6 + 7.0F, var7 + 1.0F, var8 - 14.0F, 0.8F, 0.4F, 1637321142, var4);
         centered(
            var1,
            NAMES.get(var2),
            var6 + var8 / 2.0F,
            var7 + var12 / 2.0F - 4.0F,
            Math.min(8.0F, (var8 - 8.0F) / HudFontAtlas.MEDIUM.width(NAMES.get(var2), 1.0F)),
            -854785,
            var4
         );
      }

      if (var3 > 0.02F) {
         int var9 = Math.round(var6);
         int var10 = Math.round(var7);
         int var14 = Math.min(this.width, Math.round(var6 + var8));
         int var13 = Math.min(this.height, Math.round(var7 + var12));
         int var11 = tint(-489043969, var4 * var3);
         var1.fill(var9 + 4, var10, var14 - 4, var10 + 1, var11);
         var1.fill(var9 + 4, var13 - 1, var14 - 4, var13, var11);
         var1.fill(var9, var10 + 4, var9 + 1, var13 - 4, var11);
         var1.fill(var14 - 1, var10 + 4, var14, var13 - 4, var11);
         if (var2 == this.selected) {
            panel(var1, var9, var10, 4.0F, 4.0F, 1.0F, -3032065, var4);
            panel(var1, var14 - 4, var10, 4.0F, 4.0F, 1.0F, -3032065, var4);
            panel(var1, var9, var13 - 4, 4.0F, 4.0F, 1.0F, -3032065, var4);
            panel(var1, var14 - 4, var13 - 4, 4.0F, 4.0F, 1.0F, -3032065, var4);
         }
      }

      if (this.dragging && var2 == this.selected) {
         int var16 = tint(1439808511, var4);
         int var17 = Math.round(var6);
         int var15 = Math.round(var7);
         var1.fill(0, var15, var17, var15 + 1, var16);
         var1.fill(var17, 0, var17 + 1, var15, var16);
      }
   }

   private void drawDock(DrawContext var1, int var2, int var3, float var4) {
      int var5 = this.dockX();
      int var6 = this.dockY();
      int var7 = this.dockWidth();
      panel(var1, var5, var6 + 3, var7, 33.0F, 10.0F, 1880099613, var4);
      panel(var1, var5, var6, var7, 33.0F, 10.0F, -1163551545, var4);
      panel(var1, var5 + 0.65F, var6 + 0.65F, var7 - 1.3F, 31.7F, 9.5F, -317057240, var4);
      float var8 = var5 + 8 + Math.max(0, var7 - 80) * this.shine;
      panel(var1, var8, var6 + 0.7F, 64.0F, 0.85F, 0.4F, -572204545, var4);
      String var11 = this.selected < 0 ? "HUD layout" : NAMES.get(this.selected);
      HudLayoutManager.HudBounds var9;
      String var12 = (var9 = this.selected < 0 ? null : this.widget(this.selected)) == null
         ? "Drag widgets / Tab to select"
         : "X " + Math.round(var9.x()) + "    Y " + Math.round(var9.y());
      float var10;
      if ((var10 = var7 - this.unit() * 3 - 22.0F) >= 30.0F) {
         text(var1, HudFontAtlas.BOLD, var11, var5 + 10, var6 + 7, Math.min(9.5F, var10 / HudFontAtlas.BOLD.width(var11, 1.0F)), -854785, var4);
         text(var1, HudFontAtlas.MEDIUM, var12, var5 + 10, var6 + 20, Math.min(7.0F, var10 / HudFontAtlas.MEDIUM.width(var12, 1.0F)), -4670765, var4);
      }

      this.button(var1, "Snap", 0, var2, var3, this.snap, var4);
      this.button(var1, "Reset", 1, var2, var3, false, var4);
      this.button(var1, "Done", 2, var2, var3, true, var4);
   }

   private void button(DrawContext var1, String var2, int var3, int var4, int var5, boolean var6, float var7) {
      HudLayoutManager.HudBounds var8;
      boolean hovered = (var8 = this.control(var3)).contains(var4, var5);
      boolean var9;
      int col = (var9 = var3 == 2) ? (hovered ? -1582593 : -3032065) : (var6 ? -1737928022 : (hovered ? -1872537216 : 1430206287));
      panel(var1, var8.x(), var8.y(), var8.width(), var8.height(), 6.0F, col, var7);
      centered(var1, var2, var8.x() + var8.width() / 2.0F, var8.y() + 6.0F, 8.0F, var9 ? -14477767 : -854785, var7);
   }

   private HudLayoutManager.HudBounds widget(int var1) {
      return this.previewBounds(IDS.get(var1));
   }

   public final HudLayoutManager.HudBounds previewBounds(String var1) {
      return HudLayoutManager.bounds(var1, this.width, this.height);
   }

   private int widgetAt(double var1, double var3) {
      if (this.selected >= 0 && this.widget(this.selected).contains(var1, var3)) {
         return this.selected;
      } else {
         for (int var5 = IDS.size() - 1; var5 >= 0; var5--) {
            if (this.widget(var5).contains(var1, var3)) {
               return var5;
            }
         }

         return -1;
      }
   }

   private int dockWidth() {
      return Math.min(254, this.width - 12);
   }

   private int dockX() {
      return (this.width - this.dockWidth()) / 2;
   }

   private int dockY() {
      return this.dockAtTop ? 6 : this.height - 33 - 9;
   }

   private int unit() {
      return this.dockWidth() >= 224 ? 37 : 30;
   }

   private HudLayoutManager.HudBounds dock() {
      return new HudLayoutManager.HudBounds(this.dockX(), this.dockY(), this.dockWidth(), 33.0F);
   }

   private HudLayoutManager.HudBounds control(int var1) {
      return new HudLayoutManager.HudBounds(this.dockX() + this.dockWidth() - 5 - (3 - var1) * this.unit(), this.dockY() + 6, this.unit() - 3, 21.0F);
   }

   private void placeDock() {
      this.dockAtTop = true;
      if (this.selected >= 0) {
         HudLayoutManager.HudBounds var1 = this.widget(this.selected);
         HudLayoutManager.HudBounds var2 = this.dock();
         this.dockAtTop = var1.x() + var1.width() <= var2.x()
            || var1.x() >= var2.x() + var2.width()
            || var1.y() + var1.height() <= var2.y()
            || var1.y() >= var2.y() + var2.height();
      }
   }

   private static int tint(int var0, float var1) {
      return PaletteColorHelper.alpha(var0, var1 * (var0 >>> 24) / 255.0);
   }

   private static void panel(DrawContext var0, float var1, float var2, float var3, float var4, float var5, int var6, float var7) {
      SoftPanelRenderer.smoothPanel(var0, var1, var2, var3, var4, var5, tint(var6, var7));
   }

   private static void text(DrawContext var0, HudFontAtlas var1, String var2, float var3, float var4, float var5, int var6, float var7) {
      var1.draw(var0, var2, var3, var4, var5, tint(var6, var7));
   }

   private static void centered(DrawContext var0, String var1, float var2, float var3, float var4, int var5, float var6) {
      text(var0, HudFontAtlas.MEDIUM, var1, var2 - HudFontAtlas.MEDIUM.width(var1, var4) / 2.0F, var3, var4, var5, var6);
   }

   @Override
   public final boolean mouseClicked(Click click, boolean doubled) {
      if (click.button() != 0) {
         return super.mouseClicked(click, doubled);
      } else {
         double var3 = click.x();
         double var5 = click.y();
         if (this.dock().contains(var3, var5)) {
            if (this.control(2).contains(var3, var5)) {
               this.close();
            } else if (this.control(1).contains(var3, var5)) {
               HudLayoutManager.reset();
               this.selected = -1;
               this.placeDock();
            } else if (this.control(0).contains(var3, var5)) {
               this.snap = !this.snap;
            }

            return true;
         } else {
            this.selected = this.widgetAt(var3, var5);
            this.dragging = this.selected >= 0 && HudLayoutManager.startDrag(IDS.get(this.selected), var3, var5, this.width, this.height);
            if (!this.dragging) {
               this.placeDock();
            }

            return this.dragging;
         }
      }
   }

   @Override
   public final boolean mouseDragged(Click click, double offsetX, double offsetY) {
      if (this.dragging && click.button() == 0) {
         HudLayoutManager.dragTo(click.x(), click.y(), this.width, this.height, this.snap ? 8 : 0);
         return true;
      } else {
         return super.mouseDragged(click, offsetX, offsetY);
      }
   }

   @Override
   public final boolean mouseReleased(Click click) {
      if (this.dragging && click.button() == 0) {
         HudLayoutManager.finishDrag();
         this.dragging = false;
         this.placeDock();
         return true;
      } else {
         return super.mouseReleased(click);
      }
   }

   @Override
   public final boolean keyPressed(KeyInput input) {
      if (input.key() == StudioClickGuiScreen.guiKey() || input.key() == 257) {
         this.close();
         return true;
      } else if (input.key() == 258 && !this.dragging) {
         int var5 = (input.modifiers() & 1) == 0 ? 1 : -1;
         this.selected = this.selected < 0 ? (var5 > 0 ? 0 : IDS.size() - 1) : Math.floorMod(this.selected + var5, IDS.size());
         this.placeDock();
         return true;
      } else {
         if (this.selected >= 0 && !this.dragging) {
            int var2 = (input.modifiers() & 1) != 0 ? 8 : 1;
            int var3 = input.key() == 263 ? -var2 : (input.key() == 262 ? var2 : 0);
            var2 = input.key() == 265 ? -var2 : (input.key() == 264 ? var2 : 0);
            if (var3 != 0 || var2 != 0) {
               HudLayoutManager.nudge(IDS.get(this.selected), var3, var2, this.width, this.height);
               this.placeDock();
               return true;
            }
         }

         return super.keyPressed(input);
      }
   }

   @Override
   public final void close() {
      this.client.setScreen(this.parent);
   }

   @Override
   public final void removed() {
      HudLayoutManager.finishDrag();
      this.dragging = false;
      super.removed();
   }
}
