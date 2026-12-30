package com.flpv.network;

import com.flpv.data.FLPVRanks;
import com.flpv.data.FLPVSignatureData;
import com.flpv.data.FLPVTeam;
import com.flpv.server.FLPVAuthStorage;
import com.flpv.server.FLPVLevels;
import com.flpv.server.FLPVTeams;
import com.flpv.server.FLPVUserDataManager;
import com.flpv.server.interaction.FLPVRecruiterSessions;
import com.flpv.server.interaction.FLPVServerInteractionHandler;
import com.flpv.server.network.ServerNetworkHelper;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent.Context;

public record FLPVRegisterRPC2SPacket(String firstName, String lastName, int age, String gender, byte[] signature) {
   public static final int NAME_MIN = 2;
   public static final int NAME_MAX = 16;
   public static final int AGE_MIN = 18;
   public static final int AGE_MAX = 63;

   public static void encode(FLPVRegisterRPC2SPacket var0, FriendlyByteBuf var1) {
      var1.writeUtf(var0.firstName != null ? var0.firstName : "", 64);
      var1.writeUtf(var0.lastName != null ? var0.lastName : "", 64);
      var1.writeVarInt(var0.age);
      var1.writeUtf(var0.gender != null ? var0.gender : "МУЖСКОЙ", 16);
      var1.writeByteArray(var0.signature != null ? var0.signature : FLPVSignatureData.EMPTY);
   }

   public static FLPVRegisterRPC2SPacket decode(FriendlyByteBuf var0) {
      String var1 = var0.readUtf(64);
      String var2 = var0.readUtf(64);
      int var3 = var0.readVarInt();
      String var4 = var0.readUtf(16);
      byte[] var5 = var0.readByteArray(732);
      return new FLPVRegisterRPC2SPacket(var1, var2, var3, var4, var5);
   }

   public static void handle(FLPVRegisterRPC2SPacket var0, Supplier<Context> var1) {
      Context var2 = (Context)var1.get();
      var2.enqueueWork(
         () -> {
            ServerPlayer var2x = var2.getSender();
            if (var2x != null && FLPVAuthStorage.isAuthenticated(var2x.getUUID())) {
               FLPVRecruiterSessions.Result var3 = FLPVRecruiterSessions.checkRegister(var2x);
               if (var3 != FLPVRecruiterSessions.Result.OK) {
                  var2x.sendSystemMessage(Component.literal("§c[Штаб] " + describe(var3)));
               } else {
                  String var4 = sanitizeName(var0.firstName);
                  String var5 = sanitizeName(var0.lastName);
                  if (var4 == null || var5 == null) {
                     var2x.sendSystemMessage(Component.literal("§c[Штаб] Имя и фамилия: 2-16 букв (допустим дефис), без цифр и символов."));
                  } else if (var0.age < 18 || var0.age > 63) {
                     var2x.sendSystemMessage(Component.literal("§c[Штаб] Возраст должен быть от 18 до 63 лет."));
                  } else if (!FLPVSignatureData.isValid(var0.signature)) {
                     var2x.sendSystemMessage(Component.literal("§c[Штаб] Подпись не принята: распишитесь на анкете."));
                  } else {
                     String var6 = "ЖЕНСКИЙ".equalsIgnoreCase(var0.gender) ? "ЖЕНСКИЙ" : "МУЖСКОЙ";
                     FLPVUserDataManager.UserData var7 = FLPVUserDataManager.getUserData(var2x.getUUID(), var2x.getGameProfile().getName());
                     var7.firstName = var4;
                     var7.lastName = var5;
                     var7.age = var0.age;
                     var7.gender = var6;
                     var7.signature = FLPVSignatureData.toBase64(var0.signature);
                     var7.factionJoinDate = new SimpleDateFormat("dd.MM.yyyy").format(new Date());
                     FLPVUserDataManager.saveUserData(var2x.getGameProfile().getName(), var7);
                     FLPVUserDataManager.triggerSync(var2x);
                     FLPVRecruiterSessions.onRegistered(var2x);
                     if (FLPVTeams.refreshUniform(var2x.getUUID())) {
                        ServerNetworkHelper.sendUniformsToAll(var2x.server);
                     }

                     var2x.refreshTabListName();
                     var2x.sendSystemMessage(
                        Component.literal("§a[Штаб] Личное дело успешно оформлено: §e" + var5 + " " + var4 + " §7(" + var0.age + " лет, " + var6 + ")")
                     );
                     var2x.sendSystemMessage(Component.literal("§a[Штаб] Вам выдан паспорт гражданина. Открыть: §6радиальное меню (Y) › «ПАСПОРТ»§a."));
                     FLPVTeam var8 = FLPVTeams.teamOf(var2x);
                     FLPVRanks.Rank var9 = FLPVLevels.getRank(var2x.getUUID());
                     FLPVServerInteractionHandler.openPassport(var2x, var2x, var7, var8, var9);
                  }
               }
            }
         }
      );
      var2.setPacketHandled(true);
   }

   private static String describe(FLPVRecruiterSessions.Result var0) {
      return switch (var0) {
         case NO_SESSION -> "Подойдите к вербовщику и начните разговор заново.";
         case TOO_FAR -> "Вы слишком далеко от вербовщика.";
         case ALREADY_REGISTERED -> "Ваше личное дело уже оформлено. Изменить его может только администрация.";
         case NO_TEAM -> "Сначала выберите сторону конфликта.";
         case COOLDOWN -> "Не так быстро, боец. Повторите через несколько секунд.";
         default -> "Анкета отклонена.";
      };
   }

   static String sanitizeName(String var0) {
      if (var0 == null) {
         return null;
      } else {
         String var1 = var0.trim();
         if (var1.length() >= 2 && var1.length() <= 16) {
            StringBuilder var2 = new StringBuilder(var1.length());
            boolean var3 = true;

            for (int var4 = 0; var4 < var1.length(); var4++) {
               char var5 = var1.charAt(var4);
               if (var5 == '-') {
                  if (var3) {
                     return null;
                  }

                  var2.append('-');
                  var3 = true;
               } else {
                  if (!Character.isLetter(var5)) {
                     return null;
                  }

                  var2.append(var3 ? Character.toUpperCase(var5) : Character.toLowerCase(var5));
                  var3 = false;
               }
            }

            return var3 ? null : var2.toString();
         } else {
            return null;
         }
      }
   }
}
