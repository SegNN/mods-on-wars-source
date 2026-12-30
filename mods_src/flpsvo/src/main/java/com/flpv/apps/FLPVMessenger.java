package com.flpv.apps;

import com.flpv.FLPV;
import com.flpv.data.FLPVRanks;
import com.flpv.data.FLPVTeam;
import com.flpv.faction.FLPVFactionApp;
import com.flpv.org.FLPVOrgs;
import com.flpv.server.FLPVLevels;
import com.flpv.server.FLPVPoi;
import com.flpv.server.FLPVTeams;
import com.flpv.server.FLPVUnits;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.server.moderation.FLPVModeration;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.server.ServerLifecycleHooks;

public final class FLPVMessenger {
   public static final String APP = "msg";
   static final int OP_OPEN = 1;
   static final int OP_CLOSE = 2;
   static final int OP_OPEN_CHAT = 3;
   static final int OP_SEND = 4;
   static final int OP_EDIT = 5;
   static final int OP_DELETE = 6;
   static final int OP_READ = 7;
   static final int OP_SEARCH = 8;
   static final int OP_START_PRIVATE = 9;
   static final int OP_CREATE_GROUP = 10;
   static final int OP_JOIN = 11;
   static final int OP_LEAVE = 12;
   static final int OP_GROUP_INFO = 13;
   static final int OP_RESET_LINK = 14;
   static final int OP_KICK = 15;
   static final int OP_GROUP_TITLE = 16;
   static final int OP_GROUP_AVATAR = 17;
   static final int OP_SET_NICK = 18;
   static final int OP_SET_AVATAR = 19;
   static final int OP_BLOCK = 20;
   static final int OP_DELETE_CHAT = 21;
   static final int OP_AVATAR_REQ = 22;
   static final int OP_REFRESH = 24;
   static final int OP_BADGE = 25;
   static final int OP_PROMOTE = 26;
   static final int OP_GROUPS_LIST = 27;
   static final int OP_MEMBERS = 28;
   static final int OP_MUTE = 29;
   public static final int S_SNAPSHOT = 1;
   public static final int S_HISTORY = 2;
   public static final int S_NEW = 3;
   public static final int S_EDIT = 4;
   public static final int S_DELETE = 5;
   public static final int S_READ = 6;
   public static final int S_PRESENCE = 7;
   public static final int S_CHAT = 8;
   public static final int S_CHAT_REMOVE = 9;
   public static final int S_SEARCH = 10;
   public static final int S_AVATAR = 11;
   public static final int S_TOAST = 12;
   public static final int S_GROUP_INFO = 13;
   public static final int S_BADGE = 14;
   public static final int S_BLOCKS = 15;
   public static final int S_GROUPS = 16;
   public static final int S_MEMBERS = 17;
   public static final int S_MUTED = 18;
   public static final int T_PRIVATE = 1;
   public static final int T_GROUP = 2;
   public static final int T_FACTION = 3;
   public static final int T_UNIT = 4;
   public static final int MAX_TEXT = 500;
   public static final int MAX_NICK = 20;
   public static final int MAX_GROUP_TITLE = 32;
   public static final int GROUP_CAP = 60;
   public static final int KEEP_MESSAGES = 300;
   public static final int PAGE = 60;
   private static final int MAX_AVATAR_INPUT = 26000;
   private static final int MAX_AVATAR_DIM = 512;
   private static final int AVATAR_SIZE = 96;
   private static final int GROUPS_PER_OWNER = 5;
   private static final SecureRandom RANDOM = new SecureRandom();
   private static boolean loaded;
   private static boolean dirty;
   private static long nextChat = 1000L;
   private static long nextMsg = 1L;
   private static final Map<String, FLPVMessenger.User> USERS = new HashMap<>();
   private static final Map<Integer, FLPVMessenger.User> BY_ID = new HashMap<>();
   private static final Map<Long, FLPVMessenger.Chat> CHATS = new LinkedHashMap<>();
   private static final Map<String, Long> PRIVATE = new HashMap<>();
   private static final Map<String, Long> INVITES = new HashMap<>();
   private static final Map<Long, List<FLPVMessenger.Msg>> MSGS = new HashMap<>();
   private static final Set<UUID> IN_APP = new HashSet<>();
   private static final Map<UUID, long[]> SEND_RATE = new HashMap<>();
   public static final long FACTION_COOLDOWN_MS = 4000L;
   public static final long UNIT_COOLDOWN_MS = 2000L;
   private static final Map<String, Long> CHAT_COOLDOWN = new HashMap<>();
   public static boolean testNoCooldown;
   private static final Map<String, byte[]> AVATARS = new HashMap<>();
   static final int ROLE_MEMBER = 0;
   static final int ROLE_ADMIN = 1;
   static final int ROLE_OWNER = 2;
   private static final Map<UUID, Long> LAST_PRESENCE = new HashMap<>();
   private static final Map<UUID, Long> LAST_AVATAR = new HashMap<>();

   public static void testAgeCooldowns(long var0) {
      CHAT_COOLDOWN.replaceAll((var2, var3) -> var3 - var0);
   }

   private FLPVMessenger() {
   }

   private static Path file() {
      return FLPVJson.dir().resolve("messenger.json");
   }

   private static Path avatarDir() {
      return FLPVJson.dir().resolve("messenger_avatars");
   }

   private static void ensureLoaded() {
      if (!loaded) {
         loaded = true;
         FLPVMessenger.FileState var0 = FLPVJson.read(file(), FLPVMessenger.FileState.class);
         if (var0 != null) {
            nextChat = Math.max(1000L, var0.nextChat);
            nextMsg = Math.max(1L, var0.nextMsg);

            for (FLPVMessenger.User var2 : var0.users) {
               if (var2 != null && var2.uuid != null) {
                  if (var2.blocked == null) {
                     var2.blocked = new ArrayList<>();
                  }

                  if (var2.muted == null) {
                     var2.muted = new ArrayList<>();
                  }

                  if (var2.read == null) {
                     var2.read = new HashMap<>();
                  }

                  if (var2.nick == null) {
                     var2.nick = "";
                  }

                  USERS.put(var2.uuid, var2);
                  BY_ID.put(var2.id, var2);
               }
            }

            for (FLPVMessenger.Chat var7 : var0.chats) {
               if (var7 != null) {
                  if (var7.members == null) {
                     var7.members = new ArrayList<>();
                  }

                  if (var7.admins == null) {
                     var7.admins = new ArrayList<>();
                  }

                  CHATS.put(var7.id, var7);
                  if (var7.type == 1 && var7.members.size() == 2) {
                     PRIVATE.put(pairKey(var7.members.get(0), var7.members.get(1)), var7.id);
                  }

                  if (var7.type == 2 && var7.invite != null && !var7.invite.isEmpty()) {
                     INVITES.put(var7.invite, var7.id);
                  }
               }
            }

            if (var0.msgs != null) {
               for (Entry var8 : var0.msgs.entrySet()) {
                  try {
                     MSGS.put(Long.parseLong((String)var8.getKey()), new ArrayList<>((Collection<? extends FLPVMessenger.Msg>)var8.getValue()));
                  } catch (NumberFormatException var4) {
                  }
               }
            }
         }
      }
   }

   public static void flush() {
      if (loaded && dirty) {
         FLPVMessenger.FileState var0 = new FLPVMessenger.FileState();
         var0.nextChat = nextChat;
         var0.nextMsg = nextMsg;
         var0.users = new ArrayList<>(USERS.values());
         var0.chats = new ArrayList<>(CHATS.values());

         for (Entry var2 : MSGS.entrySet()) {
            var0.msgs.put(Long.toString((Long)var2.getKey()), (List<FLPVMessenger.Msg>)var2.getValue());
         }

         FLPVJson.write(file(), var0, false);
         dirty = false;
      }
   }

   public static void resetForTests() {
      loaded = true;
      dirty = false;
      nextChat = 1000L;
      nextMsg = 1L;
      USERS.clear();
      BY_ID.clear();
      CHATS.clear();
      PRIVATE.clear();
      INVITES.clear();
      MSGS.clear();
      IN_APP.clear();
      SEND_RATE.clear();
      CHAT_COOLDOWN.clear();
      LAST_PRESENCE.clear();
      LAST_AVATAR.clear();
      AVATARS.clear();
   }

   public static void testClearAvatarCooldown() {
      LAST_AVATAR.clear();
   }

   static String pairKey(String var0, String var1) {
      return var0.compareTo(var1) < 0 ? var0 + "|" + var1 : var1 + "|" + var0;
   }

   private static MinecraftServer server() {
      return ServerLifecycleHooks.getCurrentServer();
   }

   private static FLPVMessenger.User user(ServerPlayer var0) {
      return user(var0.getUUID(), var0.getGameProfile().getName());
   }

   private static FLPVMessenger.User user(UUID var0, String var1) {
      ensureLoaded();
      String var2 = var0.toString();
      FLPVMessenger.User var3 = USERS.get(var2);
      int var4 = FLPVPlayerIds.idOf(var0, var1);
      if (var3 == null) {
         var3 = new FLPVMessenger.User();
         var3.uuid = var2;
         var3.id = var4;
         USERS.put(var2, var3);
         BY_ID.put(var4, var3);
         dirty = true;
      }

      return var3;
   }

