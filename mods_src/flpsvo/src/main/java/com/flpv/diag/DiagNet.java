package com.flpv.diag;

import com.flpv.network.FLPVAppC2SPacket;
import com.flpv.network.FLPVAppS2CPacket;
import io.netty.buffer.ByteBuf;
import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPipeline;
import io.netty.channel.ChannelPromise;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReferenceArray;
import java.util.concurrent.atomic.LongAdder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.game.ServerboundCustomPayloadPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.network.simple.SimpleChannel;

final class DiagNet {
   private static final DiagNet.Kind PAYLOAD = new DiagNet.Kind("payload", false);
   private static final DiagNet.Kind BLOCK = new DiagNet.Kind("payload", false);
   private static final DiagNet.Way OUT = new DiagNet.Way(true);
   private static final DiagNet.Way IN = new DiagNet.Way(false);
   private static final LongAdder WIRE = new LongAdder();
   private static final long since = System.currentTimeMillis();
   private static volatile long marked = since;
   private static volatile Map<String, Map<Integer, String>> names = Map.of();
   private static final Map<UUID, DiagNet.Tap> TAPS = new ConcurrentHashMap<>();
   private static final Map<String, DiagNet.Total> GONE = new HashMap<>();
   private static final long PRIME = 1099511628211L;

   private DiagNet() {
   }

   static Map<String, long[]> sent() {
      HashMap var0 = new HashMap();

      for (DiagNet.Kind var2 : OUT.byName.values()) {
         var0.put(var2.name, new long[]{var2.n.sum(), var2.bytes.sum()});
      }

      return var0;
   }

   private static void lazyAdd(AtomicLong var0, long var1) {
      var0.lazySet(var0.get() + var1);
   }

   private static long varint(ByteBuf var0, int var1, int var2) {
      int var3 = 0;

      for (byte var4 = 0; var1 < var2 && var4 < 35; var4 += 7) {
         byte var5 = var0.getByte(var1++);
         var3 |= (var5 & 127) << var4;
         if (var5 >= 0) {
            return (long)var1 << 32 | var3 & 4294967295L;
         }
      }

      return -1L;
   }

   private static DiagNet.Kind learnId(DiagNet.Way var0, int var1, Class<?> var2) {
      DiagNet.Kind var3 = var2 == ClientboundCustomPayloadPacket.class || var2 == ServerboundCustomPayloadPacket.class
         ? PAYLOAD
         : (var2 == ClientboundBlockEntityDataPacket.class ? BLOCK : var0.named(simple(var2), false));
      if (var1 >= 0 && var1 < var0.ids.length()) {
         var0.ids.set(var1, var3);
      }

      return var3;
   }

   private static String simple(Class<?> var0) {
      String var1 = var0.getName();
      return var1.substring(var1.lastIndexOf(46) + 1);
   }

   private static DiagNet.Kind kindOf(DiagNet.Way var0, ByteBuf var1, Class<?> var2) {
      int var3 = var1.writerIndex();
      long var4 = varint(var1, var1.readerIndex(), var3);
      if (var4 < 0L) {
         return var0.other;
      } else {
         int var6 = (int)var4;
         DiagNet.Kind var7 = var6 >= 0 && var6 < var0.ids.length() ? var0.ids.get(var6) : null;
         if (var7 == null) {
            if (var2 == null) {
               return null;
            }

            var7 = learnId(var0, var6, var2);
         }

         return var7 == PAYLOAD ? payload(var0, var1, (int)(var4 >> 32), var3) : (var7 == BLOCK ? block(var0, var1, (int)(var4 >> 32), var3) : var7);
      }
   }

