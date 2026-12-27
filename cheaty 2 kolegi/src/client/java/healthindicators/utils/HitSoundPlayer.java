package healthindicators.utils;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.ThreadPoolExecutor.DiscardPolicy;
import java.util.concurrent.atomic.AtomicLong;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.UnsupportedAudioFileException;
import javax.sound.sampled.FloatControl.Type;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class HitSoundPlayer {
   private static final Map<String, String> FILES = Map.of(
      "Sword", "sword.wav", "Sound", "sound.wav", "Bubble", "bubble.wav", "Metallic", "metallic.wav", "Bell", "bell.wav", "Hit4", "hit4.wav"
   );
   private final AtomicLong generation = new AtomicLong();
   private final Map<String, ArrayList<Clip>> voices = new HashMap<>();
   private ThreadPoolExecutor worker;

   private synchronized ThreadPoolExecutor worker() {
      if (this.worker == null) {
         this.worker = new ThreadPoolExecutor(1, 1, 10L, TimeUnit.SECONDS, new ArrayBlockingQueue<>(16), var0 -> {
            Thread var1;
            (var1 = new Thread(var0, "hit-audio")).setDaemon(true);
            return var1;
         }, new DiscardPolicy());
         this.worker.allowCoreThreadTimeOut(true);
      }

      return this.worker;
   }

   public final void play(String var1, float var2) {
      String soundFile;
      if ((soundFile = FILES.get(var1)) != null && !(var2 <= 0.0F)) {
         long var3 = System.nanoTime();
         long var5 = this.generation.get();
         this.worker().execute(() -> {
            if (var5 == this.generation.get() && System.nanoTime() - var3 <= 300000000L) {
               try {
                  ArrayList var10 = this.voices.computeIfAbsent(soundFile, var0 -> new ArrayList<>(3));
                  Clip var4 = null;
                  Iterator var7x = var10.iterator();

                  while (var7x.hasNext()) {
                     Clip var8;
                     if (!(var8 = (Clip)var7x.next()).isRunning()) {
                        var4 = var8;
                        break;
                     }
                  }

                  if (var4 == null && var10.size() < 3) {
                     var4 = load(soundFile);
                     var10.add(var4);
                  }

                  if (var4 == null) {
                     var4 = (Clip)var10.getFirst();
                  }

                  if (var5 == this.generation.get()) {
                     var4.stop();
                     var4.setFramePosition(0);
                     if (var4.isControlSupported(Type.MASTER_GAIN)) {
                        FloatControl var11 = (FloatControl)var4.getControl(Type.MASTER_GAIN);
                        float var12 = (float)(20.0 * Math.log10(Math.clamp(var2, 1.0E-4F, 1.0F)));
                        var11.setValue(Math.clamp(var12, var11.getMinimum(), var11.getMaximum()));
                     }

                     var4.start();
                  }
               } catch (UnsupportedAudioFileException | LineUnavailableException | IllegalArgumentException | IOException var9) {
               }
            }
         });
      }
   }

   private static Clip load(String var0) throws IOException, UnsupportedAudioFileException, LineUnavailableException {
      InputStream var1;
      if ((var1 = HitSoundPlayer.class.getResourceAsStream("/assets/healthindicators/moon/sounds/" + var0)) == null) {
         throw new IOException("Missing hit sound: " + var0);
      } else {
         Clip var3;
         try (
            BufferedInputStream var9 = new BufferedInputStream(var1);
            AudioInputStream var10 = AudioSystem.getAudioInputStream(var9);
         ) {
            Clip var2 = AudioSystem.getClip();

            try {
               var2.open(var10);
               var3 = var2;
            } catch (LineUnavailableException | RuntimeException | IOException var6) {
               var2.close();
               throw var6;
            }
         }

         return var3;
      }
   }

   public final synchronized void clear() {
      this.generation.incrementAndGet();
      if (this.worker != null) {
         this.worker.getQueue().clear();
         this.worker.execute(() -> {
            Iterator var1 = this.voices.values().iterator();

            while (var1.hasNext()) {
               Iterator var2 = ((ArrayList)var1.next()).iterator();

               while (var2.hasNext()) {
                  Clip var3;
                  (var3 = (Clip)var2.next()).stop();
                  var3.close();
               }
            }

            this.voices.clear();
         });
      }
   }
}
