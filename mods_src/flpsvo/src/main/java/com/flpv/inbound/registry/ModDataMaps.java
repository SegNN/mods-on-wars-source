package com.flpv.inbound.registry;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.warhead.BreachModel;
import com.flpv.inbound.warhead.Penetration;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.AddReloadListenerEvent;
import org.jetbrains.annotations.Nullable;

public final class ModDataMaps {
   public static final BlockDataMap<ModDataMaps.Penetrability> PENETRATION = map("penetration", ModDataMaps.Penetrability.CODEC);
   public static final BlockDataMap<List<Integer>> DEBRIS_DRONE = debris("debris_drone");
   public static final BlockDataMap<List<Integer>> DEBRIS_MISSILE = debris("debris_missile");
   public static final BlockDataMap<List<Integer>> DEBRIS_EMBERS = debris("debris_embers");
   public static final BlockDataMap<List<Integer>> DEBRIS_ASH = debris("debris_ash");
   static final List<BlockDataMap<?>> ALL = List.of(PENETRATION, DEBRIS_DRONE, DEBRIS_MISSILE, DEBRIS_EMBERS, DEBRIS_ASH);

   private static <T> BlockDataMap<T> map(String var0, Codec<T> var1) {
      return new BlockDataMap<>(Inbound.id(var0), var1);
   }

   private static BlockDataMap<List<Integer>> debris(String var0) {
      return map(var0, Codec.intRange(0, Integer.MAX_VALUE).listOf());
   }

   public static void register(AddReloadListenerEvent var0) {
      var0.addListener(new BlockDataMap.Reload());
   }

   private ModDataMaps() {
   }

   public record Penetrability(Penetration.Kind kind, double s, Optional<BreachModel.Material> breach, double thickness) {
      private static final Codec<Double> THICKNESS = Codec.DOUBLE;
      private static final Codec<Penetration.Kind> KIND = Codec.STRING
         .xmap(var0 -> Penetration.Kind.valueOf(var0.toUpperCase(Locale.ROOT)), var0 -> var0.name().toLowerCase(Locale.ROOT));
      private static final Codec<BreachModel.Material> BREACH = Codec.STRING
         .xmap(var0 -> BreachModel.Material.valueOf(var0.toUpperCase(Locale.ROOT)), var0 -> var0.name().toLowerCase(Locale.ROOT));
      public static final Codec<ModDataMaps.Penetrability> CODEC = RecordCodecBuilder.create(
         var0 -> var0.group(
               KIND.fieldOf("kind").forGetter(ModDataMaps.Penetrability::kind),
               Codec.DOUBLE.optionalFieldOf("s", 0.0).forGetter(ModDataMaps.Penetrability::s),
               BREACH.optionalFieldOf("breach").forGetter(ModDataMaps.Penetrability::breach),
               THICKNESS.optionalFieldOf("thickness", 1.0).forGetter(ModDataMaps.Penetrability::thickness)
            )
            .apply(var0, ModDataMaps.Penetrability::new)
      );
      public static final ModDataMaps.Penetrability OTHER = new ModDataMaps.Penetrability(Penetration.Kind.ROCK, 1.0, Optional.empty(), 1.0);
      public static final ModDataMaps.Penetrability WATER = new ModDataMaps.Penetrability(Penetration.Kind.FLUID, 1000.0, Optional.empty(), 1.0);

      @Nullable
      public BreachModel.Material breaching() {
         return switch (this.kind) {
            case FLUID, STOP -> null;
            default -> (BreachModel.Material)this.breach.orElse(this.kind == Penetration.Kind.SOIL ? BreachModel.Material.EARTH : BreachModel.Material.ROCK);
         };
      }

      public static ModDataMaps.Penetrability of(BlockState var0) {
         ModDataMaps.Penetrability var1 = find(var0);
         return var1 != null ? var1 : OTHER;
      }

      @Nullable
      public static ModDataMaps.Penetrability find(BlockState var0) {
         return ModDataMaps.PENETRATION.get(var0);
      }
   }
}
