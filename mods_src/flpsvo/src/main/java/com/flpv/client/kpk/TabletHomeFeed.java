package com.flpv.client.kpk;

import com.flpv.client.FLPVClientData;
import com.flpv.client.hud.BattleHud;
import com.flpv.client.hud.ConvoyMarksClient;
import com.flpv.client.hud.FLPVRecruitPathHud;
import com.flpv.client.hud.FLPVUgonkaClient;
import com.flpv.client.hud.PathMark;
import com.flpv.client.kpk.app.AppBadges;
import com.flpv.client.kpk.app.MessengerApp;
import com.flpv.client.kpk.app.OrgState;
import com.flpv.client.kpk.app.SideGoalsWidget;
import com.flpv.client.kpk.app.SupplierState;
import com.flpv.client.kpk.app.VehiclesApp;
import com.flpv.client.org.OrgFlags;
import com.flpv.client.org.OrgTags;
import com.flpv.data.FLPVRanks;
import com.flpv.data.FLPVTeam;
import com.flpv.data.MapBase;
import com.flpv.data.MapMarker;
import com.flpv.data.MapMarkerType;
import com.flpv.map.AllyPositionsS2CPacket;
import com.flpv.server.FLPVLevels;
import com.raiiiden.ragdollifiedpr.client.ClientDownedState;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

final class TabletHomeFeed {
   private static final ZoneId MOSCOW = ZoneId.of("Europe/Moscow");
   private static final String[] DAYS = new String[]{"Понедельник", "Вторник", "Среда", "Четверг", "Пятница", "Суббота", "Воскресенье"};
   private static final String[] MONTHS = new String[]{
      "января", "февраля", "марта", "апреля", "мая", "июня", "июля", "августа", "сентября", "октября", "ноября", "декабря"
   };
   private static final Set<String> SHORT = Set.of("НАТО", "США", "РФ", "ЧВК", "ССО", "ПВД", "БПЛА", "РЭБ", "ПВО", "ВДВ", "FAQ");
   private static final Map<String, String> CAPS = new HashMap<>();
   private static final Map<String, String> PLAIN = new HashMap<>();
   private static final MenuSection[] SECTIONS = MenuSection.values();
   private static final IntOpenHashSet RIDDEN = new IntOpenHashSet();

   private TabletHomeFeed() {
   }

   static int stamp() {
      KpkCapture.State var0 = KpkCapture.state();
      long var1 = System.currentTimeMillis();
      int var3 = 31 * FLPVClientData.dollars + FLPVClientData.materials;
      var3 = 31 * var3 + FLPVClientData.clientRankXp;
      var3 = 31 * var3 + FLPVClientData.localTeam().ordinal();
      var3 = 31 * var3 + System.identityHashCode(OrgTags.ownPmc());
      LocalPlayer var4 = Minecraft.getInstance().player;
      if (var4 != null) {
         FLPVRanks.Subdivision var5 = FLPVClientData.getPlayerUnit(var4.getUUID());
         var3 = 31 * var3
            + (var5 == null ? 0 : var5.ordinal() + 1)
            + (FLPVClientData.isGeneral(var4.getUUID()) ? 100 : 0)
            + (FLPVClientData.isUnitCommander(var4.getUUID()) ? 200 : 0);
      }

      var3 = 31 * var3 + MessengerApp.threadsVersion();
      var3 = 31 * var3 + AppBadges.messenger();
      var3 = 31 * var3 + AppBadges.supplies();
      var3 = 31 * var3 + SideGoalsWidget.version();
      var3 = 31 * var3 + var0.phase() + 7 * var0.scoreBlue() + 13 * var0.scoreRed() + var0.cell().hashCode();
      var3 = 31 * var3
         + (int)((var0.active() ? var0.phaseUntil() - KpkCapture.serverNow() : KpkCapture.result().nextDrawAt() - KpkCapture.serverNow()) / 60000L);
      var3 = 31 * var3 + KpkCapture.result().hashCode() + (KpkCapture.canChoose() ? 1 : 0) + (KpkCapture.declareClosed(KpkCapture.serverNow()) ? 2 : 0);
      var3 = 31 * var3 + (int)(var1 / 60000L);
      var3 = 31 * var3 + KpkBridge.mapDownloadPercent() + 1000 * MapStore.state().ordinal();
      int var22 = 0;

      for (MenuSection var9 : SECTIONS) {
         if (TabletAccess.visible(var9)) {
            var22 |= 1 << var9.ordinal();
         }
      }

      return 31 * (31 * var3 + var22) + (FLPVRecruitPathHud.guides("store") ? 1 : 0);
   }

