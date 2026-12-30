package com.flpv.exam;

import com.flpv.FLPV;
import com.flpv.apps.FLPVJson;
import com.flpv.gunsmith.FLPVRangeGun;
import com.flpv.server.admin.FLPVActionLog;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandlerModifiable;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;
import top.theillusivec4.curios.api.type.inventory.IDynamicStackHandler;

public final class FLPVExamStash {
   public static final String MARK = "flpv_exam_stash";
   private static final Map<String, FLPVExamStash.Rec> RECS = new HashMap<>();
   private static boolean loaded;

   private FLPVExamStash() {
   }

   private static Path file() {
      return FLPVJson.dir().resolve("licence_exam_stash.json");
   }

   private static synchronized void ensureLoaded() {
      if (!loaded) {
         loaded = true;
         FLPVExamStash.FileState var0 = FLPVJson.read(file(), FLPVExamStash.FileState.class);
         if (var0 != null && var0.stashes != null) {
            RECS.putAll(var0.stashes);
         }
      }
   }

   private static synchronized void save() {
      FLPVExamStash.FileState var0 = new FLPVExamStash.FileState();
      var0.stashes = new HashMap<>(RECS);
      FLPVJson.write(file(), var0, true);
   }

   public static synchronized FLPVExamStash.Rec get(UUID var0) {
      ensureLoaded();
      return RECS.get(var0.toString());
   }

   public static synchronized boolean has(UUID var0) {
      return get(var0) != null;
   }

   public static synchronized int count() {
      ensureLoaded();
      return RECS.size();
   }

   public static synchronized void resetForTests() {
      loaded = true;
      RECS.clear();
   }

   static String encode(CompoundTag var0) {
      try {
         ByteArrayOutputStream var1 = new ByteArrayOutputStream();
         NbtIo.writeCompressed(var0, var1);
         return Base64.getEncoder().encodeToString(var1.toByteArray());
      } catch (Exception var2) {
         FLPV.LOGGER.error("[Exam] the stash could not be encoded", var2);
         return null;
      }
   }

   static CompoundTag decode(String var0) {
      if (var0 != null && !var0.isEmpty()) {
         try {
            return NbtIo.readCompressed(new ByteArrayInputStream(Base64.getDecoder().decode(var0)));
         } catch (Exception var2) {
            FLPV.LOGGER.error("[Exam] the stash could not be decoded", var2);
            return null;
         }
      } else {
         return new CompoundTag();
      }
   }

   private static CompoundTag persisted(Player var0) {
      CompoundTag var1 = var0.getPersistentData();
      if (!var1.contains("PlayerPersisted")) {
         var1.put("PlayerPersisted", new CompoundTag());
      }

      return var1.getCompound("PlayerPersisted");
   }

   public static String tokenOf(Player var0) {
      return persisted(var0).getString("flpv_exam_stash");
   }

   public static synchronized boolean take(ServerPlayer var0, String var1) {
      ensureLoaded();
      String var2 = var0.getUUID().toString();
      if (RECS.containsKey(var2)) {
         return false;
      } else {
         CompoundTag var3 = new CompoundTag();
         var3.put("inv", var0.getInventory().save(new ListTag()));
         ListTag var4 = new ListTag();
         forEachCurio(var0, (var1x, var2x, var3x, var4x, var5x) -> {
            CompoundTag var6x = new CompoundTag();
            var6x.putString("id", var1x);
            var6x.putInt("slot", var2x);
            var6x.putBoolean("cos", var3x);
            var6x.put("item", var4x.save(new CompoundTag()));
            var4.add(var6x);
         });
         var3.put("curios", var4);
         var3.put("carried", var0.containerMenu.getCarried().save(new CompoundTag()));
         String var5 = encode(var3);
         if (var5 == null) {
            return false;
         } else {
            FLPVExamStash.Rec var6 = new FLPVExamStash.Rec();
            var6.name = var0.getGameProfile().getName();
            var6.kind = var1;
            var6.token = UUID.randomUUID().toString();
            var6.dim = var0.level().dimension().location().toString();
            var6.x = var0.getX();
            var6.y = var0.getY();
            var6.z = var0.getZ();
            var6.yaw = var0.getYRot();
            var6.pitch = var0.getXRot();
            var6.items = var5;
            var6.at = System.currentTimeMillis();
            RECS.put(var2, var6);
            save();
            persisted(var0).putString("flpv_exam_stash", var6.token);
            var0.closeContainer();
            var0.containerMenu.setCarried(ItemStack.EMPTY);
            var0.inventoryMenu.setCarried(ItemStack.EMPTY);
            var0.getInventory().clearContent();
            forEachCurio(var0, (var0x, var1x, var2x, var3x, var4x) -> var4x.setStackInSlot(var1x, ItemStack.EMPTY));
            var0.inventoryMenu.broadcastChanges();
            FLPVActionLog.log(var6.name, "Экзамен", "вещи сданы на хранение", var1);
            return true;
         }
      }
   }

