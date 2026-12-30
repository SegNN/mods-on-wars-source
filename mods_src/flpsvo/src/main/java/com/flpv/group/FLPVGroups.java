package com.flpv.group;

import com.flpv.apps.FLPVApps;
import com.flpv.apps.FLPVJson;
import com.flpv.network.FLPVNetwork;
import com.flpv.network.interaction.FLPVIncomingOfferPacket;
import com.flpv.server.FLPVIgnore;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.server.admin.FLPVVanish;
import com.flpv.server.combat.FLPVFriendlyFire;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.ClickEvent.Action;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.server.ServerLifecycleHooks;

public final class FLPVGroups {
   public static final String APP = "grp";
   public static final int S_ALL = 1;
   public static final int LIMIT = 12;
   public static final int INVITE = 36;
   static final String TAG = "§a[Группа] §f";
   static final String NO = "§c[Группа] ";
   private static final long OFFER_MS = 60000L;
   private static final long AGAIN_MS = 15000L;
   private static FLPVGroups.Store store;
   private static final Map<UUID, FLPVGroups.Group> OF = new HashMap<>();
   private static final Map<UUID, List<FLPVGroups.Offer>> OFFERS = new HashMap<>();
   private static final Map<String, Long> ASKED = new HashMap<>();
   private static int ticks;

   private FLPVGroups() {
   }

   private static Path file() {
      return FLPVJson.dir().resolve("groups.json");
   }

