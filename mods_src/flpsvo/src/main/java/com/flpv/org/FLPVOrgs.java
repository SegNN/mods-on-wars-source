package com.flpv.org;

import com.flpv.FLPV;
import com.flpv.apps.FLPVApps;
import com.flpv.apps.FLPVBank;
import com.flpv.apps.FLPVJson;
import com.flpv.apps.FLPVPlayerIds;
import com.flpv.data.FLPVRanks;
import com.flpv.data.FLPVTeam;
import com.flpv.donate.FLPVDonate;
import com.flpv.economy.FLPVMaterials;
import com.flpv.economy.FLPVTreasury;
import com.flpv.economy.FLPVTreasuryLog;
import com.flpv.faction.FLPVFactionApp;
import com.flpv.faction.FLPVServiceRecord;
import com.flpv.goals.FLPVSideGoals;
import com.flpv.kpz.FLPVKpz;
import com.flpv.network.FLPVNetwork;
import com.flpv.network.SyncCustomPatchS2CPacket;
import com.flpv.network.interaction.FLPVIncomingOfferPacket;
import com.flpv.server.FLPVCommandRoles;
import com.flpv.server.FLPVServerEvents;
import com.flpv.server.FLPVTeams;
import com.flpv.server.FLPVUnits;
import com.flpv.server.FLPVUserDataManager;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.server.admin.FLPVLogTypes;
import com.flpv.server.interaction.FLPVServerInteractionHandler;
import com.flpv.server.network.ServerNetworkHelper;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.server.ServerLifecycleHooks;

public final class FLPVOrgs {
   public static final String PMC = "pmc";
   public static final String SSO = "sso";
   public static final String GREECE_ID = "o900";
   public static final String SVOBODA = "Свобода";
   public static final String SVOBODA_FLAG = "svoboda";
   public static final String ALFA_ID = "o901";
   public static final String ALFA = "Альфа";
   public static final String ALFA_FLAG = "alfa";
   public static final double SVOBODA_EARN = 1.7;
   public static final int ACTION_INVITE = 19;
   public static final long DOLLARS_CAP = 2000000000L;
   private static final int LOG_KEEP = 80;
   public static final int MAX_DEPUTIES = 2;
   private static volatile FLPVOrgs.State state;
   private static FLPVOrgs.Config config;
   private static final Map<UUID, FLPVOrgs.Org> BY_MEMBER = new ConcurrentHashMap<>();
   private static boolean dirtyAfterLoad;
   private static volatile boolean tagsDirty;
   public static final double CRATE_BONUS = 1.5;
   public static final double PMC_MATERIALS_BONUS = 1.2;
   public static final double PMC_PLANT_BONUS = 1.5;
   private static final Map<UUID, FLPVOrgs.Stat> STATS = new HashMap<>();
   private static int tickCounter;
   public static final int S_TAGS = 4;

   public static boolean isGreeceName(String var0) {
      if (var0 == null) {
         return false;
      } else {
         String var1 = var0.toLowerCase(Locale.ROOT);
         return var1.contains("греци") || var1.contains("greece") || var1.contains("свобод") || var1.contains("svoboda");
      }
   }

   public static boolean isAlfaName(String var0) {
      if (var0 == null) {
         return false;
      } else {
         String var1 = var0.toLowerCase(Locale.ROOT);
         return var1.contains("альфа") || var1.contains("alfa") || var1.contains("alpha");
      }
   }

   public static void onEarned(UUID var0, long var1) {
      if (var0 != null && var1 > 0L && svoboda(var0)) {
         MinecraftServer var3 = ServerLifecycleHooks.getCurrentServer();
         ServerPlayer var4 = var3 == null ? null : var3.getPlayerList().getPlayer(var0);
         long var5 = Math.round(var1 * 0.7);
         if (var4 != null && var5 > 0L) {
            var3.tell(new TickTask(var3.getTickCount(), () -> {
               String var3x = var4.getGameProfile().getName();
               if (!FLPVUserDataManager.isProfileSyncPending(var3x)) {
                  FLPVUserDataManager.UserData var4x = FLPVUserDataManager.getUserData(var4.getUUID(), var3x);
                  if (var4x != null) {
                     FLPVBank.note(var3x, "Надбавка ЧВК «Свобода» x1.7");
                     var4x.dollars = (int)Math.min(2147483647L, var4x.dollars + var5);
                     FLPVUserDataManager.saveUserData(var4.getUUID(), var4x);
                     FLPVUserDataManager.triggerSync(var4);
                     var4.displayClientMessage(Component.literal("§a+" + var5 + " $ §7надбавка ЧВК «Свобода» (заработок x1.7)"), true);
                  }
               }
            }));
         }
      }
   }

   public static boolean svoboda(UUID var0) {
      FLPVOrgs.Org var1 = var0 == null ? null : of(var0);
      return var1 != null && "o900".equals(var1.id);
   }

   private FLPVOrgs() {
   }

   private static Path file() {
      return FLPVJson.dir().resolve("orgs.json");
   }

   private static Path configFile() {
      return FLPVJson.dir().resolve("orgs_config.json");
   }

   public static synchronized FLPVOrgs.Config config() {
      if (config == null) {
         FLPVOrgs.Config var0 = FLPVJson.read(configFile(), FLPVOrgs.Config.class);
         if (var0 == null) {
            var0 = new FLPVOrgs.Config();
            var0.version = 2;
            FLPVJson.write(configFile(), var0, true);
         } else if (var0.version < 2) {
            var0.version = 2;
            var0.pmcPayday = 0;
            var0.ssoPayday = 0;
            FLPVJson.write(configFile(), var0, true);
         }

         var0.pmcRecruits = Math.max(1, Math.min(60, var0.pmcRecruits));
         var0.ssoRecruits = Math.max(1, Math.min(60, var0.ssoRecruits));
         var0.pmcPayday = Math.max(0, Math.min(10000000, var0.pmcPayday));
         var0.ssoPayday = Math.max(0, Math.min(10000000, var0.ssoPayday));
         var0.paydayHours = Math.max(1, Math.min(8784, var0.paydayHours));
         config = var0;
      }

      return config;
   }

   private static FLPVOrgs.State state() {
      FLPVOrgs.State var0 = state;
      if (var0 == null) {
         synchronized (FLPVOrgs.class) {
            var0 = state;
            if (var0 == null) {
               var0 = FLPVJson.read(file(), FLPVOrgs.State.class);
               if (var0 == null) {
                  var0 = new FLPVOrgs.State();
               }

               var0.orgs = var0.orgs == null ? new CopyOnWriteArrayList<>() : new CopyOnWriteArrayList<>(var0.orgs);

               for (FLPVOrgs.Org var3 : var0.orgs) {
                  if (var3.members == null) {
                     var3.members = new LinkedHashMap<>();
                  }

                  if (var3.log == null) {
                     var3.log = new ArrayList<>();
                  }

                  if (var3.unlocked == null) {
                     var3.unlocked = new ArrayList<>();
                  }

                  if (var3.flagData == null) {
                     var3.flagData = "";
                  }

                  if ("o900".equals(var3.id)
                     && var3.name != null
                     && (var3.name.toLowerCase(Locale.ROOT).contains("греци") || var3.name.toLowerCase(Locale.ROOT).contains("greece"))) {
                     var3.name = "Свобода";
                     var3.flag = "svoboda";
                     dirtyAfterLoad = true;
                  }
               }

               reindex(var0);
               state = var0;
               if (dirtyAfterLoad) {
                  dirtyAfterLoad = false;
                  FLPVJson.write(file(), var0, true);
               }
            }
         }
      }

      return var0;
   }

   private static void reindex(FLPVOrgs.State var0) {
      BY_MEMBER.clear();

      for (FLPVOrgs.Org var2 : var0.orgs) {
         for (String var4 : var2.members.keySet()) {
            UUID var5 = parse(var4);
            if (var5 != null) {
               BY_MEMBER.put(var5, var2);
            }
         }
      }
   }

   private static void save() {
      FLPVJson.write(file(), state(), true);
      tagsDirty = true;
   }

   public static synchronized void clearBalances() {
      for (FLPVOrgs.Org var1 : all()) {
         var1.dollars = 0L;
         var1.materials = 0;
      }

      save();
   }

   public static void saveState() {
      save();
   }

   static void saveQuiet() {
      FLPVJson.write(file(), state(), true);
   }

   @SubscribeEvent
   public static void onServerStopping(ServerStoppingEvent var0) {
      try {
         FLPVOrgResearch.flush();
      } catch (Throwable var2) {
         FLPV.LOGGER.warn("Orgs: final save failed: {}", var2.toString());
      }
   }

   public static synchronized void resetForTests() {
      state = new FLPVOrgs.State();
      config = new FLPVOrgs.Config();
      config.version = 2;
      BY_MEMBER.clear();
      STATS.clear();
      save();
   }

   static UUID parse(String var0) {
      try {
         return var0 != null && !var0.isEmpty() ? UUID.fromString(var0) : null;
      } catch (IllegalArgumentException var2) {
         return null;
      }
   }

   public static FLPVOrgs.Org of(UUID var0) {
      state();
      return var0 == null ? null : BY_MEMBER.get(var0);
   }

   public static FLPVOrgs.Org byId(String var0) {
      for (FLPVOrgs.Org var2 : state().orgs) {
         if (var2.id.equals(var0)) {
            return var2;
         }
      }

      return null;
   }

   public static FLPVOrgs.Org byName(String var0) {
      if (var0 == null) {
         return null;
      } else {
         String var1 = var0.trim();

         for (FLPVOrgs.Org var3 : state().orgs) {
            if (var3.name.equalsIgnoreCase(var1)) {
               return var3;
            }
         }

         return null;
      }
   }

   public static List<FLPVOrgs.Org> all() {
      return new ArrayList<>(state().orgs);
   }

   public static boolean isLeader(UUID var0) {
      FLPVOrgs.Org var1 = of(var0);
      return var1 != null && var0.toString().equals(var1.leader);
   }

   public static boolean commands(UUID var0) {
      FLPVOrgs.Org var1 = var0 == null ? null : of(var0);
      return var1 != null && var1.commands(var0.toString());
   }

   public static boolean isDeputy(UUID var0) {
      FLPVOrgs.Org var1 = var0 == null ? null : of(var0);
      return var1 != null && var1.isDeputy(var0.toString());
   }

   public static synchronized String setDeputy(MinecraftServer var0, String var1, FLPVOrgs.Org var2, UUID var3, boolean var4) {
      return setDeputy(var0, var1, var2, var3, var4, true);
   }

