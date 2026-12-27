package healthindicators.gui;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.LinearGradientPaint;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.RoundRectangle2D.Float;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.io.InputStream;
import java.nio.IntBuffer;
import java.util.Objects;
import java.util.function.IntConsumer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;
import org.lwjgl.system.MemoryUtil;

@Environment(EnvType.CLIENT)
public final class ColorPickerPopup {
   public static final int WIDTH = 352;
   public static final int HEIGHT = 444;
   public static final int RESOLUTION = 2;
   private static final int FIELD_X = 28;
   private static final int FIELD_Y = 72;
   private static final int FIELD_W = 296;
   private static final int FIELD_H = 154;
   private static final int HUE_Y = 261;
   private static final int ALPHA_Y = 308;
   private static final int[] SWATCHES = new int[]{16777215, 15169469, 11438847, 7327743, 7399118, 11069083, 16045178, 16748651, 15756160, 2434348};
   private static final Identifier TEXTURE = Identifier.of("healthindicators", "studio_colour_picker");
   private static final Font REGULAR = font("Moon-Regular.otf");
   private static final Font MEDIUM = font("Moon-Medium.otf");
   private static final Font STRONG = font("Moon-SemiBold.otf");
   private final IntConsumer change;
   private final boolean opacity;
   private final int initial;
   private final long openedAt = System.nanoTime();
   private float hue;
   private float saturation;
   private float value;
   private float alpha;
   private float scale = 1.0F;
   private float x;
   private float y;
   private int drag = -1;
   private int hover = -1;
   private int lastEmitted;
   private int revision;
   private int uploadedRevision = -1;
   private boolean dirty = true;
   private BufferedImage frame;
   private BufferedImage chrome;
   private BufferedImage sv;
   private int svHue = -1;
   private NativeImageBackedTexture texture;
   private IntBuffer pixels;
   private final int[] uploadRow = new int[704];

   public ColorPickerPopup(int var1, boolean var2, IntConsumer var3) {
      this.opacity = var2;
      this.change = Objects.requireNonNull(var3);
      this.initial = var2 ? var1 : var1 | 0xFF000000;
      this.select(this.initial);
      this.lastEmitted = this.color();
   }

   private static Font font(String var0) {
      var0 = "assets/healthindicators/fonts/" + var0;

      try (InputStream var6 = ColorPickerPopup.class.getClassLoader().getResourceAsStream(var0)) {
         return var6 != null ? Font.createFont(0, var6) : new Font("SansSerif", 0, 12);
      } catch (Exception var4) {
         return new Font("SansSerif", 0, 12);
      }
   }

   private void select(int var1) {
      float[] var2 = Color.RGBtoHSB(var1 >> 16 & 0xFF, var1 >> 8 & 0xFF, var1 & 0xFF, null);
      this.hue = var2[0];
      this.saturation = var2[1];
      this.value = var2[2];
      this.alpha = (var1 >>> 24) / 255.0F;
      this.dirty = true;
   }

   public final int color() {
      return argb(this.hue, this.saturation, this.value, this.opacity ? this.alpha : 1.0F);
   }

   public static int argb(float var0, float var1, float var2, float var3) {
      return Math.round(Math.clamp(var3, 0.0F, 1.0F) * 255.0F) << 24
         | Color.HSBtoRGB(var0, Math.clamp(var1, 0.0F, 1.0F), Math.clamp(var2, 0.0F, 1.0F)) & 16777215;
   }

   public final int height() {
      return this.opacity ? 444 : 397;
   }

   private int presetsY() {
      return this.opacity ? 364 : 317;
   }

   private int footerY() {
      return this.opacity ? 388 : 341;
   }

   public final void layout(int var1, int var2) {
      this.scale = Math.max(0.01F, Math.min(0.8F, Math.min(Math.max(1.0F, var1 * 0.72F) / 352.0F, Math.max(1.0F, var2 * 0.68F) / this.height())));
      this.x = (var1 - 352.0F * this.scale) / 2.0F;
      this.y = (var2 - this.height() * this.scale) / 2.0F;
   }

