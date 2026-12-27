package healthindicators.gui;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import healthindicators.utils.WallpaperManager;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.LinearGradientPaint;
import java.awt.Paint;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.TexturePaint;
import java.awt.font.LineBreakMeasurer;
import java.awt.font.TextAttribute;
import java.awt.font.TextLayout;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.geom.RoundRectangle2D.Float;
import java.awt.image.BufferedImage;
import java.awt.image.ConvolveOp;
import java.awt.image.Kernel;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URLConnection;
import java.text.AttributedString;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.MemoryCacheImageInputStream;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class StudioCanvasRenderer {
   public static final int WIDTH = 1520;
   public static final int HEIGHT = 904;
   private static final int WINDOW_RADIUS = 32;
   private static final int PANEL_RADIUS = 24;
   private static final int CARD_RADIUS = 18;
   private static final int CONTROL_RADIUS = 13;
   public static final int BASE = 1052699;
   public static final int SIDE = 1381152;
   public static final int PANEL = 1644581;
   public static final int CARD = 2828603;
   public static final int LINE = 4473175;
   public static final int ACCENT = 13087743;
   public static final int TINT = 3485767;
   public static final int WHITE = 16052735;
   public static final int MUTED = 13683423;
   public static final int DIM = 11380414;
   public static final int GREEN = 11721677;
   private static final StudioCanvasRenderer.DamageRect FULL = new StudioCanvasRenderer.DamageRect(0, 0, 1520, 904);
   private static final StudioCanvasRenderer.DamageRect CONTENT = new StudioCanvasRenderer.DamageRect(390, 29, 990, 850);
   private static final StudioCanvasRenderer.DamageRect MODAL = new StudioCanvasRenderer.DamageRect(220, 85, 1080, 734);
   private static final StudioCanvasRenderer.DamageRect NONE = new StudioCanvasRenderer.DamageRect(0, 0, 0, 0);
   private BufferedImage runtimeImage;
   private static volatile BufferedImage profileAvatar;
   private static volatile String profileAvatarUrl = "";
   private volatile BufferedImage avatar;
   private volatile boolean avatarChanged;
   private final Map<String, BufferedImage> authorAvatars = new LinkedHashMap<>();
   private final Set<String> authorRequests = new HashSet<>();
   private long avatarGeneration;
   private final ThreadPoolExecutor authorWorker = new ThreadPoolExecutor(2, 2, 30L, TimeUnit.SECONDS, new ArrayBlockingQueue<>(48), var0 -> {
      Thread var1;
      (var1 = new Thread(var0, "public-avatar-worker")).setDaemon(true);
      return var1;
   });
   private String avatarRequest;
   private StudioCanvasRenderer.UiState runtimeState;
   private StudioCanvasRenderer.PresentationState runtimePresentation;
   private StudioCanvasRenderer.RenderOutput runtimeOutput;
   private StudioCanvasRenderer.DamageRect drawingRegion;
   private final Map<List<StudioCanvasRenderer.ControlItem>, List<StudioCanvasRenderer.ControlItem>> fieldCache;
   private final Map<StudioCanvasRenderer.FontCacheKey, Font> fonts;
   private final Font regular;
   private final Font strong;
   private final Font mono;
   private final Map<String, BufferedImage> images;
   private final Map<String, BufferedImage> sourceImages;
   private final Map<StudioCanvasRenderer.TextCacheKey, TextLayout> textLayouts;
   private final Map<Integer, BufferedImage> backgrounds;
   private final Map<Integer, BufferedImage> blurCache;
   private BufferedImage frosted;
   private long wallpaperStamp;
   private BufferedImage shell;
   private int shellAccent;
   private BufferedImage glassNormal;
   private BufferedImage glassSelected;
   private double materialOpacity;
   private int materialBlur;
   private int materialBackground;
   private int accent;
   private StudioCanvasRenderer.PresentationState presentation;
   private boolean settingsInteractive;
   private Graphics2D g;
   private final List<StudioCanvasRenderer.HitTarget> hits;
   static final Rectangle MODULE_VIEW = new Rectangle(392, 110, 970, 758);
   static final Rectangle FEATURE_RAIL = new Rectangle(144, 122, 228, 484);
   private static final int MODULE_WIDTH = 476;
   private static final int MODULE_HEADER = 73;
   private static final int MODULE_GAP = 9;
   private List<String> workspaceCategories;
   private int railRemainder;
   private boolean railDirty;
   private final Map<String, Double> hoverLevels;
   private final Set<String> hoverDamage;
   private long hoverClock;
   private final Map<String, BufferedImage> themeImages;

   public StudioCanvasRenderer() {
      this.authorWorker.allowCoreThreadTimeOut(true);
      this.avatarRequest = "";
      this.fieldCache = new LinkedHashMap<List<StudioCanvasRenderer.ControlItem>, List<StudioCanvasRenderer.ControlItem>>(16, 0.75F, true) {
         @Override
         protected boolean removeEldestEntry(Entry<List<StudioCanvasRenderer.ControlItem>, List<StudioCanvasRenderer.ControlItem>> var1) {
            return this.size() > 32;
         }
      };
      this.fonts = new HashMap<>();
      this.regular = font("/assets/healthindicators/fonts/Moon-Medium.otf");
      this.strong = font("/assets/healthindicators/fonts/Moon-SemiBold.otf");
      this.mono = font("/assets/healthindicators/fonts/Moon-Regular.otf");
      this.images = new HashMap<>();
      this.sourceImages = new HashMap<>();
      this.textLayouts = new LinkedHashMap<StudioCanvasRenderer.TextCacheKey, TextLayout>(128, 0.75F, true) {
         @Override
         protected boolean removeEldestEntry(Entry<StudioCanvasRenderer.TextCacheKey, TextLayout> var1) {
            return this.size() > 512;
         }
      };
      this.backgrounds = new HashMap<>();
      this.blurCache = new LinkedHashMap<Integer, BufferedImage>(8, 0.75F, true) {
         @Override
         protected boolean removeEldestEntry(Entry<Integer, BufferedImage> var1) {
            return this.size() > 6;
         }
      };
      this.wallpaperStamp = -1L;
      this.shellAccent = -1;
      this.materialOpacity = -1.0;
      this.materialBlur = -1;
      this.materialBackground = -1;
      this.accent = 13087743;
      this.settingsInteractive = true;
      this.hits = new ArrayList<>();
      this.workspaceCategories = List.of("All", "Combat", "Movement", "Player", "Visuals", "Blocks", "Client");
      this.hoverLevels = new HashMap<>();
      this.hoverDamage = new HashSet<>();
      this.themeImages = new LinkedHashMap<>(16, 0.75F, true);
   }

   private static RoundRectangle2D roundBox(float var0, float var1, float var2, float var3, int var4) {
      float var5 = Math.min(var4 * 2.0F, Math.min(var2, var3));
      return new Float(var0, var1, var2, var3, var5, var5);
   }

   private static boolean validAuthorAvatar(String var0) {
      if (var0 != null && var0.length() <= 512) {
         try {
            URI var2 = URI.create(var0);
            return "https".equals(var2.getScheme())
               && "cdn.discordapp.com".equals(var2.getHost())
               && var2.getUserInfo() == null
               && (var2.getPort() == -1 || var2.getPort() == 443)
               && var2.getFragment() == null
               && var2.getPath().matches("/(?:avatars/[0-9]{1,32}/[A-Za-z0-9_]{1,128}\\.(?:png|jpg|jpeg|webp|gif)|embed/avatars/[0-5]\\.png)")
               && "size=64".equals(var2.getQuery());
         } catch (IllegalArgumentException var1) {
            return false;
         }
      } else {
         return false;
      }
   }

   private static BufferedImage decodeAuthorAvatar(byte[] var0) throws IOException {
      if (var0.length > 262144) {
         throw new IOException("Avatar too large");
      } else {
         BufferedImage var13;
         try (MemoryCacheImageInputStream var11 = new MemoryCacheImageInputStream(new ByteArrayInputStream(var0))) {
            Iterator var1;
            if (!(var1 = ImageIO.getImageReaders(var11)).hasNext()) {
               throw new IOException("Unsupported avatar");
            }

            ImageReader var2 = (ImageReader)var1.next();

            try {
               var2.setInput(var11);
               if (var2.getWidth(0) <= 0 || var2.getHeight(0) <= 0 || var2.getWidth(0) > 256 || var2.getHeight(0) > 256) {
                  throw new IOException("Avatar dimensions");
               }

               var13 = var2.read(0);
               BufferedImage var3;
               Graphics2D var4;
               (var4 = (var3 = new BufferedImage(64, 64, 2)).createGraphics())
                  .setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
               var4.drawImage(var13, 0, 0, 64, 64, null);
               var4.dispose();
               var13 = var3;
            } finally {
               var2.dispose();
            }
         }

         return var13;
      }
   }

   private void authorAvatar(String var1, int var2, int var3, int var4) {
      BufferedImage var5;
      synchronized (this.authorAvatars) {
         var5 = this.authorAvatars.get(var1);
         long var6 = this.avatarGeneration;
         if (!this.authorAvatars.containsKey(var1) && validAuthorAvatar(var1) && !this.authorRequests.contains(var1) && this.authorRequests.size() < 50) {
            this.authorRequests.add(var1);

            try {
               this.authorWorker.execute(() -> {
                  BufferedImage var4x = null;

                  try {
                     synchronized (this.authorAvatars) {
                        if (var6 != this.avatarGeneration) {
                           return;
                        }
                     }

                     HttpURLConnection var20;
                     (var20 = (HttpURLConnection)URI.create(var1).toURL().openConnection()).setInstanceFollowRedirects(false);
                     var20.setConnectTimeout(3000);
                     var20.setReadTimeout(4000);

                     try {
                        if (var20.getResponseCode() != 200 || var20.getContentLengthLong() > 262144L) {
                           throw new IOException("Avatar unavailable");
                        }

                        try (InputStream var6x = var20.getInputStream()) {
                           var4x = decodeAuthorAvatar(var6x.readNBytes(262145));
                        }
                     } finally {
                        var20.disconnect();
                     }
                  } catch (Exception var19) {
                  }

                  synchronized (this.authorAvatars) {
                     if (var6 == this.avatarGeneration) {
                        this.authorRequests.remove(var1);
                        if (this.authorAvatars.size() >= 64) {
                           this.authorAvatars.remove(this.authorAvatars.keySet().iterator().next());
                        }

                        this.authorAvatars.put(var1, var4x);
                        this.avatarChanged = true;
                     }
                  }
               });
            } catch (RejectedExecutionException var9) {
               this.authorRequests.remove(var1);
            }
         }
      }

      if (var5 == null) {
         this.veil(var2, var3, var4, var4, var4 / 2, this.accent, 20);
         this.icon("lucide-player", var2 + var4 / 4, var3 + var4 / 4, var4 / 2, var4 / 2, this.accent);
      } else {
         Shape var11 = this.g.getClip();
         this.g.clip(new java.awt.geom.Ellipse2D.Float(var2, var3, var4, var4));
         this.g.drawImage(var5, var2, var3, var4, var4, null);
         this.g.setClip(var11);
      }
   }

   private void loadAvatar() {
      String var1;
      if (!(var1 = System.getProperty("hi.discord_avatar", "")).isEmpty()) {
         if (var1.equals(profileAvatarUrl) && profileAvatar != null && this.avatar != profileAvatar) {
            this.avatar = profileAvatar;
            this.avatarChanged = true;
         }

         if (!var1.equals(this.avatarRequest)) {
            this.avatarRequest = var1;
            if (!var1.equals(profileAvatarUrl) || profileAvatar == null) {
               Thread var2;
               (var2 = new Thread(() -> {
                  try {
                     URI var2x = URI.create(var1);
                     if ("https".equals(var2x.getScheme()) && "cdn.discordapp.com".equals(var2x.getHost())) {
                        URLConnection var7;
                        (var7 = var2x.toURL().openConnection()).setConnectTimeout(4000);
                        var7.setReadTimeout(4000);

                        try (InputStream var8 = var7.getInputStream()) {
                           BufferedImage var3;
                           if ((var3 = ImageIO.read(var8)) != null) {
                              profileAvatar = var3;
                              profileAvatarUrl = var1;
                              this.avatar = var3;
                              this.avatarChanged = true;
                           }
                        }
                     }
                  } catch (Exception var6) {
                  }
               }, "profile-worker")).setDaemon(true);
               var2.start();
            }
         }
      }
   }

   private boolean wallpaperChanged() {
      return this.presentation != null && this.presentation.appearance().background() == 3 && this.wallpaperStamp != WallpaperManager.stamp();
   }

   private BufferedImage background(AppearanceConfig var1) {
      int var2;
      long var3;
      if ((var2 = var1.background()) == 3 && WallpaperManager.available() && (var3 = WallpaperManager.stamp()) != this.wallpaperStamp) {
         this.wallpaperStamp = var3;
         Graphics2D var4;
         BufferedImage var5;
         (var4 = (var5 = new BufferedImage(1520, 904, 1)).createGraphics()).drawImage(WallpaperManager.frame(), 0, 0, 1520, 904, null);
         var4.dispose();
         this.backgrounds.put(3, var5);
         this.blurCache.keySet().removeIf(var0 -> var0 / 9 == 3);
         this.shellAccent = -1;
         this.materialBackground = -1;
         this.runtimeState = null;
      }

      BufferedImage var6 = this.backgrounds.computeIfAbsent(var2, StudioCanvasRenderer::loadBackground);
      return this.blurCache.computeIfAbsent(var2 * 9 + var1.blur(), var1x -> blurBackground(var6, var1x % 9));
   }

   private static Font font(String var0) {
      try {
         Font var5;
         try (InputStream var1 = StudioCanvasRenderer.class.getResourceAsStream(var0)) {
            if (var1 == null) {
               throw new IllegalStateException("Missing font: " + var0);
            }

            var5 = Font.createFont(0, var1);
         }

         return var5;
      } catch (Exception var4) {
         throw new IllegalStateException("Cannot load Studio typography", var4);
      }
   }

   private void color(int var1) {
      this.g.setColor(new Color(var1));
   }

   private void rect(int var1, int var2, int var3, int var4, int var5, int var6) {
      this.color(var6);
      this.g.fill(roundBox(var1, var2, var3, var4, var5));
   }

   private static BufferedImage loadBackground(int var0) {
      if (var0 == 0) {
         BufferedImage var21 = new BufferedImage(760, 452, 1);

         for (int var23 = 0; var23 < var21.getHeight(); var23++) {
            double var25 = (double)var23 / var21.getHeight();

            for (int var27 = 0; var27 < var21.getWidth(); var27++) {
               double var28 = (double)var27 / var21.getWidth();
               double var8;
               double var31 = Math.exp(-(var8 = var25 - (0.72 - var28 * 0.54 + 0.24 * Math.sin(var28 * 5.4 + 0.4))) * var8 / 0.034);
               double var32 = Math.exp(-Math.pow((var8 + 0.07) / 0.025, 2.0));
               double var14 = Math.exp(-Math.pow((var28 - 0.76) / 0.46, 2.0) - Math.pow((var25 - 0.18) / 0.48, 2.0));
               var0 = (int)(18.0 + var31 * (23.0 + var28 * 48.0) + var32 * 48.0 + var14 * 66.0);
               int var29 = (int)(19.0 + var31 * (65.0 - var28 * 39.0) + var32 * 36.0 + var14 * 20.0);
               int var30 = (int)(35.0 + var31 * 84.0 + var32 * 62.0 + var14 * 74.0);
               var21.setRGB(var27, var23, var0 << 16 | var29 << 8 | var30);
            }
         }

         BufferedImage var24;
         Graphics2D var26;
         (var26 = (var24 = new BufferedImage(1520, 904, 1)).createGraphics())
            .setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
         var26.drawImage(var21, 0, 0, 1520, 904, null);
         var26.dispose();
         return var24;
      } else {
         try {
            String var1 = var0 == 1
               ? "/assets/healthindicators/studio/background-israel.png"
               : (var0 == 2 ? "/assets/healthindicators/studio/background.jpg" : "/assets/healthindicators/gui/default-background.png");
            InputStream var2;
            if ((var2 = StudioCanvasRenderer.class.getResourceAsStream(var1)) == null && var0 != 0) {
               var2 = StudioCanvasRenderer.class.getResourceAsStream("/assets/healthindicators/gui/default-background.png");
            }

            label77:
            if (var2 != null) {
               InputStream var3 = var2;

               BufferedImage var13;
               label86: {
                  try {
                     BufferedImage var4;
                     if ((var4 = ImageIO.read(var3)) != null) {
                        BufferedImage var5;
                        Graphics2D var6;
                        (var6 = (var5 = new BufferedImage(1520, 904, 1)).createGraphics())
                           .setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                        var6.setColor(new Color(1381152));
                        var6.fillRect(0, 0, 1520, 904);
                        double var7 = Math.max(1520.0 / var4.getWidth(), 904.0 / var4.getHeight());
                        int var9 = (int)Math.ceil(var4.getWidth() * var7);
                        int var10 = (int)Math.ceil(var4.getHeight() * var7);
                        int var11 = var0 == 1 ? 50 : (1520 - var9) / 2;
                        int var12 = var0 == 1 ? -140 : (904 - var10) / 2;
                        var6.drawImage(var4, var11, var12, var9, var10, null);
                        var6.dispose();
                        var13 = var5;
                        break label86;
                     }
                  } catch (Throwable var17) {
                     if (var2 != null) {
                        try {
                           var3.close();
                        } catch (Throwable var16) {
                           var17.addSuppressed(var16);
                        }
                     }

                     throw var17;
                  }

                  if (var2 != null) {
                     var2.close();
                  }
                  break label77;
               }

               if (var2 != null) {
                  var2.close();
               }

               return var13;
            }
         } catch (Throwable var18) {
         }

         BufferedImage var20;
         Graphics2D var22;
         (var22 = (var20 = new BufferedImage(1520, 904, 1)).createGraphics()).setColor(new Color(1381152));
         var22.fillRect(0, 0, 1520, 904);
         var22.dispose();
         return var20;
      }
   }

   private static BufferedImage blurBackground(BufferedImage var0, int var1) {
      if (var1 > 0 && var0 != null) {
         try {
            BufferedImage var2;
            Graphics2D var3;
            (var3 = (var2 = new BufferedImage(380, 226, 1)).createGraphics()).drawImage(var0, 0, 0, var2.getWidth(), var2.getHeight(), null);
            var3.dispose();
            int var10;
            float[] var4 = new float[var10 = (var1 << 1) + 1];
            float var5 = 0.0F;

            for (int var6 = 0; var6 < var10; var6++) {
               var4[var6] = (float)Math.exp(-Math.pow(var6 - var1, 2.0) / Math.max(1.0, var1 * var1 / 2.0));
               var5 += var4[var6];
            }

            for (int var12 = 0; var12 < var10; var12++) {
               var4[var12] /= var5;
            }

            BufferedImage var13 = new ConvolveOp(new Kernel(var10, 1, var4), 1, null).filter(var2, null);
            BufferedImage var8 = new ConvolveOp(new Kernel(1, var10, var4), 1, null).filter(var13, null);
            (var3 = (var2 = new BufferedImage(1520, 904, 1)).createGraphics())
               .setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            var3.drawImage(var8, 0, 0, 1520, 904, null);
            var3.dispose();
            return var2;
         } catch (Throwable var7) {
            return var0;
         }
      } else {
         return var0;
      }
   }

   private void veil(int var1, int var2, int var3, int var4, int var5, int var6, int var7) {
      this.g.setColor(new Color(var7 << 24 | var6, true));
      this.g.fill(roundBox(var1, var2, var3, var4, var5));
   }

   private void edge(int var1, int var2, int var3, int var4, int var5, int var6) {
      this.g.setColor(new Color(220, 235, 242, var6));
      this.g.draw(roundBox(var1 + 0.5F, var2 + 0.5F, var3 - 1, var4 - 1, var5));
   }

   private void glass(int var1, int var2, int var3, int var4, int var5, boolean var6) {
      Shape var7 = this.g.getClip();
      this.g.clip(roundBox(var1, var2, var3, var4, var5));
      this.g.drawImage(var6 ? this.glassSelected : this.glassNormal, 0, 0, null);
      this.g.setClip(var7);
      this.edge(var1, var2, var3, var4, var5, var6 ? 95 : 39);
      Paint var8 = this.g.getPaint();
      this.g.setPaint(new GradientPaint(var1, var2, new Color(255, 255, 255, var6 ? 30 : 18), var1, var2 + Math.min(var4, 100), new Color(255, 255, 255, 0)));
      this.g.fill(roundBox(var1, var2, var3, var4, var5));
      this.g.setPaint(var8);
   }

   private BufferedImage material(boolean var1, BufferedImage var2) {
      if (var2 == null) {
         var2 = new BufferedImage(1520, 904, 1);
      }

      Graphics2D var3;
      (var3 = var2.createGraphics()).drawImage(this.frosted, 0, 0, null);
      var3.setColor(new Color(Math.clamp((long)((int)(this.materialOpacity * 255.0) - (var1 ? 17 : 0)), 0, 255) << 24 | 1052699, true));
      var3.fillRect(0, 0, 1520, 904);
      var3.setPaint(new GradientPaint(0.0F, 0.0F, new Color(220, 238, 255, var1 ? 18 : 10), 0.0F, 904.0F, new Color(220, 238, 255, 0)));
      var3.fillRect(0, 0, 1520, 904);
      var3.dispose();
      return var2;
   }

   private void centered(String var1, int var2, int var3, int var4, int var5, int var6, int var7, boolean var8, boolean var9) {
      if (!var1.isEmpty() && var4 > 0 && var5 > 0) {
         if (this.drawingRegion == null || this.drawingRegion.intersects(var2, var3, var4, var5)) {
            Font var10 = this.fonts
               .computeIfAbsent(
                  new StudioCanvasRenderer.FontCacheKey(var6, var8, var9),
                  var4x -> var9 ? this.mono.deriveFont(var8 ? 1 : 0, var6) : (var8 ? this.strong : this.regular).deriveFont((float)var6)
               );
            this.g.setFont(var10);
            this.color(var7);
            TextLayout var11;
            Rectangle2D var12 = (var11 = this.textLayouts.computeIfAbsent(new StudioCanvasRenderer.TextCacheKey(var1, var4, var6, var8, var9), var4x -> {
               String text = var1;
               TextLayout var5x;
               if ((var5x = new TextLayout(text, var10, this.g.getFontRenderContext())).getBounds().getWidth() > var4 - 10) {
                  do {
                     text = text.substring(0, text.offsetByCodePoints(text.length(), -1));
                     var5x = new TextLayout(text + "…", var10, this.g.getFontRenderContext());
                  } while (!text.isEmpty() && var5x.getBounds().getWidth() > var4 - 10);
               }

               return var5x;
            })).getBounds();
            Shape var13 = this.g.getClip();
            this.g.clipRect(var2, var3, var4, var5);
            var11.draw(this.g, (float)(var2 + var4 / 2.0 - var12.getCenterX()), (float)(var3 + var5 / 2.0 - var12.getCenterY()));
            this.g.setClip(var13);
         }
      }
   }

   private void text(String var1, int var2, int var3, int var4, int var5, int var6, int var7, boolean var8) {
      this.centered(var1, var2, var3, var4, var5, var6, var7, var8, false);
   }

   private void mono(String var1, int var2, int var3, int var4, int var5, int var6, int var7) {
      this.centered(var1, var2, var3, var4, var5, var6, var7, false, true);
   }

   private void rule(int var1, int var2, int var3) {
      this.rect(var1, var2, var3, 1, 0, 4473175);
   }

   private void icon(String var1, int var2, int var3, int var4, int var5) {
      this.icon(var1, var2, var3, var4, var5, this.accent);
   }

   private void icon(String var1, int var2, int var3, int var4, int var5, int var6) {
      BufferedImage var13 = this.images.computeIfAbsent(var1 + "@" + var6, var3x -> {
         BufferedImage var6x = this.sourceImages.computeIfAbsent(var1, var0 -> {
            try {
               BufferedImage var2xx;
               try (InputStream var1xx = StudioCanvasRenderer.class.getResourceAsStream("/assets/healthindicators/studio/" + var0 + ".png")) {
                  if (var1xx == null) {
                     throw new IllegalStateException(var0);
                  }

                  var2xx = ImageIO.read(var1xx);
               }

               return var2xx;
            } catch (Exception var5xx) {
               throw new IllegalStateException("Missing Figma asset " + var0, var5xx);
            }
         });
         if (var1.equals("client-logo")) {
            return var6x;
         } else if (!var1.startsWith("mc-") && !var1.startsWith("flag-")) {
            Graphics2D var4x;
            BufferedImage var5x;
            (var4x = (var5x = new BufferedImage(var6x.getWidth(), var6x.getHeight(), 2)).createGraphics()).drawImage(var6x, 0, 0, null);
            var4x.setComposite(AlphaComposite.SrcIn);
            var4x.setColor(new Color(var6));
            var4x.fillRect(0, 0, var5x.getWidth(), var5x.getHeight());
            var4x.dispose();
            return var5x;
         } else {
            return var6x;
         }
      });
      Object var7 = this.g.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
      if (var1.startsWith("mc-")) {
         this.g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
      }

      Shape var8 = this.g.getClip();
      if (var1.equals("client-logo")) {
         double var10 = Math.min((double)var4 / var13.getWidth(), (double)var5 / var13.getHeight());
         int var12 = (int)Math.round(var13.getWidth() * var10);
         int var9 = (int)Math.round(var13.getHeight() * var10);
         var2 += (var4 - var12) / 2;
         var3 += (var5 - var9) / 2;
         var4 = var12;
         var5 = var9;
         this.g.clip(roundBox(var2, var3, var12, var9, 6));
      }

      this.g.drawImage(var13, var2, var3, var4, var5, null);
      this.g.setClip(var8);
      this.g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, var7);
   }

   private void keyChip(String var1, int var2, int var3, int var4, boolean var5, boolean var6, boolean var7) {
      this.veil(var2, var3, var4, 26, 9, 1052699, 55);
      this.veil(var2, var3, var4, 26, 9, !var5 && !var6 ? 16052735 : this.accent, var5 ? 42 : (var6 ? 24 : 8));
      Paint var8 = this.g.getPaint();
      this.g.setPaint(new GradientPaint(var2, var3, new Color(255, 255, 255, var5 ? 46 : (var6 ? 40 : 26)), var2, var3 + 26, new Color(255, 255, 255, 2)));
      this.g.fill(new Float(var2, var3, var4, 26.0F, 18.0F, 18.0F));
      this.g.setPaint(var8);
      this.edge(var2, var3, var4, 26, 9, var5 ? 155 : (var6 ? 105 : 55));
      this.veil(var2 + 10, var3 + 1, var4 - 20, 1, 0, 16052735, var5 ? 100 : (var6 ? 85 : 50));
      int col6 = var5 ? this.accent : (!var7 && !var6 ? 13683423 : 16052735);
      this.icon("lucide-keyboard", var2 + 10, var3 + 6, 14, 14, col6);
      this.text(var1, var2 + 29, var3, var4 - 36, 26, 10, col6, var5 || var7);
   }

   private void toggle(boolean var1, int var2, int var3) {
      if (var1) {
         this.rect(var2, var3, 34, 20, 10, this.accent);
      } else {
         this.veil(var2, var3, 34, 20, 10, 16052735, 22);
         this.edge(var2, var3, 34, 20, 10, 65);
      }

      this.color(var1 ? 1052699 : 13683423);
      this.g.fillOval(var2 + (var1 ? 17 : 3), var3 + 3, 14, 14);
   }

   private void hit(String var1, int var2, int var3, int var4, int var5) {
      this.hits.add(new StudioCanvasRenderer.HitTarget(var1, var2, var3, var4, var5));
   }

   private void pill(String var1, int var2, int var3, int var4, boolean var5) {
      this.veil(var2, var3, var4, 28, 14, var5 ? this.accent : 1052699, var5 ? 28 : 120);
      this.edge(var2, var3, var4, 28, 14, var5 ? 60 : 22);
      this.text(var1, var2, var3, var4, 28, 11, var5 ? this.accent : 13683423, true);
   }

   private void smokedWindow(AppearanceConfig var1, int var2, int var3, int var4, int var5) {
      RoundRectangle2D var6 = roundBox(var2, var3, var4, var5, 22);
      this.g.setClip(var6);
      Composite var7 = this.g.getComposite();
      this.g.setComposite(AlphaComposite.SrcOver.derive(var1.background() == 0 ? 0.14F : 0.82F));
      this.g.drawImage(this.frosted, var2, var3, var4, var5, null);
      this.g.setComposite(var7);
      this.veil(var2, var3, var4, var5, 22, 1249815, (int)(100.0 + var1.opacity() * 110.0));
      this.edge(var2, var3, var4, var5, 22, 22);
   }

   private void drawClientWindow(AppearanceConfig var1) {
      this.smokedWindow(var1, 128, 12, 1264, 880);
   }

   private void brand(int var1) {
      this.icon("client-logo", var1, 33, 80, 48);
      this.leftText("rwd client", var1 + 91, 33, 131, 48, 20, 16052735, true);
   }

   final boolean setWorkspaceCategories(List<String> var1) {
      if (this.workspaceCategories.equals(var1)) {
         return false;
      } else {
         this.workspaceCategories = List.copyOf(var1);
         return true;
      }
   }

   final boolean setRailRemainder(int var1) {
      if (this.railRemainder == var1) {
         return false;
      } else {
         this.railRemainder = var1;
         this.railDirty = true;
         return true;
      }
   }

   private void navigation(List<String> var1, String var2) {
      this.loadAvatar();
      this.leftText("FEATURES", 158, 100, 192, 20, 12, 11380414, true);
      Shape var3 = this.g.getClip();
      int var4 = Math.min(11, var1.size()) * 42;
      this.g.clipRect(146, 126, 224, var4);
      var4 = 126 - this.railRemainder;

      for (String var5 : var1.subList(0, Math.min(this.railRemainder == 0 ? 11 : 12, var1.size()))) {
         this.navRow("category:" + var5, var5.equals("All") ? "All modules" : var5, categoryIcon(var5), 146, var4, var5.equals(var2));
         var4 += 42;
      }

      this.g.setClip(var3);
      this.leftText("OTHER", 158, 649, 192, 20, 12, 11380414, true);
      this.navRow("configs", "Configs", "lucide-cloud", 146, 679, var2.equals("configs"));
      this.navRow("friends", "Friends", "lucide-player", 146, 719, var2.equals("friends"));
      this.navRow("appearance", "Appearance", "lucide-client", 146, 759, false);
      if (this.avatar == null) {
         this.rect(154, 830, 42, 42, 10, 4693916);
         this.text("Y", 154, 830, 42, 42, 18, 16052735, true);
      } else {
         Shape var7 = this.g.getClip();
         this.g.clip(roundBox(154.0F, 830.0F, 42.0F, 42.0F, 10));
         this.g.drawImage(this.avatar, 154, 830, 42, 42, null);
         this.g.setClip(var7);
      }

      this.leftText(System.getProperty("hi.user", "Player"), 208, 830, 138, 22, 16, 16052735, true);
      this.leftText("Profile", 208, 852, 138, 19, 13, 11380414, false);
      this.text("›", 342, 832, 20, 36, 20, 13683423, false);
      this.hit("selfProfile", 146, 820, 226, 60);
   }

   private void navRow(String var1, String var2, String var3, int var4, int var5, boolean var6) {
      int var7;
      if ((var7 = var6 ? 22 : (int)Math.round(19.0 * this.light(var1))) > 0) {
         this.veil(var4, var5, 224, 38, 9, 16052735, var7);
      }

      this.icon(var3, var4 + 12, var5 + 10, 18, 18, var6 ? this.accent : 13683423);
      this.leftText(var2, var4 + 42, var5, 176, 38, 17, var6 ? 16052735 : 13683423, var6);
      Rectangle var8;
      if (!(var8 = new Rectangle(var4, var5, 224, 38).intersection(this.g.getClipBounds())).isEmpty()) {
         this.hit(var1, var8.x, var8.y, var8.width, var8.height);
      }
   }

   private void lens(int var1, int var2, int var3, int var4, int var5, boolean var6) {
      Paint var7 = this.g.getPaint();
      Composite var8 = this.g.getComposite();
      RoundRectangle2D var14 = roundBox(var1 + 0.5F, var2 + 0.5F, var3 - 1, var4 - 1, var5);
      int var9 = Math.min(10, var4 / 6);
      double var10 = (double)var3 / (var3 - 2 * var9);
      double var12 = (double)var4 / (var4 - 2 * var9);
      java.awt.geom.Rectangle2D.Double var15 = new java.awt.geom.Rectangle2D.Double(
         var1 - (var1 + var9) * var10, var2 - (var2 + var9) * var12, this.frosted.getWidth() * var10, this.frosted.getHeight() * var12
      );
      this.g.setComposite(AlphaComposite.SrcOver.derive(0.48F));
      this.g.setPaint(new TexturePaint(this.frosted, var15));
      this.g.fill(var14);
      this.g.setComposite(var8);
      this.g.setPaint(new GradientPaint(var1, var2, new Color(33, 30, 50, var6 ? 102 : 132), var1 + var3 * 0.35F, var2 + var4, new Color(10, 9, 19, 174)));
      this.g.fill(var14);
      if (var6) {
         this.g.setColor(new Color(251658240 | this.accent, true));
         this.g.fill(var14);
      }

      this.g
         .setPaint(
            new LinearGradientPaint(
               var1,
               var2,
               var1 + var3,
               var2 + var4,
               new float[]{0.0F, 0.33F, 0.74F, 1.0F},
               new Color[]{new Color(248, 239, 255, var6 ? 92 : 57), new Color(200, 180, 255, 24), new Color(165, 206, 255, 14), new Color(211, 204, 250, 40)}
            )
         );
      this.g.draw(var14);
      this.g.setPaint(var7);
   }

   private void surface(int var1, int var2, int var3, int var4) {
      this.veil(var1, var2, var3, var4, 14, 1052693, 198);
      this.edge(var1, var2, var3, var4, 14, 18);
   }

   private void spark(int var1, int var2, int var3) {
      java.awt.geom.Path2D.Float var4;
      (var4 = new java.awt.geom.Path2D.Float()).moveTo(var1 + var3 * 0.5, var2);
      var4.lineTo(var1 + var3 * 0.65, var2 + var3 * 0.35);
      var4.lineTo(var1 + var3, var2 + var3 * 0.5);
      var4.lineTo(var1 + var3 * 0.65, var2 + var3 * 0.65);
      var4.lineTo(var1 + var3 * 0.5, var2 + var3);
      var4.lineTo(var1 + var3 * 0.35, var2 + var3 * 0.65);
      var4.lineTo(var1, var2 + var3 * 0.5);
      var4.lineTo(var1 + var3 * 0.35, var2 + var3 * 0.35);
      var4.closePath();
      this.color(this.accent);
      this.g.fill(var4);
   }

   public final StudioCanvasRenderer.RenderOutput renderAssistant(StudioCanvasRenderer.HitBox var1) {
      this.accent = var1.appearance().accent();
      this.presentation = new StudioCanvasRenderer.PresentationState(var1.appearance(), Map.of(), var1.hover(), false, "", false, "");
      this.drawingRegion = null;
      if (this.runtimeImage == null) {
         this.runtimeImage = new BufferedImage(1520, 904, 2);
      }

      this.frosted = this.background(var1.appearance());
      this.g = this.runtimeImage.createGraphics();
      this.hits.clear();
      int var2 = 0;
      this.avatarChanged = false;

      try {
         this.g.setComposite(AlphaComposite.Clear);
         this.g.fillRect(0, 0, 1520, 904);
         this.g.setComposite(AlphaComposite.SrcOver);
         this.g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
         this.g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
         this.g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
         this.g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
         this.drawClientWindow(var1.appearance());
         this.workspaceHeader(this.workspaceCategories, "");
         this.aiEntry();
         this.assistantButton("histories", "Chat history", 1014, 36, 141, false);
         this.veil(1163, 44, 87, 36, 18, var1.verified() ? this.accent : 16052735, 14);
         this.color(var1.verified() ? this.accent : 11380414);
         this.g.fillOval(1170, 59, 7, 7);
         this.text(var1.verified() ? "Connected" : "Offline", 1180, 44, 66, 36, 11, var1.verified() ? this.accent : 13683423, false);
         if (this.hover("preferences")) {
            this.rect(1260, 34, 44, 44, 12, 2828603);
         }

         this.icon("lucide-client", 1272, 46, 20, 20, var1.preferences() ? this.accent : 13683423);
         this.hit("preferences", 1260, 34, 44, 44);
         if (this.hover("back")) {
            this.rect(1316, 34, 44, 44, 12, 2828603);
         }

         this.icon("lucide-close", 1328, 46, 20, 20, 13683423);
         this.hit("back", 1316, 34, 44, 44);
         this.text(var1.preferences() ? "PREFERENCES" : "CONFIGURATION STUDIO", 394, 134, 966, 22, 12, this.accent, true);
         this.text(
            var1.preferences() ? "Make it work your way." : (var1.verified() ? "Let's build your setup." : "Your next config starts here."),
            392,
            162,
            970,
            42,
            32,
            16052735,
            true
         );
         if (var1.preferences()) {
            String[] var12 = new String[]{"You're in control", "Connection context", "Session credentials"};
            String[] var15 = new String[]{
               var1.automatic() ? "Validated changes apply as soon as Gemini responds." : "Review the proposal before it changes your modules.",
               "Automatically analyze each server connection once with Gemini.",
               "Your key stays in memory for this session."
            };
            String[] var17 = new String[]{"permission", "telemetry", "forget"};
            String[] var18 = new String[]{
               var1.automatic() ? "Full permission" : "User accept", var1.telemetry() ? "Sharing enabled" : "Sharing disabled", "Remove saved key"
            };

            for (int var19 = 0; var19 < 3; var19++) {
               int var8 = 254 + var19 * 174;
               this.surface(392, var8, 970, 148);
               this.rect(414, var8 + 28, 44, 44, 12, 2828603);
               this.icon(var19 == 0 ? "lucide-player" : (var19 == 1 ? "lucide-world" : "lucide-keyboard"), 425, var8 + 39, 22, 22, this.accent);
               this.text(var12[var19], 480, var8 + 24, 606, 34, 23, 16052735, true);
               this.text(var15[var19], 480, var8 + 68, 606, 30, 18, 13683423, false);
               if (var19 == 1) {
                  this.text("These counts do not identify an anti-cheat.", 480, 530, 606, 24, 14, 11380414, false);
               }

               if (var19 == 2) {
                  this.text("Chat history stays in memory for this session.", 480, 704, 606, 24, 14, 11380414, false);
               }

               this.assistantButton(var17[var19], var18[var19], 1100, var8 + 47, 238, var19 == 0);
            }

            this.text("Adjust the workspace theme using the settings icon in the sidebar.", 394, 810, 966, 28, 17, 11380414, false);
         } else if (!var1.verified() && !var1.menu().equals("archive")) {
            this.text("Connect Gemini, describe what you need, and review a configuration built for your modules.", 394, 226, 966, 32, 19, 13683423, false);
            String[] var11 = new String[]{"Open AI Studio", "Create your API key", "Check the free tier"};
            String[] var14 = new String[]{"Sign in with your Google account.", "Choose your project and copy its key.", "Available models and quotas vary."};

            for (int var16 = 0; var16 < 3; var16++) {
               int var6 = 392 + var16 * 330;
               this.surface(var6, 300, 310, 184);
               this.veil(var6 + 24, 324, 32, 32, 10, this.accent, 19);
               this.text("0" + (var16 + 1), var6 + 24, 324, 32, 32, 13, this.accent, true);
               this.text(var11[var16], var6 + 67, 322, 230, 34, 22, 16052735, true);
               this.text(var14[var16], var6 + 18, 372, 274, 28, 17, 13683423, false);
               if (var16 != 1) {
                  String var7 = var16 == 0 ? "apiLink" : "limitsLink";
                  this.text(var16 == 0 ? "Open Google AI Studio  >" : "View limits & availability  >", var6 + 18, 426, 274, 30, 17, this.accent, true);
                  this.hit(var7, var6 + 14, 418, 282, 44);
               } else {
                  this.text("Paste it in the field below.", 740, 426, 274, 30, 17, 11380414, false);
               }
            }

            this.surface(392, 518, 970, 224);
            this.spark(416, 546, 24);
            this.text("Connect your account", 458, 539, 760, 38, 23, 16052735, true);
            this.text("GEMINI API KEY", 416, 590, 900, 22, 12, 11380414, true);
            this.assistantField("input", var1.input(), "Paste your API key", 416, 626, 668, var1.focus());
            this.assistantButton("verify", var1.busy() ? "Connecting..." : "Connect Gemini", 1100, 626, 238, true);
            this.text("After verification, your key is kept in memory for this session.", 416, 698, 922, 22, 15, 11380414, false);
            this.text("Your chats, module settings and enabled server observations are shared with Google.", 394, 778, 966, 28, 17, 13683423, false);
         } else {
            this.text(var1.observations(), 394, 210, 966, 20, 12, 13683423, false);
            this.surface(392, 234, 646, 484);
            if (var1.messages().isEmpty()) {
               this.veil(669, 310, 92, 92, 28, this.accent, 11);
               this.spark(695, 336, 40);
               this.text("What should we configure?", 410, 430, 610, 48, 29, 16052735, true);
               this.text("Describe your modules. Gemini will prepare the settings.", 410, 486, 610, 32, 18, 13683423, false);
               this.assistantButton("prompt:combat", "Combat setup", 412, 562, 192, false);
               this.assistantButton("prompt:visuals", "Clean visuals", 619, 562, 192, false);
               this.assistantButton("prompt:movement", "Movement", 826, 562, 192, false);
               this.text("You review every proposal before applying it.", 410, 638, 610, 30, 15, 11380414, false);
            } else {
               var2 = this.conversation(var1, 412, 254, 606, 440);
            }

            this.surface(392, 734, 646, 88);
            this.assistantField(
               "input",
               var1.input(),
               var1.verified() ? "Describe your ideal configuration..." : "Connect Gemini to continue this conversation",
               410,
               752,
               486,
               var1.focus()
            );
            this.assistantButton("send", var1.busy() ? "..." : (var1.verified() ? "Send" : "Connect"), 914, 752, 106, true);
            if (var1.proposal()) {
               this.veil(392, 838, 646, 42, 10, this.accent, 12);
               this.text("Proposal ready to review", 408, 841, 304, 34, 16, this.accent, true);
               this.compactButton("apply", "Apply changes", 728, 843, 176, true);
               this.compactButton("reject", "Discard", 914, 843, 108, false);
            } else {
               this.text(
                  var1.busy() ? "Gemini is preparing your response..." : "Press Enter to send. Scroll to read earlier messages.",
                  394,
                  840,
                  500,
                  30,
                  14,
                  11380414,
                  false
               );
               this.compactButton("latest", "Latest", 914, 839, 124, false);
            }

            this.surface(1062, 234, 300, 588);
            this.text("CONFIGURATION", 1078, 257, 268, 24, 12, 11380414, true);
            this.text("Play style", 1078, 299, 268, 24, 18, 16052735, true);
            String[] var3 = new String[]{"Legit", "Semi-legit", "Blatant"};

            for (int var4 = 0; var4 < 3; var4++) {
               this.compactButton("style:" + var3[var4], var3[var4], 1078 + var4 * 90, 337, 86, var1.style().equals(var3[var4]));
            }

            this.text("AI model", 1078, 399, 268, 26, 18, 16052735, true);
            this.assistantButton("model", var1.model(), 1078, 437, 268, false);
            this.text("Thinking effort", 1078, 517, 268, 26, 18, 16052735, true);
            String[] var13 = new String[]{"Auto", "Low", "High"};

            for (int var5 = 0; var5 < 3; var5++) {
               this.compactButton("effort:" + var13[var5], var13[var5], 1078 + var5 * 90, 555, 86, var1.effort().equals(var13[var5]));
            }

            this.text("Known anti-cheat", 1078, 617, 268, 26, 18, 16052735, true);
            this.assistantField("anticheat", var1.antiCheat(), "Optional, unverified", 1078, 655, 268, var1.focus());
            this.rule(1078, 729, 268);
            this.color(this.accent);
            this.g.fillOval(1079, 756, 7, 7);
            this.text(var1.automatic() ? "Automatic apply" : "You approve changes", 1098, 744, 250, 30, 16, 13683423, false);
            this.text("Manage in AI settings", 1078, 783, 268, 22, 14, 11380414, false);
            this.hit("preferences", 1078, 781, 268, 28);
         }

         if (!var1.status().isBlank()) {
            this.text(var1.status(), 394, 104, 966, 18, 12, 13683423, false);
         }

         if (var1.verified() && !var1.preferences() && var1.menu().equals("model")) {
            this.modelMenu(var1);
         }

         if (var1.menu().equals("history")) {
            this.historyMenu(var1);
         }
      } finally {
         this.g.dispose();
      }

      return new StudioCanvasRenderer.RenderOutput(this.runtimeImage, List.copyOf(this.hits), var2, 0);
   }

   private List<String> wrapped(String var1, int var2, int var3) {
      ArrayList var4 = new ArrayList();
      Font var11 = this.regular.deriveFont((float)var3);
      String[] var10;
      int var5 = (var10 = var1.split("\n", -1)).length;

      for (int var6 = 0; var6 < var5; var6++) {
         String var7;
         if ((var7 = var10[var6]).isEmpty()) {
            var4.add("");
         } else {
            AttributedString var8;
            (var8 = new AttributedString(var7)).addAttribute(TextAttribute.FONT, var11);
            LineBreakMeasurer var12 = new LineBreakMeasurer(var8.getIterator(), this.g.getFontRenderContext());

            while (var12.getPosition() < var7.length()) {
               int var9 = var12.getPosition();
               var12.nextLayout(var2);
               var4.add(var7.substring(var9, var12.getPosition()));
            }
         }
      }

      return var4;
   }

   private int conversation(StudioCanvasRenderer.HitBox var1, int var2, int var3, int var4, int var5) {
      ArrayList var6 = new ArrayList();
      int var7 = 0;
      Iterator var8 = var1.messages().iterator();

      while (var8.hasNext()) {
         String var9;
         boolean var10;
         String var11 = (var10 = (var9 = (String)var8.next()).startsWith("You:") || var9.startsWith("Gemini:") || var9.startsWith("System:"))
            ? var9.substring(var9.indexOf(58) + 1).strip()
            : var9;
         List var12 = this.wrapped(var11, var4 - 120, 19);
         var6.add(var12);
         var7 += var12.size() * 28 + (var10 ? 76 : 44);
      }

      int var20 = Math.max(0, var7 - var5);
      int var21 = var3 - var20 + Math.clamp((long)var1.scroll(), 0, var20);
      Shape var22 = this.g.getClip();
      this.g.clipRect(var2, var3, var4, var5);

      for (int var23 = 0; var23 < var6.size(); var23++) {
         String var25;
         boolean var19 = (var25 = var1.messages().get(var23)).startsWith("You:");
         boolean var13 = var25.startsWith("Gemini:");
         boolean var26 = var25.startsWith("System:");
         List<String> var14;
         int var15 = (var14 = (List<String>)var6.get(var23)).size() * 28 + (!var19 && !var13 && !var26 ? 28 : 60);
         int var16 = var2 + 8;
         int var17 = var4 - 16;
         if (var21 + var15 >= var3 && var21 < var3 + var5) {
            this.rect(var16, var21, var17, var15, 12, var19 ? 3485767 : (var13 ? 2828603 : 1052699));
            if (var19) {
               this.edge(var16, var21, var17, var15, 12, 25);
            }

            int var18 = var21 + 14;
            if (var19 || var13 || var26) {
               this.text(var19 ? "YOU" : (var26 ? "SYSTEM" : "GEMINI"), var16 + 18, var21 + 14, var17 - 36, 20, 11, var19 ? this.accent : 11380414, true);
               var18 += 30;
            }

            for (String var28 : var14) {
               this.text(var28, var16 + 18, var18, var17 - 36, 28, 19, !var19 && !var13 ? 13683423 : 16052735, false);
               var18 += 28;
            }
         }

         var21 += var15 + 16;
      }

      this.g.setClip(var22);
      this.hit("history", var2, var3, var4, var5);
      if (var20 > 0) {
         int var24 = Math.max(28, var5 * var5 / (var5 + var20));
         this.rect(var2 + var4 - 3, var3 + (var20 - Math.clamp((long)var1.scroll(), 0, var20)) * (var5 - var24) / var20, 3, var24, 1, 4473175);
      }

      return var20;
   }

   private void modelMenu(StudioCanvasRenderer.HitBox var1) {
      this.hit("menuDismiss", 382, 110, 990, 770);
      this.surface(752, 429, 594, 366);
      this.text("SELECT A MODEL", 774, 443, 550, 30, 12, this.accent, true);

      int var2;
      for (int var3 = var2 = Math.clamp((long)var1.menuScroll(), 0, Math.max(0, var1.models().size() - 6));
         var3 < Math.min(var1.models().size(), var2 + 6);
         var3++
      ) {
         String var4 = var1.models().get(var3);
         int var5 = 483 + (var3 - var2) * 44;
         if (var4.equals(var1.model()) || this.hover("model:" + var4)) {
            this.veil(762, var5, 574, 40, 8, this.accent, var4.equals(var1.model()) ? 22 : 10);
         }

         this.text(
            var4 + (var1.inactiveModels().contains(var4) ? "  [inactive]" : ""),
            774,
            var5,
            550,
            40,
            18,
            var1.inactiveModels().contains(var4) ? 11380414 : (var4.equals(var1.model()) ? this.accent : 16052735),
            var4.equals(var1.model())
         );
         this.hit("model:" + var4, 762, var5, 574, 40);
      }

      this.text("Scroll for more models", 774, 755, 550, 24, 13, 11380414, false);
   }

   private void workspaceHeader(List<String> var1, String var2) {
      this.hit("windowDrag", 128, 12, 1264, 90);
      this.brand(151);
      this.navigation(var1, var2);
   }

   private void aiEntry() {
      int var1 = MODULE_VIEW.x + (MODULE_VIEW.width - 242) / 2;
      float var2 = (float)this.light("aiConfig");
      this.veil(var1 + 2, 41, 238, 48, 24, 592146, 64);
      this.lens(var1, 38, 242, 48, 24, true);
      RoundRectangle2D var3 = roundBox(var1 + 1, 39.0F, 240.0F, 46.0F, 23);
      Paint var4 = this.g.getPaint();
      this.g
         .setPaint(
            new GradientPaint(var1, 38.0F, new Color((int)(66.0F + 24.0F * var2) << 24 | this.accent, true), var1 + 200.86F, 86.0F, new Color(1447205, true))
         );
      this.g.fill(var3);
      this.g.setPaint(new GradientPaint(var1, 38.0F, new Color(255, 255, 255, 29), var1, 66.8F, new Color(255, 255, 255, 0)));
      this.g.fill(var3);
      this.g.setPaint(var4);
      int var6 = var1 + 8;
      this.veil(var6, 45, 34, 34, 17, this.accent, 194 + (int)(32.0F * var2));
      this.edge(var6, 45, 34, 34, 17, 92);
      this.icon("lucide-search", var6 + 7, 54, 17, 17, 2169648);
      this.color(2169648);
      java.awt.geom.Path2D.Float var8;
      (var8 = new java.awt.geom.Path2D.Float()).moveTo((float)(var6 + 24), 49.0F);
      var8.quadTo((float)(var6 + 24), 54.0F, (float)(var6 + 29), 54.0F);
      var8.quadTo((float)(var6 + 24), 54.0F, (float)(var6 + 24), 59.0F);
      var8.quadTo((float)(var6 + 24), 54.0F, (float)(var6 + 19), 54.0F);
      var8.quadTo((float)(var6 + 24), 54.0F, (float)(var6 + 24), 49.0F);
      this.g.fill(var8);
      this.text("AI Config Maker", var1 + 46, 38, 150, 48, 18, 16052735, true);
      int var5 = var1 + 242 - 27 + Math.round(var2 * 2.0F);
      int var10000 = 48 / 2;
      Stroke var7 = this.g.getStroke();
      this.g.setStroke(new BasicStroke(1.7F, 1, 1));
      this.color(this.accent);
      this.g.drawLine(var5 - 4, 62, var5 + 5, 62);
      this.g.drawPolyline(new int[]{var5 + 1, var5 + 5, var5 + 1}, new int[]{58, 62, 66}, 3);
      this.g.setStroke(var7);
      this.hit("aiConfig", var1, 38, 242, 48);
   }

   private void historyMenu(StudioCanvasRenderer.HitBox var1) {
      this.veil(382, 110, 990, 770, 0, 1052699, 170);
      this.hit("menuDismiss", 382, 110, 990, 770);
      this.surface(414, 168, 926, 652);
      this.text("Session conversations", 438, 192, 650, 42, 27, 16052735, true);
      this.text("Conversations are kept in memory until the client closes.", 438, 240, 856, 26, 17, 13683423, false);
      this.assistantButton("newChat", "New chat", 1116, 192, 200, true);
      int var2 = Math.clamp((long)var1.menuScroll(), 0, Math.max(0, var1.chats().size() - 6));
      if (var1.chats().isEmpty()) {
         this.icon("lucide-cloud", 850, 408, 54, 54, this.accent);
         this.text("No conversations yet", 438, 496, 878, 40, 25, 16052735, true);
         this.text("Start a conversation and it will appear here.", 438, 548, 878, 32, 18, 11380414, false);
      }

      for (int var3 = var2; var3 < Math.min(var1.chats().size(), var2 + 6); var3++) {
         String[] var4;
         if ((var4 = var1.chats().get(var3).split("\t", 3)).length == 3) {
            int var5 = 292 + (var3 - var2) * 76;
            this.veil(438, var5, 878, 66, 12, this.hover("chat:" + var4[0]) ? this.accent : 16052735, this.hover("chat:" + var4[0]) ? 22 : 6);
            this.icon("lucide-cloud", 464, var5 + 22, 22, 22, this.accent);
            this.text(var4[1], 506, var5 + 8, 792, 28, 19, 16052735, true);
            this.text(var4[2], 506, var5 + 38, 792, 20, 13, 11380414, false);
            this.hit("chat:" + var4[0], 438, var5, 878, 66);
         }
      }

      this.text("Scroll to browse. Press Esc to return.", 438, 770, 878, 26, 14, 11380414, false);
   }

   private void compactButton(String var1, String var2, int var3, int var4, int var5, boolean var6) {
      this.rect(var3, var4, var5, 32, 12, var6 ? this.accent : 2828603);
      if (!var6) {
         this.edge(var3, var4, var5, 32, 12, this.hover(var1) ? 70 : 22);
      }

      this.text(var2, var3 + 5, var4, var5 - 10, 32, 13, var6 ? 1052699 : 13683423, true);
      this.hit(var1, var3, var4, var5, 32);
   }

   private void assistantButton(String var1, String var2, int var3, int var4, int var5, boolean var6) {
      this.rect(var3, var4, var5, 52, 13, var6 ? this.accent : 2828603);
      this.edge(var3, var4, var5, 52, 13, var6 ? 45 : (this.hover(var1) ? 80 : 35));
      this.veil(var3, var4, var5, 52, 13, 16052735, (int)(14.0 * this.light(var1)));
      if (var1.equals("model")) {
         this.text(var2, var3 + 14, var4, var5 - 48, 52, 16, 16052735, false);
         this.icon("lucide-arrow", var3 + var5 - 30, var4 + 18, 16, 16, 11380414);
      } else {
         this.text(var2, var3 + 10, var4, var5 - 20, 52, 18, var6 ? 1052699 : 16052735, true);
      }

      this.hit(var1, var3, var4, var5, 52);
   }

   private void assistantField(String var1, String var2, String var3, int var4, int var5, int var6, String var7) {
      this.rect(var4, var5, var6, 52, 13, 1052699);
      this.edge(var4, var5, var6, 52, 13, var1.equals(var7) ? 110 : 35);
      if (var1.equals(var7)) {
         this.veil(var4 + 12, var5 + 50, var6 - 24, 1, 0, this.accent, 170);
      }

      this.text(var2.isEmpty() ? var3 : var2, var4 + 16, var5, var6 - 32, 52, var1.equals("anticheat") ? 15 : 16, var2.isEmpty() ? 11380414 : 16052735, false);
      this.hit(var1, var4, var5, var6, 52);
   }

   private int assistantParagraph(String var1, int var2, int var3, int var4, int var5, int var6) {
      if (var1.isEmpty()) {
         return var3;
      } else {
         Font var7 = this.regular.deriveFont((float)var5);
         AttributedString var8;
         (var8 = new AttributedString(var1)).addAttribute(TextAttribute.FONT, var7);
         LineBreakMeasurer var10 = new LineBreakMeasurer(var8.getIterator(), this.g.getFontRenderContext());
         this.color(var6);

         while (var10.getPosition() < var1.length()) {
            TextLayout var9 = var10.nextLayout(var4);
            var3 += var5 + 9;
            var9.draw(this.g, (float)(var2 + var4 / 2.0 - var9.getBounds().getCenterX()), var3);
         }

         return var3;
      }
   }

   public static String categoryIcon(String var0) {
      switch (var0) {
         case "Combat":
            return "lucide-combat";
         case "Movement":
            return "lucide-movement";
         case "Visuals":
            return "lucide-visuals";
         case "Blocks":
            return "lucide-blocks";
         case "Player":
            return "lucide-player";
         case "Client":
            return "lucide-client";
         default:
            return "lucide-all";
      }
   }

   public static String moduleIcon(String var0) {
      switch (var0) {
         case "ESP":
            return "imgFrame";
         case "TargetESP":
            return "imgFrame6";
         case "TargetHUD":
            return "imgFrame7";
         case "Tracer":
            return "imgFrame8";
         case "NameTags":
            return "lucide-player";
         case "Freecam":
            return "imgFrame9";
         default:
            return "imgFrame1";
      }
   }

   public final StudioCanvasRenderer.RenderOutput render(StudioCanvasRenderer.UiState var1) {
      Map var2 = var1.selected().isEmpty() ? Map.of() : Map.of(var1.selected(), new StudioCanvasRenderer.ExpansionState(1.0, var1.controls()));
      return this.render(var1, new StudioCanvasRenderer.PresentationState(AppearanceConfig.defaults(), var2, "", false, "", false, ""));
   }

   public final StudioCanvasRenderer.RenderOutput render(StudioCanvasRenderer.UiState var1, StudioCanvasRenderer.PresentationState var2) {
      return this.renderFrame(var1, var2, new BufferedImage(1520, 904, 2), FULL);
   }

   public final StudioCanvasRenderer.FrameResult renderInto(StudioCanvasRenderer.UiState var1, StudioCanvasRenderer.PresentationState var2) {
      this.loadAvatar();
      if (this.avatarChanged || this.wallpaperChanged()) {
         this.runtimeState = null;
         this.avatarChanged = false;
      }

      StudioCanvasRenderer.DamageRect var3 = this.runtimeImage == null ? FULL : this.damage(var1, var2);
      if (this.runtimeImage == null) {
         this.runtimeImage = new BufferedImage(1520, 904, 2);
      }

      if (!var3.empty()) {
         this.runtimeOutput = this.renderFrame(var1, var2, this.runtimeImage, var3);
      }

      this.railDirty = false;
      this.runtimeState = var1;
      this.runtimePresentation = var2;
      return new StudioCanvasRenderer.FrameResult(this.runtimeOutput, var3);
   }

   public final boolean hasPendingImages() {
      this.loadAvatar();
      return this.avatarChanged || this.wallpaperChanged();
   }

   public final void releaseRuntime() {
      this.hoverClock = 0L;
      this.hoverLevels.clear();
      this.hoverDamage.clear();
      this.runtimeImage = null;
      this.runtimeOutput = null;
      this.runtimeState = null;
      this.runtimePresentation = null;
      synchronized (this.authorAvatars) {
         this.avatarGeneration++;
         this.authorAvatars.clear();
         this.authorRequests.clear();
         this.authorWorker.getQueue().clear();
      }
   }

   private StudioCanvasRenderer.DamageRect damage(StudioCanvasRenderer.UiState var1, StudioCanvasRenderer.PresentationState var2) {
      StudioCanvasRenderer.UiState var3 = this.runtimeState;
      StudioCanvasRenderer.PresentationState var4 = this.runtimePresentation;
      if (var3 != null && var4 != null) {
         if (!var1.status().equals(var3.status())) {
            return FULL;
         } else if (!var2.configs().equals(var4.configs())) {
            return FULL;
         } else if (!var2.friends().equals(var4.friends())) {
            return FULL;
         } else {
            AppearanceConfig var5 = var2.appearance();
            AppearanceConfig var6 = var4.appearance();
            if (var5.background() != var6.background()
               || var5.opacity() != var6.opacity()
               || var5.blur() != var6.blur()
               || var5.accent() != var6.accent()
               || var5.guiKey() != var6.guiKey()
               || var2.appearanceOpen() != var4.appearanceOpen()) {
               return FULL;
            } else if (var1.category().equals(var3.category())
               && var1.categories().equals(var3.categories())
               && var1.total() == var3.total()
               && var1.active() == var3.active()
               && var1.query().equals(var3.query())
               && var1.searchFocused() == var3.searchFocused()
               && var1.activeOnly() == var3.activeOnly()) {
               StudioCanvasRenderer.DamageRect var7 = this.railDirty ? new StudioCanvasRenderer.DamageRect(144, 122, 228, 484) : NONE;

               for (String var9 : this.hoverDamage) {
                  var7 = var7.union(this.hoverRegion(var9, var1, var2));
               }

               if (!var1.items().equals(var3.items())
                  || !var1.selected().equals(var3.selected())
                  || !var1.controls().equals(var3.controls())
                  || var1.scroll() != var3.scroll()
                  || !var1.editId().equals(var3.editId())
                  || !var2.expansions().equals(var4.expansions())) {
                  var7 = var7.union(CONTENT);
               }

               if (var2.appearanceOpen()
                  && (
                     var5.scale() != var6.scale()
                        || !var2.hexInput().equals(var4.hexInput())
                        || var2.hexEditing() != var4.hexEditing()
                        || !var2.message().equals(var4.message())
                  )) {
                  var7 = var7.union(MODAL);
               }

               if (!var2.hover().equals(var4.hover())) {
                  var7 = var7.union(this.hoverRegion(var4.hover(), var3, var4)).union(this.hoverRegion(var2.hover(), var1, var2));
               }

               return var7;
            } else {
               return FULL;
            }
         }
      } else {
         return FULL;
      }
   }

   private StudioCanvasRenderer.DamageRect hoverRegion(String var1, StudioCanvasRenderer.UiState var2, StudioCanvasRenderer.PresentationState var3) {
      if (var1.isEmpty()) {
         return NONE;
      } else if (var3.configs().open()) {
         return FULL;
      } else if (var3.friends().open()) {
         return MODAL;
      } else if (var3.appearanceOpen()) {
         return MODAL;
      } else {
         String var7 = null;
         if (var1.startsWith("card:") || var1.startsWith("module:") || var1.startsWith("bind:") || var1.startsWith("toggle:") || var1.startsWith("expand:")) {
            var7 = var1.substring(var1.indexOf(58) + 1);
         }

         if (var1.startsWith("setting:") || var1.equals("reset")) {
            var7 = var2.selected();
         }

         String var6 = var7 == null ? var1 : "card:" + var7;
         if (var1.equals("aiConfig")) {
            return FULL;
         } else if (var7 == null
            && !var1.startsWith("category:")
            && !var1.equals("appearance")
            && !var1.equals("friends")
            && !var1.equals("configs")
            && !var1.equals("aiConfig")
            && !var1.equals("all")
            && !var1.equals("active")
            && !var1.equals("search")) {
            return NONE;
         } else {
            Iterator var5 = this.runtimeOutput.hits().iterator();

            while (var5.hasNext()) {
               StudioCanvasRenderer.HitTarget var4;
               if ((var4 = (StudioCanvasRenderer.HitTarget)var5.next()).id().equals(var6)) {
                  return new StudioCanvasRenderer.DamageRect(var4.x(), var4.y(), var4.w(), var4.h());
               }
            }

            return var7 == null ? FULL : CONTENT;
         }
      }
   }

   private StudioCanvasRenderer.RenderOutput renderFrame(StudioCanvasRenderer.UiState var1, StudioCanvasRenderer.PresentationState var2, BufferedImage var3, StudioCanvasRenderer.DamageRect var4) {
      this.presentation = var2;
      this.drawingRegion = var4;
      if (this.accent != var2.appearance().accent()) {
         this.accent = var2.appearance().accent();
         this.images.clear();
      }

      int var5 = var2.appearance().background();
      this.frosted = this.background(var2.appearance());
      if (this.materialBackground != var5 || this.materialOpacity != var2.appearance().opacity() || this.materialBlur != var2.appearance().blur()) {
         this.materialOpacity = var2.appearance().opacity();
         this.materialBlur = var2.appearance().blur();
         this.materialBackground = var5;
         this.glassNormal = this.material(false, this.glassNormal);
         this.glassSelected = this.material(true, this.glassSelected);
         this.shellAccent = -1;
      }

      this.g = var3.getSubimage(var4.x(), var4.y(), var4.w(), var4.h()).createGraphics();
      this.g.translate(-var4.x(), -var4.y());
      this.hits.clear();
      this.g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
      this.g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
      this.g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
      this.g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
      if (this.shell == null || this.shellAccent != this.accent) {
         Graphics2D var25 = this.g;
         this.drawingRegion = null;
         if (this.shell == null) {
            this.shell = new BufferedImage(1520, 904, 2);
         }

         this.g = this.shell.createGraphics();
         this.g.setComposite(AlphaComposite.Clear);
         this.g.fillRect(0, 0, 1520, 904);
         this.g.setComposite(AlphaComposite.SrcOver);
         this.g.setRenderingHints(var25.getRenderingHints());
         this.g.setClip(roundBox(0.0F, 0.0F, 1520.0F, 904.0F, 32));
         this.drawClientWindow(var2.appearance());
         this.g.dispose();
         this.g = var25;
         this.shellAccent = this.accent;
         this.drawingRegion = var4;
      }

      this.g.setComposite(AlphaComposite.Src);
      this.g.drawImage(this.shell, 0, 0, null);
      this.g.setComposite(AlphaComposite.SrcOver);
      this.g.setClip(roundBox(128.0F, 12.0F, 1264.0F, 880.0F, 22));
      int[] var26 = new int[]{0, 0};

      for (int var23 = 0; var23 < var1.items().size(); var23++) {
         var26[var23 & 1] = var26[var23 & 1] + this.cardHeight(var1.items().get(var23)) + 9;
      }

      int var24 = Math.max(0, Math.max(var26[0], var26[1]) - 9 - MODULE_VIEW.height);
      if (var2.friends().open()) {
         this.workspaceHeader(var1.categories(), "friends");
         this.friendsPanel();
         this.g.dispose();
         this.drawingRegion = null;
         return new StudioCanvasRenderer.RenderOutput(var3, List.copyOf(this.hits), 0, 0);
      } else if (var2.configs().open()) {
         this.workspaceHeader(var1.categories(), "configs");
         this.configsPanel();
         this.g.dispose();
         this.drawingRegion = null;
         return new StudioCanvasRenderer.RenderOutput(var3, List.copyOf(this.hits), var24, 0);
      } else {
         this.workspaceHeader(var1.categories(), var1.category());
         this.veil(392, 30, 970, 63, 12, 723728, 160);
         String var27 = var1.category().equals("All") ? "All modules" : var1.category();
         this.icon(categoryIcon(var1.category()), 412, 51, 20, 20, 16052735);
         this.text(var27, 446, 30, 290, 63, 19, 16052735, true);
         String var28 = var1.activeOnly() ? "Enabled modules" : var1.total() + " modules";
         if (!var1.selected().isBlank()) {
            Iterator var6 = var1.items().iterator();

            while (var6.hasNext()) {
               StudioCanvasRenderer.ModuleCardItem var7;
               if ((var7 = (StudioCanvasRenderer.ModuleCardItem)var6.next()).id().equals(var1.selected())) {
                  var28 = var7.description();
                  break;
               }
            }
         }

         this.aiEntry();
         boolean var30;
         if (var30 = var1.searchFocused() || !var1.query().isEmpty()) {
            this.text(var1.query().isEmpty() ? "Search modules…" : var1.query(), 1022, 32, 222, 59, 17, 16052735, false);
         } else {
            this.text(var28, 1022, 32, 222, 59, 15, 11380414, false);
         }

         this.icon("lucide-search", 1320, 52, 19, 19, var30 ? this.accent : 13683423);
         this.hit("search", 1014, 32, 230, 58);
         this.hit("search", 1308, 32, 45, 58);
         String var32 = var1.activeOnly() ? "all" : "active";
         if (this.hover(var32) || var1.activeOnly()) {
            this.veil(1258, 42, 42, 38, 8, 16052735, 14);
         }

         this.icon("lucide-all", 1271, 53, 16, 16, var1.activeOnly() ? this.accent : 11380414);
         this.hit(var32, 1258, 42, 42, 38);
         Shape var29 = this.g.getClip();
         this.g.clip(MODULE_VIEW);
         int scrollY = Math.clamp((long)var1.scroll(), 0, var24);
         int[] var33 = new int[]{MODULE_VIEW.y - scrollY, MODULE_VIEW.y - scrollY};

         for (int var8 = 0; var8 < var1.items().size(); var8++) {
            StudioCanvasRenderer.ModuleCardItem var9 = var1.items().get(var8);
            int var10 = var8 & 1;
            int var11 = MODULE_VIEW.x + var10 * 485;
            int var12 = var33[var10];
            boolean var13 = var9.id().equals(var1.selected());
            StudioCanvasRenderer.ExpansionState var14;
            double var19 = (var14 = var2.expansions().get(var9.id())) == null ? 0.0 : var14.progress();
            int var15 = this.cardHeight(var9);
            if (var12 + var15 > MODULE_VIEW.y && var12 < MODULE_VIEW.getMaxY()) {
               boolean var16 = this.cardHovered(var9.id(), var13);
               double var21 = this.hoverClock == 0L ? (var16 ? 1 : 0) : this.light("card:" + var9.id());
               this.veil(var11, var12, 476, var15, 12, 1052693, 158);
               if (var21 > 0.0) {
                  this.veil(var11, var12, 476, var15, 12, this.accent, (int)Math.round(var21 * 17.0));
               }

               if (var13 || var21 > 0.0) {
                  this.edge(var11, var12, 476, var15, 12, var13 ? 24 : (int)Math.round(var21 * 40.0));
               }

               this.text(var9.name(), var11 + 114, var12 + 9, 248, 28, 18, var9.enabled() ? this.accent : 16052735, true);
               this.text(var9.description(), var11 + 16, var12 + 37, 444, 24, 14, 13683423, false);
               this.clippedHit("card:" + var9.id(), var11, var12, 476, var15);
               this.clippedHit("module:" + var9.id(), var11, var12, 476, 73);
               if (var13 || var21 > 0.0 || var16) {
                  Composite var17 = this.g.getComposite();
                  if (!var13) {
                     this.g.setComposite(AlphaComposite.SrcOver.derive((float)var21));
                  }

                  String var18;
                  if ((var18 = var1.editId().equals("moduleKey") && var13 ? "…" : var9.key()).isBlank() || var18.equalsIgnoreCase("none")) {
                     var18 = "Bind";
                  }

                  this.text(var18, var11 + 476 - 122, var12 + 9, 56, 26, 12, 11380414, false);
                  this.text(var13 ? "−" : "+", var11 + 476 - 34, var12 + 9, 24, 26, 16, 11380414, false);
                  this.g.setComposite(var17);
                  if (var13 || var16) {
                     this.clippedHit("bind:" + var9.id(), var11 + 476 - 125, var12 + 5, 57, 32);
                     this.clippedHit("expand:" + var9.id(), var11 + 476 - 41, var12 + 5, 35, 32);
                  }
               }

               if (var19 > 0.0 && var14 != null) {
                  Shape var35 = this.g.getClip();
                  this.g.clipRect(var11, var12 + 73, 476, var15 - 73);
                  this.settingsInteractive = var13;
                  this.inlineSettings(var1, this.fields(var14.controls()), var11, var12 + 73);
                  this.settingsInteractive = true;
                  this.g.setClip(var35);
               }
            }

            var33[var10] += var15 + 9;
         }

         if (var1.items().isEmpty()) {
            this.text("No matching modules", MODULE_VIEW.x, 330, MODULE_VIEW.width, 48, 30, 13683423, false);
         }

         this.g.setClip(var29);
         if (var24 > 0) {
            int var34 = Math.max(30, MODULE_VIEW.height * MODULE_VIEW.height / (MODULE_VIEW.height + var24));
            this.rect(1374, MODULE_VIEW.y + scrollY * (MODULE_VIEW.height - var34) / var24, 3, var34, 2, 11380414);
         }

         if (var2.appearanceOpen()) {
            this.appearancePanel();
         }

         if (var2.friends().open()) {
            this.friendsPanel();
         }

         this.g.dispose();
         this.drawingRegion = null;
         return new StudioCanvasRenderer.RenderOutput(var3, List.copyOf(this.hits), var24, 0);
      }
   }

   private void leftText(String var1, int var2, int var3, int var4, int var5, int var6, int var7, boolean var8) {
      if (!var1.isEmpty() && var4 > 0 && var5 > 0 && (this.drawingRegion == null || this.drawingRegion.intersects(var2, var3, var4, var5))) {
         Font var9 = this.fonts.computeIfAbsent(new StudioCanvasRenderer.FontCacheKey(var6, var8, false), var3x -> (var8 ? this.strong : this.regular).deriveFont((float)var6));
         TextLayout var10 = this.textLayouts
            .computeIfAbsent(
               new StudioCanvasRenderer.TextCacheKey(var1, var4, var6, var8, false),
               var4x -> {
                  String text = var1;
                  TextLayout var5x;
                  for (var5x = new TextLayout(text, var9, this.g.getFontRenderContext());
                     var5x.getBounds().getWidth() > var4 - 10 && !text.isEmpty();
                     var5x = new TextLayout(text + "…", var9, this.g.getFontRenderContext())
                  ) {
                     text = text.substring(0, text.offsetByCodePoints(text.length(), -1));
                  }

                  return var5x;
               }
            );
         Shape var11 = this.g.getClip();
         this.g.clipRect(var2, var3, var4, var5);
         this.color(var7);
         var10.draw(this.g, var2, (float)(var3 + var5 / 2.0 - var10.getBounds().getCenterY()));
         this.g.setClip(var11);
      }
   }

   private void moonToggle(boolean var1, int var2, int var3) {
      this.rect(var2, var3, 42, 26, 13, var1 ? this.accent : 11380414);
      this.rect(var2 + (var1 ? 20 : 4), var3 + 4, 18, 18, 9, 1381152);
   }

   final boolean animateHover(String var1, String var2, long var3) {
      String var5 = var1;
      if (var1.startsWith("module:") || var1.startsWith("bind:") || var1.startsWith("expand:") || var1.startsWith("toggle:")) {
         var5 = "card:" + var1.substring(var1.indexOf(58) + 1);
      }

      if ((var1.startsWith("setting:") || var1.equals("reset")) && !var2.isEmpty()) {
         var5 = "card:" + var2;
      }

      double var6 = this.hoverClock == 0L ? 0.016666666666666666 : Math.max(0L, var3 - this.hoverClock) * 1.0E-9;
      this.hoverClock = var3;
      this.hoverDamage.clear();
      if (var1.startsWith("setting:")) {
         this.hoverLevels.putIfAbsent(var1, 0.0);
      }

      if (!var5.isEmpty()) {
         this.hoverLevels.putIfAbsent(var5, 0.0);
      }

      Iterator var14 = this.hoverLevels.entrySet().iterator();

      while (var14.hasNext()) {
         Entry var15;
         double var8 = !((String)(var15 = (Entry)var14.next()).getKey()).equals(var5) && !((String)var15.getKey()).equals(var1) ? 0.0 : 1.0;
         double var10 = (Double)var15.getValue();
         double var12 = WallpaperManager.animations ? var10 + (var8 - var10) * -Math.expm1(-var6 * (var8 == 1.0 ? 27 : 20)) : var8;
         if (Math.abs(var8 - var12) < 0.012) {
            var12 = var8;
         }

         if (Math.round(var10 * 80.0) != Math.round(var12 * 80.0)) {
            this.hoverDamage.add((String)var15.getKey());
         }

         if (var12 == 0.0 && var8 == 0.0) {
            var14.remove();
         } else {
            var15.setValue(var12);
         }
      }

      return !this.hoverDamage.isEmpty();
   }

   private double light(String var1) {
      if (this.hoverClock == 0L) {
         return this.hover(var1) ? 1.0 : 0.0;
      } else {
         return this.hoverLevels.getOrDefault(var1, 0.0);
      }
   }

   private boolean hover(String var1) {
      return this.presentation != null && this.presentation.hover().equals(var1);
   }

   private boolean cardHovered(String var1, boolean var2) {
      return this.hover("card:" + var1)
         || this.hover("module:" + var1)
         || this.hover("bind:" + var1)
         || this.hover("toggle:" + var1)
         || this.hover("expand:" + var1)
         || var2 && (this.presentation.hover().startsWith("setting:") || this.hover("reset"));
   }

   private List<StudioCanvasRenderer.ControlItem> fields(List<StudioCanvasRenderer.ControlItem> var1) {
      return this.fieldCache
         .computeIfAbsent(
            var1,
            var0 -> var0.stream()
               .filter(var0x -> !var0x.kind().equals("section") && !var0x.kind().equals("divider") && !var0x.id().equals("moduleKey"))
               .toList()
         );
   }

   private int cardHeight(StudioCanvasRenderer.ModuleCardItem var1) {
      StudioCanvasRenderer.ExpansionState var2 = this.presentation.expansions().get(var1.id());
      return 73 + (var2 == null ? 0 : (int)Math.round(var2.progress() * inlineHeight(this.fields(var2.controls()))));
   }

   private void clippedHit(String var1, int var2, int var3, int var4, int var5) {
      if (this.settingsInteractive || !var1.startsWith("setting:") && !var1.equals("reset")) {
         Rectangle var6 = new Rectangle(var2, var3, var4, var5).intersection(MODULE_VIEW);
         if (this.g.getClip() != null) {
            var6 = var6.intersection(this.g.getClip().getBounds());
         }

         if (var6.width > 0 && var6.height > 0) {
            this.hit(var1, var6.x, var6.y, var6.width, var6.height);
         }
      }
   }

   private static int rowHeight(StudioCanvasRenderer.ControlItem var0) {
      return var0.kind().equals("modeOption") ? 32 : 48;
   }

   private static int inlineHeight(List<StudioCanvasRenderer.ControlItem> var0) {
      return var0.stream().mapToInt(StudioCanvasRenderer::rowHeight).sum() + 56;
   }

   private void inlineSettings(StudioCanvasRenderer.UiState var1, List<StudioCanvasRenderer.ControlItem> var2, int var3, int var4) {
      this.veil(var3 + 16, var4 - 2, 444, 2, 0, 4473175, 210);
      var4 += 8;
      Iterator var11 = var2.iterator();

      while (var11.hasNext()) {
         StudioCanvasRenderer.ControlItem var5;
         int var6 = rowHeight(var5 = (StudioCanvasRenderer.ControlItem)var11.next());
         if (var4 + var6 > MODULE_VIEW.y && var4 < MODULE_VIEW.getMaxY()) {
            double var9;
            if ((var9 = this.light("setting:" + var5.id())) > 0.0) {
               this.veil(var3 + 8, var4, 460, 36, 8, this.accent, (int)Math.round(var9 * 13.0));
            }

            if (!var5.kind().equals("modeOption")) {
               this.text(var5.label(), var3 + 16, var4, 186, 36, 16, 16052735, false);
            }

            int var7 = var3 + 476 - 258;
            boolean isEdit = var5.id().equals(var1.editId());
            if (var5.kind().equals("modeOption")) {
               this.veil(var7, var4 - 4, 240, 32, 0, 1052699, 255);
               if (var5.enabled() || this.hover("setting:" + var5.id())) {
                  this.veil(var7 + 4, var4 - 2, 232, 28, 6, var5.enabled() ? this.accent : 16052735, var5.enabled() ? 38 : 14);
               }

               this.text(var5.value(), var7 + 12, var4 - 4, 200, 32, 17, var5.enabled() ? this.accent : 16052735, var5.enabled());
               if (var5.enabled()) {
                  this.color(this.accent);
                  this.g.fillOval(var7 + 220, var4 + 9, 6, 6);
               }

               this.clippedHit("setting:" + var5.id(), var7, var4 - 4, 240, 32);
            } else if (var5.kind().equals("mode")) {
               this.veil(var7, var4 + 4, 240, 32, 8, 1052699, 255);
               if (var5.enabled()) {
                  this.edge(var7, var4 + 4, 240, 32, 8, 85);
               }

               this.text(var5.value(), var7 + 12, var4 + 4, 204, 32, 17, 16052735, false);
               this.color(var5.enabled() ? this.accent : 13683423);
               this.g.setStroke(new BasicStroke(1.6F, 1, 1));
               int var8 = var4 + 20;
               int var14 = var5.enabled() ? -3 : 3;
               this.g.drawPolyline(new int[]{var7 + 217, var7 + 222, var7 + 227}, new int[]{var8 - var14, var8 + var14, var8 - var14}, 3);
               this.clippedHit("setting:" + var5.id(), var7, var4, 240, 40);
            } else if (var5.kind().equals("status")) {
               this.text(var5.value(), var7, var4, 240, 36, 16, 13683423, false);
            } else if (var5.kind().equals("boolean")) {
               this.moonToggle(var5.enabled(), var7 + 99, var4 + 5);
               this.clippedHit("setting:" + var5.id(), var7, var4, 240, 40);
            } else if (var5.kind().equals("number")) {
               this.rect(var7, var4 + 13, 168, 10, 5, 1052699);
               this.rect(var7, var4 + 13, Math.max(5, (int)(168.0 * var5.ratio())), 10, 5, this.accent);
               this.color(16052735);
               this.g.fillOval(var7 + Math.clamp((long)((int)(168.0 * var5.ratio()) - 4), 0, 160), var4 + 14, 8, 8);
               this.text(var5.value(), var7 + 170, var4, 70, 36, 16, 16052735, true);
               this.clippedHit("setting:" + var5.id(), var7, var4, 168, 40);
            } else {
               this.veil(var7, var4 + 4, 240, 32, 8, isEdit ? this.accent : 1052699, 255);
               this.text(var5.value() + (isEdit ? "_" : ""), var7 + 12, var4 + 4, 216, 32, 17, 16052735, false);
               this.clippedHit("setting:" + var5.id(), var7, var4, 240, 40);
            }
         }

         var4 += var6;
      }

      this.text("Reset to defaults", var3 + 16, var4, 444, 36, 16, 11380414, false);
      this.clippedHit("reset", var3 + 16, var4, 444, 36);
   }

   private static String communityText(JsonObject var0, String var1) {
      try {
         return var0.has(var1) ? var0.get(var1).getAsString() : "";
      } catch (RuntimeException var2) {
         return "";
      }
   }

   private void stars(double var1, int var3, int var4, String var5) {
      for (int var6 = 0; var6 < 5; var6++) {
         java.awt.geom.Path2D.Float var7 = new java.awt.geom.Path2D.Float();

         for (int var8 = 0; var8 < 10; var8++) {
            double var9 = -1.5707963267948966 + var8 * 3.141592653589793 / 5.0;
            double var11 = var8 % 2 == 0 ? 11.0 : 5.0;
            double var13 = var3 + var6 * 38 + 16 + Math.cos(var9) * var11;
            double var15 = var4 + 16 + Math.sin(var9) * var11;
            if (var8 == 0) {
               var7.moveTo(var13, var15);
            } else {
               var7.lineTo(var13, var15);
            }
         }

         var7.closePath();
         this.color(var1 >= var6 + 1 ? 16110992 : 4473175);
         this.g.fill(var7);
         if (!var5.isEmpty()) {
            this.hit(var5 + (var6 + 1), var3 + var6 * 38, var4, 34, 34);
         }
      }
   }

   public final StudioCanvasRenderer.RenderOutput renderCommunity(
      AppearanceConfig var1,
      String var2,
      List<JsonObject> var3,
      JsonObject var4,
      Map<String, String> var5,
      String var6,
      String var7,
      String var8,
      int var9,
      int var10,
      boolean var11,
      boolean var12,
      boolean var13,
      int var14
   ) {
      this.accent = var1.accent();
      this.presentation = new StudioCanvasRenderer.PresentationState(var1, Map.of(), var8, false, "", false, "");
      this.drawingRegion = null;
      this.frosted = this.background(var1);
      if (this.runtimeImage == null) {
         this.runtimeImage = new BufferedImage(1520, 904, 2);
      }

      this.g = this.runtimeImage.createGraphics();
      this.hits.clear();
      this.avatarChanged = false;

      try {
         this.g.setComposite(AlphaComposite.Clear);
         this.g.fillRect(0, 0, 1520, 904);
         this.g.setComposite(AlphaComposite.SrcOver);
         this.g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
         this.g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
         this.g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
         this.g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
         this.drawClientWindow(var1);
         this.workspaceHeader(this.workspaceCategories, "configs");
         this.text("Library", 392, 35, 220, 42, 23, 16052735, true);
         this.aiEntry();
         this.configButton("myProfile", "My profile", 1124, 36, 165, false, !var12);
         this.icon("lucide-close", 1320, 44, 20, 20);
         this.hit("back", 1305, 30, 50, 50);
         String[] var26 = new String[]{"Backgrounds", "Scripts", "Configs", "Users"};
         int var30 = MODULE_VIEW.x;
         int var15 = MODULE_VIEW.width;
         this.veil(var30, 106, var15, 56, 15, 16052735, 7);

         for (int var16 = 0; var16 < var26.length; var16++) {
            String var17;
            String var18 = "tab:" + (var17 = var26[var16]);
            int var19 = var30 + 4 + var16 * (var15 - 8) / var26.length;
            int var20 = var30 + 4 + (var16 + 1) * (var15 - 8) / var26.length;
            boolean var21 = var2.equals(var17);
            this.veil(var19 + 2, 110, var20 - var19 - 4, 48, 12, var21 ? this.accent : 16052735, var21 ? 29 : (int)(18.0 * this.light(var18)));
            this.text(var17.equals("Backgrounds") ? "Themes" : var17, var19, 110, var20 - var19, 48, 17, var21 ? 16052735 : 13683423, var21);
            this.hit(var18, var19, 110, var20 - var19, 48);
         }
         String var40 = switch (var2) {
            case "Backgrounds" -> "Theme gallery";
            case "Configs" -> "Public configs";
            case "Users" -> "Community profiles";
            default -> "Script library";
         };
         this.text(var40, 392, 171, 780, 57, 35, 16052735, true);
         this.surface(392, 236, 370, 596);
         this.surface(774, 236, 588, 596);
         if (!var2.equals("Scripts")) {
            this.text(var3.size() + (var3.size() == 1 ? " result" : " results"), 410, 302, 336, 17, 12, 11380414, false);
         }

         if (var2.equals("Scripts")) {
            this.icon("lucide-client", 549, 356, 44, 44, this.accent);
            this.text("No scripts yet", 406, 425, 344, 36, 22, 16052735, true);
            this.libraryCover(790, 252, 556, 235, null, "Scripts", "Coming in a future update");
         } else {
            this.assistantField(
               "field:search",
               var5.getOrDefault("search", ""),
               var2.equals("Backgrounds") ? "Search themes" : "Search " + var2.toLowerCase(Locale.ROOT),
               406,
               246,
               240,
               var6
            );
            this.configButton("refresh", var12 ? "..." : "Search", 660, 254, 90, false, !var12);
            if (var3.isEmpty()) {
               this.icon("lucide-cloud", 546, 405, 50, 50, this.accent);
               this.text(var12 ? "Loading..." : "No results yet", 406, 488, 344, 36, 24, 16052735, true);
            }

            int var41;
            int var44 = (var41 = Math.clamp((long)var9, 0, communityScrollLimit(var2, var3.size()))) / 72;
            Shape var46 = this.g.getClip();
            this.g.clipRect(406, 324, 344, 422);
            if (var2.equals("Backgrounds")) {
               this.themeTiles(var3, var4, var41);
            } else {
               for (int var48 = var44; var48 < Math.min(var44 + 7, var3.size()); var48++) {
                  JsonObject var54;
                  String var27 = communityText(var54 = (JsonObject)var3.get(var48), "id");
                  int var31 = 324 + var48 * 72 - var41;
                  boolean isSel = var27.equals(communityText(var4, "id"));
                  this.veil(406, var31, 344, 62, 14, isSel ? this.accent : 16052735, isSel ? 18 : 3 + (int)(13.0 * this.light("item:" + var27)));
                  this.edge(406, var31, 344, 62, 14, isSel ? 55 : 12);
                  if (isSel) {
                     this.veil(406, var31 + 13, 3, 36, 2, this.accent, 230);
                  }

                  this.veil(417, var31 + 11, 40, 40, 13, this.accent, isSel ? 32 : 16);
                  this.authorAvatar(communityText(var54, "avatarUrl"), 417, var31 + 11, 40);
                  this.text(communityText(var54, "name"), 470, var31 + 5, 264, 28, 17, 16052735, true);
                  String var37 = var2.equals("Users")
                     ? communityText(var54, "stars") + " of 5 · " + communityText(var54, "count") + " reviews"
                     : communityText(var54, "author") + (var2.equals("Backgrounds") ? " · " + communityText(var54, "kind").toUpperCase(Locale.ROOT) : "");
                  this.text(var37, 470, var31 + 34, 264, 20, 12, 11380414, false);
                  int var36 = Math.max(var31, 324);
                  int var32;
                  if ((var32 = Math.min(var31 + 62, 746)) > var36) {
                     this.hit("item:" + var27, 406, var36, 344, var32 - var36);
                  }
               }
            }

            this.g.setClip(var46);
            this.configButton("previous", "Previous", 406, 778, 104, false, var10 > 0 && !var12);
            this.text("Page " + (var10 + 1), 516, 778, 110, 38, 14, 11380414, false);
            this.configButton("next", "Next", 640, 778, 110, false, var11 && !var12);
            if (var2.equals("Users")) {
               if (var4.size() == 0) {
                  this.text("Meet the community", 796, 382, 540, 40, 28, 16052735, true);
                  this.assistantParagraph("Browse profiles, discover creators and share your experience with a star rating.", 796, 450, 538, 21, 13683423);
               } else if (var13) {
                  this.text("Your public profile", 796, 254, 540, 38, 27, 16052735, true);
                  String[] var52 = new String[]{"name", "bio", "pronouns", "activity"};
                  String[] var56 = new String[]{"Display name", "BIO", "Pronouns", "Current activity"};

                  for (int var29 = 0; var29 < 4; var29++) {
                     int var35 = 306 + var29 * 88;
                     this.text(var56[var29], 796, var35, 538, 22, 13, 11380414, true);
                     this.assistantField("field:" + var52[var29], var5.getOrDefault(var52[var29], ""), var56[var29], 796, var35 + 28, 540, var6);
                  }

                  this.text("These fields are visible to other members.", 796, 680, 540, 26, 14, 11380414, false);
                  this.configButton("saveProfile", "Save profile", 796, 744, 540, true, !var12);
               } else {
                  this.veil(790, 252, 556, 79, 16, this.accent, 16);
                  this.authorAvatar(communityText(var4, "avatarUrl"), 802, 260, 56);
                  this.text(communityText(var4, "name"), 875, 252, 461, 38, 28, 16052735, true);
                  this.text(communityText(var4, "pronouns"), 875, 294, 461, 25, 15, this.accent, false);
                  this.assistantParagraph(communityText(var4, "bio"), 796, 342, 538, 18, 13683423);
                  this.text(communityText(var4, "activity"), 796, 432, 540, 28, 17, this.accent, false);
                  double var51 = 0.0;

                  try {
                     var51 = var4.get("stars").getAsDouble();
                  } catch (Exception var24) {
                  }

                  this.stars(var51, 796, 478, "");
                  this.text(String.format(Locale.ROOT, "%.1f of 5 · %s reviews", var51, communityText(var4, "count")), 988, 478, 211, 34, 16, 11380414, false);
                  this.configButton("showReviews", "Reviews", 1212, 476, 124, false, true);
                  if (var4.has("mine") && var4.get("mine").getAsBoolean()) {
                     this.configButton("editProfile", "Edit profile", 796, 550, 540, true, !var12);
                  } else {
                     this.text("Your review", 796, 540, 540, 24, 15, 16052735, true);
                     this.stars(var14, 796, 576, "rating:");
                     this.assistantField("field:review", var5.getOrDefault("review", ""), "Add a short review (optional)", 796, 626, 540, var6);
                     this.configButton("saveReview", "Save review", 796, 698, 540, true, var14 > 0 && !var12);
                  }

                  if (var4.has("reviews") && var4.getAsJsonArray("reviews").size() > 0) {
                     JsonObject var34 = var4.getAsJsonArray("reviews").get(0).getAsJsonObject();
                     this.text(communityText(var34, "name") + "  ·  " + communityText(var34, "stars") + " of 5", 796, 754, 540, 24, 13, this.accent, true);
                     this.text(communityText(var34, "text"), 796, 782, 540, 24, 14, 13683423, false);
                  }
               }
            } else if (var2.equals("Backgrounds")) {
               boolean var50 = var4.size() > 0;
               String var55 = communityText(var4, "id");
               BufferedImage var28 = this.themeImages.get(var55);
               var8 = communityText(var4, "author");
               String var39 = communityText(var4, "kind").toUpperCase(Locale.ROOT);
               this.libraryCover(
                  790,
                  252,
                  556,
                  218,
                  var28,
                  var50 ? communityText(var4, "name") : "Choose a theme",
                  var50 ? String.join(" · ", Stream.of(var8, var39).filter(var0 -> !var0.isEmpty()).toList()) : "Wallpaper preview"
               );
               this.configButton("applyWallpaper", "Apply theme", 792, 480, 190, true, var50 && !var12);
               this.configButton("author", "Creator", 994, 480, 148, false, var4.has("authorId") && !var12);
               if (var4.has("mine") && var4.get("mine").getAsBoolean()) {
                  this.configButton("deleteWallpaper", "Remove", 1154, 480, 190, false, !var12);
               }

               this.rule(792, 536, 550);
               this.text("Import wallpaper", 794, 548, 342, 38, 22, 16052735, true);
               this.configButton("importWallpaper", "Choose file", 1189, 548, 155, false, !WallpaperManager.busy);
               this.assistantField("field:url", var5.getOrDefault("url", ""), "Paste an Imgur image link", 794, 599, 370, var6);
               this.configButton("importImgur", "Import link", 1176, 606, 168, false, !WallpaperManager.busy);
               this.text(var7, 794, 653, 550, 22, 13, 13683423, false);
               this.text("Publish current wallpaper", 794, 686, 548, 30, 17, 16052735, true);
               this.assistantField("field:title", var5.getOrDefault("title", ""), "Wallpaper name", 794, 721, 370, var6);
               this.configButton("publishWallpaper", "Publish", 1176, 728, 168, true, WallpaperManager.available() && !var12);
            } else {
               boolean var49 = var4.size() > 0;
               this.libraryCover(
                  790,
                  252,
                  556,
                  208,
                  null,
                  var49 ? communityText(var4, "name") : "Choose a config",
                  var49 ? communityText(var4, "author") : "Community library"
               );
               this.configButton("loadConfig", "Load config", 794, 480, 273, true, var49 && !var12);
               this.configButton("author", "Creator profile", 1079, 480, 265, false, var4.has("authorId") && !var12);
               this.rule(794, 547, 550);
               this.text("Save to my library", 794, 565, 550, 34, 22, 16052735, true);
               this.assistantField("field:title", var5.getOrDefault("title", ""), "Private copy name", 794, 615, 365, var6);
               this.configButton("copyConfig", "Save copy", 1171, 622, 173, false, var49 && !var12);
               this.configButton("myConfigs", "My configs", 794, 754, 157, false, true);
               this.configButton("copyConfigId", "Copy shared ID", 963, 754, 165, false, var49);
               if (var4.has("mine") && var4.get("mine").getAsBoolean()) {
                  this.configButton("deleteConfig", "Unpublish", 1140, 754, 204, false, !var12);
               }
            }
         }

         this.color(this.accent);
         this.g.fillOval(396, 861, 5, 5);
         this.text(var7, 414, 850, 942, 28, 12, 11380414, false);
         if (var5.containsKey("_reviews")) {
            this.veil(382, 112, 994, 770, 0, 1052699, 170);
            this.hits.clear();
            this.hit("reviewDismiss", 0, 0, 1520, 904);
            this.surface(426, 160, 900, 650);
            this.hit("reviewBody", 426, 160, 900, 650);
            this.text("Reviews for " + communityText(var4, "name"), 452, 188, 752, 40, 27, 16052735, true);
            this.icon("lucide-close", 1266, 200, 20, 20);
            this.hit("reviewDismiss", 1254, 188, 44, 44);
            JsonArray var42 = var4.has("reviews") ? var4.getAsJsonArray("reviews") : new JsonArray();
            int var45 = Math.clamp((long)Integer.parseInt((String)var5.get("_reviews")), 0, Math.max(0, var42.size() - 4));
            if (var42.isEmpty()) {
               this.text("No reviews yet", 452, 430, 826, 40, 24, 13683423, false);
            }

            for (int var47 = var45; var47 < Math.min(var45 + 4, var42.size()); var47++) {
               JsonObject var53 = var42.get(var47).getAsJsonObject();
               int var57 = 264 + (var47 - var45) * 118;
               this.veil(452, var57, 834, 108, 16, 16052735, 6);
               this.text(communityText(var53, "name") + " · " + communityText(var53, "stars") + " stars", 472, var57 + 8, 800, 26, 17, this.accent, true);
               this.assistantParagraph(communityText(var53, "text"), 472, var57 + 32, 800, 15, 13683423);
            }

            this.text("Scroll to browse the 20 most recent reviews", 452, 758, 826, 24, 14, 11380414, false);
         }
      } finally {
         this.g.dispose();
      }

      return new StudioCanvasRenderer.RenderOutput(this.runtimeImage, List.copyOf(this.hits), communityScrollLimit(var2, var3.size()), 0);
   }

   public final void themePreview(String var1, BufferedImage var2) {
      if (var2 != null) {
         this.themeImages.put(var1, var2);
         if (this.themeImages.size() > 16) {
            this.themeImages.remove(this.themeImages.keySet().iterator().next());
         }
      }
   }

   final boolean hasThemePreview(String var1) {
      return this.themeImages.containsKey(var1);
   }

   static int communityScrollLimit(String var0, int var1) {
      return var0.equals("Backgrounds") ? Math.max(0, (var1 + 1) / 2 - 3) * 140 : Math.max(0, var1 - 6) * 72;
   }

   private void themeTiles(List<JsonObject> var1, JsonObject var2, int var3) {
      int var4;
      for (int var5 = (var4 = var3 / 140) << 1; var5 < Math.min(var1.size(), var4 + 4 << 1); var5++) {
         JsonObject var6;
         String var7;
         String var8 = "item:" + (var7 = communityText(var6 = (JsonObject)var1.get(var5), "id"));
         int var9 = 406 + var5 % 2 * 176;
         int var10 = 324 + var5 / 2 * 140 - var3;
         boolean var11 = var7.equals(communityText(var2, "id"));
         this.veil(var9, var10, 168, 130, 12, var11 ? this.accent : 16052735, var11 ? 27 : 9 + (int)(14.0 * this.light(var8)));
         BufferedImage var13;
         if ((var13 = this.themeImages.get(var7)) != null) {
            this.coverImage(var13, var9 + 4, var10 + 4, 160, 78, 10);
         } else {
            this.veil(var9 + 4, var10 + 4, 160, 78, 10, this.accent, 16);
            this.icon("lucide-world", var9 + 73, var10 + 32, 20, 20, 13683423);
         }

         this.text(communityText(var6, "name"), var9 + 9, var10 + 84, 151, 24, 14, 16052735, true);
         this.text(communityText(var6, "kind").toUpperCase(Locale.ROOT), var9 + 10, var10 + 107, 146, 17, 11, 11380414, false);
         this.edge(var9, var10, 168, 130, 12, var11 ? 148 : 27);
         int var12 = Math.max(324, var10);
         int var14;
         if ((var14 = Math.min(746, var10 + 130)) > var12) {
            this.hit(var8, var9, var12, 168, var14 - var12);
         }
      }
   }

   private void coverImage(BufferedImage var1, int var2, int var3, int var4, int var5, int var6) {
      Shape var7 = this.g.getClip();
      this.g.clip(roundBox(var2, var3, var4, var5, var6));
      double var8;
      var6 = (int)Math.ceil((var8 = Math.max((double)var4 / var1.getWidth(), (double)var5 / var1.getHeight())) * var1.getWidth());
      int var11 = (int)Math.ceil(var8 * var1.getHeight());
      this.g.drawImage(var1, var2 + (var4 - var6) / 2, var3 + (var5 - var11) / 2, var6, var11, null);
      this.g.setClip(var7);
   }

   private void libraryCover(int var1, int var2, int var3, int var4, BufferedImage var5, String var6, String var7) {
      Shape var8 = this.g.getClip();
      Paint var9 = this.g.getPaint();
      RoundRectangle2D var10 = roundBox(var1, var2, var3, var4, 19);
      this.g.clip(var10);
      if (var5 != null) {
         this.coverImage(var5, var1, var2, var3, var4, 0);
      } else {
         this.g.setPaint(new GradientPaint(var1, var2, new Color(2631220), var1 + var3, var2 + var4, new Color(this.accent).darker().darker()));
         this.g.fill(var10);

         for (int var13 = 0; var13 < 15; var13++) {
            float var11 = var2 + var4 * 0.25F + var13 * 9;
            java.awt.geom.Path2D.Float var12;
            (var12 = new java.awt.geom.Path2D.Float()).moveTo(var1 + var3 * 0.22F, var11 + var4 * 0.85F);
            var12.curveTo(var1 + var3 * 0.52F, var11 + var4 * 0.76F, var1 + var3 * 0.68F, var11 - var4 * 1.08F, (float)(var1 + var3 + 12), var11 - var4 * 0.32F);
            this.g.setColor(new Color(255, 252, 255, 34 + var13 * 3));
            this.g.draw(var12);
         }
      }

      this.g.setPaint(new GradientPaint(var1, var2, new Color(15, 13, 23, 0), var1, var2 + var4, new Color(14, 12, 21, 215)));
      this.g.fill(var10);
      this.g.setPaint(var9);
      this.g.setClip(var8);
      this.text(var6, var1 + 22, var2 + var4 - 79, var3 - 44, 42, 30, 16052735, true);
      this.text(var7, var1 + 23, var2 + var4 - 35, var3 - 46, 22, 14, 14801642, false);
      this.edge(var1, var2, var3, var4, 19, 44);
   }

   private void configsPanel() {
      StudioCanvasRenderer.ConfigPanelState var1 = this.presentation.configs();
      this.text("Library", 392, 32, 206, 48, 23, 16052735, true);
      this.aiEntry();
      this.icon("lucide-close", 1322, 45, 20, 20);
      this.hit("configDismiss", 1304, 30, 52, 50);
      this.text(var1.publicTab() ? "Public configs" : "My configs", 392, 110, 438, 66, 42, 16052735, true);
      this.configButton("configPublic", "Public configs", 942, 126, 157, false, true);
      this.configButton("configThemes", "Themes", 1111, 126, 157, false, true);
      int var2 = var1.publicTab() ? var1.publicItems().size() : var1.names().size();
      this.surface(392, 198, 438, 622);
      this.surface(848, 198, 514, 622);
      this.text(var1.publicTab() ? "Community" : "Saved setups", 414, 218, 394, 36, 23, 16052735, true);
      if (var1.publicTab()) {
         this.assistantField("configSearch", var1.search(), "Search by name or ID", 414, 267, 290, var1.focus().equals("search") ? "configSearch" : "");
         this.configButton("configFind", "Search", 714, 274, 96, false, !var1.busy());
      } else {
         this.text(var2 + " of 20 saved", 414, 261, 394, 25, 14, 11380414, false);
      }

      int var3 = Math.clamp((long)var1.scroll(), 0, Math.max(0, var2 - 7));
      int var4 = var1.publicTab() ? 333 : 304;
      if (var2 == 0) {
         this.text(var1.publicTab() ? "No matching configs" : "Your saved configs will appear here", 414, 422, 394, 48, 18, 13683423, false);
      }

      for (int var5 = var3; var5 < Math.min(var3 + 7, var2); var5++) {
         StudioCanvasRenderer.PublicConfigItem var6;
         String var7 = (var6 = var1.publicTab() ? var1.publicItems().get(var5) : null) == null ? var1.names().get(var5) : var6.name();
         String var8 = var6 == null ? var7 : var6.id();
         int var9 = var4 + (var5 - var3) * 55;
         boolean var10 = var8.equals(var1.selected());
         var8 = "configSelect:" + var8;
         this.veil(406, var9, 410, 49, 11, var10 ? this.accent : 16052735, var10 ? 27 : 4 + (int)(13.0 * this.light(var8)));
         if (var10) {
            this.veil(406, var9 + 12, 3, 25, 2, this.accent, 225);
         }

         if (var6 != null) {
            this.authorAvatar(var6.avatarUrl(), 420, var9 + 7, 34);
         } else {
            this.icon("lucide-client", 426, var9 + 15, 18, 18, var10 ? this.accent : 13683423);
         }

         this.text(var7, 468, var9, 286, var6 == null ? 49 : 30, 17, 16052735, var10);
         if (var6 != null) {
            this.text(var6.author(), 468, var9 + 26, 286, 17, 12, 11380414, false);
         }

         this.hit(var8, 406, var9, 410, 49);
      }

      this.configButton("configRefresh", "Refresh", var1.publicTab() ? 414 : 555, 758, 112, false, !var1.busy());
      if (var1.publicTab()) {
         this.configButton("configPrevious", "Previous", 544, 758, 106, false, var1.page() > 0 && !var1.busy());
         this.configButton("configNext", "Next", 660, 758, 86, false, var1.hasMore() && !var1.busy());
         this.text(var1.page() + 1 + "", 753, 758, 56, 38, 14, 11380414, false);
      }

      label235: {
         StudioCanvasRenderer.PublicConfigItem var11 = var1.publicItems().stream().filter(var1x -> var1x.id().equals(var1.selected())).findFirst().orElse(null);
         boolean var12;
         String var13 = (var12 = var1.publicTab() ? var11 != null : var1.names().contains(var1.selected()))
            ? (var1.publicTab() ? var11.name() : var1.selected())
            : "New config";
         this.libraryCover(864, 214, 482, 176, null, var13, var1.publicTab() && var11 != null ? var11.author() : "Personal library");
         StudioCanvasRenderer var10000;
         String var10001;
         String var10002;
         short var10003;
         short var10004;
         short var10005;
         boolean var10006;
         boolean var10007;
         if (!var1.deletePending().isEmpty()) {
            this.text("Delete this config?", 874, 424, 462, 42, 24, 16052735, true);
            this.text(var1.deletePending(), 874, 476, 462, 36, 17, this.accent, true);
            this.configButton("configDeleteConfirm", "Delete permanently", 874, 556, 225, true, !var1.busy());
            var10000 = this;
            var10001 = "configDeleteCancel";
            var10002 = "Cancel";
            var10003 = 1111;
            var10004 = 556;
            var10005 = 225;
            var10006 = false;
            var10007 = true;
         } else {
            this.text(var1.publicTab() ? "Private copy name" : "Config name", 874, 414, 462, 26, 15, 13683423, true);
            this.assistantField("configInput", var1.input(), "Enter a name", 874, 448, 462, var1.focus().equals("name") ? "configInput" : "");
            boolean var15 = var1.input().strip().matches("[A-Za-z0-9 _-]{1,32}");
            boolean var16 = var1.names().stream().anyMatch(var1x -> var1x.equalsIgnoreCase(var1.input().strip()));
            if (var1.publicTab()) {
               this.configButton("configLoadPublic", "Load config", 874, 521, 225, true, var12 && !var1.busy());
               this.configButton("configCopy", "Save private copy", 1111, 521, 225, false, var12 && var15 && !var16 && !var1.busy() && var1.names().size() < 20);
               this.configButton("configCopyId", "Copy shared ID", 874, 584, 225, false, var12);
               this.configButton("configUnpublish", "Unpublish", 1111, 584, 225, false, var12 && var11.mine() && !var1.busy());
               break label235;
            }

            this.configButton(
               "configSave", var16 ? "Update saved settings" : "Save current settings", 874, 521, 462, true, var15 && !var1.busy() && (var16 || var2 < 20)
            );
            if (!var12) {
               break label235;
            }

            this.text("Selected config", 874, 593, 462, 27, 15, 13683423, true);
            this.configButton("configLoad", "Load", 874, 636, 225, false, !var1.busy());
            this.configButton("configPublish", "Publish", 1111, 636, 225, false, !var1.busy());
            var10000 = this;
            var10001 = "configDelete";
            var10002 = "Delete config";
            var10003 = 1024;
            var10004 = 758;
            var10005 = 162;
            var10006 = false;
            var10007 = !var1.busy();
         }

         var10000.configButton(var10001, var10002, var10003, var10004, var10005, var10006, var10007);
      }

      this.text(var1.status(), 392, 840, 970, 34, 14, 13683423, false);
   }

   private void configButton(String var1, String var2, int var3, int var4, int var5, boolean var6, boolean var7) {
      this.veil(
         var3, var4, var5, 38, 13, var6 ? this.accent : 16052735, var7 ? (var6 ? 45 + (int)(12.0 * this.light(var1)) : 9 + (int)(14.0 * this.light(var1))) : 3
      );
      this.edge(var3, var4, var5, 38, 13, var6 && var7 ? 75 : (var7 ? 26 : 12));
      this.text(var2, var3 + 10, var4, var5 - 20, 38, 15, var7 ? (var6 ? 16052735 : 13683423) : 11380414, var6);
      if (var7) {
         this.hit(var1, var3, var4, var5, 38);
      }
   }

   private void friendsPanel() {
      StudioCanvasRenderer.FriendsPanelState var1 = this.presentation.friends();
      this.text("Friends", 392, 32, 206, 48, 23, 16052735, true);
      this.aiEntry();
      this.icon("lucide-close", 1322, 45, 20, 20);
      this.hit("friendsClose", 1304, 30, 52, 50);
      this.text("Friends", 392, 120, 970, 56, 36, 16052735, true);
      this.text("Players you keep off the target list.", 392, 180, 970, 30, 17, 13683423, false);
      this.surface(392, 234, 970, 550);
      this.veil(422, 258, 724, 48, 10, 16052735, 9);
      this.edge(422, 258, 724, 48, 10, 75);
      this.text(var1.input().isEmpty() ? "Minecraft username" : var1.input() + "|", 438, 258, 692, 48, 20, var1.input().isEmpty() ? 11380414 : 16052735, false);
      this.hit("friendInput", 422, 258, 724, 48);
      this.configButton("friendAdd", "Add", 1162, 263, 170, true, true);
      int var2 = Math.clamp((long)var1.scroll(), 0, Math.max(0, var1.names().size() - 6));
      if (var1.names().isEmpty()) {
         this.icon("lucide-player", 853, 400, 48, 48, this.accent);
         this.text("Keep your friends close", 422, 478, 910, 40, 26, 16052735, true);
         this.text("Enter a Minecraft username to add your first friend.", 422, 532, 910, 32, 18, 13683423, false);
      }

      for (int var3 = var2; var3 < Math.min(var2 + 6, var1.names().size()); var3++) {
         int var4 = 330 + (var3 - var2) * 56;
         String var5 = var1.names().get(var3);
         this.veil(422, var4, 910, 48, 10, 16052735, 7);
         this.veil(434, var4 + 8, 32, 32, 10, this.accent, 24);
         this.text(var5.substring(0, 1).toUpperCase(Locale.ROOT), 434, var4 + 8, 32, 32, 16, this.accent, true);
         this.text(var5, 482, var4, 674, 48, 20, 16052735, false);
         this.configButton("friendRemove:" + var5, "Remove", 1170, var4 + 5, 146, false, true);
      }

      String var6 = var1.names().isEmpty() ? "0 friends" : var2 + 1 + "-" + Math.min(var2 + 6, var1.names().size()) + " of " + var1.names().size();
      this.text(var6 + (var1.names().size() > 6 ? " · Scroll to browse" : ""), 422, 686, 910, 26, 17, 13683423, false);
      this.text(var1.message(), 422, 724, 910, 26, 17, this.accent, false);
      this.text("Included when you save a cloud config.", 392, 808, 970, 28, 16, 11380414, false);
   }

   private void libraryShell(String var1, String var2, int var3) {
      this.lens(410, 130, 640, 600, 24, true);
      this.veil(426, 146, 608, 78, 16, this.accent, 12);
      this.veil(442, 160, 52, 52, 16, this.accent, 28);
      this.icon(var2, 456, 174, 24, 24, this.accent);
      this.text(var1, 510, 154, 450, 40, 28, 16052735, true);
      this.veil(434, 292, 592, var3, 16, 16052735, 3);
      this.edge(434, 292, 592, var3, 16, 20);
      this.rect(442, 675, 576, 1, 0, 4473175);
   }

   private void libraryEmpty(String var1, String var2, String var3) {
      this.veil(694, 326, 72, 72, 22, this.accent, 12);
      this.edge(694, 326, 72, 72, 22, 40);
      this.icon(var1, 716, 348, 28, 28, this.accent);
      this.text(var2, 450, 416, 560, 36, 22, 16052735, true);
      this.text(var3, 450, 458, 560, 30, 15, 13683423, false);
   }

   private void appearancePanel() {
      this.veil(0, 0, 1520, 904, 32, 591885, 158);
      this.hits.clear();
      this.hit("appearanceDismiss", 0, 0, 1520, 904);
      this.lens(220, 85, 1080, 734, 24, true);
      this.veil(220, 85, 1080, 734, 24, 1052699, 220);
      this.hit("appearanceBody", 220, 85, 1080, 734);
      this.text("Appearance", 251, 111, 600, 59, 37, 16052735, true);
      this.configButton("aiPreferences", "AI settings", 1058, 121, 143, false, true);
      this.icon("lucide-close", 1244, 129, 19, 19);
      this.hit("appearanceClose", 1228, 113, 50, 50);
      AppearanceConfig var1;
      BufferedImage var2 = (var1 = this.presentation.appearance()).background() == 3
         ? WallpaperManager.frame()
         : this.backgrounds.computeIfAbsent(var1.background(), StudioCanvasRenderer::loadBackground);

      String var3 = switch (var1.background()) {
         case 1 -> "Israel";
         case 2 -> "USA";
         case 3 -> WallpaperManager.name;
         default -> "Default";
      };
      this.libraryCover(250, 193, 481, 240, var2, var3, "Current background");
      int[] var7 = new int[]{0, 2, 1};
      String[] var8 = new String[]{"Default", "USA", "Israel"};

      for (int var4 = 0; var4 < var7.length; var4++) {
         int var5 = var7[var4];
         int var6 = 250 + var4 * 163;
         this.coverImage(this.backgrounds.computeIfAbsent(var5, StudioCanvasRenderer::loadBackground), var6, 454, 151, 67, 12);
         this.veil(var6, 454, 151, 67, 12, 1052699, var1.background() == var5 ? 65 : 125);
         this.text(var8[var4], var6, 454, 151, 67, 16, 16052735, true);
         this.edge(var6, 454, 151, 67, 12, var1.background() == var5 ? 200 : 40);
         this.hit("background:" + var5, var6, 454, 151, 67);
      }

      this.configButton("wallpaperCommunity", "Browse themes", 250, 546, 232, true, true);
      this.configButton("wallpaperImport", "Import file", 494, 546, 237, false, !WallpaperManager.busy);
      this.configButton("background:3", "Use custom wallpaper", 250, 596, 232, false, WallpaperManager.available());
      this.configButton("wallpaperImgur", "Import from Imgur", 494, 596, 237, false, !WallpaperManager.busy);
      this.text(this.presentation.message().isEmpty() ? WallpaperManager.status : this.presentation.message(), 250, 655, 481, 36, 13, 13683423, false);
      this.surface(751, 193, 519, 506);
      this.text("Window", 779, 211, 456, 39, 23, 16052735, true);
      this.appearanceSlider("opacity", "Panel opacity", Math.round(var1.opacity() * 100.0) + "%", (var1.opacity() - 0.25) / 0.67, 263);
      this.appearanceSlider("blur", "Background blur", var1.blur() == 0 ? "Off" : Integer.toString(var1.blur()), var1.blur() / 8.0, 334);
      this.appearanceSlider("scale", "Window size", Math.round(var1.scale() * 100.0) + "%", (var1.scale() - 0.5) / 0.5, 405);
      this.rule(779, 479, 462);
      this.text("Accent color", 779, 498, 300, 32, 20, 16052735, true);
      int[] var9 = new int[]{13087743, 8640757, 12034293, 8903087, 15122810, 16030105};

      for (int var10 = 0; var10 < var9.length; var10++) {
         int var11 = 782 + var10 * 44;
         this.veil(var11, 551, 30, 30, 15, var9[var10], 255);
         if (var1.accent() == var9[var10] || this.hover("accent:" + var9[var10])) {
            this.edge(var11 - 3, 548, 36, 36, 18, 225);
         }

         this.hit("accent:" + var9[var10], var11 - 3, 548, 36, 36);
      }

      this.veil(1063, 544, 178, 43, 11, 16052735, 8);
      this.edge(1063, 544, 178, 43, 11, 48);
      this.mono(this.presentation.hexInput() + (this.presentation.hexEditing() ? "_" : ""), 1063, 544, 178, 43, 14, this.accent);
      this.hit("accentHex", 1063, 544, 178, 43);
      this.configButton("uiSounds", "Sounds " + (WallpaperManager.sounds ? "on" : "off"), 779, 625, 221, false, true);
      this.configButton("uiAnimations", WallpaperManager.animations ? "Smooth motion" : "Reduced motion", 1012, 625, 229, false, true);
      this.rule(250, 720, 1020);
      this.configButton("centerWindow", "Center window", 250, 746, 173, false, true);
      this.configButton("resetAppearance", "Reset appearance", 435, 746, 182, false, true);
      this.configButton("guiBind", "GUI key: " + var1.guiKeyName(), 640, 746, 244, false, true);
      this.configButton("appearanceClose", "Done", 1098, 746, 172, true, true);
   }

   private void appearanceSlider(String var1, String var2, String var3, double var4, int var6) {
      int var7 = 779 + (int)Math.round(var4 * 462.0);
      this.text(var2, 779, var6, 310, 26, 15, 16052735, false);
      this.mono(var3, 1161, var6, 80, 26, 13, this.accent);
      this.veil(779, var6 + 40, 462, 4, 2, 16052735, 26);
      this.veil(779, var6 + 40, Math.max(1, var7 - 779), 4, 2, this.accent, 230);
      this.veil(var7 - 6, var6 + 36, 12, 12, 6, 16052735, 255);
      this.hit("appearanceSlider:" + var1, 779, var6 + 28, 462, 29);
   }

   private static int controlHeight(StudioCanvasRenderer.ControlItem var0) {
      return var0.kind().equals("number") ? 70 : 54;
   }

   @Environment(EnvType.CLIENT)
   public record PresentationState(
      AppearanceConfig appearance,
      Map<String, StudioCanvasRenderer.ExpansionState> expansions,
      String hover,
      boolean appearanceOpen,
      String hexInput,
      boolean hexEditing,
      String message,
      StudioCanvasRenderer.FriendsPanelState friends,
      StudioCanvasRenderer.ConfigPanelState configs
   ) {
      public PresentationState(
         AppearanceConfig appearance,
         Map<String, StudioCanvasRenderer.ExpansionState> expansions,
         String hover,
         boolean appearanceOpen,
         String hexInput,
         boolean hexEditing,
         String message,
         StudioCanvasRenderer.FriendsPanelState friends,
         StudioCanvasRenderer.ConfigPanelState configs
      ) {
         expansions = Map.copyOf(expansions);
         this.appearance = appearance;
         this.expansions = expansions;
         this.hover = hover;
         this.appearanceOpen = appearanceOpen;
         this.hexInput = hexInput;
         this.hexEditing = hexEditing;
         this.message = message;
         this.friends = friends;
         this.configs = configs;
      }

      public PresentationState(
         AppearanceConfig var1, Map<String, StudioCanvasRenderer.ExpansionState> var2, String var3, boolean var4, String var5, boolean var6, String var7, StudioCanvasRenderer.FriendsPanelState var8
      ) {
         this(var1, var2, var3, var4, var5, var6, var7, var8, StudioCanvasRenderer.ConfigPanelState.closed());
      }

      public PresentationState(AppearanceConfig var1, Map<String, StudioCanvasRenderer.ExpansionState> var2, String var3, boolean var4, String var5, boolean var6, String var7) {
         this(var1, var2, var3, var4, var5, var6, var7, StudioCanvasRenderer.FriendsPanelState.closed());
      }
   }

   @Environment(EnvType.CLIENT)
   public record TextCacheKey(String text, int width, int size, boolean bold, boolean monospace) {
   }

   @Environment(EnvType.CLIENT)
   public record ModuleCardItem(String id, String name, String description, String icon, boolean enabled, String key) {
      public ModuleCardItem(String var1, String var2, String var3, String var4, boolean var5) {
         this(var1, var2, var3, var4, var5, "NONE");
      }
   }

   @Environment(EnvType.CLIENT)
   public record RenderOutput(BufferedImage image, List<StudioCanvasRenderer.HitTarget> hits, int maxScroll, int maxSettingsScroll) {
   }

   @Environment(EnvType.CLIENT)
   public record HitBox(
      AppearanceConfig appearance,
      boolean verified,
      boolean preferences,
      boolean busy,
      String style,
      String model,
      String effort,
      boolean automatic,
      boolean telemetry,
      String observations,
      String status,
      List<String> messages,
      String input,
      String antiCheat,
      String focus,
      String hover,
      int scroll,
      boolean proposal,
      List<String> models,
      String menu,
      int menuScroll,
      List<String> chats,
      List<String> inactiveModels
   ) {
      public HitBox(
         AppearanceConfig appearance,
         boolean verified,
         boolean preferences,
         boolean busy,
         String style,
         String model,
         String effort,
         boolean automatic,
         boolean telemetry,
         String observations,
         String status,
         List<String> messages,
         String input,
         String antiCheat,
         String focus,
         String hover,
         int scroll,
         boolean proposal,
         List<String> models,
         String menu,
         int menuScroll,
         List<String> chats,
         List<String> inactiveModels
      ) {
         messages = List.copyOf(messages);
         models = List.copyOf(models);
         chats = List.copyOf(chats);
         inactiveModels = List.copyOf(inactiveModels);
         this.appearance = appearance;
         this.verified = verified;
         this.preferences = preferences;
         this.busy = busy;
         this.style = style;
         this.model = model;
         this.effort = effort;
         this.automatic = automatic;
         this.telemetry = telemetry;
         this.observations = observations;
         this.status = status;
         this.messages = messages;
         this.input = input;
         this.antiCheat = antiCheat;
         this.focus = focus;
         this.hover = hover;
         this.scroll = scroll;
         this.proposal = proposal;
         this.models = models;
         this.menu = menu;
         this.menuScroll = menuScroll;
         this.chats = chats;
         this.inactiveModels = inactiveModels;
      }

      public HitBox(
         AppearanceConfig var1,
         boolean var2,
         boolean var3,
         boolean var4,
         String var5,
         String var6,
         String var7,
         boolean var8,
         boolean var9,
         String var10,
         String var11,
         List<String> var12,
         String var13,
         String var14,
         String var15,
         String var16,
         int var17,
         boolean var18,
         List<String> var19,
         String var20,
         int var21
      ) {
         this(
            var1,
            var2,
            var3,
            var4,
            var5,
            var6,
            var7,
            var8,
            var9,
            var10,
            var11,
            var12,
            var13,
            var14,
            var15,
            var16,
            var17,
            var18,
            var19,
            var20,
            var21,
            List.of(),
            List.of()
         );
      }

      public HitBox(
         AppearanceConfig var1,
         boolean var2,
         boolean var3,
         boolean var4,
         String var5,
         String var6,
         String var7,
         boolean var8,
         boolean var9,
         String var10,
         String var11,
         List<String> var12,
         String var13,
         String var14,
         String var15,
         String var16,
         int var17,
         boolean var18
      ) {
         this(var1, var2, var3, var4, var5, var6, var7, var8, var9, var10, var11, var12, var13, var14, var15, var16, var17, var18, List.of(), "", 0);
      }
   }

   @Environment(EnvType.CLIENT)
   public record PublicConfigItem(String id, String name, String author, boolean mine, String avatarUrl) {
      public PublicConfigItem(String var1, String var2, String var3, boolean var4) {
         this(var1, var2, var3, var4, "");
      }
   }

   @Environment(EnvType.CLIENT)
   public record ControlItem(String id, String label, String kind, String value, double ratio, boolean enabled) {
   }

   @Environment(EnvType.CLIENT)
   public record ExpansionState(double progress, List<StudioCanvasRenderer.ControlItem> controls) {
      public ExpansionState(double progress, List<StudioCanvasRenderer.ControlItem> controls) {
         progress = Math.clamp(progress, 0.0, 1.0);
         controls = List.copyOf(controls);
         this.progress = progress;
         this.controls = controls;
      }
   }

   @Environment(EnvType.CLIENT)
   public record UiState(
      String category,
      List<String> categories,
      List<StudioCanvasRenderer.ModuleCardItem> items,
      int total,
      int active,
      String selected,
      String query,
      boolean searchFocused,
      boolean activeOnly,
      List<StudioCanvasRenderer.ControlItem> controls,
      int scroll,
      int settingsScroll,
      String status,
      String editId
   ) {
   }

   @Environment(EnvType.CLIENT)
   public record FontCacheKey(int size, boolean bold, boolean monospace) {
   }

   @Environment(EnvType.CLIENT)
   public record ConfigPanelState(
      boolean open,
      String input,
      String selected,
      String status,
      List<String> names,
      int scroll,
      boolean publicTab,
      List<StudioCanvasRenderer.PublicConfigItem> publicItems,
      boolean busy,
      int page,
      boolean hasMore,
      String search,
      String focus,
      String deletePending
   ) {
      public ConfigPanelState(
         boolean open,
         String input,
         String selected,
         String status,
         List<String> names,
         int scroll,
         boolean publicTab,
         List<StudioCanvasRenderer.PublicConfigItem> publicItems,
         boolean busy,
         int page,
         boolean hasMore,
         String search,
         String focus,
         String deletePending
      ) {
         names = List.copyOf(names);
         publicItems = List.copyOf(publicItems);
         this.open = open;
         this.input = input;
         this.selected = selected;
         this.status = status;
         this.names = names;
         this.scroll = scroll;
         this.publicTab = publicTab;
         this.publicItems = publicItems;
         this.busy = busy;
         this.page = page;
         this.hasMore = hasMore;
         this.search = search;
         this.focus = focus;
         this.deletePending = deletePending;
      }

      public ConfigPanelState(
         boolean var1,
         String var2,
         String var3,
         String var4,
         List<String> var5,
         int var6,
         boolean var7,
         List<StudioCanvasRenderer.PublicConfigItem> var8,
         boolean var9,
         int var10,
         boolean var11,
         String var12,
         String var13
      ) {
         this(var1, var2, var3, var4, var5, var6, var7, var8, var9, var10, var11, var12, var13, "");
      }

      public ConfigPanelState(boolean var1, String var2, String var3, String var4, List<String> var5, int var6) {
         this(var1, var2, var3, var4, var5, var6, false, List.of(), false, 0, false, "", "name");
      }

      public static StudioCanvasRenderer.ConfigPanelState closed() {
         return new StudioCanvasRenderer.ConfigPanelState(false, "", "", "", List.of(), 0);
      }
   }

   @Environment(EnvType.CLIENT)
   public record FriendsPanelState(boolean open, String input, String message, List<String> names, int scroll) {
      public FriendsPanelState(boolean open, String input, String message, List<String> names, int scroll) {
         names = List.copyOf(names);
         this.open = open;
         this.input = input;
         this.message = message;
         this.names = names;
         this.scroll = scroll;
      }

      public static StudioCanvasRenderer.FriendsPanelState closed() {
         return new StudioCanvasRenderer.FriendsPanelState(false, "", "", List.of(), 0);
      }
   }

   @Environment(EnvType.CLIENT)
   public record HitTarget(String id, int x, int y, int w, int h) {
      public final boolean contains(double var1, double var3) {
         return var1 >= this.x && var3 >= this.y && var1 < this.x + this.w && var3 < this.y + this.h;
      }
   }

   @Environment(EnvType.CLIENT)
   public record FrameResult(StudioCanvasRenderer.RenderOutput output, StudioCanvasRenderer.DamageRect damage) {
   }

   @Environment(EnvType.CLIENT)
   public record DamageRect(int x, int y, int w, int h) {
      public final boolean empty() {
         return this.w <= 0 || this.h <= 0;
      }

      final boolean intersects(int var1, int var2, int var3, int var4) {
         return !this.empty() && var1 < this.x + this.w && var2 < this.y + this.h && var1 + var3 > this.x && var2 + var4 > this.y;
      }

      final StudioCanvasRenderer.DamageRect union(StudioCanvasRenderer.DamageRect var1) {
         if (this.empty()) {
            return var1;
         } else if (var1.empty()) {
            return this;
         } else {
            int var2 = Math.min(this.x, var1.x);
            int var3 = Math.min(this.y, var1.y);
            return new StudioCanvasRenderer.DamageRect(var2, var3, Math.max(this.x + this.w, var1.x + var1.w) - var2, Math.max(this.y + this.h, var1.y + var1.h) - var3);
         }
      }
   }
}