   public static synchronized String setDeputy(MinecraftServer var0, String var1, FLPVOrgs.Org var2, UUID var3, boolean var4, boolean var5) {
      if (var2 == null) {
         return "Организация не найдена.";
      } else {
         FLPVOrgs.Member var6 = var3 == null ? null : var2.members.get(var3.toString());
         if (var6 == null) {
            return "Он не боец этой организации.";
         } else if (var3.toString().equals(var2.leader)) {
            return "Командир не может быть замом.";
         } else if (var4 == var6.deputy) {
            return var4 ? "Он уже зам." : "Он и не зам.";
         } else if (var4 && var2.deputies() >= 2) {
            return "В " + var2.tag() + " уже 2 зама: сначала снимите одного.";
         } else {
            var6.deputy = var4;
            String var7 = nameOf(var3, var2);
            String var8 = var5 ? "администратор" : "командир";
            log(var2, var1, var4 ? "зам командира: " + var7 + " (назначил " + var8 + ")" : "зам снят: " + var7 + " (" + var8 + ")");
            save();
            FLPVActionLog.log(var1, var7, var4 ? "назначил замом " + var2.tag() : "снял с зама " + var2.tag(), var2.name);
            broadcast(
               var0, var2, (var2.isPmc() ? "§6[ЧВК] §e" : "§6[ССО] §e") + var7 + (var4 ? " §7— заместитель командира." : " §7больше не заместитель командира.")
            );
            return null;
         }
      }
   }

   public static synchronized String setDeputyByLeader(ServerPlayer var0, UUID var1, boolean var2) {
      FLPVOrgs.Org var3 = of(var0.getUUID());
      return var3 != null && var0.getUUID().toString().equals(var3.leader)
         ? setDeputy(var0.server, var0.getGameProfile().getName(), var3, var1, var2, false)
         : "Замов назначает только командир.";
   }

   public static boolean anyPmc() {
      for (FLPVOrgs.Org var1 : state().orgs) {
         if (var1.isPmc()) {
            return true;
         }
      }

      return false;
   }

   public static String tag(UUID var0) {
      FLPVOrgs.Org var1 = of(var0);
      return var1 == null ? "" : var1.tag();
   }

   public static String chatTag(UUID var0) {
      FLPVOrgs.Org var1 = of(var0);
      return var1 == null ? "" : (var1.isPmc() ? "§c" : "§6") + "[" + var1.tag() + " (" + var1.name + ")]§7 ";
   }

   public static boolean noRank(UUID var0) {
      return isMemberOf(var0, "pmc");
   }

   public static int pmcRank(UUID var0) {
      FLPVOrgs.Org var1 = of(var0);
      if (var1 != null && var1.isPmc()) {
         FLPVOrgs.Member var2 = var1.members.get(var0.toString());
         return var2 == null ? 0 : Math.max(0, Math.min(PmcRanks.MAX, var2.rank));
      } else {
         return -1;
      }
   }

   public static String pmcRankName(UUID var0) {
      FLPVOrgs.Org var1 = of(var0);
      if (var1 != null && var1.isPmc()) {
         return var0.toString().equals(var1.leader) ? "Командир" : PmcRanks.name(pmcRank(var0));
      } else {
         return "";
      }
   }

   public static boolean pmcLeaderOver(ServerPlayer var0, UUID var1) {
      if (var0 != null && var1 != null && !var0.getUUID().equals(var1)) {
         FLPVOrgs.Org var2 = of(var0.getUUID());
         return var2 != null && var2.isPmc() && var2.commands(var0.getUUID().toString()) && var2.members.containsKey(var1.toString())
            ? var0.getUUID().toString().equals(var2.leader) || !var1.toString().equals(var2.leader) && !var2.isDeputy(var1.toString())
            : false;
      } else {
         return false;
      }
   }

   public static synchronized String changePmcRank(ServerPlayer var0, UUID var1, int var2) {
      FLPVOrgs.Org var3 = of(var0.getUUID());
      if (var3 == null || !var3.isPmc()) {
         return "Вы не состоите в ЧВК.";
      } else if (!var3.commands(var0.getUUID().toString())) {
         return "Звания в ЧВК выдаёт только командир или его зам.";
      } else {
         FLPVOrgs.Member var4 = var3.members.get(var1.toString());
         if (var4 != null && !var1.toString().equals(var3.leader)) {
            if (var0.getUUID().toString().equals(var3.leader) || !var3.isDeputy(var1.toString()) && !var1.equals(var0.getUUID())) {
               int var5 = Math.max(0, Math.min(PmcRanks.MAX, var4.rank));
               int var6 = Math.max(0, Math.min(PmcRanks.MAX, var5 + (var2 > 0 ? 1 : -1)));
               if (var6 == var5) {
                  return var2 > 0
                     ? "У бойца уже высшее звание ЧВК (" + PmcRanks.name(var5) + ")."
                     : "У бойца уже низшее звание ЧВК (" + PmcRanks.name(var5) + ").";
               } else {
                  var4.rank = var6;
                  String var7 = var0.getGameProfile().getName();
                  log(var3, var7, (var2 > 0 ? "повысил " : "понизил ") + var4.name + " до «" + PmcRanks.name(var6) + "»");
                  save();
                  FLPVActionLog.log(var7, var4.name, var2 > 0 ? "повысил в ЧВК" : "понизил в ЧВК", PmcRanks.name(var6));
                  ServerPlayer var8 = var0.server.getPlayerList().getPlayer(var1);
                  tell(var8, "§6[ЧВК] §fКомандир " + (var2 > 0 ? "повысил" : "понизил") + " вас: §e" + PmcRanks.name(var6));
                  tell(var0, "§6[ЧВК] §f" + var4.name + ": §e" + PmcRanks.name(var6));
                  return null;
               }
            } else {
               return "Звание зама меняет только командир.";
            }
         } else {
            return "Игрок не боец вашей ЧВК.";
         }
      }
   }

   private static String grantRefusal(FLPVOrgs.Org var0, ServerPlayer var1, UUID var2) {
      if (var0 == null || !var0.isPmc() || var2 == null || !var0.members.containsKey(var2.toString())) {
         return "Игрок не боец ЧВК.";
      } else if (var2.toString().equals(var0.leader)) {
         return "Командира ЧВК это не касается: у него нет звания и подразделения.";
      } else if (var1 != null && !var1.hasPermissions(2)) {
         String var3 = var1.getUUID().toString();
         if (of(var1.getUUID()) != var0 || !var0.commands(var3)) {
            return "Звания, подразделения и командирство в ЧВК выдаёт командир, его зам или оператор.";
         } else if (var2.equals(var1.getUUID())) {
            return "Себе выдавать нельзя.";
         } else {
            return !var3.equals(var0.leader) && var0.isDeputy(var2.toString()) ? "Зама ведёт только командир." : null;
         }
      } else {
         return null;
      }
   }

   private static ServerPlayer onlineOf(MinecraftServer var0, UUID var1) {
      return var0 != null && var1 != null ? var0.getPlayerList().getPlayer(var1) : null;
   }

   public static UUID pmcMemberByName(String var0) {
      if (var0 == null) {
         return null;
      } else {
         for (FLPVOrgs.Org var2 : state().orgs) {
            if (var2.isPmc()) {
               for (Entry var4 : var2.members.entrySet()) {
                  if (((FLPVOrgs.Member)var4.getValue()).name.equalsIgnoreCase(var0.trim())) {
                     return parse((String)var4.getKey());
                  }
               }
            }
         }

         return null;
      }
   }

   public static List<String> pmcMemberNames() {
      ArrayList var0 = new ArrayList();

      for (FLPVOrgs.Org var2 : state().orgs) {
         if (var2.isPmc()) {
            for (Entry var4 : var2.members.entrySet()) {
               if (!((String)var4.getKey()).equals(var2.leader) && !((FLPVOrgs.Member)var4.getValue()).name.isEmpty()) {
                  var0.add(((FLPVOrgs.Member)var4.getValue()).name);
               }
            }
         }
      }

      return var0;
   }

   public static int parsePmcRank(String var0) {
      if (var0 == null) {
         return -1;
      } else {
         String var1 = var0.trim().replace('ё', 'е').toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");

         try {
            int var4 = Integer.parseInt(var1);
            return var4 >= 0 && var4 <= PmcRanks.MAX ? var4 : -1;
         } catch (NumberFormatException var3) {
            for (int var2 = 0; var2 < PmcRanks.NAMES.length; var2++) {
               if (PmcRanks.NAMES[var2].replace('ё', 'е').toLowerCase(Locale.ROOT).equals(var1)) {
                  return var2;
               }
            }

            return -1;
         }
      }
   }

   public static boolean isUnitCommander(FLPVOrgs.Org var0, String var1) {
      FLPVOrgs.Member var2 = var0 == null ? null : var0.members.get(var1);
      UUID var3 = parse(var1);
      return var2 != null && var2.unitCmd && var0.isPmc() && !var1.equals(var0.leader) && var3 != null && FLPVUnits.getUnit(var3) != FLPVRanks.Subdivision.NONE;
   }

   public static String unitCommanderName(FLPVOrgs.Org var0, FLPVRanks.Subdivision var1) {
      if (var0 == null) {
         return "";
      } else {
         for (Entry var3 : var0.members.entrySet()) {
            UUID var4 = parse((String)var3.getKey());
            if (var4 != null && isUnitCommander(var0, (String)var3.getKey()) && FLPVUnits.getUnit(var4) == var1) {
               return ((FLPVOrgs.Member)var3.getValue()).name;
            }
         }

         return "";
      }
   }

   public static int unitCount(FLPVOrgs.Org var0, FLPVRanks.Subdivision var1) {
      int var2 = 0;
      if (var0 == null) {
         return 0;
      } else {
         for (String var4 : var0.members.keySet()) {
            UUID var5 = parse(var4);
            if (var5 != null && FLPVUnits.getUnit(var5) == var1) {
               var2++;
            }
         }

         return var2;
      }
   }

   public static synchronized String setPmcRank(MinecraftServer var0, ServerPlayer var1, String var2, UUID var3, int var4) {
      FLPVOrgs.Org var5 = of(var3);
      String var6 = grantRefusal(var5, var1, var3);
      if (var6 != null) {
         return var6;
      } else {
         FLPVOrgs.Member var7 = var5.members.get(var3.toString());
         int var8 = Math.max(0, Math.min(PmcRanks.MAX, var4));
         if (var8 == Math.max(0, Math.min(PmcRanks.MAX, var7.rank))) {
            return var7.name + " уже «" + PmcRanks.name(var8) + "».";
         } else {
            var7.rank = var8;
            log(var5, var2, "выдал звание «" + PmcRanks.name(var8) + "»: " + var7.name);
            save();
            FLPVActionLog.log(var2, var7.name, "выдал звание в ЧВК", PmcRanks.name(var8));
            tell(onlineOf(var0, var3), "§6[ЧВК] §fВам выдано звание: §e" + PmcRanks.name(var8));
            return null;
         }
      }
   }