   private static synchronized FLPVGroups.Store store() {
      if (store != null) {
         return store;
      } else {
         FLPVGroups.Store var0 = FLPVJson.read(file(), FLPVGroups.Store.class);
         FLPVGroups.Store var3;
         store = var3 = var0 == null ? new FLPVGroups.Store() : var0;
         if (var3.groups == null) {
            var3.groups = new ArrayList<>();
         }

         OF.clear();

         for (FLPVGroups.Group var2 : new ArrayList<>(var3.groups)) {
            if (var2 != null && var2.members != null) {
               var2.members.removeIf(var1 -> var1 == null || id(var1.id) == null || OF.putIfAbsent(id(var1.id), var2) != null);
            }

            if (var2 != null && var2.side == null) {
               var2.side = "";
            }

            if (var2 == null || var2.members == null || var2.members.size() <= 1) {
               var3.groups.remove(var2);
               OF.values().removeIf(var1 -> var1 == var2);
            }
         }

         return var3;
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

   static synchronized FLPVGroups.Group of(UUID var0) {
      store();
      return var0 == null ? null : OF.get(var0);
   }

   public static synchronized boolean together(UUID var0, UUID var1) {
      FLPVGroups.Group var2 = of(var0);
      return var2 != null && var1 != null && !var0.equals(var1) && OF.get(var1) == var2;
   }

   public static synchronized int size(UUID var0) {
      FLPVGroups.Group var1 = of(var0);
      return var1 == null ? 0 : var1.members.size();
   }

   public static synchronized boolean leader(UUID var0) {
      FLPVGroups.Group var1 = of(var0);
      return var1 != null && var0.equals(var1.leader());
   }

   static String name(ServerPlayer var0) {
      return var0.getGameProfile().getName();
   }

   static void say(ServerPlayer var0, String var1) {
      if (var0 != null) {
         var0.sendSystemMessage(Component.literal(var1));
      }
   }

   static String unfit(ServerPlayer var0, ServerPlayer var1) {
      if (var0 == var1) {
         return "Себя добавить нельзя.";
      } else if (FLPVFriendlyFire.factionOf(var0.getUUID()).isEmpty()) {
         return "Сначала выберите сторону.";
      } else {
         return FLPVFriendlyFire.sameFaction(var0, var1) ? null : "В группу можно взять только своего.";
      }
   }

   public static synchronized String invite(ServerPlayer var0, ServerPlayer var1) {
      String var2 = unfit(var0, var1);
      if (var2 != null) {
         return var2;
      } else {
         FLPVGroups.Group var3 = of(var0.getUUID());
         FLPVGroups.Group var4 = of(var1.getUUID());
         if (var3 != null && var3 == var4) {
            return name(var1) + " уже в вашей группе.";
         } else if (var3 != null && var3.members.size() >= 12) {
            return "В группе уже 12 человек, это предел.";
         } else if (var3 == null && take(var0.getUUID(), var1.getUUID())) {
            return join(var1, var0);
         } else if (var4 != null) {
            return name(var1) + " уже в другой группе.";
         } else {
            long var5 = System.currentTimeMillis();
            String var7 = var0.getUUID() + ">" + var1.getUUID();
            Long var8 = ASKED.get(var7);
            if (var8 != null && var5 - var8 < 15000L) {
               return "Вы уже звали. Ещё раз можно через " + ((15000L - (var5 - var8)) / 1000L + 1L) + " с.";
            } else {
               if (ASKED.size() > 512) {
                  ASKED.values().removeIf(var2x -> var5 - var2x > 15000L);
               }

               ASKED.put(var7, var5);
               say(var0, "§a[Группа] §fВы позвали §e" + name(var1) + "§f. Ждём ответа минуту.");
               if (FLPVIgnore.hides(var1.getUUID(), var0.getUUID())) {
                  return null;
               } else {
                  List<FLPVGroups.Offer> var9 = OFFERS.computeIfAbsent(var1.getUUID(), var0x -> new ArrayList<>());
                  var9.removeIf(var3x -> var3x.until < var5 || var3x.from.equals(var0.getUUID()));
                  var9.add(new FLPVGroups.Offer(var0.getUUID(), var5 + 60000L));
                  if (var0.level() == var1.level() && var1.connection != null) {
                     FLPVNetwork.CHANNEL
                        .send(
                           PacketDistributor.PLAYER.with(() -> var1),
                           new FLPVIncomingOfferPacket(var0.getId(), name(var0), 36, "§b" + name(var0) + " §fзовёт вас в группу друзей")
                        );
                  }

                  var1.sendSystemMessage(
                     Component.literal(
                           "§a[Группа] §f§e"
                              + name(var0)
                              + " §fзовёт вас в группу друзей"
                              + (var3 == null ? "" : " §7(в ней " + var3.members.size() + ")")
                              + "§f. "
                        )
                        .append(button("§a[Вступить]", "/group accept " + name(var0)))
                        .append(" ")
                        .append(button("§c[Отказать]", "/group deny " + name(var0)))
                  );
                  FLPVActionLog.log(name(var0), name(var1), "позвал в группу");
                  return null;
               }
            }
         }
      }
   }

   static MutableComponent button(String var0, String var1) {
      return Component.literal(var0)
         .withStyle(
            var1x -> var1x.withClickEvent(new ClickEvent(Action.RUN_COMMAND, var1))
               .withHoverEvent(new HoverEvent(net.minecraft.network.chat.HoverEvent.Action.SHOW_TEXT, Component.literal(var1)))
         );
   }

   private static boolean take(UUID var0, UUID var1) {
      List<FLPVGroups.Offer> var2 = OFFERS.get(var0);
      long var3 = System.currentTimeMillis();
      if (var2 == null) {
         return false;
      } else {
         var2.removeIf(var2x -> var2x.until < var3);
         if (!var2.removeIf(var1x -> var1x.from.equals(var1))) {
            return false;
         } else {
            MinecraftServer var5 = ServerLifecycleHooks.getCurrentServer();
            ServerPlayer var6 = var5 == null ? null : var5.getPlayerList().getPlayer(var0);
            ServerPlayer var7 = var5 == null ? null : var5.getPlayerList().getPlayer(var1);
            if (var6 != null && var7 != null && var6.connection != null) {
               FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var6), new FLPVIncomingOfferPacket(var7.getId(), "", 0, ""));
            }

            return true;
         }
      }
   }

