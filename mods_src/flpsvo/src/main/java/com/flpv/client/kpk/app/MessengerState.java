package com.flpv.client.kpk.app;

import com.flpv.client.hud.FLPVAnnounceToastHud;
import com.flpv.client.hud.FLPVMessengerFeedHud;
import com.flpv.util.FLPVPlayerText;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

final class MessengerState {
   static final int T_PRIVATE = 1;
   static final int T_GROUP = 2;
   static final int T_FACTION = 3;
   static final int T_UNIT = 4;
   static final int ROLE_MEMBER = 0;
   static final int ROLE_ADMIN = 1;
   static final int ROLE_OWNER = 2;
   static int myId;
   static int myAvatarVer;
   static String myName = "";
   static String myNick = "";
   static final Map<Long, MessengerState.Chat> CHATS = new LinkedHashMap<>();
   static final Map<Integer, MessengerState.Person> PEOPLE = new HashMap<>();
   static final List<MessengerState.Blocked> BLOCKED = new ArrayList<>();
   static final Set<Long> MUTED = new HashSet<>();
   static boolean snapshotKnown;
   static int badge;
   static MessengerState.SearchResult search;
   static MessengerState.GroupInfo groupInfo;
   static boolean myMod;
   static boolean myLeader;
   static boolean myCommander;
   static final List<MessengerState.GroupRow> ALL_GROUPS = new ArrayList<>();
   static MessengerState.VirtualMembers virtualMembers;
   static String toast = "";
   static long toastAt;
   static int version;
   static boolean windowOpen;
   static long openRequest;
   private static long lastAlertMs;
   static int chatLinesAdded;

   private MessengerState() {
   }

   static void reset() {
      CHATS.clear();
      PEOPLE.clear();
      BLOCKED.clear();
      MUTED.clear();
      snapshotKnown = false;
      search = null;
      groupInfo = null;
      virtualMembers = null;
      ALL_GROUPS.clear();
      myMod = false;
      myLeader = false;
      myCommander = false;
      openRequest = 0L;
      version++;
   }

   static boolean muted(long var0) {
      return MUTED.contains(var0);
   }

   static boolean blocked(int var0) {
      for (MessengerState.Blocked var2 : BLOCKED) {
         if (var2.id() == var0) {
            return true;
         }
      }

      return false;
   }

   static MessengerState.Person person(int var0) {
      return PEOPLE.get(var0);
   }

   static String nameOf(int var0) {
      MessengerState.Person var1 = PEOPLE.get(var0);
      return var1 == null ? "ID " + var0 : var1.name();
   }

   static String authorLabel(MessengerState.Chat var0, int var1) {
      String var2 = var0 == null ? null : var0.tags.get(var1);
      return var2 != null && !var2.isEmpty() ? nameOf(var1) + " (" + var2 + ")" : nameOf(var1);
   }

   private static void readTags(FriendlyByteBuf var0, MessengerState.Chat var1) {
      int var2 = var0.readVarInt();

      for (int var3 = 0; var3 < var2; var3++) {
         var1.tags.put(var0.readInt(), var0.readUtf(40));
      }
   }

   static MessengerState.Person readPerson(FriendlyByteBuf var0) {
      MessengerState.Person var1 = new MessengerState.Person(var0.readInt(), var0.readUtf(40), var0.readInt(), var0.readBoolean());
      PEOPLE.put(var1.id(), var1);
      return var1;
   }

   static MessengerState.Chat readEntry(FriendlyByteBuf var0) {
      long var1 = var0.readLong();
      MessengerState.Chat var3 = CHATS.computeIfAbsent(var1, var0x -> new MessengerState.Chat());
      var3.id = var1;
      var3.type = var0.readByte();
      var3.title = var0.readUtf(60);
      var3.subtitle = var0.readUtf(60);
      var3.avatarKind = var0.readByte();
      var3.avatarKey = var0.readInt();
      var3.avatarVer = var0.readInt();
      var3.peerId = var0.readInt();
      var3.peerOnline = var0.readBoolean();
      var3.members = var0.readInt();
      var3.pinned = var0.readBoolean();
      var3.lastText = var0.readUtf(80);
      var3.lastTs = var0.readLong();
      var3.lastMine = var0.readBoolean();
      var3.lastRead = var0.readBoolean();
      var3.unread = var0.readVarInt();
      return var3;
   }