   public final void render(DrawContext var1) {
      this.render(var1, 0.0 / 0.0, 0.0 / 0.0);
   }

   public final void render(DrawContext var1, double var2, double var4) {
      this.layout(var1.getScaledWindowWidth(), var1.getScaledWindowHeight());
      double var6 = Math.clamp((System.nanoTime() - this.openedAt) / 1.8E8, 0.0, 1.0);
      double var8 = 1.0 - Math.pow(1.0 - var6, 3.0);
      this.scale *= 0.96F + 0.04F * (float)var8;
      this.x = (var1.getScaledWindowWidth() - 352.0F * this.scale) / 2.0F;
      this.y = (var1.getScaledWindowHeight() - this.height() * this.scale) / 2.0F;
      int var12;
      if ((var12 = this.hit((var2 - this.x) / this.scale, (var4 - this.y) / this.scale)) != this.hover) {
         this.hover = var12;
         this.dirty = true;
      }

      BufferedImage var13 = this.image();
      if (this.texture == null) {
         this.texture = new StudioClickGuiScreen.WorkspaceTexture(var13.getWidth(), var13.getHeight());
         MinecraftClient.getInstance().getTextureManager().registerTexture(TEXTURE, this.texture);
         this.pixels = MemoryUtil.memIntBuffer(this.texture.getImage().imageId(), var13.getWidth() * var13.getHeight());
      }

      if (this.uploadedRevision != this.revision) {
         int[] var3 = ((DataBufferInt)var13.getRaster().getDataBuffer()).getData();
         int var14 = var13.getWidth();

         for (int var5 = 0; var5 < var13.getHeight(); var5++) {
            for (int var15 = 0; var15 < var14; var15++) {
               int var7 = var3[var5 * var14 + var15];
               this.uploadRow[var15] = var7 & -16711936 | var7 >>> 16 & 0xFF | (var7 & 0xFF) << 16;
            }

            this.pixels.put(var5 * var14, this.uploadRow, 0, var14);
         }

         this.texture.upload();
         this.uploadedRevision = this.revision;
      }

      var1.fill(0, 0, var1.getScaledWindowWidth(), var1.getScaledWindowHeight(), (int)(var8 * 135.0) << 24 | 460555);
      var1.getMatrices().pushMatrix();

      try {
         var1.getMatrices().translate(this.x, this.y);
         var1.getMatrices().scale(this.scale / 2.0F, this.scale / 2.0F);
         var1.drawTexture(RenderPipelines.GUI_TEXTURED, TEXTURE, 0, 0, 0.0F, 0.0F, var13.getWidth(), var13.getHeight(), var13.getWidth(), var13.getHeight());
      } finally {
         var1.getMatrices().popMatrix();
      }
   }

