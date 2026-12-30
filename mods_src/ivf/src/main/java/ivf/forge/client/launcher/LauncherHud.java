package ivf.forge.client.launcher;

import ivf.forge.client.sight.SightArt;
import ivf.forge.client.sight.SightPen;
import ivf.forge.launcher.LauncherItem;
import ivf.forge.launcher.LauncherServer;
import ivf.forge.launcher.LauncherSpec;
import ivf.forge.launcher.LauncherWind;
import ivf.forge.launcher.LockTargets;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

final class LauncherHud {
   private static final int WHITE = -1;
   private static final int SAND = -2307672;
   private static final int GOOD = -7348128;
   private static final int GOLD = -14756;
   private static final int BAD = -42424;
   static String last = "";
   private static String why = "";
   private static long whyAt;

   private LauncherHud() {
   }

   static void draw(SightPen p, int W, int H, LauncherSpec spec, ItemStack stack) {
      Minecraft mc = Minecraft.getInstance();
      int unit = SightArt.unit(W, H);
      int small = Math.max(1, Math.round(unit * 0.7F));
      boolean loaded = LauncherItem.ready(stack);
      boolean locked = LauncherClient.locked(spec);
      boolean guided = spec.guidance != LauncherSpec.Guidance.NONE;
      long reload = Math.max(0L, LauncherServer.next(stack) - mc.level.getGameTime());
      int battery = guided ? LauncherItem.battery(stack) : 0;
      StringBuilder log = new StringBuilder();
      Entity target = LauncherClient.candidate();
      String line = "";
      String under = "";
      int color = -1;
      double bar = -1.0;
      long now = System.nanoTime();
      if (now < LauncherClient.noteUntil) {
         line = LauncherClient.note;
         color = -14756;
      } else if (!loaded) {
         line = "R — ЗАРЯДИТЬ";
         color = -42424;
      } else if (reload > 0L) {
         line = String.format(Locale.ROOT, "ПЕРЕЗАРЯДКА %.1f С", reload / 20.0);
         color = -14756;
      } else if (guided && battery <= 0) {
         line = "R — НОВАЯ БАТАРЕЯ";
         color = -42424;
      } else if (guided && LauncherClient.flareBlink > 0) {
         line = "ЛОВУШКИ: ЗАХВАТ СОРВАН";
         color = -42424;
      } else if (guided && locked) {
         line = "ЗАХВАЧЕНА · ЛКМ — ПУСК";
         color = -7348128;
      } else if (guided && target != null) {
         line = "ДЕРЖИТЕ ЦЕЛЬ В РАМКЕ";
         color = -14756;
         bar = LauncherClient.lockProgress(spec);
      } else if (guided) {
         if (now - whyAt > 400000000L) {
            whyAt = now;
            why = LauncherClient.raisedFully() ? LockTargets.missing(spec, mc.player) : "";
         }

         line = !why.isEmpty() ? why : (spec == LauncherSpec.JAVELIN ? "НАВЕДИТЕ НА ТЕХНИКУ" : "НАВЕДИТЕ НА ВОЗДУШНУЮ ЦЕЛЬ");
      }

      if (spec == LauncherSpec.JAVELIN && loaded) {
         boolean top = LauncherClient.javelinMode != 1;
         boolean near = target != null && Math.hypot(target.getX() - mc.player.getX(), target.getZ() - mc.player.getZ()) < 65.0;
         under = (near && top ? "БЛИЖЕ 65 М: ПРЯМО" : (top ? "R: АТАКА СВЕРХУ" : "R: АТАКА ПРЯМО")) + " · КОЛЕСО: УВЕЛИЧЕНИЕ";
         log.append("clu ").append(locked ? "LOCK" : (target != null ? "TRACK" : "SEARCH")).append(' ');
      } else if (guided) {
         log.append("sam ").append(target != null).append(' ').append(locked).append(' ').append(battery).append(' ');
      }

      float y = H * (spec == LauncherSpec.JAVELIN ? 0.7F : 0.74F);
      if (!line.isEmpty()) {
         middle(p, line, W, y, unit, color);
         if (bar >= 0.0) {
            float w = 90 * unit;
            float x = (W - w) / 2.0F;
            p.rect(x - unit, y + 11 * unit, x + w + unit, y + 14 * unit, -1610612736);
            p.rect(x, y + 12 * unit, x + (float)(w * Math.max(0.0, Math.min(1.0, bar))), y + 13 * unit, color);
         }
      }

      if (!under.isEmpty()) {
         middle(p, under, W, y + 17 * unit, small, -2307672);
      }

      if (!guided) {
         String back = switch (LauncherClient.cone) {
            case 1 -> "СЗАДИ СТЕНА: УДАРИТ ВЫХЛОПОМ";
            case 2 -> "СЗАДИ ЧЕЛОВЕК";
            case 3 -> "ПОМЕЩЕНИЕ: ОГЛУШИТ";
            default -> "";
         };
         if (!back.isEmpty()) {
            middle(p, back, W, y + 12 * unit, unit, LauncherClient.cone == 3 ? -14756 : -42424);
         }

         log.append("cone ").append(LauncherClient.cone).append(' ');
      }

      LauncherSpec.Ammo round = LauncherItem.loaded(stack);
      int spare = 0;
      if (spec.ammo != null) {
         for (ItemStack s : mc.player.getInventory().items) {
            if (s.getItem() instanceof LauncherItem.AmmoItem a && spec.takes(a.ammo)) {
               spare += s.getCount();
            }
         }
      }

      String title = spec.sight() == LauncherSpec.Sight.PGO
         ? "Дальность " + LauncherClient.pgoRange + " м · колесо"
         : (
            LauncherIrons.drum(spec)
               ? "Прицел " + LauncherIrons.range + " м · колесо"
               : (
                  guided
                     ? "Батарея " + (battery >= 1200 ? (battery + 1199) / 1200 + " мин" : (battery + 19) / 20 + " с")
                     : "Метки мушки 50-" + spec.sightRange() / 50 * 50 + " м"
               )
         );
      String state = !loaded ? "Пусто, R — зарядить" : (reload > 0L ? "Перезарядка" : (round != null ? round.name : "Одноразовый"));
      SightArt.Load load = new SightArt.Load(
         code(spec),
         title,
         state,
         !loaded ? 2 : (reload > 0L ? 1 : 0),
         loaded ? "1" : "0",
         spec.disposable ? null : String.valueOf(spare),
         guided ? (float)battery / spec.batteryTicks() : 0.0F,
         battery < 200 ? -42424 : -2307672,
         guided ? SightArt.Round.MISSILE : SightArt.Round.ROCKET
      );
      float edge = spec.sight() == LauncherSpec.Sight.CLU ? Math.round(H * 0.026F) : 0.0F;
      SightArt.list(p, List.of(load), 0, -1, W - edge, H - edge, unit);
      float right = W - edge - 8 * unit;
      float over = H - edge - (8 + SightArt.listHeight(1, 0) + 11) * unit;
      if (!guided) {
         over = wind(p, spec, right, over, small, unit, log);
      }

      if (LauncherClient.holding || LauncherClient.winded > 0 || LauncherClient.breath < 60) {
         float w = 50 * unit;
         float k = LauncherClient.winded > 0 ? LauncherClient.winded / 60.0F : LauncherClient.breath / 60.0F;
         p.rect(right - w - unit, over, right, over + 3 * unit, -1610612736);
         p.rect(right - w, over + unit, right - w + (w - unit) * k, over + 2 * unit, LauncherClient.winded > 0 ? -42424 : -2307672);
      }

      last = log.toString();
   }

