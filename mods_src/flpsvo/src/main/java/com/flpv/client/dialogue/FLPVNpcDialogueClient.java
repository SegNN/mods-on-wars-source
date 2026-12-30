package com.flpv.client.dialogue;

import com.flpv.client.FLPVKeyMappings;
import com.flpv.client.FLPVTeamSelectScreen;
import com.flpv.client.gui.rp.FLPVCharacterRegistrationScreen;
import com.flpv.client.gui.rp.FLPVPassportScreen;
import com.flpv.client.hud.BattleHud;
import com.flpv.client.ui.FLPVFont;
import com.flpv.network.FLPVNetwork;
import com.flpv.network.FLPVTeleportBasePacket;
import com.flpv.util.FLPVUtils;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.ClickEvent.Action;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

public final class FLPVNpcDialogueClient {
   private static boolean active = false;
   private static FLPVNpcDialogueClient.DialoguePhase currentPhase = FLPVNpcDialogueClient.DialoguePhase.NONE;
   private static Vec3 recruiterPos = null;
   private static final List<String> CURRENT_LINES = new ArrayList<>();
   private static final List<String> CURRENT_VOICES = new ArrayList<>();
   private static SoundInstance voicePlaying;
   private static int voicedLine = -1;
   private static final Map<String, Integer> VOICE_MS = Map.ofEntries(
      Map.entry("1_1", 5070),
      Map.entry("1_2", 6480),
      Map.entry("1_3", 4290),
      Map.entry("2_1", 5970),
      Map.entry("2_2", 5580),
      Map.entry("2_3", 3140),
      Map.entry("3_1", 4780),
      Map.entry("3_2", 4480),
      Map.entry("3_3", 5950),
      Map.entry("4_1", 4160),
      Map.entry("4_2", 3750),
      Map.entry("4_3", 6030),
      Map.entry("4_4", 5620),
      Map.entry("4_5", 3300),
      Map.entry("4_6", 2800),
      Map.entry("4_7", 2760),
      Map.entry("5_1", 3760),
      Map.entry("5_2", 3570),
      Map.entry("5_3", 3650),
      Map.entry("6_1", 2940),
      Map.entry("6_2", 3630),
      Map.entry("7_1", 6350),
      Map.entry("8_1", 4310)
   );
   private static final long VOICE_GAP_MS = 450L;
   private static int currentLineIndex = 0;
   private static long lastFrameTime = 0L;
   private static long activeLineElapsedMs = 0L;
   private static int lastSoundCharIndex = 0;
   private static boolean rulesLinkSent = false;
   private static boolean registered = false;
   private static boolean docsNeeded = true;
   private static boolean awaitingTeam = false;
   private static int skips = 0;
   public static final int LAST_CHANCE = 5;
   public static final String SEND_OFF_LINE = "По машинам! Отправляю тебя на базу!";
   private static final long SEND_OFF_LINGER_MS = 1600L;
   private static final long CHAR_SPEED_MS = 38L;
   private static final long LINE_LINGER_MS = 2800L;
   private static final double MAX_DIALOGUE_DIST_SQR = 36.0;
   private static final String BRAND = "FrontPoleMc";

   private static void line(String var0, String var1) {
      CURRENT_LINES.add(var1);
      CURRENT_VOICES.add(var0);
   }

   private static void playVoice(String var0) {
      stopVoice();
      Minecraft var1 = Minecraft.getInstance();
      if (var0 != null && var1.player != null) {
         Vec3 var2 = recruiterPos != null ? recruiterPos.add(0.0, 1.6, 0.0) : var1.player.getEyePosition();
         voicePlaying = new SimpleSoundInstance(
            SoundEvent.createVariableRangeEvent(new ResourceLocation("flpv", "recruiter." + var0)),
            SoundSource.VOICE,
            1.0F,
            1.0F,
            RandomSource.create(),
            var2.x,
            var2.y,
            var2.z
         );
         var1.getSoundManager().play(voicePlaying);
      }
   }

   private static void stopVoice() {
      if (voicePlaying != null) {
         Minecraft.getInstance().getSoundManager().stop(voicePlaying);
      }

      voicePlaying = null;
   }