   static void fill(TabletHomeData var0) {
      Minecraft var1 = Minecraft.getInstance();
      ZonedDateTime var2 = ZonedDateTime.now(MOSCOW);
      var0.clock = String.format(Locale.ROOT, "%02d:%02d", var2.getHour(), var2.getMinute());
      var0.date = DAYS[var2.getDayOfWeek().getValue() - 1] + ", " + var2.getDayOfMonth() + " " + MONTHS[var2.getMonthValue() - 1];
      var0.dollars = FLPVClientData.dollars;
      var0.trophies = FLPVClientData.materials;
      if (var1.player != null) {
         who(var0, var1.player);
      }

      MessengerApp.lastThreads(var0);
      var0.unread = AppBadges.messenger();
      SideGoalsWidget.goals(var0);

      for (int var3 = 0; var3 < 3; var3++) {
         var0.who[var3] = TabletType.clean(var0.who[var3], 0);
         var0.said[var3] = TabletType.clean(var0.said[var3], 1);
         var0.goal[var3] = TabletType.clean(var0.goal[var3], 1);
      }

      var0.goalsTitle = TabletType.clean(var0.goalsTitle, 0);
      battle(var0);
      var0.mapNote = note(var1);
      var0.sections = 0;

      for (MenuSection var6 : SECTIONS) {
         if (TabletAccess.visible(var6)) {
            var0.section[var0.sections] = var6.ordinal();
            var0.caption[var0.sections] = caption(var6);
            var0.badge[var0.sections++] = var6 == MenuSection.MESSENGER ? var0.unread : (var6 == MenuSection.TERRITORIES ? AppBadges.supplies() : 0);
         }
      }

      var0.hint = FLPVRecruitPathHud.guides("store") && TabletAccess.visible(MenuSection.MASKS) ? MenuSection.MASKS.ordinal() : -1;
   }

   private static void who(TabletHomeData var0, LocalPlayer var1) {
      OrgTags.Tag var2 = OrgTags.ownPmc();
      FLPVTeam var3 = FLPVClientData.localTeam();
      String var4 = var1.getGameProfile().getName();
      var0.flag = var2 != null ? (OrgFlags.picture(var2.flag()) != null ? 4 : 3) : (var3 == FLPVTeam.BLUE ? 1 : (var3 == FLPVTeam.RED ? 2 : 0));
      if (var2 != null) {
         var0.name = var4;
         var0.unit = "ЧВК «" + var2.name() + "»";
      } else {
         boolean var5 = FLPVClientData.isGeneral(var1.getUUID());
         var0.name = !var3.isPlayable()
            ? var4
            : (var5 ? "Генерал" : FLPVRanks.Rank.byLevel(FLPVLevels.getRankIndex(FLPVClientData.clientRankXp)).getDisplayName()) + " " + var4;
         FLPVRanks.Subdivision var6 = FLPVClientData.getPlayerUnit(var1.getUUID());
         var0.unit = var6 != null && var6 != FLPVRanks.Subdivision.NONE ? plain(var6.getFullName()) : "";
         if (!var0.unit.isEmpty() && FLPVClientData.isUnitCommander(var1.getUUID())) {
            var0.unit = var0.unit + ", командир";
         }
      }
   }

   private static String caption(MenuSection var0) {
      return var0 == MenuSection.PVP ? "PvP Battle" : plain(var0.caption());
   }

   static String plain(String var0) {
      if (var0 != null && !var0.isEmpty() && var0.equals(var0.toUpperCase(Locale.ROOT))) {
         String var1 = PLAIN.get(var0);
         if (var1 != null) {
            return var1;
         } else {
            StringBuilder var2 = new StringBuilder(var0.length());
            int var3 = 0;

            while (var3 < var0.length()) {
               int var4 = var3;

               while (var4 < var0.length() && Character.isLetterOrDigit(var0.charAt(var4))) {
                  var4++;
               }

               if (var4 == var3) {
                  var2.append(var0.charAt(var3++));
               } else {
                  String var5 = var0.substring(var3, var4);
                  var2.append(
                     SHORT.contains(var5) ? var5 : (var3 == 0 ? var5.charAt(0) + var5.substring(1).toLowerCase(Locale.ROOT) : var5.toLowerCase(Locale.ROOT))
                  );
                  var3 = var4;
               }
            }

            if (PLAIN.size() > 256) {
               PLAIN.clear();
            }

            PLAIN.put(var0, var2.toString());
            return var2.toString();
         }
      } else {
         return var0 == null ? "" : var0;
      }
   }

