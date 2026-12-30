package com.flpv.diag;

import com.flpv.ivf.IvfFleet;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import it.unimi.dsi.fastutil.objects.Object2IntMap.Entry;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.FullChunkStatus;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.Ticket;
import net.minecraft.util.SortedArraySet;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.chunk.LevelChunk;

final class DiagWorld {
   private static final int HEAVY = 25;
   private final String dim;
   private int holders;
   private int full;
   private int ticking;
   private int entityTicking;
   private int forced;
   private int items;
   private int itemsOld;
   private int living;
   private int players;
   private int entities;
   private int bes;
   private final Object2IntOpenHashMap<Object> tickets = new Object2IntOpenHashMap();
   private final Object2IntOpenHashMap<EntityType<?>> types = new Object2IntOpenHashMap();
   private final Object2IntOpenHashMap<EntityType<?>> asleep = new Object2IntOpenHashMap();
   private final Object2IntOpenHashMap<BlockEntityType<?>> beTypes = new Object2IntOpenHashMap();
   private final Object2IntOpenHashMap<Object> itemTypes = new Object2IntOpenHashMap();
   private final List<long[]> heavy = new ArrayList<>();
   private final List<DiagWorld.Car> cars = new ArrayList<>();
   private int awake = -1;
   private long costNs;
   private static final Map<UUID, Long> LEFT = new ConcurrentHashMap<>();
   private static final long BORN = System.currentTimeMillis();
   private static Method find;
   private static Method awakeOf;
   private static boolean noAwake;

   private DiagWorld(String var1) {
      this.dim = var1;
   }

   static void leftVehicle(Entity var0) {
      if (LEFT.size() > 5000) {
         LEFT.clear();
      }

      LEFT.put(var0.getUUID(), System.currentTimeMillis());
   }

   static DiagWorld of(ServerLevel var0) {
      long var1 = System.nanoTime();
      DiagWorld var3 = new DiagWorld(var0.dimension().location().toString());
      Long2IntOpenHashMap var4 = new Long2IntOpenHashMap();

      for (Entity var6 : var0.getAllEntities()) {
         var3.entities++;
         var3.types.addTo(var6.getType(), 1);
         var4.addTo(var6.chunkPosition().toLong(), 1);
         if (!var0.isPositionEntityTicking(var6.blockPosition())) {
            var3.asleep.addTo(var6.getType(), 1);
         }

         if (!(var6 instanceof ItemEntity var7)) {
            if (var6 instanceof Player) {
               var3.players++;
            } else if (var6 instanceof LivingEntity) {
               var3.living++;
            }
         } else {
            var3.items++;
            if (var7.getAge() > 5900 || var7.getAge() < 0) {
               var3.itemsOld++;
            }

            var3.itemTypes.addTo(var7.getItem().getItem(), var7.getItem().getCount());
         }
      }

      for (ChunkHolder var18 : var0.getChunkSource().chunkMap.getChunks()) {
         var3.holders++;
         FullChunkStatus var20 = var18.getFullStatus();
         if (var20.isOrAfter(FullChunkStatus.FULL)) {
            var3.full++;
         }

         if (var20.isOrAfter(FullChunkStatus.BLOCK_TICKING)) {
            var3.ticking++;
         }

         if (var20.isOrAfter(FullChunkStatus.ENTITY_TICKING)) {
            var3.entityTicking++;
         }

         LevelChunk var8 = var18.getFullChunk();
         long var9 = var18.getPos().toLong();
         int var11 = 0;
         if (var8 != null) {
            for (BlockEntity var13 : var8.getBlockEntities().values()) {
               var11++;
               var3.beTypes.addTo(var13.getType(), 1);
            }

            var3.bes += var11;
         }

         int var23 = var4.get(var9);
         var3.heavy(3L * var23 + var11, var9, var23, var11);
      }

      var3.forced = var0.getForcedChunks().size();

      try {
         ObjectIterator var17 = var0.getChunkSource().chunkMap.getDistanceManager().tickets.values().iterator();

         while (var17.hasNext()) {
            SortedArraySet<Ticket<?>> var19 = (SortedArraySet<Ticket<?>>)var17.next();

            for (Ticket<?> var22 : var19) {
               var3.tickets.addTo(var22.getType(), 1);
            }
         }
      } catch (Throwable var15) {
         DiagFaults.note("tickets", var15);
      }

      try {
         var3.vehicles(var0);
      } catch (Throwable var14) {
         DiagFaults.note("vehicles", var14);
      }

      var3.costNs = System.nanoTime() - var1;
      return var3;
   }