   private static long lineMs(int var0) {
      String var1 = var0 < CURRENT_VOICES.size() ? CURRENT_VOICES.get(var0) : null;
      Integer var2 = var1 == null ? null : VOICE_MS.get(var1);
      if (var2 != null) {
         return var2.intValue() + ("По машинам! Отправляю тебя на базу!".equals(CURRENT_LINES.get(var0)) ? 1600L : 450L);
      } else {
         String var3 = CURRENT_LINES.get(var0);
         return var3.length() * 38L + ("По машинам! Отправляю тебя на базу!".equals(var3) ? 1600L : 2800L);
      }
   }

   private FLPVNpcDialogueClient() {
   }

   public static void startRecruiterDialogue(Vec3 var0, int var1, boolean var2, boolean var3) {
      startRecruiterDialogue(var0, var1, var2, var3, 0);
   }

   public static void startRecruiterDialogue(Vec3 var0, int var1, boolean var2, boolean var3, int var4) {
      skips = var4;
      if (var1 == 3) {
         awaitingTeam = false;
         active = true;
         recruiterPos = var0;
         startPhase(FLPVNpcDialogueClient.DialoguePhase.SKIPPED);
      } else if (!active || currentLineIndex >= CURRENT_LINES.size() || CURRENT_LINES.isEmpty()) {
         if (!(Minecraft.getInstance().screen instanceof FLPVTeamSelectScreen)) {
            registered = var2;
            docsNeeded = var3;
            awaitingTeam = false;
            active = true;
            recruiterPos = var0;
            if (var1 == 0) {
               startPhase(var4 > 0 ? FLPVNpcDialogueClient.DialoguePhase.RETRY_TEAM : FLPVNpcDialogueClient.DialoguePhase.LORE);
            } else if (var1 == 1) {
               startPhase(FLPVNpcDialogueClient.DialoguePhase.DOCS);
            } else if (var1 == 4) {
               registered = false;
               startPhase(FLPVNpcDialogueClient.DialoguePhase.OUTRO);
            } else {
               startPhase(FLPVNpcDialogueClient.DialoguePhase.ALREADY);
            }
         }
      }
   }

   public static void startPhase(FLPVNpcDialogueClient.DialoguePhase var0) {
      currentPhase = var0;
      CURRENT_LINES.clear();
      CURRENT_VOICES.clear();
      voicedLine = -1;
      stopVoice();
      currentLineIndex = 0;
      activeLineElapsedMs = 0L;
      lastFrameTime = System.currentTimeMillis();
      lastSoundCharIndex = 0;
      rulesLinkSent = false;
      switch (var0) {
         case LORE:
            line("1_1", "О, новенький! Здравия желаю, боец. Добро пожаловать на FrontPoleMc.");
            line("1_2", "Тут без шуток — НАТО и Россия бьются за каждый метр. Зима, лёд, сплошной фронт.");
            line("1_3", "Так что сначала главное: за кого воюешь? Выбирай сторону.");
            break;
         case DOCS:
            line("3_1", "Вот это по-нашему! Теперь бумажная часть — без неё никуда.");
            line("3_2", "Оформим тебе паспорт и личное дело, чтоб в штабе знали, кто ты такой.");
            line("3_3", "Пиши имя, фамилию и возраст. Только нормальные, боевые — не «Нагибатор три тысячи».");
            break;
         case ALREADY:
            line("2_1", "Боец, да ты уже у нас в списках! Дело лежит, второй раз не оформляем.");
            line("2_2", "Документы при тебе — открой радиальное меню (КНОПКА " + radialKey() + "): там паспорт, трудовая и отчётная книжка.");
            line("2_3", "Давай, не задерживайся. Удачи на передовой!");
            break;
         case SKIPPED:
            if (skips >= 5) {
               line("5_2", "Ты опять уходишь от ответа? Последний раз спрашиваю.");
               line("5_3", "Не выберешь сейчас — пойдёшь отсюда и начнёшь всё по новой.");
            } else {
               line("5_1", "Э, куда? Сторону-то не выбрал. Давай ещё раз.");
            }
            break;
         case RETRY_TEAM:
            if (skips >= 5) {
               line("6_2", "Последний шанс, боец. Выбирай — или на выход.");
            } else {
               line("6_1", "Ну что, надумал? За кого воюешь?");
            }
            break;
         case RETRY_DOCS:
            line("7_1", "Так, тут пусто. Видать, ошибся — давай заново, аккуратно.");
            break;
         case OUTRO:
            if (registered) {
               line("4_2", "Переписал, готово. Новые данные уже в деле.");
            } else {
               line("4_1", "Готово! Всё, ты теперь наш — полноценный боец.");
            }

            line("4_3", "Правила и устав я тебе в чат скинул. Прочитай — потом не говори, что не знал.");
            line("4_4", "Отчётная книжка в радиальном меню (КНОПКА " + radialKey() + "): там твои нормативы. Выполнишь — получишь звание.");
            if (registered) {
               line("4_7", "Удачи на передовой. Служи достойно!");
            } else {
               line("4_5", "Ну всё, бывай, боец. Хорошей игры!");
               line("4_6", "По машинам! Отправляю тебя на базу!");
            }
            break;
         case NONE:
            active = false;
      }
   }

