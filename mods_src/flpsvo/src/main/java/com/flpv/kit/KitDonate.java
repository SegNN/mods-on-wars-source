package com.flpv.kit;

import com.flpv.apps.FLPVApps;
import com.flpv.apps.FLPVJson;
import com.flpv.look.FLPVMaskShop;
import com.flpv.org.FLPVPmcFaction;
import com.flpv.server.FLPVBackendClient;
import com.flpv.server.FLPVRecruitPath;
import com.flpv.server.FLPVUserDataManager;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.server.admin.FLPVLogTypes;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentHashMap.KeySetView;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;

public final class KitDonate {
   public static final int C_STATE = 20;
   public static final int C_BUY = 21;
   public static final String PERSONAL = "Личная вещь: купил один раз, надевает только владелец";
   public static final String DROPS = "Выпадает при смерти, новую бесплатно даст шкафчик";
   public static final String STAYS = "При смерти остаётся на вас, как любой рюкзак";
   public static final String NVG_SAME = "Видит так же, как обычный ПНВ: отличается только видом";
   private static final Map<String, KitDonate.Thing> THINGS = new LinkedHashMap<>();
   private static final Map<String, List<KitCamo>> COLOURS = Map.of(
      "veil",
      List.of(KitCamo.OLIVE, KitCamo.COYOTE, KitCamo.BLACK, KitCamo.WHITE, KitCamo.EMR, KitCamo.MULTICAM),
      "pack_rpg",
      List.of(KitCamo.COYOTE, KitCamo.OLIVE, KitCamo.BLACK, KitCamo.WHITE, KitCamo.EMR),
      "helmet_heavy",
      List.of(KitCamo.BLACK, KitCamo.OLIVE, KitCamo.COYOTE, KitCamo.WHITE, KitCamo.EMR)
   );
   private static volatile Map<Item, KitDonate.Thing> byItem;
   private static final Map<UUID, Set<String>> OWNED = new ConcurrentHashMap<>();
   private static final Map<UUID, Long> LAST_BUY = new ConcurrentHashMap<>();
   private static boolean loaded;
   private static Map<String, Integer> prices;
   private static final String[] CURIOS = new String[]{"flpv_eyes", "flpv_watch", "flpv_gloves", "flpv_belt", "backpack", "back", "flpv_face"};

   public static String atDeath(KitDonate.Thing var0) {
      return var0.slot() == KitSlot.BACKPACK ? "При смерти остаётся на вас, как любой рюкзак" : "Выпадает при смерти, новую бесплатно даст шкафчик";
   }

   public static List<KitCamo> colours(KitDonate.Thing var0) {
      return COLOURS.getOrDefault(var0.geo().substring(4), List.of());
   }

   public static boolean colourOpen(KitCamo var0, KitFaction var1) {
      return var0 != KitCamo.EMR && var0 != KitCamo.MULTICAM || var0.faction.openTo(var1);
   }

   private static void add(KitSlot var0, KitAnchor var1, KitDonate.Rarity var2, String... var3) {
      for (String var7 : var3) {
         THINGS.put("kit_don_" + var7, new KitDonate.Thing("kit_don_" + var7, "don_" + var7, var0, var2, var1, null, KitFaction.ANY));
      }
   }

   private static void war(KitSlot var0, KitAnchor var1, KitDonate.Rarity var2, KitFaction var3, KitDonate.Role var4, String var5) {
      THINGS.put("kit_don_" + var5, new KitDonate.Thing("kit_don_" + var5, "don_" + var5, var0, var2, var1, var4, var3));
   }

   private static boolean sideOk(ServerPlayer var0, KitDonate.Thing var1) {
      return var1.side() == KitFaction.ANY || var0.hasPermissions(2) || FLPVPmcFaction.isMember(var0.getUUID()) || var1.side().openTo(KitServer.sideOf(var0));
   }

   public static Collection<KitDonate.Thing> things() {
      return THINGS.values();
   }

   public static KitDonate.Thing thing(String var0) {
      return var0 == null ? null : THINGS.get(var0);
   }

