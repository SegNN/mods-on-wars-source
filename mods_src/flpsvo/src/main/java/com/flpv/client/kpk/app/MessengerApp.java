package com.flpv.client.kpk.app;

import com.flpv.client.gui.economy.PixelIcons;
import com.flpv.client.hud.BattleHud;
import com.flpv.client.kpk.AppWindow;
import com.flpv.client.kpk.TabletHomeData;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

public final class MessengerApp extends AppWindow {
   private static final String APP = "msg";
   private static final int OP_OPEN = 1;
   private static final int OP_CLOSE = 2;
   private static final int OP_OPEN_CHAT = 3;
   private static final int OP_SEND = 4;
   private static final int OP_EDIT = 5;
   private static final int OP_DELETE = 6;
   private static final int OP_READ = 7;
   private static final int OP_SEARCH = 8;
   private static final int OP_START_PRIVATE = 9;
   private static final int OP_CREATE_GROUP = 10;
   private static final int OP_JOIN = 11;
   private static final int OP_LEAVE = 12;
   private static final int OP_GROUP_INFO = 13;
   private static final int OP_RESET_LINK = 14;
   private static final int OP_KICK = 15;
   private static final int OP_GROUP_TITLE = 16;
   private static final int OP_GROUP_AVATAR = 17;
   private static final int OP_SET_NICK = 18;
   private static final int OP_SET_AVATAR = 19;
   private static final int OP_BLOCK = 20;
   private static final int OP_DELETE_CHAT = 21;
   private static final int OP_REFRESH = 24;
   private static final int OP_PROMOTE = 26;
   private static final int OP_GROUPS_LIST = 27;
   private static final int OP_MEMBERS = 28;
   private static final int OP_MUTE = 29;
   private static final int BG_LEFT = -15265008;
   private static final int BG_CHAT = -15856630;
   private static final int BG_FIELD = -14936044;
   private static final int SELECT = -14015977;
   private static final int HOVER = -14607595;
   private static final int LINE = -13423838;
   private static final int LINE_HI = -10793409;
   private static final int HEAD = -15791094;
   private static final int MINE = -13424358;
   private static final int THEIRS = -14936044;
   private static final int TEXT = -1055018;
   private static final int GRAY = -6056318;
   private static final int QUIET = -8227222;
   private static final int BLUE = -998837;
   private static final int BLUE_BTN = -2307672;
   private static final int GREEN = -7552913;
   private static final int RED = -2070182;
   private static final int PANEL = -15265008;
   private static final int DIM = -1275068416;
   private static final int ORANGE = -998837;
   private static final long BOT_CHAT = -9223372036854775801L;
   private static final int BOT_GOLD = -998837;
   private static final int BOT_GREEN = -7552913;
   private static final int[] NAME_COLORS = new int[]{-3569038, -7100052, -2903446, -8413264, -5992008, -4158824, -8411234};
   private static final Pattern LINK = Pattern.compile("flpv://join/([A-Za-z0-9]{6,16})");
   private static final DateTimeFormatter HM = DateTimeFormatter.ofPattern("HH:mm");
   private static final DateTimeFormatter DM = DateTimeFormatter.ofPattern("dd.MM");
   private static final DateTimeFormatter DMY = DateTimeFormatter.ofPattern("dd.MM.yyyy");
   private boolean importantOn;
   private final AppWindow.Field search = new AppWindow.Field("Имя или ID", 40);
   private final AppWindow.Field input = new AppWindow.Field("Сообщение", 500);
   private final AppWindow.Field idField = new AppWindow.Field("ID игрока (8 цифр)", 8);
   private final AppWindow.Field groupTitle = new AppWindow.Field("Название группы", 32);
   private final AppWindow.Field linkField = new AppWindow.Field("flpv://join/...", 80);
   private final AppWindow.Field nickField = new AppWindow.Field("Свой ник (от 2 символов)", 20);
   private final AppWindow.Field renameField = new AppWindow.Field("Название группы", 32);
   private final AppWindow.Field urlField = new AppWindow.Field("https://... ссылка на картинку", 300);
   private MessengerApp.AvatarTarget avatarTarget = MessengerApp.AvatarTarget.PROFILE;
   private MessengerApp.Pop below = MessengerApp.Pop.NONE;
   private long openChat;
   private float listScroll;
   private float chatScroll;
   private float popScroll;
   private MessengerApp.Pop pop = MessengerApp.Pop.NONE;
   private long editingId;
   private MessengerState.Msg menuMsg;
   private float menuX;
   private float menuY;
   private long lastReadSent;
   private long lastReadAt;
   private float refreshIn = 15.0F;
   private int waitPeer;
   private int lastSearchedId;
   private byte[] groupAvatar;
   private ResourceLocation groupPreview;
   private String confirmText = "";
   private Runnable confirmAction;
   private final Map<Long, MessengerApp.Layout> layouts = new HashMap<>();
   private float layoutWidth;
   private long loadingOlderFor;
   private Set<Long> groupsBefore;
   private float botPoll;
   private int botSeen;
   private boolean botConfirm;
   private static final MessengerState.Chat[] LAST = new MessengerState.Chat[3];
   private static long wanted;
   private final Map<Long, Long> lastSent = new HashMap<>();

   private static ResourceLocation icon(String var0) {
      return new ResourceLocation("flpv", "textures/gui/kpk_app/" + var0 + ".png");
   }

   private boolean mayAnnounce(MessengerState.Chat var1) {
      return var1 != null && (var1.type == 3 && (MessengerState.myLeader || MessengerState.myCommander) || var1.type == 4 && MessengerState.myCommander);
   }

   public MessengerApp(Runnable var1) {
      super(var1);
      this.sheet(true);
      MessengerState.reset();
      MessengerState.windowOpen = true;
      AvatarCache.clear();
      AppsClient.send("msg", 1);
      this.input.onEnter = this::sendInput;
      this.input.player = true;
      this.search.onEnter = this::searchEnter;
      this.idField.numeric = true;
      this.idField.onEnter = this::searchPrivate;
      this.groupTitle.onEnter = this::createGroup;
      this.linkField.onEnter = this::joinByLink;
      this.nickField.onEnter = this::saveNick;
      this.renameField.onEnter = this::renameGroup;
      this.urlField.onEnter = this::avatarFromUrl;
      DarknetBot.greet();
      DarknetBot.ask();
   }

   public static int threadsVersion() {
      return MessengerState.version;
   }

   public static void openThread(long var0) {
      wanted = var0;
   }

   public static void lastThreads(TabletHomeData var0) {
      Arrays.fill(LAST, null);

      for (MessengerState.Chat var2 : MessengerState.CHATS.values()) {
         if (var2.lastTs > 0L) {
            for (int var3 = 0; var3 < LAST.length; var3++) {
               if (LAST[var3] == null || LAST[var3].lastTs < var2.lastTs) {
                  System.arraycopy(LAST, var3, LAST, var3 + 1, LAST.length - 1 - var3);
                  LAST[var3] = var2;
                  break;
               }
            }
         }
      }

      var0.chatsKnown = MessengerState.snapshotKnown;
      var0.chats = 0;

      for (MessengerState.Chat var4 : LAST) {
         if (var4 == null) {
            break;
         }

         int var5 = var0.chats++;
         var0.chat[var5] = var4.id;
         int var6 = var4.type == 3 ? var4.subtitle.indexOf(": ") : -1;
         var0.who[var5] = var6 > 0 ? var4.subtitle.substring(var6 + 2) : (var4.type == 4 ? BattleHud.sentence(var4.title) : var4.title);
         var0.said[var5] = var4.lastText;
         LocalDate var7 = Instant.ofEpochMilli(var4.lastTs).atZone(ZoneId.systemDefault()).toLocalDate();
         LocalDate var8 = LocalDate.now();
         var0.when[var5] = var7.equals(var8) ? hm(var4.lastTs) : (var7.equals(var8.minusDays(1L)) ? "Вчера" : var7.format(DM));
         var0.fresh[var5] = MessengerState.muted(var4.id) ? 0 : var4.unread;
      }
   }

   @Override
   protected float fieldSize(AppWindow.Field var1) {
      return 15.0F;
   }

   @Override
   protected void onClosed() {
      MessengerState.windowOpen = false;
      wanted = 0L;
      AppsClient.send("msg", 2);
   }

   @Override
   public void filesDropped(List<Path> var1) {
      if (!var1.isEmpty()) {
         MessengerState.GroupInfo var2 = MessengerState.groupInfo;
         if (this.pop == MessengerApp.Pop.PROFILE) {
            this.avatarTarget = MessengerApp.AvatarTarget.PROFILE;
         } else if (this.pop == MessengerApp.Pop.NEW_GROUP) {
            this.avatarTarget = MessengerApp.AvatarTarget.NEW_GROUP;
         } else if (this.pop == MessengerApp.Pop.GROUP_INFO && var2 != null && var2.manage()) {
            this.avatarTarget = MessengerApp.AvatarTarget.GROUP;
         } else if (this.pop != MessengerApp.Pop.AVATAR) {
            return;
         }

         AvatarPicker.drop((Path)var1.get(0), this::applyAvatar, this::say);
      }
   }

   private void say(String var1) {
      MessengerState.toast = var1;
      MessengerState.toastAt = System.currentTimeMillis();
   }

   private void applyAvatar(byte[] var1) {
      switch (this.avatarTarget) {
         case NEW_GROUP:
            this.groupAvatar = var1;
            this.groupPreview = AvatarCache.preview(var1);
            break;
         case PROFILE:
            AppsClient.send("msg", 19, var1x -> var1x.writeByteArray(var1));
            break;
         case GROUP:
            if (MessengerState.groupInfo != null) {
               long var2 = MessengerState.groupInfo.chat;
               AppsClient.send("msg", 17, var3 -> {
                  var3.writeLong(var2);
                  var3.writeByteArray(var1);
               });
            }
      }

      this.say("Аватарка отправлена");
      if (this.pop == MessengerApp.Pop.AVATAR) {
         this.closePop();
      }
   }

   private void removeAvatar() {
      switch (this.avatarTarget) {
         case NEW_GROUP:
            this.groupAvatar = null;
            this.groupPreview = null;
            break;
         case PROFILE:
            AppsClient.send("msg", 19, var0 -> var0.writeByteArray(new byte[0]));
            break;
         case GROUP:
            if (MessengerState.groupInfo != null) {
               long var1 = MessengerState.groupInfo.chat;
               AppsClient.send("msg", 17, var2 -> {
                  var2.writeLong(var1);
                  var2.writeByteArray(new byte[0]);
               });
            }
      }

      if (this.pop == MessengerApp.Pop.AVATAR) {
         this.closePop();
      }
   }

   private void openAvatarPopup(MessengerApp.AvatarTarget var1) {
      this.avatarTarget = var1;
      this.openOver(MessengerApp.Pop.AVATAR);
      this.urlField.clear();
   }

   private void avatarFromFile() {
      AvatarPicker.pick(this::applyAvatar, this::say);
   }

   private void avatarFromClipboard() {
      AvatarPicker.clipboard(this::applyAvatar, this::say);
   }

   private void avatarFromUrl() {
      String var1 = this.urlField.text.strip();
      if (var1.isEmpty()) {
         this.say("Вставьте ссылку на картинку");
      } else {
         AvatarPicker.url(var1, this::applyAvatar, this::say);
      }
   }

   private MessengerState.Chat current() {
      return MessengerState.CHATS.get(this.openChat);
   }

   private void select(long var1) {
      if (var1 == -9223372036854775801L) {
         this.openChat = var1;
         this.chatScroll = 0.0F;
         this.botConfirm = false;
         DarknetBot.read();
         DarknetBot.ask();
      } else {
         this.openChat = var1;
         this.chatScroll = 0.0F;
         this.editingId = 0L;
         this.input.clear();
         this.layouts.clear();
         this.lastReadSent = 0L;
         MessengerState.Chat var3 = this.current();
         if (var3 != null && !var3.loaded) {
            AppsClient.send("msg", 3, var2 -> {
               var2.writeLong(var1);
               var2.writeLong(0L);
            });
         }

         this.focus(this.input);
      }
   }

   @Override
   protected void update(float var1) {
      AvatarCache.pump();
      if (wanted != 0L && MessengerState.CHATS.containsKey(wanted)) {
         long var2 = wanted;
         wanted = 0L;
         this.select(var2);
      }

      if (this.openChat == -9223372036854775801L) {
         DarknetBot.read();
         this.botPoll -= var1;
         if (this.botPoll <= 0.0F) {
            this.botPoll = 4.0F;
            DarknetBot.ask();
         }
      }

      this.refreshIn -= var1;
      if (this.refreshIn <= 0.0F) {
         this.refreshIn = 15.0F;
         AppsClient.send("msg", 24);
      }

      if (this.waitPeer != 0) {
         for (MessengerState.Chat var3 : MessengerState.CHATS.values()) {
            if (var3.peerId == this.waitPeer && var3.type == 1) {
               this.waitPeer = 0;
               this.pop = MessengerApp.Pop.NONE;
               this.select(var3.id);
               break;
            }
         }
      }

      if (this.groupsBefore != null) {
         for (MessengerState.Chat var10 : MessengerState.CHATS.values()) {
            if (var10.type == 2 && !this.groupsBefore.contains(var10.id)) {
               this.groupsBefore = null;
               this.select(var10.id);
               break;
            }
         }
      }

      MessengerState.Chat var9 = this.current();
      if (var9 == null && this.openChat != 0L && this.openChat != -9223372036854775801L && MessengerState.snapshotKnown) {
         this.openChat = 0L;
      }

      if (var9 != null && var9.loaded && !var9.msgs.isEmpty()) {
         long var11 = var9.msgs.get(var9.msgs.size() - 1).id;
         long var5 = System.currentTimeMillis();
         if (var11 > this.lastReadSent && var5 - this.lastReadAt > 400L && Minecraft.getInstance().isWindowActive()) {
            this.lastReadSent = var11;
            this.lastReadAt = var5;
            var9.unread = 0;
            AppsClient.send("msg", 7, var3x -> {
               var3x.writeLong(var9.id);
               var3x.writeLong(var11);
            });
         }
      }
   }

