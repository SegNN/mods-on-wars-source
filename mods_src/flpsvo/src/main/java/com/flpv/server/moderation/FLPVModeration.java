package com.flpv.server.moderation;

import com.flpv.FLPV;
import com.flpv.apps.FLPVJson;
import com.flpv.apps.FLPVPlayerIds;
import com.flpv.server.FLPVLicenses;
import com.flpv.server.FLPVMaintenance;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.util.FLPVSite;
import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.tree.CommandNode;
import java.lang.reflect.Field;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.ClickEvent.Action;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.server.players.UserBanList;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.event.CommandEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.server.ServerLifecycleHooks;
import org.apache.commons.lang3.StringUtils;

public final class FLPVModeration {
   public static final ZoneId MOSCOW = ZoneId.of("Europe/Moscow");
   public static final String PREFIX = "§c§l[МОДЕРАЦИЯ] §r";
   private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm", Locale.ROOT);
   private static final Set<String> CHAT_COMMANDS = Set.of("msg", "tell", "w", "me", "say", "teammsg", "tm", "n", "looc", "do", "try");
   public static LongSupplier clock = System::currentTimeMillis;
   private static FLPVModeration.Config config;
   private static FLPVModeration.Store store;
   private static final Map<UUID, Long> MUTE_UNTIL = new ConcurrentHashMap<>();
   private static final Map<UUID, Long> VOICE_NOTICE = new ConcurrentHashMap<>();
   private static int tickCounter;
   private static final Pattern PART = Pattern.compile("(\\d+)([a-zа-яё]+)");
   private static final SuggestionProvider<CommandSourceStack> ONLINE = (var0, var1) -> SharedSuggestionProvider.suggest(
      ((CommandSourceStack)var0.getSource()).getServer().getPlayerList().getPlayerNamesArray(), var1
   );
   private static final SuggestionProvider<CommandSourceStack> BANNED = (var0, var1) -> {
      ArrayList<String> var2 = new ArrayList<>();
      synchronized (FLPVModeration.class) {
         for (FLPVModeration.Punish var5 : store().bans.values()) {
            if (var5.name != null) {
               var2.add(var5.name);
            }
         }
      }

      for (String var6 : ((CommandSourceStack)var0.getSource()).getServer().getPlayerList().getBans().getUserList()) {
         var2.add(var6);
      }

      return SharedSuggestionProvider.suggest(var2, var1);
   };
   private static final SuggestionProvider<CommandSourceStack> MUTED = (var0, var1) -> {
      ArrayList<String> var2 = new ArrayList<>();
      synchronized (FLPVModeration.class) {
         for (FLPVModeration.Punish var5 : store().mutes.values()) {
            if (var5.name != null) {
               var2.add(var5.name);
            }
         }
      }

      return SharedSuggestionProvider.suggest(var2, var1);
   };
   private static final SuggestionProvider<CommandSourceStack> WARNED = (var0, var1) -> SharedSuggestionProvider.suggest(
      warned("").stream().map(GameProfile::getName).toList(), var1
   );
   public static final SuggestionProvider<CommandSourceStack> OFFLINE = (var0, var1) -> {
      String var2 = var1.getRemaining().toLowerCase(Locale.ROOT);
      PlayerList var3 = ((CommandSourceStack)var0.getSource()).getServer().getPlayerList();
      knownNames()
         .stream()
         .filter(var2x -> var2x.toLowerCase(Locale.ROOT).contains(var2) && var3.getPlayerByName(var2x) == null)
         .sorted(Comparator.comparing(var1x -> !var1x.toLowerCase(Locale.ROOT).startsWith(var2)))
         .limit(20L)
         .forEach(var1::suggest);
      return var1.buildFuture();
   };
   private static final int WARN_PAGE = 10;

   private FLPVModeration() {
   }

   private static Path file() {
      return FLPVJson.dir().resolve("moderation.json");
   }

   public static synchronized FLPVModeration.Config config() {
      if (config == null) {
         Path var0 = FLPVJson.dir().resolve("moderation_config.json");
         config = FLPVJson.read(var0, FLPVModeration.Config.class);
         if (config == null) {
            config = new FLPVModeration.Config();
         }

         if (config.warnLimit < 1) {
            config.warnLimit = 5;
         }

         if (config.warnBanHours < 1) {
            config.warnBanHours = 12;
         }

         if (config.defaultMuteMinutes < 1) {
            config.defaultMuteMinutes = 60;
         }

         config.rulesUrl = FLPVSite.fix(config.rulesUrl);
         if (config.rulesUrl == null || config.rulesUrl.contains("1_Nt0DWQqYs74qbmpY3_Ax1r823iypsBscRVBWBV8MxE")) {
            config.rulesUrl = (new FLPVModeration.Config()).rulesUrl;
         }

         FLPVJson.write(var0, config, true);
      }

      return config;
   }

   private static synchronized FLPVModeration.Store store() {
      if (store == null) {
         store = FLPVJson.read(file(), FLPVModeration.Store.class);
         if (store == null) {
            store = new FLPVModeration.Store();
         }

         if (store.warns == null) {
            store.warns = new HashMap<>();
         }

         if (store.bans == null) {
            store.bans = new HashMap<>();
         }

         if (store.mutes == null) {
            store.mutes = new HashMap<>();
         }

         if (store.names == null) {
            store.names = new HashMap<>();
         }

         if (store.byName == null) {
            store.byName = new HashMap<>();
         }

         if (store.byName.isEmpty()) {
            for (Entry var1 : store.names.entrySet()) {
               if (var1.getValue() != null) {
                  store.byName.put(((String)var1.getValue()).toLowerCase(Locale.ROOT), (String)var1.getKey());
               }
            }
         }

         for (Entry var5 : store.mutes.entrySet()) {
            try {
               MUTE_UNTIL.put(
                  UUID.fromString((String)var5.getKey()),
                  ((FLPVModeration.Punish)var5.getValue()).forever() ? Long.MAX_VALUE : ((FLPVModeration.Punish)var5.getValue()).until
               );
            } catch (IllegalArgumentException var3) {
            }
         }
      }

      return store;
   }

   private static synchronized void remember(UUID var0, String var1) {
      if (var0 != null && var1 != null) {
         store().names.put(var0.toString(), var1);
         store().byName.put(var1.toLowerCase(Locale.ROOT), var0.toString());
      }
   }

   private static void save() {
      FLPVJson.write(file(), store, true);
   }