   public static KitDonate.Thing of(Item var0) {
      if (!(var0 instanceof KitModelItem)) {
         return null;
      } else {
         Map<Item, KitDonate.Thing> var1 = byItem;
         if (var1 == null) {
            var1 = new IdentityHashMap<>();

            for (KitDonate.Thing var3 : THINGS.values()) {
               Item var4 = (Item)ForgeRegistries.ITEMS.getValue(new ResourceLocation("flpv", var3.id()));
               if (var4 != null) {
                  var1.put(var4, var3);
               }
            }

            byItem = var1;
         }

         return var1.get(var0);
      }
   }

   public static boolean is(Item var0) {
      return of(var0) != null;
   }

   static void tooltip(Item var0, List<Component> var1) {
      KitDonate.Thing var2 = of(var0);
      if (var2 != null) {
         var1.add(
            Component.literal(var2.rarity().label.charAt(0) + var2.rarity().label.substring(1).toLowerCase(Locale.ROOT) + " качество, донат")
               .withStyle(var1x -> var1x.withColor(var2.rarity().color & 16777215))
         );
         if (var2.role() != null) {
            var1.add(Component.literal("Класс: " + var2.role().title.toLowerCase(Locale.ROOT).replace("бпла", "БПЛА")).withStyle(ChatFormatting.GRAY));
         }

         if (var2.side() != KitFaction.ANY) {
            var1.add(Component.literal(var2.side() == KitFaction.RF ? "Только для РФ" : "Только для НАТО").withStyle(ChatFormatting.GRAY));
         }

         if (!colours(var2).isEmpty()) {
            var1.add(Component.literal("Расцветок: " + colours(var2).size() + ", цвет меняется в шкафчике").withStyle(ChatFormatting.GRAY));
         }

         if (var2.slot() == KitSlot.NVG) {
            var1.add(Component.literal("Видит так же, как обычный ПНВ: отличается только видом").withStyle(ChatFormatting.GRAY));
         }

         if (note(var2) != null) {
            var1.add(Component.literal(note(var2)).withStyle(ChatFormatting.GRAY));
         }

         var1.add(Component.literal("Личная вещь: купил один раз, надевает только владелец").withStyle(ChatFormatting.GRAY));
         var1.add(Component.literal(atDeath(var2)).withStyle(ChatFormatting.GRAY));
      }
   }

   public static String note(KitDonate.Thing var0) {
      return var0.slot() == KitSlot.HCOVER
         ? "Меняет вид надетого шлема, защита остаётся его"
         : (var0.slot() == KitSlot.HEADGEAR ? "Надевается вместо шлема и не защищает" : null);
   }

   private KitDonate() {
   }

   private static Path file() {
      return FLPVJson.dir().resolve("kit_donate.json");
   }

   private static synchronized void ensureLoaded() {
      if (!loaded) {
         loaded = true;
         OWNED.clear();
         KitDonate.Store var0 = FLPVJson.read(file(), KitDonate.Store.class);
         if (var0 != null && var0.owned != null) {
            for (Entry var2 : var0.owned.entrySet()) {
               try {
                  KeySetView var3 = ConcurrentHashMap.newKeySet();
                  if (var2.getValue() != null) {
                     var3.addAll((Collection)var2.getValue());
                  }

                  if (!var3.isEmpty()) {
                     OWNED.put(UUID.fromString((String)var2.getKey()), var3);
                  }
               } catch (IllegalArgumentException var4) {
               }
            }
         }
      }
   }

   private static synchronized void save() {
      KitDonate.Store var0 = new KitDonate.Store();
      var0.version = 1;

      for (Entry var2 : OWNED.entrySet()) {
         if (!((Set)var2.getValue()).isEmpty()) {
            var0.owned.put(((UUID)var2.getKey()).toString(), new ArrayList<>((Collection<? extends String>)var2.getValue()));
         }
      }

      FLPVJson.write(file(), var0, false);
   }

