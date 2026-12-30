package com.flpv.server.interaction;

import com.flpv.data.FLPVRanks;
import com.flpv.data.FLPVTeam;
import com.flpv.data.Zone;
import com.flpv.entity.FLPVDummyEntity;
import com.flpv.entity.FLPVEntities;
import com.flpv.industry.FLPVIndustry;
import com.flpv.network.FLPVNetwork;
import com.flpv.network.interaction.FLPVIncomingOfferPacket;
import com.flpv.org.FLPVOrgs;
import com.flpv.pvd.PvdOwner;
import com.flpv.server.FLPVAreas;
import com.flpv.server.FLPVPoi;
import com.flpv.server.FLPVTeams;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.network.PacketDistributor;

public class FLPVDummyManager {
   private static final Map<UUID, FLPVDummyEntity> ACTIVE_DUMMIES = new ConcurrentHashMap<>();

   public static boolean isRecruiter(Entity var0) {
      if (var0 == null) {
         return false;
      } else if (var0 instanceof FLPVDummyEntity var2) {
         return var2.isRecruiter();
      } else if (var0.getCustomName() == null) {
         return false;
      } else {
         String var1 = var0.getCustomName().getString().toLowerCase(Locale.ROOT);
         return var1.contains("вербовщик") || var1.contains("комиссар") || var1.contains("recruiter");
      }
   }

   public static int spawnDummy(CommandSourceStack var0, String var1, String var2) {
      return spawnDummyInternal(var0, var1, var2, 0, 0);
   }

   public static int spawnMine(CommandSourceStack var0, String var1, String var2) {
      return spawnDummyInternal(var0, var1 != null && !var1.isBlank() ? var1 : "Шахтёр", var2, 3, 0);
   }

   public static int spawnPlant(CommandSourceStack var0, String var1, String var2) {
      String var3 = var1 == null ? "" : var1;
      String var4 = var2 == null ? "" : var2;
      if (!var3.isBlank() && !isSideWord(var3) && var4.isBlank()) {
         var4 = var3;
         var3 = "";
      }

      if (!var3.isBlank() && !isSideWord(var3)) {
         var0.sendFailure(Component.literal("§cСторона — red или blue (без стороны — по промзоне, где он стоит): " + var3));
         return 0;
      } else {
         return spawnDummyInternal(var0, var4.isBlank() ? "Заводчанин" : var4, !var3.isBlank() && !var3.equalsIgnoreCase("auto") ? var3 : "none", 6, 0);
      }
   }

   public static int spawnUnitWarehouse(CommandSourceStack var0, String var1, String var2, String var3) {
      FLPVTeam var4 = var1 == null ? FLPVTeam.NONE : FLPVTeam.parse(var1);
      if (!var4.isPlayable()) {
         var0.sendFailure(Component.literal("§cСторона склада — red или blue: /dummysklad <red|blue> unit <ШБ|РБ|ЛБ|ВС|ТБ|ВП> [имя]"));
         return 0;
      } else {
         FLPVRanks.Subdivision var5 = FLPVRanks.Subdivision.byName(var2);
         if (var5 == FLPVRanks.Subdivision.NONE) {
            var0.sendFailure(Component.literal("§cПодразделение — ШБ, РБ, ЛБ, ВС, ТБ или ВП (можно sb, rb, lb, vs, tb, vp): " + var2));
            return 0;
         } else {
            return spawnDummyInternal(var0, var3 != null && !var3.isBlank() ? var3 : "Склад_" + var5.getTag(), var4.configName(), 4, var5.getId());
         }
      }
   }

   public static int spawnPmcWarehouse(CommandSourceStack var0, String var1) {
      return spawnDummyInternal(var0, var1 != null && !var1.isBlank() ? var1 : "Склад_ЧВК", "none", 4, 100);
   }

   public static int spawnWarehouse(CommandSourceStack var0, String var1, String var2) {
      return spawnDummyInternal(var0, var1 != null && !var1.isBlank() ? var1 : "Кладовщик", var2, 4, 0);
   }

   public static int spawnHelper(CommandSourceStack var0, String var1) {
      return spawnDummyInternal(var0, var1 != null && !var1.isBlank() ? var1 : "Помощник", "none", 5, 0);
   }

