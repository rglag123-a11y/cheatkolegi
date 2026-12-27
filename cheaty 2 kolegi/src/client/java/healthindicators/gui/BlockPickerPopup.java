package healthindicators.gui;

import healthindicators.features.BlockEspModule;
import healthindicators.settings.TextSetting;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.font.TextLayout;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D.Float;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.io.InputStream;
import java.nio.IntBuffer;
import java.text.Normalizer;
import java.text.Normalizer.Form;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import org.lwjgl.system.MemoryUtil;

@Environment(EnvType.CLIENT)
public final class BlockPickerPopup {
   public static final int WIDTH = 560;
   public static final int HEIGHT = 600;
   private static final int ROW_TOP = 184;
   private static final int ROW_HEIGHT = 52;
   private static final int ROWS = 6;
   private static final Rectangle SEARCH = new Rectangle(24, 79, 512, 42);
   private static final Rectangle CLOSE = new Rectangle(500, 21, 36, 36);
   private static final Rectangle SELECTED_ONLY = new Rectangle(24, 134, 148, 30);
   private static final Rectangle CLEAR = new Rectangle(180, 134, 128, 30);
   private static final Rectangle COUNT = new Rectangle(320, 134, 216, 30);
   private static final Rectangle LIST = new Rectangle(24, 174, 512, 328);
   private static final Rectangle CANCEL = new Rectangle(284, 542, 104, 34);
   private static final Rectangle APPLY = new Rectangle(400, 542, 136, 34);
   private static final Identifier TEXTURE = Identifier.of("healthindicators", "block_picker");
   private static final Font FONT = font("Moon-Regular.otf");
   private static final Font BOLD = font("Moon-SemiBold.otf");
   private final TextSetting selection;
   private final String description;
   private final Runnable changed;
   private final int accent;
   private final List<Block> all;
   private final Map<Block, String> searchText = new IdentityHashMap<>();
   private final Set<Identifier> selected = new TreeSet<>(Comparator.comparing(Identifier::toString));
   private List<Block> matches = List.of();
   private String query = "";
   private String message = "";
   private boolean selectedOnly;
   private boolean searchFocused = true;
   private boolean selectAll;
   private boolean dirty = true;
   private int scroll;
   private int hover = -1;
   private int keyboardRow = -1;
   private int revision;
   private int uploaded = -1;
   private float x;
   private float y;
   private float scale = 1.0F;
   private BufferedImage frame;
   private NativeImageBackedTexture texture;
   private IntBuffer pixels;
   private final int[] uploadRow = new int[1120];

   public BlockPickerPopup(BlockEspModule var1, int var2, Runnable var3) {
      this(var1.blockSelection(), var1.selectedBlocks(), "Choose which blocks Block ESP highlights.", var2, var3);
   }

   public BlockPickerPopup(TextSetting var1, Set<Block> var2, String var3, int var4, Runnable var5) {
      this.selection = Objects.requireNonNull(var1);
      this.description = Objects.requireNonNull(var3);
      this.changed = Objects.requireNonNull(var5);
      this.accent = var4 & 16777215;

      for (Block var8 : var2) {
         this.selected.add(Registries.BLOCK.getId(var8));
      }

      this.all = Registries.BLOCK
         .stream()
         .filter(var0 -> !var0.getDefaultState().isAir() && var0 != Blocks.STRUCTURE_VOID)
         .sorted(
            Comparator.<Block, String>comparing(var0 -> var0.getName().getString(), String.CASE_INSENSITIVE_ORDER)
               .thenComparing(var0 -> Registries.BLOCK.getId(var0).toString())
         )
         .toList();

      for (Block var9 : this.all) {
         Identifier var10 = Registries.BLOCK.getId(var9);
         this.searchText.put(var9, normalize(var9.getName().getString() + " " + var10 + " " + var10.getPath().replace('_', ' ')));
      }

      this.filter();
   }

   private static Font font(String var0) {
      try (InputStream var5 = BlockPickerPopup.class.getResourceAsStream("/assets/healthindicators/fonts/" + var0)) {
         return var5 != null ? Font.createFont(0, var5) : new Font("SansSerif", 0, 14);
      } catch (Exception var4) {
         return new Font("SansSerif", 0, 14);
      }
   }

   private static String normalize(String var0) {
      return Normalizer.normalize(var0.toLowerCase(Locale.ROOT).replace('ł', 'l'), Form.NFD).replaceAll("\\p{M}", "");
   }