   private static DiagNet.Kind block(DiagNet.Way var0, ByteBuf var1, int var2, int var3) {
      long var4 = var2 + 8 < var3 ? varint(var1, var2 + 8, var3) : -1L;
      if (var4 < 0L) {
         return var0.other;
      } else {
         int var6 = (int)var4;
         long var7 = 4777280455172947968L ^ var6;
         DiagNet.Kind var9 = (DiagNet.Kind)var0.deep.get(var7);
         if (var9 == null) {
            Registry var10 = BuiltInRegistries.BLOCK_ENTITY_TYPE;
            BlockEntityType var11 = (BlockEntityType)var10.byId(var6);
            var9 = var0.named("блок шлёт себя: " + (var11 == null ? "№ " + var6 : var10.getKey(var11)), false);
            var0.learn(var7, var9);
         }

         return var9;
      }
   }

   private static DiagNet.Kind payload(DiagNet.Way var0, ByteBuf var1, int var2, int var3) {
      long var4 = varint(var1, var2, var3);
      int var6 = (int)var4;
      int var7 = (int)(var4 >> 32);
      if (var4 >= 0L && var6 > 0 && var6 <= 200 && var7 + var6 <= var3) {
         long var8 = -3750763034362895579L;

         for (int var10 = var7; var10 < var7 + var6; var10++) {
            var8 = (var8 ^ var1.getByte(var10)) * 1099511628211L;
         }

         int var22 = var7 + var6;
         int var11 = var22 < var3 ? var1.getByte(var22) & 255 : -1;
         var8 = (var8 ^ var11) * 1099511628211L;
         DiagNet.Kind var12 = (DiagNet.Kind)var0.deep.get(var8);
         if (var12 == null) {
            var12 = learnPayload(var0, var1.toString(var7, var6, StandardCharsets.UTF_8), var11);
            var0.learn(var8, var12);
         }

         if (!var12.app) {
            return var12;
         } else {
            long var13 = varint(var1, var22 + 1, var3);
            int var15 = (int)var13;
            int var16 = (int)(var13 >> 32);
            if (var13 >= 0L && var15 > 0 && var15 <= 64 && var16 + var15 <= var3) {
               for (int var17 = var16; var17 < var16 + var15; var17++) {
                  var8 = (var8 ^ var1.getByte(var17)) * 1099511628211L;
               }

               long var23 = varint(var1, var16 + var15, var3);
               var8 = (var8 ^ (int)var23) * 1099511628211L;
               DiagNet.Kind var19 = (DiagNet.Kind)var0.deep.get(var8);
               if (var19 == null) {
                  var19 = var0.named("приложение " + DiagClean.clean(var1.toString(var16, var15, StandardCharsets.UTF_8), 20) + " op " + (int)var23, false);
                  var0.learn(var8, var19);
               }

               return var19;
            } else {
               return var12;
            }
         }
      } else {
         return var0.other;
      }
   }

   private static DiagNet.Kind learnPayload(DiagNet.Way var0, String var1, int var2) {
      Map var3 = names.get(var1);
      String var4 = var3 == null ? null : (String)var3.get(var2);
      if (var4 == null) {
         synchronized (var0.numbers) {
            if (var0.numbers.merge(var1, 1, Integer::sum) > 40) {
               return var0.named(var1, false);
            }
         }
      }

      boolean var8 = FLPVAppS2CPacket.class.getSimpleName().equals(var4) || FLPVAppC2SPacket.class.getSimpleName().equals(var4);
      return var0.named(var1 + " #" + var2 + (var4 == null ? "" : " " + var4), var8);
   }

