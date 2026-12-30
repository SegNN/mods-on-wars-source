package com.flpv.client.hud;

import com.flpv.FLPV;
import com.flpv.client.FLPVClientData;
import com.flpv.client.dialogue.FLPVNpcDialogueClient;
import com.flpv.client.exam.ExamClient;
import com.flpv.client.gui.FLPVTruckerScreen;
import com.flpv.client.gui.economy.FLPVFactoryClient;
import com.flpv.client.ui.FLPVMilUi;
import com.flpv.client.ui.FLPVWorldProjection;
import com.flpv.data.FLPVRanks;
import com.flpv.data.FLPVTeam;
import com.flpv.entity.FLPVCrateEntity;
import com.flpv.entity.FLPVDummyEntity;
import com.flpv.entity.FLPVSpeedPointEntity;
import com.flpv.entity.FLPVTerminalEntity;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent.InteractionKeyMappingTriggered;
import net.minecraftforge.client.event.RenderGuiEvent.Post;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class FLPVNpcPlateHud {
   public static final double INTERACT_RANGE = 5.0;
   private static final double SHOW_RANGE = 40.0;
   private static final double ROW_RANGE = 6.5;
   private static final Map<Integer, long[]> LOS_CACHE = new HashMap<>();
   private static final String[] TIER_NAME = new String[]{"I", "II", "III"};
   public static final String PRESS_ME = "НАЖМИ НА МЕНЯ";
   private static final int GOLD = -998837;
   private static final int GREEN = -11805571;
   private static final HeadMarks.Pic EXCLAMATION = HeadMarks.Pic.of("####", "####", "####", "####", "####", ".##.", ".##.", "....", "####", "####");
   private static final HeadMarks.Pic QUESTION = HeadMarks.Pic.of(
      ".####.", "######", "##..##", "....##", "...###", "..###.", "..##..", "..##..", "......", "..##..", "..##.."
   );
   private static final Set<String> SHORT = Set.of("ШБ", "РБ", "ЛБ", "ВС", "ТБ", "ВП", "ЧВК", "ССО", "НАТО", "РФ", "США", "ПБР", "КД");
   private static final String[] CLIPBOARD = new String[]{
      "...kkkk...",
      ".kkkccckk.",
      "kbbkcckbbk",
      "kbwwwwwwbk",
      "kbwllllwbk",
      "kbwwwwwwbk",
      "kbwlllwwbk",
      "kbwwwwwwbk",
      "kbwllllwbk",
      "kbwwwwwwbk",
      "kbwlllwwbk",
      "kbwwwwwwbk",
      "kbbbbbbbbk",
      ".kkkkkkkk."
   };

   private FLPVNpcPlateHud() {
   }

   public static FLPVDummyEntity target(Minecraft var0, float var1, double var2) {
      if (var0.player != null && var0.level != null) {
         Vec3 var4 = var0.player.getEyePosition(var1);
         Vec3 var5 = var4.add(var0.player.getViewVector(var1).scale(var2));
         BlockHitResult var6 = var0.level.clip(new ClipContext(var4, var5, Block.COLLIDER, Fluid.NONE, var0.player));
         double var7 = var6.getType() == Type.MISS ? var2 * var2 : var4.distanceToSqr(var6.getLocation());
         FLPVDummyEntity var9 = null;
         double var10 = var7;

         for (FLPVDummyEntity var13 : var0.level
            .getEntitiesOfClass(FLPVDummyEntity.class, new AABB(var4, var5).inflate(1.0), var0x -> var0x.isServiceNpc() && var0x.isAlive())) {
            AABB var14 = var13.getBoundingBox().inflate(0.3);
            Optional var15 = var14.clip(var4, var5);
            double var16 = var15.isPresent() ? var4.distanceToSqr((Vec3)var15.get()) : (var14.contains(var4) ? 0.0 : Double.MAX_VALUE);
            if (var16 < var10) {
               var10 = var16;
               var9 = var13;
            }
         }

         return var9;
      } else {
         return null;
      }
   }

   private static boolean isPlateEntity(Entity var0) {
      if (var0 instanceof FLPVDummyEntity var3) {
         return var3.isServiceNpc();
      } else if (!(var0 instanceof FLPVCrateEntity var1)) {
         return var0 instanceof FLPVSpeedPointEntity ? true : var0 instanceof FLPVTerminalEntity;
      } else {
         Minecraft var2 = Minecraft.getInstance();
         return var2.player == null || var1.getCarrierId() != var2.player.getId();
      }
   }

   private static double showRange(Entity var0) {
      if (var0 instanceof FLPVSpeedPointEntity) {
         return 24.0;
      } else if (var0 instanceof FLPVCrateEntity var1) {
         if (var1.isBeacon() && var1.isOnGround()) {
            return 80.0;
         } else {
            return var1.getVehicleId() >= 0 ? 0.0 : 14.0;
         }
      } else {
         return 40.0;
      }
   }

   public static FLPVCrateEntity carriedCrate(Minecraft var0) {
      if (var0.player != null && var0.level != null) {
         for (Entity var2 : var0.level.entitiesForRendering()) {
            if (var2 instanceof FLPVCrateEntity var3 && var3.getCarrierId() == var0.player.getId() && var3.isAlive()) {
               return var3;
            }
         }

         return null;
      } else {
         return null;
      }
   }

   public static Entity targetAny(Minecraft var0, float var1, double var2) {
      if (var0.player != null && var0.level != null) {
         Vec3 var4 = var0.player.getEyePosition(var1);
         Vec3 var5 = var4.add(var0.player.getViewVector(var1).scale(var2));
         BlockHitResult var6 = var0.level.clip(new ClipContext(var4, var5, Block.COLLIDER, Fluid.NONE, var0.player));
         double var7 = var6.getType() == Type.MISS ? var2 * var2 : var4.distanceToSqr(var6.getLocation());
         Entity var9 = null;
         double var10 = var7;

         for (Entity var13 : var0.level.getEntitiesOfClass(Entity.class, new AABB(var4, var5).inflate(1.0), var0x -> isPlateEntity(var0x) && var0x.isAlive())) {
            AABB var14 = var13.getBoundingBox().inflate(0.3);
            Optional var15 = var14.clip(var4, var5);
            double var16 = var15.isPresent() ? var4.distanceToSqr((Vec3)var15.get()) : (var14.contains(var4) ? 0.0 : Double.MAX_VALUE);
            if (var16 < var10) {
               var10 = var16;
               var9 = var13;
            }
         }

         return var9;
      } else {
         return null;
      }
   }

   @SubscribeEvent
   public static void onUse(InteractionKeyMappingTriggered var0) {
      if (var0.isUseItem() && var0.getHand() == InteractionHand.MAIN_HAND) {
         Minecraft var1 = Minecraft.getInstance();
         if (var1.player != null && var1.level != null && var1.screen == null && var1.gameMode != null) {
            if (FLPVFactoryClient.currentTarget(var1, var1.getFrameTime()) == null) {
               Entity var2 = targetAny(var1, var1.getFrameTime(), 5.0);
               FLPVCrateEntity var3 = carriedCrate(var1);
               if (var3 == null || var2 != null && !(var2 instanceof FLPVCrateEntity)) {
                  if (var2 != null) {
                     if (!(var1.hitResult instanceof EntityHitResult var4 && var4.getEntity() == var2)) {
                        var1.gameMode.interact(var1.player, var2, InteractionHand.MAIN_HAND);
                        var0.setCanceled(true);
                        var0.setSwingHand(true);
                     }
                  }
               } else {
                  var0.setSwingHand(false);
                  var0.setCanceled(true);
               }
            }
         }
      }
   }

   private static FLPVNpcPlateHud.Role roleOf(Entity var0) {
      if (var0 instanceof FLPVTerminalEntity var6) {
         String var7 = var6.getTitle().isEmpty() ? "ТЕРМИНАЛ ПОСТРОЕК" : var6.getTitle().toUpperCase(Locale.ROOT);
         int var3 = var6.getPct();

         return switch (var6.getStatusState()) {
            case 1 -> new FLPVNpcPlateHud.Role(var7, "ОТКРЫТЬ ТЕРМИНАЛ", -998837, false, "СТРОИТСЯ · " + var3 + "%", -998837);
            case 2 -> new FLPVNpcPlateHud.Role(var7, "ОТКРЫТЬ ТЕРМИНАЛ", -998837, false, "РАБОТАЕТ · ПРОЧНОСТЬ " + var3 + "%", -11805571);
            case 3 -> new FLPVNpcPlateHud.Role(var7, "ОТКРЫТЬ ТЕРМИНАЛ", -998837, false, "РАЗРУШЕНО · НУЖЕН РЕМОНТ", -1096636);
            case 4 -> new FLPVNpcPlateHud.Role(var7, "ОТКРЫТЬ ТЕРМИНАЛ", -998837, false, "РЕМОНТ · " + var3 + "%", -998837);
            default -> new FLPVNpcPlateHud.Role(var7, "ОТКРЫТЬ ТЕРМИНАЛ", -998837, false, "СВОБОДНО · МОЖНО СТРОИТЬ", -4936034);
         };
      } else if (var0 instanceof FLPVCrateEntity var5) {
         return crateRole(var5);
      } else if (var0 instanceof FLPVSpeedPointEntity var4) {
         return new FLPVNpcPlateHud.Role("УСКОРЕНИЕ СТРОЙКИ", "МИНИ-ИГРА", -998837, false, "-" + var4.getBonusSeconds() / 60 + " МИН К ГОТОВНОСТИ", -11805571);
      } else {
         FLPVDummyEntity var1 = (FLPVDummyEntity)var0;
         if (var1.isFactory()) {
            return new FLPVNpcPlateHud.Role("ЗАВОД", "ОТКРЫТЬ ЗАВОД / СДАТЬ ГРУЗ", -998837, false);
         } else if (var1.isMine()) {
            return new FLPVNpcPlateHud.Role("ШАХТЁР", "СДАТЬ РУДУ / РЕМОНТ ШАХТЫ", -998837, false);
         } else if (var1.isPlant()) {
            return new FLPVNpcPlateHud.Role("ЗАВОДЧАНИН", "ЗАКАЗ НА ЗАВОДЕ / РЕМОНТ", -998837, false);
         } else if (var1.isWarehouse()) {
            int var2 = var1.getUnitId();
            return new FLPVNpcPlateHud.Role(var2 > 0 ? "СКЛАД " + FLPVRanks.Subdivision.byId(var2).getTag() : "СКЛАД", "ОТКРЫТЬ СКЛАД", -998837, false);
         } else if (var1.isHelper()) {
            return new FLPVNpcPlateHud.Role("ПОМОЩНИК", "ЗАДАТЬ ВОПРОС", -11805571, false);
         } else if (var1.isPerebiv()) {
            return new FLPVNpcPlateHud.Role("ПЕРЕБОЙЩИК", "ПЕРЕБИТЬ НОМЕРА УГОНКИ", -998837, false);
         } else if (var1.isWeedDealer()) {
            return new FLPVNpcPlateHud.Role("ЧЁРНЫЙ ТОРГОВЕЦ", "ПОСМОТРЕТЬ ТОВАР", -998837, false);
         } else if (var1.isGunsmith()) {
            return new FLPVNpcPlateHud.Role("ОРУЖЕЙНИК", "ОРУЖИЕ И ОБВЕСЫ ДЛЯ ТИРА", -998837, false);
         } else if (var1.isHousing()) {
            return new FLPVNpcPlateHud.Role("УПРАВЛЯЮЩИЙ", "ЖИЛЫЕ ЗОНЫ · АРЕНДА", -998837, false);
         } else if (var1.isTrader()) {
            return new FLPVNpcPlateHud.Role("ТОРГОВЕЦ", "КУПИТЬ ТОВАР", -998837, false);
         } else if (var1.isRent()) {
            return new FLPVNpcPlateHud.Role("АРЕНДА ТЕХНИКИ", "УАЗ · БУХАНКА НА 1 ЧАС", -998837, false);
         } else if (var1.isLumber()) {
            return new FLPVNpcPlateHud.Role("ЛЕСОРУБ", "СМЕНА: ЛЕСОРУБ · РАМЩИК · ПЕРЕВОЗЧИК", -998837, false);
         } else if (var1.isPbr()) {
            return new FLPVNpcPlateHud.Role("ПБР", "ПЕРЕБРОСКА НА ТОЧКУ · $", -998837, false);
         } else if (var1.isLicenser()) {
            return new FLPVNpcPlateHud.Role("ЛИЦЕНЗИАР", "ЭКЗАМЕН · " + ExamClient.sideCaption(var1.getFactionId()), -998837, false);
         } else {
            return var1.isTrucker()
               ? new FLPVNpcPlateHud.Role("ДАЛЬНОБОЙЩИК", FLPVTruckerScreen.returning() ? "ПОЛУЧИТЬ НАГРАДУ" : "ВЗЯТЬ ЗАКАЗ", -998837, false)
               : new FLPVNpcPlateHud.Role("ВЕРБОВЩИК", "НАЧАТЬ РАЗГОВОР", -11805571, true);
         }
      }
   }

   private static FLPVNpcPlateHud.Role crateRole(FLPVCrateEntity var0) {
      if (var0.cargo() != null) {
         return new FLPVNpcPlateHud.Role(
            var0.cargo().crate.toUpperCase(Locale.ROOT),
            var0.getCarrierId() >= 0 ? "УЖЕ НЕСУТ" : "ПОДНЯТЬ",
            -998837,
            false,
            "ДЛЯ ПВД · НА СКЛАД ЗАВОДА",
            var0.cargo().colour
         );
      } else {
         String var1 = var0.getSupplyId() > 0
            ? "ПОСТАВКА #" + var0.getSupplyId()
            : (var0.isWork() ? "ЯЩИК" : (var0.isBeacon() ? "ПОСТАВКА" : "ЯЩИК") + " · TIER " + var0.getTier());
         int var2 = var0.getSide() == FLPVTeam.RED ? -42419 : (var0.getSide() == FLPVTeam.BLUE ? -10837761 : -4936034);
         String var3 = var0.getSide().isPlayable() ? var0.getSide().label().toUpperCase(Locale.ROOT) : "НИЧЕЙ";
         if (var0.isLocked()) {
            if (var0.getHackPct() > 0) {
               return new FLPVNpcPlateHud.Role(var1, "ИДЁТ ВЗЛОМ", -998837, false, "ИДЁТ ВЗЛОМ · " + var3, -11805571);
            } else {
               return var0.getCooldownSeconds() > 0
                  ? new FLPVNpcPlateHud.Role(var1, "ПЕРЕЗАРЯДКА", -998837, false, "КД " + var0.getCooldownSeconds() + " С · " + var3, -1096636)
                  : new FLPVNpcPlateHud.Role(var1, "ВЗЛОМАТЬ", -998837, false, "ЗАКРЫТ · " + var3, var2);
            }
         } else if (var0.getVehicleId() >= 0) {
            return new FLPVNpcPlateHud.Role(var1, "СНЯТЬ С КУЗОВА", -998837, false, "В КУЗОВЕ · " + var3, var2);
         } else {
            return var0.getCarrierId() >= 0
               ? new FLPVNpcPlateHud.Role(var1, "УЖЕ НЕСУТ", -998837, false, "НЕСУТ · " + var3, var2)
               : new FLPVNpcPlateHud.Role(var1, "ПОДНЯТЬ", -998837, false, "ОТКРЫТ · " + var3, var2);
         }
      }
   }

   private static void drawCarryHint(GuiGraphics var0, FLPVCrateEntity var1) {
      int var2 = var1.barPct();
      boolean var3 = var1.isWork();
      String var4 = var2 > 0
         ? (var1.isDropBar() ? "Постановка " : "Погрузка ") + var2 + "%"
         : (
            var1.getSupplyId() > 0
               ? "Несёшь поставку #" + var1.getSupplyId()
               : (var3 ? "Несёшь ящик" : (var1.cargo() != null ? var1.cargo().crate : "Несёшь ящик, tier " + var1.getTier()))
         );
      String var5 = var3 ? "SHIFT + ПКМ" : "ПКМ";
      String var6 = var3 ? "держать: положить в зоне сдачи" : "держать: погрузить в кузов Урала";
      String var7 = var3 ? "ВНЕ ЗОНЫ" : "SHIFT + ПКМ";
      String var8 = var3 ? "ящик вернётся на склад" : "держать: поставить на землю";
      if (var1.cargo() != null) {
         var5 = "SHIFT + ПКМ";
         var6 = "держать: поставить на землю";
         var7 = "СКЛАД";
         var8 = "зайди в круг: заберут сами";
      }

      int var9 = Math.max(CockpitHud.capWidth(var5), CockpitHud.capWidth(var7));
      int var10 = Math.max(BattleHud.width(var4), var9 + 5 + Math.max(BattleHud.smallWidth(var6), BattleHud.smallWidth(var8))) + 18;
      byte var11 = 52;
      int var12 = (BattleHud.width() - var10) / 2;
      int var13 = BattleHud.height() - Math.round(72.0F / BattleHud.toGui()) - var11;
      BattleHud.plate(var0, var12, var13, var10, var11, var2 > 0 ? -998837 : -385875969, 620756991);
      BattleHud.centered(var0, var4, var12 + var10 / 2.0F, var13 + 7, var2 > 0 ? -998837 : -1, true);
      var0.fill(var12 + 9, var13 + 18, var12 + var10 - 9, var13 + 20, 956301311);
      var0.fill(var12 + 9, var13 + 18, var12 + 9 + Math.round((var10 - 18) * Mth.clamp(var2 / 100.0F, 0.0F, 1.0F)), var13 + 20, -998837);

      for (int var14 = 0; var14 < 2; var14++) {
         int var15 = var13 + 24 + var14 * 13;
         CockpitHud.keycap(var0, var14 == 0 ? var5 : var7, var12 + 9, var15, 1.0F);
         BattleHud.small(var0, var14 == 0 ? var6 : var8, var12 + 9 + var9 + 5, var15 + 3, -3094857, true);
      }
   }

   @SubscribeEvent
   public static void onRenderGui(Post var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (var1.player != null && var1.level != null && var1.screen == null && !var1.options.hideGui && !FLPVTab.open()) {
         if (!FLPVNpcDialogueClient.isActive()) {
            float var2 = var0.getPartialTick();
            Vec3 var3 = var1.gameRenderer.getMainCamera().getPosition();
            Entity var4 = targetAny(var1, var2, 5.0);
            ArrayList var5 = new ArrayList();

            for (Entity var7 : var1.level.entitiesForRendering()) {
               if (isPlateEntity(var7) && var7.isAlive() && (var7 == var4 || var3.distanceToSqr(var7.position()) <= showRange(var7) * showRange(var7))) {
                  var5.add(var7);
               }
            }

            FLPVCrateEntity var17 = carriedCrate(var1);
            if (!var5.isEmpty() || var17 != null) {
               ((java.util.List<Entity>)var5).sort((var1x, var2x) -> Double.compare(var3.distanceToSqr(var2x.position()), var3.distanceToSqr(var1x.position())));
               long var18 = System.currentTimeMillis();
               GuiGraphics var9 = var0.getGuiGraphics();
               BattleHud.push(var9);

               try {
                  RenderSystem.disableDepthTest();

                  for (Entity var11 : (java.util.List<Entity>)var5) {
                     drawPlate(var9, var1, var11, var11 == var4, var2, var18, var3);
                  }

                  if (var17 != null) {
                     drawCarryHint(var9, var17);
                  }
               } catch (Throwable var15) {
                  FLPV.LOGGER.error("NPC plate render failed", var15);
               } finally {
                  RenderSystem.enableDepthTest();
                  BattleHud.pop(var9);
               }
            }
         }
      }
   }

   private static boolean visible(Minecraft var0, Entity var1, Vec3 var2, Vec3 var3, long var4) {
      if (LOS_CACHE.size() > 256) {
         LOS_CACHE.values().removeIf(var2x -> var4 - var2x[0] > 10000L);
      }

      long[] var6 = LOS_CACHE.computeIfAbsent(var1.getId(), var0x -> new long[]{0L, 1L});
      if (var4 - var6[0] > 200L) {
         var6[0] = var4;
         BlockHitResult var7 = var0.level.clip(new ClipContext(var2, var3, Block.COLLIDER, Fluid.NONE, var0.player));
         var6[1] = var7.getType() == Type.BLOCK && !(var2.distanceTo(var7.getLocation()) >= var2.distanceTo(var3) - 1.0) ? 0L : 1L;
      }

      return var6[1] == 1L;
   }

   private static void drawNpcHint(GuiGraphics var0, FLPVDummyEntity var1, FLPVNpcPlateHud.Role var2, float var3, float var4, float var5, long var6) {
      if (!FLPVRecruitPathHud.targets(var1.npcRole()) && (!var1.isTrucker() || !FLPVTruckerScreen.returning())) {
         float var8 = Mth.sin((float)var6 / 380.0F) * 1.5F;
         switch (var1.npcRole()) {
            case 5:
               sign(var0, QUESTION, var3, var4 + var8, 1.7F, -11805571, -3866670, -14771641, var5);
               break;
            case 6:
               drawTitle(var0, var3, var4, var5, "ЗАВОД", -998837);
               break;
            case 7:
            case 8:
            case 9:
            case 10:
            case 12:
            case 13:
            default:
               if (!var2.exclamation()) {
                  return;
               }

               if (needsRecruiter()) {
                  drawPressMe(var0, var3, var4, var5, var6, "НАЖМИ НА МЕНЯ");
               } else {
                  sign(var0, EXCLAMATION, var3, var4, 1.0F, -11805571, -3866670, -14771641, var5);
               }
               break;
            case 11:
               drawClipboard(var0, var3, var4 + var8, var5);
               break;
            case 14:
               drawTitle(var0, var3, var4, var5, "ЛЕСОРУБ", -998837);
               break;
            case 15:
               drawTitle(var0, var3, var4, var5, "АРЕНДА", -998837);
               break;
            case 16:
               drawTitle(var0, var3, var4, var5, "ТОРГОВЕЦ", -998837);
         }
      } else {
         drawPressMe(var0, var3, var4, var5, var6, "ЗАДАНИЕ");
      }
   }

   public static boolean needsRecruiter() {
      return !FLPVClientData.team().isPlayable();
   }

   private static void drawPressMe(GuiGraphics var0, float var1, float var2, float var3, long var4, String var6) {
      float var7 = drawTitle(var0, var1, var2 + Mth.sin((float)var4 / 380.0F) * 1.2F, var3, var6, -11805571);
      sign(var0, EXCLAMATION, var1, var7 - 3.0F + Mth.sin((float)var4 / 380.0F - 0.6F) * 1.5F, 2.0F, -998837, -3416, -4684245, var3);
   }

   private static float drawTitle(GuiGraphics var0, float var1, float var2, float var3, String var4, int var5) {
      String var6 = BattleHud.sentence(var4);
      int var7 = BattleHud.width(var6) + 16;
      byte var8 = 17;
      int var9 = Math.round(var1) - var7 / 2;
      float var10 = snap(var2 - var8 - 4.0F);
      var0.pose().pushPose();
      var0.pose().translate(0.0F, var10, 0.0F);
      BattleHud.plate(var0, var9, 0, var7, var8, BattleHud.fade(var5, var3), BattleHud.fade(620756991, var3), var3);
      var0.fill(var9 + var7 / 2, var8, var9 + var7 / 2 + 1, var8 + 4, BattleHud.fade(var5, var3 * 0.8F));
      BattleHud.text(var0, var6, var9 + 8, 5.0F, BattleHud.fade(-1, var3), true);
      var0.pose().popPose();
      return var10;
   }

   private static String words(String var0) {
      String var1 = BattleHud.sentence(var0);
      if (var1.equals(var0)) {
         return var1;
      } else {
         StringBuilder var2 = new StringBuilder(var1);
         int var3 = 0;

         for (String var7 : var0.split(" ")) {
            if (SHORT.contains(var7)) {
               var2.replace(var3, var3 + var7.length(), var7);
            }

            var3 += var7.length() + 1;
         }

         return var2.toString();
      }
   }

   private static float snap(float var0) {
      int var1 = BattleHud.unit();
      return (float)Math.round(var0 * var1) / var1;
   }

   private static void sign(GuiGraphics var0, HeadMarks.Pic var1, float var2, float var3, float var4, int var5, int var6, int var7, float var8) {
      int var9 = BattleHud.unit();
      int var10 = Math.max(1, Math.round(var4 * var9));
      int var11 = Math.max(1, var10 / 3);
      var4 = (float)var10 / var9;
      float var12 = snap(var2 - var1.w() * var4 / 2.0F);
      float var13 = snap(var3 - var1.h() * var4);
      HeadMarks.art(var0, var1, var12, var13, var4, var5, var8);
      int var14 = Math.round(var12 * var9);
      int var15 = Math.round(var13 * var9);
      int var16 = BattleHud.fade(var6, var8);
      int var17 = BattleHud.fade(var7, var8);
      var0.pose().pushPose();
      var0.pose().scale(1.0F / var9, 1.0F / var9, 1.0F);

      for (int var18 = 0; var18 < var1.h(); var18++) {
         for (int var19 = 0; var19 < var1.w(); var19++) {
            if (var1.on(var19, var18)) {
               int var20 = var14 + var19 * var10;
               int var21 = var15 + var18 * var10;
               if (!var1.on(var19, var18 - 1)) {
                  var0.fill(var20, var21, var20 + var10, var21 + var11, var16);
               }

               if (!var1.on(var19, var18 + 1)) {
                  var0.fill(var20, var21 + var10 - var11, var20 + var10, var21 + var10, var17);
               }
            }
         }
      }

      var0.pose().popPose();
   }

   private static void drawClipboard(GuiGraphics var0, float var1, float var2, float var3) {
      int var4 = BattleHud.unit();
      int var5 = Math.max(1, Math.round(1.4F * var4));
      int var6 = Math.round(var1 * var4) - CLIPBOARD[0].length() * var5 / 2;
      int var7 = Math.round(var2 * var4) - CLIPBOARD.length * var5;
      var0.pose().pushPose();
      var0.pose().scale(1.0F / var4, 1.0F / var4, 1.0F);

      for (int var8 = 0; var8 < CLIPBOARD.length; var8++) {
         for (int var9 = 0; var9 < CLIPBOARD[var8].length(); var9++) {
            int var10 = switch (CLIPBOARD[var8].charAt(var9)) {
               case 'b' -> -5737409;
               case 'c' -> -4148838;
               case 'k' -> -15462390;
               case 'l' -> -8358298;
               case 'w' -> -856348;
               default -> 0;
            };
            if (var10 != 0) {
               var0.fill(var6 + var9 * var5, var7 + var8 * var5, var6 + (var9 + 1) * var5, var7 + (var8 + 1) * var5, BattleHud.fade(var10, var3));
            }
         }
      }

      var0.pose().popPose();
   }

   public static boolean questMarkShown() {
      return needsRecruiter();
   }

   private static void drawPlate(GuiGraphics var0, Minecraft var1, Entity var2, boolean var3, float var4, long var5, Vec3 var7) {
      Vec3 var8 = var2.getPosition(var4);
      int var9 = BattleHud.width();
      int var10 = BattleHud.height();
      Vec3 var11 = FLPVWorldProjection.project(var8.add(0.0, var2.getBbHeight() + 0.42, 0.0), var9, var10);
      if (var11 != null && !(var11.x < -90.0) && !(var11.x > var9 + 90) && !(var11.y < -10.0) && !(var11.y > var10 + 80)) {
         double var12 = var7.distanceTo(var8);
         double var14 = showRange(var2);
         double var16 = var14 * 0.75;
         float var18 = !var3 && !(var12 <= var16) ? Mth.clamp((float)((var14 - var12) / (var14 - var16)), 0.0F, 1.0F) : 1.0F;
         if (!(var18 <= 0.02F)) {
            if (!visible(var1, var2, var7, var8.add(0.0, var2.getBbHeight() * 0.8, 0.0), var5)) {
               if (var2 instanceof FLPVCrateEntity) {
                  return;
               }

               var18 *= 0.5F;
            }

            FLPVNpcPlateHud.Role var19 = roleOf(var2);
            if (var2 instanceof FLPVDummyEntity var20) {
               drawNpcHint(var0, var20, var19, (float)var11.x, (float)var11.y, var18, var5);
            } else {
               plate(
                  var0,
                  var19,
                  var2 instanceof FLPVTerminalEntity ? FLPVMilUi.ICON_TERMINAL : (var2 instanceof FLPVCrateEntity ? FLPVMilUi.ICON_CRATE : FLPVMilUi.ICON_BOLT),
                  (float)var11.x,
                  (float)var11.y,
                  var12 <= 6.5 || var3,
                  var18
               );
            }
         }
      }
   }

   private static void plate(GuiGraphics var0, FLPVNpcPlateHud.Role var1, String[] var2, float var3, float var4, boolean var5, float var6) {
      String var7 = words(var1.title());
      String var8 = var1.status() == null ? "" : words(var1.status());
      String var9 = words(var1.action());
      int var10 = var1.titleColor();
      int var11 = var8.isEmpty() ? 19 : 27;
      int var12 = var11 + (var5 ? 15 : 0);
      int var13 = CockpitHud.capWidth("ПКМ");
      int var14 = Math.max(24 + Math.max(BattleHud.width(var7), BattleHud.smallWidth(var8)) + 8, var5 ? 8 + var13 + 5 + BattleHud.smallWidth(var9) + 8 : 0);
      int var15 = Math.round(var3) - var14 / 2;
      int var16 = Math.round(var4) - var12 - 5;
      BattleHud.plate(var0, var15, var16, var14, var12, BattleHud.fade(var10, var6), BattleHud.fade(620756991, var6), var6);
      var0.fill(var15 + var14 / 2, var16 + var12, var15 + var14 / 2 + 1, var16 + var12 + 5, BattleHud.fade(var10, var6 * 0.8F));
      HeadMarks.bits(var0, var2, var15 + 8, var16 + (var8.isEmpty() ? 5 : 9), 1.0F, BattleHud.fade(var10, var6));
      BattleHud.text(var0, var7, var15 + 24, var16 + 6, BattleHud.fade(-1, var6), true);
      if (!var8.isEmpty()) {
         BattleHud.small(var0, var8, var15 + 24, var16 + 17, BattleHud.fade(var1.statusColor(), var6), true);
      }

      if (var5) {
         var0.fill(var15 + 6, var16 + var11, var15 + var14 - 6, var16 + var11 + 1, BattleHud.fade(620756991, var6));
         CockpitHud.keycap(var0, "ПКМ", var15 + 8, var16 + var11 + 2, var6);
         BattleHud.small(var0, var9, var15 + 8 + var13 + 5, var16 + var11 + 5, BattleHud.fade(-3094857, var6), true);
      }
   }

   private record Role(String title, String action, int titleColor, boolean exclamation, String status, int statusColor) {
      Role(String var1, String var2, int var3, boolean var4) {
         this(var1, var2, var3, var4, null, 0);
      }
   }
}
