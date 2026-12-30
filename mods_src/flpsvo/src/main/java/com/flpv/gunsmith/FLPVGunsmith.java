package com.flpv.gunsmith;

import com.flpv.FLPV;
import com.flpv.apps.FLPVApps;
import com.flpv.data.FLPVTeam;
import com.flpv.economy.FLPVArsenal;
import com.flpv.economy.FLPVResearch;
import com.flpv.entity.FLPVDummyEntity;
import com.flpv.knock.FLPVKnockState;
import com.flpv.kpz.FLPVKpz;
import com.flpv.network.FLPVPacketLimiter;
import com.flpv.org.FLPVOrgResearch;
import com.flpv.org.FLPVOrgs;
import com.flpv.server.FLPVAuthStorage;
import com.flpv.server.FLPVTeams;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.server.combat.FLPVPvpMode;
import com.flpv.server.interaction.FLPVDummyManager;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.attachment.AttachmentType;
import com.tacz.guns.api.item.builder.AttachmentItemBuilder;
import com.tacz.guns.api.item.builder.GunItemBuilder;
import com.tacz.guns.api.item.gun.FireMode;
import com.tacz.guns.resource.index.CommonAttachmentIndex;
import com.tacz.guns.resource.index.CommonGunIndex;
import com.tacz.guns.util.AttachmentDataUtils;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVGunsmith {
   public static final String APP = "gsmith";
   public static final int C_GUN = 1;
   public static final int C_EQUIP = 2;
   public static final int C_RETURN = 3;
   public static final int S_OPEN = 1;
   public static final int S_GUN = 2;
   public static final int S_RESULT = 3;
   public static final int S_ZONES = 5;
   private static final Pattern ID = Pattern.compile("[a-z0-9_.-]{1,40}:[a-z0-9_./-]{1,60}");
   private static final int MAX_GUNS = 80;
   private static final int MAX_ATTS = 120;
   private static final Map<UUID, Long> LAST = new ConcurrentHashMap<>();
   private static final Map<String, List<FLPVGunsmith.Att>> ATT_CACHE = new ConcurrentHashMap<>();
   private static long attCacheAt;
   private static final Map<UUID, Set<String>> SENT = new ConcurrentHashMap<>();

   private FLPVGunsmith() {
   }

   public static List<FLPVGunsmith.Weapon> weaponsOf(ServerPlayer var0) {
      LinkedHashMap<String, FLPVGunsmith.Weapon> var1 = new LinkedHashMap<>();
      FLPVTeam var2 = FLPVTeams.teamOf(var0);
      if (var2 != null && var2.isPlayable()) {
         for (FLPVResearch.Node var4 : FLPVResearch.nodes(var2)) {
            add(var1, var4, FLPVResearch.nodeOpen(var2, var4));
         }
      }

      FLPVOrgs.Org var6 = FLPVOrgResearch.orgOf(var0.getUUID());
      if (var6 != null) {
         for (FLPVResearch.Node var5 : FLPVOrgResearch.nodesOf(var6)) {
            add(var1, var5, FLPVOrgResearch.nodeOpen(var6, var5));
         }
      }

      ArrayList<FLPVGunsmith.Weapon> var8 = new ArrayList<>(var1.values());
      var8.sort((var0x, var1x) -> var0x.tier() != var1x.tier() ? Integer.compare(var0x.tier(), var1x.tier()) : var0x.name().compareToIgnoreCase(var1x.name()));
      return var8.size() > 80 ? new ArrayList<>(var8.subList(0, 80)) : var8;
   }

   private static void add(Map<String, FLPVGunsmith.Weapon> var0, FLPVResearch.Node var1, boolean var2) {
      if (var1.branch() == 1 && FLPVResearch.treeNode(var1) && var1.nbt() != null && var1.nbt().contains("GunId")) {
         String var3 = FLPVResearch.gunKey(var1.itemId(), var1.nbt());
         String var4 = var3.startsWith("w:") ? var3.substring(2) : var3;
         if (ID.matcher(var4).matches()) {
            FLPVGunsmith.Weapon var5 = (FLPVGunsmith.Weapon)var0.get(var4);
            if (var5 != null) {
               if (var2 && !var5.open()) {
                  var0.put(var4, new FLPVGunsmith.Weapon(var5.gunId(), var5.name(), var5.tier(), var5.label(), true));
               }
            } else {
               var0.put(
                  var4,
                  new FLPVGunsmith.Weapon(var4, var1.name() == null ? var4 : var1.name(), Math.max(0, var1.cls()), var1.unit() == null ? "" : var1.unit(), var2)
               );
            }
         }
      }
   }

   public static FLPVGunsmith.Weapon weaponOf(ServerPlayer var0, String var1) {
      for (FLPVGunsmith.Weapon var3 : weaponsOf(var0)) {
         if (var3.gunId().equals(var1)) {
            return var3;
         }
      }

      return null;
   }

   public static void clearCache() {
      ATT_CACHE.clear();
      SENT.clear();
   }

   public static List<FLPVGunsmith.Att> attachmentsFor(ResourceLocation var0) {
      long var1 = System.currentTimeMillis();
      if (var1 - attCacheAt > 1800000L) {
         ATT_CACHE.clear();
         attCacheAt = var1;
      }

      List<FLPVGunsmith.Att> var3 = ATT_CACHE.get(var0.toString());
      if (var3 != null) {
         return var3;
      } else {
         ArrayList<FLPVGunsmith.Att> var4 = new ArrayList<>();

         try {
            if (TimelessAPI.getCommonGunIndex(var0).isPresent()) {
               ItemStack var5 = GunItemBuilder.create().setId(var0).forceBuild();
               IGun var6 = IGun.getIGunOrNull(var5);
               if (var6 != null) {
                  for (Entry var8 : TimelessAPI.getAllCommonAttachmentIndex()) {
                     AttachmentType var9 = ((CommonAttachmentIndex)var8.getValue()).getType();
                     if (var9 != null && var9 != AttachmentType.NONE) {
                        ItemStack var10 = AttachmentItemBuilder.create().setId((ResourceLocation)var8.getKey()).build();
                        if (!var10.isEmpty() && var6.allowAttachment(var5, var10)) {
                           var4.add(new FLPVGunsmith.Att(((ResourceLocation)var8.getKey()).toString(), var9.name()));
                        }
                     }
                  }
               }
            }
         } catch (Throwable var11) {
            FLPV.LOGGER.warn("Gunsmith: the attachments of {} could not be listed: {}", var0, var11.toString());
         }

         var4.sort((var0x, var1x) -> var0x.type().equals(var1x.type()) ? var0x.id().compareTo(var1x.id()) : var0x.type().compareTo(var1x.type()));
         List<FLPVGunsmith.Att> var12 = List.copyOf(var4.size() > 120 ? var4.subList(0, 120) : var4);
         ATT_CACHE.put(var0.toString(), var12);
         return var12;
      }
   }

   public static void open(ServerPlayer var0, FLPVDummyEntity var1) {
      if (var0.isAlive() && !var0.isSpectator() && FLPVAuthStorage.isAuthenticated(var0.getUUID())) {
         sendOpen(var0, var1, "");
      }
   }

   private static void sendCompat(ServerPlayer var0, String var1, List<FLPVGunsmith.Att> var2) {
      FLPVApps.send(var0, "gsmith", 2, var2x -> {
         var2x.writeUtf(var1, 80);
         var2x.writeVarInt(var2.size());

         for (FLPVGunsmith.Att var4 : var2) {
            var2x.writeUtf(var4.id(), 80);
            var2x.writeUtf(var4.type(), 16);
         }
      });
   }

   private static void sendOpen(ServerPlayer var0, FLPVDummyEntity var1, String var2) {
      List<FLPVGunsmith.Weapon> var3 = weaponsOf(var0);
      Set<String> var4 = SENT.computeIfAbsent(var0.getUUID(), var0x -> ConcurrentHashMap.newKeySet());

      for (FLPVGunsmith.Weapon var6 : var3) {
         if (var6.open() && var4.add(var6.gunId())) {
            ResourceLocation var7 = ResourceLocation.tryParse(var6.gunId());
            if (var7 != null) {
               sendCompat(var0, var6.gunId(), attachmentsFor(var7));
            }
         }
      }

      FLPVTeam var9 = FLPVTeams.teamOf(var0);
      boolean var10 = FLPVRange.inRange(var0);
      boolean var11 = FLPVRangeGun.countIn(var0) > 0;
      String var8 = !var2.isEmpty()
         ? var2
         : (
            !var9.isPlayable() && var3.isEmpty()
               ? "У вас нет стороны: оружие не выдаётся."
               : (
                  FLPVRange.zones().isEmpty()
                     ? "Тир не настроен: оператор ставит его командой /fp range create."
                     : (!var10 ? "Вы вне зоны тира: оружие выдаётся только внутри." : "")
               )
         );
      FLPVApps.send(var0, "gsmith", 1, var6x -> {
         var6x.writeInt(var1.getId());
         var6x.writeByte(var9 == null ? 0 : var9.id());
         var6x.writeVarInt(var3.size());

         for (FLPVGunsmith.Weapon var8x : var3) {
            var6x.writeUtf(var8x.gunId(), 80);
            var6x.writeUtf(var8x.name(), 60);
            var6x.writeVarInt(var8x.tier());
            var6x.writeUtf(var8x.label(), 24);
            var6x.writeBoolean(var8x.open());
         }

         var6x.writeBoolean(var10);
         var6x.writeBoolean(var11);
         var6x.writeUtf(var8, 160);
         var6x.writeVarInt(FLPVGunsmithConfig.get().maxAttachments);
      });
   }

   private static void result(ServerPlayer var0, boolean var1, String var2) {
      boolean var3 = FLPVRangeGun.countIn(var0) > 0;
      FLPVApps.send(var0, "gsmith", 3, var3x -> {
         var3x.writeBoolean(var1);
         var3x.writeUtf(var2 == null ? "" : var2, 160);
         var3x.writeBoolean(var3);
      });
   }

   public static void handle(ServerPlayer var0, int var1, FriendlyByteBuf var2) {
      int var3 = var2.readInt();
      if (var0.level().getEntity(var3) instanceof FLPVDummyEntity var4 && var4.npcRole() == 10 && var4.isAlive()) {
         double var11 = FLPVGunsmithConfig.get().maxNpcDistance;
         if (var0.distanceToSqr(var4) > var11 * var11) {
            result(var0, false, "Подойдите ближе к оружейнику.");
         } else if (FLPVPacketLimiter.allow(var0, "gsmith", 6.0, 12.0)) {
            switch (var1) {
               case 1:
                  String var13 = var2.readUtf(80);
                  ResourceLocation var14 = ID.matcher(var13).matches() ? ResourceLocation.tryParse(var13) : null;
                  FLPVGunsmith.Weapon var15 = var14 == null ? null : weaponOf(var0, var13);
                  if (var15 == null) {
                     return;
                  }

                  sendCompat(var0, var13, attachmentsFor(var14));
                  break;
               case 2:
                  String var12 = var2.readUtf(80);
                  int var8 = var2.readVarInt();
                  if (var8 < 0 || var8 > 6) {
                     return;
                  }

                  ArrayList var9 = new ArrayList();

                  for (int var10 = 0; var10 < var8; var10++) {
                     var9.add(var2.readUtf(80));
                  }

                  String var16 = equip(var0, var4, var12, var9);
                  result(var0, var16 == null, var16 == null ? "Оружие выдано. Стрелять можно по мишеням в зоне тира: урона нет." : var16);
                  break;
               case 3:
                  int var7 = FLPVRangeGun.stripAll(var0);
                  result(var0, true, var7 > 0 ? "Оружие сдано." : "У вас нет тестового оружия.");
            }
         }
      }
   }

   static String playerRefusal(ServerPlayer var0) {
      if (!var0.isAlive()) {
         return "Вы мертвы.";
      } else if (var0.isSpectator()) {
         return "Наблюдатель не берёт оружие.";
      } else if (var0.getVehicle() != null) {
         return "Сначала выйдите из техники.";
      } else if (FLPVKnockState.isKnocked(var0.getUUID())) {
         return "Вы ранены.";
      } else if (FLPVKpz.handsTied(var0) || FLPVKpz.isJailed(var0.getUUID()) || FLPVKpz.isEscorted(var0.getUUID())) {
         return "Задержанным оружие не выдаётся.";
      } else {
         return FLPVPvpMode.active(var0) ? "Во время PvP battle оружие не выдаётся." : null;
      }
   }

   public static String equip(ServerPlayer var0, FLPVDummyEntity var1, String var2, List<String> var3) {
      FLPVGunsmithConfig.Data var4 = FLPVGunsmithConfig.get();
      String var5 = playerRefusal(var0);
      if (var5 != null) {
         return var5;
      } else {
         long var6 = System.currentTimeMillis();
         Long var8 = LAST.get(var0.getUUID());
         if (var8 != null && var6 - var8 < var4.cooldownMs) {
            return "Не так быстро.";
         } else {
            if (var1 != null) {
               double var9 = var4.maxNpcDistance;
               if (!var1.isAlive() || var1.npcRole() != 10 || var0.distanceToSqr(var1) > var9 * var9) {
                  return "Подойдите ближе к оружейнику.";
               }
            }

            if (FLPVRange.zones().isEmpty()) {
               return "Тир не настроен.";
            } else if (!FLPVRange.inRange(var0)) {
               return "Вы вне зоны тира: оружие выдаётся только внутри.";
            } else if (var2 != null && ID.matcher(var2).matches()) {
               FLPVGunsmith.Weapon var20 = weaponOf(var0, var2);
               if (var20 == null) {
                  return "Такого оружия нет у вашей стороны.";
               } else if (!var20.open()) {
                  return "Не изучено: " + var20.name() + ". Фракция откроет его в прокачке.";
               } else {
                  ResourceLocation var10 = ResourceLocation.tryParse(var2);
                  Optional var11 = var10 == null ? Optional.empty() : TimelessAPI.getCommonGunIndex(var10);
                  if (var11.isEmpty()) {
                     return "Сборка оружия не знает " + var20.name() + ".";
                  } else {
                     if (var3 == null) {
                        var3 = List.of();
                     }

                     if (var3.size() > var4.maxAttachments) {
                        return "Слишком много обвесов: не больше " + var4.maxAttachments + ".";
                     } else {
                        List<FLPVGunsmith.Att> var12 = attachmentsFor(var10);
                        LinkedHashMap<String, FLPVGunsmith.Att> var13 = new LinkedHashMap<>();

                        for (FLPVGunsmith.Att var15 : var12) {
                           var13.put(var15.id(), var15);
                        }

                        HashSet<String> var21 = new HashSet<>();
                        EnumMap<AttachmentType, ResourceLocation> var22 = new EnumMap<>(AttachmentType.class);

                        for (String var17 : var3) {
                           FLPVGunsmith.Att var18 = var17 == null ? null : (FLPVGunsmith.Att)var13.get(var17);
                           if (var18 == null) {
                              return "Обвес не подходит к этому оружию: " + var17;
                           }

                           if (!var21.add(var18.type())) {
                              return "Два обвеса в одном слоте: " + var18.type();
                           }

                           var22.put(AttachmentType.valueOf(var18.type()), ResourceLocation.tryParse(var17));
                        }

                        LAST.put(var0.getUUID(), var6);

                        ItemStack var23;
                        try {
                           var23 = build(var0, var10, var20, (CommonGunIndex)var11.get(), var22);
                        } catch (IllegalStateException var19) {
                           return var19.getMessage();
                        }

                        FLPVRangeGun.stripAll(var0);
                        Inventory var24 = var0.getInventory();
                        if (var24.getItem(var24.selected).isEmpty()) {
                           var24.setItem(var24.selected, var23);
                        } else if (!var24.add(var23)) {
                           return "В инвентаре нет места: освободите ячейку.";
                        }

                        FLPVRangeGun.markHolder(var0.getUUID());
                        var0.containerMenu.broadcastChanges();
                        FLPVActionLog.log(var0.getGameProfile().getName(), "Оружейник", "тестовое оружие", var2 + (var22.isEmpty() ? "" : " + " + var22.values()));
                        return null;
                     }
                  }
               }
            } else {
               return "Такого оружия нет.";
            }
         }
      }
   }

   static ItemStack build(
      ServerPlayer var0, ResourceLocation var1, FLPVGunsmith.Weapon var2, CommonGunIndex var3, EnumMap<AttachmentType, ResourceLocation> var4
   ) {
      FireMode var5 = fireModeOf(var1.toString(), var3);
      ItemStack var6 = GunItemBuilder.create().setId(var1).setCount(1).setFireMode(var5).setAmmoInBarrel(true).setAmmoCount(0).forceBuild();
      IGun var7 = IGun.getIGunOrNull(var6);
      if (var7 != null && !var6.isEmpty()) {
         for (Entry var9 : var4.entrySet()) {
            ItemStack var10 = AttachmentItemBuilder.create().setId((ResourceLocation)var9.getValue()).build();
            var7.installAttachment(var6, var10);
            if (!((ResourceLocation)var9.getValue()).equals(var7.getAttachmentId(var6, (AttachmentType)var9.getKey()))) {
               throw new IllegalStateException("Обвес не встал: " + var9.getValue());
            }
         }

         if (AttachmentDataUtils.isExplodeEnabled(var6, var3.getGunData())) {
            throw new IllegalStateException("Этот обвес не для тира: взрывные пули.");
         } else {
            var7.setAttachmentLock(var6, true);
            var7.setCurrentAmmoCount(var6, Math.max(1, AttachmentDataUtils.getAmmoCountWithAttachment(var6, var3.getGunData())));
            var7.setMaxDummyAmmoAmount(var6, Integer.MAX_VALUE);
            var7.setDummyAmmoAmount(var6, FLPVGunsmithConfig.get().dummyAmmo);
            var6.getOrCreateTag().putBoolean("FlpvRangeGun", true);
            var6.getOrCreateTag().putUUID("FlpvRangeOwner", var0.getUUID());
            return var6;
         }
      } else {
         throw new IllegalStateException("Не удалось собрать " + var2.name() + ".");
      }
   }

   private static FireMode fireModeOf(String var0, CommonGunIndex var1) {
      for (FLPVArsenal.Gun var3 : FLPVArsenal.GUNS) {
         if (var3.gunId().equals(var0)) {
            try {
               FireMode var4 = FireMode.valueOf(var3.fireMode());
               if (var1.getGunData().getFireModeSet().contains(var4)) {
                  return var4;
               }
            } catch (IllegalArgumentException var5) {
            }
         }
      }

      List var6 = var1.getGunData().getFireModeSet();
      return var6 != null && !var6.isEmpty() ? (FireMode)var6.get(0) : FireMode.SEMI;
   }

   static void refill(ItemStack var0) {
      IGun var1 = IGun.getIGunOrNull(var0);
      if (var1 != null) {
         int var2 = FLPVGunsmithConfig.get().dummyAmmo;
         if (var1.getDummyAmmoAmount(var0) < var2 / 3) {
            var1.setDummyAmmoAmount(var0, var2);
         }
      }
   }

   public static void resetCooldownsForTests() {
      LAST.clear();
   }

   @SubscribeEvent
   public static void onLogout(PlayerLoggedOutEvent var0) {
      LAST.remove(var0.getEntity().getUUID());
      SENT.remove(var0.getEntity().getUUID());
   }

   public static List<FLPVDummyEntity> all(MinecraftServer var0) {
      ArrayList var1 = new ArrayList();

      for (ServerLevel var3 : var0.getAllLevels()) {
         for (Entity var5 : var3.getAllEntities()) {
            if (var5 instanceof FLPVDummyEntity var6 && var6.npcRole() == 10 && var6.isAlive()) {
               var1.add(var6);
            }
         }
      }

      return var1;
   }

   public static int count(MinecraftServer var0) {
      return all(var0).size();
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void onCommands(RegisterCommandsEvent var0) {
      var0.getDispatcher()
         .register(
            (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("fp").requires(var0x -> var0x.hasPermission(2)))
               .then(
                  ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("gunsmith")
                                 .then(
                                    ((LiteralArgumentBuilder)Commands.literal("spawn").executes(var0x -> spawn((CommandSourceStack)var0x.getSource(), "")))
                                       .then(
                                          Commands.argument("args", StringArgumentType.greedyString())
                                             .executes(var0x -> spawn((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "args")))
                                       )
                                 ))
                              .then(
                                 ((LiteralArgumentBuilder)Commands.literal("remove").executes(var0x -> remove((CommandSourceStack)var0x.getSource(), false)))
                                    .then(Commands.literal("all").executes(var0x -> remove((CommandSourceStack)var0x.getSource(), true)))
                              ))
                           .then(Commands.literal("list").executes(var0x -> list((CommandSourceStack)var0x.getSource()))))
                        .then(Commands.literal("reload").executes(var0x -> reload((CommandSourceStack)var0x.getSource()))))
                     .then(
                        Commands.literal("clear")
                           .then(
                              Commands.argument("player", EntityArgument.player())
                                 .executes(var0x -> clear((CommandSourceStack)var0x.getSource(), EntityArgument.getPlayer(var0x, "player")))
                           )
                     )
               )
         );
   }

   private static int fail(CommandSourceStack var0, String var1) {
      var0.sendFailure(Component.literal("§c[Оружейник] " + var1));
      return 0;
   }

   private static int spawn(CommandSourceStack var0, String var1) {
      String var2 = var1 == null ? "" : var1.trim();
      String var3 = "none";
      int var4 = var2.lastIndexOf(32);
      String var5 = var4 < 0 ? var2 : var2.substring(var4 + 1);
      if (var5.equalsIgnoreCase("red") || var5.equalsIgnoreCase("blue") || var5.equalsIgnoreCase("none")) {
         var3 = var5.toLowerCase(Locale.ROOT);
         var2 = var4 < 0 ? "" : var2.substring(0, var4).trim();
      }

      return var2.length() > 24 ? fail(var0, "Имя длиннее 24 знаков.") : FLPVDummyManager.spawnGunsmith(var0, var2, var3);
   }

   private static int remove(CommandSourceStack var0, boolean var1) {
      List<FLPVDummyEntity> var2 = all(var0.getServer());
      ArrayList<FLPVDummyEntity> var3 = new ArrayList<>();
      if (var1) {
         var3.addAll(var2);
      } else {
         if (!var0.isPlayer()) {
            return fail(var0, "Только игроком: убирается ближайший (8 блоков). Все: /fp gunsmith remove all");
         }

         ServerPlayer var4 = var0.getPlayer();
         FLPVDummyEntity var5 = null;
         double var6 = 64.0;

         for (FLPVDummyEntity var9 : var2) {
            double var10 = var9.distanceToSqr(var4);
            if (var9.level() == var4.level() && var10 < var6) {
               var5 = var9;
               var6 = var10;
            }
         }

         if (var5 != null) {
            var3.add(var5);
         }
      }

      if (var3.isEmpty()) {
         return fail(var0, var1 ? "Оружейников нет." : "Рядом (8 блоков) нет оружейника.");
      } else {
         for (FLPVDummyEntity var13 : var3) {
            var13.discard();
         }

         var0.sendSuccess(() -> Component.literal("§a[Оружейник] Убрано оружейников: " + var3.size()), true);
         return var3.size();
      }
   }

   private static int list(CommandSourceStack var0) {
      List<FLPVDummyEntity> var1 = all(var0.getServer());
      if (var1.isEmpty()) {
         return fail(var0, "Оружейников нет: /fp gunsmith spawn [имя] [red|blue]");
      } else {
         for (FLPVDummyEntity var3 : var1) {
            boolean var4 = FLPVRange.inRange(var3);
            FLPVTeam var5 = FLPVTeam.byId(var3.getFactionId());
            var0.sendSuccess(
               () -> Component.literal(
                  "§e"
                     + var3.getSkinName()
                     + " §7"
                     + var3.level().dimension().location()
                     + " "
                     + Math.round(var3.getX())
                     + " "
                     + Math.round(var3.getY())
                     + " "
                     + Math.round(var3.getZ())
                     + ", форма: "
                     + (var5.isPlayable() ? var5.configName() : "нейтральная")
                     + (var4 ? " §a(в зоне тира)" : " §7(вне тира: оружие берут, зайдя в тир)")
               ),
               false
            );
         }

         return var1.size();
      }
   }

   private static int reload(CommandSourceStack var0) {
      FLPVGunsmithConfig.reload();
      clearCache();
      FLPVGunsmithConfig.Data var1 = FLPVGunsmithConfig.get();
      var0.sendSuccess(
         () -> Component.literal(
            "§a[Оружейник] config/flpv/gunsmith.json перечитан: пауза "
               + var1.cooldownMs
               + " мс, до оружейника "
               + var1.maxNpcDistance
               + " бл., проверка каждые "
               + var1.checkTicks
               + " тиков, операторы "
               + (var1.opsLimited ? "тоже ограничены" : "не ограничены")
         ),
         true
      );
      return 1;
   }

   private static int clear(CommandSourceStack var0, ServerPlayer var1) {
      int var2 = FLPVRangeGun.stripAll(var1);
      var0.sendSuccess(() -> Component.literal("§a[Оружейник] " + var1.getGameProfile().getName() + ": тестового оружия убрано " + var2), true);
      return var2;
   }

   public record Att(String id, String type) {
   }

   public record Weapon(String gunId, String name, int tier, String label, boolean open) {
   }
}