   static void readNames(String... var0) {
      HashMap<String, Map<Integer, String>> var1 = new HashMap<>();

      for (String var5 : var0) {
         try {
            for (Field var9 : Class.forName(var5, false, DiagNet.class.getClassLoader()).getDeclaredFields()) {
               if (var9.getType() == SimpleChannel.class && Modifier.isStatic(var9.getModifiers())) {
                  var9.setAccessible(true);
                  Object var10 = var9.get(null);
                  if (var10 != null) {
                     Object var11 = field(SimpleChannel.class, "instance").get(var10);
                     Object var12 = field(SimpleChannel.class, "indexedCodec").get(var10);
                     Map<?, ?> var13 = (Map<?, ?>)field(var12.getClass(), "indicies").get(var12);
                     Map<Integer, String> var14 = var1.computeIfAbsent(String.valueOf(var11.getClass().getMethod("getChannelName").invoke(var11)), var0x -> new HashMap<>());

                     for (Entry<?, ?> var16 : var13.entrySet()) {
                        var14.put(
                           ((Number)var16.getKey()).intValue() & 0xFF,
                           ((Class)field(var16.getValue().getClass(), "messageType").get(var16.getValue())).getSimpleName()
                        );
                     }
                  }
               }
            }
         } catch (ClassNotFoundException var17) {
         } catch (Throwable var18) {
            DiagFaults.note("net names " + var5, var18);
         }
      }

      names = var1;
   }

   private static Field field(Class<?> var0, String var1) throws NoSuchFieldException {
      Field var2 = var0.getDeclaredField(var1);
      var2.setAccessible(true);
      return var2;
   }

   static void joined(ServerPlayer var0) {
      try {
         Channel var1 = var0.connection.connection.channel();
         if (var1 == null) {
            return;
         }

         DiagNet.Tap var2 = new DiagNet.Tap(var0.getGameProfile().getName());
         DiagNet.Tap var3 = TAPS.put(var0.getUUID(), var2);
         if (var3 != null) {
            keep(var3);
         }

         var1.eventLoop().execute(() -> put(var1.pipeline(), var2));
      } catch (Throwable var4) {
         DiagFaults.note("net tap", var4);
      }
   }

   private static void put(ChannelPipeline var0, DiagNet.Tap var1) {
      try {
         if (var0.get("flpv_diag_out") != null || var0.get("encoder") == null || var0.get("decoder") == null) {
            return;
         }

         var0.addAfter("encoder", "flpv_diag_out", new DiagNet.OutPacket(var1));
         var0.addBefore("encoder", "flpv_diag_out_bytes", new DiagNet.OutBytes(var1));
         if (var0.get("prepender") != null) {
            var0.addBefore("prepender", "flpv_diag_wire", new DiagNet.Wire(var1));
         }

         var0.addAfter("decoder", "flpv_diag_in", new DiagNet.InPacket(var1));
         var0.addBefore("decoder", "flpv_diag_in_bytes", new DiagNet.InBytes(var1));
      } catch (Throwable var3) {
         DiagFaults.note("net tap", var3);
      }
   }

   static void left(UUID var0) {
      DiagNet.Tap var1 = TAPS.remove(var0);
      if (var1 != null) {
         keep(var1);
      }
   }

   private static void keep(DiagNet.Tap var0) {
      synchronized (GONE) {
         if (GONE.size() < 1500 || GONE.containsKey(var0.name)) {
            var0.add(GONE.computeIfAbsent(var0.name, var0x -> new DiagNet.Total()), System.currentTimeMillis());
         }
      }
   }

   static void pings(Iterable<ServerPlayer> var0) {
      for (ServerPlayer var2 : var0) {
         DiagNet.Tap var3 = TAPS.get(var2.getUUID());
         if (var3 != null) {
            var3.pingSum = var3.pingSum + var2.latency;
            var3.pingN++;
            var3.pingMax = Math.max(var3.pingMax, var2.latency);
         }
      }
   }

   static long[] totals() {
      return new long[]{OUT.bytes.sum(), WIRE.sum(), IN.bytes.sum()};
   }

   static void mark() {
      marked = System.currentTimeMillis();

      for (DiagNet.Way var3 : new DiagNet.Way[]{OUT, IN}) {
         for (DiagNet.Kind var5 : var3.byName.values()) {
            var5.markN = var5.n.sum();
            var5.markBytes = var5.bytes.sum();
         }
      }
   }