   private static String caps(String var0) {
      if (var0 != null && !var0.isEmpty()) {
         if (CAPS.size() > 256) {
            CAPS.clear();
         }

         return CAPS.computeIfAbsent(var0, var0x -> var0x.length() > 24 ? var0x.substring(0, 24).toUpperCase(Locale.ROOT) : var0x.toUpperCase(Locale.ROOT));
      } else {
         return "";
      }
   }

   private static void battle(TabletHomeData var0) {
      KpkCapture.State var1 = KpkCapture.state();
      KpkCapture.Result var2 = KpkCapture.result();
      long var3 = KpkCapture.serverNow();
      var0.fight = var1.fighting();
      var0.left = var0.line = "";
      var0.button = "Открыть карту";
      String var5 = "Каждый день " + KpkCapture.windows(var1).replace("-", "–").replace(", ", " и ") + " МСК";
      if (var1.fighting()) {
         var0.title = (var1.finals() ? "Финал за квадрат " : "Идёт бой за квадрат ") + var1.cell();
         var0.left = "осталось " + left(var1.millisLeft());
         var0.blue = var1.scoreBlue();
         var0.red = var1.scoreRed();
      } else if (var1.active()) {
         var0.title = "Бой за квадрат " + var1.cell() + " " + when(var1.phaseUntil(), var3);
         var0.line = var5;
      } else {
         boolean var6 = !var2.cell().isEmpty() && day(var2.endedAt()).equals(day(var3));
         boolean var7 = var2.nextDrawAt() > var3;
         boolean var8 = var7 && day(var2.nextDrawAt()).equals(day(var3));
         if (KpkCapture.canChoose() && !KpkCapture.declareClosed(var3)) {
            var0.title = var6 ? "Выберите следующий квадрат" : "Выберите квадрат на сегодня";
            var0.line = var7 ? "До " + clock(var2.nextDrawAt()) + " МСК, иначе он выпадет сам" : var5;
            var0.button = "Выбрать квадрат";
         } else if (KpkCapture.declareClosed(var3)) {
            var0.title = "Бои за квадраты ещё не начались";
            var0.line = "Первый квадрат выберут после " + KpkCapture.declareOpensText();
         } else if (var6) {
            var0.title = var2.winner() == 0
               ? "Квадрат " + var2.cell() + ": ничья"
               : "Квадрат " + var2.cell() + (var2.winner() == 1 ? " за НАТО" : " за Россией");
            var0.line = "НАТО "
               + TabletHomePage.number(var2.blue())
               + ", Россия "
               + TabletHomePage.number(var2.red())
               + (var7 ? ". Новый квадрат " + (var8 ? "до " : "завтра до ") + clock(var2.nextDrawAt()) + " МСК" : "");
         } else if (var8) {
            var0.title = "Квадрат на сегодня ещё не выбран";
            var0.line = "До " + clock(var2.nextDrawAt()) + " МСК его выбирает лидер, потом он выпадет сам";
         } else {
            var0.title = "Сегодня боя нет";
            var0.line = var7
               ? "Новый квадрат: "
                  + (day(var2.nextDrawAt()).equals(day(var3).plusDays(1L)) ? "завтра" : date(var2.nextDrawAt()))
                  + " до "
                  + clock(var2.nextDrawAt())
                  + " МСК"
               : var5;
         }
      }
   }

   private static LocalDate day(long var0) {
      return Instant.ofEpochMilli(var0).atZone(MOSCOW).toLocalDate();
   }

   private static String clock(long var0) {
      ZonedDateTime var2 = Instant.ofEpochMilli(var0).atZone(MOSCOW);
      return String.format(Locale.ROOT, "%02d:%02d", var2.getHour(), var2.getMinute());
   }

   private static String date(long var0) {
      LocalDate var2 = day(var0);
      return var2.getDayOfMonth() + " " + MONTHS[var2.getMonthValue() - 1];
   }

   private static String when(long var0, long var2) {
      long var4 = Math.max(0L, (var0 - var2 + 59999L) / 60000L);
      if (var4 <= 1L) {
         return "через минуту";
      } else if (var4 < 60L) {
         return "через " + var4 + TabletHomePage.plural(var4, " минуту", " минуты", " минут");
      } else if (var4 < 360L) {
         return "через " + left(var0 - var2);
      } else {
         LocalDate var6 = day(var0);
         LocalDate var7 = day(var2);
         return (var6.equals(var7) ? "сегодня" : (var6.equals(var7.plusDays(1L)) ? "завтра" : date(var0))) + " в " + clock(var0);
      }
   }

