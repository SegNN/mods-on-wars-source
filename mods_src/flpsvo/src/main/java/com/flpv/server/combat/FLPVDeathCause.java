package com.flpv.server.combat;

import com.flpv.FLPV;
import com.flpv.ivf.IvfFleet;
import com.flpv.kpz.FLPVExecution;
import com.flpv.network.FLPVNetwork;
import com.flpv.network.RespawnCooldownSyncPacket;
import com.flpv.server.FLPVServerEvents;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.ForgeRegistries;

public final class FLPVDeathCause {
   public static final String RAM = "ram";
   public static final String EXECUTION = "execution";
   public static final String STRIKE = "strike";
   private static final long BOT_MS = 60000L;
   private static final Map<UUID, FLPVDeathCause.Hit> HITS = new ConcurrentHashMap<>();
   private static final Map<UUID, FLPVDeathCause.Cause> CAUSES = new ConcurrentHashMap<>();
   private static final Map<UUID, Long> MADE = new ConcurrentHashMap<>();
   private static final String CALLED = "flpv_pusk.";
   private static String charge = "";
   private static String lastCharge = "";
   private static Entity chargeBy;
   private static long chargeAt;

   private FLPVDeathCause() {
   }

   public static <E extends Entity> E called(E var0, String var1) {
      var0.addTag("flpv_pusk." + var1);
      return (E)var0;
   }

   public static void passCalled(Entity var0, Entity var1) {
      for (String var3 : var0.getTags()) {
         if (var3.startsWith("flpv_pusk.")) {
            var1.addTag(var3);
         }
      }
   }

   public static String calledAs(Entity var0) {
      if (var0 != null) {
         for (String var2 : var0.getTags()) {
            if (var2.startsWith("flpv_pusk.")) {
               return var2.substring("flpv_pusk.".length());
            }
         }
      }

      return "";
   }

   public static void charge(ServerPlayer var0, String var1, Runnable var2) {
      lastCharge = var1;
      charge = var1;
      chargeBy = var0;
      chargeAt = System.currentTimeMillis();

      try {
         var2.run();
      } finally {
         charge = "";
      }
   }

   private static String calledAs(DamageSource var0) {
      if (!charge.isEmpty()) {
         return charge;
      } else {
         String var1 = calledAs(var0.getDirectEntity());
         if (!var1.isEmpty()) {
            return var1;
         } else {
            Entity var2 = IvfFleet.weaponCarrier(var0);
            if (var2 == null) {
               return "";
            } else if (var2.getTags().contains("ivf_called")) {
               return IvfFleet.weaponCalibre(var0) > 100.0 ? "mortar_shell" : "mortar_shell_82";
            } else {
               return var2 == chargeBy && var2 != var0.getDirectEntity() && System.currentTimeMillis() - chargeAt < 60000L ? lastCharge : calledAs(var2);
            }
         }
      }
   }

   public static Component line(LivingEntity var0, Component var1) {
      if (var0 instanceof ServerPlayer && var1.getContents() instanceof TranslatableContents var2 && var2.getArgs().length != 0) {
         UUID var8 = var0.getUUID();
         long var4 = System.currentTimeMillis();
         FLPVDeathCause.Hit var6 = HITS.get(var8);
         FLPVDeathCause.Cause var7 = var6 == null
            ? (var4 - MADE.getOrDefault(var8, 0L) < 1000L ? CAUSES.get(var8) : null)
            : (var6.called() && var4 - var6.at < 60000L ? var6.cause() : null);
         return (Component)(var7 != null && "strike".equals(var7.how)
            ? Component.translatable("flpv.death.strike.line", new Object[]{var2.getArgs()[0], var7.name})
            : var1);
      } else {
         return var1;
      }
   }

   public static void noteGun(ServerPlayer var0, LivingEntity var1, ResourceLocation var2, boolean var3) {
      if (var0 != null && var1 != null && var1 != var0) {
         ItemStack var4 = var1.getMainHandItem();
         if (var2 != null && (var4.getTag() == null || !var2.toString().equals(var4.getTag().getString("GunId")))) {
            Item var5 = (Item)ForgeRegistries.ITEMS.getValue(new ResourceLocation("tacz", "modern_kinetic_gun"));
            var4 = var5 == null ? ItemStack.EMPTY : new ItemStack(var5);
            if (!var4.isEmpty()) {
               var4.getOrCreateTag().putString("GunId", var2.toString());
            }
         }

         HITS.put(
            var0.getUUID(),
            new FLPVDeathCause.Hit(var1.getUUID(), nick(var1), new FLPVDeathCause.What(var4), metres(var1, var0), var3, System.currentTimeMillis())
         );
      }
   }

