package com.flpv.couple;

import com.flpv.apps.FLPVApps;
import com.flpv.apps.FLPVBank;
import com.flpv.apps.FLPVJson;
import com.flpv.item.FLPVItems;
import com.flpv.knock.FLPVKnockState;
import com.flpv.kpz.FLPVKpz;
import com.flpv.look.FLPVLook;
import com.flpv.network.FLPVNetwork;
import com.flpv.network.FLPVPacketLimiter;
import com.flpv.network.interaction.FLPVIncomingOfferPacket;
import com.flpv.server.FLPVUserDataManager;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.server.admin.FLPVVanish;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.ClickEvent.Action;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.server.ServerLifecycleHooks;

public final class FLPVCouples {
   public static final String APP = "couple";
   public static final int C_DOWN = 1;
   public static final int S_ALL = 1;
   public static final int S_ONE = 2;
   public static final int S_CARRY = 3;
   public static final int S_DOWN = 4;
   public static final int S_ACT = 5;
   public static final int S_ACT_END = 6;
   public static final int ASK = 32;
   public static final int CARRY = 33;
   public static final int HUG = 34;
   public static final int KISS = 35;
   static final String TAG = "§6[Пара] §f";
   static final String NO = "§c[Пара] ";
   private static final long DIVORCE_MS = 30000L;
   private static FLPVCouples.Store store;
   private static final Map<UUID, FLPVCouples.Couple> OF = new HashMap<>();
   private static final Map<UUID, List<FLPVCouples.Offer>> OFFERS = new HashMap<>();
   private static final Map<String, Long> ASKED = new HashMap<>();
   private static final Map<UUID, Long> DIVORCE = new HashMap<>();
   private static final Map<UUID, String> TOLD = new HashMap<>();
   private static int ticks;
   static final int PAGE = 10;

   private FLPVCouples() {
   }

   private static Path file() {
      return FLPVJson.dir().resolve("couples_data.json");
   }

   private static synchronized FLPVCouples.Store store() {
      if (store != null) {
         return store;
      } else {
         FLPVCouples.Store var0 = FLPVJson.read(file(), FLPVCouples.Store.class);
         FLPVCouples.Store var5;
         store = var5 = var0 == null ? new FLPVCouples.Store() : var0;
         if (var5.couples == null) {
            var5.couples = new ArrayList<>();
         }

         if (var5.closed == null) {
            var5.closed = new HashSet<>();
         }

         if (var5.notes == null) {
            var5.notes = new HashMap<>();
         }

         OF.clear();

         for (FLPVCouples.Couple var2 : new ArrayList<>(var5.couples)) {
            UUID var3 = var2 == null ? null : id(var2.a);
            UUID var4 = var2 == null ? null : id(var2.b);
            if (var3 != null && var4 != null && !var3.equals(var4) && !OF.containsKey(var3) && !OF.containsKey(var4)) {
               OF.put(var3, var2);
               OF.put(var4, var2);
            } else {
               var5.couples.remove(var2);
            }
         }

         return var5;
      }
   }

   private static UUID id(String var0) {
      try {
         return var0 == null ? null : UUID.fromString(var0);
      } catch (IllegalArgumentException var2) {
         return null;
      }
   }

   private static void save() {
      FLPVJson.write(file(), store(), true);
   }

   static synchronized FLPVCouples.Couple of(UUID var0) {
      store();
      return var0 != null && CoupleConfig.get().enabled ? OF.get(var0) : null;
   }

   public static synchronized int kind(UUID var0) {
      FLPVCouples.Couple var1 = of(var0);
      return var1 == null ? 0 : var1.kind();
   }

   public static synchronized UUID partner(UUID var0) {
      FLPVCouples.Couple var1 = of(var0);
      return var1 == null ? null : id(var1.first(var0) ? var1.b : var1.a);
   }

   public static synchronized boolean couple(UUID var0, UUID var1) {
      return var0 != null && var1 != null && var1.equals(partner(var0));
   }