   public final BufferedImage image() {
      if (this.frame == null) {
         this.frame = new BufferedImage(704, this.height() << 1, 2);
      }

      if (!this.dirty) {
         return this.frame;
      } else {
         if (this.chrome == null) {
            this.chrome = this.chrome();
         }

         this.updateField();
         Graphics2D var1 = this.frame.createGraphics();

         try {
            var1.setComposite(AlphaComposite.Src);
            var1.drawImage(this.chrome, 0, 0, null);
            var1.setComposite(AlphaComposite.SrcOver);
            var1.scale(2.0, 2.0);
            hints(var1);
            var1.drawImage(this.sv, 28, 72, 296, 154, null);
            float var2 = 28.0F + this.saturation * 296.0F;
            float var3 = 72.0F + (1.0F - this.value) * 154.0F;
            circle(var1, var2, var3 + 1.0F, 7.0F, 1342177280);
            circle(var1, var2, var3, 6.0F, -1);
            circle(var1, var2, var3, 4.2F, this.color() | 0xFF000000);
            if (this.hover == -2) {
               round(var1, 262.0F, 25.0F, 62.0F, 28.0F, 8.0F, -13356485);
               text(var1, "Reset", 278.0F, 43.0F, 11.0F, -4474941, false);
            }

            right(var1, Math.round(this.hue * 360.0F) + "°", 324.0F, 251.0F, 11.0F, -2237981);
            thumb(var1, 28.0F + this.hue * 296.0F, 267.0F, argb(this.hue, 1.0F, 1.0F, 1.0F));
            if (this.opacity) {
               right(var1, Math.round(this.alpha * 100.0F) + "%", 324.0F, 298.0F, 11.0F, -2237981);
               Shape var7 = var1.getClip();
               Float var10 = new Float(28.0F, 308.0F, 296.0F, 12.0F, 12.0F, 12.0F);
               var1.clip(var10);
               checker(var1, 28, 308, 296, 12);
               var1.setPaint(new GradientPaint(28.0F, 0.0F, new Color(this.color() & 16777215, true), 324.0F, 0.0F, new Color(this.color() | 0xFF000000, true)));
               var1.fill(var10);
               var1.setClip(var7);
               thumb(var1, 28.0F + this.alpha * 296.0F, 314.0F, this.color() | 0xFF000000);
            }

            for (int var8 = 0; var8 < SWATCHES.length; var8++) {
               if ((this.color() & 16777215) == SWATCHES[var8] || this.hover == var8) {
                  circle(var1, 38 + var8 * 30, this.presetsY(), 12.0F, -724999);
                  circle(var1, 38 + var8 * 30, this.presetsY(), 10.0F, SWATCHES[var8] | 0xFF000000);
               }
            }

            int var9 = this.footerY();
            Shape var11 = var1.getClip();
            Float var4 = new Float(39.0F, var9 + 8, 16.0F, 16.0F, 8.0F, 8.0F);
            var1.clip(var4);
            checker(var1, 39, var9 + 8, 16, 16);
            var1.setColor(new Color(this.color(), true));
            var1.fill(var4);
            var1.setClip(var11);
            text(var1, String.format("#%06X", this.color() & 16777215), 64.0F, var9 + 21, 12.0F, -1514259, false);
            if (this.hover == -3) {
               round(var1, 222.0F, var9, 102.0F, 32.0F, 9.0F, -813105);
               text(var1, "Done", 257.0F, var9 + 21, 12.0F, -14609121, true);
            }
         } finally {
            var1.dispose();
         }

         this.dirty = false;
         this.revision++;
         return this.frame;
      }
   }

   private static void hints(Graphics2D var0) {
      var0.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
      var0.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
      var0.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
   }

   private BufferedImage chrome() {
      BufferedImage var1;
      Graphics2D var2 = (var1 = new BufferedImage(704, this.height() << 1, 2)).createGraphics();

      try {
         var2.scale(2.0, 2.0);
         hints(var2);

         for (int var3 = 10; var3 > 0; var3--) {
            round(var2, 12.0F - var3 * 0.6F, 10.0F - var3 * 0.2F, 328.0F + var3 * 1.2F, this.height() - 24 + var3, 20.0F + var3 * 0.5F, 83886080);
         }

         round(var2, 12.0F, 8.0F, 328.0F, this.height() - 24, 18.0F, -15263973);
         var2.setStroke(new BasicStroke(0.7F));
         var2.setColor(new Color(-13619145, true));
         var2.draw(new Float(12.0F, 8.0F, 328.0F, this.height() - 24, 36.0F, 36.0F));
         text(var2, "Colour picker", 28.0F, 36.0F, 17.0F, -723978, true);
         text(var2, "Find your perfect shade", 28.0F, 55.0F, 11.0F, -7435113, false);
         round(var2, 262.0F, 25.0F, 62.0F, 28.0F, 8.0F, -14342868);
         text(var2, "Reset", 278.0F, 43.0F, 11.0F, -4474941, false);
         text(var2, "Hue", 28.0F, 251.0F, 11.0F, -5593166, false);
         Float var7 = new Float(28.0F, 261.0F, 296.0F, 12.0F, 12.0F, 12.0F);
         Color[] var4 = new Color[]{Color.RED, Color.YELLOW, Color.GREEN, Color.CYAN, Color.BLUE, Color.MAGENTA, Color.RED};
         var2.setPaint(
            new LinearGradientPaint(28.0F, 261.0F, 324.0F, 261.0F, new float[]{0.0F, 0.16666667F, 0.33333334F, 0.5F, 0.6666667F, 0.8333333F, 1.0F}, var4)
         );
         var2.fill(var7);
         if (this.opacity) {
            text(var2, "Opacity", 28.0F, 298.0F, 11.0F, -5593166, false);
         }

         text(var2, "PRESETS", 28.0F, this.presetsY() - 21, 9.0F, -8290934, false);

         for (int var8 = 0; var8 < SWATCHES.length; var8++) {
            circle(var2, 38 + var8 * 30, this.presetsY(), 10.0F, SWATCHES[var8] | 0xFF000000);
         }

         int var9 = this.footerY();
         round(var2, 28.0F, var9, 174.0F, 32.0F, 8.0F, -14540248);
         round(var2, 222.0F, var9, 102.0F, 32.0F, 9.0F, -1607747);
         text(var2, "Done", 257.0F, var9 + 21, 12.0F, -14609121, true);
      } finally {
         var2.dispose();
      }

      return var1;
   }

