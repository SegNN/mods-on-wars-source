package com.flpv.client.kpk.app;

import com.flpv.client.kpk.TabletAccess;
import com.flpv.client.org.OrgTags;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.network.FriendlyByteBuf;

public final class OrgState {
   static boolean known;
   static boolean has;
   static boolean canPmc;
   static boolean canSso;
   static String sideLabel = "";
   static String id = "";
   static String type = "";
   static String name = "";
   static String flag = "f01";
   static String factionLabel = "";
   static String leaderName = "";
   static String patchId = "";
   static byte[] flagData = new byte[0];
   static boolean leader;
   static boolean painted;
   static boolean deputy;
   static final Set<String> DEPUTIES = new HashSet<>();
   static final Set<String> UNIT_CMDS = new HashSet<>();
   static long dollars;
   static long nextPay;
   static int materials;
   static int recruits;
   static int max;
   static int payday;
   static int paydayHours;
   static final List<OrgState.Member> MEMBERS = new ArrayList<>();
   static final List<OrgState.Line> LOG = new ArrayList<>();
   static boolean researchKnown;
   static String result = "";
   static boolean resultOk;
   static boolean resultFresh;
   static long resultAt;
   static boolean cKnown;
   static boolean cVisible;
   static boolean canOrder;
   static boolean pmcLeader;
   static int takenCount;
   static int takenMax = 3;
   static long facDollars;
   static int facMaterials;
   static final List<OrgState.Contract> CONTRACTS = new ArrayList<>();
   static boolean unitsKnown;
   static String unitsSide = "";
   static final List<OrgState.UnitRow> UNITS = new ArrayList<>();
   private static final List<OrgState.PmcZone> ZONES = new ArrayList<>();

   public static List<OrgState.PmcZone> zones() {
      return ZONES;
   }

   private OrgState() {
   }

   public static boolean pmc() {
      return "pmc".equals(type);
   }

   public static String tag() {
      return pmc() ? "ЧВК" : "ССО";
   }

   public static boolean canInvite() {
      return has && (leader || deputy) && recruits < max;
   }

   public static boolean isPmcLeader() {
      return has && (leader || deputy) && pmc();
   }

   static boolean isUnitCmdRow(String var0) {
      return UNIT_CMDS.contains(var0);
   }

   static boolean isDeputyRow(String var0) {
      return DEPUTIES.contains(var0);
   }

   public static String orgTag() {
      return pmc() ? "ЧВК" : "ССО";
   }

   public static void reset() {
      known = false;
      cKnown = false;
   }

   public static void clear() {
      reset();
      deputy = false;
      pmcLeader = false;
      canOrder = false;
      cVisible = false;
      painted = false;
      leader = false;
      canSso = false;
      canPmc = false;
      has = false;
      DEPUTIES.clear();
      UNIT_CMDS.clear();
      MEMBERS.clear();
      LOG.clear();
      CONTRACTS.clear();
      UNITS.clear();
      ZONES.clear();
      unitsKnown = false;
      sideLabel = "";
      patchId = "";
      leaderName = "";
      factionLabel = "";
      name = "";
      type = "";
      id = "";
      flagData = new byte[0];
      researchKnown = false;
      OrgTags.clear();
   }

   public static boolean contractsVisible() {
      return cKnown && cVisible;
   }