   static List<String> top(int var0) {
      ArrayList<DiagNet.Kind> var1 = new ArrayList<>(OUT.byName.values());
      var1.sort((var0x, var1x) -> Long.compare(var1x.bytes.sum(), var0x.bytes.sum()));
      double var2 = Math.max(1.0, (System.currentTimeMillis() - since) / 1000.0);
      ArrayList<String> var4 = new ArrayList<>();

      for (int var5 = 0; var5 < Math.min(var0, var1.size()); var5++) {
         var4.add(String.format(Locale.ROOT, "%s %.1f КБ/с", ((DiagNet.Kind)var1.get(var5)).name, ((DiagNet.Kind)var1.get(var5)).bytes.sum() / 1024.0 / var2));
      }

      return var4;
   }

   static void write(StringBuilder var0) {
      long var1 = System.currentTimeMillis();
      double var3 = Math.max(1.0, (var1 - since) / 1000.0);
      double var5 = Math.max(1.0, (var1 - marked) / 1000.0);
      long[] var7 = totals();
      var0.append(
         String.format(
            Locale.ROOT,
            "С запуска в среднем: отдано %.1f КБ/с до сжатия, %.1f КБ/с в проводе, принято %.1f КБ/с.\n",
            var7[0] / 1024.0 / var3,
            var7[1] / 1024.0 / var3,
            var7[2] / 1024.0 / var3
         )
      );
      way(var0, "Сервер -> игроки", OUT, var3, var5, 140);
      way(var0, "Игроки -> сервер", IN, var3, var5, 90);
      var0.append(
         "\n-- По игрокам (кто есть и кто был; КБ/с и пакеты/с в среднем за его время на сервере)\n   отдано  в проводе   принято | пак/с туда  обратно | пинг ср  макс |  минут | игрок\n"
      );
      HashMap<String, DiagNet.Total> var8 = new HashMap<>();
      synchronized (GONE) {
         for (Entry<String, DiagNet.Total> var11 : GONE.entrySet()) {
            DiagNet.Total var12 = var8.computeIfAbsent(var11.getKey(), var0x -> new DiagNet.Total());
            DiagNet.Total var13 = var11.getValue();
            var12.ms = var13.ms;
            var12.outN = var13.outN;
            var12.outBytes = var13.outBytes;
            var12.wire = var13.wire;
            var12.inN = var13.inN;
            var12.inBytes = var13.inBytes;
            var12.pingSum = var13.pingSum;
            var12.pingN = var13.pingN;
            var12.pingMax = var13.pingMax;
         }
      }

      for (DiagNet.Tap var17 : TAPS.values()) {
         var17.add(var8.computeIfAbsent(var17.name, var0x -> new DiagNet.Total()), var1);
      }

      var8.entrySet()
         .stream()
         .sorted((var0x, var1x) -> Long.compare(var1x.getValue().outBytes, var0x.getValue().outBytes))
         .limit(150L)
         .forEach(
            var1x -> {
               DiagNet.Total var2 = var1x.getValue();
               double var3x = Math.max(1.0, var2.ms / 1000.0);
               var0.append(
                  String.format(
                     Locale.ROOT,
                     "%9.1f  %9.1f %9.1f | %10.1f %8.1f | %7d %5d | %6d | %s\n",
                     var2.outBytes / 1024.0 / var3x,
                     var2.wire / 1024.0 / var3x,
                     var2.inBytes / 1024.0 / var3x,
                     var2.outN / var3x,
                     var2.inN / var3x,
                     var2.pingN == 0 ? 0L : var2.pingSum / var2.pingN,
                     var2.pingMax,
                     var2.ms / 60000L,
                     var1x.getKey()
                  )
               );
            }
         );
   }