   private void searchEnter() {
      String var1 = this.search.text.trim();
      if (var1.length() == 8 && var1.chars().allMatch(Character::isDigit)) {
         this.idField.set(var1);
         this.pop = MessengerApp.Pop.NEW_PRIVATE;
         this.searchPrivate();
      }
   }

   private void searchPrivate() {
      if (this.idField.text.length() == 8) {
         int var1 = Integer.parseInt(this.idField.text);
         this.lastSearchedId = var1;
         MessengerState.search = null;
         AppsClient.send("msg", 8, var1x -> var1x.writeInt(var1));
      }
   }

   private static long cooldownMs(MessengerState.Chat var0) {
      return var0.type == 3 ? 4000L : (var0.type == 4 ? 2000L : 0L);
   }

   private long cooldownLeft(MessengerState.Chat var1) {
      long var2 = cooldownMs(var1);
      return var2 != 0L && !MessengerState.myMod ? Math.max(0L, this.lastSent.getOrDefault(var1.id, 0L) + var2 - System.currentTimeMillis()) : 0L;
   }

   private void sendInput() {
      String var1 = this.input.text.strip();
      MessengerState.Chat var2 = this.current();
      if (var2 != null && !var1.isEmpty()) {
         if (this.editingId == 0L && this.cooldownLeft(var2) > 0L) {
            this.say("Подождите " + (this.cooldownLeft(var2) + 999L) / 1000L + " с: в этом чате одно сообщение в " + cooldownMs(var2) / 1000L + " с");
         } else {
            if (this.editingId == 0L && cooldownMs(var2) > 0L) {
               this.lastSent.put(var2.id, System.currentTimeMillis());
            }

            if (this.editingId != 0L) {
               long var3 = this.editingId;
               AppsClient.send("msg", 5, var4 -> {
                  var4.writeLong(var2.id);
                  var4.writeLong(var3);
                  var4.writeUtf(var1, 1500);
               });
               this.editingId = 0L;
            } else {
               boolean var5 = this.importantOn && this.mayAnnounce(var2);
               AppsClient.send("msg", 4, var3x -> {
                  var3x.writeLong(var2.id);
                  var3x.writeUtf(var1, 1500);
                  var3x.writeBoolean(var5);
               });
               this.importantOn = false;
            }

            this.input.clear();
            this.chatScroll = 0.0F;
            this.focus(this.input);
         }
      }
   }

   private void createGroup() {
      String var1 = this.groupTitle.text.strip();
      if (var1.length() < 2) {
         this.say("Название группы: от 2 символов");
      } else {
         byte[] var2 = this.groupAvatar == null ? new byte[0] : this.groupAvatar;
         this.groupsBefore = new HashSet<>();

         for (MessengerState.Chat var4 : MessengerState.CHATS.values()) {
            if (var4.type == 2) {
               this.groupsBefore.add(var4.id);
            }
         }

         AppsClient.send("msg", 10, var2x -> {
            var2x.writeUtf(var1, 100);
            var2x.writeByteArray(var2);
         });
         this.groupTitle.clear();
         this.groupAvatar = null;
         this.groupPreview = null;
         this.pop = MessengerApp.Pop.NONE;
      }
   }

   private void joinByLink() {
      String var1 = this.linkField.text.strip();
      if (var1.length() >= 6) {
         AppsClient.send("msg", 11, var1x -> var1x.writeUtf(var1, 120));
         this.linkField.clear();
         this.pop = MessengerApp.Pop.NONE;
      }
   }

   private void saveNick() {
      AppsClient.send("msg", 18, var1 -> var1.writeUtf(this.nickField.text.strip(), 100));
   }

   private void renameGroup() {
      MessengerState.GroupInfo var1 = MessengerState.groupInfo;
      if (var1 != null && this.renameField.text.strip().length() >= 2) {
         AppsClient.send("msg", 16, var2 -> {
            var2.writeLong(var1.chat);
            var2.writeUtf(this.renameField.text.strip(), 100);
         });
      }
   }

   private void openOver(MessengerApp.Pop var1) {
      MessengerApp.Pop var2 = this.pop;
      this.openPop(var1);
      this.below = var2;
   }

   private void openPop(MessengerApp.Pop var1) {
      this.pop = var1;
      this.below = MessengerApp.Pop.NONE;
      this.popScroll = 0.0F;
      this.focus(null);
      if (var1 == MessengerApp.Pop.NEW_PRIVATE) {
         this.idField.clear();
         MessengerState.search = null;
         this.focus(this.idField);
      } else if (var1 == MessengerApp.Pop.NEW_GROUP) {
         this.groupTitle.clear();
         this.groupAvatar = null;
         this.groupPreview = null;
         this.focus(this.groupTitle);
      } else if (var1 == MessengerApp.Pop.JOIN) {
         this.linkField.clear();
         this.focus(this.linkField);
      } else if (var1 == MessengerApp.Pop.PROFILE) {
         this.nickField.set(MessengerState.myNick);
         this.focus(null);
      }
   }

   private void closePop() {
      this.menuMsg = null;
      if (this.below != MessengerApp.Pop.NONE) {
         this.pop = this.below;
         this.below = MessengerApp.Pop.NONE;
         this.focus(null);
      } else {
         this.pop = MessengerApp.Pop.NONE;
         this.focus(this.openChat != 0L ? this.input : null);
      }
   }

   @Override
   protected boolean backInApp() {
      if (this.pop != MessengerApp.Pop.NONE) {
         this.closePop();
         return true;
      } else if (this.editingId != 0L) {
         this.editingId = 0L;
         this.input.clear();
         return true;
      } else {
         return false;
      }
   }

   private void confirm(String var1, Runnable var2) {
      this.confirmText = var1;
      this.confirmAction = var2;
      this.below = this.pop == MessengerApp.Pop.GROUP_INFO ? MessengerApp.Pop.GROUP_INFO : MessengerApp.Pop.NONE;
      this.pop = MessengerApp.Pop.CONFIRM;
      this.focus(null);
   }

   @Override
   protected float designHeight() {
      return 720.0F;
   }

   private void box(float var1, float var2, float var3, float var4) {
      this.fill(var1, var2, var3, var4, -15265008);
      this.outline(var1, var2, var3, var4, 1.0F, -10793409);
   }

   private float note(String var1, float var2, float var3, float var4, float var5, int var6, int var7) {
      float var8 = var5 * 1.5F;

      for (String var10 : this.wrap(var1, var5, var4)) {
         this.textMid(var10, var7 == 1 ? var2 + var4 / 2.0F : var2, var3 + var8 / 2.0F, var5, var6, var7 == 1 ? 1 : 0);
         var3 += var8;
      }

      return var3;
   }

   private static String hm(long var0) {
      ZonedDateTime var2 = Instant.ofEpochMilli(var0).atZone(ZoneId.systemDefault());
      return var2.toLocalDate().equals(LocalDate.now()) ? HM.format(var2) : DM.format(var2);
   }

   private void avatar(int var1, int var2, int var3, String var4, float var5, float var6, float var7, boolean var8, boolean var9) {
      if (var9) {
         this.fill(var5, var6, var5 + var7, var6 + var7, -14410474);
         this.outline(var5, var6, var5 + var7, var6 + var7, 1.0F, -10793409);
         float var10 = var7 * 0.56F / 16.0F;
         this.pixelArt(PixelIcons.of("shield"), var5 + var7 / 2.0F - var10 * 8.0F, var6 + var7 / 2.0F - var10 * 8.0F, var10, -2307672);
      } else {
         ResourceLocation var13 = AvatarCache.get(var1, var2, var3);
         if (var13 != null) {
            this.tex(var13, var5, var6, var5 + var7, var6 + var7, -1);
         } else {
            int var11 = NAME_COLORS[Math.floorMod(var2 * 31 + var1, NAME_COLORS.length)];
            this.fill(var5, var6, var5 + var7, var6 + var7, var11);
            String var12 = var4 != null && !var4.isEmpty() ? var4.substring(0, 1).toUpperCase(Locale.ROOT) : "?";
            this.textMid(var12, var5 + var7 / 2.0F, var6 + var7 / 2.0F, var7 * 0.5F, -15068147, 1);
         }
      }

      if (var8) {
         float var14 = Math.max(8.0F, var7 * 0.24F);
         this.fill(var5 + var7 - var14 + 2.0F, var6 + var7 - var14 + 2.0F, var5 + var7 + 4.0F, var6 + var7 + 4.0F, -15265008);
         this.fill(var5 + var7 - var14 + 4.0F, var6 + var7 - var14 + 4.0F, var5 + var7 + 2.0F, var6 + var7 + 2.0F, -7552913);
      }
   }

   private void checks(float var1, float var2, boolean var3, int var4) {
      this.tex(icon(var3 ? "msg_check2" : "msg_check1"), var1 - 16.0F, var2, var1, var2 + 14.0F, var4);
   }

   @Override
   protected void draw() {
      this.setModal(this.pop != MessengerApp.Pop.NONE);
      this.baseLayer();
      float var1 = Math.max(360.0F, Math.min(460.0F, this.W * 0.325F));
      this.fill(0.0F, 0.0F, this.W, this.H, -15856630);
      this.drawList(var1);
      this.drawChat(var1);
      this.answerLine(MessengerState.toast, true, System.currentTimeMillis() - MessengerState.toastAt, (var1 + this.W) / 2.0F, this.W - var1 - 40.0F);
      if (this.pop != MessengerApp.Pop.NONE) {
         this.popupLayer();
         this.drawPopup(var1);
      }
   }

