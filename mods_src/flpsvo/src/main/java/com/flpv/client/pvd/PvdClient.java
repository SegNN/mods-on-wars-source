package com.flpv.client.pvd;

import com.flpv.client.FLPVClientData;
import com.flpv.client.gui.work.CoreApp;
import com.flpv.data.FLPVStructures;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

public final class PvdClient {
   private static final Map<Long, PvdClient.State> STATES = new HashMap<>();
   private static final PvdClient.State UNKNOWN = new PvdClient.State();
   private static final Matrix4f M = new Matrix4f();
   private static final Map<Integer, List<PvdClient.Contact>> CONTACTS = new HashMap<>();

   private PvdClient() {
   }

   public static PvdClient.State of(long var0) {
      return STATES.getOrDefault(var0, UNKNOWN);
   }

   static PvdClient.State make(long var0) {
      return STATES.computeIfAbsent(var0, var0x -> new PvdClient.State());
   }

   static void clear() {
      STATES.clear();
      CONTACTS.clear();
   }

   public static List<PvdClient.Contact> contacts() {
      if (CONTACTS.isEmpty()) {
         return List.of();
      } else {
         long var0 = System.currentTimeMillis();
         CONTACTS.values().removeIf(var2x -> var2x.isEmpty() || var0 - var2x.get(0).at() > 14000L);
         ArrayList var2 = new ArrayList();
         CONTACTS.values().forEach(var2::addAll);
         return var2;
      }
   }

   public static void receive(int var0, FriendlyByteBuf var1) {
      switch (var0) {
         case 1:
            Minecraft.getInstance().setScreen(CoreApp.screen(new CoreApp.Base(var1)));
            break;
         case 2:
            int var9 = var1.readVarInt();
            HashSet var10 = new HashSet();

            for (int var11 = 0; var11 < var9; var11++) {
               long var5 = var1.readLong();
               var10.add(var5);
               PvdClient.State var12 = make(var5);
               var12.works = var1.readByte() != 0;
               var12.full[0] = var1.readByte() / 100.0F;
               byte var8 = var1.readByte();
               var12.full[1] = var8 / 100.0F;
               var12.loaded = var8;
               var12.full[2] = var1.readByte() / 100.0F;
               var12.yaw = var1.readShort();
               var12.pitch = var1.readByte();
            }

            STATES.keySet().retainAll(var10);
            break;
         case 3:
            int var2 = var1.readVarInt();
            int var3 = var1.readVarInt();
            long var4 = System.currentTimeMillis();
            ArrayList var6 = new ArrayList();

            for (int var7 = 0; var7 < var3; var7++) {
               var6.add(new PvdClient.Contact(var1.readInt(), var1.readInt(), var1.readUtf(80), var4));
            }

            CONTACTS.put(var2, var6);
            break;
         case 4:
            PvdTerminal.served(var1.readByte(), var1.readUtf(40));
      }
   }

   static PvdMesh.Pose pose(FLPVClientData.PlacedStructure var0, FLPVStructures var1, float var2) {
      PvdClient.State var3 = var0.complete() ? of(var0.id()) : UNKNOWN;

      return switch (var1) {
         case PVD_CORE -> var1x -> {
            if (!var1x.name.startsWith("stock_")) {
               return null;
            } else {
               int var2x = var1x.name.charAt(6) == 's' ? 0 : (var1x.name.charAt(6) == 'a' ? 1 : 2);
               int var3x = var1x.name.charAt(7) - '0';
               return var3.full[var2x] * 6.0F > var3x + (var3x == 0 ? 0.0F : 0.01F) ? null : PvdMesh.HIDDEN;
            }
         };
         case PVD_RADAR -> var1x -> {
            if (!var1x.name.equals("spin")) {
               return null;
            } else {
               long var2x = System.nanoTime();
               if (var3.works && var3.spinAt != 0L) {
                  var3.spin = (var3.spin + Math.min(0.2, (var2x - var3.spinAt) * 1.0E-9) * 1.05) % (Math.PI * 2);
               }

               var3.spinAt = var2x;
               return M.rotationY((float)var3.spin);
            }
         };
         case PVD_AA -> {
            long var4 = System.nanoTime();
            float var6 = var3.movedAt == 0L ? 0.0F : Math.min(0.2F, (float)(var4 - var3.movedAt) * 1.0E-9F);
            var3.movedAt = var4;
            if (Float.isNaN(var3.yawNow)) {
               var3.yawNow = var3.yaw;
            }

            var3.yawNow = var3.yawNow + Mth.clamp(Mth.wrapDegrees(var3.yaw - var3.yawNow), -140.0F * var6, 140.0F * var6);
            var3.pitchNow = var3.pitchNow + Mth.clamp(var3.pitch - var3.pitchNow, -60.0F * var6, 60.0F * var6);
            yield var2x -> {
               String var3x = var2x.name;

               return switch (var3x) {
                  case "yaw" -> M.rotationY((float)Math.toRadians(var3.yawNow - var0.rotation()));
                  case "pitch" -> M.rotationX((float)Math.toRadians(var3.pitchNow));
                  default -> var2x.name.startsWith("tube") && var2x.name.charAt(4) - '0' >= var3.loaded ? PvdMesh.HIDDEN : null;
               };
            };
         }
         default -> null;
      };
   }

   public record Contact(double x, double z, String what, long at) {
      public static final long LIVES = 14000L;

      public boolean flies() {
         return this.what.equals("drone") || this.what.equals("missile");
      }

      public float alpha(long var1) {
         return Mth.clamp((float)(14000L - (var1 - this.at)) / 5000.0F, 0.0F, 1.0F);
      }
   }

   public static final class State {
      public final float[] full = new float[3];
      public boolean works;
      public float yaw;
      public float pitch;
      public float yawNow = Float.NaN;
      public float pitchNow;
      public long movedAt;
      public int loaded;
      private double spin;
      private long spinAt;
   }
}