   public static int spawnHelper(CommandSourceStack var0, String var1, String var2) {
      return spawnDummyInternal(var0, var1 != null && !var1.isBlank() ? var1 : "Помощник", var2, 5, 0);
   }

   private static boolean isSideWord(String var0) {
      return var0 != null && !var0.isBlank() ? FLPVTeam.parse(var0).isPlayable() || var0.equalsIgnoreCase("none") || var0.equalsIgnoreCase("auto") : false;
   }

   public static int spawnWithSide(CommandSourceStack var0, String var1, String var2) {
      String var3 = var1 == null ? "" : var1;
      String var4 = var2 == null ? "" : var2;
      if (var4.isBlank() && isSideWord(var3)) {
         var4 = var3;
         var3 = "";
      }

      if (!var4.isBlank() && !isSideWord(var4)) {
         var0.sendFailure(Component.literal("§cСторона — red или blue (none: по месту, где он стоит): " + var4));
         return 0;
      } else {
         String var5 = !var4.isBlank() && !var4.equalsIgnoreCase("auto") ? var4 : "none";
         return spawnHelper(var0, var3, var5);
      }
   }

   public static int spawnWarehouseFor(CommandSourceStack var0, String var1, String var2) {
      FLPVTeam var3 = var1 == null ? FLPVTeam.NONE : FLPVTeam.parse(var1);
      if (!var3.isPlayable()) {
         var0.sendFailure(Component.literal("§cСторона склада — red или blue: /dummysklad <red|blue> [имя]"));
         return 0;
      } else {
         return spawnWarehouse(var0, var2, var3.configName());
      }
   }

   private static FLPVTeam sideForNew(FLPVTeam var0, int var1, ServerLevel var2, double var3, double var5, double var7) {
      if (var0.isPlayable()) {
         return var0;
      } else {
         String var9 = var2.dimension().location().toString();
         if (var1 == 6 || var1 == 3) {
            Zone var10 = FLPVIndustry.industryAt(var9, var3, var5, var7);
            return var10 == null ? var0 : FLPVTeam.parse(var10.side);
         } else {
            return var1 != 5 && var1 != 4 ? var0 : FLPVAreas.sideAt(var9, var3, var5, var7);
         }
      }
   }

   public static void adaptSide(FLPVDummyEntity var0) {
      if (var0 != null && !var0.level().isClientSide) {
         FLPVTeam var1 = FLPVAreas.sideAt(var0.level().dimension().location().toString(), var0.getX(), var0.getY(), var0.getZ());
         if (var1.isPlayable() && var1.id() != var0.getFactionId()) {
            var0.setFactionId(var1.id());
            FLPVTeams.setTeam(var0.getUUID(), var1);
            FLPVPoi.remember(var0);
         }
      }
   }

   public static int setNearestSide(CommandSourceStack var0, String var1) {
      if (!var0.isPlayer()) {
         var0.sendFailure(Component.literal("Команду может вызывать только игрок."));
         return 0;
      } else if (!isSideWord(var1)) {
         var0.sendFailure(Component.literal("§cСторона — red, blue или none."));
         return 0;
      } else {
         ServerPlayer var2 = var0.getPlayer();
         FLPVTeam var3 = FLPVTeam.parse(var1);
         FLPVDummyEntity var4 = null;
         double var5 = 64.0;

         for (FLPVDummyEntity var8 : var2.serverLevel().getEntitiesOfClass(FLPVDummyEntity.class, var2.getBoundingBox().inflate(8.0))) {
            int var9 = var8.npcRole();
            if (var9 == 5 || var9 == 4 || var9 == 10) {
               double var10 = var8.distanceToSqr(var2);
               if (var10 < var5) {
                  var5 = var10;
                  var4 = var8;
               }
            }
         }

         if (var4 == null) {
            var0.sendFailure(Component.literal("§cРядом (8 блоков) нет склада, помощника или оружейника."));
            return 0;
         } else {
            var4.setFactionId(var3.id());
            FLPVTeams.setTeam(var4.getUUID(), var3);
            FLPVPoi.remember(var4);
            FLPVDummyEntity var12 = var4;
            var0.sendSuccess(
               () -> Component.literal(
                  "§a[FLPV] «"
                     + var12.getSkinName()
                     + "»: сторона — "
                     + (var3.isPlayable() ? var3.label() : "§7нейтральная (складу — никакая, помощнику — по месту)")
                     + "§a."
               ),
               true
            );
            return 1;
         }
      }
   }