   public static synchronized String line(UUID var0) {
      if (!CoupleConfig.get().enabled) {
         return "";
      } else {
         FLPVCouples.Couple var1 = of(var0);
         if (var1 == null) {
            return CoupleText.line(0, false, false, "");
         } else {
            boolean var2 = var1.first(var0);
            return CoupleText.line(var1.kind(), var2 ? var1.aWoman : var1.bWoman, var2 ? var1.bWoman : var1.aWoman, var2 ? var1.bName : var1.aName);
         }
      }
   }

   public static synchronized String since(UUID var0) {
      FLPVCouples.Couple var1 = of(var0);
      return var1 == null ? "" : CoupleText.since(var1.kind(), var1.began(), System.currentTimeMillis());
   }

   public static synchronized boolean closed(UUID var0) {
      return store().closed.contains(var0.toString());
   }

   static String name(ServerPlayer var0) {
      return var0.getGameProfile().getName();
   }

   static void say(ServerPlayer var0, String var1) {
      if (var0 != null) {
         var0.sendSystemMessage(Component.literal(var1));
      }
   }

   public static String act(ServerPlayer var0, ServerPlayer var1, int var2) {
      if (var2 == 32) {
         return ask(var0, var1);
      } else {
         return var2 == 33 ? FLPVCarry.ask(var0, var1) : FLPVHugs.start(var0, var1, var2 == 35);
      }
   }

   private static String unfit(ServerPlayer var0, ServerPlayer var1, double var2) {
      CoupleConfig.Data var4 = CoupleConfig.get();
      if (!var4.enabled) {
         return "Сейчас это отключено.";
      } else if (var0 == var1) {
         return "Себе предложение не сделать.";
      } else if (!var0.isAlive() || var0.isSpectator() || FLPVKnockState.isKnocked(var0.getUUID())) {
         return "Сейчас вы не можете этого сделать.";
      } else if (FLPVKpz.isCuffed(var0.getUUID()) || FLPVKpz.isJailed(var0.getUUID())) {
         return "Не в наручниках.";
      } else if (var1.isAlive() && !var1.isSpectator()) {
         if (var0.level() != var1.level() || var0.distanceToSqr(var1) > var2 * var2) {
            return "Подойдите ближе: не дальше " + Math.round(var4.askReach) + " блоков.";
         } else if (closed(var1.getUUID())) {
            return name(var1) + " не принимает предложения.";
         } else {
            return var4.onlyManAndWoman && FLPVLook.female(var0) == FLPVLook.female(var1) ? "Пара бывает только из мужчины и женщины." : null;
         }
      } else {
         return "Игрок сейчас недоступен.";
      }
   }

   public static synchronized String ask(ServerPlayer var0, ServerPlayer var1) {
      CoupleConfig.Data var2 = CoupleConfig.get();
      String var3 = unfit(var0, var1, var2.askReach);
      if (var3 != null) {
         return var3;
      } else {
         UUID var4 = var0.getUUID();
         UUID var5 = var1.getUUID();
         int var6 = couple(var4, var5) ? 2 : 1;
         var3 = taken(var4, var5, var6);
         if (var3 != null) {
            return var3;
         } else if (var6 == 2 && pending(var4, var5, 32) != null && (var3 = FLPVHugs.ceremony(var1, var0)) != null) {
            return var3;
         } else if (take(var4, var5, 32) != null) {
            return agreed(var1, var0, var6);
         } else {
            var3 = var6 == 2 ? poor(var0) : null;
            if (var3 == null && var6 == 2) {
               var3 = noRing(var0);
            }

            if (var3 == null && var6 == 2 && var0.distanceToSqr(var1) > 9.0) {
               var3 = "Подойдите ближе: предложение делают рядом.";
            }

            if (var3 == null && var6 == 2) {
               var3 = FLPVCarry.unfit(var0, true);
            }

            if (var3 == null) {
               var3 = tooSoon(var0, var1, 32);
            }

            if (var3 != null) {
               return var3;
            } else {
               String var7 = var6 == 2 ? "предлагает вам пожениться" : "предлагает вам встречаться";
               offer(var0, var1, 32, var6, var7);
               if (var6 == 2) {
                  FLPVHugs.propose(var0, var1, var2.askSeconds);
               }

               say(
                  var0,
                  "§6[Пара] §f"
                     + (
                        var6 == 2
                           ? "Вы сделали предложение игроку §e"
                              + name(var1)
                              + "§f. Свадьба стоит §e"
                              + money(var2.weddingPrice)
                              + "§f, деньги спишутся после согласия."
                           : "Вы предложили игроку §e" + name(var1) + " §fвстречаться. Ответ ждём " + var2.askSeconds + " с."
                     )
               );
               FLPVActionLog.log(name(var0), name(var1), var6 == 2 ? "сделал предложение (брак)" : "предложил встречаться");
               return null;
            }
         }
      }
   }