   private void drawList(float var1) {
      this.fill(0.0F, 0.0F, var1, this.H, -15265008);
      this.fill(0.0F, 0.0F, var1, 62.0F, -15791094);
      this.fill(var1, 0.0F, var1 + 1.0F, this.H, -13423838);
      float var2 = 16.0F;
      float var3 = 11.0F;
      boolean var4 = this.click(var2, var3, var2 + 40.0F, var3 + 40.0F, () -> this.openPop(MessengerApp.Pop.PROFILE));
      this.avatar(
         0,
         MessengerState.myId,
         MessengerState.myAvatarVer,
         MessengerState.myNick.isEmpty() ? MessengerState.myName : MessengerState.myNick,
         var2,
         var3,
         40.0F,
         false,
         false
      );
      if (var4) {
         this.outline(var2 - 2.0F, var3 - 2.0F, var2 + 42.0F, var3 + 42.0F, 2.0F, -998837);
      }

      this.mark("profile", var2, var3, var2 + 40.0F, var3 + 40.0F);
      this.field(this.search, 70.0F, 11.0F, var1 - 16.0F, 51.0F, 16.0F, -1055018, -6056318, -14936044, -14936044, -2307672);
      this.mark("search", 70.0F, 11.0F, var1 - 16.0F, 51.0F);
      if (this.search.text.isEmpty()) {
         this.tex(icon("msg_search"), var1 - 44.0F, 21.0F, var1 - 24.0F, 41.0F, -6056318);
      }

      String var5 = this.search.text.strip().toLowerCase(Locale.ROOT);
      ArrayList var6 = new ArrayList();

      for (MessengerState.Chat var8 : MessengerState.sorted()) {
         if (var5.isEmpty() || var8.title.toLowerCase(Locale.ROOT).contains(var5) || var8.peerId != 0 && Integer.toString(var8.peerId).contains(var5)) {
            var6.add(var8);
         }
      }

      boolean var27 = var5.length() == 8 && var5.chars().allMatch(Character::isDigit);
      boolean var28 = var5.isEmpty() || "dark market".contains(var5) || "даркнет".contains(var5);
      float var9 = 62.0F;
      float var10 = 64.0F;
      float var11 = this.H;
      int var12 = var6.size() + (var27 ? 1 : 0) + (var28 ? 1 : 0);
      float var13 = var12 * var10 + 76.0F;
      float var14 = Math.max(0.0F, var13 - (var11 - var9));
      if (var12 * var10 <= var11 - var9 - 76.0F) {
         var14 = 0.0F;
      }

      this.listScroll = Math.max(0.0F, Math.min(var14, this.listScroll));
      this.wheel(0.0F, var9, var1, var11, var2x -> this.listScroll -= var2x * var10);
      this.clip(0.0F, var9, var1, var11);
      int var15 = 0;
      if (var27) {
         float var16 = var9 + var15 * var10 - this.listScroll;
         boolean var17 = this.click(0.0F, var16, var1, var16 + var10, () -> {
            this.idField.set(this.search.text.strip());
            this.openPop(MessengerApp.Pop.NEW_PRIVATE);
            this.idField.set(this.search.text.strip());
            this.searchPrivate();
         });
         if (var17) {
            this.fill(0.0F, var16, var1, var16 + var10, -14607595);
         }

         this.textMid("Найти игрока с ID " + var5, 16.0F, var16 + var10 / 2.0F, 17.0F, -998837, 0);
         var15++;
      }

      if (var28) {
         float var29 = var9 + var15 * var10 - this.listScroll;
         var15++;
         this.botRow(var29, var1, var10);
      }

      for (MessengerState.Chat var32 : (List<MessengerState.Chat>)var6) {
         float var18 = var9 + var15 * var10 - this.listScroll;
         var15++;
         if (!(var18 + var10 < var9) && !(var18 > var11)) {
            boolean var19 = var32.id == this.openChat;
            boolean var20 = this.click(0.0F, var18, var1, var18 + var10, () -> this.select(var32.id));
            this.rowBack(var18, var1, var10, var19, var20);
            this.avatar(var32.avatarKind, var32.avatarKey, var32.avatarVer, var32.title, 16.0F, var18 + 10.0F, 44.0F, var32.peerOnline, var32.pinned);
            float var21 = var1 - 14.0F;
            boolean var22 = MessengerState.muted(var32.id);
            float var23 = 0.0F;
            if (var32.pinned) {
               this.tex(icon("msg_pin"), var21 - 16.0F, var18 + 13.0F, var21, var18 + 29.0F, -8227222);
               var23 = 22.0F;
            } else if (var32.unread > 0 && !var19) {
               var23 = this.unread(var32.unread, var21, var18 + 21.0F, var22) + 6.0F;
            }

            if (var22) {
               this.mutedIcon(var21 - var23 - 18.0F, var18 + 12.0F, 2.0F, -8227222);
               var23 += 24.0F;
            }

            String var24 = var32.lastTs > 0L ? hm(var32.lastTs) : "";
            float var25 = 0.0F;
            if (!var24.isEmpty()) {
               this.textMid(var24, var21, var18 + 44.0F, 14.0F, var19 ? -1055018 : -8227222, 2);
               var25 = this.tw(var24, 14.0F) + 10.0F;
               if (var32.lastMine) {
                  this.checks(var21 - var25 + 4.0F, var18 + 37.0F, var32.lastRead, -6056318);
                  var25 += 20.0F;
               }
            }

            this.textMid(this.fit(var32.title, 17.0F, var21 - 74.0F - var23), 74.0F, var18 + 21.0F, 17.0F, -1055018, 0);
            String var26 = var32.lastText.isEmpty() ? var32.subtitle : var32.lastText;
            if (var32.lastText.isEmpty()) {
               this.textMid(this.fit(var26, 14.0F, var21 - 74.0F - var25), 74.0F, var18 + 44.0F, 14.0F, -6056318, 0);
            } else {
               this.ptext(this.pfit(var26, 14.0F, var21 - 74.0F - var25), 74.0F, var18 + 36.0F, 14.0F, -6056318, 0);
            }

            this.mark("chat:" + var32.type + ":" + var32.id, 0.0F, var18, var1, var18 + var10);
         }
      }

      this.unclip();
      if (MessengerState.CHATS.isEmpty()) {
         this.textMid(MessengerState.snapshotKnown ? "Чатов пока нет" : "Загрузка…", var1 / 2.0F, var9 + 68.0F + (var28 ? var10 : 0.0F), 16.0F, -6056318, 1);
      }

      this.scroller(var1 - 4.0F, var9 + 2.0F, var11 - 2.0F, var11 - var9, var13, var14 <= 0.0F ? 0.0F : this.listScroll / var14);
      float var31 = var1 - 66.0F;
      float var33 = this.H - 66.0F;
      boolean var34 = this.click(var31, var33, var31 + 50.0F, var33 + 50.0F, () -> this.openPop(MessengerApp.Pop.NEW_MENU));
      this.fill(var31 - 6.0F, var33 - 6.0F, var31 + 56.0F, var33 + 56.0F, -15265008);
      this.fill(var31, var33, var31 + 50.0F, var33 + 50.0F, var34 ? -12766686 : -13424358);
      this.outline(var31, var33, var31 + 50.0F, var33 + 50.0F, 1.0F, var34 ? -990520 : -4217476);
      this.fill(var31 + 15.0F, var33 + 23.0F, var31 + 35.0F, var33 + 27.0F, -990520);
      this.fill(var31 + 23.0F, var33 + 15.0F, var31 + 27.0F, var33 + 35.0F, -990520);
      this.mark("newchat", var31, var33, var31 + 50.0F, var33 + 50.0F);
   }

   private void rowBack(float var1, float var2, float var3, boolean var4, boolean var5) {
      if (var4 || var5) {
         this.fill(0.0F, var1, var2, var1 + var3, var4 ? -14015977 : -14607595);
      }

      this.fill(0.0F, var1 + var3 - 1.0F, var2, var1 + var3, -14410216);
      if (var4) {
         this.fill(0.0F, var1, 3.0F, var1 + var3, -998837);
      }
   }

   private float unread(int var1, float var2, float var3, boolean var4) {
      String var5 = var1 > 99 ? "99+" : Integer.toString(var1);
      float var6 = Math.max(24.0F, this.tw(var5, 14.0F) + 12.0F);
      this.fill(var2 - var6, var3 - 11.0F, var2, var3 + 11.0F, var4 ? -13424358 : -2307672);
      this.textMid(var5, var2 - var6 / 2.0F, var3, 14.0F, var4 ? -6056318 : -15068147, 1);
      return var6;
   }

   private void drawChat(float var1) {
      float var2 = var1 + 2.0F;
      if (this.openChat == -9223372036854775801L) {
         this.drawBot(var2);
      } else {
         MessengerState.Chat var3 = this.current();
         if (var3 == null) {
            this.chatHead(var2);
            this.textMid("Выберите чат слева", (var2 + this.W) / 2.0F, this.H / 2.0F, 18.0F, -6056318, 1);
         } else {
            this.chatHead(var2);
            this.avatar(var3.avatarKind, var3.avatarKey, var3.avatarVer, var3.title, var2 + 18.0F, 11.0F, 40.0F, false, var3.pinned);
            this.textMid(this.fit(var3.title, 20.0F, this.W - var2 - 140.0F), var2 + 72.0F, 21.0F, 20.0F, -1055018, 0);
            int var5 = -6056318;
            String var4;
            if (var3.type == 1) {
               var4 = var3.peerOnline ? "в сети" : "был(а) недавно";
               if (var3.peerOnline) {
                  var5 = -7552913;
               }
            } else {
               var4 = var3.type == 2 ? "участников: " + var3.members : var3.subtitle;
            }

            if (MessengerState.muted(var3.id)) {
               this.mutedIcon(var2 + 72.0F, 37.0F, 1.6F, -6056318);
               this.textMid(var4 + ", без звука", var2 + 72.0F + 20.0F, 44.0F, 14.0F, var5, 0);
            } else {
               this.textMid(var4, var2 + 72.0F, 44.0F, 14.0F, var5, 0);
            }

            float var6 = this.W - 52.0F;
            float var7 = 13.0F;
            boolean var8 = this.click(var6, var7, var6 + 36.0F, var7 + 36.0F, () -> this.openPop(MessengerApp.Pop.CHAT_MENU));
            if (var8) {
               this.fill(var6, var7, var6 + 36.0F, var7 + 36.0F, -14607595);
            }

            for (int var9 = 0; var9 < 3; var9++) {
               this.fill(var6 + 16.0F, var7 + 8.0F + var9 * 8, var6 + 20.0F, var7 + 12.0F + var9 * 8, var8 ? -1055018 : -6056318);
            }

            this.mark("chatmenu", var6, var7, var6 + 36.0F, var7 + 36.0F);
            var6 = 62.0F;
            var7 = this.H - 72.0F - (this.editingId != 0L ? 46 : 0);
            this.drawMessages(var3, var2, var6, var7);
            float var18 = this.H - 72.0F;
            if (this.editingId != 0L) {
               this.fill(var2, var18 - 46.0F, this.W, var18, -15265008);
               this.fill(var2, var18 - 46.0F, this.W, var18 - 45.0F, -13423838);
               this.fill(var2 + 14.0F, var18 - 38.0F, var2 + 17.0F, var18 - 6.0F, -998837);
               this.textMid("Правка сообщения", var2 + 28.0F, var18 - 31.0F, 14.0F, -998837, 0);
               MessengerState.Msg var19 = this.findMsg(var3, this.editingId);
               this.ptext(
                  this.pfit(var19 == null ? "" : var19.text.replace('\n', ' '), 14.0F, this.W - var2 - 140.0F), var2 + 28.0F, var18 - 22.0F, 14.0F, -6056318, 0
               );
               boolean var10 = this.click(this.W - 50.0F, var18 - 38.0F, this.W - 16.0F, var18 - 6.0F, () -> {
                  this.editingId = 0L;
                  this.input.clear();
               });
               this.line(this.W - 40.0F, var18 - 29.0F, this.W - 26.0F, var18 - 15.0F, 2.0F, var10 ? -1055018 : -6056318);
               this.line(this.W - 40.0F, var18 - 15.0F, this.W - 26.0F, var18 - 29.0F, 2.0F, var10 ? -1055018 : -6056318);
            }

            this.fill(var2, var18, this.W, this.H, -15265008);
            this.fill(var2, var18, this.W, var18 + 1.0F, -13423838);
            boolean var20 = var3.type == 1 && MessengerState.blocked(var3.peerId);
            if (var20) {
               this.textMid("Вы заблокировали этого игрока", var2 + 18.0F, var18 + 36.0F, 16.0F, -2070182, 0);
               this.button(
                  "Разблокировать",
                  this.W - 200.0F,
                  var18 + 15.0F,
                  this.W - 16.0F,
                  var18 + 57.0F,
                  -14936044,
                  -14607595,
                  -1055018,
                  16.0F,
                  () -> this.block(var3.peerId, false)
               );
            } else {
               boolean var21 = this.mayAnnounce(var3);
               float var11 = var21 ? this.W - 192.0F : this.W - 70.0F;
               if (var21) {
                  float var12 = this.W - 184.0F;
                  float var13 = this.W - 70.0F;
                  boolean var14 = this.click(var12, var18 + 14.0F, var13, var18 + 58.0F, () -> {
                     this.importantOn = !this.importantOn;
                     this.focus(this.input);
                  });
                  this.fill(var12, var18 + 14.0F, var13, var18 + 58.0F, this.importantOn ? -13756653 : (var14 ? -13686752 : -14870251));
                  this.outline(var12, var18 + 14.0F, var13, var18 + 58.0F, 1.0F, this.importantOn ? -2070182 : (var14 ? -4217476 : -12963544));
                  this.textMid(
                     this.importantOn ? "Важное" : "Обычное",
                     (var12 + var13) / 2.0F,
                     var18 + 36.0F,
                     16.0F,
                     this.importantOn ? -2070182 : (var14 ? -1055018 : -6056318),
                     1
                  );
                  this.mark("important", var12, var18 + 14.0F, var13, var18 + 58.0F);
               }

               this.field(this.input, var2 + 14.0F, var18 + 14.0F, var11, var18 + 58.0F, 16.0F, -1055018, -6056318, -14936044, -14936044, -2307672);
               this.mark("input", var2 + 14.0F, var18 + 14.0F, var11, var18 + 58.0F);
               long var22 = this.cooldownLeft(var3);
               if (var22 > 0L) {
                  this.textMid(String.format(Locale.ROOT, "ещё %.1f с", var22 / 1000.0), var11 - 12.0F, var18 + 36.0F, 14.0F, -998837, 2);
               }

               boolean var23 = this.click(this.W - 60.0F, var18 + 14.0F, this.W - 16.0F, var18 + 58.0F, this::sendInput);
               boolean var15 = !this.input.text.isBlank() && var22 <= 0L;
               this.fill(this.W - 60.0F, var18 + 14.0F, this.W - 16.0F, var18 + 58.0F, var15 ? (var23 ? -990520 : -2307672) : (var23 ? -13686752 : -14870251));
               if (!var15) {
                  this.outline(this.W - 60.0F, var18 + 14.0F, this.W - 16.0F, var18 + 58.0F, 1.0F, -12963544);
               }

               this.tex(icon("msg_send"), this.W - 50.0F, var18 + 24.0F, this.W - 26.0F, var18 + 48.0F, var15 ? -14410476 : -6056318);
               this.mark("send", this.W - 60.0F, var18 + 14.0F, this.W - 16.0F, var18 + 58.0F);
            }
         }
      }
   }

   private void chatHead(float var1) {
      this.fill(var1, 0.0F, this.W, 62.0F, -15791094);
      this.fill(0.0F, 61.0F, this.W, 62.0F, -13423838);
   }

   private static ResourceLocation botAvatar() {
      return icon("msg_darknet");
   }

   private void botRow(float var1, float var2, float var3) {
      boolean var4 = this.openChat == -9223372036854775801L;
      boolean var5 = this.click(0.0F, var1, var2, var1 + var3, () -> this.select(-9223372036854775801L));
      this.rowBack(var1, var2, var3, var4, var5);
      this.tex(botAvatar(), 16.0F, var1 + 10.0F, 60.0F, var1 + 54.0F, -1);
      float var6 = var2 - 14.0F;
      int var7 = var4 ? 0 : DarknetBot.unread();
      if (var7 > 0) {
         this.unread(var7, var6, var1 + 21.0F, false);
      }

      String var8 = DarknetBot.lastTime();
      if (!var8.isEmpty()) {
         this.textMid(var8, var6, var1 + 44.0F, 14.0F, var4 ? -1055018 : -8227222, 2);
      }

      this.textMid("Dark Market", 74.0F, var1 + 21.0F, 17.0F, -1055018, 0);
      this.textMid("бот", 74.0F + this.tw("Dark Market", 17.0F) + 9.0F, var1 + 22.0F, 14.0F, -8227222, 0);
      this.ptext(
         this.pfit(DarknetBot.lastLine(), 14.0F, var6 - 74.0F - (var8.isEmpty() ? 0.0F : this.tw(var8, 14.0F) + 10.0F)),
         74.0F,
         var1 + 36.0F,
         14.0F,
         -6056318,
         0
      );
      this.mark("chat:bot", 0.0F, var1, var2, var1 + var3);
   }