   public static void receive(int var0, FriendlyByteBuf var1) {
      switch (var0) {
         case 1:
            boolean var10 = var1.readBoolean();
            if (!var10) {
               boolean var14 = var1.readBoolean();
               boolean var16 = var1.readBoolean();
               String var18 = var1.readUtf(40);
               has = false;
               canPmc = var14;
               canSso = var16;
               sideLabel = var18;
               MEMBERS.clear();
               LOG.clear();
               patchId = "";
               leaderName = "";
               factionLabel = "";
               name = "";
               type = "";
               id = "";
               leader = false;
               deputy = false;
               DEPUTIES.clear();
               UNIT_CMDS.clear();
            } else {
               has = true;
               id = var1.readUtf(16);
               type = var1.readUtf(8);
               name = var1.readUtf(40);
               flag = var1.readUtf(16);
               flagData = var1.readByteArray(512);
               factionLabel = var1.readUtf(40);
               leader = var1.readBoolean();
               leaderName = var1.readUtf(32);
               dollars = var1.readLong();
               materials = var1.readInt();
               recruits = var1.readInt();
               max = var1.readInt();
               payday = var1.readInt();
               nextPay = var1.readLong();
               paydayHours = var1.readInt();
               patchId = var1.readUtf(64);
               painted = var1.readBoolean();
               int var13 = Math.min(var1.readVarInt(), 60);
               MEMBERS.clear();

               for (int var4 = 0; var4 < var13; var4++) {
                  MEMBERS.add(
                     new OrgState.Member(
                        var1.readUtf(40),
                        var1.readUtf(32),
                        var1.readInt(),
                        var1.readByte(),
                        var1.readByte(),
                        var1.readInt(),
                        var1.readBoolean(),
                        var1.readBoolean(),
                        var1.readInt(),
                        var1.readInt()
                     )
                  );
               }

               int var15 = Math.min(var1.readVarInt(), 60);
               LOG.clear();

               for (int var5 = 0; var5 < var15; var5++) {
                  LOG.add(new OrgState.Line(var1.readLong(), var1.readUtf(32), var1.readUtf(100)));
               }

               deputy = false;
               DEPUTIES.clear();
               UNIT_CMDS.clear();
               if (var1.isReadable()) {
                  deputy = var1.readBoolean();
                  int var17 = Math.min(var1.readVarInt(), 8);

                  for (int var6 = 0; var6 < var17; var6++) {
                     DEPUTIES.add(var1.readUtf(40));
                  }

                  if (var1.isReadable()) {
                     int var19 = Math.min(var1.readVarInt(), 12);

                     for (int var7 = 0; var7 < var19; var7++) {
                        UNIT_CMDS.add(var1.readUtf(40));
                     }
                  }
               }
            }

            known = true;
            TabletAccess.setOrg(has || canPmc || canSso);
            break;
         case 2:
            resultOk = var1.readBoolean();
            result = var1.readUtf(120);
            resultAt = System.currentTimeMillis();
            resultFresh = true;
            break;
         case 3:
            cVisible = var1.readBoolean();
            canOrder = var1.readBoolean();
            pmcLeader = var1.readBoolean();
            takenCount = var1.readInt();
            takenMax = var1.readInt();
            facDollars = var1.readLong();
            facMaterials = var1.readInt();
            int var9 = Math.min(var1.readVarInt(), 60);
            CONTRACTS.clear();

            for (int var12 = 0; var12 < var9; var12++) {
               CONTRACTS.add(
                  new OrgState.Contract(
                     var1.readInt(),
                     var1.readUtf(8),
                     var1.readUtf(40),
                     var1.readUtf(32),
                     var1.readUtf(16),
                     var1.readUtf(60),
                     var1.readUtf(200),
                     var1.readLong(),
                     var1.readInt(),
                     var1.readLong(),
                     var1.readLong(),
                     var1.readUtf(12),
                     var1.readUtf(40),
                     var1.readBoolean(),
                     var1.readBoolean()
                  )
               );
            }

            cKnown = true;
            break;
         case 4:
            OrgTags.receive(var1);
            break;
         case 5:
            ResearchState.receive(1, var1);
            ResearchState.org = true;
            researchKnown = true;
            break;
         case 6:
            unitsSide = var1.readUtf(40);
            int var8 = Math.min(var1.readUnsignedByte(), 6);
            UNITS.clear();

            for (int var11 = 0; var11 < var8; var11++) {
               UNITS.add(new OrgState.UnitRow(var1.readUnsignedByte(), var1.readUtf(32), var1.readVarInt(), var1.readLong(), var1.readInt()));
            }

            unitsKnown = true;
            break;
         case 7:
            int var2 = Math.min(var1.readVarInt(), 64);
            ZONES.clear();

            for (int var3 = 0; var3 < var2; var3++) {
               ZONES.add(
                  new OrgState.PmcZone(
                     var1.readUnsignedByte(),
                     var1.readUtf(40),
                     var1.readUtf(64),
                     var1.readDouble(),
                     var1.readDouble(),
                     var1.readDouble(),
                     var1.readDouble()
                  )
               );
            }
      }
   }

   record Contract(
      int id,
      String faction,
      String factionLabel,
      String creator,
      String kind,
      String title,
      String desc,
      long dollars,
      int materials,
      long created,
      long expires,
      String status,
      String orgName,
      boolean mineOrg,
      boolean mineSide
   ) {
   }

   record Line(long ts, String who, String text) {
   }

   record Member(String uuid, String name, int pid, int rank, int unit, int seconds, boolean online, boolean leader, int kills, int deaths) {
   }

   public record PmcZone(int kind, String org, String dim, double minX, double minZ, double maxX, double maxZ) {
   }

   record UnitRow(int id, String commander, int members, long dollars, int materials) {
   }
}