   private void filter() {
      String[] var1 = normalize(this.query.strip()).split("\\s+");
      this.matches = this.all.stream().filter(var2 -> {
         Identifier var3 = Registries.BLOCK.getId(var2);
         if (this.selectedOnly && !this.selected.contains(var3)) {
            return false;
         } else {
            String var6 = this.searchText.get(var2);

            for (String var5 : var1) {
               if (!var6.contains(var5)) {
                  return false;
               }
            }

            return true;
         }
      }).toList();
      this.scroll = Math.clamp((long)this.scroll, 0, Math.max(0, this.matches.size() - 6));
      this.keyboardRow = -1;
      this.hover = -1;
      this.dirty = true;
   }

   private static String storedId(Identifier var0) {
      return var0.getNamespace().equals("minecraft") ? var0.getPath() : var0.toString();
   }

   private String storedSelection() {
      return this.selected.stream().map(BlockPickerPopup::storedId).collect(Collectors.joining(", "));
   }

   private void toggle(int var1) {
      if (var1 >= 0 && var1 < this.matches.size()) {
         Identifier var2 = Registries.BLOCK.getId(this.matches.get(var1));
         this.message = "";
         if (!this.selected.remove(var2)) {
            if (this.selected.size() >= 32) {
               this.message = "You can select up to 32 blocks.";
               this.dirty = true;
               return;
            }

            this.selected.add(var2);
            if (this.storedSelection().length() > 1024) {
               this.selected.remove(var2);
               this.message = "Selection is full. Remove a block to add another.";
               this.dirty = true;
               return;
            }
         }

         if (this.selectedOnly) {
            this.filter();
         } else {
            this.dirty = true;
         }
      }
   }

   private void apply() {
      String var1;
      if (!(var1 = this.storedSelection()).equals(this.selection.getText())) {
         this.selection.setText(var1);
         this.changed.run();
      }
   }

   public final void layout(int var1, int var2) {
      this.scale = Math.max(0.01F, Math.min(1.0F, Math.min(Math.max(1.0F, var1 - 24.0F) / 560.0F, Math.max(1.0F, var2 - 24.0F) / 600.0F)));
      this.x = (var1 - 560.0F * this.scale) / 2.0F;
      this.y = (var2 - 600.0F * this.scale) / 2.0F;
   }

   private int row(double var1, double var3) {
      return var1 >= 32.0 && var1 < 520.0 && var3 >= 184.0 && var3 < 496.0 ? this.scroll + (int)((var3 - 184.0) / 52.0) : -1;
   }

   public final void render(DrawContext var1, double var2, double var4) {
      this.layout(var1.getScaledWindowWidth(), var1.getScaledWindowHeight());
      int var10;
      if ((var10 = this.row((var2 - this.x) / this.scale, (var4 - this.y) / this.scale)) != this.hover) {
         this.hover = var10;
         this.dirty = true;
      }

      BufferedImage var11 = this.image();
      if (this.texture == null) {
         this.texture = new StudioClickGuiScreen.WorkspaceTexture(var11.getWidth(), var11.getHeight());
         MinecraftClient.getInstance().getTextureManager().registerTexture(TEXTURE, this.texture);
         this.pixels = MemoryUtil.memIntBuffer(this.texture.getImage().imageId(), var11.getWidth() * var11.getHeight());
      }

      if (this.uploaded != this.revision) {
         int[] var3 = ((DataBufferInt)var11.getRaster().getDataBuffer()).getData();
         int var12 = var11.getWidth();

         for (int var5 = 0; var5 < var11.getHeight(); var5++) {
            for (int var6 = 0; var6 < var12; var6++) {
               int var7 = var3[var5 * var12 + var6];
               this.uploadRow[var6] = var7 & -16711936 | var7 >>> 16 & 0xFF | (var7 & 0xFF) << 16;
            }

            this.pixels.put(var5 * var12, this.uploadRow, 0, var12);
         }

         this.texture.upload();
         this.uploaded = this.revision;
      }

      var1.fill(0, 0, var1.getScaledWindowWidth(), var1.getScaledWindowHeight(), -1610152181);
      var1.getMatrices().pushMatrix();

      try {
         var1.getMatrices().translate(this.x, this.y);
         var1.getMatrices().scale(this.scale / 2.0F, this.scale / 2.0F);
         var1.drawTexture(RenderPipelines.GUI_TEXTURED, TEXTURE, 0, 0, 0.0F, 0.0F, var11.getWidth(), var11.getHeight(), var11.getWidth(), var11.getHeight());
      } finally {
         var1.getMatrices().popMatrix();
      }
   }