   private static FLPVMessenger.User userById(int var0) {
      ensureLoaded();
      FLPVMessenger.User var1 = BY_ID.get(var0);
      if (var1 != null) {
         return var1;
      } else {
         UUID var2 = FLPVPlayerIds.uuidOf(var0);
         return var2 == null ? null : user(var2, FLPVPlayerIds.nameOf(var2));
      }
   }

   private static ServerPlayer online(String var0) {
      MinecraftServer var1 = server();
      if (var1 == null) {
         return null;
      } else {
         try {
            return var1.getPlayerList().getPlayer(UUID.fromString(var0));
         } catch (IllegalArgumentException var3) {
            return null;
         }
      }
   }

   static String mcName(FLPVMessenger.User var0) {
      String var1 = FLPVPlayerIds.nameOf(UUID.fromString(var0.uuid));
      return var1 == null ? "?" : var1;
   }

   static String display(FLPVMessenger.User var0) {
      return var0.nick != null && !var0.nick.isEmpty() ? var0.nick : mcName(var0);
   }

   private static boolean isOnline(FLPVMessenger.User var0) {
      return IN_APP.contains(UUID.fromString(var0.uuid));
   }

   static String clean(String var0, int var1, boolean var2) {
      if (var0 == null) {
         return "";
      } else {
         StringBuilder var3 = new StringBuilder();

         for (int var4 = 0; var4 < var0.length() && var3.length() < var1; var4++) {
            char var5 = var0.charAt(var4);
            if (var5 != 167 && var5 != '\r') {
               if (var5 == '\n') {
                  if (var2 && var3.length() > 0 && var3.charAt(var3.length() - 1) != '\n') {
                     var3.append('\n');
                  } else if (!var2) {
                     var3.append(' ');
                  }
               } else if (var5 >= ' ' && var5 != 127 && !Character.isISOControl(var5) && !Character.isSurrogate(var5)) {
                  var3.append(var5);
               }
            }
         }

         return var3.toString().strip();
      }
   }

   static long factionChatId(FLPVTeam var0) {
      return var0 == FLPVTeam.RED ? -1L : (var0 == FLPVTeam.BLUE ? -2L : 0L);
   }

   static long unitChatId(FLPVTeam var0, FLPVRanks.Subdivision var1) {
      return var0.isPlayable() && var1 != null && var1 != FLPVRanks.Subdivision.NONE ? -(10 + (var0 == FLPVTeam.RED ? 0 : 10) + var1.getId()) : 0L;
   }

   static long pmcChatId(FLPVOrgs.Org var0) {
      if (var0 != null && var0.isPmc() && var0.id != null && var0.id.length() >= 2 && var0.id.charAt(0) == 'o') {
         try {
            long var1 = Long.parseLong(var0.id.substring(1));
            return var1 >= 0L && var1 <= 900000L ? -(1000L + var1) : 0L;
         } catch (NumberFormatException var3) {
            return 0L;
         }
      } else {
         return 0L;
      }
   }

   static FLPVOrgs.Org virtualOrg(long var0) {
      if (var0 <= -1000L && var0 >= -1000000L) {
         FLPVOrgs.Org var2 = FLPVOrgs.byId("o" + (-var0 - 1000L));
         return var2 != null && var2.isPmc() ? var2 : null;
      } else {
         return null;
      }
   }

   private static boolean inPmc(ServerPlayer var0, FLPVOrgs.Org var1) {
      FLPVOrgs.Org var2 = FLPVPoi.pmcOf(var0);
      return var2 != null && var1 != null && var2.id.equals(var1.id);
   }

   private static boolean validUnitId(long var0) {
      long var2 = var0 <= -11L && var0 >= -16L ? -var0 - 10L : (var0 <= -21L && var0 >= -26L ? -var0 - 20L : 0L);
      return var2 >= 1L && var2 <= 6L;
   }

   static FLPVTeam virtualTeam(long var0) {
      if (var0 == -1L) {
         return FLPVTeam.RED;
      } else if (var0 == -2L) {
         return FLPVTeam.BLUE;
      } else if (validUnitId(var0)) {
         return var0 >= -16L ? FLPVTeam.RED : FLPVTeam.BLUE;
      } else {
         return FLPVTeam.NONE;
      }
   }

   static FLPVRanks.Subdivision virtualUnit(long var0) {
      return !validUnitId(var0) ? FLPVRanks.Subdivision.NONE : FLPVRanks.Subdivision.byId((int)(var0 >= -16L ? -var0 - 10L : -var0 - 20L));
   }

   static int virtualType(long var0) {
      return var0 != -1L && var0 != -2L ? (validUnitId(var0) ? 4 : (virtualOrg(var0) != null ? 3 : 0)) : 3;
   }

   private static boolean isMember(ServerPlayer var0, long var1) {
      int var3 = virtualType(var1);
      FLPVOrgs.Org var4 = virtualOrg(var1);
      if (var4 != null) {
         return inPmc(var0, var4);
      } else if (var3 == 3) {
         return FLPVTeams.teamOf(var0) == virtualTeam(var1) && FLPVPoi.pmcOf(var0) == null;
      } else if (var3 == 4) {
         return FLPVTeams.teamOf(var0) == virtualTeam(var1)
            && FLPVUnits.getUnit(var0.getUUID()) == virtualUnit(var1)
            && virtualUnit(var1) != FLPVRanks.Subdivision.NONE;
      } else {
         FLPVMessenger.Chat var5 = CHATS.get(var1);
         return var5 != null && var5.members.contains(var0.getUUID().toString());
      }
   }

   private static boolean isMemberUuid(String var0, FLPVMessenger.Chat var1) {
      return var1.members.contains(var0);
   }

   private static List<ServerPlayer> onlineMembers(long var0) {
      ArrayList var2 = new ArrayList();
      MinecraftServer var3 = server();
      if (var3 == null) {
         return var2;
      } else {
         for (ServerPlayer var5 : var3.getPlayerList().getPlayers()) {
            if (isMember(var5, var0)) {
               var2.add(var5);
            }
         }

         return var2;
      }
   }

   static boolean isMod(ServerPlayer var0) {
      return var0.hasPermissions(2);
   }

   static int roleOf(FLPVMessenger.Chat var0, String var1) {
      if (var1.equals(var0.owner)) {
         return 2;
      } else {
         return var0.admins.contains(var1) ? 1 : 0;
      }
   }

   static boolean canManage(ServerPlayer var0, FLPVMessenger.User var1, FLPVMessenger.Chat var2) {
      return isMod(var0) || var2.members.contains(var1.uuid) && roleOf(var2, var1.uuid) >= 1;
   }

   private static void writePerson(FriendlyByteBuf var0, FLPVMessenger.User var1) {
      var0.writeInt(var1.id);
      var0.writeUtf(display(var1), 40);
      var0.writeInt(var1.avatarVer);
      var0.writeBoolean(isOnline(var1));
   }

   private static List<FLPVMessenger.Msg> msgs(long var0) {
      List var2 = MSGS.get(var0);
      return (List<FLPVMessenger.Msg>)(var2 == null ? new ArrayList<>() : var2);
   }

   private static long readUpTo(FLPVMessenger.User var0, long var1) {
      return var0.read.getOrDefault(Long.toString(var1), 0L);
   }

   private static long othersReadUpTo(FLPVMessenger.Chat var0, FLPVMessenger.User var1) {
      if (var0 == null) {
         return 0L;
      } else {
         long var2 = 0L;

         for (String var5 : var0.members) {
            if (!var5.equals(var1.uuid)) {
               FLPVMessenger.User var6 = USERS.get(var5);
               if (var6 != null) {
                  var2 = Math.max(var2, readUpTo(var6, var0.id));
               }
            }
         }

         return var2;
      }
   }

   private static int unread(FLPVMessenger.User var0, long var1) {
      long var3 = readUpTo(var0, var1);
      int var5 = 0;

      for (FLPVMessenger.Msg var7 : msgs(var1)) {
         if (var7.id > var3 && !var0.uuid.equals(var7.from)) {
            var5++;
         }
      }

      return var5;
   }

   private static int totalUnread(ServerPlayer var0) {
      FLPVMessenger.User var1 = user(var0);
      int var2 = 0;

      for (long var4 : visibleChatIds(var0, var1)) {
         if (!var1.muted.contains(var4)) {
            var2 += unread(var1, var4);
         }
      }

      return var2;
   }

   private static List<Long> visibleChatIds(ServerPlayer var0, FLPVMessenger.User var1) {
      ArrayList var2 = new ArrayList();
      FLPVTeam var3 = FLPVTeams.teamOf(var0);
      if (var3.isPlayable()) {
         FLPVOrgs.Org var4 = FLPVPoi.pmcOf(var0);
         if (var4 != null) {
            long var5 = pmcChatId(var4);
            if (var5 != 0L) {
               var2.add(var5);
            }
         } else {
            var2.add(factionChatId(var3));
         }

         long var8 = unitChatId(var3, FLPVUnits.getUnit(var0.getUUID()));
         if (var8 != 0L) {
            var2.add(var8);
         }
      }

      ArrayList<FLPVMessenger.Chat> var7 = new ArrayList<>();

      for (FLPVMessenger.Chat var6 : CHATS.values()) {
         if (var6.members.contains(var1.uuid) && (var6.type != 1 || !msgs(var6.id).isEmpty() || var1.uuid.equals(var6.starter))) {
            var7.add(var6);
         }
      }

      var7.sort((var0x, var1x) -> Long.compare(lastTs(var1x), lastTs(var0x)));

      for (FLPVMessenger.Chat var11 : var7) {
         var2.add(var11.id);
      }

      return var2;
   }

