package ru.frontpole.salut;

import java.util.Optional;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.NetworkEvent.Context;
import net.minecraftforge.network.simple.SimpleChannel;
import ru.frontpole.salut.client.ClientInit;

public final class Net {
   public static final int SHOW = 1;
   public static final int SHOP = 2;
   public static final int STASH = 3;
   public static final int C_OPEN = 1;
   public static final int C_BUY = 2;
   private static final String V = "1";
   private static final SimpleChannel CH = NetworkRegistry.newSimpleChannel(
      new ResourceLocation("fpsalut", "main"), () -> "1", NetworkRegistry.acceptMissingOr("1"), NetworkRegistry.acceptMissingOr("1")
   );

   static void init() {
      CH.registerMessage(
         0,
         Net.Down.class,
         (m, b) -> {
            b.writeByte(m.op);
            b.writeNbt(m.tag);
         },
         b -> new Net.Down(b.readByte(), b.readNbt()),
         (m, c) -> {
            ((Context)c.get())
               .enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientInit.receive(m.op, m.tag == null ? new CompoundTag() : m.tag)));
            ((Context)c.get()).setPacketHandled(true);
         },
         Optional.of(NetworkDirection.PLAY_TO_CLIENT)
      );
      CH.registerMessage(1, Net.Up.class, (m, b) -> {
         b.writeByte(m.op);
         b.writeNbt(m.tag);
      }, b -> new Net.Up(b.readByte(), b.readNbt()), (m, c) -> {
         ServerPlayer p = ((Context)c.get()).getSender();
         ((Context)c.get()).enqueueWork(() -> {
            if (p != null) {
               Server.receive(p, m.op, m.tag == null ? new CompoundTag() : m.tag);
            }
         });
         ((Context)c.get()).setPacketHandled(true);
      }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
   }

   public static void to(ServerPlayer p, int op, CompoundTag tag) {
      if (CH.isRemotePresent(p.connection.connection)) {
         CH.send(PacketDistributor.PLAYER.with(() -> p), new Net.Down(op, tag));
      }
   }

   public static void up(int op, CompoundTag tag) {
      CH.sendToServer(new Net.Up(op, tag));
   }

   public static record Down(int op, CompoundTag tag) {
   }

   public static record Up(int op, CompoundTag tag) {
   }
}