   public static int spawnTrucker(CommandSourceStack var0, String var1, String var2) {
      FLPVTeam var3 = var1 == null ? FLPVTeam.NONE : FLPVTeam.parse(var1);
      if (!var3.isPlayable()) {
         var0.sendFailure(Component.literal("§cСторона дальнобойщика — red или blue: /dummytrucker <red|blue> [имя]"));
         return 0;
      } else {
         return spawnDummyInternal(var0, var2 != null && !var2.isBlank() ? var2 : "Дальнобойщик", var3.configName(), 7, 0);
      }
   }

   public static int spawnPerebiv(CommandSourceStack var0, String var1) {
      return spawnDummyInternal(var0, var1 != null && !var1.isBlank() ? var1 : "Перебойщик", "", 8, 0);
   }

   public static int spawnGunsmith(CommandSourceStack var0, String var1, String var2) {
      String var3 = var2 != null && !var2.isBlank() ? var2 : "none";
      return spawnDummyInternal(var0, var1 != null && !var1.isBlank() ? var1 : "Оружейник", var3, 10, 0);
   }

   public static int spawnLicenser(CommandSourceStack var0, String var1, String var2) {
      String var3 = var2 != null && !var2.isBlank() ? var2 : "none";
      return spawnDummyInternal(var0, var1 != null && !var1.isBlank() ? var1 : "Лицензиар", var3, 11, 0);
   }

   public static int spawnHousing(CommandSourceStack var0, String var1) {
      return spawnHousing(var0, var1, "none");
   }

   public static int spawnHousing(CommandSourceStack var0, String var1, String var2) {
      String var3 = "red".equals(var2) ? "Управляющий_RED" : ("blue".equals(var2) ? "Управляющий_BLUE" : "Управляющий");
      return spawnDummyInternal(var0, var1 != null && !var1.isBlank() ? var1 : var3, var2, 12, 0);
   }

   public static int spawnPbr(CommandSourceStack var0, String var1, String var2) {
      String var3 = PvdOwner.parse(var2);
      if (var3 != null && var3.startsWith("pmc:")) {
         return spawnDummyInternal(var0, var1 != null && !var1.isBlank() ? var1 : "ПБР_ЧВК", "none", 13, 0, var3.substring("pmc:".length()));
      } else {
         String var4 = "red".equals(var2) ? "ПБР_RED" : ("blue".equals(var2) ? "ПБР_BLUE" : "ПБР");
         return spawnDummyInternal(var0, var1 != null && !var1.isBlank() ? var1 : var4, var2, 13, 0);
      }
   }

   public static int spawnLumber(CommandSourceStack var0, String var1) {
      return spawnDummyInternal(var0, var1 != null && !var1.isBlank() ? var1 : "Лесоруб", "none", 14, 0);
   }

   public static int spawnTrader(CommandSourceStack var0, String var1) {
      return spawnDummyInternal(var0, var1 != null && !var1.isBlank() ? var1 : "Торговец", "none", 16, 0);
   }

   public static int spawnRent(CommandSourceStack var0, String var1) {
      return spawnDummyInternal(var0, var1 != null && !var1.isBlank() ? var1 : "Арендовщик", "none", 15, 0);
   }

   public static int spawnRecruiter(CommandSourceStack var0, String var1, String var2) {
      return spawnDummyInternal(var0, var1 != null && !var1.isBlank() ? var1 : "Вербовщик", var2, 1, 0);
   }

   private static int spawnDummyInternal(CommandSourceStack var0, String var1, String var2, int var3, int var4) {
      return spawnDummyInternal(var0, var1, var2, var3, var4, "");
   }