   private static long lastTs(FLPVMessenger.Chat var0) {
      List var1 = msgs(var0.id);
      return var1.isEmpty() ? var0.created : ((FLPVMessenger.Msg)var1.get(var1.size() - 1)).ts;
   }

   private static String preview(FLPVMessenger.Msg var0) {
      String var1 = var0.text.replace('\n', ' ');
      return var1.length() > 60 ? var1.substring(0, 60) : var1;
   }

   private static void writeEntry(FriendlyByteBuf var0, ServerPlayer var1, FLPVMessenger.User var2, long var3) {
      int var5 = virtualType(var3);
      FLPVMessenger.Chat var6 = CHATS.get(var3);
      int var7 = var5 != 0 ? var5 : var6.type;
      String var9 = "";
      byte var10 = 1;
      int var11 = 0;
      int var12 = 0;
      int var13 = 0;
      boolean var14 = false;
      int var15 = 0;
      FLPVOrgs.Org var16 = virtualOrg(var3);
      String var8;
      if (var16 != null) {
         var8 = "ЧВК";
         var9 = "общий чат: " + var16.name;
      } else if (var5 == 3) {
         var8 = "ФРАКЦИЯ";
         var9 = "общий чат: " + virtualTeam(var3).label();
      } else if (var5 == 4) {
         var8 = virtualUnit(var3).getFullName();
         var9 = "чат подразделения";
      } else if (var6.type == 1) {
         String var17 = var6.members.get(0).equals(var2.uuid) ? var6.members.get(1) : var6.members.get(0);
         FLPVMessenger.User var18 = USERS.get(var17);
         if (var18 == null) {
            var18 = user(UUID.fromString(var17), null);
         }

         var8 = display(var18);
         var10 = 0;
         var11 = var18.id;
         var12 = var18.avatarVer;
         var13 = var18.id;
         var14 = isOnline(var18);
         var9 = "ID " + var18.id;
      } else {
         var8 = var6.title;
         var11 = (int)var6.id;
         var12 = var6.avatarVer;
         var15 = var6.members.size();
         var9 = var15 + " участн.";
      }

      List var22 = msgs(var3);
      FLPVMessenger.Msg var23 = var22.isEmpty() ? null : (FLPVMessenger.Msg)var22.get(var22.size() - 1);
      boolean var19 = var23 != null && var2.uuid.equals(var23.from);
      boolean var20 = var23 != null && var19 && var6 != null && othersReadUpTo(var6, var2) >= var23.id;
      var0.writeLong(var3);
      var0.writeByte(var7);
      var0.writeUtf(var8, 60);
      var0.writeUtf(var9, 60);
      var0.writeByte(var10);
      var0.writeInt(var11);
      var0.writeInt(var12);
      var0.writeInt(var13);
      var0.writeBoolean(var14);
      var0.writeInt(var15);
      var0.writeBoolean(var5 != 0);
      var0.writeUtf(var23 == null ? "" : (var23.from.isEmpty() ? "" : (var19 ? "Вы: " : "")) + preview(var23), 80);
      var0.writeLong(var23 == null ? 0L : var23.ts);
      var0.writeBoolean(var19);
      var0.writeBoolean(var20);
      var0.writeVarInt(unread(var2, var3));
   }

   private static void writeBlocks(FriendlyByteBuf var0, FLPVMessenger.User var1) {
      var0.writeVarInt(var1.blocked.size());

      for (String var3 : var1.blocked) {
         FLPVMessenger.User var4 = USERS.get(var3);
         var0.writeInt(var4 == null ? 0 : var4.id);
         var0.writeUtf(var4 == null ? "?" : display(var4), 40);
      }
   }

   private static void toast(ServerPlayer var0, String var1) {
      FLPVApps.send(var0, "msg", 12, var1x -> var1x.writeUtf(var1, 160));
   }

   static void sendSnapshot(ServerPlayer var0) {
      FLPVMessenger.User var1 = user(var0);
      List<Long> var2 = visibleChatIds(var0, var1);
      FLPVApps.send(var0, "msg", 1, var3 -> {
         var3.writeInt(var1.id);
         var3.writeUtf(mcName(var1), 40);
         var3.writeUtf(var1.nick, 40);
         var3.writeInt(var1.avatarVer);
         var3.writeVarInt(var2.size());

         for (long var5 : var2) {
            writeEntry(var3, var0, var1, var5);
         }

         writeBlocks(var3, var1);
         var3.writeBoolean(isMod(var0));
         var3.writeBoolean(FLPVFactionApp.isLeader(var0));
         var3.writeBoolean(FLPVFactionApp.commands(var0, FLPVUnits.getUnit(var0.getUUID())));
      });
      sendMuted(var0, var1);
   }

   private static void sendMuted(ServerPlayer var0, FLPVMessenger.User var1) {
      ArrayList<Long> var2 = new ArrayList<>(var1.muted);
      FLPVApps.send(var0, "msg", 18, var1x -> {
         var1x.writeVarInt(var2.size());

         for (long var3 : var2) {
            var1x.writeLong(var3);
         }
      });
   }

   private static void mute(ServerPlayer var0, FLPVMessenger.User var1, long var2, boolean var4) {
      if (!isMember(var0, var2)) {
         toast(var0, "Чат недоступен");
      } else {
         Long var5 = var2;
         if (var4) {
            if (!var1.muted.contains(var5)) {
               var1.muted.add(var5);
            }

            if (var1.muted.size() > 200) {
               var1.muted.remove(0);
            }
         } else {
            var1.muted.remove(var5);
         }

         dirty = true;
         sendMuted(var0, var1);
         sendBadge(var0);
         toast(var0, var4 ? "Чат заглушён" : "Звук чата включён");
      }
   }

   private static void sendEntry(ServerPlayer var0, long var1) {
      FLPVMessenger.User var3 = user(var0);
      FLPVApps.send(var0, "msg", 8, var4 -> writeEntry(var4, var0, var3, var1));
   }

   private static void sendBadge(ServerPlayer var0) {
      int var1 = totalUnread(var0);
      FLPVApps.send(var0, "msg", 14, var1x -> var1x.writeVarInt(var1));
   }

   private static void sendHistory(ServerPlayer var0, long var1, long var3) {
      FLPVMessenger.User var5 = user(var0);
      List var6 = msgs(var1);
      int var7 = var6.size();
      if (var3 > 0L) {
         var7 = 0;

         while (var7 < var6.size() && ((FLPVMessenger.Msg)var6.get(var7)).id < var3) {
            var7++;
         }
      }

      int var8 = Math.max(0, var7 - 60);
      ArrayList<FLPVMessenger.Msg> var9 = new ArrayList<>(var6.subList(var8, var7));
      LinkedHashMap<Integer, FLPVMessenger.User> var10 = new LinkedHashMap<>();

      for (FLPVMessenger.Msg var12 : var9) {
         if (!var12.from.isEmpty()) {
            FLPVMessenger.User var13 = USERS.get(var12.from);
            if (var13 != null) {
               var10.putIfAbsent(var13.id, var13);
            }
         }
      }

      FLPVMessenger.Chat var15 = CHATS.get(var1);
      long var16 = othersReadUpTo(var15, var5);
      boolean var14 = var8 > 0;
      FLPVApps.send(var0, "msg", 2, var11 -> {
         writeEntry(var11, var0, var5, var1);
         var11.writeBoolean(var3 > 0L);
         var11.writeBoolean(var14);
         var11.writeLong(var16);
         var11.writeVarInt(var10.size());

         for (FLPVMessenger.User var13x : var10.values()) {
            writePerson(var11, var13x);
         }

         var11.writeVarInt(var9.size());

         for (FLPVMessenger.Msg var15x : var9) {
            writeMsg(var11, var15x);
         }

         writeRoleTags(var11, var1, var10.values());
      });
   }

   private static void writeRoleTags(FriendlyByteBuf var0, long var1, Collection<FLPVMessenger.User> var3) {
      if (virtualType(var1) != 0) {
         var0.writeVarInt(var3.size());

         for (FLPVMessenger.User var5 : var3) {
            var0.writeInt(var5.id);
            var0.writeUtf(roleTag(var5.uuid), 40);
         }
      }
   }

   public static String roleTag(String var0) {
      try {
         UUID var1 = UUID.fromString(var0);
         FLPVRanks.Subdivision var2 = FLPVUnits.getUnit(var1);
         if (var2 != null && var2 != FLPVRanks.Subdivision.NONE && FLPVUnits.commanderUnit(var1) == var2) {
            return "кмд." + var2.getTag().toLowerCase(Locale.ROOT);
         } else if (FLPVOrgs.noRank(var1)) {
            return FLPVOrgs.pmcRankName(var1);
         } else {
            FLPVRanks.Rank var3 = FLPVLevels.getRank(var1);
            return var3 == null ? "" : var3.getDisplayName();
         }
      } catch (RuntimeException var4) {
         return "";
      }
   }