   public static synchronized String setPmcUnit(MinecraftServer var0, ServerPlayer var1, String var2, UUID var3, FLPVRanks.Subdivision var4) {
      FLPVOrgs.Org var5 = of(var3);
      String var6 = grantRefusal(var5, var1, var3);
      if (var6 != null) {
         return var6;
      } else {
         FLPVOrgs.Member var7 = var5.members.get(var3.toString());
         FLPVRanks.Subdivision var8 = FLPVRanks.Subdivision.NONE;
         FLPVRanks.Subdivision var9 = var4 == null ? var8 : var4;
         FLPVRanks.Subdivision var10 = FLPVUnits.getUnit(var3);
         if (var10 == var9) {
            return var9 == var8 ? var7.name + " и так не в подразделении." : var7.name + " уже в подразделении " + var9.getTag() + ".";
         } else {
            if (var9 == var8) {
               FLPVUnits.removeUnit(var3);
            } else {
               FLPVUnits.setUnit(var3, var9);
            }

            var7.unitCmd = false;
            log(var5, var2, var9 == var8 ? "снял с подразделения: " + var7.name : "зачислил в подразделение " + var9.getTag() + ": " + var7.name);
            save();
            FLPVActionLog.log(
               var2, var7.name, var9 == var8 ? "снял с подразделения в ЧВК" : "зачислил в подразделение в ЧВК", var9 == var8 ? var10.getTag() : var9.getTag()
            );
            ServerPlayer var11 = onlineOf(var0, var3);
            tell(
               var11,
               var9 == var8
                  ? "§6[ЧВК] §fВы сняты с подразделения."
                  : "§6[ЧВК] §fВы зачислены в подразделение: §e" + var9.getFullName() + " §7[" + var9.getTag() + "]"
            );
            if (var11 != null) {
               var11.refreshTabListName();
            }

            if (var0 != null) {
               ServerNetworkHelper.sendUnitsToAll(var0);
            }

            return null;
         }
      }
   }

   public static synchronized String setPmcUnitCommander(MinecraftServer var0, ServerPlayer var1, String var2, UUID var3, boolean var4) {
      FLPVOrgs.Org var5 = of(var3);
      String var6 = grantRefusal(var5, var1, var3);
      if (var6 != null) {
         return var6;
      } else {
         FLPVOrgs.Member var7 = var5.members.get(var3.toString());
         FLPVRanks.Subdivision var8 = FLPVUnits.getUnit(var3);
         if (var4) {
            if (var8 == FLPVRanks.Subdivision.NONE) {
               return var7.name + " не в подразделении: сначала зачислите его.";
            }

            if (isUnitCommander(var5, var3.toString())) {
               return var7.name + " уже командир подразделения " + var8.getTag() + ".";
            }

            for (Entry var10 : var5.members.entrySet()) {
               UUID var11 = parse((String)var10.getKey());
               if (var11 != null && !var11.equals(var3) && isUnitCommander(var5, (String)var10.getKey()) && FLPVUnits.getUnit(var11) == var8) {
                  ((FLPVOrgs.Member)var10.getValue()).unitCmd = false;
                  tell(onlineOf(var0, var11), "§6[ЧВК] §fВы больше не командир подразделения §e" + var8.getTag() + "§f.");
               }
            }

            var7.unitCmd = true;
         } else {
            if (!isUnitCommander(var5, var3.toString())) {
               return var7.name + " не командир подразделения.";
            }

            var7.unitCmd = false;
         }

         log(var5, var2, (var4 ? "назначил командиром подразделения " + var8.getTag() : "снял с командира подразделения " + var8.getTag()) + ": " + var7.name);
         save();
         FLPVActionLog.log(var2, var7.name, var4 ? "назначил командиром подразделения в ЧВК" : "снял с командира подразделения в ЧВК", var8.getTag());
         tell(
            onlineOf(var0, var3),
            var4
               ? "§6[ЧВК] §fВы назначены командиром подразделения §e" + var8.getTag() + "§f."
               : "§6[ЧВК] §fВы больше не командир подразделения §e" + var8.getTag() + "§f."
         );
         return null;
      }
   }

   public static synchronized String transferLeader(ServerPlayer var0, UUID var1) {
      FLPVOrgs.Org var2 = of(var0.getUUID());
      if (var2 != null && var2.isPmc()) {
         if (!var0.getUUID().toString().equals(var2.leader)) {
            return "Передать ЧВК может только командир.";
         } else {
            FLPVOrgs.Member var3 = var2.members.get(var1.toString());
            if (var3 == null) {
               return "Игрок не боец вашей ЧВК.";
            } else if (var1.equals(var0.getUUID())) {
               return "Вы и так командир.";
            } else {
               FLPVOrgs.Member var4 = var2.members.get(var0.getUUID().toString());
               if (var4 != null) {
                  var4.rank = PmcRanks.MAX;
               }

               var3.deputy = false;
               var2.leader = var1.toString();
               String var5 = var0.getGameProfile().getName();
               log(var2, var5, "передал командование: " + var3.name);
               save();
               FLPVActionLog.log(var5, var3.name, "передал ЧВК", var2.name);
               broadcast(var0.server, var2, "§6[ЧВК] §e" + var5 + " §7передал командование бойцу §e" + var3.name + "§7.");
               return null;
            }
         }
      } else {
         return "Вы не состоите в ЧВК.";
      }
   }

   public static boolean noLimits(UUID var0) {
      return isMemberOf(var0, "pmc") || isMemberOf(var0, "sso") || general(var0);
   }

   public static boolean general(UUID var0) {
      if (var0 == null) {
         return false;
      } else {
         FLPVTeam var1 = FLPVTeams.teamOf(var0);
         return var1 != null && var1.isPlayable() && FLPVCommandRoles.isGeneral(var0, var1);
      }
   }

   public static boolean ssoRights(UUID var0) {
      return ssoMember(var0) || general(var0);
   }

   public static boolean ssoMember(UUID var0) {
      return isMemberOf(var0, "sso");
   }

   public static double crateMultiplier(UUID var0) {
      return !isMemberOf(var0, "pmc") && !isMemberOf(var0, "sso") ? 1.0 : 1.5;
   }

   public static boolean unitFree(UUID var0) {
      return of(var0) != null || general(var0);
   }

   public static boolean isMemberOf(UUID var0, String var1) {
      FLPVOrgs.Org var2 = of(var0);
      return var2 != null && var2.type.equals(var1);
   }

   public static int maxRecruits(FLPVOrgs.Org var0) {
      return var0.isPmc() ? config().pmcRecruits : config().ssoRecruits;
   }

   public static int payday(FLPVOrgs.Org var0) {
      return var0.isPmc() ? config().pmcPayday : config().ssoPayday;
   }

   private static FLPVUserDataManager.UserData data(UUID var0, String var1) {
      return FLPVUserDataManager.getUserData(var0, var1);
   }

   private static String nameOf(UUID var0, FLPVOrgs.Org var1) {
      FLPVOrgs.Member var2 = var1 == null ? null : var1.members.get(var0.toString());
      if (var2 != null && !var2.name.isEmpty()) {
         return var2.name;
      } else {
         String var3 = FLPVPlayerIds.nameOf(var0);
         return var3 == null ? var0.toString().substring(0, 8) : var3;
      }
   }

   public static String cleanName(String var0) {
      if (var0 == null) {
         return "";
      } else {
         StringBuilder var1 = new StringBuilder();

         for (char var5 : var0.toCharArray()) {
            if (var5 != 167 && var5 != '&' && var5 >= ' ' && var5 != 127) {
               var1.append(var5);
            }
         }

         return var1.toString().trim().replaceAll("\\s+", " ");
      }
   }

   public static synchronized String nameProblem(String var0, FLPVOrgs.Org var1) {
      if (var0 != null && var0.length() >= 3) {
         if (var0.length() > 24) {
            return "Название: не длиннее 24 символов.";
         } else {
            for (char var5 : var0.toCharArray()) {
               boolean var6 = Character.isLetterOrDigit(var5)
                  || var5 == ' '
                  || var5 == '-'
                  || var5 == '_'
                  || var5 == '.'
                  || var5 == 171
                  || var5 == 187
                  || var5 == '"'
                  || var5 == '\'';
               if (!var6) {
                  return "В названии только буквы, цифры, пробел и - _ .";
               }
            }

            FLPVOrgs.Org var7 = byName(var0);
            return var7 != null && var7 != var1 ? "Организация с таким названием уже есть." : null;
         }
      } else {
         return "Название: от 3 до 24 символов.";
      }
   }

   public static String cleanFlag(String var0) {
      return var0 != null && var0.matches("[a-z0-9_]{1,16}") && !"custom".equals(var0) ? var0 : "f01";
   }

   public static synchronized void income(FLPVOrgs.Org var0, String var1, long var2, int var4, String var5) {
      if (var0 != null && (var2 > 0L || var4 > 0)) {
         var4 = pmcMaterials(var0, var4);
         var0.dollars = Math.min(2000000000L, var0.dollars + Math.max(0L, var2));
         var0.materials = var0.materials + Math.max(0, var4);
         log(var0, var1, var5 + ": +" + var2 + " $, +" + var4 + " троф.");
         saveState();
      }
   }

   static void log(FLPVOrgs.Org var0, String var1, String var2) {
      FLPVOrgs.LogLine var3 = new FLPVOrgs.LogLine();
      var3.ts = System.currentTimeMillis();
      var3.who = var1 == null ? "" : var1;
      var3.text = var2;
      var0.log.add(var3);

      while (var0.log.size() > 80) {
         var0.log.remove(0);
      }
   }

   private static void tell(ServerPlayer var0, String var1) {
      if (var0 != null) {
         var0.sendSystemMessage(Component.literal(var1));
      }
   }

   private static List<ServerPlayer> online(MinecraftServer var0, FLPVOrgs.Org var1) {
      ArrayList var2 = new ArrayList();
      if (var0 == null) {
         return var2;
      } else {
         for (String var4 : var1.members.keySet()) {
            UUID var5 = parse(var4);
            ServerPlayer var6 = var5 == null ? null : var0.getPlayerList().getPlayer(var5);
            if (var6 != null) {
               var2.add(var6);
            }
         }

         return var2;
      }
   }

   public static void broadcast(MinecraftServer var0, FLPVOrgs.Org var1, String var2) {
      for (ServerPlayer var4 : online(var0, var1)) {
         tell(var4, var2);
      }
   }

   private static String sideLabel(FLPVOrgs.Org var0) {
      FLPVTeam var1 = var0.side();
      return var1.isPlayable() ? var1.label() : "";
   }

   public static boolean mayFound(ServerPlayer var0, String var1) {
      FLPVUserDataManager.UserData var2 = data(var0.getUUID(), var0.getGameProfile().getName());
      if (var2 == null) {
         return false;
      } else if (of(var0.getUUID()) != null) {
         return false;
      } else {
         return "pmc".equals(var1) ? var2.pmc : "sso".equals(var1) && var2.elite;
      }
   }