   private void updateField() {
      int var1 = argb(this.hue, 1.0F, 1.0F, 1.0F);
      if (this.sv == null || this.svHue != var1) {
         this.svHue = var1;
         if (this.sv == null) {
            this.sv = new BufferedImage(592, 308, 2);
         }

         int[] var2 = ((DataBufferInt)this.sv.getRaster().getDataBuffer()).getData();
         int var3 = var1 >> 16 & 0xFF;
         int var4 = var1 >> 8 & 0xFF;
         var1 &= 255;

         for (int var5 = 0; var5 < 308; var5++) {
            for (int var6 = 0; var6 < 592; var6++) {
               int var7 = 255 + (var3 - 255) * var6 / 591;
               int var8 = 255 + (var4 - 255) * var6 / 591;
               int var9 = 255 + (var1 - 255) * var6 / 591;
               int var10 = 307 - var5;
               double var12 = Math.max(20.0 - var6 - 0.5, var6 + 0.5 - 572.0);
               double var14 = Math.max(20.0 - var5 - 0.5, var5 + 0.5 - 288.0);
               int var11 = var12 > 0.0 && var14 > 0.0 ? (int)Math.round(Math.clamp(20.5 - Math.sqrt(var12 * var12 + var14 * var14), 0.0, 1.0) * 255.0) : 255;
               var2[var5 * 592 + var6] = var11 << 24 | var7 * var10 / 307 << 16 | var8 * var10 / 307 << 8 | var9 * var10 / 307;
            }
         }
      }
   }

   private static void round(Graphics2D var0, float var1, float var2, float var3, float var4, float var5, int var6) {
      var0.setColor(new Color(var6, true));
      var0.fill(new Float(var1, var2, var3, var4, var5 * 2.0F, var5 * 2.0F));
   }

   private static void circle(Graphics2D var0, float var1, float var2, float var3, int var4) {
      var0.setColor(new Color(var4, true));
      var0.fill(new java.awt.geom.Ellipse2D.Float(var1 - var3, var2 - var3, var3 * 2.0F, var3 * 2.0F));
   }

   private static void thumb(Graphics2D var0, float var1, float var2, int var3) {
      circle(var0, var1, var2 + 1.0F, 9.0F, 1342177280);
      circle(var0, var1, var2, 8.0F, -15263973);
      circle(var0, var1, var2, 6.0F, -329476);
      circle(var0, var1, var2, 3.5F, var3);
   }

   private static void text(Graphics2D var0, String var1, float var2, float var3, float var4, int var5, boolean var6) {
      var0.setFont((var6 ? STRONG : REGULAR).deriveFont(var4));
      var0.setColor(new Color(var5, true));
      var0.drawString(var1, var2, var3);
   }