   private static void writeMsg(FriendlyByteBuf var0, FLPVMessenger.Msg var1) {
      FLPVMessenger.User var2 = var1.from.isEmpty() ? null : USERS.get(var1.from);
      var0.writeLong(var1.id);
      var0.writeInt(var2 == null ? 0 : var2.id);
      var0.writeUtf(var1.text, 540);
      var0.writeLong(var1.ts);
      var0.writeLong(var1.edited);
      var0.writeBoolean(var1.important);
   }

   private static void sendGroupInfo(ServerPlayer var0, FLPVMessenger.Chat var1) {
      FLPVMessenger.User var2 = user(var0);
      boolean var3 = isMod(var0);
      int var4 = var1.members.contains(var2.uuid) ? roleOf(var1, var2.uuid) : 0;
      boolean var5 = canManage(var0, var2, var1);
      FLPVApps.send(var0, "msg", 13, var4x -> {
         var4x.writeLong(var1.id);
         var4x.writeUtf(var1.title, 60);
         var4x.writeInt(var1.avatarVer);
         var4x.writeByte(var4);
         var4x.writeBoolean(var3);
         var4x.writeUtf(var5 ? "flpv://join/" + var1.invite : "", 80);
         var4x.writeVarInt(var1.members.size());

         for (String var6 : var1.members) {
            FLPVMessenger.User var7 = USERS.get(var6);
            writePerson(var4x, var7 == null ? user(UUID.fromString(var6), null) : var7);
            var4x.writeByte(roleOf(var1, var6));
         }
      });
   }

   private static void sendVirtualMembers(ServerPlayer var0, long var1) {
      if (virtualType(var1) != 0 && isMember(var0, var1)) {
         List var3 = onlineMembers(var1);
         FLPVOrgs.Org var4 = virtualOrg(var1);
         String var5 = var4 != null
            ? "ЧВК: " + var4.name
            : (virtualType(var1) == 3 ? "ФРАКЦИЯ: " + virtualTeam(var1).label() : virtualUnit(var1).getFullName());
         ArrayList<FLPVMessenger.User> var6 = new ArrayList<>();

         for (ServerPlayer var8 : (List<ServerPlayer>)var3) {
            if (var6.size() >= 120) {
               break;
            }

            var6.add(user(var8));
         }

         FLPVApps.send(var0, "msg", 17, var5x -> {
            var5x.writeLong(var1);
            var5x.writeUtf(var5, 60);
            var5x.writeInt(var3.size());
            var5x.writeVarInt(var6.size());

            for (FLPVMessenger.User var7 : var6) {
               writePerson(var5x, var7);
            }
         });
      }
   }

   private static void sendGroups(ServerPlayer var0) {
      if (isMod(var0)) {
         ArrayList<FLPVMessenger.Chat> var1 = new ArrayList<>();

         for (FLPVMessenger.Chat var3 : CHATS.values()) {
            if (var3.type == 2) {
               var1.add(var3);
            }
         }

         var1.sort((var0x, var1x) -> Long.compare(lastTs(var1x), lastTs(var0x)));
         int var4 = Math.min(var1.size(), 200);
         FLPVApps.send(var0, "msg", 16, var2 -> {
            var2.writeVarInt(var4);

            for (int var3x = 0; var3x < var4; var3x++) {
               FLPVMessenger.Chat var4x = (FLPVMessenger.Chat)var1.get(var3x);
               FLPVMessenger.User var5 = USERS.get(var4x.owner);
               var2.writeLong(var4x.id);
               var2.writeUtf(var4x.title, 60);
               var2.writeInt(var4x.avatarVer);
               var2.writeUtf(var5 == null ? "?" : display(var5), 40);
               var2.writeInt(var4x.members.size());
            }
         });
      }
   }

   private static void broadcastPresence(FLPVMessenger.User var0, boolean var1) {
      MinecraftServer var2 = server();
      if (var2 != null) {
         for (UUID var4 : new ArrayList<>(IN_APP)) {
            if (!var4.toString().equals(var0.uuid)) {
               ServerPlayer var5 = var2.getPlayerList().getPlayer(var4);
               if (var5 != null) {
                  FLPVApps.send(var5, "msg", 7, var2x -> {
                     var2x.writeInt(var0.id);
                     var2x.writeBoolean(var1);
                  });
               }
            }
         }
      }
   }

   public static void onLogout(ServerPlayer var0) {
      if (loaded) {
         FLPVMessenger.User var1 = user(var0);
         var1.lastSeen = System.currentTimeMillis();
         if (IN_APP.remove(var0.getUUID())) {
            broadcastPresence(var1, false);
         }

         SEND_RATE.remove(var0.getUUID());
         LAST_PRESENCE.remove(var0.getUUID());
         LAST_AVATAR.remove(var0.getUUID());
         dirty = true;
      }
   }

   static void handle(ServerPlayer var0, int var1, FriendlyByteBuf var2) throws Exception {
      ensureLoaded();
      FLPVMessenger.User var3 = user(var0);
      switch (var1) {
         case 1:
            if (IN_APP.add(var0.getUUID()) && presenceOk(var0)) {
               broadcastPresence(var3, true);
            }

            sendSnapshot(var0);
            break;
         case 2:
            if (IN_APP.remove(var0.getUUID())) {
               var3.lastSeen = System.currentTimeMillis();
               if (presenceOk(var0)) {
                  broadcastPresence(var3, false);
               }
            }
            break;
         case 3:
            long var9 = var2.readLong();
            long var10 = var2.readLong();
            if (!isMember(var0, var9)) {
               toast(var0, "Чат недоступен");
               return;
            }

            sendHistory(var0, var9, var10);
            break;
         case 4:
            long var8 = var2.readLong();
            String var6 = var2.readUtf(1500);
            boolean var7 = var2.isReadable() && var2.readBoolean();
            send(var0, var3, var8, var6, var7);
            break;
         case 5:
            edit(var0, var3, var2.readLong(), var2.readLong(), var2.readUtf(1500));
            break;
         case 6:
            deleteMessage(var0, var3, var2.readLong(), var2.readLong());
            break;
         case 7:
            markRead(var0, var3, var2.readLong(), var2.readLong());
            break;
         case 8:
            search(var0, var2.readInt());
            break;
         case 9:
            startPrivate(var0, var3, var2.readInt());
            break;
         case 10:
            createGroup(var0, var3, var2.readUtf(100), var2.readByteArray(26000));
            break;
         case 11:
            join(var0, var3, var2.readUtf(120));
            break;
         case 12:
            leave(var0, var3, var2.readLong());
            break;
         case 13:
            FLPVMessenger.Chat var4 = CHATS.get(var2.readLong());
            if (var4 != null && var4.type == 2 && (var4.members.contains(var3.uuid) || isMod(var0))) {
               sendGroupInfo(var0, var4);
            }
            break;
         case 14:
            resetLink(var0, var3, var2.readLong());
            break;
         case 15:
            kick(var0, var3, var2.readLong(), var2.readInt());
            break;
         case 16:
            groupTitle(var0, var3, var2.readLong(), var2.readUtf(100));
            break;
         case 17:
            groupAvatar(var0, var3, var2.readLong(), var2.readByteArray(26000));
            break;
         case 18:
            setNick(var0, var3, var2.readUtf(100));
            break;
         case 19:
            setAvatar(var0, var3, var2.readByteArray(26000));
            break;
         case 20:
            block(var0, var3, var2.readInt(), var2.readBoolean());
            break;
         case 21:
            deleteChat(var0, var3, var2.readLong());
            break;
         case 22:
            avatarRequest(var0, var2.readByte(), var2.readInt(), var2.readInt());
         case 23:
         default:
            break;
         case 24:
            sendSnapshot(var0);
            break;
         case 25:
            sendBadge(var0);
            break;
         case 26:
            promote(var0, var3, var2.readLong(), var2.readInt(), var2.readBoolean());
            break;
         case 27:
            sendGroups(var0);
            break;
         case 28:
            sendVirtualMembers(var0, var2.readLong());
            break;
         case 29:
            mute(var0, var3, var2.readLong(), var2.readBoolean());
      }
   }

   private static boolean presenceOk(ServerPlayer var0) {
      long var1 = System.currentTimeMillis();
      Long var3 = LAST_PRESENCE.get(var0.getUUID());
      if (var3 != null && var1 - var3 < 800L) {
         return false;
      } else {
         LAST_PRESENCE.put(var0.getUUID(), var1);
         return true;
      }
   }

   private static boolean avatarOk(ServerPlayer var0) {
      long var1 = System.currentTimeMillis();
      Long var3 = LAST_AVATAR.get(var0.getUUID());
      if (var3 != null && var1 - var3 < 20000L) {
         toast(var0, "Аватарку можно менять раз в 20 секунд");
         return false;
      } else {
         LAST_AVATAR.put(var0.getUUID(), var1);
         return true;
      }
   }

   private static boolean rateOk(ServerPlayer var0) {
      long var1 = System.currentTimeMillis();
      long[] var3 = SEND_RATE.computeIfAbsent(var0.getUUID(), var2 -> new long[]{var1, 0L});
      if (var1 - var3[0] > 4000L) {
         var3[0] = var1;
         var3[1] = 0L;
      }

      return ++var3[1] <= 6L;
   }