   public final BufferedImage image() {
      if (this.frame == null) {
         this.frame = new BufferedImage(1120, 1200, 2);
      }

      if (!this.dirty) {
         return this.frame;
      } else {
         Graphics2D var1 = this.frame.createGraphics();

         try {
            var1.setComposite(AlphaComposite.Clear);
            var1.fillRect(0, 0, this.frame.getWidth(), this.frame.getHeight());
            var1.setComposite(AlphaComposite.SrcOver);
            var1.scale(2.0, 2.0);
            var1.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            var1.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            round(var1, 1, 1, 558, 598, 18, -15263971);
            var1.setColor(new Color(-12962493, true));
            var1.draw(new Float(1.5F, 1.5F, 557.0F, 597.0F, 36.0F, 36.0F));
            textBox(var1, "Select blocks", 24, 24, 456, 30, 21.0F, -658694, true, false);
            textBox(var1, this.description, 24, 56, 512, 18, 12.0F, -5988178, false, false);
            var1.setColor(new Color(-4277816, true));
            var1.setStroke(new BasicStroke(1.8F, 1, 1));
            float var2 = (float)CLOSE.getCenterX();
            float var3 = (float)CLOSE.getCenterY();
            var1.draw(new java.awt.geom.Line2D.Float(var2 - 4.0F, var3 - 4.0F, var2 + 4.0F, var3 + 4.0F));
            var1.draw(new java.awt.geom.Line2D.Float(var2 + 4.0F, var3 - 4.0F, var2 - 4.0F, var3 + 4.0F));
            round(var1, SEARCH, 10, -14606040);
            if (this.searchFocused) {
               var1.setColor(new Color(this.accent));
               var1.setStroke(new BasicStroke(1.0F));
               var1.draw(new Float(SEARCH.x, SEARCH.y, SEARCH.width, SEARCH.height, 20.0F, 20.0F));
            }

            var1.setColor(new Color(-5593932, true));
            var1.setStroke(new BasicStroke(1.8F, 1, 1));
            var1.draw(new java.awt.geom.Ellipse2D.Float(39.0F, 91.0F, 13.0F, 13.0F));
            var1.draw(new java.awt.geom.Line2D.Float(50.0F, 102.0F, 57.0F, 109.0F));
            if (this.selectAll && !this.query.isEmpty()) {
               round(var1, 67, 88, Math.min(420, var1.getFontMetrics(FONT.deriveFont(14.0F)).stringWidth(this.query) + 4), 24, 3, 1431058773);
            }

            textBox(
               var1,
               this.query.isEmpty() ? "Search blocks or IDs…" : this.query,
               68,
               SEARCH.y,
               448,
               SEARCH.height,
               14.0F,
               this.query.isEmpty() ? -7830897 : -922123,
               false,
               false
            );
            round(var1, SELECTED_ONLY, 8, this.selectedOnly ? 1426063360 | this.accent : -14408917);
            textBox(var1, "Selected only", SELECTED_ONLY, 12.0F, this.selectedOnly ? 0xFF000000 | this.accent : -4212279, true, true);
            round(var1, CLEAR, 8, -14408917);
            textBox(var1, "Clear selection", CLEAR, 12.0F, -4212279, false, true);
            textBox(var1, this.selected.size() + " of 32 selected", COUNT, 12.0F, -3423021, false, true);
            round(var1, LIST, 10, -15658730);
            if (this.matches.isEmpty()) {
               textBox(var1, this.selectedOnly ? "No selected blocks match" : "No blocks found", 40, 311, 480, 26, 18.0F, -2830627, true, true);
               textBox(var1, "Try a different name or block ID.", 40, 343, 480, 20, 13.0F, -7633514, false, true);
            }

            for (int var10 = 0; var10 < 6 && this.scroll + var10 < this.matches.size(); var10++) {
               int var13 = this.scroll + var10;
               int var4 = 184 + var10 * 52;
               Block var5 = this.matches.get(var13);
               Identifier var6 = Registries.BLOCK.getId(var5);
               boolean var7;
               if ((var7 = this.selected.contains(var6)) || var13 == this.hover || var13 == this.keyboardRow) {
                  round(var1, 32, var4, 488, 48, 8, var7 ? 671088640 | this.accent : -14343380);
               }

               blockLabel(var1, var5.getName().getString(), var6.toString(), var4);
               round(var1, 486, var4 + 13, 22, 22, 5, var7 ? 0xFF000000 | this.accent : -13356995);
               if (var7) {
                  var1.setColor(new Color(-14410968, true));
                  var1.setStroke(new BasicStroke(2.0F, 1, 1));
                  var1.drawLine(491, var4 + 24, 495, var4 + 28);
                  var1.drawLine(495, var4 + 28, 503, var4 + 20);
               }
            }

            if (this.matches.size() > 6) {
               int var11 = Math.max(18, 1848 / this.matches.size());
               round(var1, 527, 184, 3, 308, 1, -14080977);
               round(var1, 527, 184 + (308 - var11) * this.scroll / (this.matches.size() - 6), 3, var11, 1, -7702129);
            }

            String var12 = this.matches.size() + (this.matches.size() == 1 ? " result" : " results") + " · Click blocks to select";
            textBox(var1, this.message.isEmpty() ? var12 : this.message, 24, 508, 512, 28, 12.0F, this.message.isEmpty() ? -6515544 : -1005645, false, false);
            round(var1, CANCEL, 9, -14080721);
            textBox(var1, "Cancel", CANCEL, 13.0F, -3620655, true, true);
            round(var1, APPLY, 9, 0xFF000000 | this.accent);
            textBox(var1, "Apply", APPLY, 13.0F, -14608094, true, true);
            textBox(var1, "Enter: apply   Esc: cancel", 24, 542, 248, 34, 11.0F, -7568488, false, false);
         } finally {
            var1.dispose();
         }

         this.dirty = false;
         this.revision++;
         return this.frame;
      }
   }

