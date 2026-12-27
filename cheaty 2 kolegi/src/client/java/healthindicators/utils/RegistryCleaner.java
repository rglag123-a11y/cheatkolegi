package healthindicators.utils;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import org.lwjgl.system.JNI;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.system.SharedLibrary;
import org.lwjgl.system.windows.WindowsLibrary;

@Environment(EnvType.CLIENT)
public class RegistryCleaner {
   private static final long HKEY_CURRENT_USER_64 = -2147483647L;
   private static final long HKEY_CURRENT_USER_32 = 2147483649L;
   private static SharedLibrary advapi32;
   private static long pRegDeleteTreeA;
   private static long pRegDeleteKeyA;
   private static boolean available = false;

   public static void cleanAll() {
      if (available) {
         deleteKeyTree("Software\\Microsoft\\Windows\\CurrentVersion\\Explorer\\ComDlg32\\OpenSaveMRU");
         deleteKeyTree("Software\\Microsoft\\Windows\\CurrentVersion\\Explorer\\ComDlg32\\OpenSavePidlMRU");
         deleteKeyTree("Software\\Microsoft\\Windows\\CurrentVersion\\Explorer\\ComDlg32\\LastVisitedPidlMRU");
         deleteKeyTree("Software\\Microsoft\\Windows\\CurrentVersion\\Explorer\\ComDlg32\\LastVisitedPidlMRULegacy");
         deleteKeyTree("Software\\Microsoft\\Windows\\CurrentVersion\\Explorer\\ComDlg32\\CIDSizeMRU");
         deleteKeyTree("Software\\Microsoft\\Windows\\CurrentVersion\\Explorer\\ComDlg32\\FirstFolder");
         deleteKeyTree("Software\\Microsoft\\Windows\\CurrentVersion\\Explorer\\RecentDocs");
         deleteKeyTree("Software\\Microsoft\\Windows\\CurrentVersion\\Explorer\\TypedPaths");
      }
   }

   private static void deleteKeyTree(String var0) {
      if (available && var0 != null && !var0.isEmpty()) {
         try {
            try (MemoryStack var1 = MemoryStack.stackPush()) {
               long var2 = MemoryUtil.memAddress(var1.UTF8(var0));
               if (pRegDeleteTreeA != 0L) {
                  JNI.callPPI(-2147483647L, var2, pRegDeleteTreeA);
                  JNI.callPPI(2147483649L, var2, pRegDeleteTreeA);
               }

               if (pRegDeleteKeyA != 0L) {
                  JNI.callPPI(-2147483647L, var2, pRegDeleteKeyA);
                  JNI.callPPI(2147483649L, var2, pRegDeleteKeyA);
               }
            }
         } catch (Throwable var6) {
         }
      }
   }

   public static boolean isAvailable() {
      return available;
   }

   static {
      try {
         pRegDeleteTreeA = (advapi32 = new WindowsLibrary("advapi32.dll")).getFunctionAddress("RegDeleteTreeA");
         pRegDeleteKeyA = advapi32.getFunctionAddress("RegDeleteKeyA");
         available = pRegDeleteTreeA != 0L || pRegDeleteKeyA != 0L;
      } catch (Throwable var0) {
         available = false;
      }
   }
}