   public static String duration(long var0) {
      long var2 = Math.max(1L, (var0 + 999L) / 1000L);
      long var4 = var2 / 86400L;
      long var6 = var2 % 86400L / 3600L;
      long var8 = var2 % 3600L / 60L;
      long var10 = var2 % 60L;
      StringBuilder var12 = new StringBuilder();
      if (var4 > 0L) {
         var12.append(var4).append(" д. ");
      }

      if (var6 > 0L) {
         var12.append(var6).append(" ч. ");
      }

      if (var8 > 0L && var4 == 0L) {
         var12.append(var8).append(" мин. ");
      }

      if (var4 == 0L && var6 == 0L && var8 == 0L) {
         var12.append(var10).append(" с. ");
      }

      return var12.toString().trim();
   }

   public static String moscow(long var0) {
      return WHEN.format(Instant.ofEpochMilli(var0).atZone(MOSCOW)) + " МСК";
   }

   public static long parseDuration(String var0) {
      if (var0 == null) {
         return -1L;
      } else {
         String var1 = var0.trim().toLowerCase(Locale.ROOT);
         if (var1.isEmpty()) {
            return -1L;
         } else if (!var1.equals("perm")
            && !var1.equals("permanent")
            && !var1.equals("forever")
            && !var1.equals("навсегда")
            && !var1.equals("перм")
            && !var1.equals("0")) {
            Matcher var2 = PART.matcher(var1);
            long var3 = 0L;
            int var5 = 0;

            while (var2.find()) {
               if (var2.start() != var5) {
                  return -1L;
               }

               var5 = var2.end();

               long var6;
               try {
                  var6 = Long.parseLong(var2.group(1));
               } catch (NumberFormatException var12) {
                  return -1L;
               }

               String var10 = var2.group(2);

               long var8 = switch (var10) {
                  case "s", "sec", "с", "сек" -> 1000L;
                  case "m", "min", "м", "мин" -> 60000L;
                  case "h", "ч", "час" -> 3600000L;
                  case "d", "д", "дн" -> 86400000L;
                  case "w", "н", "нед" -> 604800000L;
                  default -> -1L;
               };
               if (var8 < 0L || var6 <= 0L || var6 > 100000L) {
                  return -1L;
               }

               var3 += var6 * var8;
            }

            return var5 == var1.length() && var3 > 0L ? var3 : -1L;
         } else {
            return 0L;
         }
      }
   }

