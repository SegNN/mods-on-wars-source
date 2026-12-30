package com.flpv.gunskin;

import com.flpv.FLPV;
import com.flpv.apps.FLPVApps;
import com.flpv.apps.FLPVJson;
import com.flpv.data.FLPVTeam;
import com.flpv.donate.FLPVDonate;
import com.flpv.economy.FLPVResearch;
import com.flpv.server.FLPVTeams;
import com.flpv.server.admin.FLPVActionLog;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.tacz.guns.api.item.IGun;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.ItemPickupEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVGunSkins {
   public static final String APP = "gskin";
   public static final String APP_FETCH = "gskinf";
   public static final int C_STATE = 1;
   public static final int C_WEAPONS = 2;
   public static final int C_BEGIN = 3;
   public static final int C_CHUNK = 4;
   public static final int C_END = 5;
   public static final int C_EQUIP = 6;
   public static final int C_CANCEL = 7;
   public static final int S_STATE = 1;
   public static final int S_RESULT = 2;
   public static final int S_WEAPONS = 3;
   public static final int S_ACK = 4;
   public static final int F_REQUEST = 1;
   public static final int F_SKIN = 1;
   public static final String TAG_ID = "FlpvSkin";
   public static final String TAG_OWNER = "FlpvSkinOwner";
   public static final int MAX_PNG = 200000;
   public static final int MAX_SERVE_PNG = 480000;
   public static final int MAX_SIDE = 1024;
   public static final int MIN_SIDE = 16;
   public static final int CHUNK = 24000;
   public static final int MAX_NAME = 24;
   private static final Pattern SKIN_ID = Pattern.compile("gs[0-9a-f]{10}");
   private static final Pattern GUN_ID = Pattern.compile("[a-z0-9_.-]{1,40}:[a-z0-9_./-]{1,60}");
   private static final long UPLOAD_TIMEOUT_MS = 90000L;
   private static final long BEGIN_COOLDOWN_MS = 2000L;
   private static final long FAIL_PAUSE_MS = 20000L;
   private static final long RESEND_MS = 20000L;
   private static final long BYTES_WINDOW_MS = 60000L;
   private static final int BYTES_PER_WINDOW = 3000000;
   private static final double MIN_OPAQUE = 0.012;
   private static final int MIN_OPAQUE_PIXELS = 200;
   private static final Map<UUID, FLPVGunSkins.Book> BOOKS = new ConcurrentHashMap<>();
   private static final Map<UUID, FLPVGunSkins.Upload> UPLOADS = new ConcurrentHashMap<>();
   private static final Map<UUID, long[]> LAST_BEGIN = new ConcurrentHashMap<>();
   private static final Map<UUID, long[]> FETCH_RATE = new ConcurrentHashMap<>();
   private static final Map<UUID, Long> FAIL_UNTIL = new ConcurrentHashMap<>();
   private static final Map<UUID, Map<String, Long>> SENT = new ConcurrentHashMap<>();
   private static final Map<UUID, long[]> SENT_BYTES = new ConcurrentHashMap<>();
   private static volatile boolean inlineForTests;
   private static final Map<String, byte[]> PNG_CACHE = new LinkedHashMap<String, byte[]>(16, 0.75F, true) {
      @Override
      protected boolean removeEldestEntry(Entry<String, byte[]> var1) {
         return this.size() > 48;
      }
   };
   private static final ExecutorService IO = Executors.newSingleThreadExecutor(var0 -> {
      Thread var1 = new Thread(var0, "flpv-gunskin-io");
      var1.setDaemon(true);
      return var1;
   });

   private FLPVGunSkins() {
   }

   private static Path dir() {
      return FLPVJson.dir().resolve("gunskins");
   }

   private static Path pngFile(String var0) {
      return dir().resolve("png").resolve(var0 + ".png");
   }

   public static FLPVGunSkins.Book book(UUID var0) {
      return BOOKS.computeIfAbsent(var0, var0x -> {
         FLPVGunSkins.Book var1 = FLPVJson.read(dir().resolve(var0x + ".json"), FLPVGunSkins.Book.class);
         if (var1 == null) {
            var1 = new FLPVGunSkins.Book();
         }

         if (var1.coupons == null) {
            var1.coupons = new ArrayList<>();
         }

         if (var1.skins == null) {
            var1.skins = new ArrayList<>();
         }

         if (var1.equipped == null) {
            var1.equipped = new HashMap<>();
         }

         return var1;
      });
   }

   private static void save(UUID var0, FLPVGunSkins.Book var1) {
      FLPVJson.write(dir().resolve(var0 + ".json"), var1, false);
   }

   public static boolean hasAny(UUID var0) {
      FLPVGunSkins.Book var1 = book(var0);
      synchronized (var1) {
         return !var1.coupons.isEmpty() || !var1.skins.isEmpty();
      }
   }

   public static int couponCount(UUID var0) {
      FLPVGunSkins.Book var1 = book(var0);
      synchronized (var1) {
         return var1.coupons.size();
      }
   }

   public static void resetForTests() {
      BOOKS.clear();
      UPLOADS.clear();
      LAST_BEGIN.clear();
      FETCH_RATE.clear();
      FAIL_UNTIL.clear();
      SENT.clear();
      SENT_BYTES.clear();
      inlineForTests = false;
      synchronized (PNG_CACHE) {
         PNG_CACHE.clear();
      }
   }

   public static void inlineForTests(boolean var0) {
      inlineForTests = var0;
   }

   private static void io(Runnable var0) {
      if (inlineForTests) {
         var0.run();
      } else {
         IO.execute(var0);
      }
   }

   private static void onServer(MinecraftServer var0, Runnable var1) {
      if (!inlineForTests && var0 != null) {
         var0.execute(var1);
      } else {
         var1.run();
      }
   }

   public static String giveCoupon(UUID var0) {
      FLPVGunSkins.Book var1 = book(var0);
      FLPVGunSkins.Coupon var2 = new FLPVGunSkins.Coupon();
      var2.id = "c" + Long.toHexString(System.currentTimeMillis()) + Integer.toHexString((int)(Math.random() * 65535.0));
      var2.at = System.currentTimeMillis();
      synchronized (var1) {
         var1.coupons.add(var2);
         save(var0, var1);
      }

      return var2.id;
   }

   public static boolean giveVoucherCoupon(UUID var0, String var1, Integer var2) {
      if (var0 != null && var1 != null && !var1.isEmpty() && var1.length() <= 24) {
         FLPVGunSkins.Book var3 = book(var0);
         synchronized (var3) {
            if (!hasVoucher(var3, var1)) {
               FLPVGunSkins.Coupon var5 = new FLPVGunSkins.Coupon();

               do {
                  var5.id = "c" + Long.toHexString(System.currentTimeMillis()) + Integer.toHexString((int)(Math.random() * 65535.0));
               } while (hasCoupon(var3, var5.id));

               var5.at = System.currentTimeMillis();
               var5.voucherId = var1;
               var5.wipeId = var2;
               var3.coupons.add(var5);
            }

            save(var0, var3);
         }

         FLPVJson.flushForTests();

         try {
            Path var4 = dir().resolve(var0 + ".json");
            return Files.isRegularFile(var4) && Files.readString(var4, StandardCharsets.UTF_8).contains("\"" + var1 + "\"");
         } catch (Exception var7) {
            FLPV.LOGGER.error("Gun skin: the book of {} cannot be read back: {}", var0, var7.toString());
            return false;
         }
      } else {
         return false;
      }
   }

   private static boolean hasVoucher(FLPVGunSkins.Book var0, String var1) {
      for (FLPVGunSkins.Coupon var3 : var0.coupons) {
         if (var1.equals(var3.voucherId)) {
            return true;
         }
      }

      for (FLPVGunSkins.Skin var5 : var0.skins) {
         if (var1.equals(var5.voucherId)) {
            return true;
         }
      }

      return false;
   }

   private static boolean hasCoupon(FLPVGunSkins.Book var0, String var1) {
      for (FLPVGunSkins.Coupon var3 : var0.coupons) {
         if (var1.equals(var3.id)) {
            return true;
         }
      }

      return false;
   }

   public static int wipeAll(Path var0) throws IOException {
      BOOKS.clear();
      UPLOADS.clear();
      LAST_BEGIN.clear();
      FETCH_RATE.clear();
      FAIL_UNTIL.clear();
      SENT.clear();
      SENT_BYTES.clear();
      synchronized (PNG_CACHE) {
         PNG_CACHE.clear();
      }

      FLPVJson.flushForTests();
      Path var10 = dir();
      if (!Files.isDirectory(var10)) {
         return 0;
      } else {
         ArrayList<Path> var2 = new ArrayList<>();

         try (Stream<Path> var3 = Files.walk(var10)) {
            var3.forEach(var2::add);
         }

         int var11 = 0;

         for (Path var5 : var2) {
            if (Files.isRegularFile(var5)) {
               var11++;
               if (var0 != null) {
                  Path var6 = var0.resolve("gunskins").resolve(var10.relativize(var5).toString());
                  if (!Files.exists(var6)) {
                     Files.createDirectories(var6.getParent());
                     Files.copy(var5, var6);
                  }
               }
            }
         }

         var2.sort(Comparator.reverseOrder());

         for (Path var13 : var2) {
            Files.deleteIfExists(var13);
         }

         return var11;
      }
   }

   public static void register(CommandDispatcher<CommandSourceStack> var0) {
      IntegerArgumentType var1 = IntegerArgumentType.integer(1, 20);
      var0.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("givevoucher").requires(var0x -> var0x.hasPermission(2)))
            .then(((RequiredArgumentBuilder)Commands.argument("player", EntityArgument.player()).then(kind("skin", var1))).then(kind("patch", var1)))
      );
   }

   private static LiteralArgumentBuilder<CommandSourceStack> kind(String var0, IntegerArgumentType var1) {
      return (LiteralArgumentBuilder<CommandSourceStack>)((LiteralArgumentBuilder)Commands.literal(var0)
            .executes(var1x -> give((CommandSourceStack)var1x.getSource(), EntityArgument.getPlayer(var1x, "player"), var0, 1)))
         .then(
            Commands.argument("count", var1)
               .executes(
                  var1x -> give(
                     (CommandSourceStack)var1x.getSource(), EntityArgument.getPlayer(var1x, "player"), var0, IntegerArgumentType.getInteger(var1x, "count")
                  )
               )
         );
   }

   private static int give(CommandSourceStack var0, ServerPlayer var1, String var2, int var3) {
      boolean var4 = "skin".equals(var2);

      for (int var5 = 0; var5 < var3; var5++) {
         if (var4) {
            giveCoupon(var1.getUUID());
         } else {
            FLPVDonate.givePatchVoucher(var1);
         }
      }

      if (var4) {
         sendState(var1);
      }

      String var6 = var4 ? "скин на оружие" : "нашивку";
      var0.sendSuccess(() -> Component.literal("§a[Донат] Выдан ваучер на " + var6 + " ×" + var3 + " игроку " + var1.getGameProfile().getName()), true);
      var1.sendSystemMessage(Component.literal("§6[Маркет] §fВам выдан ваучер на " + var6 + " ×" + var3 + ". Он в «Инвентаре» планшета."));
      FLPVActionLog.log(var1.getGameProfile().getName(), "Донат", "ваучер", var2 + " ×" + var3);
      return var3;
   }

   public static List<FLPVGunSkins.Weapon> weaponsOf(ServerPlayer var0) {
      FLPVTeam var1 = FLPVTeams.teamOf(var0);
      ArrayList var2 = new ArrayList();
      if (var1 != null && var1.isPlayable()) {
         HashSet var3 = new HashSet();

         for (FLPVResearch.Node var5 : FLPVResearch.nodes(var1)) {
            if (var5.branch() == 1 && var5.nbt() != null && var5.nbt().contains("GunId")) {
               String var6 = FLPVResearch.gunKey(var5.itemId(), var5.nbt());
               String var7 = var6.startsWith("w:") ? var6.substring(2) : var6;
               if (GUN_ID.matcher(var7).matches() && var3.add(var7)) {
                  var2.add(new FLPVGunSkins.Weapon(var7, var5.name() == null ? var7 : var5.name(), var5.cls(), var5.unit() == null ? "" : var5.unit()));
               }
            }
         }

         return var2;
      } else {
         return var2;
      }
   }

   private static FLPVGunSkins.Weapon weaponOf(ServerPlayer var0, String var1) {
      for (FLPVGunSkins.Weapon var3 : weaponsOf(var0)) {
         if (var3.gunId().equals(var1)) {
            return var3;
         }
      }

      return null;
   }

   public static void handle(ServerPlayer var0, int var1, FriendlyByteBuf var2) {
      switch (var1) {
         case 1:
            sendState(var0);
            break;
         case 2:
            sendWeapons(var0);
            break;
         case 3:
            begin(var0, var2);
            break;
         case 4:
            chunk(var0, var2);
            break;
         case 5:
            end(var0, var2);
            break;
         case 6:
            equip(var0, var2.readUtf(16), var2.readUtf(80));
            break;
         case 7:
            UPLOADS.remove(var0.getUUID());
      }
   }

   public static void sendState(ServerPlayer var0) {
      FLPVGunSkins.Book var1 = book(var0.getUUID());
      List var2 = FLPVSkinMarket.owned(var0.getUUID());
      FLPVApps.send(var0, "gskin", 1, var2x -> {
         ArrayList<FLPVSkinMarket.Owned> var3 = new ArrayList<>();
         synchronized (var1) {
            var2x.writeVarInt(Math.min(var1.coupons.size(), 60));

            for (int var5 = 0; var5 < var1.coupons.size() && var5 < 60; var5++) {
               var2x.writeUtf(var1.coupons.get(var5).id, 24);
            }

            int var12 = Math.min(var1.skins.size(), 120);
            int var6 = Math.min(var2.size(), 120 - var12);
            var2x.writeVarInt(var12 + var6);

            for (int var7 = 0; var7 < var12; var7++) {
               FLPVGunSkins.Skin var8 = var1.skins.get(var7);
               var2x.writeUtf(var8.id, 16);
               var2x.writeUtf(var8.gunId, 80);
               var2x.writeUtf(var8.gunName == null ? "" : var8.gunName, 60);
               var2x.writeUtf(var8.name == null ? "" : var8.name, 40);
               var2x.writeBoolean(var8.id.equals(var1.equipped.get(var8.gunId)));
            }

            for (int var14 = 0; var14 < var6; var14++) {
               FLPVSkinMarket.Owned var15 = (FLPVSkinMarket.Owned)var2.get(var14);
               CaseSkins.Entry var9 = CaseSkins.byKey(var15.key);
               var2x.writeUtf(var15.id, 16);
               var2x.writeUtf(var9.gunId(), 80);
               var2x.writeUtf(var9.gunName(), 60);
               var2x.writeUtf(var9.name(), 40);
               var2x.writeBoolean(var15.id.equals(var1.equipped.get(var9.gunId())));
               var3.add(var15);
            }
         }

         var2x.writeInt(200000);
         var2x.writeVarInt(1024);
         var2x.writeVarInt(var3.size());

         for (FLPVSkinMarket.Owned var13 : var3) {
            var2x.writeUtf(var13.id, 16);
            var2x.writeUtf(var13.key, 48);
         }
      });
   }

   private static void sendWeapons(ServerPlayer var0) {
      List var1 = weaponsOf(var0);
      FLPVApps.send(var0, "gskin", 3, var1x -> {
         var1x.writeVarInt(Math.min(var1.size(), 200));

         for (int var2 = 0; var2 < var1.size() && var2 < 200; var2++) {
            FLPVGunSkins.Weapon var3 = (FLPVGunSkins.Weapon)var1.get(var2);
            var1x.writeUtf(var3.gunId(), 80);
            var1x.writeUtf(var3.name(), 60);
            var1x.writeVarInt(Math.max(0, var3.tier()));
            var1x.writeUtf(var3.label(), 24);
         }
      });
   }

   private static void result(ServerPlayer var0, boolean var1, String var2) {
      FLPVApps.send(var0, "gskin", 2, var2x -> {
         var2x.writeBoolean(var1);
         var2x.writeUtf(var2, 120);
      });
   }

   private static void begin(ServerPlayer var0, FriendlyByteBuf var1) {
      String var2 = var1.readUtf(24);
      String var3 = var1.readUtf(80);
      int var4 = var1.readVarInt();
      int var5 = var1.readVarInt();
      int var6 = var1.readVarInt();
      long var7 = System.currentTimeMillis();
      long[] var9 = LAST_BEGIN.get(var0.getUUID());
      if (var9 == null || var7 - var9[0] >= 2000L) {
         LAST_BEGIN.put(var0.getUUID(), new long[]{var7});
         UPLOADS.remove(var0.getUUID());
         Long var10 = FAIL_UNTIL.get(var0.getUUID());
         if (var10 != null && var7 < var10) {
            result(var0, false, "Подождите " + (var10 - var7 + 999L) / 1000L + " с: прошлая загрузка не удалась.");
         } else if (var4 >= 33 && var4 <= 200000 && var5 >= 16 && var6 >= 16 && var5 <= 1024 && var6 <= 1024) {
            FLPVGunSkins.Book var11 = book(var0.getUUID());
            synchronized (var11) {
               boolean var13 = false;

               for (FLPVGunSkins.Coupon var15 : var11.coupons) {
                  if (var15.id.equals(var2)) {
                     var13 = true;
                  }
               }

               if (!var13) {
                  result(var0, false, "Купона нет: скин уже сделан или купон не ваш.");
                  return;
               }
            }

            FLPVGunSkins.Weapon var12 = GUN_ID.matcher(var3).matches() ? weaponOf(var0, var3) : null;
            if (var12 == null) {
               result(var0, false, "Этого оружия нет в прокачке вашей фракции.");
            } else {
               FLPVGunSkins.Upload var18 = new FLPVGunSkins.Upload();
               var18.couponId = var2;
               var18.gunId = var3;
               var18.gunName = var12.name();
               var18.length = var4;
               var18.width = var5;
               var18.height = var6;
               var18.startedAt = var7;
               UPLOADS.put(var0.getUUID(), var18);
               FLPVApps.send(var0, "gskin", 4, var0x -> var0x.writeVarInt(0));
            }
         } else {
            result(var0, false, "Картинка не подходит по размеру (до 1024×1024, до 200 КБ).");
         }
      }
   }

   private static void chunk(ServerPlayer var0, FriendlyByteBuf var1) {
      FLPVGunSkins.Upload var2 = UPLOADS.get(var0.getUUID());
      if (var2 != null) {
         int var3 = var1.readVarInt();
         byte[] var4 = var1.readByteArray(24016);
         if (System.currentTimeMillis() - var2.startedAt <= 90000L
            && var3 == var2.next
            && var4.length != 0
            && var4.length <= 24000
            && var2.bytes.size() + var4.length <= var2.length) {
            var2.bytes.write(var4, 0, var4.length);
            var2.next++;
            int var5 = var2.next;
            FLPVApps.send(var0, "gskin", 4, var1x -> var1x.writeVarInt(var5));
         } else {
            UPLOADS.remove(var0.getUUID());
            penalize(var0.getUUID());
            result(var0, false, "Передача картинки прервалась. Попробуйте ещё раз.");
         }
      }
   }

   private static void end(ServerPlayer var0, FriendlyByteBuf var1) {
      FLPVGunSkins.Upload var2 = UPLOADS.remove(var0.getUUID());
      if (var2 != null) {
         String var3 = clean(var1.readUtf(64));
         byte[] var4 = var2.bytes.toByteArray();
         if (var4.length == var2.length && System.currentTimeMillis() - var2.startedAt <= 90000L) {
            MinecraftServer var5 = var0.getServer();
            io(() -> {
               String var5x = validatePng(var4, var2.width, var2.height);
               String var6 = null;
               if (var5x == null) {
                  try {
                     while (true) {
                        var6 = "gs" + String.format(Locale.ROOT, "%010x", (long)(Math.random() * 1.099511627775E12));
                        if (!Files.exists(pngFile(var6))) {
                           Files.createDirectories(pngFile(var6).getParent());
                           Files.write(pngFile(var6), var4);
                           break;
                        }
                     }
                  } catch (Exception var9) {
                     FLPV.LOGGER.error("Gun skin: cannot write the picture of {}", var6, var9);
                     var5x = "Сервер не смог сохранить картинку. Купон не потрачен.";
                     var6 = null;
                  }
               }

               String var7 = var5x;
               String var8 = var6;
               onServer(var5, () -> finishUpload(var0, var2, var3, var4, var7, var8));
            });
         } else {
            penalize(var0.getUUID());
            result(var0, false, "Передача картинки прервалась. Попробуйте ещё раз.");
         }
      }
   }

   private static void finishUpload(ServerPlayer var0, FLPVGunSkins.Upload var1, String var2, byte[] var3, String var4, String var5) {
      if (var4 != null) {
         penalize(var0.getUUID());
         result(var0, false, var4);
      } else {
         FLPVGunSkins.Book var6 = book(var0.getUUID());
         FLPVGunSkins.Skin var7 = new FLPVGunSkins.Skin();
         synchronized (var6) {
            FLPVGunSkins.Coupon var9 = null;

            for (FLPVGunSkins.Coupon var11 : var6.coupons) {
               if (var11.id.equals(var1.couponId)) {
                  var9 = var11;
               }
            }

            if (var9 == null) {
               try {
                  Files.deleteIfExists(pngFile(var5));
               } catch (Exception var14) {
               }

               penalize(var0.getUUID());
               result(var0, false, "Купона нет: скин уже сделан или купон не ваш.");
               return;
            }

            var6.coupons.remove(var9);
            var7.voucherId = var9.voucherId;
            var7.wipeId = var9.wipeId;
            var7.id = var5;
            var7.gunId = var1.gunId;
            var7.gunName = var1.gunName;
            var7.name = var2.isEmpty() ? var1.gunName : var2;
            var7.at = System.currentTimeMillis();
            var6.skins.add(var7);
            save(var0.getUUID(), var6);
         }

         synchronized (PNG_CACHE) {
            PNG_CACHE.put(var7.id, var3);
         }

         FLPVActionLog.log(var0.getGameProfile().getName(), "Скин оружия", "создан", var7.id + " · " + var7.gunId);
         result(var0, true, "Скин сохранён до конца вайпа. Он в «Инвентаре»: экипируйте его.");
         sendState(var0);
      }
   }

   private static void penalize(UUID var0) {
      FAIL_UNTIL.put(var0, System.currentTimeMillis() + 20000L);
   }

   public static String validatePng(byte[] var0, int var1, int var2) {
      if (var0 != null && var0.length >= 33 && var0.length <= 200000) {
         byte[] var3 = new byte[]{-119, 80, 78, 71, 13, 10, 26, 10};

         for (int var4 = 0; var4 < var3.length; var4++) {
            if (var0[var4] != var3[var4]) {
               return "Файл не картинка PNG.";
            }
         }

         int var19 = (var0[16] & 255) << 24 | (var0[17] & 255) << 16 | (var0[18] & 255) << 8 | var0[19] & 255;
         int var5 = (var0[20] & 255) << 24 | (var0[21] & 255) << 16 | (var0[22] & 255) << 8 | var0[23] & 255;
         if (var19 == var1 && var5 == var2 && var19 >= 16 && var5 >= 16 && var19 <= 1024 && var5 <= 1024) {
            try {
               BufferedImage var6 = ImageIO.read(new ByteArrayInputStream(var0));
               if (var6 != null && var6.getWidth() == var1 && var6.getHeight() == var2) {
                  int[] var7 = var6.getRGB(0, 0, var1, var2, null, 0, var1);
                  long var8 = 0L;
                  int var10 = 0;
                  boolean var11 = false;

                  for (int var15 : var7) {
                     if (var15 >>> 24 > 16) {
                        var8++;
                        int var16 = var15 & 16777215;
                        if (var8 == 1L) {
                           var10 = var16;
                        } else if (var16 != var10) {
                           var11 = true;
                        }
                     }
                  }

                  if (var8 < 200L || var8 < (long)(0.012 * var1 * var2)) {
                     return "Картинка почти прозрачная: оружие стало бы невидимым.";
                  } else {
                     return !var11 ? "Картинка одного цвета: закрасьте оружие с деталями." : null;
                  }
               } else {
                  return "Картинка повреждена.";
               }
            } catch (LinkageError var17) {
               return null;
            } catch (Throwable var18) {
               return "Картинка повреждена.";
            }
         } else {
            return "Размер картинки не совпадает с заявленным.";
         }
      } else {
         return "Файл не картинка PNG.";
      }
   }

   private static String clean(String var0) {
      String var1 = var0 == null ? "" : var0.replaceAll("[§&\\p{Cntrl}]", "").trim();
      return var1.length() > 24 ? var1.substring(0, 24) : var1;
   }

   public static void equip(ServerPlayer var0, String var1, String var2) {
      FLPVGunSkins.Book var3 = book(var0.getUUID());
      synchronized (var3) {
         if (var1.isEmpty()) {
            if (!GUN_ID.matcher(var2).matches()) {
               return;
            }

            var3.equipped.remove(var2);
         } else {
            CaseSkins.Entry var5 = CaseSkins.byKey(FLPVSkinMarket.keyOf(var0.getUUID(), var1));
            if (var5 != null) {
               var3.equipped.put(var5.gunId(), var1);
            } else {
               FLPVGunSkins.Skin var6 = find(var3, var1);
               if (var6 == null) {
                  return;
               }

               var3.equipped.put(var6.gunId, var6.id);
            }
         }

         save(var0.getUUID(), var3);
      }

      refresh(var0);
      sendState(var0);
   }

   private static FLPVGunSkins.Skin find(FLPVGunSkins.Book var0, String var1) {
      for (FLPVGunSkins.Skin var3 : var0.skins) {
         if (var3.id.equals(var1)) {
            return var3;
         }
      }

      return null;
   }

   private static String gunIdOf(ItemStack var0) {
      if (var0.isEmpty()) {
         return null;
      } else {
         try {
            IGun var1 = IGun.getIGunOrNull(var0);
            if (var1 == null) {
               return null;
            } else {
               ResourceLocation var2 = var1.getGunId(var0);
               return var2 == null ? null : var2.toString();
            }
         } catch (Throwable var3) {
            return null;
         }
      }
   }

   public static String skinOf(ItemStack var0) {
      CompoundTag var1 = var0.getTag();
      return var1 == null ? "" : var1.getString("FlpvSkin");
   }

   public static void unequip(ServerPlayer var0, String var1) {
      FLPVGunSkins.Book var2 = book(var0.getUUID());
      synchronized (var2) {
         if (!var2.equipped.values().removeIf(var1::equals)) {
            return;
         }

         save(var0.getUUID(), var2);
      }

      refresh(var0);
   }

   public static boolean setSkin(ItemStack var0, String var1, UUID var2) {
      if (!SKIN_ID.matcher(var1).matches() && CaseSkins.byTag(var1) == null) {
         return false;
      } else {
         CompoundTag var3 = var0.getOrCreateTag();
         if (var1.equals(var3.getString("FlpvSkin")) && var2.toString().equals(var3.getString("FlpvSkinOwner"))) {
            return false;
         } else {
            var3.putString("FlpvSkin", var1);
            var3.putString("FlpvSkinOwner", var2.toString());
            return true;
         }
      }
   }

   public static boolean strip(ItemStack var0) {
      CompoundTag var1 = var0.getTag();
      if (var1 != null && var1.contains("FlpvSkin")) {
         var1.remove("FlpvSkin");
         var1.remove("FlpvSkinOwner");
         if (var1.isEmpty()) {
            var0.setTag(null);
         }

         return true;
      } else {
         return false;
      }
   }

   public static boolean stripOwned(ItemStack var0, UUID var1) {
      return var0 != null && !var0.isEmpty() && ownedBy(var0, var1) && strip(var0);
   }

   private static boolean ownedBy(ItemStack var0, UUID var1) {
      CompoundTag var2 = var0.getTag();
      return var2 != null && var2.contains("FlpvSkin") && var1.toString().equals(var2.getString("FlpvSkinOwner"));
   }

   public static boolean refresh(ServerPlayer var0) {
      FLPVGunSkins.Book var1 = book(var0.getUUID());
      Inventory var2 = var0.getInventory();
      boolean var3 = false;

      for (List<ItemStack> var5 : List.of(var2.items, var2.offhand, var2.armor)) {
         for (ItemStack var7 : var5) {
            if (!var7.isEmpty()) {
               String var8 = gunIdOf(var7);
               if (var8 != null) {
                  String var9;
                  synchronized (var1) {
                     var9 = var1.equipped.get(var8);
                  }

                  if (var9 != null && var9.startsWith("gk")) {
                     String var10 = FLPVSkinMarket.keyOf(var0.getUUID(), var9);
                     if (var10 == null) {
                        synchronized (var1) {
                           var1.equipped.remove(var8);
                           save(var0.getUUID(), var1);
                        }

                        var9 = null;
                     } else {
                        var9 = "gc_" + var10;
                     }
                  }

                  if (var9 != null) {
                     var3 |= setSkin(var7, var9, var0.getUUID());
                  } else if (ownedBy(var7, var0.getUUID())) {
                     var3 |= strip(var7);
                  } else if (foreignSkin(var7, var0.getUUID())) {
                     var3 |= strip(var7);
                  }
               }
            }
         }
      }

      if (var3) {
         var0.containerMenu.broadcastChanges();
      }

      return var3;
   }

   @SubscribeEvent
   public static void onPlayerTick(PlayerTickEvent var0) {
      if (var0.phase == Phase.END && var0.player instanceof ServerPlayer var1) {
         if ((var1.tickCount + var1.getId()) % 20 == 0) {
            try {
               FLPVGunSkins.Book var8 = book(var1.getUUID());
               boolean var3;
               synchronized (var8) {
                  var3 = !var8.equipped.isEmpty() || !var8.skins.isEmpty();
               }

               if (!var3) {
                  var3 = !FLPVSkinMarket.owned(var1.getUUID()).isEmpty() || hasCaseTag(var1);
               }

               if (var3) {
                  refresh(var1);
               }
            } catch (Throwable var7) {
               FLPV.LOGGER.warn("Gun skin: refresh of {} failed: {}", var1.getGameProfile().getName(), var7.toString());
            }
         }
      }
   }

   private static boolean hasCaseTag(ServerPlayer var0) {
      for (ItemStack var2 : var0.getInventory().items) {
         CompoundTag var3 = var2.getTag();
         if (var3 != null) {
            if (var3.getString("FlpvSkin").startsWith("gc_") && var0.getUUID().toString().equals(var3.getString("FlpvSkinOwner"))) {
               return true;
            }

            if (foreignSkin(var2, var0.getUUID())) {
               return true;
            }
         }
      }

      return false;
   }

   private static boolean foreignSkin(ItemStack var0, UUID var1) {
      CompoundTag var2 = var0.getTag();
      if (var2 != null && !var2.getString("FlpvSkin").isEmpty()) {
         String var3 = var2.getString("FlpvSkinOwner");
         return !var3.isEmpty() && !var3.equals(var1.toString());
      } else {
         return false;
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onToss(ItemTossEvent var0) {
      if (var0.getPlayer() instanceof ServerPlayer var1) {
         ItemStack var3 = var0.getEntity().getItem();
         if (ownedBy(var3, var1.getUUID()) && strip(var3)) {
            var0.getEntity().setItem(var3.copy());
         }
      }
   }

   @SubscribeEvent
   public static void onPickup(ItemPickupEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1 && gunIdOf(var0.getStack()) != null) {
         refresh(var1);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onDeath(LivingDeathEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         stripOwn(var1);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onDrops(LivingDropsEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         var0.getDrops().forEach(var1x -> {
            if (ownedBy(var1x.getItem(), var1.getUUID())) {
               strip(var1x.getItem());
            }
         });
      }
   }

   public static void stripOwn(ServerPlayer var0) {
      Inventory var1 = var0.getInventory();

      for (List<ItemStack> var3 : List.of(var1.items, var1.offhand, var1.armor)) {
         for (ItemStack var5 : var3) {
            if (!var5.isEmpty() && ownedBy(var5, var0.getUUID())) {
               strip(var5);
            }
         }
      }
   }

   @SubscribeEvent
   public static void onLogout(PlayerLoggedOutEvent var0) {
      UPLOADS.remove(var0.getEntity().getUUID());
      LAST_BEGIN.remove(var0.getEntity().getUUID());
      FETCH_RATE.remove(var0.getEntity().getUUID());
      SENT.remove(var0.getEntity().getUUID());
      SENT_BYTES.remove(var0.getEntity().getUUID());
      FAIL_UNTIL.remove(var0.getEntity().getUUID());
   }

   public static void handleFetch(ServerPlayer var0, int var1, FriendlyByteBuf var2) {
      if (var1 == 1) {
         String var3 = var2.readUtf(16);
         if (SKIN_ID.matcher(var3).matches()) {
            long var4 = System.currentTimeMillis();
            long[] var6 = FETCH_RATE.computeIfAbsent(var0.getUUID(), var2x -> new long[]{var4, 0L});
            if (var4 - var6[0] > 4000L) {
               var6[0] = var4;
               var6[1] = 0L;
            }

            if (++var6[1] <= 8L) {
               Map var7 = SENT.computeIfAbsent(var0.getUUID(), var0x -> new HashMap<>());
               Long var8 = (Long)var7.get(var3);
               if (var8 == null || var4 - var8 >= 20000L) {
                  if (var7.size() > 300) {
                     var7.clear();
                  }

                  var7.put(var3, var4);
                  byte[] var9;
                  synchronized (PNG_CACHE) {
                     var9 = PNG_CACHE.get(var3);
                  }

                  if (var9 != null) {
                     sendSkin(var0, var3, var9);
                  } else {
                     io(() -> {
                        try {
                           Path var2x = pngFile(var3);
                           if (!Files.exists(var2x)) {
                              return;
                           }

                           byte[] var3x = Files.readAllBytes(var2x);
                           if (var3x.length > 480000) {
                              return;
                           }

                           synchronized (PNG_CACHE) {
                              PNG_CACHE.put(var3, var3x);
                           }

                           onServer(var0.getServer(), () -> sendSkin(var0, var3, var3x));
                        } catch (Throwable var7x) {
                           FLPV.LOGGER.warn("Gun skin: cannot read {}: {}", var3, var7x.toString());
                        }
                     });
                  }
               }
            }
         }
      }
   }

   public static boolean chargeBytes(UUID var0, int var1, long var2) {
      long[] var4 = SENT_BYTES.computeIfAbsent(var0, var2x -> new long[]{var2, 0L});
      if (var2 - var4[0] > 60000L) {
         var4[0] = var2;
         var4[1] = 0L;
      }

      if (var4[1] + var1 > 3000000L) {
         return false;
      } else {
         var4[1] += var1;
         return true;
      }
   }

   private static void sendSkin(ServerPlayer var0, String var1, byte[] var2) {
      if (!var0.hasDisconnected()) {
         if (!chargeBytes(var0.getUUID(), var2.length, System.currentTimeMillis())) {
            Map var3 = SENT.get(var0.getUUID());
            if (var3 != null) {
               var3.remove(var1);
            }
         } else {
            FLPVApps.send(var0, "gskinf", 1, var2x -> {
               var2x.writeUtf(var1, 16);
               var2x.writeByteArray(var2);
            });
         }
      }
   }

   public static void resetBeginCooldownForTests() {
      LAST_BEGIN.clear();
      FAIL_UNTIL.clear();
   }

   public static boolean failPauseForTests(UUID var0) {
      Long var1 = FAIL_UNTIL.get(var0);
      return var1 != null && System.currentTimeMillis() < var1;
   }

   public static byte[] pngForTests(String var0) {
      try {
         return Files.readAllBytes(pngFile(var0));
      } catch (Exception var2) {
         return null;
      }
   }

   public static List<FLPVGunSkins.Skin> skinsForTests(UUID var0) {
      FLPVGunSkins.Book var1 = book(var0);
      synchronized (var1) {
         return new ArrayList<>(var1.skins);
      }
   }

   public static final class Book {
      public List<FLPVGunSkins.Coupon> coupons = new ArrayList<>();
      public List<FLPVGunSkins.Skin> skins = new ArrayList<>();
      public Map<String, String> equipped = new HashMap<>();
   }

   public static final class Coupon {
      public String id;
      public long at;
      public String voucherId;
      public Integer wipeId;
   }

   public static final class Skin {
      public String id;
      public String gunId;
      public String gunName;
      public String name;
      public long at;
      public String voucherId;
      public Integer wipeId;
   }

   private static final class Upload {
      String couponId;
      String gunId;
      String gunName;
      int length;
      int width;
      int height;
      int next;
      long startedAt;
      ByteArrayOutputStream bytes = new ByteArrayOutputStream();
   }

   public record Weapon(String gunId, String name, int tier, String label) {
   }
}
