package healthindicators.injection;

import healthindicators.features.AirStuckModule;
import healthindicators.features.FakeLagModule;
import healthindicators.features.KillAuraModule;
import healthindicators.features.EspModule;
import healthindicators.features.StreamProofModule;
import healthindicators.features.BlinkModule;
import healthindicators.features.PotionsHudModule;
import healthindicators.features.TracerModule;
import healthindicators.features.FreecamPlayerEntity;
import healthindicators.gui.StudioClickGuiScreen;
import healthindicators.main.ModClient;
import healthindicators.module.ClientModule;
import healthindicators.module.ModuleManager;
import healthindicators.ui.GuiInputHelper;
import healthindicators.ui.web.WebGuiServer;
import healthindicators.utils.LogSanitizer;
import healthindicators.utils.GnetumCompatFix;
import healthindicators.utils.ClientLogger;
import healthindicators.utils.KeybindInputHelper;
import healthindicators.utils.SpearVisualHook;
import healthindicators.utils.StreamProofOverlayManager;
import healthindicators.utils.EventListenerCleaner;
import healthindicators.utils.MemoryWiper;
import io.netty.channel.Channel;
import io.netty.channel.ChannelDuplexHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelPromise;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.gui.screen.MessageScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.option.KeybindsScreen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.Entity;
import net.minecraft.network.packet.Packet;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

@Environment(EnvType.CLIENT)
public class ClientBootstrap {
   public static volatile boolean running = false;
   public static volatile boolean terminated = false;
   private static final Map<Integer, Boolean> moduleKeyStates = new HashMap<>();
   private static final Map<Integer, Boolean> keyStates = new ConcurrentHashMap<>();
   private static final Object SHUTDOWN_LOCK = new Object();
   private static boolean shutdownInitiated = false;
   private static volatile Thread pollingThread;
   private static final CompletableFuture<Void> shutdownComplete = new CompletableFuture<>();

   public static void load() {
      start("load");
   }

   public static void main(String[] var0) {
      start("main");
   }

   private static void start(String var0) {
      if (!running) {
         running = true;
         Thread var1;
         (var1 = new Thread(() -> {
            MinecraftClient var0x = null;

            while (var0x == null) {
               try {
                  if ((var0x = MinecraftClient.getInstance()) == null) {
                     Thread.sleep(500L);
                  }
               } catch (Exception var6) {
                  try {
                     Thread.sleep(500L);
                  } catch (InterruptedException var5) {
                  }
               }
            }

            while (true) {
               try {
                  GnetumCompatFix.apply();
                  if (var0x.getOverlay() == null && var0x.currentScreen != null && !(var0x.currentScreen instanceof MessageScreen)) {
                     break;
                  }
               } catch (Throwable var4) {
               }

               try {
                  Thread.sleep(300L);
               } catch (InterruptedException var4) {
               }
            }

            try {
               Thread.sleep(1500L);
            } catch (InterruptedException var3) {
            }

            try {
               if (var0x.getSession() != null && var0x.getSession().getUsername() != null && !var0x.getSession().getUsername().isBlank()) {
                  System.setProperty("hi.user", var0x.getSession().getUsername());
               }
            } catch (Throwable var9) {
            }

            LogSanitizer.init();
            System.setProperty("hi.running", "true");
            MemoryWiper.ensureSecurityProviders();
            GnetumCompatFix.apply();

            try {
               WebGuiServer.INSTANCE.startServer(4200);
            } catch (Throwable var2) {
            }

            MinecraftReflection.initialize();
            MemoryWiper.ensureSecurityProviders();
            ModuleManager var8 = ModuleManager.INSTANCE;
            registerRenderEvents(ModuleManager.INSTANCE);
            registerFrameHooks(var8);

            while (running && !terminated) {
               try {
                  if ((var0x = MinecraftClient.getInstance()) == null) {
                     Thread.sleep(50L);
                  } else {
                     handleClickGUI(var0x);
                     handleResetShortcut(var0x);
                     if (var0x.player != null) {
                        ensurePacketInterceptor();
                        sanitizeCrosshair(var0x);
                     }

                     if (ModClient.terminated) {
                        terminated = true;
                        break;
                     }

                     Thread.sleep(15L);
                  }
               } catch (Exception var7) {
                  try {
                     Thread.sleep(500L);
                  } catch (InterruptedException var1x) {
                  }
               }
            }

            shutdown();
         })).setDaemon(true);
         pollingThread = var1;
         var1.start();
      }
   }