   private void drawBot(float var1) {
      this.chatHead(var1);
      this.tex(botAvatar(), var1 + 18.0F, 11.0F, var1 + 58.0F, 51.0F, -1);
      this.textMid("Dark Market", var1 + 72.0F, 21.0F, 20.0F, -1055018, 0);
      boolean var2 = DarknetBot.typing();
      this.textMid(var2 ? "печатает…" : "бот", var1 + 72.0F, 44.0F, 14.0F, var2 ? -998837 : -6056318, 0);
      this.headValue(String.valueOf(DarknetBot.have), "закладок с собой", DarknetBot.have > 0 ? -998837 : -6056318, this.W - 22.0F);
      float var3 = this.H - 72.0F;
      this.botMessages(var1, 62.0F, var3);
      this.fill(var1, var3, this.W, this.H, -15265008);
      this.fill(var1, var3, this.W, var3 + 1.0F, -13423838);
      float var4 = 8.0F;
      float var5 = var1 + 14.0F;
      float var6 = (this.W - var5 - 14.0F - var4 * (DarknetBot.KEYS.length - 1)) / DarknetBot.KEYS.length;

      for (int var7 = 0; var7 < DarknetBot.KEYS.length; var7++) {
         int var8 = var7;
         float var9 = var5 + var7 * (var6 + var4);
         this.button(DarknetBot.KEYS[var7], var9, var3 + 14.0F, var9 + var6, this.H - 14.0F, -14936044, -14607595, -1055018, 16.0F, () -> {
            this.botConfirm = false;
            DarknetBot.key(var8);
            this.botPoll = 0.3F;
         });
         this.mark("bot_key_" + var7, var9, var3 + 14.0F, var9 + var6, this.H - 14.0F);
      }
   }

   private float botTextW(float var1) {
      return Math.min((this.W - var1) * 0.62F, 600.0F) - 24.0F;
   }

   private float botBubbleW(DarknetBot.Msg var1, float var2) {
      if (var1.kind() != 0) {
         return this.botTextW(var2) + 24.0F;
      } else {
         float var3 = 0.0F;

         for (String var5 : this.pwrap(var1.text(), 15.0F, this.botTextW(var2))) {
            var3 = Math.max(var3, this.ptw(var5, 15.0F));
         }

         return Math.max(var3, this.tw(var1.time(), 13.0F) + 20.0F) + 24.0F;
      }
   }

   private float botBubbleH(DarknetBot.Msg var1, float var2) {
      return switch (var1.kind()) {
         case 1 -> 36 + Math.max(2, DarknetBot.BOARD.size()) * 24 + 22;
         case 2 -> DarknetBot.mine == null ? 82.0F : 162.0F;
         default -> 10 + this.pwrap(var1.text(), 15.0F, this.botTextW(var2)).size() * 20 + 22;
      };
   }

   private int botInlineRows(DarknetBot.Msg var1) {
      return switch (var1.kind()) {
         case 1 -> DarknetBot.BOARD.size();
         case 2 -> DarknetBot.mine == null ? 0 : 1;
         default -> 0;
      };
   }

   private void botMessages(float var1, float var2, float var3) {
      List var4 = DarknetBot.shown();
      if (var4.size() != this.botSeen) {
         this.botSeen = var4.size();
         this.chatScroll = 0.0F;
      }

      float var5 = 12.0F;
      float[] var6 = new float[var4.size()];

      for (int var7 = 0; var7 < var4.size(); var7++) {
         DarknetBot.Msg var8 = (DarknetBot.Msg)var4.get(var7);
         var6[var7] = this.botBubbleH(var8, var1) + this.botInlineRows(var8) * 42 + 10.0F;
         var5 += var6[var7];
      }

      float var11 = Math.max(0.0F, var5 - (var3 - var2));
      this.chatScroll = Math.max(0.0F, Math.min(var11, this.chatScroll));
      this.wheel(var1, var2, this.W, var3, var1x -> this.chatScroll += var1x * 70);
      this.clip(var1, var2, this.W, var3);
      float var12 = var3 + this.chatScroll - var5 + 12.0F;

      for (int var9 = 0; var9 < var4.size(); var9++) {
         float var10 = var12;
         var12 += var6[var9];
         if (!(var10 + var6[var9] < var2) && !(var10 > var3)) {
            this.botMessage((DarknetBot.Msg)var4.get(var9), var1, var10, var2, var3);
         }
      }

      this.unclip();
      if (this.chatScroll > 40.0F) {
         float var13 = this.W - 66.0F;
         float var14 = var3 - 50.0F;
         this.toEnd(var13, var14);
      }
   }

   private void botMessage(DarknetBot.Msg var1, float var2, float var3, float var4, float var5) {
      float var6 = this.botBubbleW(var1, var2);
      float var7 = this.botBubbleH(var1, var2);
      float var8 = var1.bot() ? var2 + 18.0F + 44.0F : this.W - 18.0F - var6;
      if (var1.bot()) {
         this.tex(botAvatar(), var2 + 14.0F, var3 + var7 - 34.0F, var2 + 48.0F, var3 + var7, -1);
      }

      this.bubble(var8, var3, var8 + var6, var3 + var7, !var1.bot());
      switch (var1.kind()) {
         case 1:
            this.botBoard(var8, var3 + 8.0F, var6, var3 + var7, var4, var5);
            break;
         case 2:
            this.botOrder(var8, var3 + 8.0F, var6, var3 + var7, var4, var5);
            break;
         default:
            List var9 = this.pwrap(var1.text(), 15.0F, this.botTextW(var2));

            for (int var10 = 0; var10 < var9.size(); var10++) {
               this.ptext((String)var9.get(var10), var8 + 12.0F, var3 + 8.0F + var10 * 20, 15.0F, -1055018, 0);
            }
      }

      this.textMid(var1.time(), var8 + var6 - 10.0F, var3 + var7 - 12.0F, 13.0F, var1.bot() ? -8227222 : -6056318, 2);
   }

   private void botBoard(float var1, float var2, float var3, float var4, float var5, float var6) {
      float var7 = var1 + 12.0F;
      this.ptext("Свежие заказы", var7, var2, 16.0F, -998837, 0);
      float var8 = var2 + 26.0F;
      if (DarknetBot.BOARD.isEmpty()) {
         this.ptext(DarknetBot.known ? "Заказов пока нет." : "Загрузка...", var7, var8, 15.0F, -1055018, 0);
         if (DarknetBot.known) {
            this.ptext(
               DarknetBot.resting > 0 ? "Новые через " + DarknetBot.clock(DarknetBot.nextBackAt - System.currentTimeMillis()) : "Загляни позже.",
               var7,
               var8 + 24.0F,
               15.0F,
               -6056318,
               0
            );
         }
      } else {
         for (DarknetBot.Offer var10 : DarknetBot.BOARD) {
            String var11 = var10.count() * var10.price() + " $";
            this.ptext(
               this.pfit(
                  var10.nick() + " · " + var10.count() + " шт. × " + var10.price() + " $ · " + DarknetBot.clock(var10.count() * DarknetBot.MS_PER_STASH),
                  15.0F,
                  var3 - 40.0F - this.ptw(var11, 15.0F)
               ),
               var7,
               var8,
               15.0F,
               -1055018,
               0
            );
            this.ptext(var11, var1 + var3 - 12.0F, var8, 15.0F, -998837, 2);
            var8 += 24.0F;
         }

         float var14 = var4 + 6.0F;

         for (DarknetBot.Offer var16 : DarknetBot.BOARD) {
            boolean var12 = DarknetBot.mine == null && DarknetBot.have >= var16.count();
            String var13 = DarknetBot.mine != null
               ? "У тебя уже есть заказ"
               : (
                  var12
                     ? "Взять заказ " + var16.nick() + " за " + var16.count() * var16.price() + " $"
                     : "Нужно закладок: " + var16.count() + ", есть " + DarknetBot.have
               );
            this.botInline(var13, var1, var14, var3, var12, var5, var6, () -> {
               DarknetBot.take(var16);
               this.botPoll = 0.3F;
            });
            var14 += 42.0F;
         }
      }
   }

   private void botOrder(float var1, float var2, float var3, float var4, float var5, float var6) {
      float var7 = var1 + 12.0F;
      float var8 = var1 + var3 - 12.0F;
      DarknetBot.Mine var9 = DarknetBot.mine;
      this.ptext("Твой заказ", var7, var2, 16.0F, -998837, 0);
      if (var9 == null) {
         this.botConfirm = false;
         this.ptext("Заказ закрыт. Жми «Заказы», чтобы взять новый.", var7, var2 + 26.0F, 15.0F, -6056318, 0);
      } else {
         long var10 = var9.until() - System.currentTimeMillis();
         float var12 = var2 + 26.0F;
         this.ptext(var9.nick() + " · " + var9.count() + " шт. × " + var9.price() + " $", var7, var12, 15.0F, -1055018, 0);
         this.ptext("+" + var9.count() * var9.price() + " $", var8, var12, 15.0F, -998837, 2);
         var12 += 24.0F;
         this.ptext("Осталось", var7, var12 + 4.0F, 14.0F, -6056318, 0);
         this.textMid(DarknetBot.clock(var10), var8, var12 + 12.0F, 24.0F, var10 < 60000L ? -2070182 : -998837, 2);
         var12 += 30.0F;
         this.ptext("Разложено " + var9.laid() + " из " + var9.count(), var7, var12, 14.0F, -6056318, 0);
         float var13 = Math.min(22.0F, (var3 - 24.0F - 150.0F - (var9.count() - 1) * 3) / var9.count());

         for (int var14 = 0; var14 < var9.count(); var14++) {
            float var15 = var8 - (var9.count() - 1 - var14) * (var13 + 3.0F);
            this.fill(var15 - var13, var12 + 4.0F, var15, var12 + 14.0F, var14 < var9.laid() ? -2307672 : -14015716);
         }

         var12 += 26.0F;
         int var22 = var9.count() - var9.laid();
         long var23 = (long)var9.laid() * var9.price() - (long)var22 * DarknetBot.FINE;
         this.ptext("Если бросить сейчас: " + (var23 >= 0L ? "+" : "") + var23 + " $", var7, var12, 14.0F, var23 >= 0L ? -6056318 : -2070182, 0);
         float var17 = var4 + 6.0F;
         if (this.botConfirm) {
            float var18 = (var3 - 4.0F) / 2.0F;
            this.botInline("Да, бросить", var1, var17, var18, true, var5, var6, () -> {
               this.botConfirm = false;
               DarknetBot.giveUp();
               this.botPoll = 0.3F;
            });
            this.botInline("Отмена", var1 + var18 + 4.0F, var17, var18, true, var5, var6, () -> this.botConfirm = false);
         } else {
            this.botInline("Бросить заказ", var1, var17, var3, true, var5, var6, () -> this.botConfirm = true);
         }
      }
   }

   private void botInline(String var1, float var2, float var3, float var4, boolean var5, float var6, float var7, Runnable var8) {
      if (!(var3 + 36.0F < var6) && !(var3 > var7)) {
         if (!var5) {
            this.fill(var2, var3, var2 + var4, var3 + 36.0F, -15462131);
            this.outline(var2, var3, var2 + var4, var3 + 36.0F, 1.0F, -14015716);
            this.textMid(this.fit(var1, 15.0F, var4 - 16.0F), var2 + var4 / 2.0F, var3 + 18.0F, 15.0F, -8227222, 1);
         } else {
            boolean var9 = var3 >= var6 && var3 + 36.0F <= var7 && this.click(var2, var3, var2 + var4, var3 + 36.0F, var8);
            this.fill(var2, var3, var2 + var4, var3 + 36.0F, var9 ? -13686752 : -14870251);
            this.outline(var2, var3, var2 + var4, var3 + 36.0F, 1.0F, var9 ? -4217476 : -12963544);
            this.textMid(this.fit(var1, 15.0F, var4 - 16.0F), var2 + var4 / 2.0F, var3 + 18.0F, 15.0F, var9 ? -1055018 : -5003631, 1);
         }
      }
   }

   private MessengerState.Msg findMsg(MessengerState.Chat var1, long var2) {
      for (MessengerState.Msg var5 : var1.msgs) {
         if (var5.id == var2) {
            return var5;
         }
      }

      return null;
   }

   private MessengerApp.Layout layoutOf(MessengerState.Chat var1, MessengerState.Msg var2, float var3) {
      MessengerApp.Layout var4 = this.layouts.get(var2.id);
      int var5 = var2.text.hashCode() * 31 + (var2.edited != 0L ? 1 : 0) + (var2.important ? 7 : 0);
      if (var4 != null && var4.hash() == var5 && var4.width() == var3) {
         return var4;
      } else {
         Matcher var6 = LINK.matcher(var2.text);
         String var7 = var6.find() ? var6.group(1) : null;
         List<String> var8 = this.pwrap(var2.text, 15.0F, var3);
         float var9 = 0.0F;

         for (String var11 : var8) {
            var9 = Math.max(var9, this.ptw(var11, 15.0F));
         }

         float var14 = this.tw(hm(var2.ts), 13.0F) + (var2.edited != 0L ? this.tw("изменено ", 13.0F) : 0.0F) + 34.0F;
         float var15 = Math.max(Math.max(var9, var14), var7 != null ? 190.0F : 0.0F) + 24.0F;
         if (var2.important) {
            var15 = Math.max(var15, this.tw("Важное оповещение", 14.0F) + 30.0F);
         }

         float var12 = 10 + var8.size() * 20 + (var7 != null ? 36 : 0) + 22 + (var2.important ? 22 : 0);
         var4 = new MessengerApp.Layout(var2.text, var5, var3, var8, var7, var15, var12);
         this.layouts.put(var2.id, var4);
         return var4;
      }
   }