   public static int spawnPmcNpc(CommandSourceStack var0, String var1, FLPVOrgs.Org var2, String var3) {
      String var6 = var1 == null ? "" : var1.trim().toLowerCase(Locale.ROOT);
      byte var4;
      String var5;
      switch (var6) {
         case "plant":
         case "zavod":
         case "завод":
         case "заводчанин":
            var4 = 6;
            var5 = "Заводчанин_ЧВК";
            break;
         case "mine":
         case "miner":
         case "шахта":
         case "шахтёр":
         case "шахтер":
            var4 = 3;
            var5 = "Шахтёр_ЧВК";
            break;
         case "helper":
         case "помощник":
         case "хелпер":
            var4 = 5;
            var5 = "Помощник_ЧВК";
            break;
         case "trucker":
         case "truck":
         case "дальнобой":
         case "дальнобойщик":
            var4 = 7;
            var5 = "Дальнобойщик_ЧВК";
            break;
         default:
            var0.sendFailure(Component.literal("§c[ЧВК] NPC: plant (заводчанин), mine (шахтёр), helper (помощник) или trucker (дальнобой), а не «" + var1 + "»"));
            return 0;
      }

      if (var2 != null && (var2.isPmc() || var4 == 6)) {
         if (!var2.isPmc()) {
            var5 = "Заводчанин_ССО";
         }

         return spawnDummyInternal(var0, var3 != null && !var3.isBlank() ? var3 : var5, "none", var4, 0, var2.id);
      } else {
         var0.sendFailure(Component.literal("§c[ЧВК] Такой ЧВК нет."));
         return 0;
      }
   }

