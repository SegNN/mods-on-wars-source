package com.flpv.hangar;

import com.flpv.FLPV;
import com.flpv.apps.FLPVJson;
import com.flpv.block.FLPVBlocks;
import com.flpv.data.FLPVTeam;
import com.flpv.server.FLPVAuthStorage;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

public final class FLPVGarageTerminals {
   public static final double EXIT_BLOCKS = 6.0;
   private static final double USE_RANGE = 5.0;
   private static FLPVGarageTerminals.Data data;

   private FLPVGarageTerminals() {
   }

   private static Path file() {
      return FLPVJson.dir().resolve("garage_terminals.json");
   }

   private static synchronized FLPVGarageTerminals.Data data() {
      if (data == null) {
         FLPVGarageTerminals.Data var0 = FLPVJson.read(file(), FLPVGarageTerminals.Data.class);
         data = var0 == null ? new FLPVGarageTerminals.Data() : var0;
         if (data.terminals == null) {
            data.terminals = new ArrayList<>();
         }
      }

      return data;
   }

   private static void save() {
      FLPVJson.write(file(), data(), true);
   }

   public static synchronized void resetForTests() {
      data = new FLPVGarageTerminals.Data();
   }

   public static synchronized void add(Level var0, BlockPos var1) {
      add(var0, var1, FLPVTeam.NONE);
   }

   public static synchronized void add(Level var0, BlockPos var1, FLPVTeam var2) {
      add(var0, var1, var2 != null && var2.isPlayable() ? var2.configName() : "");
   }

   public static synchronized void add(Level var0, BlockPos var1, String var2) {
      String var3 = var0.dimension().location().toString();
      String var4 = var2 == null ? "" : var2;

      for (FLPVGarageTerminals.Entry var6 : data().terminals) {
         if (var6.dim.equals(var3) && var6.x == var1.getX() && var6.y == var1.getY() && var6.z == var1.getZ()) {
            var6.gone = false;
            if (!var4.isEmpty() && !var4.equals(var6.side)) {
               var6.side = var4;
               save();
            }

            return;
         }
      }

      FLPVGarageTerminals.Entry var7 = new FLPVGarageTerminals.Entry();
      var7.dim = var3;
      var7.x = var1.getX();
      var7.y = var1.getY();
      var7.z = var1.getZ();
      var7.side = var4;
      data().terminals.add(var7);
      save();
   }

   public static synchronized FLPVGarageTerminals.Entry at(Level var0, BlockPos var1) {
      String var2 = var0.dimension().location().toString();

      for (FLPVGarageTerminals.Entry var4 : data().terminals) {
         if (var4.dim.equals(var2) && var4.x == var1.getX() && var4.y == var1.getY() && var4.z == var1.getZ()) {
            return var4;
         }
      }

      return null;
   }

   public static synchronized void markField(Level var0, BlockPos var1) {
      FLPVGarageTerminals.Entry var2 = at(var0, var1);
      if (var2 != null) {
         var2.field = true;
         save();
      }
   }

   public static synchronized void markAir(Level var0, BlockPos var1) {
      FLPVGarageTerminals.Entry var2 = at(var0, var1);
      if (var2 != null) {
         var2.air = true;
         save();
      }
   }

   public static synchronized boolean hasAir(String var0) {
      for (FLPVGarageTerminals.Entry var2 : data().terminals) {
         if (var2.air && (var2.side == null || var2.side.isEmpty() || var2.side.equals(var0))) {
            return true;
         }
      }

      return false;
   }

   public static synchronized List<FLPVGarageTerminals.Entry> all() {
      return new ArrayList<>(data().terminals);
   }

   public static synchronized String sideAt(Level var0, BlockPos var1) {
      String var2 = var0.dimension().location().toString();

      for (FLPVGarageTerminals.Entry var4 : data().terminals) {
         if (var4.dim.equals(var2) && var4.x == var1.getX() && var4.y == var1.getY() && var4.z == var1.getZ()) {
            return var4.side == null ? "" : var4.side;
         }
      }

      return "";
   }

