package com.flpv.kit;

import com.flpv.kit.client.KitClient;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.NetworkEvent.Context;
import net.minecraftforge.network.simple.SimpleChannel;

public final class KitNetwork {
   private static final String VERSION = "1";
   public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(new ResourceLocation("flpv", "kit"), () -> "1", "1"::equals, "1"::equals);

   private KitNetwork() {
   }

   static void register() {
      int var0 = 0;
      CHANNEL.messageBuilder(KitNetwork.Open.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(KitNetwork.Open::encode)
         .decoder(KitNetwork.Open::decode)
         .consumerMainThread(KitNetwork.Open::handle)
         .add();
      CHANNEL.messageBuilder(KitNetwork.Action.class, var0++, NetworkDirection.PLAY_TO_SERVER)
         .encoder(KitNetwork.Action::encode)
         .decoder(KitNetwork.Action::decode)
         .consumerMainThread(KitNetwork.Action::handle)
         .add();
      CHANNEL.messageBuilder(KitNetwork.Stock.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(KitNetwork.Stock::encode)
         .decoder(KitNetwork.Stock::decode)
         .consumerMainThread(KitNetwork.Stock::handle)
         .add();
      CHANNEL.messageBuilder(KitNetwork.Donate.class, var0++, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(KitNetwork.Donate::encode)
         .decoder(KitNetwork.Donate::decode)
         .consumerMainThread(KitNetwork.Donate::handle)
         .add();
   }

   public static void writeStock(FriendlyByteBuf var0, Map<String, Integer> var1) {
      int var2 = Math.min(var1.size(), 512);
      var0.writeVarInt(var2);
      int var3 = 0;

      for (Entry var5 : var1.entrySet()) {
         if (var3++ >= var2) {
            break;
         }

         var0.writeUtf((String)var5.getKey(), 128);
         var0.writeVarInt((Integer)var5.getValue());
      }
   }

   public static Map<String, Integer> readStock(FriendlyByteBuf var0) {
      LinkedHashMap var1 = new LinkedHashMap();
      if (!var0.isReadable()) {
         return var1;
      } else {
         int var2 = Math.min(var0.readVarInt(), 512);

         for (int var3 = 0; var3 < var2; var3++) {
            var1.put(var0.readUtf(128), var0.readVarInt());
         }

         return var1;
      }
   }

   public static void send(ServerPlayer var0, Object var1) {
      CHANNEL.send(PacketDistributor.PLAYER.with(() -> var0), var1);
   }

   public static void toServer(Object var0) {
      CHANNEL.sendToServer(var0);
   }

   public record Action(BlockPos pos, int op, String slot, String id, String camo, String anchor) {
      public static final int EQUIP = 0;
      public static final int REMOVE = 1;
      public static final int ATTACH = 2;
      public static final int DETACH = 3;
      public static final int CAMO = 4;
      public static final int CLOSE = 5;
      public static final int PATCH_AT = 6;
      public static final int DEPOSIT = 7;
      public static final int BUY = 8;
      public static final int EYES_AT = 9;

      static void encode(KitNetwork.Action var0, FriendlyByteBuf var1) {
         var1.writeBlockPos(var0.pos);
         var1.writeByte(var0.op);
         var1.writeUtf(var0.slot == null ? "" : var0.slot, 32);
         var1.writeUtf(var0.id == null ? "" : var0.id, 128);
         var1.writeUtf(var0.camo == null ? "" : var0.camo, 32);
         var1.writeUtf(var0.anchor == null ? "" : var0.anchor, 32);
      }

      static KitNetwork.Action decode(FriendlyByteBuf var0) {
         return new KitNetwork.Action(var0.readBlockPos(), var0.readByte(), var0.readUtf(32), var0.readUtf(128), var0.readUtf(32), var0.readUtf(32));
      }

      static void handle(KitNetwork.Action var0, Supplier<Context> var1) {
         ServerPlayer var2 = ((Context)var1.get()).getSender();
         if (var2 != null) {
            KitServer.act(var2, var0);
         }

         ((Context)var1.get()).setPacketHandled(true);
      }
   }

   public record Donate(Map<String, Integer> prices, Set<String> owned, int coins) {
      static void encode(KitNetwork.Donate var0, FriendlyByteBuf var1) {
         KitNetwork.writeStock(var1, var0.prices);
         var1.writeVarInt(Math.min(var0.owned.size(), 256));
         int var2 = 0;

         for (String var4 : var0.owned) {
            if (var2++ >= 256) {
               break;
            }

            var1.writeUtf(var4, 128);
         }

         var1.writeInt(var0.coins);
      }

      static KitNetwork.Donate decode(FriendlyByteBuf var0) {
         Map var1 = KitNetwork.readStock(var0);
         LinkedHashSet var2 = new LinkedHashSet();
         int var3 = Math.min(var0.readVarInt(), 256);

         for (int var4 = 0; var4 < var3; var4++) {
            var2.add(var0.readUtf(128));
         }

         return new KitNetwork.Donate(var1, var2, var0.readInt());
      }

      static void handle(KitNetwork.Donate var0, Supplier<Context> var1) {
         DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> KitClient.donate(var0));
         ((Context)var1.get()).setPacketHandled(true);
      }
   }

   public record Open(BlockPos pos, KitFaction side, boolean all, boolean show, Map<String, Integer> stock, Set<String> allowed, boolean pmc, float[] eyes) {
      public Open(BlockPos var1, KitFaction var2, boolean var3, boolean var4) {
         this(var1, var2, var3, var4, Map.of(), Set.of(), false, new float[3]);
      }

      static void encode(KitNetwork.Open var0, FriendlyByteBuf var1) {
         var1.writeBlockPos(var0.pos);
         var1.writeByte(var0.side.ordinal());
         var1.writeBoolean(var0.all);
         var1.writeBoolean(var0.show);
         KitNetwork.writeStock(var1, var0.stock);
         var1.writeVarInt(Math.min(var0.allowed.size(), 256));
         int var2 = 0;

         for (String var4 : var0.allowed) {
            if (var2++ >= 256) {
               break;
            }

            var1.writeUtf(var4, 128);
         }

         var1.writeBoolean(var0.pmc);

         for (int var5 = 0; var5 < 3; var5++) {
            var1.writeFloat(var0.eyes[var5]);
         }
      }

      static KitNetwork.Open decode(FriendlyByteBuf var0) {
         BlockPos var1 = var0.readBlockPos();
         KitFaction var2 = KitFaction.byId(var0.readByte());
         boolean var3 = var0.readBoolean();
         boolean var4 = var0.readBoolean();
         Map var5 = KitNetwork.readStock(var0);
         LinkedHashSet var6 = new LinkedHashSet();
         int var7 = var0.isReadable() ? Math.min(var0.readVarInt(), 256) : 0;

         for (int var8 = 0; var8 < var7; var8++) {
            var6.add(var0.readUtf(128));
         }

         boolean var11 = var0.isReadable() && var0.readBoolean();
         float[] var9 = new float[3];
         if (var0.readableBytes() >= 12) {
            for (int var10 = 0; var10 < 3; var10++) {
               var9[var10] = var0.readFloat();
            }
         }

         return new KitNetwork.Open(var1, var2, var3, var4, var5, var6, var11, var9);
      }

      static void handle(KitNetwork.Open var0, Supplier<Context> var1) {
         DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> KitClient.openLocker(var0));
         ((Context)var1.get()).setPacketHandled(true);
      }
   }

   public record Stock(Map<String, Integer> stock) {
      static void encode(KitNetwork.Stock var0, FriendlyByteBuf var1) {
         KitNetwork.writeStock(var1, var0.stock);
      }

      static KitNetwork.Stock decode(FriendlyByteBuf var0) {
         return new KitNetwork.Stock(KitNetwork.readStock(var0));
      }

      static void handle(KitNetwork.Stock var0, Supplier<Context> var1) {
         DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> KitClient.stock(var0.stock()));
         ((Context)var1.get()).setPacketHandled(true);
      }
   }
}