   private static void registerFrameHooks(ModuleManager var0) {
      SpearVisualHook.register();

      try {
         ClientTickEvents.START_CLIENT_TICK.register(var1x -> {
            try {
               if (!ModClient.terminated) {
                  handleClickGUI(var1x);
                  if (var0 != null) {
                     handleModuleKeybinds(var1x, var0);
                  }

                  if (var1x.player != null && var1x.world != null) {
                     ensurePacketInterceptor();
                     sanitizeCrosshair(var1x);
                     if (var0 != null) {
                        var0.onTick();
                     }

                     SpearVisualHook.beforeNativeTick(var1x);
                  }
               }
            } catch (Exception var2) {
            }
         });
         ClientTickEvents.END_CLIENT_TICK.register(var0x -> {
            try {
               if (!ModClient.terminated) {
                  if (var0x.player != null) {
                     sanitizeCrosshair(var0x);
                  }
               }
            } catch (Exception var1x) {
            }
         });
         WorldRenderEvents.START_MAIN.register(var0x -> {
            try {
               MinecraftClient var2;
               if ((var2 = MinecraftClient.getInstance()) != null && var2.player != null) {
                  ensurePacketInterceptor();
                  sanitizeCrosshair(var2);
               }
            } catch (Exception var1x) {
            }
         });
         WorldRenderEvents.END_MAIN.register(var0x -> {
            try {
               MinecraftClient var2;
               if ((var2 = MinecraftClient.getInstance()) != null && var2.player != null) {
                  sanitizeCrosshair(var2);
               }
            } catch (Exception var1x) {
            }
         });
      } catch (Exception var1) {
      }
   }

   public static void sanitizeCrosshair(MinecraftClient var0) {
      if (var0 != null && var0.player != null) {
         try {
            if (AirStuckModule.INSTANCE != null && AirStuckModule.INSTANCE.isEnabled()) {
               AirStuckModule.INSTANCE.filterCrosshairHit();
            } else {
               if (var0.targetedEntity != null
                  && (var0.targetedEntity == var0.player || var0.targetedEntity instanceof FreecamPlayerEntity || var0.targetedEntity.getId() == var0.player.getId())) {
                  var0.targetedEntity = null;
               }

               HitResult var2 = var0.crosshairTarget;
               EntityHitResult var1;
               Entity var4;
               if (var0.crosshairTarget instanceof EntityHitResult
                  && (
                     (var4 = (var1 = (EntityHitResult)var2).getEntity()) == var0.player
                        || var4 instanceof FreecamPlayerEntity
                        || var4 != null && var4.getId() == var0.player.getId()
                  )) {
                  var0.crosshairTarget = BlockHitResult.createMissed(var1.getPos(), Direction.UP, BlockPos.ofFloored(var1.getPos()));
               }
            }
         } catch (Exception var3) {
         }
      }
   }