   public static synchronized void addExtra(UUID var0, ItemStack var1) {
      if (var1 != null && !var1.isEmpty()) {
         FLPVExamStash.Rec var2 = get(var0);
         if (var2 != null) {
            String var3 = encode(var1.save(new CompoundTag()));
            if (var3 != null) {
               var2.extra.add(var3);
               save();
            }
         }
      }
   }

   public static synchronized void addExtras(UUID var0, List<ItemStack> var1) {
      FLPVExamStash.Rec var2 = get(var0);
      if (var2 != null && !var1.isEmpty()) {
         boolean var3 = false;

         for (ItemStack var5 : var1) {
            if (var5 != null && !var5.isEmpty()) {
               String var6 = encode(var5.save(new CompoundTag()));
               if (var6 != null) {
                  var2.extra.add(var6);
                  var3 = true;
               }
            }
         }

         if (var3) {
            save();
         }
      }
   }

   public static synchronized void markEnded(UUID var0, boolean var1) {
      FLPVExamStash.Rec var2 = get(var0);
      if (var2 != null) {
         var2.ended = true;
         var2.returnBack = var1;
         save();
      }
   }

   public static boolean giveBack(ServerPlayer var0, boolean var1) {
      FLPVExamStash.Rec var2;
      synchronized (FLPVExamStash.class) {
         var2 = get(var0.getUUID());
         if (var2 == null) {
            return false;
         }

         RECS.remove(var0.getUUID().toString());
         save();
      }

      persisted(var0).remove("flpv_exam_stash");
      FLPVRangeGun.stripAll(var0);
      ArrayList<ItemStack> var15 = new ArrayList<>();
      Inventory var4 = var0.getInventory();

      for (int var5 = 0; var5 < var4.getContainerSize(); var5++) {
         ItemStack var6 = var4.getItem(var5);
         if (!var6.isEmpty()) {
            var15.add(var6.copy());
         }
      }

      forEachCurio(var0, (var1x, var2x, var3, var4x, var5x) -> {
         var15.add(var4x.copy());
         var5x.setStackInSlot(var2x, ItemStack.EMPTY);
      });
      ItemStack var16 = var0.containerMenu.getCarried();
      if (!var16.isEmpty()) {
         var15.add(var16.copy());
         var0.containerMenu.setCarried(ItemStack.EMPTY);
      }

      CompoundTag var17 = decode(var2.items);
      if (var17 == null) {
         FLPV.LOGGER.error("[Exam] the things of {} could not be read back: the record is copied to licence_exam_stash_<uuid>.lost.json", var2.name);
         FLPVJson.write(file().resolveSibling("licence_exam_stash_" + var0.getUUID() + ".lost.json"), var2, true);
         var17 = new CompoundTag();
      }

      var4.load(var17.getList("inv", 10));
      ListTag var7 = var17.getList("curios", 10);
      ArrayList<ItemStack> var8 = new ArrayList<>(var15);

      for (int var9 = 0; var9 < var7.size(); var9++) {
         CompoundTag var10 = var7.getCompound(var9);
         ItemStack var11 = ItemStack.of(var10.getCompound("item"));
         if (!var11.isEmpty() && !putCurio(var0, var10.getString("id"), var10.getInt("slot"), var10.getBoolean("cos"), var11)) {
            var8.add(var11);
         }
      }

      ItemStack var18 = ItemStack.of(var17.getCompound("carried"));
      if (!var18.isEmpty()) {
         var8.add(var18);
      }

      for (String var21 : var2.extra) {
         CompoundTag var12 = decode(var21);
         if (var12 != null) {
            ItemStack var13 = ItemStack.of(var12);
            if (!var13.isEmpty()) {
               var8.add(var13);
            }
         }
      }

      for (ItemStack var22 : var8) {
         if (!var22.isEmpty() && !FLPVRangeGun.is(var22) && !var0.getInventory().add(var22) && !var22.isEmpty()) {
            var0.drop(var22, false);
         }
      }

      var0.inventoryMenu.broadcastChanges();
      if (var1 && var2.returnBack) {
         back(var0, var2);
      }

      FLPVActionLog.log(var2.name, "Экзамен", "вещи возвращены", var2.kind);
      return true;
   }