   private void heavy(long var1, long var3, int var5, int var6) {
      if (var1 > 0L && (this.heavy.size() < 25 || var1 > this.heavy.get(this.heavy.size() - 1)[0])) {
         int var7 = this.heavy.size();

         while (var7 > 0 && ((long[])this.heavy.get(var7 - 1))[0] < var1) {
            var7--;
         }

         this.heavy.add(var7, new long[]{var1, var3, var5, var6});
         if (this.heavy.size() > 25) {
            this.heavy.remove(25);
         }
      }
   }

   private void vehicles(ServerLevel var1) {
      if (IvfFleet.available()) {
         long var2 = System.currentTimeMillis();

         for (Entity var5 : IvfFleet.vehicles(var1)) {
            Long var6 = LEFT.get(var5.getUUID());
            this.cars
               .add(
                  new DiagWorld.Car(
                     String.valueOf(IvfFleet.modelId(var5)),
                     var5.getBlockX(),
                     var5.getBlockY(),
                     var5.getBlockZ(),
                     IvfFleet.hasOccupants(var5),
                     IvfFleet.isWreck(var5),
                     var2 - (var6 == null ? BORN : var6)
                  )
               );
         }

         if (!noAwake && !this.cars.isEmpty()) {
            try {
               if (find == null) {
                  Class var8 = Class.forName("ivf.forge.vehicle.VehicleWorld", false, DiagWorld.class.getClassLoader());
                  find = var8.getMethod("find", Level.class);
                  awakeOf = var8.getDeclaredMethod("awake");
                  awakeOf.setAccessible(true);
               }

               Object var9 = find.invoke(null, var1);
               if (var9 != null) {
                  this.awake = (Integer)awakeOf.invoke(var9);
               }
            } catch (Throwable var7) {
               noAwake = true;
            }
         }
      }
   }

   int entities() {
      return this.entities;
   }

   private static <T> void top(StringBuilder var0, Object2IntOpenHashMap<T> var1, int var2, Function<T, String> var3) {
      var1.object2IntEntrySet()
         .stream()
         .sorted((var0x, var1x) -> var1x.getIntValue() - var0x.getIntValue())
         .limit(var2)
         .forEach(var2x -> var0.append(String.format(Locale.ROOT, "%7d  %s\n", var2x.getIntValue(), var3.apply(var2x.getKey()))));
   }

