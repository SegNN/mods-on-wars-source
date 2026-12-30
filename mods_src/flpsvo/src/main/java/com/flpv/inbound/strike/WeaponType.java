package com.flpv.inbound.strike;

import com.flpv.inbound.compat.mc120.ByteBufCodecs;
import com.flpv.inbound.compat.mc120.StreamCodec;
import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.List;
import java.util.Locale;
import java.util.function.IntFunction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.util.ByIdMap.OutOfBoundsStrategy;

public enum WeaponType implements StringRepresentable {
   DRONE(0, "drone", WeaponSpec.DRONE),
   MISSILE(1, "missile", WeaponSpec.MISSILE),
   BUNKER(2, "bunker", WeaponSpec.BUNKER),
   NUKE(3, "nuke", WeaponSpec.NUKE),
   ROCKET(4, "rocket", WeaponSpec.ROCKET),
   LOITER(5, "loiter", WeaponSpec.LOITER);

   public static final Codec<WeaponType> CODEC = StringRepresentable.fromEnum(WeaponType::values);
   private static final IntFunction<WeaponType> BY_ID = ByIdMap.continuous(WeaponType::id, values(), OutOfBoundsStrategy.CLAMP);
   public static final StreamCodec<ByteBuf, WeaponType> STREAM_CODEC = ByteBufCodecs.idMapper(BY_ID, WeaponType::id);
   private final int id;
   private final String name;
   private final WeaponSpec spec;

   public static WeaponType byId(int var0) {
      return BY_ID.apply(var0);
   }

   private WeaponType(int var3, String var4, WeaponSpec var5) {
      this.id = var3;
      this.name = var4;
      this.spec = var5;
   }

   public WeaponSpec spec() {
      return this.spec;
   }

   public int id() {
      return this.id;
   }

   public String getSerializedName() {
      return this.name;
   }

   public Component displayName() {
      return Component.translatable("inbound.weapon." + this.name);
   }

   public Component description() {
      return Component.translatable("inbound.weapon." + this.name + ".desc", new Object[]{Component.keybind("key.inbound.camera")});
   }

   public WeaponType.SirenKind siren() {
      return this.spec.siren();
   }

   public int salvoGap(RandomSource var1) {
      return this.spec.salvoGap(var1);
   }

   public static List<WeaponType> menu() {
      return List.of(DRONE, LOITER, MISSILE, ROCKET, BUNKER, NUKE);
   }

   public WeaponType next() {
      List var1 = menu();
      return (WeaponType)var1.get((var1.indexOf(this) + 1) % var1.size());
   }

   public WeaponType previous() {
      List var1 = menu();
      return (WeaponType)var1.get((var1.indexOf(this) + var1.size() - 1) % var1.size());
   }

   public static WeaponType parse(String var0) {
      String var2 = var0.toLowerCase(Locale.ROOT);

      return switch (var2) {
         case "drone", "shahed", "шахед", "дрон" -> DRONE;
         case "missile", "ракета" -> MISSILE;
         case "bunker", "bomb", "бомба" -> BUNKER;
         case "nuke", "icbm", "ядерка", "ядерная" -> NUKE;
         case "rocket", "grad", "mlrs", "град", "рсзо" -> ROCKET;
         case "loiter", "lancet", "ланцет", "барраж" -> LOITER;
         default -> null;
      };
   }

   public static enum SirenKind {
      AIR_RAID,
      MISSILE,
      NUCLEAR;
   }
}