   public static synchronized Map<String, Integer> prices() {
      if (prices != null) {
         return prices;
      } else {
         Path var0 = FLPVJson.dir().resolve("kit_donate_prices.json");
         KitDonate.Prices var1 = FLPVJson.read(var0, KitDonate.Prices.class);
         boolean var2 = var1 == null || var1.version < 1;
         if (var1 == null) {
            var1 = new KitDonate.Prices();
         }

         if (var1.prices == null) {
            var1.prices = new LinkedHashMap<>();
         }

         var1.version = 1;
         LinkedHashMap var3 = new LinkedHashMap();

         for (KitDonate.Thing var5 : THINGS.values()) {
            if (var1.prices.putIfAbsent(var5.id(), var5.rarity().coins) == null) {
               var2 = true;
            }

            Integer var6 = var1.prices.get(var5.id());
            var3.put(var5.id(), var6 == null ? 0 : Math.max(0, var6));
         }

         if (var2) {
            FLPVJson.write(var0, var1, true);
         }

         prices = var3;
         return var3;
      }
   }

   public static boolean owns(UUID var0, String var1) {
      ensureLoaded();
      Set var2 = OWNED.get(var0);
      return var2 != null && var2.contains(var1);
   }

   public static boolean may(ServerPlayer var0, Item var1) {
      KitDonate.Thing var2 = of(var1);
      return var2 == null || var0.isCreative() || owns(var0.getUUID(), var2.id());
   }

   public static void give(UUID var0, String var1) {
      if (THINGS.containsKey(var1)) {
         ensureLoaded();
         OWNED.computeIfAbsent(var0, var0x -> ConcurrentHashMap.newKeySet()).add(var1);
         save();
      }
   }

   public static boolean take(UUID var0, String var1) {
      ensureLoaded();
      Set var2 = OWNED.get(var0);
      if (var2 != null && var2.remove(var1)) {
         save();
         return true;
      } else {
         return false;
      }
   }

   public static String buy(ServerPlayer var0, String var1) {
      KitDonate.Thing var2 = THINGS.get(var1);
      if (var2 == null) {
         return "Такой вещи нет.";
      } else if (owns(var0.getUUID(), var1)) {
         return "Эта вещь уже ваша: она в шкафчике.";
      } else if (!sideOk(var0, var2)) {
         return var2.side() == KitFaction.RF ? "Эта вещь только для РФ." : "Эта вещь только для НАТО.";
      } else {
         int var3 = prices().getOrDefault(var1, 0);
         if (var3 <= 0) {
            return "Сейчас это не продаётся.";
         } else {
            String var4 = var0.getGameProfile().getName();
            synchronized (FLPVUserDataManager.class) {
               FLPVUserDataManager.UserData var6 = FLPVUserDataManager.getUserData(var0.getUUID(), var4);
               if (var6 == null) {
                  return "Данные игрока недоступны.";
               }

               if (var6.coins < var3) {
                  return "Не хватает FP коинов: нужно " + var3 + ", у вас " + var6.coins + ".";
               }

               String var7 = FLPVUserDataManager.coinSpendRefusal(var0, var6);
               if (var7 != null) {
                  return var7;
               }

               var6.coins -= var3;
               FLPVUserDataManager.saveUserData(var4, var6);
               give(var0.getUUID(), var1);
               FLPVBackendClient.syncUserDataAsync(var4, var6);
            }

            FLPVUserDataManager.triggerSync(var0);
            FLPVActionLog.log(
               FLPVLogTypes.Type.DONATE_BUY,
               var4,
               "Донат",
               var4 + " купил аксессуар «" + title(var2) + "» (" + var2.rarity().label.toLowerCase(Locale.ROOT) + ") за " + var3 + " FP (списано с профиля).",
               -var3,
               "FP"
            );
            return null;
         }
      }
   }

   private static String title(KitDonate.Thing var0) {
      Item var1 = (Item)ForgeRegistries.ITEMS.getValue(new ResourceLocation("flpv", var0.id()));
      return var1 == null ? var0.id() : var1.getDescription().getString();
   }

   public static void send(ServerPlayer var0) {
      ensureLoaded();
      FLPVUserDataManager.UserData var1 = FLPVUserDataManager.getUserData(var0.getUUID(), var0.getGameProfile().getName());
      Set<String> var2 = OWNED.get(var0.getUUID());
      KitNetwork.send(var0, new KitNetwork.Donate(prices(), var2 == null ? Set.of() : new LinkedHashSet<>(var2), var1 == null ? 0 : var1.coins));
   }

