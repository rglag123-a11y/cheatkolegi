package healthindicators.utils;

import com.google.gson.JsonObject;
import healthindicators.main.ModClient;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpClient.Redirect;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.metadata.IIOMetadataNode;
import javax.imageio.stream.MemoryCacheImageInputStream;
import javax.swing.JFileChooser;
import javax.swing.SwingUtilities;
import javax.swing.filechooser.FileNameExtensionFilter;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import org.w3c.dom.NodeList;

@Environment(EnvType.CLIENT)
public final class WallpaperManager {
   private static final ExecutorService IO = Executors.newSingleThreadExecutor(var0 -> {
      Thread var1;
      (var1 = new Thread(var0, "wallpaper-library")).setDaemon(true);
      return var1;
   });
   private static volatile List<BufferedImage> frames = List.of();
   private static volatile int[] durations = new int[0];
   private static volatile byte[] encoded = new byte[0];
   private static volatile long started;
   private static volatile long revision;
   private static long restoreGeneration;
   private static String configData = "";
   public static volatile String name = "No custom wallpaper";
   public static volatile String status = "PNG, JPG or GIF, up to 8 MB";
   public static volatile boolean busy;
   public static volatile boolean sounds = true;
   public static volatile boolean animations = true;

   private WallpaperManager() {
   }

   public static void open(Path var0) {
   }

   public static void toggleSounds() {
      sounds = !sounds;
   }

   public static void toggleAnimations() {
      animations = !animations;
      revision++;
   }

   public static void choose() {
      if (!busy) {
         if (GraphicsEnvironment.isHeadless()) {
            status = "File picker unavailable in this JVM: use From Imgur";
         } else {
            SwingUtilities.invokeLater(() -> {
               JFileChooser var0;
               (var0 = new JFileChooser()).setDialogTitle("Import wallpaper — PNG, JPG or animated GIF");
               var0.setFileFilter(new FileNameExtensionFilter("Wallpapers (PNG, JPG, GIF)", "png", "jpg", "jpeg", "gif"));
               if (var0.showOpenDialog(null) == 0) {
                  Path var1 = var0.getSelectedFile().toPath();
                  busy = true;
                  status = "Reading wallpaper...";
                  IO.execute(() -> {
                     try {
                        if (Files.size(var1) > 8388608L) {
                           throw new IOException("Maximum file size is 8 MB");
                        }

                        installNow(Files.readAllBytes(var1), var1.getFileName().toString());
                     } catch (Exception var3) {
                        status = "Import failed: use PNG/JPG/GIF within the size limits";
                        return;
                     } finally {
                        busy = false;
                     }
                  });
               }
            });
         }
      }
   }

   public static void install(byte[] var0, String var1) {
      if (!busy) {
         busy = true;
         status = "Installing wallpaper...";
         IO.execute(() -> {
            try {
               installNow(var0, var1);
               return;
            } catch (Exception var4) {
               status = "Invalid wallpaper: image could not be decoded";
            } finally {
               busy = false;
            }
         });
      }
   }

   private static void installNow(byte[] var0, String var1) throws Exception {
      load(var0, var1);
   }

   public static synchronized void load(byte[] var0, String var1) throws IOException {
      ArrayList var2 = new ArrayList();
      ArrayList<Integer> var3 = new ArrayList<>();
      decode(var0, var2, var3, false);
      restoreGeneration++;
      configData = Base64.getEncoder().encodeToString(var0);
      encoded = (byte[])var0.clone();
      durations = var3.stream().mapToInt(Integer::intValue).toArray();
      frames = List.copyOf(var2);
      if ((name = var1.replaceAll("[\\p{Cntrl}]", "")).length() > 64) {
         name = name.substring(0, 64);
      }

      started = System.currentTimeMillis();
      revision++;
      status = "Wallpaper ready (" + frames.size() + (frames.size() == 1 ? " frame)" : " frames)");
   }

   public static synchronized JsonObject configWallpaper() {
      if (encoded.length == 0) {
         return null;
      } else {
         JsonObject var0;
         (var0 = new JsonObject()).addProperty("name", name);
         var0.addProperty("data", configData);
         return var0;
      }
   }