   public static synchronized void answer(ServerPlayer var0, ServerPlayer var1, boolean var2) {
      if (!take(var0.getUUID(), var1.getUUID())) {
         say(var0, "§c[Группа] Приглашение уже недействительно.");
      } else if (!var2) {
         say(var1, "§c[Группа] §e" + name(var0) + " §cне хочет в группу.");
         say(var0, "§a[Группа] §fВы отказали игроку §e" + name(var1) + "§f.");
      } else {
         String var3 = join(var1, var0);
         if (var3 != null) {
            say(var0, "§c[Группа] " + var3);
         }
      }
   }

   static synchronized String answer(ServerPlayer var0, String var1, boolean var2) {
      List var3 = OFFERS.get(var0.getUUID());
      long var4 = System.currentTimeMillis();

      for (int var6 = var3 == null ? -1 : var3.size() - 1; var6 >= 0; var6--) {
         FLPVGroups.Offer var7 = (FLPVGroups.Offer)var3.get(var6);
         ServerPlayer var8 = var0.server.getPlayerList().getPlayer(var7.from);
         if (var7.until >= var4 && var8 != null && (var1.isEmpty() || name(var8).equalsIgnoreCase(var1))) {
            answer(var0, var8, var2);
            return null;
         }
      }

      return "Вас сейчас никто не зовёт.";
   }

   private static String join(ServerPlayer var0, ServerPlayer var1) {
      String var2 = unfit(var0, var1);
      if (var2 != null) {
         return var2;
      } else if (of(var1.getUUID()) != null) {
         return "Вы уже в группе. Выйти из неё: /group leave";
      } else {
         FLPVGroups.Group var3 = of(var0.getUUID());
         if (var3 != null && var3.members.size() >= 12) {
            return "В этой группе уже 12 человек.";
         } else {
            if (var3 == null) {
               var3 = new FLPVGroups.Group();
               var3.side = FLPVFriendlyFire.factionOf(var0.getUUID());
               store().groups.add(var3);
               put(var3, var0);
            }

            put(var3, var1);
            OFFERS.remove(var1.getUUID());
            save();
            tell(var1.server, var3);
            each(var1.server, var3, "§e" + name(var1) + " §fтеперь в группе (" + var3.members.size() + " из 12).", var1.getUUID());
            say(
               var1,
               "§a[Группа] §fВы в группе игрока §e"
                  + var3.members.get(0).name
                  + "§f: "
                  + var3.members.size()
                  + " из 12. Друзья зелёные на карте и с меткой над головой. Список: §e/group"
            );
            FLPVActionLog.log(name(var1), name(var0), "вступил в группу", var3.members.size() + "/12");
            return null;
         }
      }
   }

   private static void put(FLPVGroups.Group var0, ServerPlayer var1) {
      FLPVGroups.Member var2 = new FLPVGroups.Member();
      var2.id = var1.getUUID().toString();
      var2.name = name(var1);
      var0.members.add(var2);
      OF.put(var1.getUUID(), var0);
   }

   private static void each(MinecraftServer var0, FLPVGroups.Group var1, String var2, UUID var3) {
      for (FLPVGroups.Member var5 : var1.members) {
         UUID var6 = id(var5.id);
         if (!var6.equals(var3)) {
            say(var0.getPlayerList().getPlayer(var6), "§a[Группа] §f" + var2);
         }
      }
   }

   private static void out(MinecraftServer var0, FLPVGroups.Group var1, UUID var2, String var3) {
      boolean var4 = var2.equals(var1.leader());
      var1.members.removeIf(var1x -> var1x.id.equals(var2.toString()));
      OF.remove(var2);
      send(var0.getPlayerList().getPlayer(var2));
      if (var1.members.size() < 2) {
         each(var0, var1, var3 + " Группа распущена.", null);

         for (FLPVGroups.Member var6 : var1.members) {
            OF.remove(id(var6.id));
         }

         store().groups.remove(var1);

         for (FLPVGroups.Member var8 : var1.members) {
            send(var0.getPlayerList().getPlayer(id(var8.id)));
         }
      } else {
         each(var0, var1, var3 + (var4 ? " Теперь командир группы §e" + var1.members.get(0).name + "§f." : ""), null);
         tell(var0, var1);
      }

      save();
   }