   private void drawMessages(MessengerState.Chat var1, float var2, float var3, float var4) {
      float var5 = this.W - var2;
      float var6 = Math.min(var5 * 0.62F, 640.0F);
      float var7 = var6 - 24.0F;
      if (this.layoutWidth != var7) {
         this.layouts.clear();
         this.layoutWidth = var7;
      }

      if (!var1.loaded) {
         this.textMid("Загрузка…", (var2 + this.W) / 2.0F, (var3 + var4) / 2.0F, 16.0F, -6056318, 1);
      } else {
         boolean var8 = var1.type != 1;
         float var9 = 12.0F;
         LocalDate var10 = null;
         ArrayList var11 = new ArrayList();

         for (MessengerState.Msg var13 : var1.msgs) {
            LocalDate var14 = Instant.ofEpochMilli(var13.ts).atZone(ZoneId.systemDefault()).toLocalDate();
            float var15 = 0.0F;
            if (!var14.equals(var10)) {
               var15 += 34.0F;
            }

            var10 = var14;
            if (var13.fromId == 0) {
               var15 += 30.0F;
            } else {
               MessengerApp.Layout var16 = this.layoutOf(var1, var13, var7);
               var15 += var16.height() + (var8 && var13.fromId != MessengerState.myId ? 20 : 0) + 8.0F;
            }

            var11.add(var15);
            var9 += var15;
         }

         float var33 = var4 - var3;
         float var34 = Math.max(0.0F, var9 - var33);
         this.chatScroll = Math.max(0.0F, Math.min(var34, this.chatScroll));
         this.wheel(var2, var3, this.W, var4, var3x -> {
            this.chatScroll += var3x * 70;
            if (this.chatScroll > var34 - 40.0F && var1.hasMore && this.loadingOlderFor != var1.id * 100000L + var1.msgs.size() && !var1.msgs.isEmpty()) {
               this.loadingOlderFor = var1.id * 100000L + var1.msgs.size();
               long var4x = var1.msgs.get(0).id;
               AppsClient.send("msg", 3, var3xx -> {
                  var3xx.writeLong(var1.id);
                  var3xx.writeLong(var4x);
               });
            }
         });
         this.clip(var2, var3, this.W, var4);
         float var35 = var4 + this.chatScroll - var9 + 12.0F;
         var10 = null;

         for (int var37 = 0; var37 < var1.msgs.size(); var37++) {
            MessengerState.Msg var39 = var1.msgs.get(var37);
            float var17 = (Float)var11.get(var37);
            float var18 = var35;
            LocalDate var19 = Instant.ofEpochMilli(var39.ts).atZone(ZoneId.systemDefault()).toLocalDate();
            boolean var20 = !var19.equals(var10);
            var10 = var19;
            var35 += var17;
            if (!(var18 + var17 < var3) && !(var18 > var4)) {
               float var21 = var18;
               if (var20) {
                  String var22 = var19.equals(LocalDate.now()) ? "Сегодня" : DMY.format(var19);
                  float var23 = this.tw(var22, 14.0F) / 2.0F + 14.0F;
                  float var24 = (var2 + this.W) / 2.0F;
                  this.fill(var2 + 18.0F, var18 + 16.0F, var24 - var23, var18 + 17.0F, -14410216);
                  this.fill(var24 + var23, var18 + 16.0F, this.W - 18.0F, var18 + 17.0F, -14410216);
                  this.textMid(var22, var24, var18 + 16.0F, 14.0F, -8227222, 1);
                  var21 = var18 + 34.0F;
               }

               if (var39.fromId == 0) {
                  this.textMid(this.fit(var39.text, 14.0F, var5 - 80.0F), (var2 + this.W) / 2.0F, var21 + 15.0F, 14.0F, -6056318, 1);
               } else {
                  MessengerApp.Layout var41 = this.layoutOf(var1, var39, var7);
                  boolean var42 = var39.fromId == MessengerState.myId;
                  boolean var43 = var8 && !var42;
                  float var25 = var42 ? this.W - 18.0F - var41.bubbleW() : var2 + 18.0F + 44.0F;
                  float var26 = var21 + 2.0F + (var43 ? 20 : 0);
                  boolean var27 = !var42 && MessengerState.blocked(var39.fromId);
                  if (!var42) {
                     MessengerState.Person var28 = MessengerState.person(var39.fromId);
                     this.avatar(
                        0,
                        var39.fromId,
                        var28 == null ? 0 : var28.avatarVer(),
                        var28 == null ? "?" : var28.name(),
                        var2 + 14.0F,
                        var21 + 2.0F + (var43 ? 20 : 0),
                        34.0F,
                        false,
                        false
                     );
                  }

                  if (var43) {
                     this.ptext(
                        MessengerState.authorLabel(var1, var39.fromId),
                        var25 + 2.0F,
                        var21 + 2.0F,
                        14.0F,
                        NAME_COLORS[Math.floorMod(var39.fromId, NAME_COLORS.length)],
                        0
                     );
                  }

                  if (var39.important) {
                     this.fill(var25, var26, var25 + var41.bubbleW(), var26 + var41.height(), -14019310);
                     this.outline(var25, var26, var25 + var41.bubbleW(), var26 + var41.height(), 1.0F, -2070182);
                     this.textMid("Важное оповещение", var25 + 12.0F, var26 + 16.0F, 14.0F, -2070182, 0);
                  } else {
                     this.bubble(var25, var26, var25 + var41.bubbleW(), var26 + var41.height(), var42);
                  }

                  this.click(var25, var26, var25 + var41.bubbleW(), var26 + var41.height(), () -> {}, () -> this.openMessageMenu(var39, this.mx, this.my));
                  this.mark("msg:" + var39.id, var25, var26, var25 + var41.bubbleW(), var26 + var41.height());
                  if (var27) {
                     this.text(this.fit("сообщение от заблокированного", 14.0F, var41.bubbleW() - 20.0F), var25 + 12.0F, var26 + 10.0F, 14.0F, -8227222, 0);
                  } else {
                     float var29 = var26 + 8.0F + (var39.important ? 22 : 0);

                     for (int var30 = 0; var30 < var41.lines().size(); var30++) {
                        this.ptext(var41.lines().get(var30), var25 + 12.0F, var29 + var30 * 20, 15.0F, -1055018, 0);
                     }
                  }

                  float var44 = var26 + var41.height() - 17.0F;
                  if (var41.link() != null && !var27) {
                     float var45 = var26 + 8.0F + (var39.important ? 22 : 0) + var41.lines().size() * 20 + 2.0F;
                     String var31 = var41.link();
                     this.button(
                        "Вступить в группу",
                        var25 + 12.0F,
                        var45,
                        var25 + var41.bubbleW() - 12.0F,
                        var45 + 28.0F,
                        -2307672,
                        -1847381,
                        -1055018,
                        15.0F,
                        () -> AppsClient.send("msg", 11, var1x -> var1x.writeUtf(var31, 120))
                     );
                  }

                  float var46 = var25 + var41.bubbleW() - 10.0F;
                  if (var42) {
                     boolean var47 = var1.peerRead >= var39.id && var1.type != 3 && var1.type != 4;
                     this.checks(var46, var44 - 1.0F, var47, var47 ? -2307672 : -6056318);
                     var46 -= 20.0F;
                  }

                  this.textMid(hm(var39.ts), var46, var44 + 5.0F, 13.0F, var42 ? -6056318 : -8227222, 2);
                  if (var39.edited != 0L) {
                     this.textMid("изменено", var46 - this.tw(hm(var39.ts), 13.0F) - 6.0F, var44 + 5.0F, 13.0F, var42 ? -6056318 : -8227222, 2);
                  }
               }
            }
         }

         this.unclip();
         if (this.chatScroll > 40.0F) {
            float var38 = this.W - 66.0F;
            float var40 = var4 - 50.0F;
            this.toEnd(var38, var40);
         }
      }
   }

   private void bubble(float var1, float var2, float var3, float var4, boolean var5) {
      this.fill(var1, var2, var3, var4, var5 ? -13424358 : -14936044);
      this.outline(var1, var2, var3, var4, 1.0F, var5 ? -11912153 : -13818338);
   }

   private void toEnd(float var1, float var2) {
      boolean var3 = this.click(var1, var2, var1 + 40.0F, var2 + 40.0F, () -> this.chatScroll = 0.0F);
      this.fill(var1, var2, var1 + 40.0F, var2 + 40.0F, var3 ? -13686752 : -14870251);
      this.outline(var1, var2, var1 + 40.0F, var2 + 40.0F, 1.0F, var3 ? -4217476 : -12963544);
      this.line(var1 + 12.0F, var2 + 16.0F, var1 + 20.0F, var2 + 25.0F, 2.0F, var3 ? -1055018 : -6056318);
      this.line(var1 + 28.0F, var2 + 16.0F, var1 + 20.0F, var2 + 25.0F, 2.0F, var3 ? -1055018 : -6056318);
   }

   private void openMessageMenu(MessengerState.Msg var1, float var2, float var3) {
      this.menuMsg = var1;
      this.menuX = var2;
      this.menuY = var3;
      this.openPop(MessengerApp.Pop.MSG_MENU);
   }

   private void mute(long var1, boolean var3) {
      if (var3) {
         MessengerState.MUTED.add(var1);
      } else {
         MessengerState.MUTED.remove(var1);
      }

      MessengerState.version++;
      AppsClient.send("msg", 29, var3x -> {
         var3x.writeLong(var1);
         var3x.writeBoolean(var3);
      });
   }

   private void mutedIcon(float var1, float var2, float var3, int var4) {
      String[] var5 = new String[]{"....X....", "...XXX...", "..XXXXX..", "..XXXXX..", ".XXXXXXX.", ".XXXXXXX.", "XXXXXXXXX", ".........", "....X...."};

      for (int var6 = 0; var6 < var5.length; var6++) {
         for (int var7 = 0; var7 < 9; var7++) {
            if (var5[var6].charAt(var7) == 'X') {
               this.fill(var1 + var7 * var3, var2 + var6 * var3, var1 + (var7 + 1) * var3, var2 + (var6 + 1) * var3, var4);
            }
         }
      }

      for (int var8 = 0; var8 < 9; var8++) {
         this.fill(var1 + var8 * var3, var2 + var8 * var3, var1 + (var8 + 1) * var3, var2 + (var8 + 1) * var3, -1055018);
      }
   }

   private void block(int var1, boolean var2) {
      AppsClient.send("msg", 20, var2x -> {
         var2x.writeInt(var1);
         var2x.writeBoolean(var2);
      });
   }

   private float[] panel(float var1, float var2, String var3) {
      this.absorb(0.0F, 0.0F, this.W, this.H, this::closePop);
      this.fill(0.0F, 0.0F, this.W, this.H, -1275068416);
      float var4 = (this.W - var1) / 2.0F;
      float var5 = (this.H - var2) / 2.0F;
      this.absorb(var4, var5, var4 + var1, var5 + var2, null);
      this.box(var4, var5, var4 + var1, var5 + var2);
      this.textMid(this.fit(var3, 21.0F, var1 - 48.0F), var4 + 24.0F, var5 + 30.0F, 21.0F, -1055018, 0);
      return new float[]{var4, var5};
   }

   private void menuItem(String var1, float var2, float var3, float var4, Runnable var5, int var6) {
      boolean var7 = this.click(var2, var3, var2 + var4, var3 + 40.0F, () -> {
         this.closePop();
         var5.run();
      });
      if (var7) {
         this.fill(var2 + 1.0F, var3, var2 + var4 - 1.0F, var3 + 40.0F, -14015977);
      }

      this.textMid(this.fit(var1, 16.0F, var4 - 32.0F), var2 + 16.0F, var3 + 20.0F, 16.0F, var6, 0);
   }