   public static synchronized void restoreConfigWallpaper(JsonObject var0) {
      if (var0 == null) {
         restoreGeneration++;
      } else if (var0.has("data")
         && var0.get("data").isJsonPrimitive()
         && var0.getAsJsonPrimitive("data").isString()
         && var0.has("name")
         && var0.get("name").isJsonPrimitive()
         && var0.getAsJsonPrimitive("name").isString()) {
         String var1 = var0.get("data").getAsString();
         String var6 = var0.get("name").getAsString();
         if (var1.isEmpty() || var1.length() > 11184812 || var6.length() > 64) {
            throw new IllegalArgumentException("Config wallpaper size");
         } else if (var1.equals(configData)) {
            restoreGeneration++;
         } else {
            long var2 = ++restoreGeneration;
            long var4 = CloudConfigManager.accountVersion();
            status = "Loading config wallpaper...";
            IO.execute(() -> {
               try {
                  byte[] var6x = Base64.getDecoder().decode(var1);
                  ArrayList var11 = new ArrayList();
                  ArrayList<Integer> var8 = new ArrayList<>();
                  decode(var6x, var11, var8, false);
                  MinecraftClient.getInstance().execute(() -> {
                     synchronized (WallpaperManager.class) {
                        if (var2 == restoreGeneration && var4 == CloudConfigManager.accountVersion() && !ModClient.terminated) {
                           configData = var1;
                           encoded = var6x;
                           durations = var8.stream().mapToInt(Integer::intValue).toArray();
                           frames = List.copyOf(var11);
                           name = var6.replaceAll("[\\p{Cntrl}]", "");
                           started = System.currentTimeMillis();
                           revision++;
                           status = "Wallpaper ready (" + frames.size() + " frames)";
                        }
                     }
                  });
               } catch (Exception var10) {
                  synchronized (WallpaperManager.class) {
                     if (var2 == restoreGeneration) {
                        status = "Config wallpaper could not be decoded.";
                     }
                  }
               }
            });
         }
      } else {
         throw new IllegalArgumentException("Invalid config wallpaper");
      }
   }

   public static CompletableFuture<BufferedImage> preview(String var0) {
      return CompletableFuture.supplyAsync(() -> {
         if (var0.length() > 11184812) {
            throw new IllegalArgumentException("Image size");
         } else {
            ArrayList var1 = new ArrayList(1);

            try {
               decode(Base64.getDecoder().decode(var0), var1, new ArrayList<>(1), true);
            } catch (IOException var2) {
               throw new UncheckedIOException(var2);
            }

            return (BufferedImage)var1.getFirst();
         }
      }, IO);
   }