   private static String radialKey() {
      try {
         return FLPVKeyMappings.QUICK_ACCESS.getTranslatedKeyMessage().getString().toUpperCase(Locale.ROOT);
      } catch (RuntimeException var1) {
         return "Y";
      }
   }

   private static void drawBody(FLPVFont var0, PoseStack var1, String var2, int var3, float var4, float var5, int var6, int var7) {
      var3 = Math.max(0, Math.min(var3, var2.length()));
      int var8 = 0;

      while (var8 < var3) {
         int var9 = var2.indexOf("FrontPoleMc", var8);
         int var10 = Math.min(var3, var9 < 0 ? var2.length() : var9);
         if (var10 > var8) {
            String var11 = var2.substring(var8, var10);
            var0.drawWithShadow(var1, var11, var4, var5, var6);
            var4 += var0.getWidth(var11);
         }

         if (var9 < 0 || var9 >= var3) {
            break;
         }

         String var13 = var2.substring(var9, Math.min(var3, var9 + "FrontPoleMc".length()));
         var0.drawWithShadow(var1, var13, var4, var5, var7);
         var4 += var0.getWidth(var13);
         var8 = var9 + "FrontPoleMc".length();
      }
   }

   public static void onTeamSelected() {
      if (active && awaitingTeam) {
         awaitingTeam = false;
         registered = false;
         startPhase(docsNeeded ? FLPVNpcDialogueClient.DialoguePhase.DOCS : FLPVNpcDialogueClient.DialoguePhase.ALREADY);
      }
   }

   public static boolean onTeamSkipped() {
      if (active && awaitingTeam) {
         awaitingTeam = false;
         stopDialogue();
         return true;
      } else {
         return false;
      }
   }

   public static int skips() {
      return skips;
   }

   public static void onPassportSubmitted() {
      if (active && (currentPhase == FLPVNpcDialogueClient.DialoguePhase.DOCS || currentPhase == FLPVNpcDialogueClient.DialoguePhase.RETRY_DOCS)) {
         startPhase(FLPVNpcDialogueClient.DialoguePhase.OUTRO);
      }
   }

   public static void onPassportCancelled() {
      if (active && (currentPhase == FLPVNpcDialogueClient.DialoguePhase.DOCS || currentPhase == FLPVNpcDialogueClient.DialoguePhase.RETRY_DOCS)) {
         startPhase(FLPVNpcDialogueClient.DialoguePhase.RETRY_DOCS);
      }
   }

   public static void onPassportClosed() {
   }

   public static boolean isActive() {
      return active;
   }

   public static FLPVNpcDialogueClient.DialoguePhase getCurrentPhase() {
      return currentPhase;
   }

   public static void stopDialogue() {
      stopVoice();
      active = false;
      awaitingTeam = false;
      currentPhase = FLPVNpcDialogueClient.DialoguePhase.NONE;
      recruiterPos = null;
      activeLineElapsedMs = 0L;
      lastFrameTime = 0L;
   }