   private static int spawnDummyInternal(CommandSourceStack var0, String var1, String var2, int var3, int var4, String var5) {
      boolean var6 = var3 == 1;
      if (!var0.isPlayer()) {
         var0.sendFailure(Component.literal("Команду спавна бота может вызывать только игрок."));
         return 0;
      } else {
         try {
            ServerPlayer var7 = var0.getPlayerOrException();
            ServerLevel var28 = var7.serverLevel();

            String var9 = switch (var3) {
               case 1 -> "§6§l[ВЕРБОВЩИК] §f";
               default -> "";
               case 3 -> "§e§l[ШАХТЁР] §f";
               case 4 -> var4 == 100
                  ? "§c§l[СКЛАД ЧВК] §f"
                  : (var4 > 0 ? "§b§l[СКЛАД " + FLPVRanks.Subdivision.byId(var4).getTag() + "] §f" : "§b§l[СКЛАД] §f");
               case 5 -> "§a§l[ПОМОЩНИК] §f";
               case 6 -> "§6§l[ЗАВОД] §f";
               case 7 -> "§6§l[ДАЛЬНОБОЙ] §f";
               case 8 -> "§6§l[ПЕРЕБОЙ] §f";
               case 10 -> "§6§l[ОРУЖЕЙНИК] §f";
               case 11 -> "§6§l[ЛИЦЕНЗИАР] §f";
               case 12 -> "§6§l[ЖИЛЬЁ] §f";
               case 13 -> "§6§l[ПБР] §f";
               case 14 -> "§6§l[ЛЕСОПИЛКА] §f";
               case 15 -> "§6§l[АРЕНДА] §f";
               case 16 -> "§6§l[ТОРГОВЕЦ] §f";
            };
            String var10 = var1 != null && !var1.isBlank() ? var1 : (var6 ? "Штабной_Вербовщик" : (var3 == 0 ? "Test_Player" : "Терминал"));
            FLPVTeam var11 = var2 != null && !var2.isBlank() ? FLPVTeam.parse(var2) : (var3 != 0 ? FLPVTeam.NONE : FLPVTeam.RED);
            Vec3 var12 = var7.getEyePosition(1.0F);
            Vec3 var13 = var7.getViewVector(1.0F);
            Vec3 var14 = var12.add(var13.scale(40.0));
            ClipContext var15 = new ClipContext(var12, var14, Block.COLLIDER, Fluid.NONE, var7);
            BlockHitResult var16 = var28.clip(var15);
            double var17;
            double var19;
            double var21;
            if (var16.getType() != Type.MISS) {
               Vec3 var23 = var16.getLocation();
               var17 = var23.x;
               var19 = var23.y;
               var21 = var23.z;
            } else {
               Vec3 var29 = var12.add(var13.scale(3.0));
               var17 = var29.x;
               var19 = var29.y - 1.0;
               var21 = var29.z;
            }

            FLPVTeam var30 = var5.isEmpty() ? sideForNew(var11, var3, var28, var17, var19, var21) : FLPVTeam.NONE;
            FLPVDummyEntity var24 = new FLPVDummyEntity((EntityType<? extends LivingEntity>)FLPVEntities.DUMMY_ENTITY.get(), var28);
            float var25 = (var7.getYRot() + 180.0F) % 360.0F;
            var24.moveTo(var17, var19, var21, var25, 0.0F);
            var24.setYHeadRot(var25);
            var24.setYBodyRot(var25);
            var24.setSkinName(var10);
            var24.setNpcRole(var3);
            var24.setFactionId(var30.id());
            var24.setUnitId(var4);
            var24.setPmcOrg(var5);
            var24.setCustomName(Component.literal(var9 + var10));
            var24.seedTestLoot();
            var24.setCustomNameVisible(true);
            FLPVTeams.setTeam(var24.getUUID(), var30);
            ACTIVE_DUMMIES.put(var24.getUUID(), var24);
            var28.addFreshEntity(var24);
            if (!var5.isEmpty()) {
               FLPVOrgs.Org var26 = FLPVOrgs.byId(var5);
               var0.sendSuccess(
                  () -> Component.literal(
                     "§a[ЧВК] NPC «" + var10 + "» принадлежит ЧВК «" + (var26 == null ? "?" : var26.name) + "»: им пользуются только её бойцы и операторы."
                  ),
                  true
               );
            }

            if (var6) {
               var0.sendSuccess(
                  () -> Component.literal(
                     "§a[FLPV] Военный вербовщик §6" + var10 + " §aуспешно создан! Нажмите по нему §eПКМ§a для диалога и оформления личного дела."
                  ),
                  true
               );
            } else if (var3 == 3) {
               var0.sendSuccess(
                  () -> Component.literal(
                     "§a[FLPV] Шахтёр §6"
                        + var10
                        + " §aсоздан"
                        + (var30.isPlayable() ? " (" + var30.label() + "§a)" : "")
                        + ". ПКМ — скупка руды; в окне кнопка «РЕМОНТ ШАХТЫ» (доллары, можно по 1 %)."
                  ),
                  true
               );
            } else if (var3 == 6) {
               var0.sendSuccess(
                  () -> Component.literal(
                     "§a[FLPV] Заводчанин §6"
                        + var10
                        + " §aсоздан"
                        + (var30.isPlayable() ? " (" + var30.label() + "§a)" : " §e(без стороны: поставьте его в промзону или укажите red|blue)")
                        + "§a. ПКМ — ремонт завода, нефтекачки и промзоны за доллары (можно по 1 %; полный ремонт 30 мин)."
                  ),
                  true
               );
            } else if (var3 == 7) {
               var0.sendSuccess(
                  () -> Component.literal(
                     "§a[FLPV] Дальнобойщик §6"
                        + var10
                        + " §aсоздан ("
                        + var30.label()
                        + "§a). ПКМ — заказ: подогнать фуру, отвезти груз в зону выгрузки (§e/fp truckzone here <радиус> <id> [red|blue|any]§a), простоять 2 мин и вернуться за наградой."
                  ),
                  true
               );
            } else if (var3 == 8) {
               var0.sendSuccess(
                  () -> Component.literal(
                     "§a[FLPV] Перебойщик §6"
                        + var10
                        + " §aсоздан. ПКМ — перебить номера вскрытой угонки (машина в круге рядом с ним). Настройки: §e/perebiv info|price|days|cooldown|max|radius§a."
                  ),
                  true
               );
            } else if (var3 == 10) {
               var0.sendSuccess(
                  () -> Component.literal(
                     "§a[FLPV] Оружейник §6"
                        + var10
                        + " §aсоздан. ПКМ — окно оружия и обвесов (то, что изучила фракция игрока). Оружие выдаётся только игроку внутри зоны тира: §e/fp range create <радиус>§a. Настройки: §e/fp gunsmith reload§a."
                  ),
                  true
               );
            } else if (var3 == 12) {
               var0.sendSuccess(
                  () -> Component.literal(
                     "§a[FLPV] Управляющий жилыми зонами §6"
                        + var10
                        + " §aсоздан. ПКМ — аренда квартир. Где сдавать участки: §e/fp housing area add <имя> <радиус в чанках>§a, проверка: §e/fp housing info§a."
                  ),
                  true
               );
            } else if (var3 == 16) {
               var0.sendSuccess(
                  () -> Component.literal(
                     "§a[FLPV] Торговец §6"
                        + var10
                        + " §aсоздан. ПКМ — магазин. Добавить товар из руки: §e/fp trader add <$> [трофеи]§a, список и номера: §e/fp trader list§a."
                  ),
                  true
               );
            } else if (var3 == 15) {
               var0.sendSuccess(
                  () -> Component.literal(
                     "§a[FLPV] Арендовщик §6"
                        + var10
                        + " §aсоздан. ПКМ — аренда УАЗ / Буханки на час и отмена аренды. Где встают машины: §e/rent spot "
                        + var10
                        + "§a (на месте), список §e/rent spots§a."
                  ),
                  true
               );
            } else if (var3 == 14) {
               var0.sendSuccess(
                  () -> Component.literal(
                     "§a[FLPV] Лесоруб §6" + var10 + " §aсоздан. ПКМ — выбор смены: лесоруб, рамщик, перевозчик. Площадки: §e/fp lumber info§a."
                  ),
                  true
               );
            } else if (var3 == 13) {
               var0.sendSuccess(
                  () -> Component.literal(
                     "§a[FLPV] ПБР §6"
                        + var10
                        + " §aсоздан ("
                        + var30.label()
                        + "§a). ПКМ — переброска на точки стороны за $. Точки: §e/fp pbr point add "
                        + (var5.isEmpty() ? var30.configName() : var5)
                        + " <название>§a (на месте), список §e/fp pbr list§a."
                  ),
                  true
               );
            } else if (var3 == 11) {
               var0.sendSuccess(
                  () -> Component.literal(
                     "§a[FLPV] Лицензиар §6"
                        + var10
                        + " §aсоздан"
                        + (var30.isPlayable() ? " (" + var30.label() + "§a)" : " (обслуживает обе стороны)")
                        + ". ПКМ — экзамены на лицензии. Места и маршруты: §e/fp exam spot|point|final ...§a, проверка: §e/fp exam info§a."
                  ),
                  true
               );
            } else if (var3 == 5) {
               var0.sendSuccess(
                  () -> Component.literal(
                     "§a[FLPV] Помощник §6"
                        + var10
                        + " §aсоздан"
                        + (var30.isPlayable() ? " (" + var30.label() + "§a)" : " (сторону возьмёт от базы, в которой стоит)")
                        + ". ПКМ — «Какие вопросы, боец?»: подсказки и метки на карте."
                  ),
                  true
               );
            } else if (var3 == 4) {
               if (var4 == 100) {
                  var0.sendSuccess(
                     () -> Component.literal(
                        "§a[FLPV] Склад ЧВК §6" + var10 + " §aсоздан. У каждой ЧВК свой склад: его открывают бойцы ЧВК, командир берёт без лимита."
                     ),
                     true
                  );
               } else if (var4 > 0) {
                  String var31 = FLPVRanks.Subdivision.byId(var4).getTag();
                  var0.sendSuccess(
                     () -> Component.literal(
                        "§a[FLPV] Склад подразделения §6"
                           + var31
                           + " §a("
                           + var10
                           + ") создан для стороны «"
                           + var30.label()
                           + "§a». Открывают только бойцы "
                           + var31
                           + " (командир "
                           + var31
                           + " — без лимита)."
                     ),
                     true
                  );
               } else {
                  var0.sendSuccess(
                     () -> Component.literal(
                        "§a[FLPV] Склад §6"
                           + var10
                           + " §aсоздан для стороны «"
                           + var30.label()
                           + "§a». ПКМ — окно склада: открывают бойцы от младшего сержанта (и ЛБ), генерал и командиры — без лимита."
                     ),
                     true
                  );
               }
            } else {
               var0.sendSuccess(
                  () -> Component.literal("§a[FLPV] Бот-боец §e" + var10 + " §a(" + var30.label() + "§a) успешно создан с 3D моделью и хитбоксом!"), true
               );
            }

            return 1;
         } catch (Throwable var27) {
            String var8 = var27.getMessage() != null ? var27.getMessage() : var27.getClass().getSimpleName();
            var0.sendFailure(Component.literal("§cОшибка при создании бота: " + var8));
            var27.printStackTrace();
            return 0;
         }
      }
   }