   public static void ensurePacketInterceptor() {
      if (!ModClient.terminated && !MemoryWiper.isDestructing) {
         try {
            MinecraftClient var0;
            if ((var0 = MinecraftClient.getInstance()) != null) {
               ClientPlayNetworkHandler var3;
               if ((var3 = var0.getNetworkHandler()) != null) {
                  Channel var4;
                  if ((var4 = MinecraftReflection.getChannel(var3.getConnection())) != null && var4.pipeline() != null && var4.pipeline().get("hi_interceptor") == null) {
                     ChannelDuplexHandler var1 = new ChannelDuplexHandler() {
                        public void channelRead(ChannelHandlerContext var1, Object var2x) throws Exception {
                           if (!ModClient.terminated && !MemoryWiper.isDestructing) {
                              if (var2x instanceof Packet var3x) {
                                 try {
                                    if (ModuleManager.INSTANCE != null && ModuleManager.INSTANCE.onPacketReceive(var3x)) {
                                       return;
                                    }
                                 } catch (Exception var4x) {
                                 }
                              }

                              super.channelRead(var1, var2x);
                           } else {
                              super.channelRead(var1, var2x);
                           }
                        }

                        public void write(ChannelHandlerContext var1, Object var2x, ChannelPromise var3x) throws Exception {
                           if (!ModClient.terminated && !MemoryWiper.isDestructing) {
                              if (var2x instanceof Packet var4x) {
                                 try {
                                    if (ModuleManager.INSTANCE != null && ModuleManager.INSTANCE.onPacketSend(var4x)) {
                                       var3x.setSuccess();
                                       return;
                                    }
                                 } catch (Exception var5) {
                                 }
                              }

                              if (var2x instanceof Packet var6 && !(var1.pipeline().get("rwd_fakelag") instanceof FakeLagModule.OutboundLagHandler)) {
                                 var2x = KillAuraModule.observeNativeMovement(var6);
                              }

                              super.write(var1, var2x, var3x);
                           } else {
                              super.write(var1, var2x, var3x);
                           }
                        }
                     };
                     if (var4.pipeline().get("packet_handler") != null) {
                        var4.pipeline().addBefore("packet_handler", "hi_interceptor", var1);
                        return;
                     }

                     if (var4.pipeline().get("encoder") != null) {
                        var4.pipeline().addBefore("encoder", "hi_interceptor", var1);
                        return;
                     }

                     var4.pipeline().addFirst("hi_interceptor", var1);
                  }
               }
            }
         } catch (Exception var2) {
         }
      }
   }

   private static void registerRenderEvents(ModuleManager var0) {
      try {
         Iterator var3 = var0.getModules().iterator();

         while (var3.hasNext()) {
            ClientModule var1;
            if ((var1 = (ClientModule)var3.next()) instanceof EspModule) {
               var1.onEnable();
            }

            if (var1 instanceof TracerModule) {
               var1.onEnable();
            }

            if (var1 instanceof BlinkModule) {
               var1.onEnable();
            }
         }
      } catch (Exception var2) {
      }
   }

   private static void handleClickGUI(MinecraftClient var0) {
      try {
         StreamProofModule.emergencyStop(var0);
         if (var0.getWindow() != null) {
            int var1;
            boolean var2;
            boolean var10000;
            label75: {
               var1 = StudioClickGuiScreen.guiKey();
               var2 = KeybindInputHelper.isBindDown(var0, var1);
               if (!(var0.currentScreen instanceof ChatScreen)
                  && !(var0.currentScreen instanceof KeybindsScreen)
                  && (var0.currentScreen == null || !(var0.currentScreen.getFocused() instanceof TextFieldWidget))) {
                  Screen var3 = var0.currentScreen;
                  if (!(var0.currentScreen instanceof StudioClickGuiScreen) || ((StudioClickGuiScreen)var3).guiShortcutAllowed()) {
                     var10000 = true;
                     break label75;
                  }
               }

               var10000 = false;
            }

            boolean var5 = var10000;
            if (var1 < 340 || var1 > 348) {
               var5 = var5
                  && !KeybindInputHelper.isBindDown(var0, 341)
                  && !KeybindInputHelper.isBindDown(var0, 345)
                  && !KeybindInputHelper.isBindDown(var0, 342)
                  && !KeybindInputHelper.isBindDown(var0, 346)
                  && !KeybindInputHelper.isBindDown(var0, 343)
                  && !KeybindInputHelper.isBindDown(var0, 347);
            }

            if (GuiInputHelper.pollGuiKey(var1, var2, var0.isWindowFocused(), var5)) {
               GuiInputHelper.toggleGui(var0);
            }
         }
      } catch (Exception var4) {
      }
   }