   public static void note(ServerPlayer var0, UUID var1, DamageSource var2) {
      if (var0 != null && var2 != null) {
         String var3 = calledAs(var2);
         if (!var3.isEmpty()) {
            HITS.put(
               var0.getUUID(),
               new FLPVDeathCause.Hit(
                  var1,
                  "",
                  new FLPVDeathCause.What(ItemStack.EMPTY, Component.translatable("flpv.death.strike." + var3), "strike", "", Component.empty()),
                  -1,
                  false,
                  System.currentTimeMillis()
               )
            );
         } else if (!var0.getUUID().equals(var1)) {
            Entity var4 = var2.getDirectEntity();
            ServerPlayer var5 = var1 == null ? null : var0.server.getPlayerList().getPlayer(var1);
            LivingEntity var6 = var5 != null ? var5 : (var2.getEntity() instanceof LivingEntity var7 && !(var7 instanceof Player) ? var7 : null);
            if (var1 != null || var6 != null && var6 != var0) {
               if (var4 == null || !var4.getClass().getName().contains("tacz")) {
                  FLPVDeathCause.What var11 = what(var4, (LivingEntity)var6, var2);
                  boolean var12 = !"ram".equals(var11.how)
                     && (var4 == null || var4 == var6 || var4 == (var6 == null ? null : var6.getRootVehicle()) || !var11.item.isEmpty() || !var11.model.isEmpty());
                  UUID var9 = var1 != null ? var1 : var6.getUUID();
                  String var10 = var6 != null
                     ? nick((LivingEntity)var6)
                     : (var0.server.getProfileCache() == null ? "" : var0.server.getProfileCache().get(var1).map(var0x -> var0x.getName()).orElse(""));
                  HITS.put(
                     var0.getUUID(),
                     new FLPVDeathCause.Hit(var9, var10, var11, var6 != null && var12 ? metres((Entity)var6, var0) : -1, false, System.currentTimeMillis())
                  );
               }
            }
         }
      }
   }

   private static FLPVDeathCause.What what(Entity var0, LivingEntity var1, DamageSource var2) {
      Entity var3 = IvfFleet.weaponCarrier(var2);
      if (var3 != null) {
         var0 = var3;
      }

      ItemStack var4 = var1 == null ? ItemStack.EMPTY : var1.getMainHandItem();
      if (var0 != null && var0 != var1) {
         if (IvfFleet.isIvfVehicle(var0)) {
            return machine(var0, var2);
         } else if ("ivf".equals(space(var4)) && var0.getClass().getName().startsWith("ivf.forge.launcher.")) {
            return new FLPVDeathCause.What(var4);
         } else if (var0.getClass().getName().contains("tacz") && !var4.isEmpty()) {
            return new FLPVDeathCause.What(var4);
         } else {
            return var0 instanceof ItemSupplier var7 && !var7.getItem().isEmpty()
               ? new FLPVDeathCause.What(var7.getItem())
               : new FLPVDeathCause.What(ItemStack.EMPTY, var0.getType().getDescription(), "", "", shell(var2));
         }
      } else if (var1 == null) {
         return new FLPVDeathCause.What(Component.empty());
      } else {
         Entity var5 = var1 instanceof Player var6 ? IvfFleet.ridden(var6) : null;
         if (var5 == null || var0 != null && !var2.is(DamageTypeTags.IS_EXPLOSION)) {
            return var4.isEmpty() ? new FLPVDeathCause.What(Component.translatable("flpv.death.fists")) : new FLPVDeathCause.What(var4);
         } else {
            return machine(var5, var2);
         }
      }
   }

   private static FLPVDeathCause.What machine(Entity var0, DamageSource var1) {
      String var2 = IvfFleet.modelId(var0);
      return new FLPVDeathCause.What(
         ItemStack.EMPTY, Component.literal(String.valueOf(IvfFleet.name(var2))), ram(var1) ? "ram" : "", var2.length() > 64 ? "" : var2, shell(var1)
      );
   }