   private static void decode(byte[] var0, List<BufferedImage> var1, List<Integer> var2, boolean var3) throws IOException {
      if (var0.length != 0 && var0.length <= 8388608) {
         try (MemoryCacheImageInputStream var31 = new MemoryCacheImageInputStream(new ByteArrayInputStream(var0))) {
            Iterator var4;
            if (!(var4 = ImageIO.getImageReaders(var31)).hasNext()) {
               throw new IOException("Image format");
            } else {
               ImageReader var5 = (ImageReader)var4.next();

               try {
                  String var32 = var5.getFormatName().toLowerCase(Locale.ROOT);
                  if (!List.of("png", "jpeg", "jpg", "gif").contains(var32)) {
                     throw new IOException("Image format");
                  } else {
                     var5.setInput(var31, false, false);
                     int var6;
                     if ((var6 = var5.getNumImages(true)) > 0 && var6 <= 90) {
                        int var7 = var5.getWidth(0);
                        int var8 = var5.getHeight(0);
                        NodeList var10;
                        if (var32.equals("gif")
                           && (var10 = ((IIOMetadataNode)var5.getStreamMetadata().getAsTree("javax_imageio_gif_stream_1.0"))
                                    .getElementsByTagName("LogicalScreenDescriptor"))
                                 .getLength()
                              > 0) {
                           IIOMetadataNode var11;
                           var7 = Integer.parseInt((var11 = (IIOMetadataNode)var10.item(0)).getAttribute("logicalScreenWidth"));
                           var8 = Integer.parseInt(var11.getAttribute("logicalScreenHeight"));
                        }

                        if (var7 > 0 && var8 > 0 && var7 <= 4096 && var8 <= 4096 && (long)var7 * var8 <= 16000000L && var6 * 760L * 452L <= 32000000L) {
                           BufferedImage var9 = new BufferedImage(var7, var8, 2);

                           for (int var33 = 0; var33 < (var3 ? 1 : var6); var33++) {
                              int var34 = 0;
                              int var12 = 0;
                              int var13 = 100;
                              String var14 = "none";
                              if (var5.getWidth(var33) > 4096 || var5.getHeight(var33) > 4096 || (long)var5.getWidth(var33) * var5.getHeight(var33) > 16000000L
                                 )
                               {
                                 throw new IOException("Frame dimensions");
                              }

                              if (var32.equals("gif")) {
                                 IIOMetadataNode var15;
                                 IIOMetadataNode var16;
                                 if ((
                                       var16 = (IIOMetadataNode)(var15 = (IIOMetadataNode)var5.getImageMetadata(var33).getAsTree("javax_imageio_gif_image_1.0"))
                                          .getElementsByTagName("GraphicControlExtension")
                                          .item(0)
                                    )
                                    != null) {
                                    var13 = Math.max(70, Math.min(10000, Integer.parseInt(var16.getAttribute("delayTime")) * 10));
                                    var14 = var16.getAttribute("disposalMethod");
                                 }

                                 IIOMetadataNode var17;
                                 var34 = Integer.parseInt(
                                    (var17 = (IIOMetadataNode)var15.getElementsByTagName("ImageDescriptor").item(0)).getAttribute("imageLeftPosition")
                                 );
                                 var12 = Integer.parseInt(var17.getAttribute("imageTopPosition"));
                              }

                              BufferedImage var35 = null;
                              if (var14.equals("restoreToPrevious")) {
                                 Graphics2D var36;
                                 (var36 = (var35 = new BufferedImage(var7, var8, 2)).createGraphics()).drawImage(var9, 0, 0, null);
                                 var36.dispose();
                              }

                              BufferedImage var37 = var5.read(var33);
                              Graphics2D var38;
                              (var38 = var9.createGraphics()).drawImage(var37, var34, var12, null);
                              var38.dispose();
                              BufferedImage var18;
                              (var38 = (var18 = new BufferedImage(760, 452, 1)).createGraphics()).setColor(new Color(1053986));
                              var38.fillRect(0, 0, 760, 452);
                              var38.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                              double var21 = Math.max(760.0 / var7, 452.0 / var8);
                              int var19 = (int)Math.ceil(var7 * var21);
                              int var20 = (int)Math.ceil(var8 * var21);
                              var38.drawImage(var9, (760 - var19) / 2, (452 - var20) / 2, var19, var20, null);
                              var38.dispose();
                              var1.add(var18);
                              var2.add(var13);
                              if (var14.equals("restoreToBackgroundColor")) {
                                 (var38 = var9.createGraphics()).setComposite(AlphaComposite.Clear);
                                 var38.fillRect(var34, var12, var37.getWidth(), var37.getHeight());
                                 var38.dispose();
                              } else if (var35 != null) {
                                 var9 = var35;
                              }
                           }
                        } else {
                           throw new IOException("Image dimensions");
                        }
                     } else {
                        throw new IOException("Maximum 90 frames");
                     }
                  }
               } finally {
                  var5.dispose();
               }
            }
         } catch (RuntimeException var30) {
            throw new IOException("Invalid image", var30);
         }
      } else {
         throw new IOException("Image size");
      }
   }

   public static boolean available() {
      return !frames.isEmpty();
   }