   private static void round(Graphics2D var0, int var1, int var2, int var3, int var4, int var5, int var6) {
      var0.setColor(new Color(var6, true));
      var0.fill(new Float(var1, var2, var3, var4, var5 << 1, var5 << 1));
   }

   private static void round(Graphics2D var0, Rectangle var1, int var2, int var3) {
      round(var0, var1.x, var1.y, var1.width, var1.height, var2, var3);
   }

   private static void textBox(Graphics2D var0, String var1, Rectangle var2, float var3, int var4, boolean var5, boolean var6) {
      textBox(var0, var1, var2.x, var2.y, var2.width, var2.height, var3, var4, var5, var6);
   }

   private static void textBox(Graphics2D var0, String var1, int var2, int var3, int var4, int var5, float var6, int var7, boolean var8, boolean var9) {
      if (!var1.isEmpty()) {
         TextLayout var10;
         Rectangle2D var11 = (var10 = fitted(var0, var1, var4, var6, var8)).getBounds();
         Shape var12 = var0.getClip();
         var0.clipRect(var2, var3, var4, var5);
         var0.setColor(new Color(var7, true));
         var10.draw(var0, (float)(var9 ? var2 + var4 / 2.0 - var11.getCenterX() : var2 - var11.getX()), (float)(var3 + var5 / 2.0 - var11.getCenterY()));
         var0.setClip(var12);
      }
   }

   private static TextLayout fitted(Graphics2D var0, String var1, int var2, float var3, boolean var4) {
      Font var5 = (var4 ? BOLD : FONT).deriveFont(var3);
      TextLayout var6;
      if ((var6 = new TextLayout(var1, var5, var0.getFontRenderContext())).getBounds().getWidth() > var2 - 8) {
         do {
            var1 = var1.substring(0, var1.offsetByCodePoints(var1.length(), -1));
            var6 = new TextLayout(var1 + "…", var5, var0.getFontRenderContext());
         } while (!var1.isEmpty() && var6.getBounds().getWidth() > var2 - 8);
      }

      return var6;
   }

   private static void blockLabel(Graphics2D var0, String var1, String var2, int var3) {
      TextLayout var9 = fitted(var0, var1.isEmpty() ? var2 : var1, 426, 14.0F, true);
      TextLayout var10 = fitted(var0, var2, 426, 11.0F, false);
      Rectangle2D var4 = var9.getBounds();
      Rectangle2D var5 = var10.getBounds();
      double var7 = var3 + (48.0 - var4.getHeight() - 5.0 - var5.getHeight()) / 2.0;
      Shape var6 = var0.getClip();
      var0.clipRect(44, var3 + 4, 426, 40);
      var0.setColor(new Color(-988171, true));
      var9.draw(var0, (float)(44.0 - var4.getX()), (float)(var7 - var4.getY()));
      var0.setColor(new Color(-6712667, true));
      var10.draw(var0, (float)(44.0 - var5.getX()), (float)(var7 + var4.getHeight() + 5.0 - var5.getY()));
      var0.setClip(var6);
   }