   private void drawPopup(float var1) {
      switch (this.pop) {
         case NEW_MENU:
            float var6 = 250.0F;
            float var7 = var1 - 16.0F - var6;
            float var8 = this.H - 66.0F - 142.0F;
            this.absorb(0.0F, 0.0F, this.W, this.H, this::closePop);
            this.absorb(var7, var8, var7 + var6, var8 + 132.0F, null);
            this.box(var7, var8, var7 + var6, var8 + 132.0F);
            this.menuItem("Новая группа", var7, var8 + 2.0F, var6, () -> this.openPop(MessengerApp.Pop.NEW_GROUP), -1055018);
            this.menuItem("Написать по ID", var7, var8 + 46.0F, var6, () -> this.openPop(MessengerApp.Pop.NEW_PRIVATE), -1055018);
            this.menuItem("Войти по ссылке", var7, var8 + 90.0F, var6, () -> this.openPop(MessengerApp.Pop.JOIN), -1055018);
            this.mark("menu-group", var7, var8 + 2.0F, var7 + var6, var8 + 42.0F);
            this.mark("menu-chat", var7, var8 + 46.0F, var7 + var6, var8 + 86.0F);
            this.mark("menu-link", var7, var8 + 90.0F, var7 + var6, var8 + 130.0F);
            break;
         case NEW_PRIVATE:
            this.drawNewPrivate();
            break;
         case NEW_GROUP:
            this.drawNewGroup();
            break;
         case JOIN:
            float[] var5 = this.panel(480.0F, 210.0F, "Вход по ссылке");
            this.field(
               this.linkField, var5[0] + 24.0F, var5[1] + 70.0F, var5[0] + 456.0F, var5[1] + 112.0F, 15.0F, -1055018, -6056318, -14936044, -14936044, -2307672
            );
            this.mark("linkfield", var5[0] + 24.0F, var5[1] + 70.0F, var5[0] + 456.0F, var5[1] + 112.0F);
            this.button("Отмена", var5[0] + 24.0F, var5[1] + 140.0F, var5[0] + 230.0F, var5[1] + 182.0F, -14936044, -14607595, -1055018, 15.0F, this::closePop);
            this.button(
               "ВСТУПИТЬ", var5[0] + 250.0F, var5[1] + 140.0F, var5[0] + 456.0F, var5[1] + 182.0F, -2307672, -1847381, -1055018, 15.0F, this::joinByLink
            );
            this.mark("join-ok", var5[0] + 250.0F, var5[1] + 140.0F, var5[0] + 456.0F, var5[1] + 182.0F);
            break;
         case PROFILE:
            this.drawProfile();
            break;
         case CHAT_MENU:
            this.drawChatMenu();
            break;
         case GROUP_INFO:
            this.drawGroupInfo();
            break;
         case AVATAR:
            this.drawAvatarPopup();
            break;
         case MEMBERS:
            this.drawMembers();
            break;
         case GROUPS:
            this.drawGroups();
            break;
         case MSG_MENU:
            this.drawMsgMenu();
            break;
         case CONFIRM:
            float[] var2 = this.panel(460.0F, 190.0F, "Точно?");
            List var3 = this.wrap(this.confirmText, 16.0F, 412.0F);

            for (int var4 = 0; var4 < Math.min(3, var3.size()); var4++) {
               this.textMid((String)var3.get(var4), var2[0] + 24.0F, var2[1] + 66.0F + var4 * 22, 16.0F, -6056318, 0);
            }

            this.button("НЕТ", var2[0] + 24.0F, var2[1] + 128.0F, var2[0] + 220.0F, var2[1] + 170.0F, -14936044, -14607595, -1055018, 15.0F, this::closePop);
            this.button("ДА", var2[0] + 240.0F, var2[1] + 128.0F, var2[0] + 436.0F, var2[1] + 170.0F, -3585462, -2075307, -1055018, 15.0F, () -> {
               Runnable var1x = this.confirmAction;
               this.closePop();
               if (var1x != null) {
                  var1x.run();
               }
            });
            this.mark("confirm-yes", var2[0] + 240.0F, var2[1] + 128.0F, var2[0] + 436.0F, var2[1] + 170.0F);
      }
   }

   private void drawNewPrivate() {
      float[] var1 = this.panel(500.0F, 300.0F, "Написать по ID");
      this.field(this.idField, var1[0] + 24.0F, var1[1] + 66.0F, var1[0] + 476.0F, var1[1] + 108.0F, 16.0F, -1055018, -6056318, -14936044, -14936044, -2307672);
      this.mark("idfield", var1[0] + 24.0F, var1[1] + 66.0F, var1[0] + 476.0F, var1[1] + 108.0F);
      if (this.idField.text.length() == 8) {
         int var2 = Integer.parseInt(this.idField.text);
         if (var2 != this.lastSearchedId) {
            this.lastSearchedId = var2;
            MessengerState.search = null;
            AppsClient.send("msg", 8, var1x -> var1x.writeInt(var2));
         }
      } else {
         this.lastSearchedId = 0;
         MessengerState.search = null;
      }

      MessengerState.SearchResult var6 = MessengerState.search;
      float var3 = var1[1] + 130.0F;
      if (var6 == null) {
         this.textMid(
            this.idField.text.length() == 8 ? "Поиск…" : "Введите ID игрока, его видно в банке и в профиле", var1[0] + 24.0F, var3 + 12.0F, 15.0F, -6056318, 0
         );
      } else if (!var6.found()) {
         this.textMid("Игрок с таким ID не найден", var1[0] + 24.0F, var3 + 12.0F, 15.0F, -2070182, 0);
      } else {
         MessengerState.Person var4 = var6.person();
         this.fill(var1[0] + 24.0F, var3, var1[0] + 476.0F, var3 + 70.0F, -14936044);
         this.avatar(0, var4.id(), var4.avatarVer(), var4.name(), var1[0] + 34.0F, var3 + 11.0F, 48.0F, var4.online(), false);
         this.textMid(this.fit(var4.name(), 18.0F, 240.0F), var1[0] + 96.0F, var3 + 23.0F, 18.0F, -1055018, 0);
         this.textMid(
            var6.self() ? "это вы" : (var4.online() ? "в сети" : "был(а) недавно") + ", ID " + var4.id(),
            var1[0] + 96.0F,
            var3 + 48.0F,
            14.0F,
            var4.online() && !var6.self() ? -7552913 : -6056318,
            0
         );
         if (!var6.self()) {
            int var5 = var4.id();
            this.button("НАПИСАТЬ", var1[0] + 350.0F, var3 + 18.0F, var1[0] + 466.0F, var3 + 52.0F, -2307672, -1847381, -1055018, 14.0F, () -> {
               this.waitPeer = var5;
               AppsClient.send("msg", 9, var1xx -> var1xx.writeInt(var5));
            });
            this.mark("write", var1[0] + 350.0F, var3 + 18.0F, var1[0] + 466.0F, var3 + 52.0F);
         }
      }

      this.button("Закрыть", var1[0] + 24.0F, var1[1] + 246.0F, var1[0] + 476.0F, var1[1] + 284.0F, -14936044, -14607595, -1055018, 14.0F, this::closePop);
   }

   private void drawNewGroup() {
      float[] var1 = this.panel(500.0F, 340.0F, "Новая группа");
      float var2 = var1[0] + 24.0F;
      float var3 = var1[1] + 66.0F;
      boolean var4 = this.click(var2, var3, var2 + 96.0F, var3 + 96.0F, () -> this.openAvatarPopup(MessengerApp.AvatarTarget.NEW_GROUP));
      if (this.groupPreview != null) {
         this.tex(this.groupPreview, var2, var3, var2 + 96.0F, var3 + 96.0F, -1);
      } else {
         this.tex(icon("msg_camera"), var2, var3, var2 + 96.0F, var3 + 96.0F, -1);
      }

      if (var4) {
         this.outline(var2, var3, var2 + 96.0F, var3 + 96.0F, 2.0F, -998837);
      }

      this.mark("group-avatar", var2, var3, var2 + 96.0F, var3 + 96.0F);
      this.field(
         this.groupTitle, var1[0] + 140.0F, var1[1] + 90.0F, var1[0] + 476.0F, var1[1] + 132.0F, 16.0F, -1055018, -6056318, -14936044, -14936044, -2307672
      );
      this.mark("group-title", var1[0] + 140.0F, var1[1] + 90.0F, var1[0] + 476.0F, var1[1] + 132.0F);
      float var5 = this.note(
         this.groupAvatar == null ? "нажмите на камеру: файл, буфер обмена или ссылка (или перетащите картинку на окно игры)" : "аватарка выбрана",
         var1[0] + 24.0F,
         var1[1] + 162.0F,
         452.0F,
         13.0F,
         -6056318,
         0
      );
      this.note("Люди вступают по ссылке-приглашению: её можно скопировать в окне группы", var1[0] + 24.0F, var5 + 4.0F, 452.0F, 13.0F, -6056318, 0);
      this.button("Отмена", var1[0] + 24.0F, var1[1] + 262.0F, var1[0] + 240.0F, var1[1] + 316.0F, -14936044, -14607595, -1055018, 16.0F, this::closePop);
      this.button("ДАЛЕЕ", var1[0] + 260.0F, var1[1] + 262.0F, var1[0] + 476.0F, var1[1] + 316.0F, -2307672, -1847381, -1055018, 16.0F, this::createGroup);
      this.mark("group-next", var1[0] + 260.0F, var1[1] + 262.0F, var1[0] + 476.0F, var1[1] + 316.0F);
   }

   private void drawProfile() {
      float[] var1 = this.panel(580.0F, 520.0F, "Профиль");
      float var2 = var1[0] + 28.0F;
      float var3 = var1[1] + 64.0F;
      this.avatar(
         0,
         MessengerState.myId,
         MessengerState.myAvatarVer,
         MessengerState.myNick.isEmpty() ? MessengerState.myName : MessengerState.myNick,
         var2,
         var3,
         96.0F,
         false,
         false
      );
      boolean var4 = this.click(var2 + 66.0F, var3 + 66.0F, var2 + 106.0F, var3 + 106.0F, () -> this.openAvatarPopup(MessengerApp.AvatarTarget.PROFILE));
      this.tex(icon("msg_camera"), var2 + 62.0F, var3 + 62.0F, var2 + 110.0F, var3 + 110.0F, var4 ? -1 : -529446);
      this.mark("profile-avatar", var2 + 62.0F, var3 + 62.0F, var2 + 110.0F, var3 + 110.0F);
      this.text("Ваш ID", var1[0] + 160.0F, var3 + 4.0F, 14.0F, -6056318, 0);
      this.text(Integer.toString(MessengerState.myId), var1[0] + 160.0F, var3 + 24.0F, 26.0F, -1055018, 0);
      this.button("КОПИРОВАТЬ ID", var1[0] + 160.0F, var3 + 62.0F, var1[0] + 330.0F, var3 + 94.0F, -14936044, -14607595, -1055018, 13.0F, () -> {
         Minecraft.getInstance().keyboardHandler.setClipboard(Integer.toString(MessengerState.myId));
         this.say("ID скопирован");
      });
      this.textMid(this.fit("В игре вы " + MessengerState.myName, 14.0F, 202.0F), var1[0] + 350.0F, var3 + 78.0F, 14.0F, -6056318, 0);
      this.text("Свой ник в мессенджере", var1[0] + 28.0F, var1[1] + 186.0F, 14.0F, -6056318, 0);
      this.field(
         this.nickField, var1[0] + 28.0F, var1[1] + 210.0F, var1[0] + 400.0F, var1[1] + 252.0F, 15.0F, -1055018, -6056318, -14936044, -14936044, -2307672
      );
      this.mark("nick", var1[0] + 28.0F, var1[1] + 210.0F, var1[0] + 400.0F, var1[1] + 252.0F);
      this.button("СОХРАНИТЬ", var1[0] + 412.0F, var1[1] + 210.0F, var1[0] + 552.0F, var1[1] + 252.0F, -2307672, -1847381, -1055018, 14.0F, this::saveNick);
      this.mark("nick-save", var1[0] + 412.0F, var1[1] + 210.0F, var1[0] + 552.0F, var1[1] + 252.0F);
      this.text("Чёрный список", var1[0] + 28.0F, var1[1] + 278.0F, 14.0F, -6056318, 0);
      float var5 = var1[1] + 304.0F;
      if (MessengerState.BLOCKED.isEmpty()) {
         this.text("В нём никого нет", var1[0] + 28.0F, var5 + 2.0F, 15.0F, -8227222, 0);
      }

      int var6 = 0;

      for (MessengerState.Blocked var8 : MessengerState.BLOCKED) {
         if (var6 >= 4) {
            break;
         }

         float var9 = var5 + var6 * 42;
         this.fill(var1[0] + 28.0F, var9, var1[0] + 552.0F, var9 + 38.0F, -14936044);
         this.text(this.fit(var8.name(), 15.0F, 264.0F), var1[0] + 40.0F, var9 + 11.0F, 15.0F, -1055018, 0);
         this.text("ID " + var8.id(), var1[0] + 318.0F, var9 + 11.0F, 14.0F, -6056318, 0);
         int var10 = var8.id();
         this.button(
            "Разблокировать",
            var1[0] + 418.0F,
            var9 + 4.0F,
            var1[0] + 548.0F,
            var9 + 34.0F,
            -14936044,
            -14607595,
            -1055018,
            14.0F,
            () -> this.block(var10, false)
         );
         var6++;
      }

      if (MessengerState.myMod) {
         this.button("Группы сервера", var1[0] + 392.0F, var1[1] + 14.0F, var1[0] + 552.0F, var1[1] + 46.0F, -14936044, -14607595, -1055018, 15.0F, () -> {
            AppsClient.send("msg", 27);
            this.openPop(MessengerApp.Pop.GROUPS);
         });
         this.mark("mod-groups", var1[0] + 392.0F, var1[1] + 14.0F, var1[0] + 552.0F, var1[1] + 46.0F);
      }

      this.button("Закрыть", var1[0] + 28.0F, var1[1] + 462.0F, var1[0] + 552.0F, var1[1] + 502.0F, -14936044, -14607595, -1055018, 15.0F, this::closePop);
   }