   public static int teleportToDummy(CommandSourceStack var0, String var1) {
      if (!var0.isPlayer()) {
         var0.sendFailure(Component.literal("Команду может вызывать только игрок."));
         return 0;
      } else {
         ServerPlayer var2;
         try {
            var2 = var0.getPlayerOrException();
         } catch (Exception var8) {
            return 0;
         }

         ServerLevel var3 = var2.serverLevel();
         Entity var4 = null;
         if (var1 != null && !var1.isBlank()) {
            for (FLPVDummyEntity var12 : ACTIVE_DUMMIES.values()) {
               if (var12.getSkinName().equalsIgnoreCase(var1) || var12.getUUID().toString().equalsIgnoreCase(var1)) {
                  var4 = var12;
                  break;
               }
            }

            if (var4 == null) {
               for (Entity var13 : var3.getAllEntities()) {
                  if (var13 instanceof FLPVDummyEntity var7 && (var7.getSkinName().equalsIgnoreCase(var1) || var7.getUUID().toString().equalsIgnoreCase(var1))
                     )
                   {
                     var4 = var7;
                     break;
                  }
               }
            }
         } else if (!ACTIVE_DUMMIES.isEmpty()) {
            var4 = (Entity)ACTIVE_DUMMIES.values().iterator().next();
         } else {
            for (Entity var6 : var3.getAllEntities()) {
               if (var6 instanceof FLPVDummyEntity) {
                  var4 = var6;
                  break;
               }
            }
         }

         if (var4 != null) {
            Entity var11 = var4;
            var2.teleportTo((ServerLevel)var11.level(), var11.getX(), var11.getY(), var11.getZ(), var11.getYRot(), var11.getXRot());
            var0.sendSuccess(() -> Component.literal("§a[FLPV] Вы телепортированы к боту §e" + var11.getName().getString()), true);
            return 1;
         } else {
            var0.sendFailure(Component.literal("§cБот '" + var1 + "' не найден."));
            return 0;
         }
      }
   }