   public static void title(ServerPlayer var0, String var1, String var2, int var3, int var4, int var5) {
      if (var0 != null && var0.connection != null) {
         var0.connection.send(new ClientboundSetTitlesAnimationPacket(var3, var4, var5));
         var0.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal(var2 == null ? "" : var2)));
         var0.connection.send(new ClientboundSetTitleTextPacket(Component.literal(var1)));
      }
   }

   public static void sound(ServerPlayer var0, SoundEvent var1, float var2) {
      if (var0 != null && var0.connection != null) {
         var0.playNotifySound(var1, SoundSource.MASTER, 0.6F, var2);
      }
   }

   private static void broadcast(MinecraftServer var0, String var1) {
      if (var0 != null) {
         var0.getPlayerList().broadcastSystemMessage(Component.literal(var1), false);
      }
   }

   public static void toAdmins(MinecraftServer var0, String var1) {
      if (var0 != null) {
         for (ServerPlayer var3 : var0.getPlayerList().getPlayers()) {
            if (var3.hasPermissions(2)) {
               var3.sendSystemMessage(Component.literal(var1));
            }
         }

         FLPV.LOGGER.info(var1.replaceAll("§.", ""));
      }
   }

   private static String reasonOr(String var0) {
      String var1 = var0 == null ? "" : var0.replaceAll("[§\\p{Cntrl}]", "").trim();
      if (var1.length() > 200) {
         var1 = var1.substring(0, 200);
      }

      return var1.isEmpty() ? "не указана" : var1;
   }

   private static long warnBanMs() {
      return config().warnBanHours * 3600000L;
   }

   public static synchronized FLPVModeration.WarnResult warn(MinecraftServer var0, GameProfile var1, String var2, String var3) {
      FLPVModeration.Store var4 = store();
      String var5 = var1.getId().toString();
      remember(var1.getId(), var1.getName());
      FLPVModeration.Warn var6 = new FLPVModeration.Warn();
      var6.by = var2;
      var6.reason = reasonOr(var3);
      var6.time = clock.getAsLong();
      List var7 = var4.warns.computeIfAbsent(var5, var0x -> new ArrayList<>());
      var7.add(var6);
      int var8 = var7.size();
      int var9 = config().warnLimit;
      FLPVActionLog.log(var2, var1.getName(), "Варн " + var8 + "/" + var9, var6.reason);
      ServerPlayer var10 = var0 == null ? null : var0.getPlayerList().getPlayer(var1.getId());
      if (var10 != null) {
         title(var10, "§c§lПРЕДУПРЕЖДЕНИЕ " + var8 + "/" + var9, "§f" + var6.reason, 10, 80, 20);
         var10.sendSystemMessage(
            Component.literal(
               "§c§l[МОДЕРАЦИЯ] §r§fВам выдано §cпредупреждение "
                  + var8
                  + "/"
                  + var9
                  + "§f от §e"
                  + var2
                  + "§f.\n§7Причина: §f"
                  + var6.reason
                  + "\n§7При "
                  + var9
                  + "/"
                  + var9
                  + " — бан на §c"
                  + duration(warnBanMs())
                  + "§7, предупреждения после этого обнуляются."
            )
         );
         sound(var10, (SoundEvent)SoundEvents.NOTE_BLOCK_BASS.value(), 0.6F);
      }

      toAdmins(var0, "§c§l[МОДЕРАЦИЯ] §r§e" + var2 + "§f выдал варн §e" + var1.getName() + " §c(" + var8 + "/" + var9 + ")§f: §7" + var6.reason);
      if (var8 >= var9) {
         var4.warns.remove(var5);
         save();
         ban(var0, var1, "Система (" + var9 + "/" + var9 + " предупреждений)", warnBanMs(), var9 + "/" + var9 + " предупреждений, последнее: " + var6.reason);
         return new FLPVModeration.WarnResult(var8, true);
      } else {
         save();
         return new FLPVModeration.WarnResult(var8, false);
      }
   }

   public static synchronized List<FLPVModeration.Warn> warns(UUID var0) {
      List<FLPVModeration.Warn> var1 = store().warns.get(var0.toString());
      return (List<FLPVModeration.Warn>)(var1 == null ? List.of() : new ArrayList<>(var1));
   }

   public static synchronized FLPVModeration.Warn unwarn(UUID var0, int var1) {
      List var2 = store().warns.get(var0.toString());
      if (var2 != null && !var2.isEmpty()) {
         int var3 = var1 <= 0 ? var2.size() - 1 : var1 - 1;
         if (var3 >= 0 && var3 < var2.size()) {
            FLPVModeration.Warn var4 = (FLPVModeration.Warn)var2.remove(var3);
            if (var2.isEmpty()) {
               store().warns.remove(var0.toString());
            }

            save();
            return var4;
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   public static synchronized int clearWarns(UUID var0) {
      List var1 = store().warns.remove(var0.toString());
      if (var1 != null && !var1.isEmpty()) {
         save();
         return var1.size();
      } else {
         return 0;
      }
   }

   public static synchronized FLPVModeration.Punish ban(MinecraftServer var0, GameProfile var1, String var2, long var3, String var5) {
      FLPVModeration.Store var6 = store();
      long var7 = clock.getAsLong();
      FLPVModeration.Punish var9 = new FLPVModeration.Punish();
      var9.name = var1.getName();
      var9.by = var2;
      var9.reason = reasonOr(var5);
      var9.since = var7;
      var9.until = var3 <= 0L ? 0L : var7 + var3;
      var6.bans.put(var1.getId().toString(), var9);
      remember(var1.getId(), var1.getName());
      save();
      FLPVLicenses.revokeAll(var1.getId());
      String var10 = var9.forever() ? "§4навсегда" : "§cна " + duration(var3);
      FLPVActionLog.log(var2, var1.getName(), var9.forever() ? "Бан навсегда" : "Бан " + duration(var3), var9.reason);
      broadcast(var0, "§c§l[МОДЕРАЦИЯ] §r§fИгрок §e" + var1.getName() + "§f забанен " + var10 + "§f. §7Причина: §f" + var9.reason + " §8(" + var2 + ")");
      ServerPlayer var11 = var0 == null ? null : var0.getPlayerList().getPlayer(var1.getId());
      if (var11 != null && var11.connection != null) {
         var11.connection.disconnect(banScreen(var9, var7));
      }

      return var9;
   }

   public static synchronized boolean unban(MinecraftServer var0, GameProfile var1, String var2) {
      FLPVModeration.Punish var3 = store().bans.remove(var1.getId().toString());
      boolean var4 = false;
      if (var0 != null) {
         UserBanList var5 = var0.getPlayerList().getBans();
         if (var5.isBanned(var1)) {
            var5.remove(var1);
            var4 = true;
         }
      }

      if (var3 == null && !var4) {
         return false;
      } else {
         save();
         FLPVActionLog.log(var2, var1.getName(), "Разбан", "");
         toAdmins(var0, "§c§l[МОДЕРАЦИЯ] §r§e" + var2 + "§f разбанил §e" + var1.getName());
         return true;
      }
   }

   public static synchronized FLPVModeration.Punish activeBan(UUID var0) {
      FLPVModeration.Punish var1 = store().bans.get(var0.toString());
      if (var1 == null) {
         return null;
      } else if (!var1.active(clock.getAsLong())) {
         store().bans.remove(var0.toString());
         save();
         return null;
      } else {
         return var1;
      }
   }

   public static Component banScreen(FLPVModeration.Punish var0, long var1) {
      StringBuilder var3 = new StringBuilder();
      var3.append("§c§l[МОДЕРАЦИЯ]\n§4§lВЫ ЗАБАНЕНЫ НА СЕРВЕРЕ\n\n");
      var3.append("§7Забанил: §f").append(var0.by).append('\n');
      var3.append("§7Причина: §f").append(var0.reason).append('\n');
      if (var0.forever()) {
         var3.append("§7Срок: §4§lнавсегда\n");
      } else {
         var3.append("§7Срок: §cдо ").append(moscow(var0.until)).append('\n');
         var3.append("§7Осталось: §f").append(duration(var0.until - var1)).append('\n');
      }

      var3.append('\n').append("§7Не согласны? Обжалуйте бан у администрации проекта,\n§7указав свой ник, дату и причину бана.\n");
      var3.append("§7Правила сервера: §9").append(config().rulesUrl);
      return Component.literal(var3.toString());
   }

   public static Component loginRefusal(GameProfile var0) {
      if (var0 != null && var0.getId() != null) {
         Component var1 = FLPVMaintenance.loginRefusal(var0);
         if (var1 != null) {
            return var1;
         } else {
            try {
               FLPVModeration.Punish var2 = activeBan(var0.getId());
               return var2 == null ? null : banScreen(var2, clock.getAsLong());
            } catch (RuntimeException var3) {
               FLPV.LOGGER.error("Ban check failed for {}", var0.getName(), var3);
               return null;
            }
         }
      } else {
         return null;
      }
   }

   public static synchronized FLPVModeration.Punish mute(MinecraftServer var0, GameProfile var1, String var2, long var3, String var5) {
      FLPVModeration.Store var6 = store();
      long var7 = clock.getAsLong();
      FLPVModeration.Punish var9 = new FLPVModeration.Punish();
      var9.name = var1.getName();
      var9.by = var2;
      var9.reason = reasonOr(var5);
      var9.since = var7;
      var9.until = var3 <= 0L ? 0L : var7 + var3;
      var6.mutes.put(var1.getId().toString(), var9);
      remember(var1.getId(), var1.getName());
      MUTE_UNTIL.put(var1.getId(), var9.forever() ? Long.MAX_VALUE : var9.until);
      save();
      String var10 = var9.forever() ? "навсегда" : "на " + duration(var3);
      FLPVActionLog.log(var2, var1.getName(), var9.forever() ? "Мут навсегда" : "Мут " + duration(var3), var9.reason);
      broadcast(
         var0,
         "§c§l[МОДЕРАЦИЯ] §r§fИгрок §e" + var1.getName() + "§f получил мут §c" + var10 + "§f (чат и голос). §7Причина: §f" + var9.reason + " §8(" + var2 + ")"
      );
      ServerPlayer var11 = var0 == null ? null : var0.getPlayerList().getPlayer(var1.getId());
      if (var11 != null) {
         title(var11, "§c§lВЫ В МУТЕ", "§fЧат и голосовой чат отключены " + var10, 10, 80, 20);
         var11.sendSystemMessage(
            Component.literal(
               "§c§l[МОДЕРАЦИЯ] §r§fВы получили мут §c"
                  + var10
                  + "§f от §e"
                  + var2
                  + "§f.\n§7Причина: §f"
                  + var9.reason
                  + (var9.forever() ? "" : "\n§7До: §f" + moscow(var9.until))
                  + "\n§7Нельзя писать в чат, в мессенджер КПК и говорить в голосовом чате."
            )
         );
         sound(var11, (SoundEvent)SoundEvents.NOTE_BLOCK_BASS.value(), 0.5F);
      }

      return var9;
   }

   public static synchronized boolean unmute(MinecraftServer var0, GameProfile var1, String var2) {
      FLPVModeration.Punish var3 = store().mutes.remove(var1.getId().toString());
      MUTE_UNTIL.remove(var1.getId());
      if (var3 == null) {
         return false;
      } else {
         save();
         FLPVActionLog.log(var2, var1.getName(), "Снят мут", "");
         toAdmins(var0, "§c§l[МОДЕРАЦИЯ] §r§e" + var2 + "§f снял мут с §e" + var1.getName());
         ServerPlayer var4 = var0 == null ? null : var0.getPlayerList().getPlayer(var1.getId());
         if (var4 != null) {
            var4.sendSystemMessage(Component.literal("§c§l[МОДЕРАЦИЯ] §r§aМут снят администратором: §fвы снова можете писать и говорить."));
         }

         return true;
      }
   }

   public static synchronized FLPVModeration.Punish activeMute(UUID var0) {
      FLPVModeration.Punish var1 = store().mutes.get(var0.toString());
      if (var1 == null) {
         return null;
      } else if (!var1.active(clock.getAsLong())) {
         store().mutes.remove(var0.toString());
         MUTE_UNTIL.remove(var0);
         save();
         return null;
      } else {
         return var1;
      }
   }

   public static boolean voiceMuted(UUID var0) {
      if (var0 == null) {
         return false;
      } else {
         if (store == null) {
            store();
         }

         Long var1 = MUTE_UNTIL.get(var0);
         return var1 != null && var1 > clock.getAsLong();
      }
   }

   public static String muteNotice(UUID var0) {
      FLPVModeration.Punish var1 = activeMute(var0);
      if (var1 == null) {
         return null;
      } else {
         String var2 = var1.forever() ? "§4навсегда" : "§fещё §c" + duration(var1.until - clock.getAsLong()) + " §8(до " + moscow(var1.until) + ")";
         return "§c§l[МОДЕРАЦИЯ] §r§cВы в муте §f— " + var2 + "§f. §7Причина: §f" + var1.reason;
      }
   }

   public static String muteToast(UUID var0) {
      FLPVModeration.Punish var1 = activeMute(var0);
      if (var1 == null) {
         return null;
      } else {
         return var1.forever() ? "Вы в муте навсегда" : "Вы в муте ещё " + duration(var1.until - clock.getAsLong());
      }
   }

   public static void onVoiceBlocked(ServerPlayer var0) {
      if (var0 != null) {
         long var1 = System.currentTimeMillis();
         Long var3 = VOICE_NOTICE.get(var0.getUUID());
         if (var3 == null || var1 - var3 >= 5000L) {
            VOICE_NOTICE.put(var0.getUUID(), var1);
            MinecraftServer var4 = var0.getServer();
            if (var4 != null) {
               var4.execute(() -> {
                  FLPVModeration.Punish var1x = activeMute(var0.getUUID());
                  if (var1x != null && var0.connection != null) {
                     String var2 = var1x.forever() ? "навсегда" : "ещё " + duration(var1x.until - clock.getAsLong());
                     var0.connection.send(new ClientboundSetActionBarTextPacket(Component.literal("§c§lВЫ В МУТЕ §f— голосовой чат отключён " + var2)));
                  }
               });
            }
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onChat(ServerChatEvent var0) {
      ServerPlayer var1 = var0.getPlayer();
      if (var1 != null) {
         String var2 = muteNotice(var1.getUUID());
         if (var2 != null) {
            var0.setCanceled(true);
            var1.sendSystemMessage(Component.literal(var2));
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void onCommand(CommandEvent var0) {
      ServerPlayer var1 = ((CommandSourceStack)var0.getParseResults().getContext().getSource()).getPlayer();
      if (var1 != null) {
         String var2 = var0.getParseResults().getReader().getString().trim();
         if (var2.startsWith("/")) {
            var2 = var2.substring(1);
         }

         int var3 = var2.indexOf(32);
         String var4 = (var3 < 0 ? var2 : var2.substring(0, var3)).toLowerCase(Locale.ROOT);
         if (CHAT_COMMANDS.contains(var4)) {
            String var5 = muteNotice(var1.getUUID());
            if (var5 != null) {
               var0.setCanceled(true);
               var1.sendSystemMessage(Component.literal(var5));
            }
         }
      }
   }

   @SubscribeEvent
   public static void onLogin(PlayerLoggedInEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         synchronized (FLPVModeration.class) {
            remember(var1.getUUID(), var1.getGameProfile().getName());
         }

         Component var7 = loginRefusal(var1.getGameProfile());
         if (var7 != null && var1.connection != null) {
            var1.connection.disconnect(var7);
         } else {
            List var3 = warns(var1.getUUID());
            if (!var3.isEmpty()) {
               FLPVModeration.Warn var4 = (FLPVModeration.Warn)var3.get(var3.size() - 1);
               var1.sendSystemMessage(
                  Component.literal(
                     "§c§l[МОДЕРАЦИЯ] §r§fУ вас §c"
                        + var3.size()
                        + "/"
                        + config().warnLimit
                        + "§f предупреждений. §7Последнее: §f"
                        + var4.reason
                        + " §8("
                        + var4.by
                        + ", "
                        + moscow(var4.time)
                        + ")"
                  )
               );
            }

            String var8 = muteNotice(var1.getUUID());
            if (var8 != null) {
               var1.sendSystemMessage(Component.literal(var8));
            }
         }
      }
   }

   @SubscribeEvent
   public static void onTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END && ++tickCounter >= 20) {
         tickCounter = 0;
         if (!MUTE_UNTIL.isEmpty()) {
            long var1 = clock.getAsLong();
            MinecraftServer var3 = var0.getServer();

            for (Entry var5 : new ArrayList<>(MUTE_UNTIL.entrySet())) {
               if ((Long)var5.getValue() <= var1) {
                  activeMute((UUID)var5.getKey());
                  ServerPlayer var6 = var3 == null ? null : var3.getPlayerList().getPlayer((UUID)var5.getKey());
                  if (var6 != null) {
                     var6.sendSystemMessage(Component.literal("§c§l[МОДЕРАЦИЯ] §r§aСрок мута закончился: §fвы снова можете писать и говорить."));
                     sound(var6, (SoundEvent)SoundEvents.NOTE_BLOCK_PLING.value(), 1.4F);
                  }
               }
            }
         }
      }
   }

   private static String actor(CommandSourceStack var0) {
      ServerPlayer var1 = var0.getPlayer();
      return var1 != null ? var1.getGameProfile().getName() : "Консоль";
   }

   public static synchronized List<GameProfile> warned(String var0) {
      String var1 = var0 == null ? "" : var0.toLowerCase(Locale.ROOT);
      ArrayList<GameProfile> var2 = new ArrayList<>();

      for (Entry var4 : store().warns.entrySet()) {
         if (var4.getValue() != null && !((List)var4.getValue()).isEmpty()) {
            String var5 = store().names.getOrDefault(var4.getKey(), (String)var4.getKey());

            try {
               if (var5.equalsIgnoreCase(var1)) {
                  return List.of(new GameProfile(UUID.fromString((String)var4.getKey()), var5));
               }

               if (var5.toLowerCase(Locale.ROOT).contains(var1)) {
                  var2.add(new GameProfile(UUID.fromString((String)var4.getKey()), var5));
               }
            } catch (IllegalArgumentException var7) {
            }
         }
      }

      var2.sort(Comparator.comparingLong(var0x -> -lastWarn(var0x.getId())));
      return var2;
   }

   private static List<GameProfile> warnedAs(MinecraftServer var0, String var1) {
      List var2 = warned(var1);
      if (var2.size() == 1 && ((GameProfile)var2.get(0)).getName().equalsIgnoreCase(var1)) {
         return var2;
      } else {
         synchronized (FLPVModeration.class) {
            return !store().byName.containsKey(var1.toLowerCase(Locale.ROOT)) && var0.getPlayerList().getPlayerByName(var1) == null ? var2 : List.of();
         }
      }
   }

   private static long lastWarn(UUID var0) {
      List var1 = warns(var0);
      return var1.isEmpty() ? 0L : ((FLPVModeration.Warn)var1.get(var1.size() - 1)).time;
   }

   public static GameProfile profile(MinecraftServer var0, String var1) {
      GameProfile var2 = seen(var0, var1);
      if (var2 != null) {
         return var2;
      } else {
         try {
            if (var0.getProfileCache() != null) {
               Optional var3 = var0.getProfileCache().get(var1);
               if (var3.isPresent()) {
                  return (GameProfile)var3.get();
               }
            }
         } catch (RuntimeException var4) {
         }

         return !var0.usesAuthentication() ? new GameProfile(UUIDUtil.createOfflinePlayerUUID(var1), var1) : null;
      }
   }

   private static GameProfile target(CommandContext<CommandSourceStack> var0) {
      String var1 = StringArgumentType.getString(var0, "player");
      GameProfile var2 = profile(((CommandSourceStack)var0.getSource()).getServer(), var1);
      if (var2 == null) {
         ((CommandSourceStack)var0.getSource()).sendFailure(Component.literal("Игрок «" + var1 + "» не найден (он ни разу не заходил на сервер)."));
      }

      return var2;
   }

   private static boolean self(CommandContext<CommandSourceStack> var0, GameProfile var1) {
      ServerPlayer var2 = ((CommandSourceStack)var0.getSource()).getPlayer();
      if (var2 != null && var2.getUUID().equals(var1.getId())) {
         ((CommandSourceStack)var0.getSource()).sendFailure(Component.literal("Нельзя наказать самого себя."));
         return true;
      } else {
         return false;
      }
   }

   static FLPVModeration.TermAndReason split(String var0, long var1) {
      if (var0 != null && !var0.isBlank()) {
         String var3 = var0.trim();
         int var4 = var3.indexOf(32);
         String var5 = var4 < 0 ? var3 : var3.substring(0, var4);
         long var6 = parseDuration(var5);
         return var6 >= 0L
            ? new FLPVModeration.TermAndReason(var6, var4 < 0 ? "" : var3.substring(var4 + 1).trim())
            : new FLPVModeration.TermAndReason(var1, var3);
      } else {
         return new FLPVModeration.TermAndReason(var1, "");
      }
   }

   private static int doBan(CommandContext<CommandSourceStack> var0, String var1) {
      GameProfile var2 = target(var0);
      if (var2 != null && !self(var0, var2)) {
         FLPVModeration.TermAndReason var3 = split(var1, 0L);
         ban(((CommandSourceStack)var0.getSource()).getServer(), var2, actor((CommandSourceStack)var0.getSource()), var3.ms(), var3.reason());
         ((CommandSourceStack)var0.getSource())
            .sendSuccess(
               () -> Component.literal(
                  "§c§l[МОДЕРАЦИЯ] §r§fБан выдан: §e" + var2.getName() + "§f " + (var3.ms() <= 0L ? "навсегда" : "на " + duration(var3.ms()))
               ),
               false
            );
         return 1;
      } else {
         return 0;
      }
   }

   private static int doTempBan(CommandContext<CommandSourceStack> var0, String var1) {
      GameProfile var2 = target(var0);
      if (var2 != null && !self(var0, var2)) {
         String var3 = var1 == null ? "" : var1.trim();
         int var4 = var3.indexOf(32);
         long var5 = parseDuration(var4 < 0 ? var3 : var3.substring(0, var4));
         if (var5 <= 0L) {
            ((CommandSourceStack)var0.getSource())
               .sendFailure(Component.literal("Использование: /tempban <ник> <время> <причина>. Время: 30m, 2h, 3d (минуты, часы, дни)."));
            return 0;
         } else {
            String var7 = var4 < 0 ? "" : var3.substring(var4 + 1).trim();
            if (var7.isEmpty()) {
               var7 = "не указана";
            }

            ban(((CommandSourceStack)var0.getSource()).getServer(), var2, actor((CommandSourceStack)var0.getSource()), var5, var7);
            String var8 = var7;
            ((CommandSourceStack)var0.getSource())
               .sendSuccess(
                  () -> Component.literal("§c§l[МОДЕРАЦИЯ] §r§fВременный бан: §e" + var2.getName() + "§f на " + duration(var5) + " §7(" + var8 + ")"), false
               );
            return 1;
         }
      } else {
         return 0;
      }
   }

   private static Set<String> knownNames() {
      TreeSet var0 = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
      var0.addAll(FLPVPlayerIds.all().values());
      synchronized (FLPVModeration.class) {
         for (String var3 : store().names.values()) {
            if (var3 != null) {
               var0.add(var3);
            }
         }

         return var0;
      }
   }

   private static GameProfile seen(MinecraftServer var0, String var1) {
      ServerPlayer var2 = var0.getPlayerList().getPlayerByName(var1);
      if (var2 != null) {
         return var2.getGameProfile();
      } else {
         synchronized (FLPVModeration.class) {
            String var4 = store().byName.get(var1.toLowerCase(Locale.ROOT));
            label36:
            if (var4 != null) {
               GameProfile var10000;
               try {
                  var10000 = new GameProfile(UUID.fromString(var4), store().names.getOrDefault(var4, var1));
               } catch (IllegalArgumentException var7) {
                  break label36;
               }

               return var10000;
            }
         }

         for (Entry var10 : FLPVPlayerIds.all().entrySet()) {
            if (((String)var10.getValue()).equalsIgnoreCase(var1)) {
               return new GameProfile((UUID)var10.getKey(), (String)var10.getValue());
            }
         }

         return null;
      }
   }

   private static List<String> similar(String var0) {
      String var1 = var0.toLowerCase(Locale.ROOT);
      HashMap<String, Integer> var2 = new HashMap<>();

      for (String var4 : knownNames()) {
         String var5 = var4.toLowerCase(Locale.ROOT);
         int var6 = !var5.contains(var1) && (var5.length() <= 3 || !var1.contains(var5)) ? StringUtils.getLevenshteinDistance(var5, var1, 2) : 0;
         if (var6 >= 0) {
            var2.put(var4, var6);
         }
      }

      return var2.entrySet().stream().sorted(Entry.<String, Integer>comparingByValue().thenComparing(Entry.comparingByKey())).limit(5L).map(Entry::getKey).toList();
   }

   public static GameProfile known(CommandSourceStack var0, String var1) {
      GameProfile var2 = seen(var0.getServer(), var1);
      if (var2 != null) {
         return var2;
      } else {
         List var3 = similar(var1);
         var0.sendFailure(
            Component.literal(
               "Игрок «" + var1 + "» ни разу не заходил на сервер. " + (var3.isEmpty() ? "Проверьте ник." : "Похожие ники: " + String.join(", ", var3) + ".")
            )
         );
         return null;
      }
   }

   private static int doOff(CommandContext<CommandSourceStack> var0, boolean var1) {
      String var2 = StringArgumentType.getString(var0, "time_and_reason").trim();
      int var3 = var2.indexOf(32);
      String var4 = var3 < 0 ? "" : var2.substring(var3 + 1).trim();
      long var5 = parseDuration(var3 < 0 ? var2 : var2.substring(0, var3));
      if (var5 >= 0L && !var4.isEmpty()) {
         GameProfile var7 = known((CommandSourceStack)var0.getSource(), StringArgumentType.getString(var0, "player"));
         if (var7 != null && !self(var0, var7)) {
            if (var1) {
               ban(((CommandSourceStack)var0.getSource()).getServer(), var7, actor((CommandSourceStack)var0.getSource()), var5, var4);
            } else {
               mute(((CommandSourceStack)var0.getSource()).getServer(), var7, actor((CommandSourceStack)var0.getSource()), var5, var4);
            }

            ((CommandSourceStack)var0.getSource())
               .sendSuccess(
                  () -> Component.literal(
                     "§c§l[МОДЕРАЦИЯ] §r"
                        + (var1 ? "§fБан выдан: §e" : "§fМут выдан: §e")
                        + var7.getName()
                        + "§f "
                        + (var5 == 0L ? "навсегда" : "на " + duration(var5))
                        + " §7("
                        + var4
                        + ")"
                  ),
                  false
               );
            return 1;
         } else {
            return 0;
         }
      } else {
         return offUsage(var0, var1);
      }
   }

   private static int doMute(CommandContext<CommandSourceStack> var0, String var1) {
      GameProfile var2 = target(var0);
      if (var2 != null && !self(var0, var2)) {
         FLPVModeration.TermAndReason var3 = split(var1, config().defaultMuteMinutes * 60000L);
         mute(((CommandSourceStack)var0.getSource()).getServer(), var2, actor((CommandSourceStack)var0.getSource()), var3.ms(), var3.reason());
         ((CommandSourceStack)var0.getSource())
            .sendSuccess(
               () -> Component.literal(
                  "§c§l[МОДЕРАЦИЯ] §r§fМут выдан: §e" + var2.getName() + "§f " + (var3.ms() <= 0L ? "навсегда" : "на " + duration(var3.ms()))
               ),
               false
            );
         return 1;
      } else {
         return 0;
      }
   }

   private static int offUsage(CommandContext<CommandSourceStack> var0, boolean var1) {
      ((CommandSourceStack)var0.getSource())
         .sendFailure(
            Component.literal("Использование: " + (var1 ? "/banoff" : "/muteoff") + " <ник> <время> <причина>. Время: 30m, 2h, 3d, 1w или perm (навсегда).")
         );
      return 0;
   }

   private static MutableComponent click(String var0, Action var1, String var2, String var3) {
      return Component.literal(var0)
         .withStyle(
            var3x -> var3x.withClickEvent(new ClickEvent(var1, var2))
               .withHoverEvent(new HoverEvent(net.minecraft.network.chat.HoverEvent.Action.SHOW_TEXT, Component.literal(var3)))
         );
   }

   private static int listAll(CommandContext<CommandSourceStack> var0, List<GameProfile> var1, int var2) {
      if (var1.isEmpty()) {
         ((CommandSourceStack)var0.getSource()).sendSuccess(() -> Component.literal("§c§l[МОДЕРАЦИЯ] §r§aПредупреждений ни у кого нет."), false);
         return 0;
      } else {
         int var3 = (var1.size() + 10 - 1) / 10;
         int var4 = Math.max(1, Math.min(var3, var2));
         MutableComponent var5 = Component.literal(
            "§c§l[МОДЕРАЦИЯ] §r§fИгроки с предупреждениями: §e" + var1.size() + (var3 > 1 ? " §7(страница " + var4 + " из " + var3 + ")" : "")
         );

         for (GameProfile var7 : var1.subList((var4 - 1) * 10, Math.min(var1.size(), var4 * 10))) {
            List var8 = warns(var7.getId());
            if (!var8.isEmpty()) {
               FLPVModeration.Warn var9 = (FLPVModeration.Warn)var8.get(var8.size() - 1);
               var5.append(
                  click(
                     "\n§e"
                        + var7.getName()
                        + " §c"
                        + var8.size()
                        + "/"
                        + config().warnLimit
                        + " §f"
                        + var9.reason
                        + " §8("
                        + var9.by
                        + ", "
                        + moscow(var9.time)
                        + ")",
                     Action.RUN_COMMAND,
                     "/warn list " + var7.getName(),
                     "Показать все варны игрока"
                  )
               );
            }
         }

         if (var3 > 1) {
            var5.append("\n");
            if (var4 > 1) {
               var5.append(click("§e[Назад] ", Action.RUN_COMMAND, "/warn list " + (var4 - 1), "Страница " + (var4 - 1)));
            }

            if (var4 < var3) {
               var5.append(click("§e[Дальше]", Action.RUN_COMMAND, "/warn list " + (var4 + 1), "Страница " + (var4 + 1)));
            }
         }

         ((CommandSourceStack)var0.getSource()).sendSuccess(() -> var5, false);
         return var1.size();
      }
   }

   private static int listWarns(CommandContext<CommandSourceStack> var0) {
      String var1 = StringArgumentType.getString(var0, "player");
      if (var1.matches("\\d{1,2}")) {
         return listAll(var0, warned(""), Integer.parseInt(var1));
      } else {
         List var2 = warnedAs(((CommandSourceStack)var0.getSource()).getServer(), var1);
         if (var2.size() > 1) {
            return listAll(var0, var2, 1);
         } else {
            GameProfile var3 = var2.size() == 1 ? (GameProfile)var2.get(0) : target(var0);
            if (var3 == null) {
               return 0;
            } else {
               List var4 = warns(var3.getId());
               MutableComponent var5 = Component.literal(
                  "§c§l[МОДЕРАЦИЯ] §r§fПредупреждения §e" + var3.getName() + "§f: §c" + var4.size() + "/" + config().warnLimit
               );

               for (int var6 = 0; var6 < var4.size(); var6++) {
                  FLPVModeration.Warn var7 = (FLPVModeration.Warn)var4.get(var6);
                  var5.append("\n§7" + (var6 + 1) + ". §f" + var7.reason + " §8(" + var7.by + ", " + moscow(var7.time) + ") ");
                  var5.append(click("§c[снять]", Action.SUGGEST_COMMAND, "/unwarn " + var3.getName() + " " + (var6 + 1), "Снять этот варн"));
               }

               StringBuilder var9 = new StringBuilder();
               FLPVModeration.Punish var10 = activeBan(var3.getId());
               if (var10 != null) {
                  var9.append("\n§cЗабанен ").append(var10.forever() ? "навсегда" : "до " + moscow(var10.until)).append(": §f").append(var10.reason);
               }

               FLPVModeration.Punish var8 = activeMute(var3.getId());
               if (var8 != null) {
                  var9.append("\n§cВ муте ").append(var8.forever() ? "навсегда" : "до " + moscow(var8.until)).append(": §f").append(var8.reason);
               }

               var5.append(var9.toString());
               ((CommandSourceStack)var0.getSource()).sendSuccess(() -> var5, false);
               return var4.size();
            }
         }
      }
   }

   private static int doUnwarn(CommandContext<CommandSourceStack> var0, int var1) {
      String var2 = StringArgumentType.getString(var0, "player");
      List<GameProfile> var3 = warnedAs(((CommandSourceStack)var0.getSource()).getServer(), var2);
      if (var3.size() > 1) {
         ((CommandSourceStack)var0.getSource())
            .sendFailure(
               Component.literal(
                  "Под «" + var2 + "» подходят: " + String.join(", ", var3.stream().limit(10L).map(GameProfile::getName).toList()) + ". Уточните ник."
               )
            );
         return 0;
      } else {
         GameProfile var4 = var3.size() == 1 ? (GameProfile)var3.get(0) : target(var0);
         if (var4 == null) {
            return 0;
         } else {
            String var5 = actor((CommandSourceStack)var0.getSource());
            if (var1 < 0) {
               int var6 = clearWarns(var4.getId());
               if (var6 > 0) {
                  FLPVActionLog.log(var5, var4.getName(), "Сняты все варны", "было " + var6);
                  toAdmins(
                     ((CommandSourceStack)var0.getSource()).getServer(),
                     "§c§l[МОДЕРАЦИЯ] §r§e" + var5 + "§f снял все варны с §e" + var4.getName() + "§f (было " + var6 + ")"
                  );
                  ServerPlayer var11 = ((CommandSourceStack)var0.getSource()).getServer().getPlayerList().getPlayer(var4.getId());
                  if (var11 != null) {
                     var11.sendSystemMessage(Component.literal("§c§l[МОДЕРАЦИЯ] §r§aС вас сняты все предупреждения."));
                  }

                  return var6;
               }
            }

            FLPVModeration.Warn var9 = var1 < 0 ? null : unwarn(var4.getId(), var1);
            if (var9 == null) {
               int var10 = warns(var4.getId()).size();
               FLPVModeration.Punish var12 = activeBan(var4.getId());
               ((CommandSourceStack)var0.getSource())
                  .sendFailure(
                     Component.literal(
                        var10 > 0
                           ? "У игрока " + var4.getName() + " варнов: " + var10 + ", номера " + var1 + " нет. Список: /warn list " + var4.getName()
                           : "У игрока "
                              + var4.getName()
                              + " нет предупреждений."
                              + (var12 == null ? "" : " Он забанен (" + var12.reason + "), снять бан: /unban " + var4.getName())
                     )
                  );
               return 0;
            } else {
               FLPVActionLog.log(var5, var4.getName(), "Снят варн", var9.reason);
               int var7 = warns(var4.getId()).size();
               toAdmins(
                  ((CommandSourceStack)var0.getSource()).getServer(),
                  "§c§l[МОДЕРАЦИЯ] §r§e"
                     + var5
                     + "§f снял варн с §e"
                     + var4.getName()
                     + "§f («"
                     + var9.reason
                     + "»), осталось §c"
                     + var7
                     + "/"
                     + config().warnLimit
               );
               ServerPlayer var8 = ((CommandSourceStack)var0.getSource()).getServer().getPlayerList().getPlayer(var4.getId());
               if (var8 != null) {
                  var8.sendSystemMessage(
                     Component.literal(
                        "§c§l[МОДЕРАЦИЯ] §r§aС вас снято предупреждение§f («" + var9.reason + "»). Осталось: §c" + var7 + "/" + config().warnLimit
                     )
                  );
               }

               return 1;
            }
         }
      }
   }

   static void removeRoot(CommandDispatcher<CommandSourceStack> var0, String var1) {
      try {
         for (String var5 : new String[]{"children", "literals", "arguments"}) {
            Field var6 = CommandNode.class.getDeclaredField(var5);
            var6.setAccessible(true);
            ((Map)var6.get(var0.getRoot())).remove(var1);
         }
      } catch (RuntimeException | ReflectiveOperationException var7) {
         FLPV.LOGGER.error("Could not remove the /{} command node", var1, var7);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void commands(RegisterCommandsEvent var0) {
      CommandDispatcher var1 = var0.getDispatcher();

      for (String var5 : new String[]{"warn", "warns", "unwarn", "ban", "unban", "mute", "unmute"}) {
         removeRoot(var1, var5);
      }

      var1.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("warn").requires(var0x -> var0x.hasPermission(2)))
               .then(
                  ((LiteralArgumentBuilder)Commands.literal("list").executes(var0x -> listAll(var0x, warned(""), 1)))
                     .then(Commands.argument("player", StringArgumentType.word()).suggests(WARNED).executes(FLPVModeration::listWarns))
               ))
            .then(
               Commands.argument("player", StringArgumentType.word())
                  .suggests(ONLINE)
                  .then(
                     Commands.argument("reason", StringArgumentType.greedyString())
                        .executes(
                           var0x -> {
                              GameProfile var1x = target(var0x);
                              if (var1x != null && !self(var0x, var1x)) {
                                 FLPVModeration.WarnResult var2 = warn(
                                    ((CommandSourceStack)var0x.getSource()).getServer(),
                                    var1x,
                                    actor((CommandSourceStack)var0x.getSource()),
                                    StringArgumentType.getString(var0x, "reason")
                                 );
                                 ((CommandSourceStack)var0x.getSource())
                                    .sendSuccess(
                                       () -> Component.literal(
                                          "§c§l[МОДЕРАЦИЯ] §r§fВарн выдан: §e"
                                             + var1x.getName()
                                             + " §c"
                                             + var2.count()
                                             + "/"
                                             + config().warnLimit
                                             + (var2.banned() ? " §4› бан на " + duration(warnBanMs()) : "")
                                       ),
                                       false
                                    );
                                 return var2.count();
                              } else {
                                 return 0;
                              }
                           }
                        )
                  )
            )
      );
      var1.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("warns").requires(var0x -> var0x.hasPermission(2)))
               .executes(var0x -> listAll(var0x, warned(""), 1)))
            .then(Commands.argument("player", StringArgumentType.word()).suggests(WARNED).executes(FLPVModeration::listWarns))
      );
      var1.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("unwarn").requires(var0x -> var0x.hasPermission(2)))
            .then(
               ((RequiredArgumentBuilder)((RequiredArgumentBuilder)Commands.argument("player", StringArgumentType.word())
                        .suggests(WARNED)
                        .executes(var0x -> doUnwarn(var0x, 0)))
                     .then(Commands.literal("all").executes(var0x -> doUnwarn(var0x, -1))))
                  .then(
                     Commands.argument("number", IntegerArgumentType.integer(1, 100))
                        .executes(var0x -> doUnwarn(var0x, IntegerArgumentType.getInteger(var0x, "number")))
                  )
            )
      );
      var1.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("ban").requires(var0x -> var0x.hasPermission(2)))
            .then(
               ((RequiredArgumentBuilder)Commands.argument("player", StringArgumentType.word()).suggests(ONLINE).executes(var0x -> doBan(var0x, "")))
                  .then(
                     Commands.argument("time_and_reason", StringArgumentType.greedyString())
                        .executes(var0x -> doBan(var0x, StringArgumentType.getString(var0x, "time_and_reason")))
                  )
            )
      );
      var1.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("tempban").requires(var0x -> var0x.hasPermission(2)))
            .then(
               ((RequiredArgumentBuilder)Commands.argument("player", StringArgumentType.word()).suggests(ONLINE).executes(var0x -> doTempBan(var0x, "")))
                  .then(
                     Commands.argument("time_and_reason", StringArgumentType.greedyString())
                        .executes(var0x -> doTempBan(var0x, StringArgumentType.getString(var0x, "time_and_reason")))
                  )
            )
      );

      for (boolean var9 : new boolean[]{true, false}) {
         var1.register(
            (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(var9 ? "banoff" : "muteoff")
                     .requires(var0x -> var0x.hasPermission(2)))
                  .executes(var1x -> offUsage(var1x, var9)))
               .then(
                  ((RequiredArgumentBuilder)Commands.argument("player", StringArgumentType.word()).suggests(OFFLINE).executes(var1x -> offUsage(var1x, var9)))
                     .then(Commands.argument("time_and_reason", StringArgumentType.greedyString()).executes(var1x -> doOff(var1x, var9)))
               )
         );
      }

      var1.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("unban").requires(var0x -> var0x.hasPermission(2)))
            .then(
               Commands.argument("player", StringArgumentType.word())
                  .suggests(BANNED)
                  .executes(
                     var0x -> {
                        GameProfile var1x = target(var0x);
                        if (var1x == null) {
                           return 0;
                        } else if (!unban(((CommandSourceStack)var0x.getSource()).getServer(), var1x, actor((CommandSourceStack)var0x.getSource()))) {
                           ((CommandSourceStack)var0x.getSource()).sendFailure(Component.literal("Игрок " + var1x.getName() + " не забанен."));
                           return 0;
                        } else {
                           ((CommandSourceStack)var0x.getSource())
                              .sendSuccess(() -> Component.literal("§c§l[МОДЕРАЦИЯ] §r§aИгрок §e" + var1x.getName() + "§a разбанен."), false);
                           return 1;
                        }
                     }
                  )
            )
      );
      var1.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("mute").requires(var0x -> var0x.hasPermission(2)))
            .then(
               ((RequiredArgumentBuilder)Commands.argument("player", StringArgumentType.word()).suggests(ONLINE).executes(var0x -> doMute(var0x, "")))
                  .then(
                     Commands.argument("time_and_reason", StringArgumentType.greedyString())
                        .executes(var0x -> doMute(var0x, StringArgumentType.getString(var0x, "time_and_reason")))
                  )
            )
      );
      var1.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("unmute").requires(var0x -> var0x.hasPermission(2)))
            .then(
               Commands.argument("player", StringArgumentType.word())
                  .suggests(MUTED)
                  .executes(
                     var0x -> {
                        GameProfile var1x = target(var0x);
                        if (var1x == null) {
                           return 0;
                        } else if (!unmute(((CommandSourceStack)var0x.getSource()).getServer(), var1x, actor((CommandSourceStack)var0x.getSource()))) {
                           ((CommandSourceStack)var0x.getSource()).sendFailure(Component.literal("Игрок " + var1x.getName() + " не в муте."));
                           return 0;
                        } else {
                           ((CommandSourceStack)var0x.getSource())
                              .sendSuccess(() -> Component.literal("§c§l[МОДЕРАЦИЯ] §r§aМут с §e" + var1x.getName() + "§a снят."), false);
                           return 1;
                        }
                     }
                  )
            )
      );
   }

   public static synchronized void reloadForTests() {
      config = null;
      store = null;
      MUTE_UNTIL.clear();
   }

   static MinecraftServer server() {
      return ServerLifecycleHooks.getCurrentServer();
   }

   public static final class Config {
      public int warnLimit = 5;
      public int warnBanHours = 12;
      public int defaultMuteMinutes = 60;
      public String rulesUrl = "https://frontpole.ru/rules";
   }

   public static final class Punish {
      public String name;
      public String by;
      public String reason;
      public long since;
      public long until;

      public boolean forever() {
         return this.until <= 0L;
      }

      public boolean active(long var1) {
         return this.until <= 0L || this.until > var1;
      }
   }

   public static final class Store {
      public Map<String, List<FLPVModeration.Warn>> warns = new HashMap<>();
      public Map<String, FLPVModeration.Punish> bans = new HashMap<>();
      public Map<String, FLPVModeration.Punish> mutes = new HashMap<>();
      public Map<String, String> names = new HashMap<>();
      public Map<String, String> byName = new HashMap<>();
   }

   record TermAndReason(long ms, String reason) {
   }

   public static final class Warn {
      public String by;
      public String reason;
      public long time;
   }

   public record WarnResult(int count, boolean banned) {
   }
}
