package com.flpv.data;

import com.flpv.client.FLPVClientData;
import com.flpv.server.FLPVBuild;
import com.flpv.server.FLPVServerSupplyPoints;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.util.thread.EffectiveSide;

public record CapturePoint(
   double x, double z, char letter, CapturePoint.Owner owner, boolean capturing, int progress, CapturePoint.Owner capturingTeam, double radius, String name
) {
   public static final List<Character> BRANCH_1 = List.of('A', 'B', 'C', 'D');
   public static final List<Character> BRANCH_2 = List.of('E', 'G', 'Z', 'V');

   public CapturePoint(
      double x, double z, char letter, CapturePoint.Owner owner, boolean capturing, int progress, CapturePoint.Owner capturingTeam, double radius, String name
   ) {
      letter = normalizeLetter(letter);
      owner = owner == null ? CapturePoint.Owner.NEUTRAL : owner;
      capturingTeam = capturingTeam == null ? CapturePoint.Owner.NEUTRAL : capturingTeam;
      name = name == null ? "" : name.trim();
      this.x = x;
      this.z = z;
      this.letter = letter;
      this.owner = owner;
      this.capturing = capturing;
      this.progress = progress;
      this.capturingTeam = capturingTeam;
      this.radius = radius;
      this.name = name;
   }

   public CapturePoint(double var1, double var3, char var5, CapturePoint.Owner var6, boolean var7, int var8, CapturePoint.Owner var9, double var10) {
      this(var1, var3, var5, var6, var7, var8, var9, var10, "");
   }

   public CapturePoint(double var1, double var3, char var5, CapturePoint.Owner var6, boolean var7) {
      this(var1, var3, var5, var6, var7, 0, CapturePoint.Owner.NEUTRAL, 6.0, "");
   }

   public CapturePoint(double var1, double var3, char var5, CapturePoint.Owner var6) {
      this(var1, var3, var5, var6, false, 0, CapturePoint.Owner.NEUTRAL, 6.0, "");
   }

   public CapturePoint(double var1, double var3, char var5) {
      this(var1, var3, var5, CapturePoint.Owner.NEUTRAL, false, 0, CapturePoint.Owner.NEUTRAL, 6.0, "");
   }

   public static CapturePoint decode(FriendlyByteBuf var0) {
      double var1 = var0.readDouble();
      double var3 = var0.readDouble();
      char var5 = (char)var0.readByte();
      CapturePoint.Owner var6 = CapturePoint.Owner.byId(var0.readByte());
      boolean var7 = var0.readBoolean();
      int var8 = var0.readVarInt();
      CapturePoint.Owner var9 = CapturePoint.Owner.byId(var0.readByte());
      double var10 = var0.readDouble();
      String var12 = var0.readUtf();
      return new CapturePoint(var1, var3, var5, var6, var7, var8, var9, var10, var12);
   }

   public void encode(FriendlyByteBuf var1) {
      var1.writeDouble(this.x);
      var1.writeDouble(this.z);
      var1.writeByte(this.letter);
      var1.writeByte(this.owner.ordinal());
      var1.writeBoolean(this.capturing);
      var1.writeVarInt(this.progress);
      var1.writeByte(this.capturingTeam.ordinal());
      var1.writeDouble(this.radius);
      var1.writeUtf(this.name != null ? this.name : "");
   }

   public static char normalizeLetter(char var0) {
      return Character.toUpperCase(var0);
   }

   public static boolean isValidLetter(char var0) {
      char var1 = Character.toUpperCase(var0);
      return var1 >= 'A' && var1 <= 'Z';
   }

   public static SupplyPoint findNearestSupplyPoint(double var0, double var2, char var4, Collection<SupplyPoint> var5) {
      if (var5 != null && !var5.isEmpty()) {
         char var6 = Character.toUpperCase(var4);

         for (SupplyPoint var8 : var5) {
            if (Character.toUpperCase(var8.letter()) == var6) {
               return var8;
            }
         }

         SupplyPoint var18 = null;
         double var19 = Double.MAX_VALUE;

         for (SupplyPoint var11 : var5) {
            double var12 = var11.x() - var0;
            double var14 = var11.z() - var2;
            double var16 = var12 * var12 + var14 * var14;
            if (var16 < var19) {
               var19 = var16;
               var18 = var11;
            }
         }

         return var18;
      } else {
         return null;
      }
   }

   public static List<SupplyPoint> getCurrentSupplyPoints() {
      if (FMLEnvironment.dist != Dist.DEDICATED_SERVER && !EffectiveSide.get().isServer()) {
         try {
            return FLPVClientData.supplyPoints();
         } catch (Throwable var1) {
            return Collections.emptyList();
         }
      } else {
         return FLPVServerSupplyPoints.all();
      }
   }

   public static boolean isCaptureableBy(CapturePoint var0, CapturePoint.Owner var1, Collection<CapturePoint> var2) {
      if (var1 == CapturePoint.Owner.NEUTRAL) {
         return false;
      } else {
         char var3 = Character.toUpperCase(var0.letter());
         ArrayList<CapturePoint> var4 = new ArrayList<>(var2);
         var4.sort((var0x, var1x) -> Character.compare(Character.toUpperCase(var0x.letter()), Character.toUpperCase(var1x.letter())));
         int var5 = -1;

         for (int var6 = 0; var6 < var4.size(); var6++) {
            if (Character.toUpperCase(((CapturePoint)var4.get(var6)).letter()) == var3) {
               var5 = var6;
               break;
            }
         }

         if (var5 == -1) {
            return false;
         } else {
            List var8 = getCurrentSupplyPoints();
            if (var1 == CapturePoint.Owner.RED) {
               if (var5 != 0) {
                  CapturePoint var11 = (CapturePoint)var4.get(var5 - 1);
                  return var11.owner() == CapturePoint.Owner.RED;
               } else {
                  SupplyPoint var10 = findSupplyPointByLetter('B', var8);
                  return var10 == null || var10.owner() == CapturePoint.Owner.RED;
               }
            } else if (var1 == CapturePoint.Owner.BLUE) {
               if (var5 != var4.size() - 1) {
                  CapturePoint var9 = (CapturePoint)var4.get(var5 + 1);
                  return var9.owner() == CapturePoint.Owner.BLUE;
               } else {
                  SupplyPoint var7 = findSupplyPointByLetter('A', var8);
                  return var7 == null || var7.owner() == CapturePoint.Owner.BLUE;
               }
            } else {
               return false;
            }
         }
      }
   }

   public static SupplyPoint findSupplyPointByLetter(char var0, List<SupplyPoint> var1) {
      if (var1 == null) {
         return null;
      } else {
         char var2 = Character.toUpperCase(var0);

         for (SupplyPoint var4 : var1) {
            if (Character.toUpperCase(var4.letter()) == var2) {
               return var4;
            }
         }

         return null;
      }
   }

   public static boolean hasRadioStation(CapturePoint var0) {
      double var1 = var0.radius();
      if (FMLEnvironment.dist != Dist.DEDICATED_SERVER && !EffectiveSide.get().isServer()) {
         try {
            Class var20 = Class.forName("com.flpv.client.FLPVClientData");
            List var21 = (List)var20.getMethod("placedStructures").invoke(null);
            int var22 = FLPVStructures.RADIO.ordinal();

            for (Object var7 : var21) {
               int var24 = (Integer)var7.getClass().getMethod("structureOrdinal").invoke(var7);
               boolean var9 = (Boolean)var7.getClass().getMethod("complete").invoke(var7);
               if (var24 == var22 && var9) {
                  double var10 = (Double)var7.getClass().getMethod("x").invoke(var7);
                  double var12 = (Double)var7.getClass().getMethod("z").invoke(var7);
                  double var14 = var0.x() - var10;
                  double var16 = var0.z() - var12;
                  if (var14 * var14 + var16 * var16 <= var1 * var1) {
                     return true;
                  }
               }
            }
         } catch (Exception var19) {
         }

         return false;
      } else {
         synchronized (FLPVBuild.PLACED) {
            for (FLPVBuild.PlacedStructureState var5 : FLPVBuild.PLACED) {
               if (var5.structure == FLPVStructures.RADIO && var5.complete()) {
                  double var6 = var0.x() - var5.x;
                  double var8 = var0.z() - var5.z;
                  if (var6 * var6 + var8 * var8 <= var1 * var1) {
                     return true;
                  }
               }
            }

            return false;
         }
      }
   }

   public static boolean isLockedFor(CapturePoint var0, CapturePoint.Owner var1, Collection<CapturePoint> var2) {
      return var1 == CapturePoint.Owner.NEUTRAL
         ? !isCaptureableBy(var0, CapturePoint.Owner.RED, var2) && !isCaptureableBy(var0, CapturePoint.Owner.BLUE, var2)
         : var0.owner() != var1 && !isCaptureableBy(var0, var1, var2);
   }

   public static enum Owner {
      NEUTRAL(-7434610, "neutral"),
      RED(-46518, "red"),
      BLUE(-11887361, "blue");

      private final int color;
      private final String configName;

      private Owner(int var3, String var4) {
         this.color = var3;
         this.configName = var4;
      }

      public int color() {
         return this.color;
      }

      public String configName() {
         return this.configName;
      }

      public static CapturePoint.Owner byId(int var0) {
         CapturePoint.Owner[] var1 = values();
         return var0 >= 0 && var0 < var1.length ? var1[var0] : NEUTRAL;
      }

      public static CapturePoint.Owner parse(String var0) {
         if (var0 == null) {
            return NEUTRAL;
         } else if (var0.equalsIgnoreCase("red")) {
            return RED;
         } else {
            return var0.equalsIgnoreCase("blue") ? BLUE : NEUTRAL;
         }
      }
   }
}