   public static int removeDummy(CommandSourceStack var0, String var1) {
      ServerLevel var2 = var0.isPlayer() ? var0.getPlayer().serverLevel() : var0.getServer().overworld();
      ArrayList<Entity> var3 = new ArrayList<>();
      if (!"all".equalsIgnoreCase(var1) && !"*".equals(var1) && var1 != null && !var1.isBlank()) {
         for (FLPVDummyEntity var10 : ACTIVE_DUMMIES.values()) {
            if (var10.getSkinName().equalsIgnoreCase(var1) || var10.getUUID().toString().equalsIgnoreCase(var1)) {
               var3.add(var10);
            }
         }

         for (Entity var11 : var2.getAllEntities()) {
            if (var11 instanceof FLPVDummyEntity var6
               && !var3.contains(var6)
               && (var6.getSkinName().equalsIgnoreCase(var1) || var6.getUUID().toString().equalsIgnoreCase(var1))) {
               var3.add(var6);
            }
         }
      } else {
         var3.addAll(ACTIVE_DUMMIES.values());

         for (Entity var5 : var2.getAllEntities()) {
            if (var5 instanceof FLPVDummyEntity && !var3.contains(var5)) {
               var3.add(var5);
            }
         }
      }

      if (var3.isEmpty()) {
         var0.sendFailure(Component.literal("§cНет подходящих ботов для удаления."));
         return 0;
      } else {
         int var9 = 0;

         for (Entity var14 : var3) {
            ACTIVE_DUMMIES.remove(var14.getUUID());
            var14.discard();
            var9++;
         }

         int var13 = var9;
         var0.sendSuccess(() -> Component.literal("§a[FLPV] Успешно удалено ботов: " + var13), true);
         return var9;
      }
   }