   private static void way(StringBuilder var0, String var1, DiagNet.Way var2, double var3, double var5, int var7) {
      long var8 = Math.max(1L, var2.bytes.sum());
      var0.append("\n-- ")
         .append(var1)
         .append(" (доля байт | с запуска КБ/с, пак/с | последние ")
         .append((int)(var5 / 60.0))
         .append(" мин КБ/с, пак/с | средний, самый большой пакет, байт | вид)\n");
      ArrayList<DiagNet.Kind> var10 = new ArrayList<>(var2.byName.values());
      if (var2.other.n.sum() > 0L) {
         var10.add(var2.other);
      }

      var10.sort((var0x, var1x) -> Long.compare(var1x.bytes.sum(), var0x.bytes.sum()));

      for (int var11 = 0; var11 < Math.min(var7, var10.size()); var11++) {
         DiagNet.Kind var12 = (DiagNet.Kind)var10.get(var11);
         long var13 = var12.n.sum();
         long var15 = var12.bytes.sum();
         if (var13 != 0L) {
            var0.append(
               String.format(
                  Locale.ROOT,
                  "%6.2f%% | %8.2f %8.1f | %8.2f %8.1f | %7d %8d | %s\n",
                  100.0 * var15 / var8,
                  var15 / 1024.0 / var3,
                  var13 / var3,
                  (var15 - var12.markBytes) / 1024.0 / var5,
                  (var13 - var12.markN) / var5,
                  var15 / var13,
                  var12.max,
                  var12.name
               )
            );
         }
      }
   }

   private static final class InBytes extends ChannelInboundHandlerAdapter {
      final DiagNet.Tap tap;

      InBytes(DiagNet.Tap var1) {
         this.tap = var1;
      }

      public void channelRead(ChannelHandlerContext var1, Object var2) throws Exception {
         if (var2 instanceof ByteBuf var3) {
            try {
               int var4 = var3.readableBytes();
               DiagNet.IN.bytes.add(var4);
               DiagNet.lazyAdd(this.tap.inN, 1L);
               DiagNet.lazyAdd(this.tap.inBytes, (long)var4);
               long var5 = DiagNet.varint(var3, var3.readerIndex(), var3.writerIndex());
               this.tap.arrived = var5 < 0L ? -1 : (int)var5;
               this.tap.arrivedSize = var4;
               this.tap.arrivedKind = null;
               DiagNet.Kind var7 = DiagNet.kindOf(DiagNet.IN, var3, null);
               if (var7 != null) {
                  var7.add(var4);
               } else {
                  this.tap.arrivedKind = DiagNet.PAYLOAD;
               }
            } catch (Throwable var8) {
            }
         }

         var1.fireChannelRead(var2);
      }
   }

   private static final class InPacket extends ChannelInboundHandlerAdapter {
      final DiagNet.Tap tap;

      InPacket(DiagNet.Tap var1) {
         this.tap = var1;
      }

      public void channelRead(ChannelHandlerContext var1, Object var2) throws Exception {
         if (this.tap.arrivedKind == DiagNet.PAYLOAD && var2 instanceof Packet) {
            this.tap.arrivedKind = null;
            DiagNet.Kind var3 = DiagNet.learnId(DiagNet.IN, this.tap.arrived, var2.getClass());
            if (var3 != DiagNet.PAYLOAD) {
               var3.add(this.tap.arrivedSize);
            }
         }

         var1.fireChannelRead(var2);
      }
   }

   static final class Kind {
      final String name;
      final LongAdder n = new LongAdder();
      final LongAdder bytes = new LongAdder();
      volatile int max;
      final boolean app;
      long markN;
      long markBytes;

      Kind(String var1, boolean var2) {
         this.name = var1;
         this.app = var2;
      }

      void add(int var1) {
         this.n.increment();
         this.bytes.add(var1);
         if (var1 > this.max) {
            this.max = var1;
         }
      }
   }

   private static final class OutBytes extends ChannelOutboundHandlerAdapter {
      final DiagNet.Tap tap;

      OutBytes(DiagNet.Tap var1) {
         this.tap = var1;
      }

      public void write(ChannelHandlerContext var1, Object var2, ChannelPromise var3) throws Exception {
         if (var2 instanceof ByteBuf var4) {
            try {
               int var5 = var4.readableBytes();
               DiagNet.kindOf(DiagNet.OUT, var4, this.tap.sending).add(var5);
               DiagNet.OUT.bytes.add(var5);
               DiagNet.lazyAdd(this.tap.outN, 1L);
               DiagNet.lazyAdd(this.tap.outBytes, (long)var5);
            } catch (Throwable var6) {
            }
         }

         var1.write(var2, var3);
      }
   }

