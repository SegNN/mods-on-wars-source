package com.flpv.siren;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.saveddata.SavedData;

public final class SirenGroups extends SavedData {
   public static final int NONE = -1;
   private static final String NAME = "flpv_siren_groups";
   private static final Map<Level, Set<SirenBlockEntity>> LOADED = new WeakHashMap<>();
   private final boolean[] active = new boolean[16];
   private final long[] switchedAt = new long[16];

   private SirenGroups() {
      Arrays.fill(this.switchedAt, -1L);
   }

   public static SirenGroups get(ServerLevel var0) {
      return (SirenGroups)var0.getDataStorage().computeIfAbsent(SirenGroups::load, SirenGroups::new, "flpv_siren_groups");
   }

   private static SirenGroups load(CompoundTag var0) {
      SirenGroups var1 = new SirenGroups();

      for (int var2 = 0; var2 < 16; var2++) {
         String var3 = DyeColor.byId(var2).getName();
         if (var0.contains(var3)) {
            CompoundTag var4 = var0.getCompound(var3);
            var1.active[var2] = var4.getBoolean("Active");
            var1.switchedAt[var2] = var4.getLong("SwitchedAt");
         }
      }

      return var1;
   }

   public CompoundTag save(CompoundTag var1) {
      for (int var2 = 0; var2 < 16; var2++) {
         if (this.switchedAt[var2] >= 0L) {
            CompoundTag var3 = new CompoundTag();
            var3.putBoolean("Active", this.active[var2]);
            var3.putLong("SwitchedAt", this.switchedAt[var2]);
            var1.put(DyeColor.byId(var2).getName(), var3);
         }
      }

      return var1;
   }

   public boolean isActive(int var1) {
      return var1 >= 0 && var1 < 16 && this.active[var1];
   }

   public long switchedAt(int var1) {
      return var1 >= 0 && var1 < 16 ? this.switchedAt[var1] : -1L;
   }

   public static void track(SirenBlockEntity var0) {
      if (var0.getLevel() != null && !var0.getLevel().isClientSide) {
         LOADED.computeIfAbsent(var0.getLevel(), var0x -> new HashSet<>()).add(var0);
      }
   }

   public static void untrack(SirenBlockEntity var0) {
      if (var0.getLevel() != null) {
         Set var1 = LOADED.get(var0.getLevel());
         if (var1 != null) {
            var1.remove(var0);
         }
      }
   }

   private static List<SirenBlockEntity> loaded(ServerLevel var0, int var1, boolean var2) {
      ArrayList<SirenBlockEntity> var3 = new ArrayList<>();
      Set<SirenBlockEntity> var4 = LOADED.get(var0);
      if (var4 == null) {
         return var3;
      } else {
         var4.removeIf(BlockEntity::isRemoved);

         for (SirenBlockEntity var6 : var4) {
            if (var2 || var6.getGroup() == var1) {
               var3.add(var6);
            }
         }

         return var3;
      }
   }

   public static List<SirenBlockEntity> allLoaded(ServerLevel var0) {
      return loaded(var0, -1, true);
   }

   public static boolean anyLoaded(ServerLevel var0) {
      Set var1 = LOADED.get(var0);
      return var1 != null && !var1.isEmpty();
   }

   public static int countLoaded(ServerLevel var0, int var1) {
      return loaded(var0, var1, false).size();
   }

   public static int switchGroup(ServerLevel var0, int var1, boolean var2) {
      SirenGroups var3 = get(var0);
      long var4 = var0.getGameTime();
      var3.active[var1] = var2;
      var3.switchedAt[var1] = var4;
      var3.setDirty();
      return apply(var0, loaded(var0, var1, false), var2, var4);
   }

   public static int switchAll(ServerLevel var0, boolean var1) {
      SirenGroups var2 = get(var0);
      long var3 = var0.getGameTime();

      for (int var5 = 0; var5 < 16; var5++) {
         var2.active[var5] = var1;
         var2.switchedAt[var5] = var3;
      }

      var2.setDirty();
      return apply(var0, loaded(var0, -1, true), var1, var3);
   }

   private static int apply(ServerLevel var0, List<SirenBlockEntity> var1, boolean var2, long var3) {
      int[] var5 = var2 ? spreadDelays(var1.size(), 160, var0.random) : new int[var1.size()];

      for (int var6 = 0; var6 < var1.size(); var6++) {
         ((SirenBlockEntity)var1.get(var6)).switchByGroup(var2, var3, var5[var6]);
      }

      return var1.size();
   }

   static int[] spreadDelays(int var0, int var1, RandomSource var2) {
      int[] var3 = new int[var0];
      if (var0 != 0 && var1 > 0) {
         ArrayList var4 = new ArrayList();

         for (int var5 = 0; var5 < var0; var5++) {
            var4.add(var5);
         }

         Collections.shuffle(var4, new Random(var2.nextLong()));

         for (int var7 = 0; var7 < var0; var7++) {
            float var6 = 0.1F + 0.8F * var2.nextFloat();
            var3[var7] = Math.round((((Integer)var4.get(var7)).intValue() + var6) / var0 * var1);
         }

         return var3;
      } else {
         return var3;
      }
   }

   public static int lateDelay(RandomSource var0) {
      short var1 = 160;
      return var1 <= 0 ? 0 : var0.nextInt(var1 + 1);
   }

   public static Component name(int var0) {
      if (var0 >= 0 && var0 < 16) {
         DyeColor var1 = DyeColor.byId(var0);
         return Component.translatable("flpv.siren.color." + var1.getName()).withStyle(var1x -> var1x.withColor(var1.getTextColor()));
      } else {
         return Component.translatable("flpv.siren.group.none");
      }
   }
}
