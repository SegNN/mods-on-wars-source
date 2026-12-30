package com.flpv.org;

import com.flpv.FLPV;
import com.flpv.apps.FLPVJson;
import com.flpv.data.FLPVTeam;
import com.flpv.server.FLPVCommandRoles;
import com.flpv.server.FLPVTeams;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVStandingOrgs {
   public static final String SVOBODA_FOUNDER = "Biffal";
   public static final String ALFA_FOUNDER = "Astra";

   private FLPVStandingOrgs() {
   }

   @SubscribeEvent
   public static void login(PlayerLoggedInEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         String var5 = var1.getGameProfile().getName();
         boolean var3 = "Biffal".equalsIgnoreCase(var5);
         boolean var4 = "Astra".equalsIgnoreCase(var5);
         if (var3 || var4) {
            var1.server.tell(new TickTask(var1.server.getTickCount() + 20, () -> {
               if (!var1.hasDisconnected()) {
                  try {
                     give(var1, var3);
                  } catch (Throwable var4x) {
                     FLPV.LOGGER.warn("[FLPV] standing founder {}: {}", var5, var4x.toString());
                  }
               }
            }));
         }
      }
   }

   private static synchronized void give(ServerPlayer var0, boolean var1) {
      String var2 = var0.getGameProfile().getName().toLowerCase(Locale.ROOT);
      Path var3 = FLPVJson.dir().resolve("standing_founders.json");
      FLPVStandingOrgs.State var4 = FLPVJson.read(var3, FLPVStandingOrgs.State.class);
      if (var4 == null) {
         var4 = new FLPVStandingOrgs.State();
      }

      if (var4.done == null) {
         var4.done = new ArrayList<>();
      }

      if (!var4.done.contains(var2)) {
         String var5 = var1 ? "pmc" : "sso";
         String var6 = var1 ? "Свобода" : "Альфа";
         FLPVOrgs.Org var7 = FLPVOrgs.byId(var1 ? "o900" : "o901");
         if (var7 != null) {
            var6 = var7.name;
         }

         if (!var1 && FLPVTeams.teamOf(var0) != FLPVTeam.BLUE) {
            FLPVTeams.setTeam(var0, FLPVTeam.BLUE);
         }

         String var8 = FLPVOrgs.adminSet(var0, var5, var6);
         FLPVOrgs.Org var9 = FLPVOrgs.of(var0.getUUID());
         if (var8 == null && var9 != null) {
            if (!var0.getUUID().toString().equals(var9.leader)) {
               FLPVOrgs.adminSetLeader(var0.server, var9, var0.getUUID(), "сервер");
            }

            if (var1) {
               FLPVPmcFaction.assign(var0);
               FLPVCommandRoles.dropSidePosts(var0.server, var0);
            }

            var4.done.add(var2);
            FLPVJson.write(var3, var4, true);
            FLPV.LOGGER.info("[FLPV] {} is the founder of «{}» ({}) now", new Object[]{var0.getGameProfile().getName(), var9.name, var9.id});
         } else {
            FLPV.LOGGER.warn("[FLPV] standing founder {} -> «{}» not given: {}", new Object[]{var0.getGameProfile().getName(), var6, var8});
         }
      }
   }

   private static final class State {
      List<String> done = new ArrayList<>();
   }
}
