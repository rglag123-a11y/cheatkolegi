package healthindicators.utils;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import java.util.function.ToDoubleFunction;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

@Environment(EnvType.CLIENT)
public final class WorldLyricsRenderer {
   private final Random random;
   private final List<WorldLyricsRenderer.WorldCaption> captions = new ArrayList<>();
   private List<LyricSplitter.LyricSegment> rows = List.of();
   private List<LyricSplitter.LyricSegment> upcoming = List.of();
   private Object world;
   private Object player;
   private Vec3d spawnEye;
   private String trackId = "";
   private String lastKey = "";
   private long lastPosition = -1L;
   private long lastNanos;

   public WorldLyricsRenderer() {
      this(new Random());
   }

   public WorldLyricsRenderer(Random var1) {
      this.random = var1;
   }

   public final List<WorldLyricsRenderer.WorldCaption> captions() {
      return List.copyOf(this.captions);
   }

   public final void clear() {
      this.captions.clear();
      this.rows = this.upcoming = List.of();
      this.world = this.player = null;
      this.spawnEye = null;
      this.trackId = this.lastKey = "";
      this.lastPosition = -1L;
      this.lastNanos = 0L;
   }

   public final void update(
      SpotifyLyricsService.MediaSnapshot var1,
      Object var2,
      Object var3,
      Vec3d var4,
      Quaternionf var5,
      double var6,
      double var8,
      double var10,
      long var12,
      long var14,
      ToDoubleFunction<String> var16
   ) {
      SpotifyLyricsService.TrackMetadata var17;
      String var18 = (var17 = var1.track()) == null ? "" : var17.key();
      if (this.world != var2
         || this.player != var3
         || !this.trackId.equals(var18)
         || this.spawnEye != null && this.spawnEye.squaredDistanceTo(var4) > Math.pow(Math.max(96.0, var6 * 4.0), 2.0)) {
         this.clear();
      }

      this.world = var2;
      this.player = var3;
      this.trackId = var18;
      if (var17 != null && !var1.lines().isEmpty()) {
         long var19 = var17.position(var14) + var12;
         long var21 = this.lastNanos == 0L ? 0L : Math.max(0L, (var14 - this.lastNanos) / 1000000L);
         if (this.lastPosition >= 0L && (var19 < this.lastPosition - 250L || Math.abs(var19 - this.lastPosition - (var17.playing() ? var21 : 0L)) > 2500L)) {
            this.captions.clear();
            this.lastKey = "";
         }

         int var36;
         String lineStr = (var36 = SpotifyLyricsService.lineIndex(var1.lines(), var19 + 180L)) < 0 ? "" : var1.lines().get(var36).text().trim();
         this.rows = LyricSplitter.split(lineStr);
         this.upcoming = var36 + 1 < var1.lines().size() ? LyricSplitter.split(var1.lines().get(var36 + 1).text()) : List.of();
         if (!this.rows.isEmpty()) {
            long var23 = var1.lines().get(var36).timeMs();
            long var25 = var36 + 1 < var1.lines().size() ? var1.lines().get(var36 + 1).timeMs() : var17.durationMs() + var12;
            long var27 = Math.max(1L, var25 - var23);
            float var33 = LyricSplitter.fill(var23, var25, var19 + 180L);
            int var39 = this.rows.getLast().to();
            int var44 = 0;

            while (var44 + 1 < this.rows.size() && var33 * var39 >= this.rows.get(var44).to()) {
               var44++;
            }

            LyricSplitter.LyricSegment var34 = this.rows.get(var44);
            String keyStr;
            if (!(keyStr = var18 + ":" + var36 + ":" + var44 + ":" + var34.text()).equals(this.lastKey)) {
               long var29 = var23 + var27 * var34.from() / var39;
               long var31 = var23 + var27 * var34.to() / var39;
               float var40 = (float)(var6 * 0.5 / 12.0 * var10);
               this.expire(var19, var14);
               Vec3d var43 = this.spawnAnchor(var4, var5, var6, var8, var34.text(), var40, var16);
               this.captions.add(new WorldLyricsRenderer.WorldCaption(keyStr, var34.text(), var43, var29, Math.max(var29 + 1L, var31), var14, var40, new Quaternionf(var5), 0L));
               int var35 = 0;

               for (int var41 = this.captions.size() - 1; var41 >= 0; var41--) {
                  WorldLyricsRenderer.WorldCaption var42;
                  if ((var42 = this.captions.get(var41)).retiredAt() == 0L) {
                     if (++var35 > 3) {
                        this.captions
                           .set(
                              var41,
                              new WorldLyricsRenderer.WorldCaption(
                                 var42.key(),
                                 var42.text(),
                                 var42.anchor(),
                                 var42.from(),
                                 var42.to(),
                                 var42.born(),
                                 var42.worldSize(),
                                 var42.orientation(),
                                 var14
                              )
                           );
                     }
                  }
               }

               while (this.captions.size() > 8) {
                  this.captions.removeFirst();
               }

               this.lastKey = keyStr;
               this.spawnEye = var4;
            }
         }

         this.expire(var19, var14);
         this.lastPosition = var19;
         this.lastNanos = var14;
      } else {
         this.captions.clear();
         this.rows = this.upcoming = List.of();
         this.lastKey = "";
         this.lastPosition = -1L;
         this.lastNanos = 0L;
      }
   }