   private static void middle(SightPen p, String text, int W, float y, int cell, int color) {
      p.bold(text, Math.round((W - SightPen.boldWidth(text, cell)) / 2.0F), Math.round(y), cell, color, true);
   }

   private static float wind(SightPen p, LauncherSpec spec, float right, float y, int small, int unit, StringBuilder log) {
      Minecraft mc = Minecraft.getInstance();
      Vec3 wind = LauncherWind.at(mc.level.getGameTime());
      Vec3 look = mc.player.getViewVector(1.0F).multiply(1.0, 0.0, 1.0);
      if (look.lengthSqr() < 1.0E-6) {
         return y;
      } else {
         look = look.normalize();
         double cross = wind.dot(new Vec3(-look.z, 0.0, look.x));
         double drift = LauncherWind.driftAt(spec, 100.0, Math.abs(cross));
         String text = !(Math.abs(cross) < 0.5) && !Double.isNaN(drift) ? String.format(Locale.ROOT, "СНОС %.1f М НА 100 М", drift) : "ВЕТЕР ВДОЛЬ";
         float w = SightPen.boldWidth(text, small);
         float a = Math.abs(cross) < 0.5 ? 0.0F : 16 * unit;
         p.bold(text, right - w - a, y, small, -2307672, true);
         if (a > 0.0F) {
            float s = cross > 0.0 ? -1.0F : 1.0F;
            float x = right - 7 * unit;
            float m = y + 3.5F * small;
            p.line(x - s * 6.0F * unit, m, x + s * 5.0F * unit, m, unit, -2307672);
            p.line(x + s * 6.0F * unit, m, x + s * 2.0F * unit, m - 3 * unit, unit, -2307672);
            p.line(x + s * 6.0F * unit, m, x + s * 2.0F * unit, m + 3 * unit, unit, -2307672);
         }

         log.append(String.format(Locale.ROOT, "wind %.1f cross %.1f ", wind.length(), cross));
         return y - 8 * unit;
      }
   }

   private static String code(LauncherSpec spec) {
      return switch (spec) {
         case RPG18 -> "РПГ-18";
         case RPG26 -> "РПГ-26";
         case RPG27 -> "РПГ-27";
         case RPO_A -> "РПО-А";
         case M72 -> "M72";
         case AT4 -> "AT4";
         case RPG29 -> "РПГ-29";
         case MK153 -> "SMAW";
         case JAVELIN -> "JAVELIN";
         case IGLA_S -> "ИГЛА-С";
         case STINGER -> "STINGER";
      };
   }
}