   public static synchronized String create(ServerPlayer var0, String var1, String var2, String var3) {
      return create(var0, var1, var2, var3, null);
   }

   public static synchronized String create(ServerPlayer var0, String var1, String var2, String var3, byte[] var4) {
      if (!"pmc".equals(var1) && !"sso".equals(var1)) {
         return "Неизвестный тип организации.";
      } else if (of(var0.getUUID()) != null) {
         return "Вы уже состоите в организации.";
      } else {
         FLPVUserDataManager.UserData var5 = data(var0.getUUID(), var0.getGameProfile().getName());
         if (var5 == null) {
            return "Данные игрока недоступны.";
         } else {
            boolean var6 = "pmc".equals(var1) ? var5.pmc : var5.elite;
            if (!var6 && !var0.hasPermissions(2)) {
               return "pmc".equals(var1) ? "ЧВК не куплено: «Маркет»." : "ССО не куплено: «Маркет».";
            } else {
               String var7 = cleanName(var2);
               String var8 = nameProblem(var7, null);
               if (var8 != null) {
                  return var8;
               } else {
                  FLPVTeam var9 = FLPVTeams.teamOf(var0);
                  if ("sso".equals(var1) && !var9.isPlayable()) {
                     return "ССО подчинено фракции: сначала вступите в красную или синюю сторону.";
                  } else {
                     boolean var10 = "custom".equals(var3) && OrgFlag.valid(var4);
                     FLPVOrgs.Org var11 = found(
                        var0.getUUID(), var0.getGameProfile().getName(), var1, var7, var10 ? "custom" : cleanFlag(var3), "sso".equals(var1) ? var9.configName() : ""
                     );
                     if (var10) {
                        var11.flagData = OrgFlag.encode(var4);
                        save();
                     }

                     giveBlankPatch(var0, var11);
                     FLPVPmcFaction.changed(var0);
                     FLPVActionLog.log(var0.getGameProfile().getName(), var11.name, "основал " + var11.tag());
                     tell(
                        var0,
                        "§6["
                           + var11.tag()
                           + "] §fОрганизация §e"
                           + var11.name
                           + " §fсоздана. Приглашать бойцов можно через радиальное меню, нашивку нарисуйте в приложении."
                     );
                     applyRuntime(var0);
                     return null;
                  }
               }
            }
         }
      }
   }

   private static FLPVOrgs.Org found(UUID var0, String var1, String var2, String var3, String var4, String var5) {
      FLPVOrgs.State var6 = state();
      FLPVOrgs.Org var7 = new FLPVOrgs.Org();
      boolean var8 = "pmc".equals(var2) && isGreeceName(var3) && byId("o900") == null;
      boolean var9 = "sso".equals(var2) && isAlfaName(var3) && byId("o901") == null;
      var7.id = var8 ? "o900" : (var9 ? "o901" : "o" + var6.next++);
      var7.type = var2;
      var7.name = var3;
      var7.flag = var8 ? "svoboda" : (var9 ? "alfa" : var4);
      var7.faction = var5;
      var7.leader = var0.toString();
      var7.created = System.currentTimeMillis();
      FLPVOrgs.Member var10 = new FLPVOrgs.Member();
      var10.name = var1 == null ? "" : var1;
      var10.joined = var7.created;
      var10.lastPay = var7.created;
      var7.members.put(var0.toString(), var10);
      log(var7, var1, "основал организацию");
      var6.orgs.add(var7);
      BY_MEMBER.put(var0, var7);
      save();
      return var7;
   }

   private static void giveBlankPatch(ServerPlayer var0, FLPVOrgs.Org var1) {
      if (var1.patchId.isEmpty()) {
         var1.patchId = "custom_patch_org" + Long.toString(System.currentTimeMillis(), 36) + (int)(Math.random() * 900.0 + 100.0);
         save();
      }

      FLPVUserDataManager.UserData var2 = data(var0.getUUID(), var0.getGameProfile().getName());
      if (var2 != null) {
         synchronized (FLPVUserDataManager.class) {
            boolean var4 = false;

            for (FLPVUserDataManager.ItemData var6 : var2.inventory) {
               if (var1.patchId.equals(var6.patchId)) {
                  var4 = true;
               }
            }

            if (!var4) {
               var2.inventory
                  .add(new FLPVUserDataManager.ItemData("Нашивка " + var1.tag() + " «" + var1.name + "» (пустая)", "COVERT", "Патч", var1.patchId, null, 1));
            }

            FLPVUserDataManager.saveUserData(var0.getGameProfile().getName(), var2);
         }

         FLPVUserDataManager.triggerSync(var0);
      }
   }

   public static synchronized String invite(ServerPlayer var0, ServerPlayer var1) {
      FLPVOrgs.Org var2 = of(var0.getUUID());
      if (var2 == null || !var2.commands(var0.getUUID().toString())) {
         return "Приглашать может только командир ЧВК/ССО или его зам.";
      } else if (var1 == var0) {
         return "Себя приглашать не нужно.";
      } else if (of(var1.getUUID()) != null) {
         return "Игрок уже состоит в ЧВК или ССО.";
      } else if (var2.recruits() >= maxRecruits(var2)) {
         return "Набор заполнен: " + var2.recruits() + " из " + maxRecruits(var2) + ".";
      } else if (!var2.isPmc() && FLPVTeams.teamOf(var1) != var2.side()) {
         return "ССО подчинено фракции «" + sideLabel(var2) + "»: приглашать можно только её бойцов.";
      } else {
         FLPVServerInteractionHandler.registerOffer(var0, var1, 19);
         FLPVNetwork.CHANNEL
            .send(
               PacketDistributor.PLAYER.with(() -> var1),
               new FLPVIncomingOfferPacket(
                  var0.getId(),
                  var0.getGameProfile().getName(),
                  19,
                  "§b" + var0.getGameProfile().getName() + " §fзовёт вас в " + var2.tag() + " §e" + var2.name + (var2.isPmc() ? "" : " §7(" + sideLabel(var2) + ")")
               )
            );
         FLPVActionLog.log(var0.getGameProfile().getName(), var1.getGameProfile().getName(), "пригласил в " + var2.tag(), var2.name);
         return null;
      }
   }

   public static synchronized void acceptInvite(ServerPlayer var0, ServerPlayer var1) {
      FLPVOrgs.Org var2 = of(var0.getUUID());
      if (var2 != null && var2.commands(var0.getUUID().toString())) {
         String var3 = join(var2, var1, false);
         if (var3 != null) {
            tell(var1, "§c[" + var2.tag() + "] " + var3);
            tell(var0, "§c[" + var2.tag() + "] " + var3);
         }
      } else {
         tell(var1, "§c[Организация] Приглашение уже недействительно.");
      }
   }

   public static synchronized String join(FLPVOrgs.Org var0, ServerPlayer var1, boolean var2) {
      if (of(var1.getUUID()) != null) {
         return "Игрок уже состоит в ЧВК или ССО.";
      } else if (var0.recruits() >= maxRecruits(var0)) {
         return "Набор заполнен: " + var0.recruits() + " из " + maxRecruits(var0) + ".";
      } else {
         if (!var0.isPmc()) {
            FLPVTeam var3 = var0.side();
            if (FLPVTeams.teamOf(var1) != var3) {
               if (!var2) {
                  return "ССО подчинено фракции «" + sideLabel(var0) + "»: приглашать можно только её бойцов.";
               }

               FLPVServerEvents.changeTeam(var1, var3);
            }
         }

         long var6 = System.currentTimeMillis();
         FLPVOrgs.Member var5 = new FLPVOrgs.Member();
         var5.name = var1.getGameProfile().getName();
         var5.joined = var6;
         var5.lastPay = var6;
         var0.members.put(var1.getUUID().toString(), var5);
         BY_MEMBER.put(var1.getUUID(), var0);
         FLPVServiceRecord.add(var1.getUUID(), var0.isPmc() ? "Зачислен: ЧВК «" + var0.name + "»" : "Переведён: ССО");
         log(var0, var5.name, "вступил");
         save();
         if (var0.painted) {
            givePatch(var1, var0);
         }

         applyRuntime(var1);
         FLPVPmcFaction.changed(var1);
         FLPVActionLog.log(var5.name, var0.name, "вступил в " + var0.tag());
         tell(
            var1,
            "§6["
               + var0.tag()
               + "] §fВы вступили в §e"
               + var0.name
               + "§f. Бонусы организации действуют: "
               + (var0.isPmc() ? "без ограничений по подразделению, нашивка, payday." : "без ограничений, нашивка, payday.")
         );
         broadcast(var1.server, var0, "§6[" + var0.tag() + "] §e" + var5.name + " §fвступил в организацию.");
         return null;
      }
   }

   private static void givePatch(ServerPlayer var0, FLPVOrgs.Org var1) {
      FLPVUserDataManager.UserData var2 = data(var0.getUUID(), var0.getGameProfile().getName());
      if (var2 != null && !var1.patchId.isEmpty()) {
         boolean var3;
         synchronized (FLPVUserDataManager.class) {
            boolean var5 = false;

            for (FLPVUserDataManager.ItemData var7 : var2.inventory) {
               if (var1.patchId.equals(var7.patchId)) {
                  var5 = true;
               }
            }

            if (!var5) {
               FLPVUserDataManager.ItemData var10 = new FLPVUserDataManager.ItemData(
                  "Нашивка " + var1.tag() + " «" + var1.name + "»", "COVERT", "Патч", var1.patchId, null, 1
               );
               var10.painted = true;
               var2.inventory.add(var10);
            }

            var3 = var2.equippedPatch == null || var2.equippedPatch.isEmpty();
            FLPVUserDataManager.saveUserData(var0.getGameProfile().getName(), var2);
         }

         sendPatchPicture(var0, var1);
         FLPVUserDataManager.triggerSync(var0);
         if (var3) {
            FLPVDonate.equip(var0, var1.patchId);
         }
      }
   }

   private static void takePatchBack(UUID var0, String var1, FLPVOrgs.Org var2, MinecraftServer var3) {
      if (!var2.patchId.isEmpty()) {
         FLPVUserDataManager.UserData var4 = data(var0, var1);
         if (var4 != null) {
            synchronized (FLPVUserDataManager.class) {
               var4.inventory.removeIf(var1x -> var2.patchId.equals(var1x.patchId));
               if (var2.patchId.equals(var4.equippedPatch)) {
                  var4.equippedPatch = "";
                  FLPVServerEvents.EQUIPPED_PATCHES.remove(var0);
               }

               FLPVUserDataManager.saveUserData(var1, var4);
            }

            ServerPlayer var8 = var3 == null ? null : var3.getPlayerList().getPlayer(var0);
            if (var8 != null) {
               FLPVUserDataManager.triggerSync(var8);
            }
         }
      }
   }

