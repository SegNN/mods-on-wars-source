package com.flpv.inbound.strike;

import com.flpv.inbound.compat.mc120.ByteBufCodecs;
import com.flpv.inbound.compat.mc120.StreamCodec;
import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.function.IntFunction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;
import net.minecraft.util.ByIdMap.OutOfBoundsStrategy;

public enum TargetMode implements StringRepresentable {
   LOOK(0, "look"),
   AROUND_ME(1, "around_me"),
   PLAYER(2, "player"),
   AIRCRAFT(3, "aircraft"),
   MAP(4, "map");

   public static final Codec<TargetMode> CODEC = StringRepresentable.fromEnum(TargetMode::values);
   private static final IntFunction<TargetMode> BY_ID = ByIdMap.continuous(TargetMode::id, values(), OutOfBoundsStrategy.CLAMP);
   public static final StreamCodec<ByteBuf, TargetMode> STREAM_CODEC = ByteBufCodecs.idMapper(BY_ID, TargetMode::id);
   private final int id;
   private final String name;

   private TargetMode(int var3, String var4) {
      this.id = var3;
      this.name = var4;
   }

   public int id() {
      return this.id;
   }

   public String getSerializedName() {
      return this.name;
   }

   public Component displayName() {
      return Component.translatable("inbound.target_mode." + this.name);
   }
}