   static FLPVMessenger.Msg post(long var0, String var2, String var3) {
      FLPVMessenger.Msg var4 = new FLPVMessenger.Msg();
      var4.id = nextMsg++;
      var4.chat = var0;
      var4.from = var2 == null ? "" : var2;
      var4.text = var3;
      var4.ts = System.currentTimeMillis();
      List var5 = MSGS.computeIfAbsent(var0, var0x -> new ArrayList<>());
      var5.add(var4);

      while (var5.size() > 300) {
         var5.remove(0);
      }

      dirty = true;
      return var4;
   }

   private static void deliver(long var0, FLPVMessenger.Msg var2, ServerPlayer var3) {
      FLPVMessenger.User var4 = var2.from.isEmpty() ? null : USERS.get(var2.from);

      for (ServerPlayer var6 : onlineMembers(var0)) {
         FLPVMessenger.User var7 = user(var6);
         if (var4 == null || !var7.blocked.contains(var4.uuid) || virtualType(var0) != 0 || CHATS.get(var0).type != 1) {
            FLPVApps.send(var6, "msg", 3, var6x -> {
               writeEntry(var6x, var6, var7, var0);
               if (var4 == null) {
                  var6x.writeBoolean(false);
               } else {
                  var6x.writeBoolean(true);
                  writePerson(var6x, var4);
               }

               writeMsg(var6x, var2);
               if (var2.important) {
                  FLPVAnnounceInfo.write(var6x, var2.from);
               }

               if (var4 != null) {
                  writeRoleTags(var6x, var0, List.of(var4));
               }
            });
            sendBadge(var6);
         }
      }
   }

   static boolean mayAnnounce(ServerPlayer var0, long var1) {
      int var3 = virtualType(var1);
      if (virtualOrg(var1) != null) {
         return isMember(var0, var1) && FLPVOrgs.commands(var0.getUUID());
      } else if (var3 == 3) {
         return isMember(var0, var1) && (FLPVFactionApp.isLeader(var0) || FLPVFactionApp.commands(var0, FLPVUnits.getUnit(var0.getUUID())));
      } else {
         return var3 != 4 ? false : isMember(var0, var1) && FLPVFactionApp.commands(var0, virtualUnit(var1));
      }
   }

   private static boolean mutedToast(ServerPlayer var0) {
      String var1 = FLPVModeration.muteToast(var0.getUUID());
      if (var1 == null) {
         return false;
      } else {
         toast(var0, var1);
         return true;
      }
   }

   private static void send(ServerPlayer var0, FLPVMessenger.User var1, long var2, String var4, boolean var5) {
      String var6 = clean(var4, 500, true);
      if (!var6.isEmpty()) {
         String var7 = FLPVModeration.muteToast(var0.getUUID());
         if (var7 != null) {
            toast(var0, var7);
         } else if (!isMember(var0, var2)) {
            toast(var0, "Чат недоступен");
         } else {
            int var8 = virtualType(var2);
            String var9 = var0.getUUID() + ":" + var2;
            if (var8 != 0 && !var0.hasPermissions(2) && !testNoCooldown) {
               long var10 = var8 == 3 ? 4000L : 2000L;
               long var12 = var10 - (System.currentTimeMillis() - CHAT_COOLDOWN.getOrDefault(var9, 0L));
               if (var12 > 0L) {
                  toast(
                     var0,
                     "Подождите "
                        + (var12 + 999L) / 1000L
                        + " с: в "
                        + (var8 == 3 ? "чате фракции" : "чате подразделения")
                        + " одно сообщение в "
                        + var10 / 1000L
                        + " с"
                  );
                  return;
               }
            }

            if (!rateOk(var0)) {
               toast(var0, "Слишком часто, подождите немного");
            } else {
               FLPVMessenger.Chat var14 = CHATS.get(var2);
               if (var14 != null && var14.type == 1) {
                  String var11 = var14.members.get(0).equals(var1.uuid) ? var14.members.get(1) : var14.members.get(0);
                  FLPVMessenger.User var16 = USERS.get(var11);
                  if (var1.blocked.contains(var11)) {
                     toast(var0, "Вы заблокировали этого пользователя");
                     return;
                  }

                  if (var16 != null && var16.blocked.contains(var1.uuid)) {
                     toast(var0, "Пользователь ограничил входящие сообщения");
                     return;
                  }
               }

               if (var8 != 0) {
                  CHAT_COOLDOWN.put(var9, System.currentTimeMillis());
               }

               FLPVMessenger.Msg var15 = post(var2, var1.uuid, var6);
               var15.important = var5 && mayAnnounce(var0, var2);
               var1.read.put(Long.toString(var2), var15.id);
               deliver(var2, var15, var0);
            }
         }
      }
   }

   private static FLPVMessenger.Msg find(long var0, long var2) {
      for (FLPVMessenger.Msg var5 : msgs(var0)) {
         if (var5.id == var2) {
            return var5;
         }
      }

      return null;
   }

   private static void edit(ServerPlayer var0, FLPVMessenger.User var1, long var2, long var4, String var6) {
      if (!mutedToast(var0)) {
         String var7 = clean(var6, 500, true);
         FLPVMessenger.Msg var8 = isMember(var0, var2) ? find(var2, var4) : null;
         if (var8 != null && !var7.isEmpty()) {
            if (!var1.uuid.equals(var8.from)) {
               toast(var0, "Можно изменять только свои сообщения");
            } else if (!var7.equals(var8.text)) {
               if (!rateOk(var0)) {
                  toast(var0, "Слишком часто, подождите немного");
               } else {
                  var8.text = var7;
                  var8.edited = System.currentTimeMillis();
                  dirty = true;

                  for (ServerPlayer var10 : onlineMembers(var2)) {
                     FLPVApps.send(var10, "msg", 4, var3 -> {
                        var3.writeLong(var2);
                        var3.writeLong(var8.id);
                        var3.writeUtf(var8.text, 540);
                        var3.writeLong(var8.edited);
                     });
                     sendEntry(var10, var2);
                  }
               }
            }
         }
      }
   }

   private static void deleteMessage(ServerPlayer var0, FLPVMessenger.User var1, long var2, long var4) {
      FLPVMessenger.Msg var6 = isMember(var0, var2) ? find(var2, var4) : null;
      if (var6 != null) {
         if (!var1.uuid.equals(var6.from) && !var0.hasPermissions(2)) {
            toast(var0, "Можно удалять только свои сообщения");
         } else {
            msgs(var2).remove(var6);
            dirty = true;

            for (ServerPlayer var8 : onlineMembers(var2)) {
               FLPVApps.send(var8, "msg", 5, var4x -> {
                  var4x.writeLong(var2);
                  var4x.writeLong(var4);
               });
               sendEntry(var8, var2);
               sendBadge(var8);
            }
         }
      }
   }

   private static void markRead(ServerPlayer var0, FLPVMessenger.User var1, long var2, long var4) {
      if (isMember(var0, var2)) {
         List var6 = msgs(var2);
         long var7 = var6.isEmpty() ? 0L : ((FLPVMessenger.Msg)var6.get(var6.size() - 1)).id;
         var4 = Math.min(var4, var7);
         String var9 = Long.toString(var2);
         if (var4 > var1.read.getOrDefault(var9, 0L)) {
            var1.read.put(var9, var4);
            dirty = true;
            long var10 = var4;
            FLPVMessenger.Chat var12 = CHATS.get(var2);
            if (var12 != null) {
               for (ServerPlayer var14 : onlineMembers(var2)) {
                  if (var14 != var0) {
                     FLPVApps.send(var14, "msg", 6, var5 -> {
                        var5.writeLong(var2);
                        var5.writeInt(var1.id);
                        var5.writeLong(var10);
                     });
                  }
               }
            }

            sendBadge(var0);
         }
      }
   }

   private static void search(ServerPlayer var0, int var1) {
      FLPVMessenger.User var2 = var1 >= 10000000 && var1 <= 99999999 ? userById(var1) : null;
      FLPVApps.send(var0, "msg", 10, var2x -> {
         var2x.writeBoolean(var2 != null);
         if (var2 != null) {
            writePerson(var2x, var2);
            var2x.writeUtf(mcName(var2), 40);
            var2x.writeBoolean(var2.uuid.equals(var0.getUUID().toString()));
         }
      });
   }

   private static FLPVMessenger.Chat privateChat(FLPVMessenger.User var0, FLPVMessenger.User var1, boolean var2) {
      Long var3 = PRIVATE.get(pairKey(var0.uuid, var1.uuid));
      if (var3 != null) {
         return CHATS.get(var3);
      } else if (!var2) {
         return null;
      } else {
         FLPVMessenger.Chat var4 = new FLPVMessenger.Chat();
         var4.id = nextChat++;
         var4.type = 1;
         var4.members = new ArrayList<>(List.of(var0.uuid, var1.uuid));
         var4.starter = var0.uuid;
         var4.created = System.currentTimeMillis();
         CHATS.put(var4.id, var4);
         PRIVATE.put(pairKey(var0.uuid, var1.uuid), var4.id);
         dirty = true;
         return var4;
      }
   }

   private static void startPrivate(ServerPlayer var0, FLPVMessenger.User var1, int var2) {
      FLPVMessenger.User var3 = userById(var2);
      if (var3 == null) {
         toast(var0, "Игрок с таким ID не найден");
      } else if (var3 == var1) {
         toast(var0, "Нельзя написать самому себе");
      } else {
         FLPVMessenger.Chat var4 = privateChat(var1, var3, true);
         sendEntry(var0, var4.id);
         sendHistory(var0, var4.id, 0L);
      }
   }