   private static final class OutPacket extends ChannelOutboundHandlerAdapter {
      final DiagNet.Tap tap;

      OutPacket(DiagNet.Tap var1) {
         this.tap = var1;
      }

      public void write(ChannelHandlerContext var1, Object var2, ChannelPromise var3) throws Exception {
         this.tap.sending = var2.getClass();
         var1.write(var2, var3);
      }
   }

   private static final class Tap {
      final String name;
      final long start = System.currentTimeMillis();
      final AtomicLong outN = new AtomicLong();
      final AtomicLong outBytes = new AtomicLong();
      final AtomicLong wire = new AtomicLong();
      final AtomicLong inN = new AtomicLong();
      final AtomicLong inBytes = new AtomicLong();
      long pingSum;
      int pingN;
      int pingMax;
      Class<?> sending;
      int arrived = -1;
      int arrivedSize;
      DiagNet.Kind arrivedKind;

      Tap(String var1) {
         this.name = var1;
      }

      void add(DiagNet.Total var1, long var2) {
         var1.ms = var1.ms + (var2 - this.start);
         var1.outN = var1.outN + this.outN.get();
         var1.outBytes = var1.outBytes + this.outBytes.get();
         var1.wire = var1.wire + this.wire.get();
         var1.inN = var1.inN + this.inN.get();
         var1.inBytes = var1.inBytes + this.inBytes.get();
         var1.pingSum = var1.pingSum + this.pingSum;
         var1.pingN = var1.pingN + this.pingN;
         var1.pingMax = Math.max(var1.pingMax, this.pingMax);
      }
   }

   private static final class Total {
      long ms;
      long outN;
      long outBytes;
      long wire;
      long inN;
      long inBytes;
      long pingSum;
      int pingN;
      int pingMax;
   }

   private static final class Way {
      final boolean out;
      final AtomicReferenceArray<DiagNet.Kind> ids = new AtomicReferenceArray<>(256);
      volatile Long2ObjectOpenHashMap<DiagNet.Kind> deep = new Long2ObjectOpenHashMap();
      final Map<String, DiagNet.Kind> byName = new ConcurrentHashMap<>();
      final Map<String, Integer> numbers = new HashMap<>();
      final DiagNet.Kind other = new DiagNet.Kind("(не разобрано)", false);
      final LongAdder bytes = new LongAdder();

      Way(boolean var1) {
         this.out = var1;
      }

      DiagNet.Kind named(String var1, boolean var2) {
         DiagNet.Kind var3 = this.byName.get(var1);
         if (var3 != null) {
            return var3;
         } else {
            return this.byName.size() >= 2500 ? this.other : this.byName.computeIfAbsent(var1, var2x -> new DiagNet.Kind(var1, var2));
         }
      }

      synchronized void learn(long var1, DiagNet.Kind var3) {
         Long2ObjectOpenHashMap var4 = this.deep;
         if (var4.size() < 6000) {
            Long2ObjectOpenHashMap var5 = new Long2ObjectOpenHashMap(var4);
            var5.put(var1, var3);
            this.deep = var5;
         }
      }
   }

   private static final class Wire extends ChannelOutboundHandlerAdapter {
      final DiagNet.Tap tap;

      Wire(DiagNet.Tap var1) {
         this.tap = var1;
      }

      public void write(ChannelHandlerContext var1, Object var2, ChannelPromise var3) throws Exception {
         if (var2 instanceof ByteBuf var4) {
            int var5 = var4.readableBytes();
            DiagNet.WIRE.add(var5);
            DiagNet.lazyAdd(this.tap.wire, (long)var5);
         }

         var1.write(var2, var3);
      }
   }
}
