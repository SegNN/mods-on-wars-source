package com.fpsvo.client.intro;

import com.flpv.client.FLPVClientData;
import com.flpv.client.hud.FLPVRecruitPathHud;
import com.flpv.data.FLPVTeam;
import com.fpsvo.FPSVO;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.Commands;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.fml.loading.FMLPaths;

public final class SvoIntro {
   private static final boolean AUTO = !"false".equalsIgnoreCase(System.getProperty("fpsvo.intro.auto")) && !Boolean.getBoolean("fpsvo.smoke");
   private static final int DELAY_TICKS = 60;
   private static final int MAX_STEP = 2;
   private static Set<String> seen;
   private static int wait;
   private static boolean pendingCommand;

   private SvoIntro() {
   }

   public static void init() {
      MinecraftForge.EVENT_BUS.addListener(SvoIntro::tick);
      MinecraftForge.EVENT_BUS.addListener(SvoIntro::commands);
   }

   public static void open(Runnable var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (var1.player != null && var1.level != null) {
         var1.setScreen(new SvoIntroScreen(side(var1), var0));
      }
   }

   static FLPVTeam side(Minecraft var0) {
      FLPVTeam var1 = FLPVClientData.localTeam();
      if (var1 != FLPVTeam.RED && var1 != FLPVTeam.BLUE) {
         var1 = FLPVClientData.teamOfPlayer(var0.player);
      }

      return var1 == FLPVTeam.BLUE ? FLPVTeam.BLUE : FLPVTeam.RED;
   }

   public static boolean blue() {
      return side(Minecraft.getInstance()) == FLPVTeam.BLUE;
   }

   private static void tick(ClientTickEvent var0) {
      if (var0.phase == Phase.END) {
         Minecraft var1 = Minecraft.getInstance();
         if (var1.player == null || var1.level == null) {
            wait = 0;
            pendingCommand = false;
         } else if (pendingCommand) {
            if (var1.screen == null) {
               pendingCommand = false;
               open(null);
            }
         } else if (!AUTO || !FLPVRecruitPathHud.active() || FLPVRecruitPathHud.step() > 2) {
            wait = 0;
         } else if (var1.screen == null && var1.getOverlay() == null && var1.player.isAlive()) {
            if (++wait >= 60) {
               wait = 0;
               if (!isSeen(var1.player.getUUID())) {
                  markSeen();
                  FPSVO.LOGGER.info("fpsvo: newbie intro shown (newbie path step {})", FLPVRecruitPathHud.step());
                  open(null);
               }
            }
         }
      }
   }

   private static void commands(RegisterClientCommandsEvent var0) {
      var0.getDispatcher().register((LiteralArgumentBuilder)Commands.literal("intro").executes(var0x -> {
         pendingCommand = true;
         return 1;
      }));
   }

   private static Path file() {
      return FMLPaths.CONFIGDIR.get().resolve("fpsvo").resolve("intro_seen.txt");
   }

   private static synchronized boolean isSeen(UUID var0) {
      if (seen == null) {
         seen = new HashSet<>();

         try {
            if (Files.exists(file())) {
               for (String var2 : Files.readAllLines(file(), StandardCharsets.UTF_8)) {
                  if (!var2.isBlank()) {
                     seen.add(var2.trim());
                  }
               }
            }
         } catch (Exception var3) {
            FPSVO.LOGGER.debug("intro_seen.txt not read", var3);
         }
      }

      return seen.contains(var0.toString());
   }

   static synchronized void markSeen() {
      Minecraft var0 = Minecraft.getInstance();
      if (var0.player != null) {
         UUID var1 = var0.player.getUUID();
         if (!isSeen(var1)) {
            seen.add(var1.toString());

            try {
               Files.createDirectories(file().getParent());
               Files.writeString(file(), String.join("\n", seen) + "\n", StandardCharsets.UTF_8);
            } catch (Exception var3) {
               FPSVO.LOGGER.debug("intro_seen.txt not written", var3);
            }
         }
      }
   }
}