   public final boolean click(double var1, double var3) {
      double var5 = (var1 - this.x) / this.scale;
      double var7 = (var3 - this.y) / this.scale;
      if (var5 < 0.0 || var5 >= 560.0 || var7 < 0.0 || var7 >= 600.0) {
         return false;
      } else if (CLOSE.contains(var5, var7)) {
         return false;
      } else if (APPLY.contains(var5, var7)) {
         this.apply();
         return false;
      } else if (CANCEL.contains(var5, var7)) {
         return false;
      } else if (SEARCH.contains(var5, var7)) {
         this.searchFocused = true;
         this.selectAll = false;
         this.dirty = true;
         return true;
      } else {
         this.searchFocused = false;
         this.selectAll = false;
         this.dirty = true;
         if (SELECTED_ONLY.contains(var5, var7)) {
            this.selectedOnly = !this.selectedOnly;
            this.scroll = 0;
            this.filter();
            return true;
         } else if (CLEAR.contains(var5, var7)) {
            this.selected.clear();
            this.message = "";
            this.filter();
            return true;
         } else {
            this.toggle(this.row(var5, var7));
            return true;
         }
      }
   }

   public final void scroll(double var1, double var3, double var5) {
      double var7 = (var1 - this.x) / this.scale;
      double var9 = (var3 - this.y) / this.scale;
      if (LIST.contains(var7, var9)) {
         int var11;
         if ((var11 = (int)Math.clamp(this.scroll - Math.signum(var5) * 3.0, 0.0, (double)Math.max(0, this.matches.size() - 6))) != this.scroll) {
            this.scroll = var11;
            this.keyboardRow = -1;
            this.hover = -1;
            this.dirty = true;
         }
      }
   }

   private void query(String var1) {
      this.query = var1.substring(0, Math.min(80, var1.length()));
      this.scroll = 0;
      this.selectAll = false;
      this.filter();
   }

   public final void type(int var1) {
      if (this.searchFocused && Character.isValidCodePoint(var1) && !Character.isISOControl(var1)) {
         this.query((this.selectAll ? "" : this.query) + new String(Character.toChars(var1)));
      }
   }

   public final boolean key(int var1, int var2, String var3) {
      if (var1 == 256) {
         return false;
      } else if (var1 != 257 && var1 != 335) {
         boolean var4;
         if ((var4 = (var2 & 2) != 0) && var1 == 70) {
            this.searchFocused = true;
            this.selectAll = true;
            this.dirty = true;
            return true;
         } else if (var1 == 258) {
            this.searchFocused = !this.searchFocused;
            this.keyboardRow = this.searchFocused ? -1 : this.scroll;
            this.dirty = true;
            return true;
         } else {
            if (this.searchFocused) {
               if (var4 && var1 == 65) {
                  this.selectAll = true;
                  this.dirty = true;
               } else if (var4 && var1 == 86 && var3 != null) {
                  this.query((this.selectAll ? "" : this.query) + var3.replaceAll("[\\p{Cntrl}]", " "));
               } else if (var1 == 259) {
                  if (this.selectAll) {
                     this.query("");
                  } else if (!this.query.isEmpty()) {
                     this.query(this.query.substring(0, this.query.offsetByCodePoints(this.query.length(), -1)));
                  }
               } else if (var1 == 261) {
                  this.query("");
               }
            }

            if (var1 == 264 || var1 == 265) {
               this.searchFocused = false;
               this.keyboardRow = Math.clamp(
                  this.keyboardRow < 0 ? this.scroll : this.keyboardRow + (var1 == 264 ? 1 : -1), 0, Math.max(0, this.matches.size() - 1)
               );
               this.scroll = Math.clamp(
                  this.keyboardRow < this.scroll ? this.keyboardRow : Math.max(this.scroll, this.keyboardRow - 6 + 1), 0, Math.max(0, this.matches.size() - 6)
               );
               this.dirty = true;
            } else if (var1 == 32 && !this.searchFocused) {
               this.toggle(this.keyboardRow < 0 ? this.scroll : this.keyboardRow);
            }

            return true;
         }
      } else {
         this.apply();
         return false;
      }
   }

   public final boolean acceptsPaste() {
      return this.searchFocused;
   }

   public final void close() {
      if (this.texture != null) {
         MinecraftClient.getInstance().getTextureManager().destroyTexture(TEXTURE);
      }

      this.texture = null;
      this.pixels = null;
      this.frame = null;
      this.uploaded = -1;
      this.dirty = true;
   }
}