   public static void sendPatchPicture(ServerPlayer var0, FLPVOrgs.Org var1) {
      if (var1.painted && !var1.patchId.isEmpty()) {
         try {
            File var2 = new File("config/flpv/custom_patches/" + var1.patchId + ".png");
            if (!var2.exists()) {
               return;
            }

            byte[] var3 = Files.readAllBytes(var2.toPath());
            UUID var4 = var1.leaderId() == null ? var0.getUUID() : var1.leaderId();
            FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var0), new SyncCustomPatchS2CPacket(var4, var1.patchId, var3));
         } catch (Throwable var5) {
            FLPV.LOGGER.warn("Org patch picture {} was not sent: {}", var1.patchId, var5.toString());
         }
      }
   }

   public static boolean mayPaint(ServerPlayer var0, String var1) {
      for (FLPVOrgs.Org var3 : state().orgs) {
         if (var1 != null && var1.equals(var3.patchId)) {
            return var0.getUUID().toString().equals(var3.leader) && !var3.painted;
         }
      }

      return true;
   }

   public static synchronized void patchPainted(ServerPlayer var0, String var1) {
      FLPVOrgs.Org var2 = of(var0.getUUID());
      if (var2 != null && !var2.patchId.isEmpty() && var2.patchId.equals(var1) && var0.getUUID().toString().equals(var2.leader)) {
         var2.painted = true;
         log(var2, var0.getGameProfile().getName(), "нарисовал нашивку организации");
         save();

         for (ServerPlayer var4 : online(var0.server, var2)) {
            if (var4 != var0) {
               givePatch(var4, var2);
            }
         }

         tell(var0, "§6[" + var2.tag() + "] §fНашивка готова: все бойцы организации получили её.");
      }
   }

   public static synchronized String leave(ServerPlayer var0) {
      FLPVOrgs.Org var1 = of(var0.getUUID());
      if (var1 == null) {
         return "Вы не состоите в организации.";
      } else if (var0.getUUID().toString().equals(var1.leader)) {
         return "Командир не может уйти: передайте организацию или распустите её.";
      } else {
         removeMember(var1, var0.getUUID(), var0.getGameProfile().getName(), var0.server, "покинул организацию");
         tell(var0, "§6[" + var1.tag() + "] §fВы покинули организацию §e" + var1.name + "§f.");
         return null;
      }
   }

   public static synchronized String kick(ServerPlayer var0, UUID var1) {
      FLPVOrgs.Org var2 = of(var0.getUUID());
      if (var2 != null && var2.commands(var0.getUUID().toString())) {
         if (!var0.getUUID().toString().equals(var2.leader) && var2.isDeputy(var1.toString())) {
            return "Зама исключает только командир.";
         }
      } else {
         if (!var0.hasPermissions(2)) {
            return "Исключать может только командир или его зам.";
         }

         var2 = of(var1);
         if (var2 == null) {
            return "Он не состоит в организации.";
         }
      }

      return kickCore(var0.server, var0.getGameProfile().getName(), var2, var1);
   }

   public static synchronized long[] wipeAll(MinecraftServer var0, String var1) {
      long var2 = 0L;
      long var4 = 0L;
      long var6 = 0L;
      long var8 = 0L;

      for (FLPVOrgs.Org var11 : new ArrayList<>(state().orgs)) {
         var2++;
         var4 += var11.members.size();
         var6 += var11.dollars;
         var8 += var11.materials;
         var11.dollars = 0L;
         var11.materials = 0;
         var11.fromFactionDollars = 0L;
         var11.fromFactionMaterials = 0;
         String var12 = disbandCore(var0, var11, var1);
         if (var12 != null) {
            FLPV.LOGGER.warn("Orgs: wipe of {} «{}» failed: {}", new Object[]{var11.tag(), var11.name, var12});
         }
      }

      save();
      return new long[]{var2, var4, var6, var8};
   }

   public static synchronized String adminSetTreasury(FLPVOrgs.Org var0, long var1, int var3, String var4) {
      if (var0 == null) {
         return "Организации нет.";
      } else {
         long var5 = Math.max(0L, Math.min(2000000000L, var1));
         int var7 = Math.max(0, Math.min(1000000, var3));
         log(var0, var4, "казна выставлена администратором: " + var5 + " $, " + var7 + " троф.");
         var0.dollars = var5;
         var0.materials = var7;
         var0.fromFactionDollars = Math.min(var0.fromFactionDollars, var5);
         var0.fromFactionMaterials = Math.min(var0.fromFactionMaterials, var7);
         save();
         FLPVActionLog.log(var4, var0.name, "казна " + var0.tag() + " выставлена", var5 + " $, " + var7 + " троф.");
         return null;
      }
   }

   public static synchronized String adminRename(FLPVOrgs.Org var0, String var1, String var2) {
      if (var0 == null) {
         return "Организации нет.";
      } else {
         String var3 = cleanName(var1);
         String var4 = nameProblem(var3, var0);
         if (var4 != null) {
            return var4;
         } else {
            log(var0, var2, "название: " + var0.name + " → " + var3);
            FLPVActionLog.log(var2, var0.name, "переименовал " + var0.tag(), var3);
            var0.name = var3;
            save();
            return null;
         }
      }
   }

   public static synchronized String adminSetLeader(MinecraftServer var0, FLPVOrgs.Org var1, UUID var2, String var3) {
      if (var1 == null) {
         return "Организации нет.";
      } else if (var2 == null || !var1.members.containsKey(var2.toString())) {
         return "Он не состоит в этой организации.";
      } else if (var2.toString().equals(var1.leader)) {
         return null;
      } else {
         String var4 = nameOf(var2, var1);
         log(var1, var3, "командир: " + var4 + " (назначил администратор)");
         FLPVOrgs.Member var5 = var1.members.get(var2.toString());
         if (var5 != null) {
            var5.deputy = false;
         }

         var1.leader = var2.toString();
         save();
         FLPVActionLog.log(var3, var4, "назначил командиром " + var1.tag(), var1.name);
         broadcast(var0, var1, "§6[" + var1.tag() + "] §e" + var4 + " §7— новый командир.");
         return null;
      }
   }

   private static String leaveForAdmin(ServerPlayer var0) {
      FLPVOrgs.Org var1 = of(var0.getUUID());
      if (var1 == null) {
         return null;
      } else if (var0.getUUID().toString().equals(var1.leader)) {
         return "Он командир «"
            + var1.name
            + "» ("
            + var1.tag()
            + "): сначала /fp org kick "
            + var0.getGameProfile().getName()
            + " (если он один в ней, она распустится) или /fp org disband "
            + var1.name
            + ".";
      } else {
         removeMember(var1, var0.getUUID(), var0.getGameProfile().getName(), var0.server, "переведён администратором");
         return null;
      }
   }

   public static synchronized String kickAdmin(MinecraftServer var0, String var1, UUID var2) {
      FLPVOrgs.Org var3 = of(var2);
      if (var3 == null) {
         return "Он не состоит в организации.";
      } else if (var2.toString().equals(var3.leader)) {
         return var3.members.size() == 1
            ? disbandCore(var0, var3, var1)
            : "Он командир «" + var3.name + "»: исключить нельзя. Назначьте командиром другого (панель оператора) или /fp org disband " + var3.name + ".";
      } else {
         return kickCore(var0, var1, var3, var2);
      }
   }

   private static String kickCore(MinecraftServer var0, String var1, FLPVOrgs.Org var2, UUID var3) {
      if (of(var3) != var2) {
         return "Он не состоит в вашей организации.";
      } else if (var3.toString().equals(var2.leader)) {
         return "Командира исключить нельзя.";
      } else {
         String var4 = nameOf(var3, var2);
         removeMember(var2, var3, var4, var0, "исключён: " + var1);
         ServerPlayer var5 = var0.getPlayerList().getPlayer(var3);
         if (var5 != null) {
            tell(var5, "§c[" + var2.tag() + "] Вас исключили из организации §e" + var2.name + "§c.");
         }

         FLPVActionLog.log(var1, var4, "исключил из " + var2.tag(), var2.name);
         return null;
      }
   }

   private static void removeMember(FLPVOrgs.Org var0, UUID var1, String var2, MinecraftServer var3, String var4) {
      var0.members.remove(var1.toString());
      BY_MEMBER.remove(var1);
      log(var0, var2, var4);
      save();
      takePatchBack(var1, var2, var0, var3);
      ServerPlayer var5 = var3 == null ? null : var3.getPlayerList().getPlayer(var1);
      if (var5 != null) {
         applyRuntime(var5);
         FLPVPmcFaction.changed(var5);
      }

      broadcast(var3, var0, "§6[" + var0.tag() + "] §e" + var2 + " §7— " + var4 + ".");
   }

   public static synchronized String disband(ServerPlayer var0, FLPVOrgs.Org var1) {
      boolean var2 = var0.getUUID().toString().equals(var1.leader);
      return !var2 && !var0.hasPermissions(2) ? "Распустить может только командир." : disbandCore(var0.server, var1, var0.getGameProfile().getName());
   }

   public static synchronized String disbandAdmin(MinecraftServer var0, String var1, FLPVOrgs.Org var2) {
      return disbandCore(var0, var2, var1);
   }

   private static String disbandCore(MinecraftServer var0, FLPVOrgs.Org var1, String var2) {
      UUID var3 = var1.leaderId();
      ServerPlayer var4 = var3 == null ? null : var0.getPlayerList().getPlayer(var3);
      String var5 = var3 == null ? "" : nameOf(var3, var1);
      FLPVUserDataManager.UserData var6 = var3 == null ? null : data(var3, var5);
      long var7 = Math.max(0L, Math.min(var1.dollars, var1.fromFactionDollars));
      int var9 = Math.max(0, Math.min(var1.materials, var1.fromFactionMaterials));
      FLPVTeam var10 = var1.side();
      if (!var10.isPlayable()) {
         var9 = 0;
         var7 = 0;
      }

      long var11 = var1.dollars - var7;
      byte var13 = 0;
      if (var11 > 0L || var13 > 0) {
         if (var6 == null) {
            return "Нет данных командира: казну выплатить некому.";
         }

         if (var11 > room(var6)) {
            return "В казне больше долларов, чем помещается командиру: сначала снимите часть (" + var11 + " $).";
         }

         int var14 = var4 != null ? FLPVMaterials.get(var4) : Math.max(0, var6.materials);
         if (var13 > 10000 - var14) {
            return "В казне больше трофеев, чем вмещает склад командира: сначала снимите часть (" + var1.materials + ").";
         }
      }

      var1.materials = var9;

      for (String var16 : new ArrayList<>(var1.members.keySet())) {
         UUID var17 = parse(var16);
         if (var17 != null) {
            String var18 = nameOf(var17, var1);
            var1.members.remove(var16);
            BY_MEMBER.remove(var17);
            takePatchBack(var17, var18, var1, var0);
            ServerPlayer var19 = var0.getPlayerList().getPlayer(var17);
            if (var19 != null) {
               applyRuntime(var19);
               FLPVPmcFaction.changed(var19);
               tell(var19, "§c[" + var1.tag() + "] Организация §e" + var1.name + " §cраспущена.");
            }
         }
      }

      if (var7 > 0L || var9 > 0) {
         if (var7 > 0L) {
            FLPVTreasury.addDollars(var10, var7);
         }

         if (var9 > 0) {
            FLPVMaterials.addFaction(var10, var9);
         }

         var1.dollars -= var7;
         var1.materials -= var9;
         var1.fromFactionDollars = 0L;
         var1.fromFactionMaterials = 0;
         FLPVTreasury.syncTeam(var0, var10);
         FLPVActionLog.log(var2, var1.name, "казна ССО вернулась во фракцию", var7 + " $, " + var9 + " троф.");
      }

      if (var6 != null && (var1.dollars > 0L || var1.materials > 0)) {
         if (var4 != null) {
            addDollars(var4, var1.dollars, "Казна " + var1.tag());
            if (var1.materials > 0) {
               FLPVMaterials.add(var4, var1.materials);
            }

            tell(var4, "§6[" + var1.tag() + "] §fКазна выплачена вам: " + var1.dollars + " $, " + var1.materials + " троф.");
         } else {
            synchronized (FLPVUserDataManager.class) {
               FLPVBank.note(var5, "Казна " + var1.tag());
               var6.dollars = (int)(var6.dollars + var1.dollars);
               var6.materials = Math.max(0, var6.materials) + var1.materials;
               FLPVUserDataManager.saveUserData(var5, var6);
            }
         }

         FLPVActionLog.log(var2, var5, "казна выплачена командиру", var1.dollars + " $, " + var1.materials + " троф.");
      }

      state().orgs.remove(var1);
      FLPVContracts.orgGone(var1);
      FLPVPmcZones.orgGone(var1);
      save();
      FLPVActionLog.log(var2, var1.name, "распустил " + var1.tag());
      return null;
   }

   public static synchronized String rename(ServerPlayer var0, String var1) {
      FLPVOrgs.Org var2 = of(var0.getUUID());
      if (var2 != null && var0.getUUID().toString().equals(var2.leader)) {
         String var3 = cleanName(var1);
         String var4 = nameProblem(var3, var2);
         if (var4 != null) {
            return var4;
         } else {
            log(var2, var0.getGameProfile().getName(), "название: " + var2.name + " → " + var3);
            var2.name = var3;
            save();
            return null;
         }
      } else {
         return "Менять название может только командир.";
      }
   }

   public static synchronized String setFlag(ServerPlayer var0, String var1) {
      FLPVOrgs.Org var2 = of(var0.getUUID());
      if (var2 != null && var0.getUUID().toString().equals(var2.leader)) {
         if ("custom".equals(var1)) {
            if (var2.flagData.isEmpty()) {
               return "Своего флага ещё нет: сначала нарисуйте его.";
            }

            var2.flag = "custom";
         } else {
            var2.flag = cleanFlag(var1);
         }

         log(var2, var0.getGameProfile().getName(), "флаг изменён");
         save();
         return null;
      } else {
         return "Менять флаг может только командир.";
      }
   }

   public static synchronized String setCustomFlag(ServerPlayer var0, byte[] var1) {
      FLPVOrgs.Org var2 = of(var0.getUUID());
      if (var2 == null || !var0.getUUID().toString().equals(var2.leader)) {
         return "Рисовать флаг может только командир.";
      } else if (!OrgFlag.valid(var1)) {
         return "Флаг нарисован неверно.";
      } else {
         var2.flagData = OrgFlag.encode(var1);
         var2.flag = "custom";
         log(var2, var0.getGameProfile().getName(), "нарисован свой флаг");
         save();
         return null;
      }
   }

   public static synchronized String adminSet(ServerPlayer var0, String var1, String var2) {
      String var3 = cleanName(var2);
      FLPVOrgs.Org var4 = byName(var3);
      if (var4 != null) {
         if (!var4.type.equals(var1)) {
            return "«" + var4.name + "» — это " + var4.tag() + ", а не " + ("pmc".equals(var1) ? "ЧВК" : "ССО") + ".";
         } else if (of(var0.getUUID()) == var4) {
            return null;
         } else {
            String var9 = leaveForAdmin(var0);
            return var9 != null ? var9 : join(var4, var0, true);
         }
      } else {
         String var5 = leaveForAdmin(var0);
         if (var5 != null) {
            return var5;
         } else {
            String var6 = nameProblem(var3, null);
            if (var6 != null) {
               return var6;
            } else {
               FLPVTeam var7 = FLPVTeams.teamOf(var0);
               if ("sso".equals(var1) && !var7.isPlayable()) {
                  return "У игрока нет стороны: сначала /fp team set <игрок> red|blue.";
               } else {
                  FLPVOrgs.Org var8 = found(var0.getUUID(), var0.getGameProfile().getName(), var1, var3, "f01", "sso".equals(var1) ? var7.configName() : "");
                  giveBlankPatch(var0, var8);
                  applyRuntime(var0);
                  FLPVPmcFaction.changed(var0);
                  tell(
                     var0,
                     "§6["
                        + var8.tag()
                        + "] §fАдминистратор назначил вас командиром организации §e"
                        + var8.name
                        + "§f. Откройте приложение «ЧВК/ССО»: флаг, нашивка, набор."
                  );
                  return null;
               }
            }
         }
      }
   }

   private static long room(FLPVUserDataManager.UserData var0) {
      return Math.max(0L, 2147483647L - var0.dollars);
   }

   private static boolean addDollars(ServerPlayer var0, long var1, String var3) {
      if (var1 <= 0L) {
         return true;
      } else {
         FLPVUserDataManager.UserData var4 = data(var0.getUUID(), var0.getGameProfile().getName());
         if (var4 != null && var1 <= room(var4)) {
            synchronized (FLPVUserDataManager.class) {
               FLPVBank.note(var0.getGameProfile().getName(), var3);
               var4.dollars = (int)(var4.dollars + var1);
               FLPVUserDataManager.saveUserData(var0.getUUID(), var4);
            }

            FLPVUserDataManager.triggerSync(var0);
            return true;
         } else {
            return false;
         }
      }
   }

   public static synchronized String deposit(ServerPlayer var0, long var1, int var3) {
      FLPVOrgs.Org var4 = of(var0.getUUID());
      if (var4 == null) {
         return "Вы не состоите в организации.";
      } else if (!FLPVKpz.isCuffed(var0.getUUID()) && !FLPVKpz.isJailed(var0.getUUID())) {
         if (var1 >= 0L && var3 >= 0 && (var1 != 0L || var3 != 0)) {
            if (var4.dollars + var1 > 2000000000L) {
               return "Казна переполнена.";
            } else {
               FLPVUserDataManager.UserData var5 = data(var0.getUUID(), var0.getGameProfile().getName());
               if (var5 == null) {
                  return "Данные игрока недоступны.";
               } else if (var1 > var5.dollars) {
                  return "У вас нет столько долларов: " + var5.dollars + " $.";
               } else if (var3 > 0 && FLPVMaterials.get(var0) < var3) {
                  return "У вас нет столько трофеев.";
               } else {
                  if (var1 > 0L) {
                     synchronized (FLPVUserDataManager.class) {
                        FLPVBank.note(var0.getGameProfile().getName(), "Казна " + var4.tag());
                        var5.dollars -= (int)var1;
                        FLPVUserDataManager.saveUserData(var0.getUUID(), var5);
                     }

                     var4.dollars += var1;
                     FLPVUserDataManager.triggerSync(var0);
                  }

                  if (var3 > 0 && FLPVMaterials.take(var0, var3)) {
                     var4.materials += var3;
                     FLPVMaterials.sync(var0);
                  }

                  log(var4, var0.getGameProfile().getName(), "в казну: " + var1 + " $" + (var3 > 0 ? ", " + var3 + " троф." : ""));
                  save();
                  FLPVSideGoals.onOrgDeposit(var4, var1, var3);
                  return null;
               }
            }
         } else {
            return "Укажите сумму.";
         }
      } else {
         return "Задержанный (в наручниках или в КПЗ) не распоряжается деньгами.";
      }
   }

   public static synchronized String withdraw(ServerPlayer var0, long var1, int var3) {
      FLPVOrgs.Org var4 = of(var0.getUUID());
      if (var4 == null || !var0.getUUID().toString().equals(var4.leader)) {
         return "Снимать с казны может только командир.";
      } else if (FLPVKpz.isCuffed(var0.getUUID()) || FLPVKpz.isJailed(var0.getUUID())) {
         return "Задержанный (в наручниках или в КПЗ) не распоряжается деньгами.";
      } else if (var1 >= 0L && var3 >= 0 && (var1 != 0L || var3 != 0)) {
         if (FLPVUserDataManager.isProfileSyncPending(var0.getGameProfile().getName())) {
            return "Профиль ещё загружается, подождите несколько секунд.";
         } else {
            int var5 = var4.isPmc() ? FLPVBank.orgTrophiesLeft(var4.id) : Integer.MAX_VALUE;
            if (var3 > var5) {
               return var5 == 0
                  ? "Трофеи на сегодня уже сняты, лимит " + Math.max(0, FLPVBank.config().orgTrophiesPerDay) + " в сутки."
                  : "Сегодня можно снять ещё " + var5 + " троф.";
            } else if (var1 > var4.dollars) {
               return "В казне нет столько долларов: " + var4.dollars + " $.";
            } else if (var3 > var4.materials) {
               return "В казне нет столько трофеев: " + var4.materials + ".";
            } else {
               long var6 = Math.max(0L, var4.dollars - Math.max(0L, var4.fromFactionDollars));
               if (var1 > var6) {
                  return "Деньги из казны фракции идут только на снабжение. Снять можно " + var6 + " $.";
               } else {
                  FLPVUserDataManager.UserData var8 = data(var0.getUUID(), var0.getGameProfile().getName());
                  if (var8 == null) {
                     return "Данные игрока недоступны.";
                  } else if (var1 > room(var8)) {
                     return "У вас не поместится столько долларов: ещё не больше " + room(var8) + " $.";
                  } else {
                     int var9 = 10000 - FLPVMaterials.get(var0);
                     if (var3 > var9) {
                        return "Ваш склад трофеев вмещает ещё только " + Math.max(0, var9) + ".";
                     } else {
                        if (var1 > 0L && addDollars(var0, var1, "Казна " + var4.tag())) {
                           var4.dollars -= var1;
                        }

                        if (var3 > 0) {
                           int var10 = FLPVMaterials.add(var0, var3);
                           var4.materials -= var10;
                           var4.fromFactionMaterials = Math.min(var4.fromFactionMaterials, var4.materials);
                           if (var4.isPmc()) {
                              FLPVBank.orgTrophies(var4.id, var10);
                           }

                           FLPVMaterials.sync(var0);
                        }

                        FLPVSideGoals.onOrgTaken(var4, var1, var3);
                        FLPVActionLog.log(
                           var0.getGameProfile().getName(), "Казна " + var4.tag() + " «" + var4.name + "»", "снял из казны на руки", var1 + " $, " + var3 + " троф."
                        );
                        log(var4, var0.getGameProfile().getName(), "из казны: " + var1 + " $" + (var3 > 0 ? ", " + var3 + " троф." : ""));
                        save();
                        return null;
                     }
                  }
               }
            }
         }
      } else {
         return "Укажите сумму.";
      }
   }

   public static synchronized String fundSso(ServerPlayer var0, String var1, long var2, int var4) {
      if (var2 >= 0L && var4 >= 0 && (var2 != 0L || var4 != 0)) {
         if (var0.hasPermissions(2) || !FLPVKpz.isCuffed(var0.getUUID()) && !FLPVKpz.isJailed(var0.getUUID())) {
            FLPVTeam var5 = FLPVTeams.teamOf(var0);
            if (!var5.isPlayable()) {
               return "Вы не состоите во фракции.";
            } else if (!var0.hasPermissions(2) && !FLPVFactionApp.isLeader(var0)) {
               return "Переводить в казну ССО может только лидер или генерал фракции.";
            } else {
               FLPVOrgs.Org var6 = byName(var1);
               if (var6 == null || var6.isPmc()) {
                  return "ССО с таким названием нет.";
               } else if (var6.side() != var5) {
                  return "Это ССО другой фракции.";
               } else if (var6.dollars + var2 > 2000000000L || (long)var6.materials + var4 > 350000L) {
                  return "Казна ССО переполнена.";
               } else if (var2 > 0L && FLPVTreasury.dollars(var5) < var2) {
                  return "В казне фракции не хватает долларов: " + FLPVTreasury.dollars(var5) + " $.";
               } else if (var4 > 0 && FLPVMaterials.faction(var5) < var4) {
                  return "В фонде стороны не хватает трофеев: " + FLPVMaterials.faction(var5) + ".";
               } else {
                  if (var2 > 0L) {
                     FLPVTreasury.takeDollars(var5, var2);
                  }

                  if (var4 > 0) {
                     if (!FLPVMaterials.takeFaction(var5, var4)) {
                        return "В фонде стороны не хватает трофеев: " + FLPVMaterials.faction(var5) + ".";
                     }

                     FLPVTreasuryLog.record(var5, 0, FLPVTreasuryLog.Kind.TRANSFER, var0.getGameProfile().getName(), 0L, -var4, "в казну ССО «" + var6.name + "»");
                     FLPVSideGoals.onSideTaken(var5, 0L, var4);
                  }

                  var6.dollars += var2;
                  var6.materials += var4;
                  var6.fromFactionDollars += var2;
                  var6.fromFactionMaterials += var4;
                  log(var6, var0.getGameProfile().getName(), "из казны фракции: " + var2 + " $" + (var4 > 0 ? ", " + var4 + " троф." : ""));
                  save();
                  FLPVTreasury.syncTeam(var0.server, var5);
                  FLPVActionLog.log(var0.getGameProfile().getName(), var6.name, "перевёл в казну ССО", var2 + " $, " + var4 + " троф.");
                  broadcast(var0.server, var6, "§6[ССО] §fКазна пополнена из казны фракции: §a" + var2 + " $§f, §e" + var4 + " троф.");
                  return null;
               }
            }
         } else {
            return "Задержанный (в наручниках или в КПЗ) не распоряжается казной.";
         }
      } else {
         return "Укажите сумму.";
      }
   }

   public static synchronized boolean spendTreasury(String var0, long var1, int var3, String var4, String var5) {
      FLPVOrgs.Org var6 = byId(var0);
      if (var6 != null && var1 >= 0L && var3 >= 0 && var6.dollars >= var1 && var6.materials >= var3) {
         var6.dollars -= var1;
         var6.materials -= var3;
         var6.fromFactionDollars = Math.max(0L, var6.fromFactionDollars - var1);
         var6.fromFactionMaterials = Math.max(0, var6.fromFactionMaterials - var3);
         log(var6, var4, var5 + ": -" + var1 + " $" + (var3 > 0 ? ", -" + var3 + " троф." : ""));
         save();
         return true;
      } else {
         return false;
      }
   }

   public static synchronized void refundTreasury(String var0, long var1, int var3, String var4) {
      FLPVOrgs.Org var5 = byId(var0);
      if (var5 != null) {
         var5.dollars = Math.min(2000000000L, var5.dollars + Math.max(0L, var1));
         var5.materials = var5.materials + Math.max(0, var3);
         var5.fromFactionDollars = Math.min(var5.dollars, var5.fromFactionDollars + Math.max(0L, var1));
         var5.fromFactionMaterials = Math.min(var5.materials, var5.fromFactionMaterials + Math.max(0, var3));
         log(var5, "", var4 + ": " + var1 + " $" + (var3 > 0 ? ", " + var3 + " троф." : ""));
         save();
      }
   }

   public static long treasuryDollars(String var0) {
      FLPVOrgs.Org var1 = byId(var0);
      return var1 == null ? -1L : var1.dollars;
   }

   public static int treasuryMaterials(String var0) {
      FLPVOrgs.Org var1 = byId(var0);
      return var1 == null ? 0 : var1.materials;
   }

   public static synchronized void setSpawn(FLPVOrgs.Org var0, String var1, double var2, double var4, double var6, String var8) {
      if (var0 != null) {
         var0.spawnDim = var1 == null ? "" : var1;
         var0.spawnX = var2;
         var0.spawnY = var4;
         var0.spawnZ = var6;
         log(var0, var8 == null ? "" : var8, var1 == null ? "точка возрождения снята" : "точка возрождения: " + (int)var2 + " " + (int)var4 + " " + (int)var6);
         save();
      }
   }

   public static int pmcMaterials(FLPVOrgs.Org var0, int var1) {
      return var0 != null && var0.isPmc() && var1 > 0 ? (int)Math.min(2147483647L, Math.round(var1 * 1.2)) : var1;
   }

   public static synchronized void payTreasury(FLPVOrgs.Org var0, long var1, int var3, String var4) {
      payTreasury(var0, var1, pmcMaterials(var0, var3), var4, true);
   }

   public static synchronized void payTreasury(FLPVOrgs.Org var0, long var1, int var3, String var4, boolean var5) {
      var0.dollars = Math.min(2000000000L, var0.dollars + Math.max(0L, var1));
      var0.materials = var0.materials + Math.max(0, var3);
      log(var0, "", var4 + ": " + var1 + " $" + (var3 > 0 ? ", " + var3 + " троф." : ""));
      save();
   }

   public static synchronized FLPVOrgs.Stat stat(UUID var0, String var1) {
      long var2 = System.currentTimeMillis();
      FLPVOrgs.Stat var4 = STATS.get(var0);
      if (var4 != null && var2 - var4.at() < 30000L) {
         return var4;
      } else {
         int var5 = 0;
         int var6 = 0;
         int var7 = 0;

         try {
            FLPVUserDataManager.UserData var8 = data(var0, var1);
            if (var8 != null) {
               var5 = var8.kills;
               var6 = var8.deaths;
               var7 = var8.playtimeSeconds;
            }
         } catch (RuntimeException var9) {
         }

         var4 = new FLPVOrgs.Stat(var5, var6, var7, var2);
         STATS.put(var0, var4);
         return var4;
      }
   }

   public static void onTeamSet(UUID var0, FLPVTeam var1) {
      FLPVOrgs.Org var2 = of(var0);
      if (var2 != null && !var2.isPmc()) {
         synchronized (FLPVOrgs.class) {
            var2 = of(var0);
            if (var2 != null && !var2.isPmc() && var1 != var2.side()) {
               if (!var0.toString().equals(var2.leader)) {
                  String var15 = nameOf(var0, var2);
                  removeMember(var2, var0, var15, ServerLifecycleHooks.getCurrentServer(), "покинул фракцию «" + sideLabel(var2) + "», а с ней и ССО");
               } else {
                  if (var1 != null && var1.isPlayable()) {
                     FLPVTeam var4 = var2.side();
                     long var5 = Math.max(0L, Math.min(var2.dollars, var2.fromFactionDollars));
                     int var7 = Math.max(0, Math.min(var2.materials, var2.fromFactionMaterials));
                     if (var4.isPlayable() && (var5 > 0L || var7 > 0)) {
                        if (var5 > 0L) {
                           FLPVTreasury.addDollars(var4, var5);
                        }

                        if (var7 > 0) {
                           FLPVMaterials.addFaction(var4, var7);
                        }

                        var2.dollars -= var5;
                        var2.materials -= var7;
                        log(var2, nameOf(var0, var2), "казна фракции вернулась «" + var4.label() + "»: " + var5 + " $, " + var7 + " троф.");
                     }

                     var2.fromFactionDollars = 0L;
                     var2.fromFactionMaterials = 0;
                     var2.faction = var1.configName();
                     log(var2, nameOf(var0, var2), "организация перешла к фракции «" + var1.label() + "»");
                     MinecraftServer var8 = ServerLifecycleHooks.getCurrentServer();

                     for (String var10 : new ArrayList<>(var2.members.keySet())) {
                        UUID var11 = parse(var10);
                        if (var11 != null && !var11.equals(var0) && FLPVTeams.teamOf(var11) != var1) {
                           removeMember(var2, var11, nameOf(var11, var2), var8, "остался на старой стороне, а ССО перешло к «" + var1.label() + "»");
                        }
                     }

                     save();
                  }
               }
            }
         }
      }
   }

   public static void applyRuntime(ServerPlayer var0) {
      FLPVUserDataManager.UserData var1 = data(var0.getUUID(), var0.getGameProfile().getName());
      FLPVDonate.applyRuntime(var0, var1);
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END) {
         if (tagsDirty && tickCounter % 20 == 19) {
            tagsDirty = false;

            try {
               sendTagsToAll(var0.getServer());
            } catch (Throwable var4) {
               FLPV.LOGGER.warn("Orgs: tags failed: {}", var4.toString());
            }
         }

         if (tickCounter % 600 == 599) {
            FLPVOrgResearch.flush();
         }

         if (++tickCounter % 1200 == 0) {
            try {
               payday(var0.getServer(), System.currentTimeMillis());
            } catch (Throwable var3) {
               FLPV.LOGGER.warn("Orgs: payday failed: {}", var3.toString());
            }

            try {
               for (ServerPlayer var2 : new ArrayList<>(var0.getServer().getPlayerList().getPlayers())) {
                  FLPVDonate.checkTerms(var2);
               }

               expireOrganisations(var0.getServer(), System.currentTimeMillis());
            } catch (Throwable var5) {
               FLPV.LOGGER.warn("Orgs: terms failed: {}", var5.toString());
            }
         }
      }
   }

   public static synchronized int expireOrganisations(MinecraftServer var0, long var1) {
      if (var0 == null) {
         return 0;
      } else {
         int var3 = 0;

         for (FLPVOrgs.Org var5 : new ArrayList<>(state().orgs)) {
            UUID var6 = var5.leaderId();
            if (var6 != null) {
               FLPVUserDataManager.UserData var7 = data(var6, nameOf(var6, var5));
               if (var7 != null) {
                  if (!FLPVDonate.expire(var7, var1).isEmpty()) {
                     FLPVUserDataManager.saveUserData(var6, var7);
                  }

                  long var8 = FLPVDonate.disbandAt(var7, var5.type);
                  if (var8 > 0L && var1 > var8) {
                     String var10 = disbandCore(var0, var5, "Донат: срок вышел");
                     if (var10 == null) {
                        var3++;
                        FLPV.LOGGER.info("Orgs: {} «{}» disbanded: the donate term is over", var5.tag(), var5.name);
                     } else {
                        FLPV.LOGGER.warn("Orgs: {} «{}» not disbanded yet: {}", new Object[]{var5.tag(), var5.name, var10});
                     }
                  }
               }
            }
         }

         return var3;
      }
   }

   @SubscribeEvent
   public static void onServerStarted(ServerStartedEvent var0) {
      try {
         config();
         state();
      } catch (Throwable var2) {
         FLPV.LOGGER.warn("Orgs: warm-up failed: {}", var2.toString());
      }
   }

   public static synchronized int payday(MinecraftServer var0, long var1) {
      if (var0 == null) {
         return 0;
      } else {
         long var3 = config().paydayHours * 3600000L;
         int var5 = 0;

         for (FLPVOrgs.Org var7 : new ArrayList<>(state().orgs)) {
            int var8 = payday(var7);
            if (var8 > 0) {
               boolean var9 = false;

               for (Entry var11 : var7.members.entrySet()) {
                  UUID var12 = parse((String)var11.getKey());
                  ServerPlayer var13 = var12 == null ? null : var0.getPlayerList().getPlayer(var12);
                  if (var13 != null) {
                     FLPVOrgs.Member var14 = (FLPVOrgs.Member)var11.getValue();
                     if (var14.lastPay <= 0L) {
                        var14.lastPay = var1;
                        var9 = true;
                     } else if (var1 - var14.lastPay >= var3 && addDollars(var13, var8, "Payday " + var7.tag())) {
                        var14.lastPay = var1;
                        var9 = true;
                        var5++;
                        tell(var13, "§6[Payday] §fВыплата " + var7.tag() + " «" + var7.name + "»: §a+" + var8 + " $");
                        FLPVActionLog.log(
                           FLPVLogTypes.Type.ORG_PAYDAY,
                           var7.name,
                           var13.getGameProfile().getName(),
                           "Организация «" + var7.name + "» (" + var7.tag() + ") выплатила игроку " + var13.getGameProfile().getName() + " PayDay " + var8 + " $.",
                           var8,
                           "$"
                        );
                     }
                  }
               }

               if (var9) {
                  save();
               }
            }
         }

         return var5;
      }
   }

   public static synchronized int payNow(MinecraftServer var0) {
      long var1 = System.currentTimeMillis();

      for (FLPVOrgs.Org var4 : state().orgs) {
         for (Entry var6 : var4.members.entrySet()) {
            UUID var7 = parse((String)var6.getKey());
            if (var7 != null && var0 != null && var0.getPlayerList().getPlayer(var7) != null) {
               ((FLPVOrgs.Member)var6.getValue()).lastPay = 1L;
            }
         }
      }

      return payday(var0, var1);
   }

   public static synchronized long nextPayday(FLPVOrgs.Org var0, UUID var1) {
      FLPVOrgs.Member var2 = var0.members.get(var1.toString());
      if (var2 == null) {
         return 0L;
      } else {
         long var3 = config().paydayHours * 3600000L;
         return Math.max(0L, var2.lastPay + var3 - System.currentTimeMillis());
      }
   }

   public static void sendTagsTo(ServerPlayer var0) {
      MinecraftServer var1 = var0.server;
      ArrayList var2 = new ArrayList();
      LinkedHashMap var3 = new LinkedHashMap();

      for (ServerPlayer var5 : var1.getPlayerList().getPlayers()) {
         FLPVOrgs.Org var6 = of(var5.getUUID());
         if (var6 != null) {
            var3.put(var5.getUUID(), var6);
            if (!var2.contains(var6)) {
               var2.add(var6);
            }
         }
      }

      FLPVApps.send(var0, "org", 4, var2x -> {
         var2x.writeVarInt(var2.size());

         for (FLPVOrgs.Org var4 : (List<FLPVOrgs.Org>)var2) {
            var2x.writeUtf(var4.id, 16);
            var2x.writeUtf(var4.type, 8);
            var2x.writeUtf(var4.name, 40);
            var2x.writeUtf(var4.flag, 16);
            var2x.writeByteArray("custom".equals(var4.flag) ? OrgFlag.decode(var4.flagData) : new byte[0]);
         }

         var2x.writeVarInt(var3.size());

         for (Entry<UUID, FLPVOrgs.Org> var6x : ((Map<UUID, FLPVOrgs.Org>)var3).entrySet()) {
            var2x.writeUUID((UUID)var6x.getKey());
            var2x.writeUtf(((FLPVOrgs.Org)var6x.getValue()).id, 16);
         }
      });
   }

   public static void sendTagsToAll(MinecraftServer var0) {
      for (ServerPlayer var2 : var0.getPlayerList().getPlayers()) {
         sendTagsTo(var2);
      }
   }

   @SubscribeEvent
   public static void onLogin(PlayerLoggedInEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         try {
            synchronized (FLPVOrgs.class) {
               FLPVOrgs.Org var3 = of(var1.getUUID());
               if (var3 != null) {
                  FLPVOrgs.Member var4 = var3.members.get(var1.getUUID().toString());
                  String var5 = var1.getGameProfile().getName();
                  if (var4 != null && !var5.equals(var4.name)) {
                     var4.name = var5;
                     save();
                  }

                  if (var3.painted) {
                     FLPVUserDataManager.UserData var6 = data(var1.getUUID(), var5);
                     boolean var7 = false;
                     if (var6 != null) {
                        for (FLPVUserDataManager.ItemData var9 : var6.inventory) {
                           if (var3.patchId.equals(var9.patchId)) {
                              var7 = true;
                           }
                        }
                     }

                     if (!var7) {
                        givePatch(var1, var3);
                     }
                  }
               }

               for (FLPVOrgs.Org var15 : state().orgs) {
                  if (var15.painted && var15 != var3) {
                     sendPatchPicture(var1, var15);
                  }
               }
            }

            applyRuntime(var1);
            sendTagsTo(var1);
            tagsDirty = true;
         } catch (Throwable var12) {
            FLPV.LOGGER.warn("Orgs: login of {} failed: {}", var1.getGameProfile().getName(), var12.toString());
         }
      }
   }

   public static String describe(FLPVOrgs.Org var0) {
      UUID var1 = var0.leaderId();
      return "§7- §e"
         + var0.name
         + " §7("
         + var0.tag()
         + (var0.isPmc() ? "" : ", " + sideLabel(var0))
         + "): командир §f"
         + (var1 == null ? "?" : nameOf(var1, var0))
         + "§7, бойцов §f"
         + var0.recruits()
         + "/"
         + maxRecruits(var0)
         + "§7, казна §a"
         + var0.dollars
         + " $§7, §f"
         + var0.materials
         + " троф.";
   }

   public static String lowerType(String var0) {
      String var1 = var0 == null ? "" : var0.toLowerCase(Locale.ROOT);

      return switch (var1) {
         case "чвк", "chvk", "pmc" -> "pmc";
         case "ссо", "sso" -> "sso";
         default -> "";
      };
   }

   public static final class Config {
      public int pmcRecruits = 12;
      public int ssoRecruits = 8;
      public int version;
      public int pmcPayday = 0;
      public int ssoPayday = 0;
      public int paydayHours = 720;
   }

   public static final class LogLine {
      public long ts;
      public String who = "";
      public String text = "";
   }

   public static final class Member {
      public String name = "";
      public long joined;
      public long lastPay;
      public int rank;
      public boolean deputy;
      public boolean unitCmd;
   }

   public static final class Org {
      public String id = "";
      public String type = "pmc";
      public String name = "";
      public String flag = "f01";
      public String flagData = "";
      public double points;
      public List<String> unlocked = new ArrayList<>();
      public String faction = "";
      public String leader = "";
      public long created;
      public long dollars;
      public long fromFactionDollars;
      public int fromFactionMaterials;
      public int materials;
      public String patchId = "";
      public boolean painted;
      public String spawnDim = "";
      public double spawnX;
      public double spawnY;
      public double spawnZ;
      public Map<String, FLPVOrgs.Member> members = new LinkedHashMap<>();
      public List<FLPVOrgs.LogLine> log = new ArrayList<>();

      public boolean isPmc() {
         return "pmc".equals(this.type);
      }

      public UUID leaderId() {
         return FLPVOrgs.parse(this.leader);
      }

      public boolean isDeputy(String var1) {
         if (var1 != null && !var1.equals(this.leader)) {
            FLPVOrgs.Member var2 = this.members.get(var1);
            return var2 != null && var2.deputy;
         } else {
            return false;
         }
      }

      public boolean commands(String var1) {
         return var1 != null && (var1.equals(this.leader) || this.isDeputy(var1));
      }

      public int deputies() {
         int var1 = 0;

         for (String var3 : this.members.keySet()) {
            if (this.isDeputy(var3)) {
               var1++;
            }
         }

         return var1;
      }

      public String tag() {
         return this.isPmc() ? "ЧВК" : "ССО";
      }

      public int recruits() {
         return Math.max(0, this.members.size() - 1);
      }

      public FLPVTeam side() {
         return this.faction != null && !this.faction.isEmpty() ? FLPVTeam.parse(this.faction) : FLPVTeam.NONE;
      }
   }

   public record Stat(int kills, int deaths, int seconds, long at) {
   }

   private static final class State {
      int next = 1;
      List<FLPVOrgs.Org> orgs = new CopyOnWriteArrayList<>();
   }
}