   private void drawChatMenu() {
      MessengerState.Chat var1 = this.current();
      if (var1 == null) {
         this.pop = MessengerApp.Pop.NONE;
      } else {
         float var2 = 320.0F;
         float var3 = this.W - var2 - 16.0F;
         float var4 = 56.0F;
         ArrayList var5 = new ArrayList();
         boolean var6 = MessengerState.muted(var1.id);
         var5.add(new Object[]{var6 ? "Включить звук" : "Выключить звук", (Runnable)() -> this.mute(var1.id, !var6), -1055018});
         if (var1.type == 1) {
            boolean var7 = MessengerState.blocked(var1.peerId);
            var5.add(new Object[]{"Скопировать ID " + var1.peerId, (Runnable)() -> {
               Minecraft.getInstance().keyboardHandler.setClipboard(Integer.toString(var1.peerId));
               this.say("ID скопирован");
            }, -1055018});
            var5.add(new Object[]{var7 ? "Разблокировать" : "Заблокировать", (Runnable)() -> {
               if (var7) {
                  this.block(var1.peerId, false);
               } else {
                  this.confirm("Заблокировать этого пользователя? Он больше не сможет вам писать.", () -> this.block(var1.peerId, true));
               }
            }, -1055018});
            var5.add(new Object[]{"Удалить чат у обоих", (Runnable)() -> this.confirm("Удалить чат и всю переписку у вас и у собеседника?", () -> {
               AppsClient.send("msg", 21, var1xxx -> var1xxx.writeLong(var1.id));
               this.openChat = 0L;
            }), -2070182});
         } else if (var1.type == 2) {
            var5.add(new Object[]{"О группе", (Runnable)() -> {
               AppsClient.send("msg", 13, var1xx -> var1xx.writeLong(var1.id));
               MessengerState.groupInfo = null;
               this.renameField.set(var1.title);
               this.openPop(MessengerApp.Pop.GROUP_INFO);
            }, -1055018});
            var5.add(new Object[]{"Выйти из группы", (Runnable)() -> this.confirm("Покинуть группу «" + var1.title + "»?", () -> {
               AppsClient.send("msg", 12, var1xxx -> var1xxx.writeLong(var1.id));
               this.openChat = 0L;
            }), -2070182});
         } else {
            var5.add(new Object[]{"Кто сейчас в сети", (Runnable)() -> {
               MessengerState.virtualMembers = null;
               AppsClient.send("msg", 28, var1xx -> var1xx.writeLong(var1.id));
               this.openPop(MessengerApp.Pop.MEMBERS);
            }, -1055018});
         }

         float var10 = var5.size() * 42 + 4;
         this.absorb(0.0F, 0.0F, this.W, this.H, this::closePop);
         this.absorb(var3, var4, var3 + var2, var4 + var10, null);
         this.box(var3, var4, var3 + var2, var4 + var10);

         for (int var8 = 0; var8 < var5.size(); var8++) {
            Object[] var9 = (Object[])var5.get(var8);
            this.menuItem((String)var9[0], var3, var4 + 2.0F + var8 * 42, var2, (Runnable)var9[1], (Integer)var9[2]);
            this.mark("chatmenu:" + var8, var3, var4 + 2.0F + var8 * 42, var3 + var2, var4 + 42.0F + var8 * 42);
         }
      }
   }

   private boolean canKick(MessengerState.GroupInfo var1, MessengerState.Member var2) {
      return var1.manage() && var2.person().id() != MessengerState.myId && !var2.owner() && (!var2.admin() || var1.boss());
   }

   private void drawGroupInfo() {
      MessengerState.GroupInfo var1 = MessengerState.groupInfo;
      float[] var2 = this.panel(640.0F, 640.0F, "Группа");
      if (var1 == null) {
         this.text("Загрузка…", var2[0] + 320.0F, var2[1] + 200.0F, 16.0F, -6056318, 1);
      } else {
         float var3 = 640.0F;
         float var4 = 640.0F;
         float var5 = var2[0] + 28.0F;
         float var6 = var2[1] + 60.0F;
         this.avatar(1, (int)var1.chat, var1.avatarVer, var1.title, var5, var6, 84.0F, false, false);
         if (var1.manage()) {
            boolean var7 = this.click(var5 + 54.0F, var6 + 54.0F, var5 + 90.0F, var6 + 90.0F, () -> this.openAvatarPopup(MessengerApp.AvatarTarget.GROUP));
            this.tex(icon("msg_camera"), var5 + 50.0F, var6 + 50.0F, var5 + 92.0F, var6 + 92.0F, var7 ? -1 : -529446);
            this.mark("group-camera", var5 + 50.0F, var6 + 50.0F, var5 + 92.0F, var6 + 92.0F);
            this.field(
               this.renameField,
               var2[0] + 134.0F,
               var6 + 4.0F,
               var2[0] + var3 - 200.0F,
               var6 + 44.0F,
               15.0F,
               -1055018,
               -6056318,
               -14936044,
               -14936044,
               -2307672
            );
            this.button(
               "Сохранить",
               var2[0] + var3 - 190.0F,
               var6 + 4.0F,
               var2[0] + var3 - 28.0F,
               var6 + 44.0F,
               -14936044,
               -14607595,
               -1055018,
               15.0F,
               this::renameGroup
            );
         } else {
            this.text(this.fit(var1.title, 22.0F, var3 - 180.0F), var2[0] + 134.0F, var6 + 10.0F, 22.0F, -1055018, 0);
         }

         String var21 = var1.mod && var1.level == 0 && !this.isMember(var1)
            ? "вы модератор сервера"
            : (var1.level == 2 ? "вы владелец" : (var1.level == 1 ? "вы администратор" : "вы участник"));
         this.text("Участников: " + var1.members.size() + ", " + var21, var2[0] + 134.0F, var6 + 56.0F, 15.0F, -6056318, 0);
         float var8 = var6 + 100.0F;
         if (var1.manage()) {
            this.text("Ссылка-приглашение", var2[0] + 28.0F, var8, 14.0F, -6056318, 0);
            this.fill(var2[0] + 28.0F, var8 + 22.0F, var2[0] + var3 - 200.0F, var8 + 60.0F, -14936044);
            this.text(this.fit(var1.link, 14.0F, var3 - 260.0F), var2[0] + 40.0F, var8 + 33.0F, 14.0F, -998837, 0);
            this.button(
               "Скопировать", var2[0] + var3 - 190.0F, var8 + 22.0F, var2[0] + var3 - 28.0F, var8 + 60.0F, -2307672, -1847381, -1055018, 15.0F, () -> {
                  Minecraft.getInstance().keyboardHandler.setClipboard(var1.link);
                  this.say("Ссылка скопирована: отправьте её в чат");
               }
            );
            this.mark("copylink", var2[0] + var3 - 190.0F, var8 + 22.0F, var2[0] + var3 - 28.0F, var8 + 60.0F);
            this.button(
               "Сделать новую ссылку, старая перестанет работать",
               var2[0] + 28.0F,
               var8 + 68.0F,
               var2[0] + var3 - 28.0F,
               var8 + 100.0F,
               -14936044,
               -14607595,
               -1055018,
               15.0F,
               () -> AppsClient.send("msg", 14, var1x -> var1x.writeLong(var1.chat))
            );
            this.mark("resetlink", var2[0] + 28.0F, var8 + 68.0F, var2[0] + var3 - 28.0F, var8 + 100.0F);
            var8 += 118.0F;
         }

         this.text("Участники", var2[0] + 28.0F, var8, 14.0F, -6056318, 0);
         float var9 = var8 + 22.0F;
         float var10 = var2[1] + var4 - 74.0F;
         float var11 = 46.0F;
         float var12 = Math.max(0.0F, var1.members.size() * var11 - (var10 - var9));
         this.popScroll = Math.max(0.0F, Math.min(var12, this.popScroll));
         this.wheel(var2[0] + 28.0F, var9, var2[0] + var3 - 28.0F, var10, var2x -> this.popScroll -= var2x * var11);
         this.clip(var2[0] + 28.0F, var9, var2[0] + var3 - 28.0F, var10);

         for (int var13 = 0; var13 < var1.members.size(); var13++) {
            MessengerState.Member var14 = var1.members.get(var13);
            float var15 = var9 + var13 * var11 - this.popScroll;
            if (!(var15 + var11 < var9) && !(var15 > var10)) {
               this.fill(var2[0] + 28.0F, var15, var2[0] + var3 - 28.0F, var15 + var11 - 4.0F, -14936044);
               this.avatar(
                  0,
                  var14.person().id(),
                  var14.person().avatarVer(),
                  var14.person().name(),
                  var2[0] + 36.0F,
                  var15 + 4.0F,
                  34.0F,
                  var14.person().online(),
                  false
               );
               this.text(this.fit(var14.person().name(), 15.0F, 250.0F), var2[0] + 82.0F, var15 + 6.0F, 15.0F, -1055018, 0);
               this.text(
                  var14.owner() ? "владелец" : (var14.admin() ? "администратор" : "ID " + var14.person().id()),
                  var2[0] + 82.0F,
                  var15 + 23.0F,
                  13.0F,
                  !var14.owner() && !var14.admin() ? -6056318 : -998837,
                  0
               );
               int var16 = var14.person().id();
               float var17 = var2[0] + var3 - 38.0F;
               if (this.canKick(var1, var14)) {
                  var17 -= 104.0F;
                  this.button(
                     "Исключить",
                     var17,
                     var15 + 7.0F,
                     var17 + 104.0F,
                     var15 + 33.0F,
                     -10867154,
                     -8766918,
                     -1055018,
                     14.0F,
                     () -> this.confirm("Исключить «" + var14.person().name() + "» из группы?", () -> AppsClient.send("msg", 15, var2xx -> {
                        var2xx.writeLong(var1.chat);
                        var2xx.writeInt(var16);
                     }))
                  );
                  this.mark("kick:" + var16, var17, var15 + 7.0F, var17 + 104.0F, var15 + 33.0F);
                  var17 -= 8.0F;
               }

               if (var1.boss() && !var14.owner()) {
                  var17 -= 136.0F;
                  boolean var18 = !var14.admin();
                  this.button(
                     var18 ? "Сделать админом" : "Снять админа",
                     var17,
                     var15 + 7.0F,
                     var17 + 136.0F,
                     var15 + 33.0F,
                     -14936044,
                     -14607595,
                     -1055018,
                     14.0F,
                     () -> AppsClient.send("msg", 26, var3x -> {
                        var3x.writeLong(var1.chat);
                        var3x.writeInt(var16);
                        var3x.writeBoolean(var18);
                     })
                  );
                  this.mark("promote:" + var16, var17, var15 + 7.0F, var17 + 136.0F, var15 + 33.0F);
               }
            }
         }

         this.unclip();
         float var22 = var2[1] + var4 - 58.0F;
         float var23 = var2[1] + var4 - 18.0F;
         boolean var24 = this.isMember(var1);
         float var25 = var2[0] + 28.0F;
         float var28 = var2[0] + var3 - 28.0F;
         int var29 = (var24 ? 1 : 0) + (!var1.owner() && !var1.mod ? 0 : 1) + 1;
         float var19 = (var28 - var25 - (var29 - 1) * 12) / var29;
         float var20 = var25;
         if (var24) {
            this.button(
               "Выйти",
               var25,
               var22,
               var25 + var19,
               var23,
               -10867154,
               -8766918,
               -1055018,
               16.0F,
               () -> this.confirm("Покинуть группу «" + var1.title + "»?", () -> {
                  AppsClient.send("msg", 12, var1xxx -> var1xxx.writeLong(var1.chat));
                  if (this.openChat == var1.chat) {
                     this.openChat = 0L;
                  }

                  this.closePop();
               })
            );
            var20 = var25 + (var19 + 12.0F);
         }

         if (var1.owner() || var1.mod) {
            this.button(
               "Удалить группу",
               var20,
               var22,
               var20 + var19,
               var23,
               -10867154,
               -8766918,
               -1055018,
               16.0F,
               () -> this.confirm("Удалить группу «" + var1.title + "» у всех участников?", () -> {
                  AppsClient.send("msg", 21, var1xxx -> var1xxx.writeLong(var1.chat));
                  if (this.openChat == var1.chat) {
                     this.openChat = 0L;
                  }

                  MessengerState.groupInfo = null;
                  this.closePop();
               })
            );
            this.mark("group-delete", var20, var22, var20 + var19, var23);
            var20 += var19 + 12.0F;
         }

         this.button("Закрыть", var20, var22, var28, var23, -14936044, -14607595, -1055018, 15.0F, this::closePop);
      }
   }

   private boolean isMember(MessengerState.GroupInfo var1) {
      for (MessengerState.Member var3 : var1.members) {
         if (var3.person().id() == MessengerState.myId) {
            return true;
         }
      }

      return false;
   }

   private void drawAvatarPopup() {
      float[] var1 = this.panel(580.0F, 480.0F, "Картинка");
      String var2 = this.avatarTarget == MessengerApp.AvatarTarget.PROFILE
         ? "Ваша картинка, её видят все в мессенджере"
         : (this.avatarTarget == MessengerApp.AvatarTarget.NEW_GROUP ? "Картинка новой группы" : "Картинка группы");
      this.textMid(var2, var1[0] + 28.0F, var1[1] + 58.0F, 15.0F, -6056318, 0);
      float var3 = var1[0] + 28.0F;
      float var4 = var1[0] + 552.0F;
      this.button("Выбрать файл на компьютере", var3, var1[1] + 84.0F, var4, var1[1] + 130.0F, -2307672, -1847381, -1055018, 16.0F, this::avatarFromFile);
      this.mark("avatar-file", var3, var1[1] + 84.0F, var4, var1[1] + 130.0F);
      this.button("Вставить из буфера обмена", var3, var1[1] + 142.0F, var4, var1[1] + 188.0F, -14936044, -14607595, -1055018, 16.0F, this::avatarFromClipboard);
      this.mark("avatar-clipboard", var3, var1[1] + 142.0F, var4, var1[1] + 188.0F);
      this.note("картинка, скопированный файл (Ctrl+C в проводнике), путь или ссылка", var3, var1[1] + 192.0F, var4 - var3, 14.0F, -8227222, 1);
      this.field(this.urlField, var3, var1[1] + 226.0F, var4 - 150.0F, var1[1] + 268.0F, 14.0F, -1055018, -6056318, -14936044, -14936044, -2307672);
      this.mark("avatar-url-field", var3, var1[1] + 226.0F, var4 - 150.0F, var1[1] + 268.0F);
      this.button("Загрузить", var4 - 138.0F, var1[1] + 226.0F, var4, var1[1] + 268.0F, -14936044, -14607595, -1055018, 16.0F, this::avatarFromUrl);
      this.mark("avatar-url", var4 - 138.0F, var1[1] + 226.0F, var4, var1[1] + 268.0F);
      this.text("Файл можно просто перетащить на окно игры", var1[0] + 290.0F, var1[1] + 282.0F, 14.0F, -8227222, 1);
      String var5 = AvatarPicker.status();
      if (!var5.isEmpty()) {
         this.text(this.fit(var5, 14.0F, 520.0F), var1[0] + 290.0F, var1[1] + 322.0F, 14.0F, -998837, 1);
      }

      this.button("Убрать картинку", var3, var1[1] + 358.0F, var4, var1[1] + 398.0F, -10867154, -8766918, -1055018, 16.0F, this::removeAvatar);
      this.mark("avatar-remove", var3, var1[1] + 358.0F, var4, var1[1] + 398.0F);
      this.button("НАЗАД", var3, var1[1] + 414.0F, var4, var1[1] + 456.0F, -14936044, -14607595, -1055018, 15.0F, this::closePop);
   }