   static MessengerState.Msg readMsg(FriendlyByteBuf var0) {
      MessengerState.Msg var1 = new MessengerState.Msg();
      var1.id = var0.readLong();
      var1.fromId = var0.readInt();
      var1.text = var0.readUtf(600);
      var1.ts = var0.readLong();
      var1.edited = var0.readLong();
      var1.important = var0.isReadable() && var0.readBoolean();
      return var1;
   }

   private static void insertSorted(MessengerState.Chat var0, MessengerState.Msg var1) {
      for (MessengerState.Msg var3 : var0.msgs) {
         if (var3.id == var1.id) {
            return;
         }
      }

      int var4 = var0.msgs.size();

      while (var4 > 0 && var0.msgs.get(var4 - 1).id > var1.id) {
         var4--;
      }

      var0.msgs.add(var4, var1);
   }

   static void receive(int var0, FriendlyByteBuf var1) {
      switch (var0) {
         case 1:
            myId = var1.readInt();
            myName = var1.readUtf(40);
            myNick = var1.readUtf(40);
            myAvatarVer = var1.readInt();
            int var23 = var1.readVarInt();
            LinkedHashMap var30 = new LinkedHashMap();

            for (int var38 = 0; var38 < var23; var38++) {
               MessengerState.Chat var42 = readEntry(var1);
               var30.put(var42.id, var42);
            }

            CHATS.keySet().retainAll(var30.keySet());
            readBlocks(var1);
            myMod = var1.readBoolean();
            myLeader = var1.isReadable() && var1.readBoolean();
            myCommander = var1.isReadable() && var1.readBoolean();
            snapshotKnown = true;
            break;
         case 2:
            MessengerState.Chat var22 = readEntry(var1);
            boolean var29 = var1.readBoolean();
            var22.hasMore = var1.readBoolean();
            long var37 = var1.readLong();
            var22.peerRead = Math.max(var22.peerRead, var37);
            int var46 = var1.readVarInt();

            for (int var49 = 0; var49 < var46; var49++) {
               readPerson(var1);
            }

            int var50 = var1.readVarInt();
            if (!var29) {
               var22.msgs.clear();
            }

            for (int var51 = 0; var51 < var50; var51++) {
               insertSorted(var22, readMsg(var1));
            }

            if (var1.isReadable()) {
               readTags(var1, var22);
            }

            var22.loaded = true;
            break;
         case 3:
            MessengerState.Chat var21 = readEntry(var1);
            if (var1.readBoolean()) {
               readPerson(var1);
            }

            MessengerState.Msg var28 = readMsg(var1);
            if (var28.important && var1.isReadable()) {
               var28.authorName = var1.readUtf(64);
               var28.authorRank = var1.readVarInt() - 1;
               var28.authorUnit = var1.readVarInt();
               var28.authorCommander = var1.readBoolean();
               var28.authorSide = var1.readVarInt();
            }

            if (var1.isReadable()) {
               readTags(var1, var21);
            }

            if (var21.loaded) {
               insertSorted(var21, var28);
            }

            announce(var21, var28);
            break;
         case 4:
            long var20 = var1.readLong();
            long var36 = var1.readLong();
            String var45 = var1.readUtf(600);
            long var48 = var1.readLong();
            MessengerState.Chat var9 = CHATS.get(var20);
            if (var9 != null) {
               for (MessengerState.Msg var11 : var9.msgs) {
                  if (var11.id == var36) {
                     var11.text = var45;
                     var11.edited = var48;
                  }
               }
            }
            break;
         case 5:
            long var19 = var1.readLong();
            long var35 = var1.readLong();
            MessengerState.Chat var44 = CHATS.get(var19);
            if (var44 != null) {
               var44.msgs.removeIf(var2x -> var2x.id == var35);
            }
            break;
         case 6:
            long var18 = var1.readLong();
            int var34 = var1.readInt();
            long var41 = var1.readLong();
            MessengerState.Chat var47 = CHATS.get(var18);
            if (var47 != null && var34 != myId) {
               var47.peerRead = Math.max(var47.peerRead, var41);
               var47.lastRead = var47.lastMine && !var47.msgs.isEmpty() && var47.peerRead >= var47.msgs.get(var47.msgs.size() - 1).id || var47.lastRead;
            }
            break;
         case 7:
            int var17 = var1.readInt();
            boolean var27 = var1.readBoolean();
            MessengerState.Person var33 = PEOPLE.get(var17);
            if (var33 != null) {
               PEOPLE.put(var17, new MessengerState.Person(var17, var33.name(), var33.avatarVer(), var27));
            }

            for (MessengerState.Chat var43 : CHATS.values()) {
               if (var43.peerId == var17) {
                  var43.peerOnline = var27;
               }
            }
            break;
         case 8:
            readEntry(var1);
            break;
         case 9:
            CHATS.remove(var1.readLong());
            break;
         case 10:
            if (var1.readBoolean()) {
               MessengerState.Person var16 = readPerson(var1);
               search = new MessengerState.SearchResult(true, var16, var1.readUtf(40), var1.readBoolean());
            } else {
               search = new MessengerState.SearchResult(false, null, "", false);
            }
            break;
         case 11:
            byte var15 = var1.readByte();
            int var26 = var1.readInt();
            int var32 = var1.readInt();
            AvatarCache.put(var15, var26, var32, var1.readByteArray(60000));
            break;
         case 12:
            toast = var1.readUtf(160);
            toastAt = System.currentTimeMillis();
            break;
         case 13:
            MessengerState.GroupInfo var14 = new MessengerState.GroupInfo();
            var14.chat = var1.readLong();
            var14.title = var1.readUtf(60);
            var14.avatarVer = var1.readInt();
            var14.level = var1.readByte();
            var14.mod = var1.readBoolean();
            var14.link = var1.readUtf(80);
            int var25 = var1.readVarInt();

            for (int var31 = 0; var31 < var25; var31++) {
               MessengerState.Person var39 = readPerson(var1);
               var14.members.add(new MessengerState.Member(var39, var1.readByte()));
            }

            groupInfo = var14;
            break;
         case 14:
            badge = var1.readVarInt();
            break;
         case 15:
            readBlocks(var1);
            break;
         case 16:
            ALL_GROUPS.clear();
            int var13 = var1.readVarInt();

            for (int var24 = 0; var24 < var13; var24++) {
               ALL_GROUPS.add(new MessengerState.GroupRow(var1.readLong(), var1.readUtf(60), var1.readInt(), var1.readUtf(40), var1.readInt()));
            }
            break;
         case 17:
            long var12 = var1.readLong();
            String var4 = var1.readUtf(60);
            int var5 = var1.readInt();
            int var6 = var1.readVarInt();
            ArrayList var7 = new ArrayList();

            for (int var8 = 0; var8 < var6; var8++) {
               var7.add(readPerson(var1));
            }

            virtualMembers = new MessengerState.VirtualMembers(var12, var4, var5, var7);
            break;
         case 18:
            MUTED.clear();
            int var2 = var1.readVarInt();

            for (int var3 = 0; var3 < var2; var3++) {
               MUTED.add(var1.readLong());
            }
      }

      version++;
   }