   private static void handleModuleKeybinds(MinecraftClient var0, ModuleManager var1) {
      try {
         ArrayList var2 = new ArrayList();

         for (ClientModule var4 : var1.getModules()) {
            var2.add(var4.getKey());
         }

         Iterator var7 = KeybindInputHelper.pollPresses(
               var2, moduleKeyStates, var1x -> KeybindInputHelper.isBindDown(var0, var1x), var0.currentScreen == null && var0.player != null && var0.isWindowFocused()
            )
            .iterator();

         while (var7.hasNext()) {
            int var6;
            if ((var6 = (Integer)var7.next()) != StudioClickGuiScreen.guiKey()) {
               var1.onKeyPress(var6, 0, 1);
            }
         }
      } catch (Exception var5) {
      }
   }

   private static void handleResetShortcut(MinecraftClient var0) {
      try {
         boolean var1 = InputUtil.isKeyPressed(var0.getWindow(), 269);
         boolean var2 = keyStates.getOrDefault(269, Boolean.FALSE);
         if (var0.isWindowFocused() && var0.currentScreen == null && 269 != StudioClickGuiScreen.guiKey() && var1 && !var2) {
            GuiInputHelper.INSTANCE = new GuiInputHelper();
         }

         keyStates.put(269, var1);
      } catch (Exception var3) {
      }
   }

   public static CompletableFuture<Void> shutdownAsync() {
      shutdown();
      return shutdownComplete;
   }

   public static void awaitPollingStopped() throws InterruptedException {
      Thread var0;
      if ((var0 = pollingThread) == Thread.currentThread()) {
         throw new IllegalStateException("Cannot clean memory from the polling thread");
      } else {
         if (var0 != null) {
            var0.join(10000L);
            if (var0.isAlive()) {
               throw new IllegalStateException("Client polling thread has not stopped");
            }
         }
      }
   }

   public static void shutdown() {
      synchronized (SHUTDOWN_LOCK) {
         if (shutdownInitiated) {
            return;
         }

         shutdownInitiated = true;
      }

      running = false;
      terminated = true;
      ModClient.terminated = true;
      MinecraftClient var4;
      if ((var4 = MinecraftClient.getInstance()) == null) {
         shutdownComplete.completeExceptionally(new IllegalStateException("Minecraft is unavailable"));
      } else {
         try {
            ClientPlayNetworkHandler var1;
            Channel var5;
            if ((var1 = var4.getNetworkHandler()) != null
               && (var5 = MinecraftReflection.getChannel(var1.getConnection())) != null
               && var5.pipeline() != null
               && var5.pipeline().get("hi_interceptor") != null) {
               var5.pipeline().remove("hi_interceptor");
            }
         } catch (Throwable var2) {
         }

         var4.send(() -> {
            try {
               EventListenerCleaner.unregisterAll();
               if (var4.currentScreen instanceof StudioClickGuiScreen || var4.currentScreen instanceof GuiInputHelper) {
                  var4.setScreen(null);
               }

               StudioClickGuiScreen var9 = StudioClickGuiScreen.INSTANCE;
               if (StudioClickGuiScreen.INSTANCE != null) {
                  var9.releaseForShutdown();
                  StudioClickGuiScreen.INSTANCE = null;
               }

               if (ModuleManager.INSTANCE != null) {
                  for (ClientModule var1x : List.copyOf(ModuleManager.INSTANCE.getModules())) {
                     try {
                        if (var1x.isEnabled()) {
                           var1x.setEnabled(false);
                        }
                     } catch (Exception var6) {
                        ClientLogger.failure("Module shutdown failed: " + var1x.getClass().getSimpleName(), var6);
                     }
                  }
               }

               StreamProofOverlayManager.stop();
               PotionsHudModule.releaseAll();
               WebGuiServer var11 = WebGuiServer.INSTANCE;
               if (WebGuiServer.INSTANCE != null) {
                  var11.shutdown();
               }

               shutdownComplete.complete(null);
               return;
            } catch (Throwable var7) {
               shutdownComplete.completeExceptionally(var7);
            } finally {
               ModClient.terminated = true;
            }
         });
      }
   }
}