   static void handle(ServerPlayer var0, int var1, FriendlyByteBuf var2) {
      if (var1 == 21) {
         String var3 = var2.readUtf(64);
         long var4 = System.currentTimeMillis();
         Long var6 = LAST_BUY.get(var0.getUUID());
         if (var6 != null && var4 - var6 < 600L) {
            return;
         }

         LAST_BUY.put(var0.getUUID(), var4);
         String var7 = FLPVRecruitPath.shopRefusal(var0, null);
         String var8 = var7 != null ? var7 : buy(var0, var3);
         FLPVApps.send(var0, "mask", 2, var1x -> {
            var1x.writeBoolean(var8 == null);
            var1x.writeUtf(var8 == null ? "Куплено навсегда! Надевается в шкафчике (СНАРЯЖЕНИЕ), только вами." : var8, 120);
         });
         FLPVMaskShop.sendState(var0);
      }

      send(var0);
   }

   @SubscribeEvent
   public static void onPlayerTick(PlayerTickEvent var0) {
      if (var0.phase == Phase.END && var0.player instanceof ServerPlayer var1 && var1.tickCount % 40 == 17 && !var1.isCreative()) {
         if (strip(var1) > 0) {
            var1.displayClientMessage(Component.literal("Эту вещь надевает только тот, кто её купил").withStyle(ChatFormatting.RED), true);
         }
      }
   }

   public static int strip(ServerPlayer var0) {
      int var1 = 0;
      ICuriosItemHandler var2 = (ICuriosItemHandler)CuriosApi.getCuriosInventory(var0).resolve().orElse(null);
      if (var2 != null) {
         for (String var6 : CURIOS) {
            ICurioStacksHandler var7 = (ICurioStacksHandler)var2.getCurios().get(var6);
            if (var7 != null && var7.getSlots() >= 1) {
               ItemStack var8 = var7.getStacks().getStackInSlot(0);
               if (!var8.isEmpty() && !may(var0, var8.getItem())) {
                  var7.getStacks().setStackInSlot(0, ItemStack.EMPTY);
                  KitServer.unpack(var0, var8);
                  var1++;
               }
            }
         }
      }

      if (!may(var0, var0.getItemBySlot(EquipmentSlot.HEAD).getItem())) {
         var0.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
         var1++;
      }

      var1 += stripParts(var0, EquipmentSlot.HEAD, KitAnchor.HELMET);
      var1 += stripParts(var0, EquipmentSlot.CHEST, KitAnchor.BODY);
      var1 += stripParts(var0, EquipmentSlot.LEGS, KitAnchor.BODY);
      ItemStack var12 = var0.getItemBySlot(EquipmentSlot.CHEST);
      CompoundTag var13 = var12.isEmpty() ? null : var12.getTagElement("flpv_kit");
      if (var13 != null && var13.contains("att")) {
         for (Entry var15 : KitData.attachments(var12).entrySet()) {
            if (!may(var0, ((KitData.Part)var15.getValue()).item())) {
               KitData.setAttachment(var12, (KitAnchor)var15.getKey(), null);
               var1++;
            }
         }
      }

      return var1;
   }

   private static int stripParts(ServerPlayer var0, EquipmentSlot var1, KitAnchor[] var2) {
      ItemStack var3 = var0.getItemBySlot(var1);
      if (!var3.isEmpty() && var3.getTagElement("flpv_kit") != null) {
         int var4 = 0;

         for (KitAnchor var8 : var2) {
            KitData.Part var9 = var8.carrier() == var1 ? KitData.helmetPart(var3, var8) : null;
            if (var9 != null && !may(var0, var9.item())) {
               KitData.setHelmetPart(var3, var8, null);
               var4++;
            }
         }

         return var4;
      } else {
         return 0;
      }
   }

   public static void testReset() {
      OWNED.clear();
      LAST_BUY.clear();
      prices = null;
      loaded = true;
   }