   private static void alertSound() {
      try {
         long var0 = System.currentTimeMillis();
         if (var0 - lastAlertMs < 3000L) {
            return;
         }

         lastAlertMs = var0;
         Minecraft var2 = Minecraft.getInstance();
         var2.getSoundManager().play(SimpleSoundInstance.forUI((SoundEvent)SoundEvents.NOTE_BLOCK_BELL.value(), 1.2F, 0.6F));
         var2.getSoundManager().playDelayed(SimpleSoundInstance.forUI((SoundEvent)SoundEvents.NOTE_BLOCK_BELL.value(), 1.5F, 0.6F), 6);
      } catch (Throwable var3) {
      }
   }

   private static void gameChatLine(MessengerState.Chat var0, MessengerState.Msg var1) {
      try {
         Minecraft var2 = Minecraft.getInstance();
         String var3 = var0.type == 3 ? "ФРАКЦИЯ" : var0.title;
         MutableComponent var4 = Component.literal("[ВАЖНО] ")
            .withStyle(new ChatFormatting[]{ChatFormatting.RED, ChatFormatting.BOLD})
            .append(
               Component.literal(var3 + " · " + (var1.authorName != null && !var1.authorName.isEmpty() ? var1.authorName : nameOf(var1.fromId)) + ": ")
                  .withStyle(ChatFormatting.GOLD)
            )
            .append(Component.literal(var1.text.replace('\n', ' ')).withStyle(var0x -> var0x.withColor(ChatFormatting.RED).withFont(FLPVPlayerText.FONT)));
         chatLinesAdded++;
         var2.execute(() -> var2.gui.getChat().addMessage(var4));
      } catch (Throwable var5) {
      }
   }