   private static String left(long var0) {
      long var2 = Math.max(1L, (var0 + 59999L) / 60000L);
      return var2 < 60L ? var2 + " мин" : var2 / 60L + " ч" + (var2 % 60L == 0L ? "" : " " + var2 % 60L + " мин");
   }

   private static String note(Minecraft var0) {
      int var1 = KpkBridge.mapDownloadPercent();
      if (var1 >= 0) {
         return "Карта сервера загружается: " + var1 + " %";
      } else if (MapStore.state() == MapStore.State.FAILED) {
         return "Карту не удалось открыть";
      } else if (MapStore.state() != MapStore.State.READY) {
         return "Карта загружается";
      } else if (KpkBridge.showsSampleMap()) {
         return "Примерная карта: карта сервера ещё не получена";
      } else {
         return var0.level != null && var0.level.dimension() != Level.OVERWORLD ? "Вы не в основном мире" : "";
      }
   }

   static void marks(TabletHomeMap var0, Minecraft var1) {
      var0.clear();
      LocalPlayer var2 = var1.player;
      if (var2 != null && var1.level != null) {
         long var3 = System.currentTimeMillis();
         String var5 = var1.level.dimension().location().toString();
         boolean var6 = var1.level.dimension() == Level.OVERWORLD;

         for (MapBase var8 : FLPVClientData.visibleBases()) {
            var0.add(
               24, var8.team() == MapBase.Team.RED ? -1947074 : -11233568, (var8.minX() + var8.maxX()) / 2.0, (var8.minZ() + var8.maxZ()) / 2.0, 0, "БАЗА"
            );
         }

         for (OrgState.PmcZone var16 : OrgState.zones()) {
            if (var16.kind() == 0 && (var16.dim().isEmpty() || var16.dim().equals(var5))) {
               var0.add(24, -4274998, (var16.minX() + var16.maxX()) / 2.0, (var16.minZ() + var16.maxZ()) / 2.0, 0, "БАЗА ЧВК");
            }
         }

         for (KpkMapZones.Entry var17 : KpkMapZones.entries()) {
            if (var17.dim().isEmpty() || var17.dim().equals(var5)) {
               var0.add(
                  MapIcons.zone(var17.kind()), -1, (var17.minX() + var17.maxX()) / 2.0, (var17.minZ() + var17.maxZ()) / 2.0, 0, caps(KpkMapZones.title(var17))
               );
            }
         }

         KpkCapture.State var15 = KpkCapture.state();

         for (int var18 = 0; var18 < var15.spots().size(); var18++) {
            KpkCapture.Spot var9 = var15.spots().get(var18);
            var0.add(28, TabletHomeMap.side(var9.owner()), (var9.minX() + var9.maxX()) / 2.0, (var9.minZ() + var9.maxZ()) / 2.0, 0, "");
         }

         for (SupplierState.Mark var25 : SupplierState.marks()) {
            var0.add(
               7, var25.kind() == 1 ? MapIcons.blink(-1947074, var3, 800) : (var25.kind() == 2 ? -4274998 : -11233568), var25.x(), var25.z(), 0, "ПОСТАВКА"
            );
         }

         for (ConvoyMarksClient.Mark var26 : ConvoyMarksClient.marks()) {
            var0.add(3, MapIcons.blink(var26.side() == 0 ? -11233568 : -1947074, var3, 1000), var26.x(), var26.z(), 1, "КОНВОЙ");
         }

         for (FLPVUgonkaClient.Mark var27 : FLPVUgonkaClient.marks()) {
            var0.add(2, MapIcons.blink(var27.kind() == 1 ? -1947074 : -1007568, var3, 500), var27.x(), var27.z(), 1, "УГОНКА");
         }

         for (VehiclesApp.Row var28 : VehiclesApp.rows()) {
            if (var28.status() == 1 && var28.located() && var28.occ() != 2 && var5.equals(var28.dim())) {
               var0.add(MapIcons.vehicle(var28.registry()), var28.occ() == 1 ? -11233568 : -1, var28.x(), var28.z(), 1, "");
            }
         }

         for (MapMarker var29 : FLPVClientData.markers()) {
            if (var29.type() != MapMarkerType.LABEL) {
               int var10 = MapIcons.colorOf(var29.type());
               var0.add(
                  MapIcons.of(var29.type()),
                  BattleHud.fade(var29.type() == MapMarkerType.CRATE_HACK ? MapIcons.blink(var10, var3, 400) : var10, var29.getAlpha(var3)),
                  var29.x(),
                  var29.z(),
                  0,
                  ""
               );
            }
         }

         if (NavGuide.way() != null) {
            var0.way(NavGuide.way(), NavGuide.along());
         }

         Navigation.Target var24 = Navigation.target();

         for (MapMarkers.Marker var33 : MapMarkers.all()) {
            boolean var11 = var33.type() == MapMarkers.Type.POINT;
            boolean var12 = var24 != null && var24.label().equals(var33.label());
            var0.add(
               var11 ? 10 : (var33.type() == MapMarkers.Type.DANGER ? 9 : MapIcons.vehicle(var33.label())),
               BattleHud.fade(var33.type() == MapMarkers.Type.DANGER ? -1007568 : -670639, var33.alpha(var3)),
               var33.x(),
               var33.z(),
               (var11 ? 2 : 0) | (var12 ? 1 : 0),
               var11 ? caps(var33.label()) : ""
            );
         }

         for (KpkWeedRoute.Point var34 : KpkWeedRoute.points()) {
            var0.add(10, var34.done() ? -4274998 : -8468384, var34.x(), var34.z(), 2, "");
         }

         PathMark.Place var32 = PathMark.place();
         if (var32 != null) {
            var0.add(10, -670639, var32.x(), var32.z(), 3, caps(var32.label()));
         }

         for (FLPVClientData.Ping var37 : FLPVClientData.getActivePings()) {
            var0.add(31, BattleHud.fade(MapIcons.blink(-670639, var3, 500), (float)(var37.expiresAt - var3) / 2000.0F), var37.x, var37.z, 1, "");
         }

         if (var6) {
            side(var0, var1, var2);
            float var36 = var2.getYRot() + 180.0F;
            var0.facing = var36;
            var0.add(MapIcons.arrow(var36, true), -1, var2.getX(), var2.getZ(), 9, "");
         }
      }
   }