   private static boolean ram(DamageSource var0) {
      return var0 != null && var0.getMsgId().endsWith("vehicle_ram");
   }

   private static Component shell(DamageSource var0) {
      String var1 = IvfFleet.weaponMunition(var0);
      if (!var1.isEmpty()) {
         return Component.literal(var1.length() > 40 ? var1.substring(0, 40) : var1);
      } else {
         double var2 = IvfFleet.weaponCalibre(var0);
         return var2 <= 0.0
            ? Component.empty()
            : Component.translatable(
               "flpv.death.mm", new Object[]{new BigDecimal(var2).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString().replace('.', ',')}
            );
      }
   }

   private static String space(ItemStack var0) {
      ResourceLocation var1 = var0.isEmpty() ? null : ForgeRegistries.ITEMS.getKey(var0.getItem());
      return var1 == null ? "" : var1.getNamespace();
   }

   private static String nick(LivingEntity var0) {
      String var1 = var0 instanceof Player var2 ? var2.getGameProfile().getName() : var0.getDisplayName().getString();
      var1 = var1.replaceAll("§.", "").trim();
      return var1.length() > 48 ? var1.substring(0, 48) : var1;
   }

   private static int metres(Entity var0, Entity var1) {
      return var0.level() != var1.level() ? -1 : Math.min(9999, Math.round(var0.distanceTo(var1)));
   }

   public static FLPVDeathCause.Cause atDeath(ServerPlayer var0, UUID var1, DamageSource var2) {
      FLPVDeathCause.Cause var3;
      try {
         var3 = make(var0, var1, var2);
         if (FLPVExecution.executing(var0.getUUID())) {
            var3 = with(var3, "execution", -1, "");
         }
      } catch (Throwable var5) {
         FLPV.LOGGER.warn("[FLPV] the cause of a death was not made out", var5);
         var3 = FLPVDeathCause.Cause.NONE;
      }

      CAUSES.put(var0.getUUID(), var3);
      MADE.put(var0.getUUID(), System.currentTimeMillis());
      HITS.remove(var0.getUUID());
      return var3;
   }

   private static FLPVDeathCause.Cause make(ServerPlayer var0, UUID var1, DamageSource var2) {
      UUID var3 = var0.getUUID();
      boolean var4 = var3.equals(var1);
      FLPVDeathCause.Hit var5 = HITS.get(var3);
      if (var1 != null && !var4) {
         if (var5 == null || !var1.equals(var5.killer)) {
            note(var0, var1, var2);
            var5 = HITS.get(var3);
         }

         if (var5 != null && var1.equals(var5.killer)) {
            return var5.cause();
         }
      }

      if ((var4 || var1 == null) && var5 != null && var5.called() && System.currentTimeMillis() - var5.at < 60000L) {
         return var5.cause();
      } else {
         if (!var4 && var5 == null) {
            note(var0, null, var2);
            var5 = HITS.get(var3);
         }

         return !var4 && var5 != null && var0.server.getPlayerList().getPlayer(var5.killer) == null && System.currentTimeMillis() - var5.at < 60000L
            ? var5.cause()
            : new FLPVDeathCause.Cause("", ItemStack.EMPTY, Component.empty(), -1, false, var4 ? "self" : reason(var2));
      }
   }

   public static FLPVDeathCause.Cause execution(ServerPlayer var0, ServerPlayer var1) {
      note(var0, var1.getUUID(), var0.damageSources().playerAttack(var1));
      FLPVDeathCause.Hit var2 = HITS.get(var0.getUUID());
      return var2 == null ? FLPVDeathCause.Cause.NONE : with(var2.cause(), "execution", -1, "");
   }

   private static FLPVDeathCause.Cause with(FLPVDeathCause.Cause var0, String var1, int var2, String var3) {
      return new FLPVDeathCause.Cause(
         var0.killer, var0.weapon, var0.name, "execution".equals(var1) ? -1 : var0.metres, var0.head, var0.reason, var1, var0.model, var0.shell, var2, var3
      );
   }