   public static synchronized String leave(ServerPlayer var0) {
      FLPVGroups.Group var1 = of(var0.getUUID());
      if (var1 == null) {
         return "Вы не в группе.";
      } else {
         out(var0.server, var1, var0.getUUID(), "§e" + name(var0) + " §fвышел из группы.");
         say(var0, "§a[Группа] §fВы вышли из группы.");
         FLPVActionLog.log(name(var0), "-", "вышел из группы");
         return null;
      }
   }

   public static synchronized String remove(ServerPlayer var0, String var1) {
      FLPVGroups.Group var2 = of(var0.getUUID());
      if (var2 == null) {
         return "Вы не в группе.";
      } else {
         FLPVGroups.Member var3 = null;

         for (FLPVGroups.Member var5 : var2.members) {
            if (var5.name.equalsIgnoreCase(var1)) {
               var3 = var5;
            }
         }

         if (var3 == null) {
            return "Игрока «" + var1 + "» нет в вашей группе.";
         } else {
            UUID var6 = id(var3.id);
            if (var6.equals(var0.getUUID())) {
               return leave(var0);
            } else if (!var0.getUUID().equals(var2.leader())) {
               return "Убирать из группы может только её командир: " + var2.members.get(0).name + ".";
            } else {
               out(var0.server, var2, var6, "§e" + var3.name + " §fбольше не в группе.");
               say(var0.server.getPlayerList().getPlayer(var6), "§c[Группа] §e" + name(var0) + " §cубрал вас из группы.");
               FLPVActionLog.log(name(var0), var3.name, "убрал из группы");
               return null;
            }
         }
      }
   }

   static synchronized String disband(ServerPlayer var0) {
      FLPVGroups.Group var1 = of(var0.getUUID());
      if (var1 == null) {
         return "Вы не в группе.";
      } else if (!var0.getUUID().equals(var1.leader())) {
         return "Распустить группу может только её командир: " + var1.members.get(0).name + ". Выйти: /group leave";
      } else {
         each(var0.server, var1, "Командир распустил группу.", null);
         store().groups.remove(var1);

         for (FLPVGroups.Member var3 : var1.members) {
            OF.remove(id(var3.id));
         }

         for (FLPVGroups.Member var5 : var1.members) {
            send(var0.server.getPlayerList().getPlayer(id(var5.id)));
         }

         save();
         FLPVActionLog.log(name(var0), "-", "распустил группу");
         return null;
      }
   }

   static synchronized List<String> others(UUID var0) {
      ArrayList var1 = new ArrayList();
      FLPVGroups.Group var2 = of(var0);
      if (var2 != null) {
         for (FLPVGroups.Member var4 : var2.members) {
            if (!var4.id.equals(var0.toString())) {
               var1.add(var4.name);
            }
         }
      }

      return var1;
   }

   static synchronized List<Component> list(ServerPlayer var0) {
      ArrayList var1 = new ArrayList();
      FLPVGroups.Group var2 = of(var0.getUUID());
      if (var2 == null) {
         return var1;
      } else {
         boolean var3 = var0.getUUID().equals(var2.leader());
         var1.add(Component.literal("§a[Группа] §fВ группе " + var2.members.size() + " из 12: ").append(button("§7[Выйти]", "/group leave")));

         for (int var4 = 0; var4 < var2.members.size(); var4++) {
            FLPVGroups.Member var5 = var2.members.get(var4);
            ServerPlayer var6 = var0.server.getPlayerList().getPlayer(id(var5.id));
            boolean var7 = var6 != null && (var6 == var0 || !FLPVVanish.hides(var6, var0));
            MutableComponent var8 = Component.literal(
               "§7• " + (var7 ? "§a" : "§7") + var5.name + (var4 == 0 ? " §e(командир)" : "") + (var7 ? "" : " §8не в сети")
            );
            var1.add(var3 && var4 > 0 ? var8.append(" ").append(button("§c[Убрать]", "/group remove " + var5.name)) : var8);
         }

         return var1;
      }
   }