   private static void right(Graphics2D var0, String var1, float var2, float var3, float var4, int var5) {
      var0.setFont(MEDIUM.deriveFont(var4));
      var0.setColor(new Color(var5, true));
      var0.drawString(var1, var2 - var0.getFontMetrics().stringWidth(var1), var3);
   }

   private static void checker(Graphics2D var0, int var1, int var2, int var3, int var4) {
      for (byte var5 = 0; var5 < var4; var5 += 4) {
         for (byte var6 = 0; var6 < var3; var6 += 4) {
            var0.setColor(new Color((var6 + var5) / 4 % 2 == 0 ? -10330005 : -13027521, true));
            var0.fillRect(var1 + var6, var2 + var5, Math.min(4, var3 - var6), Math.min(4, var4 - var5));
         }
      }
   }

   private int hit(double var1, double var3) {
      if (var1 >= 262.0 && var1 <= 324.0 && var3 >= 25.0 && var3 <= 53.0) {
         return -2;
      } else if (var1 >= 222.0 && var1 <= 324.0 && var3 >= this.footerY() && var3 <= this.footerY() + 32) {
         return -3;
      } else {
         for (int var5 = 0; var5 < SWATCHES.length; var5++) {
            if (Math.pow(var1 - (38 + var5 * 30), 2.0) + Math.pow(var3 - this.presetsY(), 2.0) <= 144.0) {
               return var5;
            }
         }

         return -1;
      }
   }

   public final boolean click(double var1, double var3) {
      double var5 = (var1 - this.x) / this.scale;
      double var7 = (var3 - this.y) / this.scale;
      this.drag = -1;
      if (!Double.isFinite(var5) || !Double.isFinite(var7) || var5 < 12.0 || var5 > 340.0 || var7 < 8.0 || var7 > this.height() - 16) {
         return false;
      } else {
         int var9;
         if ((var9 = this.hit(var5, var7)) == -3) {
            return false;
         } else if (var9 == -2) {
            this.select(this.initial);
            this.publish();
            return true;
         } else if (var9 >= 0) {
            this.select(this.color() & 0xFF000000 | SWATCHES[var9]);
            this.publish();
            return true;
         } else {
            if (var5 >= 28.0 && var5 <= 324.0) {
               if (var7 >= 72.0 && var7 <= 226.0) {
                  this.drag = 0;
               } else if (var7 >= 254.0 && var7 <= 280.0) {
                  this.drag = 1;
               } else if (this.opacity && var7 >= 301.0 && var7 <= 327.0) {
                  this.drag = 2;
               }
            }

            this.drag(var1, var3);
            return true;
         }
      }
   }

   private void publish() {
      int var1;
      if ((var1 = this.color()) != this.lastEmitted) {
         this.lastEmitted = var1;
         this.change.accept(var1);
      }
   }

   public final void drag(double var1, double var3) {
      if (this.drag >= 0 && Double.isFinite(var1) && Double.isFinite(var3)) {
         float var5 = (float)Math.clamp(((var1 - this.x) / this.scale - 28.0) / 296.0, 0.0, 1.0);
         if (this.drag == 0) {
            this.saturation = var5;
            this.value = 1.0F - (float)Math.clamp(((var3 - this.y) / this.scale - 72.0) / 154.0, 0.0, 1.0);
         } else if (this.drag == 1) {
            this.hue = var5;
         } else {
            this.alpha = var5;
         }

         this.dirty = true;
         this.publish();
      }
   }

   public final void release() {
      this.drag = -1;
   }

   public final void close() {
      this.release();
      if (this.texture != null) {
         MinecraftClient.getInstance().getTextureManager().destroyTexture(TEXTURE);
      }

      this.texture = null;
      this.pixels = null;
      this.frame = this.chrome = this.sv = null;
      this.svHue = -1;
      this.dirty = true;
      this.uploadedRevision = -1;
   }
}