   static synchronized String tooSoon(ServerPlayer var0, ServerPlayer var1, int var2) {
      long var3 = System.currentTimeMillis();
      long var5 = CoupleConfig.get().askAgainSeconds * 1000L;
      String var7 = var2 + ":" + var0.getUUID() + ">" + var1.getUUID();
      Long var8 = ASKED.get(var7);
      if (var8 != null && var3 - var8 < var5) {
         return "Вы уже спрашивали. Ещё раз можно через " + ((var5 - (var3 - var8)) / 1000L + 1L) + " с.";
      } else {
         if (ASKED.size() > 512) {
            ASKED.values().removeIf(var2x -> var3 - var2x > 600000L);
         }

         ASKED.put(var7, var3);
         return null;
      }
   }

   private static String taken(UUID var0, UUID var1, int var2) {
      FLPVCouples.Couple var3 = of(var0);
      FLPVCouples.Couple var4 = of(var1);
      if (var2 == 2) {
         return var3.kind() == 2 ? "Вы уже в браке." : null;
      } else if (var3 != null) {
         return "У вас уже есть пара: " + (var3.first(var0) ? var3.bName : var3.aName) + ". Расстаться: /marry divorce";
      } else {
         return var4 != null ? "У этого игрока уже есть пара." : null;
      }
   }

   private static String poor(ServerPlayer var0) {
      int var1 = CoupleConfig.get().weddingPrice;
      FLPVUserDataManager.UserData var2 = FLPVUserDataManager.getUserData(var0.getUUID(), name(var0));
      return var2 != null && var2.dollars >= var1 ? null : "Свадьба стоит " + money(var1) + ", у вас " + money(var2 == null ? 0 : var2.dollars) + ".";
   }

   private static String noRing(ServerPlayer var0) {
      return CoupleConfig.get().ringNeeded && !ring(var0, false) ? "Нужно обручальное кольцо: завод, раздел «Снаряжение»." : null;
   }

   private static boolean ring(ServerPlayer var0, boolean var1) {
      Inventory var2 = var0.getInventory();

      for (int var3 = 0; var3 < var2.getContainerSize(); var3++) {
         ItemStack var4 = var2.getItem(var3);
         if (var4.is((Item)FLPVItems.WEDDING_RING.get())) {
            if (var1) {
               var4.shrink(1);
               var2.setChanged();
            }

            return true;
         }
      }

      return false;
   }

   static String money(int var0) {
      return String.format(Locale.ROOT, "%,d", var0).replace(',', ' ') + " $";
   }

