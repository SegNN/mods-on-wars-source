package com.flpv.economy;

import com.flpv.apps.FLPVApps;
import com.flpv.apps.FLPVJson;
import com.flpv.haul.FLPVTrucker;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.ugon.FLPVUgonka;
import com.flpv.ugon.FLPVUgonkaTurnIn;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVSkills {
   public static final int MAX_LEVEL = 5;
   public static final int[] BONUS_PERCENT = new int[]{0, 5, 10, 20, 25, 30};
   public static final double THRESHOLD_SCALE = 2.5;
   private static FLPVSkills.State state;
   private static boolean dirty;
   public static final int LIMIT_PER_LEVEL = 150;

   private FLPVSkills() {
   }

   private static Path file() {
      return FLPVJson.dir().resolve("skills.json");
   }

   private static synchronized FLPVSkills.State state() {
      if (state == null) {
         FLPVSkills.State var0 = FLPVJson.read(file(), FLPVSkills.State.class);
         if (var0 == null) {
            var0 = new FLPVSkills.State();
         }

         if (var0.players == null) {
            var0.players = new HashMap<>();
         }

         state = var0;
      }

      return state;
   }

   public static synchronized void resetForTests() {
      state = new FLPVSkills.State();
      dirty = true;
      save();
   }

   private static synchronized void save() {
      if (state != null) {
         FLPVJson.write(file(), state, true);
      }

      dirty = false;
   }

   public static synchronized boolean clear(UUID var0) {
      if (var0 != null && state().players.remove(var0.toString()) != null) {
         save();
         return true;
      } else {
         return false;
      }
   }

   public static int threshold(FLPVSkills.Skill var0, int var1) {
      if (var1 <= 0) {
         return 0;
      } else if (var0.steps != null) {
         return (int)Math.round(var0.steps[Math.min(var1, var0.steps.length) - 1] * (var0 == FLPVSkills.Skill.TRUCK ? 1.0 : 2.5));
      } else {
         double var2 = var0.first;
         if (var1 >= 2) {
            var2 = var0.first * 2.0;
         }

         for (int var4 = 3; var4 <= var1; var4++) {
            var2 *= 1.4;
         }

         return (int)Math.round(var2 * 2.5);
      }
   }

   public static int levelFor(FLPVSkills.Skill var0, int var1) {
      int var2 = 0;

      while (var2 < 5 && var1 >= threshold(var0, var2 + 1)) {
         var2++;
      }

      return var2;
   }

   public static synchronized int count(UUID var0, FLPVSkills.Skill var1) {
      int[] var2 = state().players.get(var0.toString());
      return var2 != null && var2.length > var1.ordinal() ? var2[var1.ordinal()] : 0;
   }

   public static int level(UUID var0, FLPVSkills.Skill var1) {
      return levelFor(var1, count(var0, var1));
   }

   public static double multiplier(UUID var0, FLPVSkills.Skill var1) {
      return 1.0 + BONUS_PERCENT[level(var0, var1)] / 100.0;
   }

   public static int limitPerLevel() {
      return (int)FLPVJobIncome.scale(150L);
   }

   public static long limitBonus(UUID var0, FLPVSkills.Skill var1) {
      return var0 == null ? 0L : 150L * level(var0, var1);
   }

   public static long baseLimit(FLPVSkills.Skill var0) {
      return switch (var0) {
         case MACHINE -> FLPVJobIncome.cap(833L);
         case MINE -> FLPVJobIncome.cap(1000L);
         case UGON -> FLPVJobIncome.cap((long)Math.max(0, FLPVUgonka.config().hourlyLimitDollars));
         case TRUCK -> FLPVJobIncome.cap((long)Math.max(0, FLPVTrucker.config().hourCap));
      };
   }

   public static int add(ServerPlayer var0, FLPVSkills.Skill var1, int var2) {
      if (var0 != null && var2 > 0) {
         int var3;
         int var4;
         int var5;
         synchronized (FLPVSkills.class) {
            int[] var7 = state().players.computeIfAbsent(var0.getUUID().toString(), var0x -> new int[FLPVSkills.Skill.values().length]);
            if (var7.length < FLPVSkills.Skill.values().length) {
               int[] var8 = new int[FLPVSkills.Skill.values().length];
               System.arraycopy(var7, 0, var8, 0, var7.length);
               var7 = var8;
               state().players.put(var0.getUUID().toString(), var8);
            }

            var3 = levelFor(var1, var7[var1.ordinal()]);
            var7[var1.ordinal()] = (int)Math.min(2147483647L, (long)var7[var1.ordinal()] + var2);
            var5 = var7[var1.ordinal()];
            var4 = levelFor(var1, var5);
            save();
         }

         if (var4 > var3) {
            var0.sendSystemMessage(
               Component.literal(
                  "§6§l★ Навык «"
                     + var1.title
                     + "» повышен до "
                     + var4
                     + " уровня! §r§aЗаработок на этой работе +"
                     + BONUS_PERCENT[var4]
                     + " %, лимит в час +"
                     + limitPerLevel() * var4
                     + " $."
               )
            );
            var0.displayClientMessage(Component.literal("§6Навык «" + var1.title + "»: уровень " + var4 + " (+" + BONUS_PERCENT[var4] + " %)"), true);
            var0.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.MASTER, 0.8F, 1.0F);
            FLPVActionLog.log(var0.getGameProfile().getName(), "Навык", "уровень навыка", var1.title + " " + var4 + " (" + var5 + " " + var1.unit + ")");
         }

         return var4;
      } else {
         return 0;
      }
   }

   private static long[] hour(ServerPlayer var0, FLPVSkills.Skill var1) {
      UUID var2 = var0.getUUID();

      return switch (var1) {
         case MACHINE -> {
            long[] var8;
            synchronized (FLPVFactoryPlant.class) {
               var8 = FLPVFactoryPlant.EARNED.get(var2);
            }

            yield new long[]{
               FLPVJobIncome.capMachine(FLPVFactoryPlant.hourCap(var2)),
               FLPVJobIncome.capMachine(150L),
               FLPVJobIncome.scaleMachine(FLPVFactoryPlant.earnedInHour(var2)),
               minutes(var8),
               FLPVJobIncome.overCapPercent()
            };
         }
         case MINE -> {
            long[] var7 = FLPVMineManager.SOLD.get(var2);
            int var4 = minutes(var7);
            yield new long[]{
               FLPVJobIncome.cap(FLPVUnitPerks.mineCap(var0, 1000L) + limitBonus(var2, var1)),
               limitPerLevel(),
               var4 > 0 ? var7[1] : 0L,
               var4,
               FLPVJobIncome.overCapPercent()
            };
         }
         case UGON -> {
            int var3 = FLPVUgonkaTurnIn.hourLimit(var2);
            yield var3 <= 0
               ? new long[]{0L, 0L, 0L, 0L, 0L}
               : new long[]{var3, limitPerLevel(), Math.max(0, var3 - FLPVUgonkaTurnIn.hourLeft(var2)), FLPVUgonkaTurnIn.minutesToFree(var2), 0L};
         }
         case TRUCK -> new long[]{FLPVTrucker.hourLimit(var2), limitPerLevel(), FLPVTrucker.earnedThisHour(var2), 0L, 0L};
      };
   }

   private static int minutes(long[] var0) {
      long var1 = var0 == null ? 0L : var0[0] + 3600000L - System.currentTimeMillis();
      return var1 <= 0L ? 0 : (int)((var1 + 59999L) / 60000L);
   }

   public static void handle(ServerPlayer var0, int var1, FriendlyByteBuf var2) {
      if (var1 == 1 && var0 != null) {
         int[] var3 = new int[FLPVSkills.Skill.values().length];

         for (FLPVSkills.Skill var7 : FLPVSkills.Skill.values()) {
            var3[var7.ordinal()] = count(var0.getUUID(), var7);
         }

         long[][] var9 = new long[FLPVSkills.Skill.values().length][];

         for (FLPVSkills.Skill var8 : FLPVSkills.Skill.values()) {
            var9[var8.ordinal()] = hour(var0, var8);
         }

         FLPVApps.send(var0, "skl", 1, var2x -> {
            var2x.writeVarInt(5);

            for (int var3x = 0; var3x <= 5; var3x++) {
               var2x.writeVarInt(BONUS_PERCENT[var3x]);
            }

            var2x.writeVarInt(FLPVSkills.Skill.values().length);

            for (FLPVSkills.Skill var6 : FLPVSkills.Skill.values()) {
               var2x.writeUtf(var6.id, 16);
               var2x.writeUtf(var6.title, 32);
               var2x.writeUtf(var6.unit, 16);
               var2x.writeVarInt(var3[var6.ordinal()]);
               var2x.writeVarInt(levelFor(var6, var3[var6.ordinal()]));

               for (int var7x = 1; var7x <= 5; var7x++) {
                  var2x.writeVarInt(threshold(var6, var7x));
               }
            }

            var2x.writeVarInt(limitPerLevel());

            for (FLPVSkills.Skill var15 : FLPVSkills.Skill.values()) {
               var2x.writeVarLong(baseLimit(var15));
            }

            for (long[] var16 : var9) {
               var2x.writeVarLong(var16[0]);
               var2x.writeVarLong(var16[1]);
               var2x.writeVarLong(var16[2]);
               var2x.writeVarInt((int)var16[3]);
               var2x.writeVarInt((int)var16[4]);
            }
         });
      }
   }

   public static String describe(UUID var0) {
      StringBuilder var1 = new StringBuilder("§6§l══ НАВЫКИ ══");

      for (FLPVSkills.Skill var5 : FLPVSkills.Skill.values()) {
         int var6 = count(var0, var5);
         int var7 = levelFor(var5, var6);
         var1.append("\n§e")
            .append(var5.title)
            .append(" §7— уровень §f")
            .append(var7)
            .append("/")
            .append(5)
            .append(var7 > 0 ? " §a(+" + BONUS_PERCENT[var7] + " % к заработку, +" + limitPerLevel() * var7 + " $ к лимиту в час)" : " §8(бонуса нет)");
         if (var7 < 5) {
            int var8 = threshold(var5, var7);
            int var9 = threshold(var5, var7 + 1);
            var1.append("\n  ")
               .append(bar(var6 - var8, var9 - var8))
               .append(" §f")
               .append(var6)
               .append("§7/")
               .append(var9)
               .append(" ")
               .append(var5.unit)
               .append(" §8→ ур. ")
               .append(var7 + 1)
               .append(" (+")
               .append(BONUS_PERCENT[var7 + 1])
               .append(" %, +")
               .append(limitPerLevel() * (var7 + 1))
               .append(" $ к лимиту)");
         } else {
            var1.append("\n  ").append(bar(1, 1)).append(" §aмаксимум (").append(var6).append(" ").append(var5.unit).append(")");
         }
      }

      return var1.toString();
   }

   private static String bar(int var0, int var1) {
      byte var2 = 20;
      int var3 = var1 <= 0 ? var2 : (int)Math.max(0.0, Math.min((double)var2, Math.floor((double)var0 * var2 / var1)));
      return "§a" + "|".repeat(var3) + "§8" + "|".repeat(var2 - var3);
   }

   @SubscribeEvent
   public static void commands(RegisterCommandsEvent var0) {
      for (String var4 : new String[]{"skills", "навыки"}) {
         LiteralArgumentBuilder var5 = (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(var4).executes(var0x -> {
               ServerPlayer var1 = ((CommandSourceStack)var0x.getSource()).getPlayerOrException();
               var1.sendSystemMessage(Component.literal(describe(var1.getUUID())));
               return 1;
            }))
            .then(
               ((LiteralArgumentBuilder)Commands.literal("set").requires(var0x -> var0x.hasPermission(3)))
                  .then(
                     Commands.argument("player", EntityArgument.player())
                        .then(
                           Commands.argument("job", StringArgumentType.word())
                              .then(
                                 Commands.argument("count", IntegerArgumentType.integer(0))
                                    .executes(
                                       var0x -> {
                                          ServerPlayer var1 = EntityArgument.getPlayer(var0x, "player");
                                          FLPVSkills.Skill var2 = FLPVSkills.Skill.byId(StringArgumentType.getString(var0x, "job"));
                                          if (var2 == null) {
                                             ((CommandSourceStack)var0x.getSource()).sendFailure(Component.literal("Навык: machine | mine | ugon | truck"));
                                             return 0;
                                          } else {
                                             int var3 = IntegerArgumentType.getInteger(var0x, "count");
                                             synchronized (FLPVSkills.class) {
                                                int[] var5x = state()
                                                   .players
                                                   .computeIfAbsent(var1.getUUID().toString(), var0xx -> new int[FLPVSkills.Skill.values().length]);
                                                if (var5x.length < FLPVSkills.Skill.values().length) {
                                                   var5x = Arrays.copyOf(var5x, FLPVSkills.Skill.values().length);
                                                   state().players.put(var1.getUUID().toString(), var5x);
                                                }

                                                var5x[var2.ordinal()] = var3;
                                                save();
                                             }

                                             ((CommandSourceStack)var0x.getSource())
                                                .sendSuccess(
                                                   () -> Component.literal(
                                                      "§a"
                                                         + var1.getGameProfile().getName()
                                                         + ": "
                                                         + var2.title
                                                         + " = "
                                                         + var3
                                                         + " (уровень "
                                                         + levelFor(var2, var3)
                                                         + ")"
                                                   ),
                                                   true
                                                );
                                             return 1;
                                          }
                                       }
                                    )
                              )
                        )
                  )
            );
         var0.getDispatcher().register(var5);
      }
   }

   public static enum Skill {
      MACHINE("machine", "Станки", "смен", 50, 50, 110, 180, 270, 384),
      MINE("mine", "Шахта", "руды", 70, 70, 150, 250, 380, 549),
      UGON("ugon", "Угонки", "угонок", 10, 10, 22, 36, 55, 82),
      TRUCK("truck", "Дальнобой", "ходок", 15, 15, 40, 80, 120, 140);

      public final String id;
      public final String title;
      public final String unit;
      public final int first;
      final int[] steps;

      private Skill(String var3, String var4, String var5, int var6, int... var7) {
         this.id = var3;
         this.title = var4;
         this.unit = var5;
         this.first = var6;
         this.steps = var7.length == 0 ? null : var7;
      }

      public static FLPVSkills.Skill byId(String var0) {
         for (FLPVSkills.Skill var4 : values()) {
            if (var4.id.equalsIgnoreCase(var0)) {
               return var4;
            }
         }

         return null;
      }
   }

   private static final class State {
      Map<String, int[]> players = new HashMap<>();
   }
}