   private static String newInvite() {
      String var0 = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
      StringBuilder var1 = new StringBuilder();

      for (int var2 = 0; var2 < 10; var2++) {
         var1.append(var0.charAt(RANDOM.nextInt(var0.length())));
      }

      return var1.toString();
   }

   private static void createGroup(ServerPlayer var0, FLPVMessenger.User var1, String var2, byte[] var3) {
      if (!mutedToast(var0)) {
         String var4 = clean(var2, 32, false);
         if (var4.length() < 2) {
            toast(var0, "Название группы: от 2 символов");
         } else {
            int var5 = 0;

            for (FLPVMessenger.Chat var7 : CHATS.values()) {
               if (var7.type == 2 && var1.uuid.equals(var7.owner)) {
                  var5++;
               }
            }

            if (var5 >= 5) {
               toast(var0, "Можно создать не больше 5 групп");
            } else {
               FLPVMessenger.Chat var8 = new FLPVMessenger.Chat();
               var8.id = nextChat++;
               var8.type = 2;
               var8.title = var4;
               var8.owner = var1.uuid;
               var8.members = new ArrayList<>(List.of(var1.uuid));
               var8.invite = newInvite();
               var8.created = System.currentTimeMillis();
               if (var3 != null && var3.length > 0 && avatarOk(var0)) {
                  byte[] var9 = processAvatar(var3);
                  if (var9 != null) {
                     var8.avatarVer = 1;
                     storeAvatar("g" + var8.id, var9);
                  } else {
                     toast(var0, "Аватарка не подошла (нужна картинка до 26 КБ)");
                  }
               }

               CHATS.put(var8.id, var8);
               INVITES.put(var8.invite, var8.id);
               dirty = true;
               post(var8.id, "", "Группа «" + var4 + "» создана");
               sendEntry(var0, var8.id);
               sendHistory(var0, var8.id, 0L);
               sendGroupInfo(var0, var8);
            }
         }
      }
   }

   private static void join(ServerPlayer var0, FLPVMessenger.User var1, String var2) {
      String var3 = var2.strip();
      int var4 = var3.lastIndexOf(47);
      if (var4 >= 0) {
         var3 = var3.substring(var4 + 1);
      }

      var3 = var3.toUpperCase(Locale.ROOT);
      Long var5 = var3.length() >= 6 ? INVITES.get(var3) : null;
      FLPVMessenger.Chat var6 = var5 == null ? null : CHATS.get(var5);
      if (var6 == null) {
         toast(var0, "Ссылка недействительна или сброшена");
      } else if (var6.members.contains(var1.uuid)) {
         toast(var0, "Вы уже в этой группе");
         sendEntry(var0, var6.id);
      } else if (var6.members.size() >= 60) {
         toast(var0, "В группе нет мест");
      } else {
         var6.members.add(var1.uuid);
         dirty = true;
         FLPVMessenger.Msg var7 = post(var6.id, "", display(var1) + " вступил(а) в группу");
         deliver(var6.id, var7, null);
         sendEntry(var0, var6.id);
         sendHistory(var0, var6.id, 0L);
      }
   }

   private static void removeMemberQuietly(FLPVMessenger.Chat var0, FLPVMessenger.User var1) {
      var0.members.remove(var1.uuid);
      var0.admins.remove(var1.uuid);
      var1.read.remove(Long.toString(var0.id));
   }

   private static void leave(ServerPlayer var0, FLPVMessenger.User var1, long var2) {
      FLPVMessenger.Chat var4 = CHATS.get(var2);
      if (var4 != null && var4.type == 2 && var4.members.contains(var1.uuid)) {
         removeMemberQuietly(var4, var1);
         FLPVApps.send(var0, "msg", 9, var2x -> var2x.writeLong(var2));
         if (var4.members.isEmpty()) {
            destroyChat(var4);
         } else {
            if (var1.uuid.equals(var4.owner)) {
               String var5 = var4.members.get(0);

               for (String var7 : var4.admins) {
                  if (var4.members.contains(var7)) {
                     var5 = var7;
                     break;
                  }
               }

               var4.owner = var5;
               var4.admins.remove(var5);
            }

            FLPVMessenger.Msg var8 = post(var4.id, "", display(var1) + " покинул(а) группу");
            deliver(var4.id, var8, null);
         }
      }
   }

   private static void destroyChat(FLPVMessenger.Chat var0) {
      CHATS.remove(var0.id);
      MSGS.remove(var0.id);
      if (var0.type == 2) {
         INVITES.remove(var0.invite);
      }

      if (var0.type == 1 && var0.members.size() == 2) {
         PRIVATE.remove(pairKey(var0.members.get(0), var0.members.get(1)));
      }

      AVATARS.remove("g" + var0.id);

      try {
         Files.deleteIfExists(avatarDir().resolve("g" + var0.id + ".jpg"));
      } catch (Exception var3) {
      }

      for (FLPVMessenger.User var2 : USERS.values()) {
         var2.read.remove(Long.toString(var0.id));
      }

      dirty = true;
   }

   private static void resetLink(ServerPlayer var0, FLPVMessenger.User var1, long var2) {
      FLPVMessenger.Chat var4 = CHATS.get(var2);
      if (var4 != null && var4.type == 2 && canManage(var0, var1, var4)) {
         INVITES.remove(var4.invite);
         var4.invite = newInvite();
         INVITES.put(var4.invite, var4.id);
         dirty = true;
         sendGroupInfo(var0, var4);
         toast(var0, "Новая ссылка создана, старая больше не работает");
      } else {
         toast(var0, "Ссылку может сбросить только владелец или администратор группы");
      }
   }

   private static void kick(ServerPlayer var0, FLPVMessenger.User var1, long var2, int var4) {
      FLPVMessenger.Chat var5 = CHATS.get(var2);
      FLPVMessenger.User var6 = userById(var4);
      if (var5 != null && var5.type == 2 && var6 != null && var5.members.contains(var6.uuid)) {
         if (!canManage(var0, var1, var5)) {
            toast(var0, "Исключать могут владелец и администраторы группы");
         } else if (var6 == var1) {
            toast(var0, "Себя можно только покинуть группу");
         } else {
            int var7 = roleOf(var5, var6.uuid);
            if (var7 == 2) {
               toast(var0, "Владельца группы исключить нельзя");
            } else {
               boolean var8 = isMod(var0) || var1.uuid.equals(var5.owner);
               if (var7 == 1 && !var8) {
                  toast(var0, "Администратора может исключить только владелец");
               } else {
                  removeMemberQuietly(var5, var6);
                  ServerPlayer var9 = online(var6.uuid);
                  if (var9 != null) {
                     FLPVApps.send(var9, "msg", 9, var2x -> var2x.writeLong(var2));
                     toast(var9, "Вас исключили из группы «" + var5.title + "»");
                  }

                  FLPVMessenger.Msg var10 = post(var5.id, "", display(var6) + " исключён(а) из группы");
                  deliver(var5.id, var10, null);
                  sendGroupInfo(var0, var5);
                  FLPVActionLog.log(
                     var0.getGameProfile().getName(),
                     mcName(var6),
                     "мессенджер: исключил из группы «" + var5.title + "»" + (isMod(var0) && !var5.members.contains(var1.uuid) ? " (модератор)" : "")
                  );
               }
            }
         }
      }
   }

   private static void promote(ServerPlayer var0, FLPVMessenger.User var1, long var2, int var4, boolean var5) {
      FLPVMessenger.Chat var6 = CHATS.get(var2);
      FLPVMessenger.User var7 = userById(var4);
      if (var6 != null && var6.type == 2 && var7 != null && var6.members.contains(var7.uuid)) {
         if (!var1.uuid.equals(var6.owner) && !isMod(var0)) {
            toast(var0, "Назначать администраторов может только владелец группы");
         } else if (!var7.uuid.equals(var6.owner)) {
            if (var5) {
               if (var6.admins.contains(var7.uuid)) {
                  return;
               }

               if (var6.admins.size() >= 10) {
                  toast(var0, "В группе не больше 10 администраторов");
                  return;
               }

               var6.admins.add(var7.uuid);
            } else if (!var6.admins.remove(var7.uuid)) {
               return;
            }

            dirty = true;
            FLPVMessenger.Msg var8 = post(
               var6.id, "", var5 ? display(var7) + " назначен(а) администратором группы" : display(var7) + " больше не администратор"
            );
            deliver(var6.id, var8, null);
            sendGroupInfo(var0, var6);
            FLPVActionLog.log(
               var0.getGameProfile().getName(),
               mcName(var7),
               "мессенджер: " + (var5 ? "назначил администратором" : "снял с администратора") + " группы «" + var6.title + "»"
            );
         }
      }
   }

   private static void groupTitle(ServerPlayer var0, FLPVMessenger.User var1, long var2, String var4) {
      if (!mutedToast(var0)) {
         FLPVMessenger.Chat var5 = CHATS.get(var2);
         String var6 = clean(var4, 32, false);
         if (var5 != null && var5.type == 2 && canManage(var0, var1, var5) && var6.length() >= 2) {
            var5.title = var6;
            dirty = true;

            for (ServerPlayer var8 : onlineMembers(var2)) {
               sendEntry(var8, var2);
            }

            sendGroupInfo(var0, var5);
         }
      }
   }