   void write(StringBuilder var1) {
      var1.append("\n== ").append(this.dim).append(String.format(Locale.ROOT, " (подсчёт занял на потоке сервера %.1f мс)\n", this.costNs / 1000000.0));
      var1.append("Чанков в памяти ")
         .append(this.holders)
         .append(", полных ")
         .append(this.full)
         .append(", тикают блоки ")
         .append(this.ticking)
         .append(", тикают сущности ")
         .append(this.entityTicking)
         .append(", закреплено командой ")
         .append(this.forced)
         .append(". Сущностей ")
         .append(this.entities)
         .append(" (игроков ")
         .append(this.players)
         .append(", живых ")
         .append(this.living)
         .append(", предметов на земле ")
         .append(this.items)
         .append(", из них вечных или старше 5 мин ")
         .append(this.itemsOld)
         .append("). Блок-сущностей ")
         .append(this.bes)
         .append(".\n");
      if (this.entities != 0 || this.bes != 0) {
         var1.append("-- Билеты, которые держат чанки (тип: сколько)\n");
         top(var1, this.tickets, 20, var0 -> String.valueOf(var0));
         var1.append("-- Сущности по типам (40 самых частых; «спит» = чанк их не тикает)\n");
         this.types
            .object2IntEntrySet()
            .stream()
            .sorted((var0, var1x) -> var1x.getIntValue() - var0.getIntValue())
            .limit(40L)
            .forEach(
               var2x -> var1.append(
                  String.format(
                     Locale.ROOT,
                     "%7d  %s%s\n",
                     var2x.getIntValue(),
                     BuiltInRegistries.ENTITY_TYPE.getKey((EntityType)var2x.getKey()),
                     this.asleep.getInt(var2x.getKey()) > 0 ? " (спит " + this.asleep.getInt(var2x.getKey()) + ")" : ""
                  )
               )
            );
         int var2 = 0;
         StringBuilder var3 = new StringBuilder();
         ObjectIterator var4 = this.types.object2IntEntrySet().iterator();

         while (var4.hasNext()) {
            Entry var5 = (Entry)var4.next();
            String var6 = String.valueOf(BuiltInRegistries.ENTITY_TYPE.getKey((EntityType)var5.getKey()));
            if (var6.startsWith("fullfud:")
               || var6.contains("drone")
               || var6.contains("missile")
               || var6.contains("rocket")
               || var6.contains("shahed")
               || var6.contains("inbound")) {
               var2 += var5.getIntValue();
               var3.append(var6).append(' ').append(var5.getIntValue()).append("; ");
            }
         }

         if (var2 > 0) {
            var1.append("Дроны, ракеты и их части: ").append(var2).append(" (").append((CharSequence)var3).append(")\n");
         }

         if (!this.beTypes.isEmpty()) {
            var1.append("-- Блок-сущности по типам\n");
            top(var1, this.beTypes, 40, var0 -> String.valueOf(BlockEntityType.getKey(var0)));
         }

         if (!this.itemTypes.isEmpty()) {
            var1.append("-- Предметы на земле (штук)\n");
            top(var1, this.itemTypes, 15, var0 -> String.valueOf(BuiltInRegistries.ITEM.getKey((Item)var0)));
         }

         var1.append("-- Тяжёлые чанки (вес = 3 x сущности + блок-сущности; координаты блока середины)\n");

         for (long[] var10 : this.heavy) {
            ChunkPos var12 = new ChunkPos(var10[1]);
            var1.append(
               String.format(
                  Locale.ROOT, "%7d  x %d z %d: сущностей %d, блок-сущностей %d\n", var10[0], var12.getMiddleBlockX(), var12.getMiddleBlockZ(), var10[2], var10[3]
               )
            );
         }

         if (!this.cars.isEmpty()) {
            int var9 = 0;
            int var11 = 0;

            for (DiagWorld.Car var7 : this.cars) {
               if (var7.crew) {
                  var9++;
               }

               if (var7.wreck) {
                  var11++;
               }
            }

            var1.append("-- Техника IVF: ")
               .append(this.cars.size())
               .append(", с людьми ")
               .append(var9)
               .append(", остовов ")
               .append(var11)
               .append(this.awake < 0 ? "" : ", физика считает " + this.awake + ", спит " + Math.max(0, this.cars.size() - this.awake))
               .append("\n   брошена дольше всех (мин с последнего выхода экипажа или с запуска сервера):\n");
            this.cars
               .stream()
               .filter(var0 -> !var0.crew)
               .sorted((var0, var1x) -> Long.compare(var1x.idleMs, var0.idleMs))
               .limit(60L)
               .forEach(
                  var1x -> var1.append(
                     String.format(
                        Locale.ROOT, "%7d  %s x %d y %d z %d%s\n", var1x.idleMs / 60000L, var1x.model, var1x.x, var1x.y, var1x.z, var1x.wreck ? " (остов)" : ""
                     )
                  )
               );
         }
      }
   }

   private record Car(String model, int x, int y, int z, boolean crew, boolean wreck, long idleMs) {
   }
}