   static {
      add(KitSlot.EYES, null, KitDonate.Rarity.COMMON, "glasses_round");
      add(KitSlot.EYES, null, KitDonate.Rarity.UNCOMMON, "glasses_3d");
      add(KitSlot.EYES, null, KitDonate.Rarity.RARE, "glasses_matrix", "glasses_deal");
      add(KitSlot.EYES, null, KitDonate.Rarity.EPIC, "glasses_scouter");
      add(KitSlot.EYES, null, KitDonate.Rarity.EXCLUSIVE, "glasses_visor");
      add(KitSlot.WATCH, null, KitDonate.Rarity.COMMON, "watch_min", "brace_para");
      add(KitSlot.WATCH, null, KitDonate.Rarity.UNCOMMON, "watch_montana", "brace_spike");
      add(KitSlot.WATCH, null, KitDonate.Rarity.RARE, "brace_gold");
      add(KitSlot.WATCH, null, KitDonate.Rarity.EPIC, "watch_alien");
      add(KitSlot.WATCH, null, KitDonate.Rarity.EXCLUSIVE, "watch_pip");
      add(KitSlot.GLOVES, null, KitDonate.Rarity.COMMON, "gloves_driver");
      add(KitSlot.GLOVES, null, KitDonate.Rarity.UNCOMMON, "gloves_bones", "gloves_club");
      add(KitSlot.GLOVES, null, KitDonate.Rarity.RARE, "gloves_merc");
      add(KitSlot.GLOVES, null, KitDonate.Rarity.EPIC, "gloves_winter");
      add(KitSlot.GLOVES, null, KitDonate.Rarity.EXCLUSIVE, "gloves_snap");
      add(KitSlot.BELT, null, KitDonate.Rarity.COMMON, "belt_brown", "belt_black");
      add(KitSlot.BELT, null, KitDonate.Rarity.RARE, "belt_western");
      add(KitSlot.BELT, null, KitDonate.Rarity.EPIC, "belt_night");
      add(KitSlot.BELT, null, KitDonate.Rarity.EXCLUSIVE, "belt_champion");
      add(KitSlot.BACKPACK, null, KitDonate.Rarity.COMMON, "pack_city");
      add(KitSlot.BACKPACK, null, KitDonate.Rarity.UNCOMMON, "pack_chest", "pack_stalker");
      add(KitSlot.BACKPACK, null, KitDonate.Rarity.RARE, "pack_courier", "pack_shell");
      add(KitSlot.BACKPACK, null, KitDonate.Rarity.EPIC, "pack_katana", "pack_kawaii");
      add(KitSlot.BACKPACK, null, KitDonate.Rarity.EXCLUSIVE, "pack_jet");
      add(KitSlot.POUCHES, KitAnchor.HANG_R, KitDonate.Rarity.COMMON, "pouch_tushenka");
      add(KitSlot.POUCHES, KitAnchor.HANG_R, KitDonate.Rarity.UNCOMMON, "pouch_duck");
      add(KitSlot.POUCHES, KitAnchor.BELLY, KitDonate.Rarity.UNCOMMON, "pouch_noodle");
      add(KitSlot.POUCHES, KitAnchor.HANG_R, KitDonate.Rarity.RARE, "pouch_bear", "pouch_cola");
      add(KitSlot.POUCHES, KitAnchor.PLACARD, KitDonate.Rarity.RARE, "pouch_tetris");
      add(KitSlot.POUCHES, KitAnchor.HANG_R, KitDonate.Rarity.EPIC, "pouch_cube");
      add(KitSlot.PATCHES, KitAnchor.PATCH_CHEST, KitDonate.Rarity.EXCLUSIVE, "patch_reactor");
      add(KitSlot.NVG, KitAnchor.NVG, KitDonate.Rarity.EPIC, "nvg_nato", "nvg_ru");
      war(KitSlot.HEADGEAR, null, KitDonate.Rarity.COMMON, KitFaction.ANY, KitDonate.Role.SCOUT, "cap_op");
      war(KitSlot.HEADGEAR, null, KitDonate.Rarity.COMMON, KitFaction.ANY, KitDonate.Role.SCOUT, "beanie");
      war(KitSlot.HEADGEAR, null, KitDonate.Rarity.UNCOMMON, KitFaction.NATO, KitDonate.Role.SNIPER, "boonie");
      war(KitSlot.HEADGEAR, null, KitDonate.Rarity.UNCOMMON, KitFaction.RF, KitDonate.Role.ANYONE, "ushanka");
      war(KitSlot.HCOVER, KitAnchor.HCOVER, KitDonate.Rarity.EXCLUSIVE, KitFaction.RF, KitDonate.Role.ASSAULT, "helmet_heavy");
      war(KitSlot.HCOVER, KitAnchor.HCOVER, KitDonate.Rarity.EXCLUSIVE, KitFaction.NATO, KitDonate.Role.ASSAULT, "helmet_jaw");
      war(KitSlot.HBAND, KitAnchor.BAND, KitDonate.Rarity.UNCOMMON, KitFaction.ANY, KitDonate.Role.GUNNER, "helm_band");
      war(KitSlot.HLIGHT_R, KitAnchor.RAIL_R, KitDonate.Rarity.RARE, KitFaction.ANY, KitDonate.Role.ASSAULT, "helm_cam");
      war(KitSlot.FACE, null, KitDonate.Rarity.COMMON, KitFaction.ANY, KitDonate.Role.ASSAULT, "mask_mesh");
      war(KitSlot.FACE, null, KitDonate.Rarity.UNCOMMON, KitFaction.ANY, KitDonate.Role.SCOUT, "mask_jaw");
      war(KitSlot.FACE, null, KitDonate.Rarity.RARE, KitFaction.RF, KitDonate.Role.SAPPER, "gas_pmk");
      war(KitSlot.FACE, null, KitDonate.Rarity.RARE, KitFaction.ANY, KitDonate.Role.SNIPER, "veil");
      war(KitSlot.FACE, null, KitDonate.Rarity.EPIC, KitFaction.NATO, KitDonate.Role.SAPPER, "gas_m50");
      war(KitSlot.FACE, null, KitDonate.Rarity.EPIC, KitFaction.ANY, KitDonate.Role.ASSAULT, "mask_ballistic");
      war(KitSlot.EYES, null, KitDonate.Rarity.COMMON, KitFaction.ANY, KitDonate.Role.SNIPER, "goggles_snow");
      war(KitSlot.EYES, null, KitDonate.Rarity.EPIC, KitFaction.ANY, KitDonate.Role.DRONE, "eye_hud");
      war(KitSlot.NECK, KitAnchor.NECK, KitDonate.Rarity.COMMON, KitFaction.ANY, KitDonate.Role.ANYONE, "scarf");
      war(KitSlot.NECK, KitAnchor.NECK, KitDonate.Rarity.COMMON, KitFaction.ANY, KitDonate.Role.ANYONE, "tags");
      war(KitSlot.NECK, KitAnchor.NECK, KitDonate.Rarity.UNCOMMON, KitFaction.NATO, KitDonate.Role.ASSAULT, "collar");
      war(KitSlot.BACKPACK, null, KitDonate.Rarity.RARE, KitFaction.ANY, KitDonate.Role.MEDIC, "pack_medic");
      war(KitSlot.BACKPACK, null, KitDonate.Rarity.EPIC, KitFaction.NATO, KitDonate.Role.RADIO, "pack_radio");
      war(KitSlot.BACKPACK, null, KitDonate.Rarity.EPIC, KitFaction.NATO, KitDonate.Role.GUNNER, "pack_ammo");
      war(KitSlot.BACKPACK, null, KitDonate.Rarity.EPIC, KitFaction.ANY, KitDonate.Role.SAPPER, "pack_breach");
      war(KitSlot.BACKPACK, null, KitDonate.Rarity.EXCLUSIVE, KitFaction.RF, KitDonate.Role.GRENADIER, "pack_rpg");
      war(KitSlot.BACKPACK, null, KitDonate.Rarity.EXCLUSIVE, KitFaction.ANY, KitDonate.Role.DRONE, "pack_drone");
      war(KitSlot.BACKPACK, null, KitDonate.Rarity.EXCLUSIVE, KitFaction.ANY, KitDonate.Role.ASSAULT, "pack_shield");
      war(KitSlot.ROLL, KitAnchor.ROLL, KitDonate.Rarity.UNCOMMON, KitFaction.RF, KitDonate.Role.ANYONE, "roll");
      war(KitSlot.PATCHES, KitAnchor.PATCH_CHEST, KitDonate.Rarity.COMMON, KitFaction.ANY, KitDonate.Role.MEDIC, "blood");
      war(KitSlot.PATCHES, KitAnchor.STRAP_R, KitDonate.Rarity.COMMON, KitFaction.ANY, KitDonate.Role.SCOUT, "knife");
      war(KitSlot.PATCHES, KitAnchor.STRAP_L, KitDonate.Rarity.UNCOMMON, KitFaction.ANY, KitDonate.Role.SAPPER, "flash");
      war(KitSlot.POUCHES, KitAnchor.HANG_R, KitDonate.Rarity.COMMON, KitFaction.ANY, KitDonate.Role.POLICE, "cuffs");
      war(KitSlot.POUCHES, KitAnchor.PLACARD, KitDonate.Rarity.UNCOMMON, KitFaction.ANY, KitDonate.Role.ASSAULT, "shells");
      war(KitSlot.POUCHES, KitAnchor.PLACARD, KitDonate.Rarity.UNCOMMON, KitFaction.ANY, KitDonate.Role.LEADER, "map_case");
      war(KitSlot.POUCHES, KitAnchor.BELLY, KitDonate.Rarity.RARE, KitFaction.ANY, KitDonate.Role.GRENADIER, "vog");
      war(KitSlot.POUCHES, KitAnchor.HANG_L, KitDonate.Rarity.RARE, KitFaction.RF, KitDonate.Role.ASSAULT, "nades");
      war(KitSlot.POUCHES, KitAnchor.HANG_R, KitDonate.Rarity.RARE, KitFaction.ANY, KitDonate.Role.GUNNER, "brass30");
      war(KitSlot.GLOVES, null, KitDonate.Rarity.COMMON, KitFaction.ANY, KitDonate.Role.SNIPER, "mitts");
      war(KitSlot.WATCH, null, KitDonate.Rarity.RARE, KitFaction.ANY, KitDonate.Role.LEADER, "wrist_map");
      war(KitSlot.THIGH, KitAnchor.THIGH, KitDonate.Rarity.RARE, KitFaction.ANY, KitDonate.Role.SCOUT, "holster");
      war(KitSlot.KNEES, KitAnchor.KNEES, KitDonate.Rarity.UNCOMMON, KitFaction.ANY, KitDonate.Role.ASSAULT, "knees");
   }