   private static void side(TabletHomeMap var0, Minecraft var1, LocalPlayer var2) {
      List var3 = AllyMap.entries();
      int var4 = var1.level.dimension().location().hashCode();
      RIDDEN.clear();
      if (var2.getRootVehicle() != var2) {
         RIDDEN.add(var2.getRootVehicle().getId());
      }

      for (AbstractClientPlayer var6 : var1.level.players()) {
         if (var6 != var2 && !var6.isSpectator() && var6.isAlive() && !var6.isInvisibleTo(var2) && FLPVClientData.relationOf(var6) == 1) {
            Entity var7 = var6.getRootVehicle();
            if (var7 != var6) {
               if (RIDDEN.add(var7.getId())) {
                  var0.add(MapIcons.vehicle(name(var3, var7)), -11233568, var7.getX(), var7.getZ(), 0, "");
               }
            } else if (ClientDownedState.isDowned(var6.getId())) {
               var0.add(11, -43446, var6.getX(), var6.getZ(), 4, "");
            } else {
               var0.add(
                  MapIcons.arrow(var6.getYRot() + 180.0F, false), UnitColors.ofPlayer(var6.getUUID(), -9391366), var6.getX(), var6.getZ(), 4, ""
               );
            }
         }
      }

      for (int var8 = 0; var8 < var3.size(); var8++) {
         AllyPositionsS2CPacket.Entry var9 = (AllyPositionsS2CPacket.Entry)var3.get(var8);
         if (var9.dim() == var4 && !var9.id().equals(var2.getUUID()) && var1.level.getPlayerByUUID(var9.id()) == null) {
            if (var9.vehicleId() == 0) {
               var0.add(
                  MapIcons.arrow(Mth.wrapDegrees(var9.yaw()) + 180.0F, false), UnitColors.ofPlayer(var9.id(), -9391366), var9.x() + 0.5, var9.z() + 0.5, 4, ""
               );
            } else if (RIDDEN.add(var9.vehicleId())) {
               var0.add(MapIcons.vehicle(var9.vehicle()), -11233568, var9.x() + 0.5, var9.z() + 0.5, 0, "");
            }
         }
      }
   }

   private static String name(List<AllyPositionsS2CPacket.Entry> var0, Entity var1) {
      for (int var2 = 0; var2 < var0.size(); var2++) {
         if (((AllyPositionsS2CPacket.Entry)var0.get(var2)).vehicleId() == var1.getId()
            && !((AllyPositionsS2CPacket.Entry)var0.get(var2)).vehicle().isEmpty()) {
            return ((AllyPositionsS2CPacket.Entry)var0.get(var2)).vehicle();
         }
      }

      return var1.getDisplayName().getString();
   }
}