   public static void fined(ServerPlayer var0, FLPVExecution.Penalty var1) {
      FLPVDeathCause.Cause var2 = CAUSES.get(var0.getUUID());
      if (var2 != null && var1 != null && !var1.cooled()) {
         var2 = with(var2, "execution", (int)Math.min(2147483646L, var1.dollars()), var1.rankLost() ? var1.rankAfter() : "");
         CAUSES.put(var0.getUUID(), var2);
         long var3 = FLPVServerEvents.RESPAWN_COOLDOWN_ENDS.getOrDefault(var0.getUUID(), 0L) - System.currentTimeMillis();
         if (var3 > 0L) {
            FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var0), new RespawnCooldownSyncPacket(var3, CAUSES.get(var0.getUUID()), true));
         }
      }
   }

   private static String reason(DamageSource var0) {
      if (ram(var0)) {
         return "ram";
      } else {
         String var1 = var0 == null ? "" : var0.getMsgId();

         return switch (var1) {
            case "fall", "flyIntoWall", "stalagmite" -> "fall";
            case "drown" -> "drown";
            case "inFire", "onFire", "lava", "hotFloor", "fireball" -> "fire";
            case "freeze" -> "cold";
            case "starve" -> "hunger";
            case "inWall", "cramming", "fallingBlock", "anvil" -> "crush";
            case "outOfWorld", "outsideBorder" -> "border";
            case "explosion", "explosion.player" -> "blast";
            case "flpv.heart" -> "heart";
            default -> var1.contains("crash")
               ? "crash"
               : (
                  !var1.contains("radiation") && !var1.contains("nuclear")
                     ? (!var1.contains("explosion") && !var1.contains("blast") ? "wounds" : "blast")
                     : "nuke"
               );
         };
      }
   }

   public static FLPVDeathCause.Cause last(UUID var0) {
      return CAUSES.getOrDefault(var0, FLPVDeathCause.Cause.NONE);
   }

   public static void clear() {
      chargeBy = null;
      HITS.clear();
      CAUSES.clear();
      MADE.clear();
   }

   public record Cause(
      String killer,
      ItemStack weapon,
      Component name,
      int metres,
      boolean head,
      String reason,
      String how,
      String model,
      Component shell,
      int fine,
      String rank
   ) {
      public static final FLPVDeathCause.Cause NONE = new FLPVDeathCause.Cause("", ItemStack.EMPTY, Component.empty(), -1, false, "wounds");

      public Cause(String var1, ItemStack var2, Component var3, int var4, boolean var5, String var6) {
         this(var1, var2, var3, var4, var5, var6, "", "", Component.empty(), -1, "");
      }

      public void write(FriendlyByteBuf var1) {
         var1.writeUtf(this.killer, 64);
         var1.writeItem(this.weapon);
         var1.writeComponent(this.name);
         var1.writeVarInt(this.metres + 1);
         var1.writeBoolean(this.head);
         var1.writeUtf(this.reason, 32);
         var1.writeUtf(this.how, 16);
         var1.writeUtf(this.model, 64);
         var1.writeComponent(this.shell);
         var1.writeVarInt(this.fine + 1);
         var1.writeUtf(this.rank, 64);
      }

      public static FLPVDeathCause.Cause read(FriendlyByteBuf var0) {
         return new FLPVDeathCause.Cause(
            var0.readUtf(64),
            var0.readItem(),
            var0.readComponent(),
            var0.readVarInt() - 1,
            var0.readBoolean(),
            var0.readUtf(32),
            var0.readUtf(16),
            var0.readUtf(64),
            var0.readComponent(),
            var0.readVarInt() - 1,
            var0.readUtf(64)
         );
      }
   }

   private record Hit(UUID killer, String nick, FLPVDeathCause.What what, int metres, boolean head, long at) {
      FLPVDeathCause.Cause cause() {
         return new FLPVDeathCause.Cause(
            this.nick,
            this.what.item,
            this.what.name,
            this.metres,
            this.head,
            this.called() ? "blast" : "",
            this.what.how,
            this.what.model,
            this.what.shell,
            -1,
            ""
         );
      }

      boolean called() {
         return "strike".equals(this.what.how);
      }
   }

   private record What(ItemStack item, Component name, String how, String model, Component shell) {
      What(ItemStack var1) {
         this(var1.copyWithCount(1), Component.empty(), "", "", Component.empty());
      }

      What(Component var1) {
         this(ItemStack.EMPTY, var1, "", "", Component.empty());
      }
   }
}
