package com.flpv.inbound.grid;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;

public record Node(int id, BlockPos pos, double radius, boolean block) {
   public static final Codec<Node> CODEC = RecordCodecBuilder.create(
      var0 -> var0.group(
            Codec.INT.fieldOf("id").forGetter(Node::id),
            BlockPos.CODEC.fieldOf("pos").forGetter(Node::pos),
            Codec.DOUBLE.fieldOf("radius").forGetter(Node::radius),
            Codec.BOOL.fieldOf("block").forGetter(Node::block)
         )
         .apply(var0, Node::new)
   );
}