   public static URI imgurUri(String var0) {
      if (var0 != null && var0.length() <= 1024) {
         URI var4;
         try {
            var4 = URI.create(var0.strip());
         } catch (RuntimeException var3) {
            throw new IllegalArgumentException("Invalid Imgur link");
         }

         String var1 = var4.getHost();
         String var2 = var4.getPath();
         if ("https".equalsIgnoreCase(var4.getScheme())
            && var4.getUserInfo() == null
            && var4.getPort() == -1
            && var1 != null
            && List.of("imgur.com", "www.imgur.com", "i.imgur.com").contains(var1.toLowerCase(Locale.ROOT))) {
            if (var2.matches("/[A-Za-z0-9]{5,16}/?")) {
               var2 = var2.replaceAll("/$", "") + ".png";
            } else if (!var2.matches("/[A-Za-z0-9]{5,16}\\.(?i:png|jpe?g|gif|gifv)")) {
               throw new IllegalArgumentException("Open one image on Imgur and copy its link.");
            }

            if (var2.toLowerCase(Locale.ROOT).endsWith(".gifv")) {
               var2 = var2.substring(0, var2.length() - 1);
            }

            return URI.create("https://i.imgur.com" + var2);
         } else {
            throw new IllegalArgumentException("Paste an Imgur image link.");
         }
      } else {
         throw new IllegalArgumentException("Paste a direct Imgur image link");
      }
   }

   public static void importImgur(String var0) {
      if (!busy) {
         URI var2;
         try {
            var2 = imgurUri(var0);
         } catch (IllegalArgumentException var1) {
            status = var1.getMessage();
            return;
         }

         busy = true;
         status = "Downloading from Imgur...";
         IO.execute(
            () -> {
               try {
                  HttpClient var1x = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10L)).followRedirects(Redirect.NEVER).build();
                  HttpRequest var2x = HttpRequest.newBuilder(var2)
                     .timeout(Duration.ofSeconds(30L))
                     .header("Accept", "image/png,image/jpeg,image/gif")
                     .header("User-Agent", "rwd-wallpaper/1.0")
                     .GET()
                     .build();

                  HttpResponse<InputStream> var11;
                  byte[] var12;
                  try (InputStream var13 = (var11 = var1x.send(var2x, BodyHandlers.ofInputStream())).body()) {
                     if (var11.statusCode() == 429) {
                        throw new IOException("Imgur rate limit. Try again later or import the file.");
                     }

                     if (var11.statusCode() != 200) {
                        throw new IOException("Imgur returned HTTP " + var11.statusCode() + ". Use a direct image link.");
                     }

                     if (var11.headers().firstValueAsLong("Content-Length").orElse(0L) > 8388608L) {
                        throw new IOException("Imgur image exceeds 8 MB");
                     }

                     if (!var11.headers().firstValue("Content-Type").orElse("").toLowerCase(Locale.ROOT).startsWith("image/")) {
                        throw new IOException("This link is a page or video. Copy the image address.");
                     }

                     if ((var12 = var13.readNBytes(8388609)).length > 8388608) {
                        throw new IOException("Imgur image exceeds 8 MB");
                     }
                  }

                  installNow(var12, "Imgur " + var2.getPath().substring(1));
                  return;
               } catch (Exception var9) {
                  status = var9 instanceof IOException && var9.getMessage() != null
                     ? var9.getMessage()
                     : "Could not import Imgur image. Try a direct PNG/JPG/GIF link.";
               } finally {
                  busy = false;
               }
            }
         );
      }
   }

   public static byte[] bytes() {
      return (byte[])encoded.clone();
   }

   public static int frameIndex(long var0) {
      int[] var2 = durations;
      if (animations && var2.length >= 2) {
         long var3 = 0L;

         for (int var8 : var2) {
            var3 += var8;
         }

         long var9 = Math.floorMod(var0 - started, var3);

         for (int var10 = 0; var10 < var2.length; var10++) {
            if (var9 < var2[var10]) {
               return var10;
            }

            var9 -= var2[var10];
         }

         return 0;
      } else {
         return 0;
      }
   }

   public static long stamp() {
      return (revision << 7) + frameIndex(System.currentTimeMillis());
   }

   public static BufferedImage frame() {
      List var0 = frames;
      return frames.isEmpty() ? null : (BufferedImage)var0.get(Math.min(frameIndex(System.currentTimeMillis()), var0.size() - 1));
   }
}