   private static void groupAvatar(ServerPlayer var0, FLPVMessenger.User var1, long var2, byte[] var4) {
      FLPVMessenger.Chat var5 = CHATS.get(var2);
      if (var5 != null && var5.type == 2 && canManage(var0, var1, var5) && avatarOk(var0)) {
         if (var4 != null && var4.length != 0) {
            byte[] var10 = processAvatar(var4);
            if (var10 == null) {
               toast(var0, "Аватарка не подошла (нужна картинка до 26 КБ)");
            } else {
               var5.avatarVer = Math.abs(var5.avatarVer) + 1;
               storeAvatar("g" + var5.id, var10);
               dirty = true;

               for (ServerPlayer var8 : onlineMembers(var2)) {
                  sendEntry(var8, var2);
               }

               sendGroupInfo(var0, var5);
            }
         } else {
            var5.avatarVer = -(Math.abs(var5.avatarVer) + 1);
            AVATARS.remove("g" + var5.id);

            try {
               Files.deleteIfExists(avatarDir().resolve("g" + var5.id + ".jpg"));
            } catch (Exception var9) {
            }

            dirty = true;

            for (ServerPlayer var7 : onlineMembers(var2)) {
               sendEntry(var7, var2);
            }

            sendGroupInfo(var0, var5);
         }
      }
   }

   private static void deleteChat(ServerPlayer var0, FLPVMessenger.User var1, long var2) {
      FLPVMessenger.Chat var4 = CHATS.get(var2);
      if (var4 != null) {
         if (var4.type == 2 && !var4.members.contains(var1.uuid) && isMod(var0)) {
            for (ServerPlayer var11 : onlineMembers(var2)) {
               FLPVApps.send(var11, "msg", 9, var2x -> var2x.writeLong(var2));
               toast(var11, "Группа «" + var4.title + "» удалена администратором сервера");
            }

            FLPVActionLog.log(var0.getGameProfile().getName(), var4.title, "мессенджер: удалил группу (модератор)");
            destroyChat(var4);
            sendGroups(var0);
         } else if (var4.members.contains(var1.uuid)) {
            if (var4.type != 2) {
               if (var4.type == 1) {
                  for (String var10 : var4.members) {
                     ServerPlayer var7 = online(var10);
                     if (var7 != null) {
                        FLPVApps.send(var7, "msg", 9, var2x -> var2x.writeLong(var2));
                     }
                  }

                  destroyChat(var4);
               }
            } else if (!var1.uuid.equals(var4.owner)) {
               leave(var0, var1, var2);
            } else {
               for (ServerPlayer var6 : onlineMembers(var2)) {
                  FLPVApps.send(var6, "msg", 9, var2x -> var2x.writeLong(var2));
               }

               destroyChat(var4);
            }
         }
      }
   }

   private static void setNick(ServerPlayer var0, FLPVMessenger.User var1, String var2) {
      if (!mutedToast(var0)) {
         String var3 = clean(var2, 20, false);
         if (!var3.isEmpty() && var3.length() < 2) {
            toast(var0, "Ник: от 2 символов");
         } else {
            var1.nick = var3;
            dirty = true;
            toast(var0, var3.isEmpty() ? "Ник сброшен" : "Ник сохранён");
            sendSnapshot(var0);
            MinecraftServer var4 = server();
            if (var4 != null) {
               for (ServerPlayer var6 : var4.getPlayerList().getPlayers()) {
                  if (var6 != var0 && IN_APP.contains(var6.getUUID())) {
                     FLPVMessenger.Chat var7 = privateChat(user(var6), var1, false);
                     if (var7 != null) {
                        sendEntry(var6, var7.id);
                     }
                  }
               }
            }
         }
      }
   }

   private static void setAvatar(ServerPlayer var0, FLPVMessenger.User var1, byte[] var2) {
      if (avatarOk(var0)) {
         if (var2 != null && var2.length != 0) {
            byte[] var3 = processAvatar(var2);
            if (var3 == null) {
               toast(var0, "Аватарка не подошла (нужна картинка до 26 КБ)");
            } else {
               var1.avatarVer = Math.abs(var1.avatarVer) + 1;
               storeAvatar("u" + var1.id, var3);
               dirty = true;
               toast(var0, "Аватарка сохранена");
               sendSnapshot(var0);
               MinecraftServer var4 = server();
               if (var4 != null) {
                  for (ServerPlayer var6 : var4.getPlayerList().getPlayers()) {
                     if (var6 != var0 && IN_APP.contains(var6.getUUID())) {
                        FLPVMessenger.Chat var7 = privateChat(user(var6), var1, false);
                        if (var7 != null) {
                           sendEntry(var6, var7.id);
                        }
                     }
                  }
               }
            }
         } else {
            var1.avatarVer = -(Math.abs(var1.avatarVer) + 1);
            AVATARS.remove("u" + var1.id);

            try {
               Files.deleteIfExists(avatarDir().resolve("u" + var1.id + ".jpg"));
            } catch (Exception var8) {
            }

            dirty = true;
            toast(var0, "Аватарка убрана");
            sendSnapshot(var0);
         }
      }
   }

   public static void ignore(ServerPlayer var0, UUID var1, String var2, boolean var3) {
      FLPVMessenger.User var4 = user(var0);
      FLPVMessenger.User var5 = user(var1, var2);
      if (var5 != var4 && var4.blocked.contains(var5.uuid) != var3) {
         if (var3) {
            var4.blocked.add(var5.uuid);
         } else {
            var4.blocked.remove(var5.uuid);
         }

         dirty = true;
         FLPVApps.send(var0, "msg", 15, var1x -> writeBlocks(var1x, var4));
      }
   }

   private static void block(ServerPlayer var0, FLPVMessenger.User var1, int var2, boolean var3) {
      FLPVMessenger.User var4 = userById(var2);
      if (var4 != null && var4 != var1) {
         if (var3) {
            if (!var1.blocked.contains(var4.uuid)) {
               var1.blocked.add(var4.uuid);
            }

            if (var1.blocked.size() > 200) {
               var1.blocked.remove(0);
            }
         } else {
            var1.blocked.remove(var4.uuid);
         }

         dirty = true;
         FLPVApps.send(var0, "msg", 15, var1x -> writeBlocks(var1x, var1));
         toast(var0, var3 ? display(var4) + " заблокирован" : display(var4) + " разблокирован");
      }
   }

   private static void avatarRequest(ServerPlayer var0, byte var1, int var2, int var3) {
      String var4 = var1 == 0 ? "u" + var2 : "g" + var2;
      if (var3 > 0) {
         if (var1 == 0
            ? BY_ID.get(var2) != null
            : CHATS.get((long)var2) != null && (CHATS.get((long)var2).members.contains(var0.getUUID().toString()) || isMod(var0))) {
            byte[] var5 = loadAvatar(var4);
            if (var5 != null) {
               FLPVApps.send(var0, "msg", 11, var4x -> {
                  var4x.writeByte(var1);
                  var4x.writeInt(var2);
                  var4x.writeInt(var3);
                  var4x.writeByteArray(var5);
               });
            }
         }
      }
   }

   private static byte[] loadAvatar(String var0) {
      byte[] var1 = AVATARS.get(var0);
      if (var1 != null) {
         return var1;
      } else {
         try {
            Path var2 = avatarDir().resolve(var0 + ".jpg");
            if (!Files.exists(var2)) {
               return null;
            } else {
               byte[] var3 = Files.readAllBytes(var2);
               AVATARS.put(var0, var3);
               return var3;
            }
         } catch (Exception var4) {
            return null;
         }
      }
   }

   private static void storeAvatar(String var0, byte[] var1) {
      AVATARS.put(var0, var1);

      try {
         Files.createDirectories(avatarDir());
         Files.write(avatarDir().resolve(var0 + ".jpg"), var1);
      } catch (Exception var3) {
         FLPV.LOGGER.warn("Messenger: cannot store avatar {}: {}", var0, var3.toString());
      }
   }

   static byte[] processAvatar(byte[] var0) {
      if (var0 != null && var0.length >= 32 && var0.length <= 26000) {
         try {
            Object var7;
            try (ImageInputStream var1 = ImageIO.createImageInputStream(new ByteArrayInputStream(var0))) {
               Iterator var2 = ImageIO.getImageReaders(var1);
               if (!var2.hasNext()) {
                  return null;
               }

               ImageReader var3 = (ImageReader)var2.next();

               try {
                  String var4 = var3.getFormatName() == null ? "" : var3.getFormatName().toLowerCase(Locale.ROOT);
                  if (!var4.contains("png") && !var4.contains("jpeg") && !var4.contains("jpg")) {
                     return null;
                  }

                  var3.setInput(var1, true, true);
                  int var5 = var3.getWidth(0);
                  int var6 = var3.getHeight(0);
                  if (var5 >= 8 && var6 >= 8 && var5 <= 512 && var6 <= 512) {
                     BufferedImage var44 = var3.read(0);
                     int var8 = Math.min(var5, var6);
                     BufferedImage var9 = new BufferedImage(96, 96, 1);
                     Graphics2D var10 = var9.createGraphics();
                     var10.setColor(Color.WHITE);
                     var10.fillRect(0, 0, 96, 96);
                     var10.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                     int var11 = (var5 - var8) / 2;
                     int var12 = (var6 - var8) / 2;
                     var10.drawImage(var44, 0, 0, 96, 96, var11, var12, var11 + var8, var12 + var8, null);
                     var10.dispose();
                     ImageWriter var13 = ImageIO.getImageWritersByFormatName("jpeg").next();
                     ImageWriteParam var14 = var13.getDefaultWriteParam();
                     var14.setCompressionMode(2);
                     var14.setCompressionQuality(0.85F);
                     ByteArrayOutputStream var15 = new ByteArrayOutputStream();

                     try (MemoryCacheImageOutputStream var16 = new MemoryCacheImageOutputStream(var15)) {
                        var13.setOutput(var16);
                        var13.write(null, new IIOImage(var9, null, null), var14);
                     } finally {
                        var13.dispose();
                     }

                     return var15.toByteArray();
                  }

                  var7 = null;
               } finally {
                  var3.dispose();
               }
            }

            return (byte[])var7;
         } catch (Throwable var41) {
            return null;
         }
      } else {
         return null;
      }
   }