   public static int listDummies(CommandSourceStack var0) {
      ServerLevel var1 = var0.isPlayer() ? var0.getPlayer().serverLevel() : var0.getServer().overworld();
      LinkedHashMap<UUID, FLPVDummyEntity> var2 = new LinkedHashMap<>(ACTIVE_DUMMIES);

      for (Entity var4 : var1.getAllEntities()) {
         if (var4 instanceof FLPVDummyEntity var5) {
            var2.putIfAbsent(var5.getUUID(), var5);
         }
      }

      if (var2.isEmpty()) {
         var0.sendSuccess(() -> Component.literal("§e[FLPV] Нет активных ботов."), false);
         return 0;
      } else {
         var0.sendSuccess(() -> Component.literal("§a=== Активные боты (" + var2.size() + ") ==="), false);

         for (FLPVDummyEntity var8 : var2.values()) {
            FLPVTeam var9 = FLPVTeam.byId(var8.getFactionId());
            String var6 = var8.isRecruiter()
               ? "§6[ВЕРБОВЩИК]"
               : (
                  var8.isFactory()
                     ? "§6[ЗАВОД]"
                     : (var8.isMine() ? "§e[ШАХТА]" : (var8.isWarehouse() ? "§b[СКЛАД]" : (var8.isHelper() ? "§a[ПОМОЩНИК]" : "§b[БОТ]")))
               );
            var0.sendSuccess(
               () -> Component.literal(
                  "§7- "
                     + var6
                     + " §f"
                     + var8.getSkinName()
                     + " "
                     + var9.label()
                     + " §7на [X:"
                     + (int)var8.getX()
                     + " Y:"
                     + (int)var8.getY()
                     + " Z:"
                     + (int)var8.getZ()
                     + "]"
               ),
               false
            );
         }

         return var2.size();
      }
   }

   public static int handleDummyGetOffer(CommandSourceStack var0, String var1) {
      if (!var0.isPlayer()) {
         var0.sendFailure(Component.literal("Команду может вызывать только игрок."));
         return 0;
      } else {
         ServerPlayer var2;
         try {
            var2 = var0.getPlayerOrException();
         } catch (Exception var12) {
            return 0;
         }

         ServerLevel var3 = var2.serverLevel();
         FLPVDummyEntity var4 = null;
         double var5 = Double.MAX_VALUE;

         for (Entity var8 : var3.getAllEntities()) {
            if (var8 instanceof FLPVDummyEntity var9 && var9.isAlive()) {
               double var10 = var2.distanceToSqr(var9);
               if (var10 <= 400.0 && var10 < var5) {
                  var5 = var10;
                  var4 = var9;
               }
            }
         }

         if (var4 == null) {
            var0.sendFailure(Component.literal("§c[FLPV] Поблизости (до 20 блоков) нет ботов-военнослужащих. Создайте бота командой /fp dummy spawn"));
            return 0;
         } else {
            String var15 = var1 != null ? var1.toLowerCase(Locale.ROOT) : "pass";
            byte var13;
            String var14;
            if (var15.contains("pass") || var15.contains("пас")) {
               var13 = 1;
               var14 = "Бот §b" + var4.getSkinName() + " §fпредложил показать вам свой паспорт.";
            } else if (var15.contains("othet") || var15.contains("report") || var15.contains("отчет") || var15.contains("отчёт")) {
               var13 = 3;
               var14 = "Бот §b" + var4.getSkinName() + " §fпредложил показать вам свою отчётную книгу.";
            } else if (var15.contains("tryd") || var15.contains("work") || var15.contains("trud") || var15.contains("труд")) {
               var13 = 5;
               var14 = "Бот §b" + var4.getSkinName() + " §fпредложил показать вам свою трудовую карточку.";
            } else if (!var15.contains("traid") && !var15.contains("trade") && !var15.contains("обмен")) {
               var13 = 1;
               var14 = "Бот §b" + var4.getSkinName() + " §fпредложил показать вам документы (" + var15 + ").";
            } else {
               var13 = 18;
               var14 = "Бот §b" + var4.getSkinName() + " §fпредложил вам совершить обмен предметами.";
            }

            FLPVDummyEntity var16 = var4;
            FLPVNetwork.CHANNEL
               .send(PacketDistributor.PLAYER.with(() -> var2), new FLPVIncomingOfferPacket(var16.getId(), var16.getSkinName(), var13, var14));
            var0.sendSuccess(
               () -> Component.literal(
                  "§a[FLPV] Бот §e" + var16.getSkinName() + " §aотправил вам запрос: §f" + var15 + "§a. Нажмите §e[1] ДА §aили §c[2] НЕТ§a на экране."
               ),
               false
            );
            return 1;
         }
      }
   }
}