   private void expire(long var1, long var3) {
      this.captions.removeIf(var4 -> var1 > var4.to() + 1800L || var4.retiredAt() != 0L && var3 - var4.retiredAt() >= 280000000L);
   }

   public final void prefetch(LyricGlyphAtlas var1) {
      this.rows.stream().limit(3L).forEach(var1x -> var1.prefetch(var1x.text()));
      this.upcoming.stream().limit(2L).forEach(var1x -> var1.prefetch(var1x.text()));
   }

   private Vec3d spawnAnchor(Vec3d var1, Quaternionf var2, double var3, double var5, String var7, float var8, ToDoubleFunction<String> var9) {
      Vec3d var10 = var1;

      for (int var11 = 0; var11 < 40; var11++) {
         float var12 = (float)(var3 * this.random.nextDouble(0.9, 1.1));
         Vector3f var13 = new Vector3f(
               (float)(this.random.nextDouble(-0.38, 0.38) * var12), (float)(this.random.nextDouble(0.12, 0.44) * var12 + var5 - 4.0), -var12
            )
            .rotate(var2);
         var10 = var1.add(var13.x, var13.y, var13.z);
         if (this.separated(var1, var2, var7, var10, var8, var9)) {
            return var10;
         }
      }

      Vector3f var14 = new Vector3f(0.0F, (float)(-var3 * 0.13), 0.0F).rotate(var2);
      return this.captions.isEmpty() ? var10 : this.captions.getLast().anchor().add(var14.x, var14.y, var14.z);
   }

   private boolean separated(Vec3d var1, Quaternionf var2, String var3, Vec3d var4, float var5, ToDoubleFunction<String> var6) {
      var2 = new Quaternionf(var2).conjugate();
      Vector3f var19 = local(var4, var1, var2);
      Iterator var7 = this.captions.iterator();

      while (var7.hasNext()) {
         WorldLyricsRenderer.WorldCaption var8;
         Vector3f var9;
         if (!((var9 = local((var8 = (WorldLyricsRenderer.WorldCaption)var7.next()).anchor(), var1, var2)).z >= -0.25F)) {
            double var10 = var6.applyAsDouble(var3) * var5 / 28.0 / -var19.z;
            double var12 = var5 * 0.65 / -var19.z;
            double var14 = var6.applyAsDouble(var8.text()) * var8.worldSize() / 28.0 / -var9.z;
            double var16 = var8.worldSize() * 0.65 / -var9.z;
            if (Math.abs(var19.x / -var19.z - var9.x / -var9.z) < var10 + var14 + 0.05
               && Math.abs(var19.y / -var19.z - var9.y / -var9.z) < var12 + var16 + 0.05) {
               return false;
            }
         }
      }

      return true;
   }

   private static Vector3f local(Vec3d var0, Vec3d var1, Quaternionf var2) {
      var0 = var0.subtract(var1);
      return new Vector3f((float)var0.x, (float)var0.y, (float)var0.z).rotate(var2);
   }

   public static float opacity(WorldLyricsRenderer.WorldCaption var0, long var1, long var3) {
      float var5 = LyricSplitter.easeOut((float)(var3 - var0.born()) / 2.5E8F);
      float var7 = 1.0F - LyricSplitter.easeOut((float)(var1 - (var0.to() + 1800L - 280L)) / 280.0F);
      float var6 = var0.retiredAt() == 0L ? 1.0F : 1.0F - LyricSplitter.easeOut((float)(var3 - var0.retiredAt()) / 2.8E8F);
      return var5 * var7 * var6;
   }

   public static float bloom(String var0, boolean var1, long var2, long var4) {
      switch (var0) {
         case "Neon":
            return 1.0F;
         case "Breath":
            if (var1) {
               return 0.65F;
            }

            return (float)(0.65 + 0.3 * Math.sin(var2 * 0.0015));
         case "Matte":
            return 0.0F;
         case "Pulse":
            if (var1) {
               return 0.8F;
            }

            return (float)(0.72 + 0.27 * Math.cos((var2 - var4) * 0.004));
         default:
            return 0.52F;
      }
   }

   @Environment(EnvType.CLIENT)
   public record WorldCaption(String key, String text, Vec3d anchor, long from, long to, long born, float worldSize, Quaternionf orientation, long retiredAt) {
      public final Matrix4f transform(Vec3d var1) {
         var1 = this.anchor.subtract(var1);
         float var2 = this.worldSize / 14.0F;
         return new Matrix4f().translation((float)var1.x, (float)var1.y, (float)var1.z).rotate(this.orientation).scale(var2, -var2, var2);
      }
   }
}