   private static void announce(MessengerState.Chat var0, MessengerState.Msg var1) {
      if (var1.fromId != 0 && !muted(var0.id)) {
         if (!var1.important) {
            if (myId != 0 && !windowOpen && var1.fromId != myId && !blocked(var1.fromId)) {
               String var6 = switch (var0.type) {
                  case 2 -> var0.title == null ? "Группа" : var0.title;
                  case 3 -> "Фракция";
                  case 4 -> "Подразд.";
                  default -> "Личное";
               };

               try {
                  FLPVMessengerFeedHud.push(var6, nameOf(var1.fromId), var1.text);
               } catch (Throwable var4) {
               }
            }
         } else if (var1.fromId == myId || !blocked(var1.fromId)) {
            alertSound();
            gameChatLine(var0, var1);

            try {
               String var2 = var0.type == 3 ? "Фракция" : var0.title;
               String var3 = var1.authorName != null && !var1.authorName.isEmpty() ? var1.authorName : nameOf(var1.fromId);
               FLPVAnnounceToastHud.push(
                  new FLPVAnnounceToastHud.Toast(var2, var3, var1.authorRank, var1.authorUnit, var1.authorCommander, var1.authorSide, var1.text)
               );
            } catch (Throwable var5) {
            }
         }
      }
   }

   private static void readBlocks(FriendlyByteBuf var0) {
      BLOCKED.clear();
      int var1 = var0.readVarInt();

      for (int var2 = 0; var2 < var1; var2++) {
         BLOCKED.add(new MessengerState.Blocked(var0.readInt(), var0.readUtf(40)));
      }
   }

   static List<MessengerState.Chat> sorted() {
      ArrayList var0 = new ArrayList();
      ArrayList<MessengerState.Chat> var1 = new ArrayList<>();

      for (MessengerState.Chat var3 : CHATS.values()) {
         (var3.pinned ? var0 : var1).add(var3);
      }

      ((List<MessengerState.Chat>)var0).sort((var0x, var1x) -> Integer.compare(var0x.type, var1x.type));
      var1.sort((var0x, var1x) -> Long.compare(var1x.lastTs, var0x.lastTs));
      var0.addAll(var1);
      return var0;
   }

   record Blocked(int id, String name) {
   }

   static final class Chat {
      long id;
      int type;
      String title = "";
      String subtitle = "";
      int avatarKind;
      int avatarKey;
      int avatarVer;
      int peerId;
      int members;
      boolean peerOnline;
      boolean pinned;
      boolean lastMine;
      boolean lastRead;
      String lastText = "";
      long lastTs;
      int unread;
      final List<MessengerState.Msg> msgs = new ArrayList<>();
      boolean loaded;
      boolean hasMore;
      long peerRead;
      final Map<Integer, String> tags = new HashMap<>();
   }

   static final class GroupInfo {
      long chat;
      String title = "";
      int avatarVer;
      int level;
      boolean mod;
      String link = "";
      final List<MessengerState.Member> members = new ArrayList<>();

      boolean owner() {
         return this.level == 2;
      }

      boolean manage() {
         return this.mod || this.level >= 1;
      }

      boolean boss() {
         return this.mod || this.level == 2;
      }
   }

   record GroupRow(long chat, String title, int avatarVer, String owner, int members) {
   }

   record Member(MessengerState.Person person, int role) {
      boolean owner() {
         return this.role == 2;
      }

      boolean admin() {
         return this.role == 1;
      }
   }

   static final class Msg {
      long id;
      int fromId;
      String text;
      long ts;
      long edited;
      boolean important;
      String authorName = "";
      int authorRank = -1;
      int authorUnit;
      int authorSide;
      boolean authorCommander;
   }

   record Person(int id, String name, int avatarVer, boolean online) {
   }

   record SearchResult(boolean found, MessengerState.Person person, String mcName, boolean self) {
   }

   record VirtualMembers(long chat, String title, int online, List<MessengerState.Person> people) {
   }
}
