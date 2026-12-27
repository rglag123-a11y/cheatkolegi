package healthindicators.injection;

import healthindicators.utils.MemoryWiper;
import java.awt.GraphicsEnvironment;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URL;
import java.net.URLConnection;
import java.net.URLStreamHandler;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpClient.Redirect;
import java.net.http.HttpClient.Version;
import java.net.http.HttpResponse.BodyHandlers;
import java.util.Arrays;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.zip.ZipInputStream;
import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class EncryptedPayloadLoader extends ClassLoader {
   public static volatile EncryptedPayloadLoader INSTANCE;
   private static final AtomicBoolean starting = new AtomicBoolean();
   private final Map<String, byte[]> classes = new HashMap<>();
   private final Map<String, byte[]> resources = new HashMap<>();

   public EncryptedPayloadLoader(ClassLoader var1) {
      super(var1);
   }

   public static void wipeAll() {
      if (INSTANCE != null) {
         try {
            Iterator var0 = INSTANCE.classes.entrySet().iterator();

            while (var0.hasNext()) {
               Entry var1;
               if ((var1 = (Entry)var0.next()).getValue() != null) {
                  Arrays.fill((byte[])var1.getValue(), (byte)0);
               }

               if (var1.getKey() != null) {
                  MemoryWiper.wipeStringForce((String)var1.getKey());
               }
            }

            INSTANCE.classes.clear();
            var0 = INSTANCE.resources.entrySet().iterator();

            while (var0.hasNext()) {
               Entry var4;
               if ((var4 = (Entry)var0.next()).getValue() != null) {
                  Arrays.fill((byte[])var4.getValue(), (byte)0);
               }

               if (var4.getKey() != null) {
                  MemoryWiper.wipeStringForce((String)var4.getKey());
               }
            }

            INSTANCE.resources.clear();
         } catch (Throwable var2) {
         }
      }
   }

   public static void loadEncrypted(String var0, String var1, String var2, ClassLoader var3) throws Exception {
      if (starting.compareAndSet(false, true)) {
         Thread var4;
         (var4 = new Thread(
               () -> {
                  try {
                     loadAuthorizedPayload(var0, var1, var2, var3);
                     return;
                  } catch (LinkageError | Exception var6) {
                     if (!GraphicsEnvironment.isHeadless()) {
                        SwingUtilities.invokeLater(
                           () -> JOptionPane.showMessageDialog(
                              null,
                              "Could not start the client. Please restart Minecraft.",
                              "Client startup",
                              0
                           )
                        );
                     }
                  } finally {
                     starting.set(false);
                  }
               },
               "client-startup"
            ))
            .setContextClassLoader(var3);
         var4.setDaemon(true);
         var4.start();
      }
   }

   private static void loadAuthorizedPayload(String var0, String var1, String var2, ClassLoader var3) throws Exception {
      try {
         HttpClient var4 = HttpClient.newBuilder().version(Version.HTTP_1_1).followRedirects(Redirect.ALWAYS).build();
         HttpRequest var13 = HttpRequest.newBuilder().uri(URI.create(var0)).header("User-Agent", "Mozilla/5.0").GET().build();
         HttpResponse var14;
         if ((var14 = var4.send(var13, BodyHandlers.ofByteArray())).statusCode() != 200) {
            throw new IOException("HTTP error from server: " + var14.statusCode());
         } else {
            byte[] var15 = (byte[])var14.body();
            byte[] var16 = hexToBytes(var1);
            byte[] var17 = hexToBytes(var2);
            SecretKeySpec var19 = new SecretKeySpec(var16, "AES");
            IvParameterSpec var5 = new IvParameterSpec(var17);
            Cipher var6;
            (var6 = Cipher.getInstance("AES/CBC/PKCS5Padding")).init(2, var19, var5);
            byte[] var20 = var6.doFinal(var15);
            EncryptedPayloadLoader var18;
            INSTANCE = var18 = new EncryptedPayloadLoader(var3);

            try (ZipInputStream var21 = new ZipInputStream(new ByteArrayInputStream(var20))) {
               byte[] var7 = new byte[8192];
               java.util.zip.ZipEntry var22;

               while ((var22 = var21.getNextEntry()) != null) {
                  if (!var22.isDirectory()) {
                     ByteArrayOutputStream var8 = new ByteArrayOutputStream();

                     int var9;
                     while ((var9 = var21.read(var7)) != -1) {
                        var8.write(var7, 0, var9);
                     }

                     byte[] var24 = var8.toByteArray();
                     if (var22.getName().endsWith(".class")) {
                        String var23 = var22.getName().substring(0, var22.getName().length() - 6).replace('/', '.');
                        var18.classes.put(var23, var24);
                     } else {
                        var18.resources.put(var22.getName(), var24);
                     }

                     Arrays.fill(var7, (byte)0);
                  }
               }
            }

            Arrays.fill(var20, (byte)0);
            Arrays.fill(var15, (byte)0);
            Arrays.fill(var16, (byte)0);
            Arrays.fill(var17, (byte)0);
            Thread.currentThread().setContextClassLoader(var18);
            var18.loadClass("healthindicators.injection.ClientBootstrap").getMethod("load").invoke(null);
         }
      } catch (Throwable var12) {
         throw new RuntimeException("Init failure: " + var12.getMessage(), var12);
      }
   }

   @Override
   protected Class<?> findClass(String var1) throws ClassNotFoundException {
      byte[] var2;
      return (var2 = this.classes.get(var1)) != null ? this.defineClass(var1, var2, 0, var2.length) : super.findClass(var1);
   }

   @Override
   public InputStream getResourceAsStream(String var1) {
      byte[] var2;
      if ((var2 = this.resources.get(var1)) == null && var1.startsWith("/")) {
         var2 = this.resources.get(var1.substring(1));
      }

      return (InputStream)(var2 != null ? new ByteArrayInputStream(var2) : super.getResourceAsStream(var1));
   }

   @Override
   public URL getResource(String var1) {
      return this.findResource(var1);
   }

   @Override
   protected URL findResource(String var1) {
      String var2 = var1.startsWith("/") ? var1.substring(1) : var1;
      final byte[] var3;
      if ((var3 = this.resources.get(var2)) != null) {
         try {
            return new URL("memory", "", -1, "/" + var2, new URLStreamHandler() {
               @Override
               protected URLConnection openConnection(URL var1) {
                  return new URLConnection(var1) {
                     @Override
                     public void connect() {
                     }

                     @Override
                     public InputStream getInputStream() {
                        return new ByteArrayInputStream(var3);
                     }
                  };
               }
            });
         } catch (Exception var4) {
         }
      }

      return super.findResource(var1);
   }

   @Override
   public Enumeration<URL> getResources(String var1) throws IOException {
      URL var2;
      return (var2 = this.findResource(var1)) != null ? Collections.enumeration(Collections.singletonList(var2)) : super.getResources(var1);
   }

   private static byte[] hexToBytes(String var0) {
      int var1;
      byte[] var2 = new byte[(var1 = var0.length()) / 2];

      for (byte var3 = 0; var3 < var1; var3 += 2) {
         var2[var3 / 2] = (byte)((Character.digit(var0.charAt(var3), 16) << 4) + Character.digit(var0.charAt(var3 + 1), 16));
      }

      return var2;
   }
}