   public static synchronized void remove(Level var0, BlockPos var1) {
      String var2 = var0.dimension().location().toString();
      if (data()
         .terminals
         .removeIf(var2x -> var2x.dim.equals(var2) && var2x.x == var1.getX() && var2x.y == var1.getY() && var2x.z == var1.getZ())) {
         save();
      }
   }

   public static synchronized int count() {
      return data().terminals.size();
   }

   public static synchronized boolean near(ServerPlayer var0, double var1) {
      return near(var0, var1, null);
   }

   public static synchronized boolean near(ServerPlayer var0, double var1, Boolean var3) {
      String var4 = var0.level().dimension().location().toString();
      double var5 = var1 * var1;
      boolean var7 = false;
      boolean var8 = false;
      String var9 = FLPVHangar.groupOf(var0);
      Iterator var10 = data().terminals.iterator();

      while (var10.hasNext()) {
         FLPVGarageTerminals.Entry var11 = (FLPVGarageTerminals.Entry)var10.next();
         if (var11.dim.equals(var4) && (var11.side == null || var11.side.isEmpty() || var11.side.equals(var9))) {
            BlockPos var12 = new BlockPos(var11.x, var11.y, var11.z);
            if (var0.level().isLoaded(var12) && !var0.level().getBlockState(var12).is((Block)FLPVBlocks.GARAGE_TERMINAL.get())) {
               var10.remove();
               var7 = true;
            } else if (var3 == null || var3 == var11.air) {
               double var13 = var11.x + 0.5 - var0.getX();
               double var15 = var11.y + 0.5 - var0.getY();
               double var17 = var11.z + 0.5 - var0.getZ();
               if (var13 * var13 + var15 * var15 + var17 * var17 <= var5) {
                  var8 = true;
               }
            }
         }
      }

      if (var7) {
         save();
      }

      return var8;
   }

   public static void use(ServerPlayer var0, BlockPos var1, Direction var2) {
      if (FLPVAuthStorage.isAuthenticated(var0.getUUID())) {
         if (var0.level() instanceof ServerLevel) {
            double var3 = var1.getX() + 0.5 - var0.getX();
            double var5 = var1.getY() + 0.5 - var0.getY();
            double var7 = var1.getZ() + 0.5 - var0.getZ();
            if (!(var3 * var3 + var5 * var5 + var7 * var7 > 25.0)) {
               add(var0.level(), var1);
               String var9 = sideAt(var0.level(), var1);
               String var10 = FLPVHangar.groupOf(var0);
               if (!var9.isEmpty() && !var9.equals(var10) && !var0.hasPermissions(2)) {
                  var0.displayClientMessage(
                     Component.literal(
                        "§c[Ангар] "
                           + (
                              "pmc".equals(var10) && !"pmc".equals(var9)
                                 ? "Боец ЧВК пользуется терминалами своей ЧВК."
                                 : "Это терминал: " + FLPVHangar.groupLabel(var9) + "."
                           )
                     ),
                     true
                  );
               } else {
                  FLPVGarageTerminals.Entry var11 = at(var0.level(), var1);
                  if (var11 != null && var11.field) {
                     FLPVFieldTerminal.open(var0, var1, var2);
                  } else {
                     double var12 = var1.getX() + 0.5 + var2.getStepX() * 6.0;
                     double var14 = var1.getZ() + 0.5 + var2.getStepZ() * 6.0;
                     String var16 = FLPVHangarSessions.openAt(var0, var9, var12, var1.getY(), var14, var2.toYRot(), var11 != null && var11.air);
                     if (var16 != null) {
                        var0.displayClientMessage(Component.literal("§c[Ангар] " + var16), true);
                     }
                  }
               }
            }
         }
      }
   }

   public static void logCount() {
      FLPV.LOGGER.info("Garage terminals: {}", count());
   }

   private static final class Data {
      List<FLPVGarageTerminals.Entry> terminals = new ArrayList<>();
   }

   public static final class Entry {
      public String dim = "";
      public int x;
      public int y;
      public int z;
      public String side = "";
      public boolean field;
      public boolean air;
      public transient boolean gone;
   }
}