   public static long testPrivateMessage(UUID var0, String var1, UUID var2, String var3, String var4) {
      ensureLoaded();
      FLPVMessenger.User var5 = user(var0, var1);
      FLPVMessenger.User var6 = user(var2, var3);
      FLPVMessenger.Chat var7 = privateChat(var5, var6, true);
      FLPVMessenger.Msg var8 = post(var7.id, var5.uuid, var4);
      deliver(var7.id, var8, null);
      return var7.id;
   }

   public static void testVirtualMessage(long var0, UUID var2, String var3, String var4) {
      ensureLoaded();
      FLPVMessenger.User var5 = user(var2, var3);
      FLPVMessenger.Msg var6 = post(var0, var5.uuid, var4);
      deliver(var0, var6, null);
   }

   public static void testImportantMessage(long var0, UUID var2, String var3, String var4) {
      ensureLoaded();
      FLPVMessenger.User var5 = user(var2, var3);
      FLPVMessenger.Msg var6 = post(var0, var5.uuid, var4);
      var6.important = true;
      deliver(var0, var6, null);
   }

   public static List<Boolean> testImportantFlags(long var0) {
      ArrayList var2 = new ArrayList();

      for (FLPVMessenger.Msg var4 : msgs(var0)) {
         var2.add(var4.important);
      }

      return var2;
   }

   public static void testMute(ServerPlayer var0, long var1, boolean var3) {
      ensureLoaded();
      mute(var0, user(var0), var1, var3);
   }

   public static boolean testIsMuted(ServerPlayer var0, long var1) {
      ensureLoaded();
      return user(var0).muted.contains(var1);
   }

   public static int testBadge(ServerPlayer var0) {
      ensureLoaded();
      return totalUnread(var0);
   }

   public static boolean testMayAnnounce(ServerPlayer var0, long var1) {
      return mayAnnounce(var0, var1);
   }

   public static long testFactionChatId(FLPVTeam var0) {
      return factionChatId(var0);
   }

   public static long testPmcChatId(FLPVOrgs.Org var0) {
      return pmcChatId(var0);
   }

   public static long testUnitChatId(FLPVTeam var0, FLPVRanks.Subdivision var1) {
      return unitChatId(var0, var1);
   }

   public static void testPresence(UUID var0, boolean var1) {
      ensureLoaded();
      FLPVMessenger.User var2 = user(var0, FLPVPlayerIds.nameOf(var0));
      if (var1) {
         IN_APP.add(var0);
      } else {
         IN_APP.remove(var0);
      }

      broadcastPresence(var2, var1);
   }

   public static int testIdOf(UUID var0) {
      return user(var0, FLPVPlayerIds.nameOf(var0)).id;
   }

   public static void testJoinGroup(long var0, UUID var2, String var3) {
      ensureLoaded();
      FLPVMessenger.Chat var4 = CHATS.get(var0);
      if (var4 != null && !var4.members.contains(var2.toString())) {
         var4.members.add(user(var2, var3).uuid);
         dirty = true;
      }
   }

   public static String testInviteOf(long var0) {
      FLPVMessenger.Chat var2 = CHATS.get(var0);
      return var2 == null ? "" : var2.invite;
   }

   public static long testGroupByTitle(String var0) {
      for (FLPVMessenger.Chat var2 : CHATS.values()) {
         if (var2.type == 2 && var2.title.equals(var0)) {
            return var2.id;
         }
      }

      return 0L;
   }

   public static void testClearRate() {
      SEND_RATE.clear();
      CHAT_COOLDOWN.clear();
   }

   public static List<Long> testChatIds(ServerPlayer var0) {
      return new ArrayList<>(chatsOf(var0));
   }

   public static List<String> testTexts(long var0) {
      ArrayList var2 = new ArrayList();

      for (FLPVMessenger.Msg var4 : messagesOf(var0)) {
         var2.add(var4.text);
      }

      return var2;
   }

   public static List<Long> testMessageIds(long var0) {
      ArrayList var2 = new ArrayList();

      for (FLPVMessenger.Msg var4 : messagesOf(var0)) {
         var2.add(var4.id);
      }

      return var2;
   }

   public static boolean testEdited(long var0, long var2) {
      for (FLPVMessenger.Msg var5 : messagesOf(var0)) {
         if (var5.id == var2) {
            return var5.edited != 0L;
         }
      }

      return false;
   }

   public static int testUnread(ServerPlayer var0, long var1) {
      ensureLoaded();
      return unread(user(var0), var1);
   }

   public static boolean testIsMember(ServerPlayer var0, long var1) {
      ensureLoaded();
      return isMember(var0, var1);
   }

   public static int testMemberCount(long var0) {
      FLPVMessenger.Chat var2 = CHATS.get(var0);
      return var2 == null ? -1 : var2.members.size();
   }

   public static boolean testHasChat(long var0) {
      return CHATS.containsKey(var0);
   }

   public static boolean testBlocked(ServerPlayer var0, ServerPlayer var1) {
      return user(var0).blocked.contains(var1.getUUID().toString());
   }

   public static String testNick(ServerPlayer var0) {
      return user(var0).nick;
   }

   public static int testAvatarVer(ServerPlayer var0) {
      return user(var0).avatarVer;
   }

   public static long testOwnerOf(long var0) {
      FLPVMessenger.Chat var2 = CHATS.get(var0);
      return var2 == null ? -1L : var2.members.indexOf(var2.owner);
   }

   public static boolean testIsOwner(ServerPlayer var0, long var1) {
      FLPVMessenger.Chat var3 = CHATS.get(var1);
      return var3 != null && var0.getUUID().toString().equals(var3.owner);
   }

   public static boolean testIsAdmin(long var0, ServerPlayer var2) {
      FLPVMessenger.Chat var3 = CHATS.get(var0);
      return var3 != null && var3.admins.contains(var2.getUUID().toString());
   }

   public static boolean testIsAdminUuid(long var0, UUID var2) {
      FLPVMessenger.Chat var3 = CHATS.get(var0);
      return var3 != null && var3.admins.contains(var2.toString());
   }

   public static boolean testIsMemberUuid(long var0, UUID var2) {
      FLPVMessenger.Chat var3 = CHATS.get(var0);
      return var3 != null && var3.members.contains(var2.toString());
   }

   public static String testGroupTitle(long var0) {
      FLPVMessenger.Chat var2 = CHATS.get(var0);
      return var2 == null ? "" : var2.title;
   }

   public static int testAvatarVerOfGroup(long var0) {
      FLPVMessenger.Chat var2 = CHATS.get(var0);
      return var2 == null ? 0 : var2.avatarVer;
   }

   public static byte[] testProcessAvatar(byte[] var0) {
      return processAvatar(var0);
   }

   static List<Long> chatsOf(ServerPlayer var0) {
      ensureLoaded();
      return visibleChatIds(var0, user(var0));
   }

   static List<FLPVMessenger.Msg> messagesOf(long var0) {
      ensureLoaded();
      return msgs(var0);
   }

   static boolean inApp(UUID var0) {
      return IN_APP.contains(var0);
   }

   static FLPVMessenger.Chat chat(long var0) {
      return CHATS.get(var0);
   }

   static FLPVMessenger.User userOf(ServerPlayer var0) {
      ensureLoaded();
      return user(var0);
   }

   static final class Chat {
      long id;
      int type;
      String title = "";
      int avatarVer;
      String owner = "";
      String starter = "";
      List<String> members = new ArrayList<>();
      List<String> admins = new ArrayList<>();
      String invite = "";
      long created;
   }

   private static final class FileState {
      long nextChat = 1000L;
      long nextMsg = 1L;
      List<FLPVMessenger.User> users = new ArrayList<>();
      List<FLPVMessenger.Chat> chats = new ArrayList<>();
      Map<String, List<FLPVMessenger.Msg>> msgs = new HashMap<>();
   }

   static final class Msg {
      long id;
      long chat;
      String from = "";
      String text = "";
      long ts;
      long edited;
      boolean important;
   }

   static final class User {
      String uuid;
      int id;
      String nick = "";
      int avatarVer;
      List<String> blocked = new ArrayList<>();
      List<Long> muted = new ArrayList<>();
      Map<String, Long> read = new HashMap<>();
      long lastSeen;
   }
}