   public static void renderHud(GuiGraphics var0, int var1, int var2, int var3) {
      if (active && currentLineIndex < CURRENT_LINES.size()) {
         Minecraft var4 = Minecraft.getInstance();
         if (var4 != null && var4.player != null) {
            if (recruiterPos != null && var4.player.position().distanceToSqr(recruiterPos) > 36.0) {
               Vec3 var37 = recruiterPos;
               stopDialogue();
               recruiterPos = var37;
               playVoice("8_1");
               recruiterPos = null;
               var4.player
                  .displayClientMessage(
                     Component.literal(
                        "§c[Вербовщик] Эй, боец, ты куда? Вернись, мы не договорили! Вы отошли слишком далеко от вербовщика. Подойдите ближе, чтобы продолжить диалог."
                     ),
                     false
                  );
               var4.player.displayClientMessage(Component.literal("§cПодойдите ближе к вербовщику, чтобы продолжить диалог."), true);
            } else {
               boolean var5 = var4.screen != null
                  && (var4.screen instanceof ChatScreen || var4.screen instanceof PauseScreen || var4.screen instanceof FLPVPassportScreen);
               long var6 = System.currentTimeMillis();
               if (lastFrameTime == 0L) {
                  lastFrameTime = var6;
               }

               long var8 = Math.max(0L, Math.min(100L, var6 - lastFrameTime));
               lastFrameTime = var6;
               if (!var5) {
                  activeLineElapsedMs += var8;
               }

               if (currentPhase == FLPVNpcDialogueClient.DialoguePhase.OUTRO && currentLineIndex == 1 && !rulesLinkSent) {
                  rulesLinkSent = true;
                  MutableComponent var10 = Component.literal(
                        "§6[Штабной Вербовщик] §fОбязательно ознакомьтесь с правилами и уставом: §b§nhttps://frontpole.ru/rules"
                     )
                     .withStyle(
                        var0x -> var0x.withClickEvent(new ClickEvent(Action.OPEN_URL, "https://frontpole.ru/rules"))
                           .withHoverEvent(
                              new HoverEvent(
                                 net.minecraft.network.chat.HoverEvent.Action.SHOW_TEXT, Component.literal("§eНажмите, чтобы открыть правила и устав")
                              )
                           )
                     );
                  var4.player.sendSystemMessage(var10);
               }

               String var38 = CURRENT_LINES.get(currentLineIndex);
               if (var38 != null && !var38.isBlank()) {
                  int var11 = var38.length();
                  long var12 = lineMs(currentLineIndex);
                  if (voicedLine != currentLineIndex && !var5) {
                     voicedLine = currentLineIndex;
                     playVoice(CURRENT_VOICES.get(currentLineIndex));
                  }

                  if (!var5 && activeLineElapsedMs > var12) {
                     currentLineIndex++;
                     activeLineElapsedMs = 0L;
                     lastSoundCharIndex = 0;
                     if (currentLineIndex >= CURRENT_LINES.size()) {
                        FLPVNpcDialogueClient.DialoguePhase var39 = currentPhase;
                        if (var39 == FLPVNpcDialogueClient.DialoguePhase.LORE || var39 == FLPVNpcDialogueClient.DialoguePhase.RETRY_TEAM) {
                           awaitingTeam = true;
                           var4.setScreen(new FLPVTeamSelectScreen());
                        } else if (var39 == FLPVNpcDialogueClient.DialoguePhase.DOCS || var39 == FLPVNpcDialogueClient.DialoguePhase.RETRY_DOCS) {
                           var4.setScreen(new FLPVCharacterRegistrationScreen());
                        } else if (var39 == FLPVNpcDialogueClient.DialoguePhase.OUTRO) {
                           stopDialogue();
                           if (!registered) {
                              FLPVNetwork.sendToServerSafe(new FLPVTeleportBasePacket());
                           }
                        } else if (var39 == FLPVNpcDialogueClient.DialoguePhase.ALREADY || var39 == FLPVNpcDialogueClient.DialoguePhase.SKIPPED) {
                           stopDialogue();
                        }

                        return;
                     }

                     var38 = CURRENT_LINES.get(currentLineIndex);
                     var11 = var38.length();
                     var12 = lineMs(currentLineIndex);
                     voicedLine = currentLineIndex;
                     playVoice(CURRENT_VOICES.get(currentLineIndex));
                  }

                  boolean var14 = CURRENT_VOICES.get(currentLineIndex) != null;
                  int var15 = var14 ? var11 : Math.min(var11, (int)(activeLineElapsedMs / 38L));
                  if (!var14 && !var5 && var15 > lastSoundCharIndex) {
                     for (int var16 = lastSoundCharIndex; var16 < var15; var16++) {
                        char var17 = var38.charAt(var16);
                        if (!Character.isWhitespace(var17)) {
                           float var18 = 1.4F + var16 % 5 * 0.08F;
                           var4.player.playSound((SoundEvent)SoundEvents.NOTE_BLOCK_HAT.get(), 0.16F, var18);
                           break;
                        }
                     }

                     lastSoundCharIndex = var15;
                  }

                  int var40 = BattleHud.compassGuiY(var3);
                  float var41 = 1.0F;
                  if (activeLineElapsedMs < 200L) {
                     var41 = (float)activeLineElapsedMs / 200.0F;
                  } else if (activeLineElapsedMs > var12 - 300L) {
                     var41 = (float)(var12 - activeLineElapsedMs) / 300.0F;
                  }

                  var41 = Math.max(0.0F, Math.min(1.0F, var41));
                  if (!(var41 < 0.03F)) {
                     FLPVFont var43 = FLPVFont.getNoAA(9.0F);
                     String var19 = "[ШТАБНОЙ ВЕРБОВЩИК] ";
                     float var20 = FLPVUtils.getGuiScaleCompensation();
                     float var21 = Math.max(120.0F, var1 * 0.86F / var20);
                     List var22 = var43.wrap(var19 + var38, var21);
                     int var23 = var43.getLineHeight() + 1;
                     int var24 = var40 - 40 - (var22.size() - 1) * var23;
                     PoseStack var25 = var0.pose();
                     var25.pushPose();
                     if (var20 != 1.0F) {
                        float var26 = var1 / 2.0F;
                        var25.translate(var26, var24, 0.0F);
                        var25.scale(var20, var20, 1.0F);
                        var25.translate(-var26, -var24, 0.0F);
                     }

                     int var44 = (int)(255.0F * var41) << 24 | 2278750;
                     int var27 = (int)(255.0F * var41) << 24 | 15987958;
                     int var28 = (int)(255.0F * var41) << 24 | 3056127;
                     int var29 = var19.length() + var15;

                     for (int var31 = 0; var31 < var22.size(); var31++) {
                        String var32 = (String)var22.get(var31);
                        String var33 = var32.substring(0, Math.min(var32.length(), Math.max(0, var29)));
                        var29 -= var32.length() + 1;
                        float var30 = var43.getWidth(var32);
                        float var34 = (var1 - var30) / 2.0F;
                        float var35 = var24 + var31 * var23;
                        if (var31 == 0) {
                           String var36 = var33.substring(0, Math.min(var33.length(), var19.length()));
                           var43.drawWithShadow(var25, var36, var34, var35, var44);
                           if (var33.length() > var19.length()) {
                              drawBody(
                                 var43,
                                 var25,
                                 var32.substring(Math.min(var32.length(), var19.length())),
                                 var33.length() - var19.length(),
                                 var34 + var43.getWidth(var19),
                                 var35,
                                 var27,
                                 var28
                              );
                           }
                        } else if (!var33.isEmpty()) {
                           drawBody(var43, var25, var32, var33.length(), var34, var35, var27, var28);
                        }

                        if (var29 < 0) {
                           break;
                        }
                     }

                     var25.popPose();
                  }
               }
            }
         }
      }
   }

   public static enum DialoguePhase {
      NONE,
      LORE,
      DOCS,
      OUTRO,
      RETRY_DOCS,
      SKIPPED,
      RETRY_TEAM,
      ALREADY;
   }
}