   static void back(ServerPlayer var0, FLPVExamStash.Rec var1) {
      MinecraftServer var2 = var0.getServer();
      if (var2 != null) {
         ServerLevel var3 = levelOf(var2, var1.dim);
         if (var3 == null) {
            var3 = var0.serverLevel();
         }

         FLPVExams.teleport(var0, var3, var1.x, var1.y, var1.z, var1.yaw, var1.pitch);
      }
   }

   static ServerLevel levelOf(MinecraftServer var0, String var1) {
      ResourceLocation var2 = ResourceLocation.tryParse(var1 == null ? "" : var1);
      return var2 == null ? null : var0.getLevel(ResourceKey.create(Registries.DIMENSION, var2));
   }

   public static void onLogin(ServerPlayer var0) {
      FLPVExamStash.Rec var1 = get(var0.getUUID());
      if (var1 != null) {
         String var2 = tokenOf(var0);
         if (!var2.isEmpty() && var2.equals(var1.token)) {
            if (!var1.ended) {
               markEnded(var0.getUUID(), true);
            }

            var0.sendSystemMessage(Component.literal("§6[Экзамен] §fЭкзамен прерван. Ваши вещи вернутся, как только вы будете в игре."));
            FLPV.LOGGER.info("[Exam] {}: the things of an interrupted exam wait for the player to be in the game", var1.name);
         } else {
            synchronized (FLPVExamStash.class) {
               RECS.remove(var0.getUUID().toString());
               save();
            }

            persisted(var0).remove("flpv_exam_stash");
            FLPV.LOGGER
               .warn(
                  "[Exam] {}: a stash without the token in the player data (the data is older than the exam): dropped, the inventory already holds the things",
                  var1.name
               );
            FLPVActionLog.log(var1.name, "Экзамен", "хранение снято без выдачи", "данные игрока старше экзамена");
         }
      }
   }

   static void forEachCurio(ServerPlayer var0, FLPVExamStash.CurioVisitor var1) {
      try {
         ICuriosItemHandler var2 = (ICuriosItemHandler)CuriosApi.getCuriosInventory(var0).resolve().orElse(null);
         if (var2 == null) {
            return;
         }

         for (Entry var4 : var2.getCurios().entrySet()) {
            ICurioStacksHandler var5 = (ICurioStacksHandler)var4.getValue();
            if (var5 != null) {
               IItemHandlerModifiable[] var6 = new IItemHandlerModifiable[]{var5.getStacks(), var5.getCosmeticStacks()};

               for (int var7 = 0; var7 < 2; var7++) {
                  IItemHandlerModifiable var8 = var6[var7];

                  for (int var9 = 0; var9 < var8.getSlots(); var9++) {
                     ItemStack var10 = var8.getStackInSlot(var9);
                     if (!var10.isEmpty()) {
                        var1.visit((String)var4.getKey(), var9, var7 == 1, var10, var8);
                     }
                  }
               }
            }
         }
      } catch (Throwable var11) {
      }
   }

   private static boolean putCurio(ServerPlayer var0, String var1, int var2, boolean var3, ItemStack var4) {
      try {
         ICuriosItemHandler var5 = (ICuriosItemHandler)CuriosApi.getCuriosInventory(var0).resolve().orElse(null);
         if (var5 == null) {
            return false;
         } else {
            ICurioStacksHandler var6 = (ICurioStacksHandler)var5.getCurios().get(var1);
            if (var6 == null) {
               return false;
            } else {
               IDynamicStackHandler var7 = var3 ? var6.getCosmeticStacks() : var6.getStacks();
               if (var2 >= 0 && var2 < var7.getSlots() && var7.getStackInSlot(var2).isEmpty()) {
                  var7.setStackInSlot(var2, var4);
                  return true;
               } else {
                  return false;
               }
            }
         }
      } catch (Throwable var8) {
         return false;
      }
   }

   interface CurioVisitor {
      void visit(String var1, int var2, boolean var3, ItemStack var4, IItemHandlerModifiable var5);
   }

   private static final class FileState {
      int version = 1;
      Map<String, FLPVExamStash.Rec> stashes = new HashMap<>();
   }

   public static final class Rec {
      public String name = "";
      public String kind = "";
      public String token = "";
      public String dim = "minecraft:overworld";
      public double x;
      public double y;
      public double z;
      public float yaw;
      public float pitch;
      public String items = "";
      public List<String> extra = new ArrayList<>();
      public long at;
      public boolean ended;
      public boolean returnBack = true;
   }
}