   private static void tell(MinecraftServer var0, FLPVGroups.Group var1) {
      for (FLPVGroups.Member var3 : var1.members) {
         send(var0.getPlayerList().getPlayer(id(var3.id)));
      }
   }

   private static void send(ServerPlayer var0) {
      if (var0 != null && var0.connection != null) {
         FLPVGroups.Group var1 = of(var0.getUUID());
         List<FLPVGroups.Member> var2 = var1 == null ? List.of() : new ArrayList<>(var1.members);
         FLPVApps.send(var0, "grp", 1, var1x -> {
            var1x.writeVarInt(var2.size());

            for (FLPVGroups.Member var3 : var2) {
               var1x.writeUUID(id(var3.id));
               var1x.writeUtf(var3.name, 64);
            }
         });
      }
   }

   @SubscribeEvent
   public static void onServerStarting(ServerStartingEvent var0) {
      synchronized (FLPVGroups.class) {
         store = null;
         OF.clear();
         OFFERS.clear();
         ASKED.clear();
      }
   }

   @SubscribeEvent
   public static void onLogin(PlayerLoggedInEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1 && var1.connection != null) {
         synchronized (FLPVGroups.class) {
            FLPVGroups.Group var3 = of(var1.getUUID());
            FLPVGroups.Member var4 = var3 == null ? null : var3.of(var1.getUUID());
            if (var4 != null && !var4.name.equals(name(var1))) {
               var4.name = name(var1);
               save();
               tell(var1.server, var3);
            } else {
               send(var1);
            }
         }
      }
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END && ++ticks % 40 == 0) {
         sides(var0.getServer());
      }
   }

   static synchronized void sides(MinecraftServer var0) {
      if (var0 != null && !store().groups.isEmpty()) {
         for (ServerPlayer var2 : new ArrayList<>(var0.getPlayerList().getPlayers())) {
            FLPVGroups.Group var3 = OF.get(var2.getUUID());
            String var4 = var3 == null ? "" : FLPVFriendlyFire.factionOf(var2.getUUID());
            if (!var4.isEmpty() && !var4.equals(var3.side)) {
               if (var3.side.isEmpty()) {
                  var3.side = var4;
                  save();
               } else {
                  out(var0, var3, var2.getUUID(), "§e" + name(var2) + " §fсменил сторону и вышел из группы.");
                  say(var2, "§c[Группа] Вы сменили сторону и вышли из группы друзей.");
                  FLPVActionLog.log(name(var2), "-", "вышел из группы", "смена стороны");
               }
            }
         }
      }
   }

   public static synchronized void forget(UUID var0) {
      OFFERS.remove(var0);

      for (List<FLPVGroups.Offer> var2 : OFFERS.values()) {
         var2.removeIf(var1 -> var1.from.equals(var0));
      }
   }

   public static synchronized void testReload() {
      store = null;
      store();
   }

   public static void testSides(MinecraftServer var0) {
      sides(var0);
   }

   public static synchronized void testReset(ServerPlayer var0) {
      FLPVGroups.Group var1 = of(var0.getUUID());
      if (var1 != null) {
         out(var0.server, var1, var0.getUUID(), "");
      }

      OFFERS.clear();
      ASKED.clear();
   }

   public static final class Group {
      public String side = "";
      public List<FLPVGroups.Member> members = new ArrayList<>();

      UUID leader() {
         return FLPVGroups.id(this.members.get(0).id);
      }

      FLPVGroups.Member of(UUID var1) {
         String var2 = var1.toString();

         for (FLPVGroups.Member var4 : this.members) {
            if (var4.id.equals(var2)) {
               return var4;
            }
         }

         return null;
      }
   }

   public static final class Member {
      public String id = "";
      public String name = "";
   }

   private record Offer(UUID from, long until) {
   }

   private static final class Store {
      int version = 1;
      List<FLPVGroups.Group> groups = new ArrayList<>();
   }
}