   private static final class Prices {
      int version;
      Map<String, Integer> prices = new LinkedHashMap<>();
   }

   public static enum Rarity {
      COMMON("ОБЫЧНОЕ", -4607067, 20),
      UNCOMMON("НЕОБЫЧНОЕ", -10504097, 35),
      RARE("РЕДКОЕ", -11890720, 50),
      EPIC("ЭПИЧЕСКОЕ", -6071072, 75),
      EXCLUSIVE("ЭКСКЛЮЗИВНОЕ", -1657822, 100);

      public final String label;
      public final int color;
      public final int coins;

      private Rarity(String var3, int var4, int var5) {
         this.label = var3;
         this.color = var4;
         this.coins = var5;
      }
   }

   public static enum Role {
      ASSAULT("Штурмовик"),
      SNIPER("Снайпер"),
      GUNNER("Пулемётчик"),
      GRENADIER("Гранатомётчик"),
      SCOUT("Разведчик"),
      DRONE("Оператор БПЛА"),
      SAPPER("Сапёр"),
      MEDIC("Медик"),
      RADIO("Связист"),
      LEADER("Командир"),
      POLICE("Военная полиция"),
      ANYONE("Любой боец");

      public final String title;
      public final String label;

      private Role(String var3) {
         this.title = var3;
         this.label = var3.toUpperCase(Locale.ROOT);
      }
   }

   private static final class Store {
      int version;
      Map<String, List<String>> owned = new LinkedHashMap<>();
   }

   public record Thing(String id, String geo, KitSlot slot, KitDonate.Rarity rarity, KitAnchor at, KitDonate.Role role, KitFaction side) {
      public String sideLabel() {
         return this.side == KitFaction.RF ? "ТОЛЬКО РФ" : (this.side == KitFaction.NATO ? "ТОЛЬКО НАТО" : null);
      }
   }
}