   static synchronized void offer(ServerPlayer var0, ServerPlayer var1, int var2, int var3, String var4) {
      long var5 = System.currentTimeMillis();
      List<FLPVCouples.Offer> var7 = OFFERS.computeIfAbsent(var1.getUUID(), var0x -> new ArrayList<>());
      var7.removeIf(var4x -> var4x.until < var5 || var4x.type == var2 && var4x.from.equals(var0.getUUID()));
      var7.add(new FLPVCouples.Offer(var0.getUUID(), var2, var3, var5 + CoupleConfig.get().askSeconds * 1000L));
      String var8 = name(var0);
      FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var1), new FLPVIncomingOfferPacket(var0.getId(), var8, var2, "§b" + var8 + " §f" + var4));
      var1.sendSystemMessage(
         Component.literal("§6[Пара] §f§e" + var8 + " §f" + var4 + ". ")
            .append(button("§a[Согласиться]", "/marry accept " + var8))
            .append(" ")
            .append(button("§c[Отказать]", "/marry deny " + var8))
      );
   }

   static MutableComponent button(String var0, String var1) {
      return Component.literal(var0)
         .withStyle(
            var1x -> var1x.withClickEvent(new ClickEvent(Action.RUN_COMMAND, var1))
               .withHoverEvent(new HoverEvent(net.minecraft.network.chat.HoverEvent.Action.SHOW_TEXT, Component.literal(var1)))
         );
   }

   private static FLPVCouples.Offer take(UUID var0, UUID var1, int var2) {
      List<FLPVCouples.Offer> var3 = OFFERS.get(var0);
      if (var3 == null) {
         return null;
      } else {
         long var4 = System.currentTimeMillis();
         var3.removeIf(var2x -> var2x.until < var4);

         for (FLPVCouples.Offer var7 : var3) {
            if (var7.type == var2 && var7.from.equals(var1)) {
               var3.remove(var7);
               closePlate(var0, var1);
               return var7;
            }
         }

         return null;
      }
   }

   private static FLPVCouples.Offer pending(UUID var0, UUID var1, int var2) {
      List<FLPVCouples.Offer> var3 = OFFERS.get(var0);
      long var4 = System.currentTimeMillis();
      if (var3 != null) {
         for (FLPVCouples.Offer var7 : var3) {
            if (var7.type == var2 && var7.until >= var4 && var7.from.equals(var1)) {
               return var7;
            }
         }
      }

      return null;
   }

   private static void closePlate(UUID var0, UUID var1) {
      MinecraftServer var2 = ServerLifecycleHooks.getCurrentServer();
      ServerPlayer var3 = var2 == null ? null : var2.getPlayerList().getPlayer(var0);
      ServerPlayer var4 = var2 == null ? null : var2.getPlayerList().getPlayer(var1);
      if (var3 != null && var4 != null) {
         FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var3), new FLPVIncomingOfferPacket(var4.getId(), "", 0, ""));
      }
   }

   public static boolean offerType(int var0) {
      return var0 == 32 || var0 == 33;
   }

   public static synchronized void answer(ServerPlayer var0, ServerPlayer var1, int var2, boolean var3) {
      FLPVCouples.Offer var4 = var3 && var2 == 32 ? pending(var0.getUUID(), var1.getUUID(), var2) : null;
      String var5 = var4 != null && var4.kind == 2 ? FLPVHugs.ceremony(var1, var0) : null;
      if (var5 != null) {
         say(var0, "§c[Пара] " + var5 + " §fПредложение ждёт ещё " + Math.max(1L, (var4.until - System.currentTimeMillis()) / 1000L) + " с, кнопка в чате.");
      } else {
         FLPVCouples.Offer var6 = take(var0.getUUID(), var1.getUUID(), var2);
         if (var6 == null) {
            say(var0, "§c[Пара] Предложение уже недействительно.");
         } else if (!var3) {
            if (var2 == 32) {
               FLPVHugs.endProposal(var1.getUUID());
            }

            say(var1, "§c[Пара] §e" + name(var0) + " §cотказывается.");
            say(var0, "§6[Пара] §fВы отказали игроку §e" + name(var1) + "§f.");
            FLPVActionLog.log(name(var0), name(var1), var2 == 33 ? "отказалась на руки" : "отказал в предложении");
         } else {
            String var7 = var2 == 33 ? FLPVCarry.start(var1, var0, true) : agreed(var1, var0, var6.kind);
            if (var7 != null) {
               if (var2 == 32) {
                  FLPVHugs.endProposal(var1.getUUID());
               }

               say(var0, "§c[Пара] " + var7);
               say(var1, "§c[Пара] " + var7);
            }
         }
      }
   }

   static synchronized String answer(ServerPlayer var0, String var1, boolean var2) {
      List var3 = OFFERS.get(var0.getUUID());
      long var4 = System.currentTimeMillis();

      for (int var6 = var3 == null ? -1 : var3.size() - 1; var6 >= 0; var6--) {
         FLPVCouples.Offer var7 = (FLPVCouples.Offer)var3.get(var6);
         ServerPlayer var8 = var0.server.getPlayerList().getPlayer(var7.from);
         if (var7.until >= var4 && var8 != null && (var1.isEmpty() || name(var8).equalsIgnoreCase(var1))) {
            answer(var0, var8, var7.type, var2);
            return null;
         }
      }

      return "Вам сейчас никто ничего не предлагает.";
   }

   private static String agreed(ServerPlayer var0, ServerPlayer var1, int var2) {
      CoupleConfig.Data var3 = CoupleConfig.get();
      String var4 = unfit(var0, var1, var3.askReach + 4.0);
      UUID var5 = var0.getUUID();
      UUID var6 = var1.getUUID();
      if (var4 == null && var2 == 2 && !couple(var5, var6)) {
         var4 = "Вы больше не пара.";
      }

      if (var4 == null) {
         var4 = taken(var5, var6, var2);
      }

      if (var4 == null && var2 == 2) {
         var4 = poor(var0);
      }

      if (var4 == null && var2 == 2) {
         var4 = noRing(var0);
      }

      if (var4 != null) {
         return var4;
      } else {
         long var7 = System.currentTimeMillis();
         if (var2 == 1) {
            FLPVCouples.Couple var9 = new FLPVCouples.Couple();
            var9.a = var5.toString();
            var9.b = var6.toString();
            var9.since = var7;
            var9.aName = name(var0);
            var9.bName = name(var1);
            var9.aWoman = FLPVLook.female(var0);
            var9.bWoman = FLPVLook.female(var1);
            store().couples.add(var9);
            OF.put(var5, var9);
            OF.put(var6, var9);

            for (ServerPlayer var13 : new ServerPlayer[]{var0, var1}) {
               ServerPlayer var14 = var13 == var0 ? var1 : var0;
               say(
                  var13,
                  "§6[Пара] §fВы и §e"
                     + name(var14)
                     + " §fтеперь пара. Обнять, поцеловать в щёку, взять на руки: колесо действий на игроке. Свадьба: §e/marry "
                     + name(var14)
                     + " §f("
                     + money(var3.weddingPrice)
                     + ")."
               );
            }

            FLPVActionLog.log(name(var0), name(var1), "стали парой");
         } else {
            if (!charge(var0, var3.weddingPrice, "Свадьба с " + name(var1))) {
               return "Не удалось списать деньги.";
            }

            if (var3.ringNeeded) {
               ring(var0, true);
            }

            FLPVCouples.Couple var15 = of(var5);
            var15.wed = var7;
            boolean var16 = FLPVLook.female(var0) != FLPVLook.female(var1);
            MutableComponent var17 = Component.literal(
               "§6[FLPV] §fСвадьба! §e" + name(var0) + " §fи §e" + name(var1) + " §f" + (var16 ? "теперь муж и жена." : "теперь в браке.")
            );
            if (var3.weddingInChat) {
               for (ServerPlayer var19 : var0.server.getPlayerList().getPlayers()) {
                  var19.sendSystemMessage(var17);
               }
            } else {
               var0.sendSystemMessage(var17);
               var1.sendSystemMessage(var17);
            }

            FLPVActionLog.log(name(var0), name(var1), "вступили в брак", var3.weddingPrice + " $");
         }

         save();
         tell(var0.server);
         if (var2 == 2 && FLPVHugs.ceremony(var0, var1) == null) {
            FLPVHugs.wed(var0, var1);
         } else {
            FLPVHugs.hearts(var0, var1);
         }

         return null;
      }
   }

   private static boolean charge(ServerPlayer var0, int var1, String var2) {
      if (var1 <= 0) {
         return true;
      } else {
         FLPVUserDataManager.UserData var3 = FLPVUserDataManager.getUserData(var0.getUUID(), name(var0));
         if (var3 != null && var3.dollars >= var1) {
            FLPVBank.note(name(var0), var2);
            var3.dollars -= var1;
            FLPVUserDataManager.saveUserData(var0.getUUID(), var3);
            FLPVUserDataManager.triggerSync(var0);
            return true;
         } else {
            return false;
         }
      }
   }

   static synchronized Component divorce(ServerPlayer var0, boolean var1) {
      FLPVCouples.Couple var2 = of(var0.getUUID());
      if (var2 == null) {
         return Component.literal("§c[Пара] У вас нет пары.");
      } else {
         boolean var3 = var2.first(var0.getUUID());
         boolean var4 = var2.kind() == 2;
         String var5 = var3 ? var2.bName : var2.aName;
         long var6 = System.currentTimeMillis();
         Long var8 = DIVORCE.get(var0.getUUID());
         if (var1 && var8 != null && var6 - var8 <= 30000L) {
            DIVORCE.remove(var0.getUUID());
            UUID var9 = partner(var0.getUUID());
            FLPVCarry.stop(var0.getUUID(), "");
            store().couples.remove(var2);
            OF.remove(var0.getUUID());
            OF.remove(var9);
            String var10 = "§c[Пара] §e" + name(var0) + (var4 ? " §cразвёлся с вами." : " §cбольше не ваша пара.");
            ServerPlayer var11 = var0.server.getPlayerList().getPlayer(var9);
            if (var11 != null) {
               say(var11, var10);
            } else {
               store().notes.computeIfAbsent(var9.toString(), var0x -> new ArrayList<>()).add(var10);
            }

            save();
            tell(var0.server);
            FLPVActionLog.log(name(var0), var5, var4 ? "развод" : "расстались");
            return Component.literal("§6[Пара] §f" + (var4 ? "Вы развелись с §e" : "Вы расстались с §e") + var5 + "§f.");
         } else {
            DIVORCE.put(var0.getUUID(), var6);
            return Component.literal(
                  "§6[Пара] §f" + (var4 ? "Развестись с §e" : "Расстаться с §e") + var5 + "§f? " + (var4 ? "Деньги за свадьбу не вернутся. " : "")
               )
               .append(button("§c[Да]", "/marry divorce yes"));
         }
      }
   }

   static synchronized String close(ServerPlayer var0, boolean var1) {
      FLPVCouples.Store var2 = store();
      if (var1 ? var2.closed.add(var0.getUUID().toString()) : var2.closed.remove(var0.getUUID().toString())) {
         save();
         if (var1) {
            OFFERS.remove(var0.getUUID());
            if (FLPVCarry.carried(var0.getUUID())) {
               FLPVCarry.stop(var0.getUUID(), "");
            }
         }

         return var1 ? "Предложения отключены: вам никто не предложит пару и не возьмёт на руки. Включить: §e/marry on" : "Предложения снова включены.";
      } else {
         return var1 ? "Предложения и так отключены." : "Предложения и так включены.";
      }
   }

   static synchronized Component info(MinecraftServer var0, String var1) {
      if (!CoupleConfig.get().enabled) {
         return Component.literal("§c[Пара] Сейчас это отключено.");
      } else {
         ServerPlayer var2 = var0.getPlayerList().getPlayerByName(var1);
         UUID var3 = var2 == null ? null : var2.getUUID();
         String var4 = var2 == null ? var1 : name(var2);

         for (FLPVCouples.Couple var6 : store().couples) {
            if (var3 != null) {
               break;
            }

            if (var6.aName.equalsIgnoreCase(var1) || var6.bName.equalsIgnoreCase(var1)) {
               boolean var7 = var6.aName.equalsIgnoreCase(var1);
               var3 = id(var7 ? var6.a : var6.b);
               var4 = var7 ? var6.aName : var6.bName;
            }
         }

         if (var3 == null) {
            return Component.literal("§6[Пара] §f§e" + var1 + "§f: сведений о паре нет.");
         } else {
            String var8 = since(var3);
            return Component.literal("§6[Пара] §f§e" + var4 + "§f: " + line(var3) + (var8.isEmpty() ? "" : " §7(" + var8 + ")"));
         }
      }
   }

   static synchronized List<String> list(int var0) {
      ArrayList var1 = CoupleConfig.get().enabled ? new ArrayList<>(store().couples) : new ArrayList();
      var1.sort(Comparator.comparingInt(FLPVCouples.Couple::kind).reversed().thenComparingLong(FLPVCouples.Couple::began));
      ArrayList var2 = new ArrayList();
      int var3 = Math.max(1, (var1.size() + 10 - 1) / 10);
      var0 = Math.max(1, Math.min(var3, var0));
      var2.add(
         "§6[Пара] §f"
            + (
               var1.isEmpty()
                  ? "Пар пока нет."
                  : "Пары: §e" + var1.size() + (var3 > 1 ? " §7(стр. " + var0 + " из " + var3 + ", дальше: /marry list " + (var0 % var3 + 1) + ")" : "")
            )
      );
      long var4 = System.currentTimeMillis();

      for (int var6 = (var0 - 1) * 10; var6 < Math.min(var1.size(), var0 * 10); var6++) {
         FLPVCouples.Couple var7 = (FLPVCouples.Couple)var1.get(var6);
         var2.add(
            "§7• §e"
               + var7.aName
               + " §fи §e"
               + var7.bName
               + " §7"
               + (var7.kind() == 2 ? "в браке " : "пара ")
               + CoupleText.since(var7.kind(), var7.began(), var4)
         );
      }

      return var2;
   }

   public static void handle(ServerPlayer var0, int var1, FriendlyByteBuf var2) {
      if (FLPVPacketLimiter.allow(var0, "couple", 6.0, 12.0)) {
         if (var1 == 1) {
            FLPVCarry.stop(var0.getUUID(), "");
         }
      }
   }

   private static String signature(ServerPlayer var0) {
      if (FLPVVanish.isVanished(var0.getUUID())) {
         return "";
      } else {
         FLPVCouples.Couple var1 = of(var0.getUUID());
         return FLPVLook.female(var0) + (var1 == null ? "" : "|" + var1.kind() + var1.a + var1.b + var1.aName + "|" + var1.bName + var1.aWoman + var1.bWoman);
      }
   }

   private static void write(FriendlyByteBuf var0, ServerPlayer var1) {
      UUID var2 = var1.getUUID();
      FLPVCouples.Couple var3 = of(var2);
      var0.writeUUID(var2);
      var0.writeBoolean(FLPVLook.female(var1));
      var0.writeByte(var3 == null ? 0 : var3.kind());
      if (var3 != null) {
         boolean var4 = var3.first(var2);
         var0.writeUUID(id(var4 ? var3.b : var3.a));
         var0.writeUtf(var4 ? var3.bName : var3.aName, 64);
         var0.writeBoolean(var4 ? var3.bWoman : var3.aWoman);
         var0.writeLong(var3.began());
      }
   }

   static synchronized void tell(MinecraftServer var0) {
      if (var0 != null) {
         List<ServerPlayer> var1 = var0.getPlayerList().getPlayers();

         for (ServerPlayer var3 : var1) {
            FLPVCouples.Couple var4 = of(var3.getUUID());
            if (var4 != null) {
               known(var4, var3);
            }

            String var5 = signature(var3);
            if (!var5.equals(TOLD.put(var3.getUUID(), var5)) && !var5.isEmpty()) {
               for (ServerPlayer var7 : var1) {
                  if (var7.connection != null) {
                     FLPVApps.send(var7, "couple", 2, var1x -> write(var1x, var3));
                  }
               }
            }
         }
      }
   }

   private static void known(FLPVCouples.Couple var0, ServerPlayer var1) {
      boolean var2 = var0.first(var1.getUUID());
      boolean var3 = FLPVLook.female(var1);
      String var4 = name(var1);
      if (var2 ? var0.aWoman != var3 || !var0.aName.equals(var4) : var0.bWoman != var3 || !var0.bName.equals(var4)) {
         if (var2) {
            var0.aWoman = var3;
            var0.aName = var4;
         } else {
            var0.bWoman = var3;
            var0.bName = var4;
         }

         save();
      }
   }

   private static void sendAll(ServerPlayer var0) {
      ArrayList<ServerPlayer> var1 = new ArrayList<>();

      for (ServerPlayer var3 : var0.server.getPlayerList().getPlayers()) {
         if (!FLPVVanish.isVanished(var3.getUUID())) {
            var1.add(var3);
         }
      }

      FLPVApps.send(var0, "couple", 1, var1x -> {
         var1x.writeVarInt(var1.size());

         for (ServerPlayer var3x : var1) {
            write(var1x, var3x);
         }

         CoupleConfig.Data var4 = CoupleConfig.get();
         var1x.writeByte((var4.enabled ? 1 : 0) | (var4.markOverHead ? 2 : 0));
         var1x.writeVarInt(var4.weddingPrice);
      });
   }

   @SubscribeEvent
   public static void onServerStarting(ServerStartingEvent var0) {
      synchronized (FLPVCouples.class) {
         store = null;
         OF.clear();
         OFFERS.clear();
         ASKED.clear();
         DIVORCE.clear();
         TOLD.clear();
      }

      CoupleConfig.forget();
      FLPVCarry.clear();
      FLPVHugs.clear();
   }

   @SubscribeEvent
   public static void onLogin(PlayerLoggedInEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1 && var1.connection != null) {
         synchronized (FLPVCouples.class) {
            TOLD.remove(var1.getUUID());
            sendAll(var1);
            tell(var1.server);
            List<String> var3 = store().notes.remove(var1.getUUID().toString());
            if (var3 != null) {
               for (String var5 : var3) {
                  say(var1, var5);
               }

               save();
            }
         }
      }
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END) {
         FLPVCarry.tick(var0.getServer());
         FLPVHugs.tick(var0.getServer());
         if (++ticks % 40 == 0) {
            tell(var0.getServer());
         }
      }
   }

   public static synchronized void forget(UUID var0) {
      TOLD.remove(var0);
      OFFERS.remove(var0);
      DIVORCE.remove(var0);

      for (List<FLPVCouples.Offer> var2 : OFFERS.values()) {
         var2.removeIf(var1 -> var1.from.equals(var0));
      }
   }

   public static synchronized void testReload() {
      store = null;
      store();
   }

   public static synchronized void testReset(ServerPlayer var0) {
      FLPVCouples.Couple var1 = OF.get(var0.getUUID());
      if (var1 != null) {
         store().couples.remove(var1);
         OF.values().removeIf(var1x -> var1x == var1);
      }

      ASKED.clear();
      OFFERS.clear();
      store().closed.remove(var0.getUUID().toString());
      FLPVHugs.forget(var0.getUUID());
      save();
      tell(var0.server);
   }

   public static final class Couple {
      public String a = "";
      public String b = "";
      public String aName = "";
      public String bName = "";
      public boolean aWoman;
      public boolean bWoman;
      public long since;
      public long wed;

      public int kind() {
         return this.wed > 0L ? 2 : 1;
      }

      public long began() {
         return this.wed > 0L ? this.wed : this.since;
      }

      boolean first(UUID var1) {
         return this.a.equals(var1.toString());
      }
   }

   private record Offer(UUID from, int type, int kind, long until) {
   }

   private static final class Store {
      int version = 1;
      List<FLPVCouples.Couple> couples = new ArrayList<>();
      Set<String> closed = new HashSet<>();
      Map<String, List<String>> notes = new HashMap<>();
   }
}