   private void drawMembers() {
      MessengerState.VirtualMembers var1 = MessengerState.virtualMembers;
      float[] var2 = this.panel(540.0F, 580.0F, "Кто в сети");
      if (var1 == null) {
         this.text("Загрузка…", var2[0] + 270.0F, var2[1] + 200.0F, 16.0F, -6056318, 1);
         this.button("Закрыть", var2[0] + 28.0F, var2[1] + 522.0F, var2[0] + 512.0F, var2[1] + 562.0F, -14936044, -14607595, -1055018, 15.0F, this::closePop);
      } else {
         this.textMid(this.fit(var1.title(), 17.0F, 484.0F), var2[0] + 28.0F, var2[1] + 62.0F, 17.0F, -1055018, 0);
         this.textMid("Сейчас в сети: " + var1.online(), var2[0] + 28.0F, var2[1] + 86.0F, 15.0F, -6056318, 0);
         float var3 = var2[1] + 104.0F;
         float var4 = var2[1] + 470.0F;
         float var5 = 44.0F;
         float var6 = Math.max(0.0F, var1.people().size() * var5 - (var4 - var3));
         this.popScroll = Math.max(0.0F, Math.min(var6, this.popScroll));
         this.wheel(var2[0] + 28.0F, var3, var2[0] + 512.0F, var4, var2x -> this.popScroll -= var2x * var5);
         this.clip(var2[0] + 28.0F, var3, var2[0] + 512.0F, var4);

         for (int var7 = 0; var7 < var1.people().size(); var7++) {
            MessengerState.Person var8 = var1.people().get(var7);
            float var9 = var3 + var7 * var5 - this.popScroll;
            if (!(var9 + var5 < var3) && !(var9 > var4)) {
               this.fill(var2[0] + 28.0F, var9, var2[0] + 512.0F, var9 + var5 - 4.0F, -14936044);
               this.avatar(0, var8.id(), var8.avatarVer(), var8.name(), var2[0] + 36.0F, var9 + 3.0F, 34.0F, var8.online(), false);
               this.text(this.fit(var8.name(), 15.0F, 380.0F), var2[0] + 82.0F, var9 + 7.0F, 15.0F, -1055018, 0);
               this.text("ID " + var8.id(), var2[0] + 82.0F, var9 + 23.0F, 13.0F, -6056318, 0);
            }
         }

         this.unclip();
         this.note("Кто здесь, решают сторона и подразделение: исключить из этого чата нельзя", var2[0] + 28.0F, var2[1] + 476.0F, 484.0F, 14.0F, -8227222, 0);
         this.button("Закрыть", var2[0] + 28.0F, var2[1] + 522.0F, var2[0] + 512.0F, var2[1] + 562.0F, -14936044, -14607595, -1055018, 15.0F, this::closePop);
      }
   }

   private void drawGroups() {
      float[] var1 = this.panel(660.0F, 620.0F, "Группы сервера");
      this.note("Откройте любую группу: там её участники, ссылка и удаление", var1[0] + 28.0F, var1[1] + 48.0F, 600.0F, 14.0F, -6056318, 0);
      float var2 = var1[1] + 80.0F;
      float var3 = var1[1] + 556.0F;
      float var4 = 56.0F;
      List var5 = MessengerState.ALL_GROUPS;
      if (var5.isEmpty()) {
         this.text("Групп пока нет", var1[0] + 330.0F, var2 + 80.0F, 15.0F, -6056318, 1);
      }

      float var6 = Math.max(0.0F, var5.size() * var4 - (var3 - var2));
      this.popScroll = Math.max(0.0F, Math.min(var6, this.popScroll));
      this.wheel(var1[0] + 28.0F, var2, var1[0] + 632.0F, var3, var2x -> this.popScroll -= var2x * var4);
      this.clip(var1[0] + 28.0F, var2, var1[0] + 632.0F, var3);

      for (int var7 = 0; var7 < var5.size(); var7++) {
         MessengerState.GroupRow var8 = (MessengerState.GroupRow)var5.get(var7);
         float var9 = var2 + var7 * var4 - this.popScroll;
         if (!(var9 + var4 < var2) && !(var9 > var3)) {
            this.fill(var1[0] + 28.0F, var9, var1[0] + 632.0F, var9 + var4 - 4.0F, -14936044);
            this.avatar(1, (int)var8.chat(), var8.avatarVer(), var8.title(), var1[0] + 36.0F, var9 + 4.0F, 44.0F, false, false);
            this.text(this.fit(var8.title(), 17.0F, 410.0F), var1[0] + 92.0F, var9 + 7.0F, 17.0F, -1055018, 0);
            this.text(this.fit("владелец " + var8.owner() + ", участников " + var8.members(), 14.0F, 410.0F), var1[0] + 92.0F, var9 + 30.0F, 14.0F, -6056318, 0);
            long var10 = var8.chat();
            String var12 = var8.title();
            this.button("Открыть", var1[0] + 520.0F, var9 + 10.0F, var1[0] + 624.0F, var9 + 40.0F, -14936044, -14607595, -1055018, 15.0F, () -> {
               MessengerState.groupInfo = null;
               this.renameField.set(var12);
               AppsClient.send("msg", 13, var2xx -> var2xx.writeLong(var10));
               this.openOver(MessengerApp.Pop.GROUP_INFO);
            });
            this.mark("mod-open:" + var7, var1[0] + 520.0F, var9 + 10.0F, var1[0] + 624.0F, var9 + 40.0F);
         }
      }

      this.unclip();
      this.button("Закрыть", var1[0] + 28.0F, var1[1] + 566.0F, var1[0] + 632.0F, var1[1] + 604.0F, -14936044, -14607595, -1055018, 15.0F, this::closePop);
   }

   private void drawMsgMenu() {
      MessengerState.Chat var1 = this.current();
      MessengerState.Msg var2 = this.menuMsg;
      if (var1 != null && var2 != null) {
         boolean var3 = var2.fromId == MessengerState.myId;
         ArrayList var4 = new ArrayList();
         var4.add(new Object[]{"Скопировать", (Runnable)() -> Minecraft.getInstance().keyboardHandler.setClipboard(var2.text), -1055018});
         if (var3) {
            var4.add(new Object[]{"Изменить", (Runnable)() -> {
               this.editingId = var2.id;
               this.input.set(var2.text);
               this.focus(this.input);
            }, -1055018});
            var4.add(new Object[]{"Удалить", (Runnable)() -> AppsClient.send("msg", 6, var2x -> {
               var2x.writeLong(var1.id);
               var2x.writeLong(var2.id);
            }), -2070182});
         }

         float var5 = 230.0F;
         float var6 = var4.size() * 42 + 4;
         float var7 = Math.max(8.0F, Math.min(this.menuX, this.W - var5 - 8.0F));
         float var8 = Math.max(8.0F, Math.min(this.menuY, this.H - var6 - 8.0F));
         this.absorb(0.0F, 0.0F, this.W, this.H, this::closePop);
         this.absorb(var7, var8, var7 + var5, var8 + var6, null);
         this.box(var7, var8, var7 + var5, var8 + var6);

         for (int var9 = 0; var9 < var4.size(); var9++) {
            Object[] var10 = (Object[])var4.get(var9);
            this.menuItem((String)var10[0], var7, var8 + 2.0F + var9 * 42, var5, (Runnable)var10[1], (Integer)var10[2]);
            this.mark("msgmenu:" + var9, var7, var8 + 2.0F + var9 * 42, var7 + var5, var8 + 42.0F + var9 * 42);
         }
      } else {
         this.pop = MessengerApp.Pop.NONE;
      }
   }

   public boolean testSelectType(int var1) {
      for (MessengerState.Chat var3 : MessengerState.sorted()) {
         if (var3.type == var1) {
            this.select(var3.id);
            return true;
         }
      }

      return false;
   }

   public boolean testSelect(long var1) {
      if (!MessengerState.CHATS.containsKey(var1)) {
         return false;
      } else {
         this.select(var1);
         return true;
      }
   }

   public long testOpenChat() {
      return this.openChat;
   }

   public int testChatCount() {
      return MessengerState.CHATS.size();
   }

   public int testMessageCount() {
      MessengerState.Chat var1 = this.current();
      return var1 == null ? -1 : var1.msgs.size();
   }

   public String testLastMessage() {
      MessengerState.Chat var1 = this.current();
      return var1 != null && !var1.msgs.isEmpty() ? var1.msgs.get(var1.msgs.size() - 1).text : "";
   }

   public boolean testLastImportant() {
      MessengerState.Chat var1 = this.current();
      return var1 != null && !var1.msgs.isEmpty() && var1.msgs.get(var1.msgs.size() - 1).important;
   }

   public boolean testMayAnnounce() {
      return this.mayAnnounce(this.current());
   }

   public static int testChatLines() {
      return MessengerState.chatLinesAdded;
   }

   public boolean testMuted() {
      MessengerState.Chat var1 = this.current();
      return var1 != null && MessengerState.muted(var1.id);
   }

   public void testSetMuted(boolean var1) {
      MessengerState.Chat var2 = this.current();
      if (var2 != null) {
         this.mute(var2.id, var1);
      }
   }

   public long testLastMessageId() {
      MessengerState.Chat var1 = this.current();
      return var1 != null && !var1.msgs.isEmpty() ? var1.msgs.get(var1.msgs.size() - 1).id : 0L;
   }

   public boolean testLastEdited() {
      MessengerState.Chat var1 = this.current();
      return var1 != null && !var1.msgs.isEmpty() && var1.msgs.get(var1.msgs.size() - 1).edited != 0L;
   }

   public String testPopup() {
      return this.pop.name();
   }

   public boolean testHasChat(int var1) {
      for (MessengerState.Chat var3 : MessengerState.CHATS.values()) {
         if (var3.type == var1) {
            return true;
         }
      }

      return false;
   }

   public int testBadge() {
      return MessengerState.badge;
   }

   public boolean testAvatarLoaded() {
      return AvatarCache.get(0, MessengerState.myId, MessengerState.myAvatarVer) != null;
   }

   public int testMyAvatarVer() {
      return MessengerState.myAvatarVer;
   }

   public boolean testIsMod() {
      return MessengerState.myMod;
   }

   public int testGroupLevel() {
      return MessengerState.groupInfo == null ? -1 : MessengerState.groupInfo.level;
   }

   public int testGroupMembers() {
      return MessengerState.groupInfo == null ? -1 : MessengerState.groupInfo.members.size();
   }

   public int testGroupRows() {
      return MessengerState.ALL_GROUPS.size();
   }

   public int testVirtualOnline() {
      return MessengerState.virtualMembers == null ? -1 : MessengerState.virtualMembers.online();
   }

   public String testMyNick() {
      return MessengerState.myNick;
   }

   public int testBlockedCount() {
      return MessengerState.BLOCKED.size();
   }

   public boolean testGroupLinkKnown() {
      return MessengerState.groupInfo != null && MessengerState.groupInfo.link.startsWith("flpv://join/");
   }

   public String testInputText() {
      return this.input.text;
   }

   public boolean testPrivateWith(int var1) {
      for (MessengerState.Chat var3 : MessengerState.CHATS.values()) {
         if (var3.type == 1 && var3.peerId == var1) {
            return true;
         }
      }

      return false;
   }

   public int testMyId() {
      return MessengerState.myId;
   }

   public void testRightClickLastMessage() {
      MessengerState.Chat var1 = this.current();
      if (var1 != null && !var1.msgs.isEmpty()) {
         float[] var2 = this.markPoint("msg:" + var1.msgs.get(var1.msgs.size() - 1).id);
         if (var2 != null) {
            this.testClick(var2[0], var2[1], 1);
         }
      }
   }

   private static enum AvatarTarget {
      PROFILE,
      NEW_GROUP,
      GROUP;
   }

   private record Layout(String text, int hash, float width, List<String> lines, String link, float bubbleW, float height) {
   }

   private static enum Pop {
      NONE,
      NEW_MENU,
      NEW_PRIVATE,
      NEW_GROUP,
      JOIN,
      PROFILE,
      CHAT_MENU,
      GROUP_INFO,
      MSG_MENU,
      CONFIRM,
      AVATAR,
      MEMBERS,
      GROUPS;
   }
}
