package ru.frontpole.salut;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.loading.FMLPaths;

public final class Server {
   static final ZoneId MSK = ZoneId.of("Europe/Moscow");
   static final double RANGE = 1024.0;
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
   private static Server.Config config = new Server.Config();
   private static Server.State state = new Server.State();
   private static boolean dirty;
   private static final Map<UUID, StashEntity> SHOWN = new HashMap<>();
   private static final Map<UUID, Long> LAST = new HashMap<>();
   private static final Deque<Long> SKY = new ArrayDeque<>();
   private static final Deque<Long> PLAIN = new ArrayDeque<>();
   private static final Random RND = new Random();
   private static int ticks;

   private static Path file(String n) {
      return FMLPaths.CONFIGDIR.get().resolve("flpv").resolve(n);
   }

   private static <T> T read(String n, Class<T> c, T none) {
      try {
         if (Files.exists(file(n))) {
            T t = (T)GSON.fromJson(Files.readString(file(n)), c);
            if (t != null) {
               return t;
            }
         }
      } catch (Exception var6) {
         Salut.LOG.error("[Salut] {} не читается, откладываю его в сторону", n, var6);

         try {
            Files.move(file(n), file(n + ".bad-" + System.currentTimeMillis()));
         } catch (Exception var5) {
         }
      }

      return none;
   }

   private static void write(String n, Object o) {
      try {
         Files.createDirectories(file(n).getParent());
         Path t = file(n + ".tmp");
         Files.writeString(t, GSON.toJson(o));
         Files.move(t, file(n), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
      } catch (Exception var3) {
         Salut.LOG.error("[Salut] {} не записан", n, var3);
      }
   }

   private static void save() {
      dirty = false;
      write("fpsalut_state.json", state);
   }

   @SubscribeEvent
   public static void started(ServerStartedEvent e) {
      config = read("fpsalut.json", Server.Config.class, new Server.Config());
      if (config.prices == null) {
         config.prices = new TreeMap<>();
      }

      for (Kind k : Kind.values()) {
         config.prices.putIfAbsent(k.id, k.price);
      }

      write("fpsalut.json", config);
      state = read("fpsalut_state.json", Server.State.class, new Server.State());
      if (state.people == null) {
         state.people = new HashMap<>();
      }

      if (state.fired == null) {
         state.fired = new TreeMap<>();
      }

      SHOWN.clear();
      Flp.check();

      for (Entry<String, Server.Person> en : state.people.entrySet()) {
         for (Entry<String, Server.Ticket> t : en.getValue().tickets.entrySet()) {
            if ("start".equals(t.getValue().status)) {
               Salut.LOG
                  .warn(
                     "[Salut] ПРОВЕРИТЬ: покупка {} игрока {} за {} FP оборвалась при списании, до неё было {} FP",
                     new Object[]{t.getKey(), t.getValue().name, t.getValue().price, t.getValue().before}
                  );
            }
         }
      }

      Salut.LOG.info("[Salut] продажа {} до {}, запуск до {}", new Object[]{open() ? "идёт" : "закрыта", config.until, config.launchUntil});
   }

   @SubscribeEvent
   public static void stopping(ServerStoppingEvent e) {
      save();
   }

   private static long ms(String s) {
      try {
         return LocalDateTime.parse(s.trim()).atZone(MSK).toInstant().toEpochMilli();
      } catch (Exception var2) {
         return 0L;
      }
   }

   static boolean open() {
      return config.sale && !Flp.broken && System.currentTimeMillis() < ms(config.until);
   }

   private static boolean over() {
      return System.currentTimeMillis() >= ms(config.launchUntil);
   }

   private static Server.Person person(ServerPlayer p) {
      Server.Person q = state.people.computeIfAbsent(p.getUUID().toString(), k -> new Server.Person());
      String day = LocalDate.ofInstant(Instant.now(), MSK).toString();
      if (!day.equals(q.day)) {
         q.day = day;
         q.bought.clear();
      }

      return q;
   }

   private static int price(Kind k) {
      return Math.max(1, config.prices.getOrDefault(k.id, k.price));
   }

   static void receive(ServerPlayer p, int op, CompoundTag t) {
      if (op == 1) {
         shop(p, true, "", true);
      } else if (op == 2) {
         Long last = LAST.get(p.getUUID());
         long now = System.currentTimeMillis();
         if (last != null && now - last < 400L) {
            return;
         }

         LAST.put(p.getUUID(), now);
         Kind k = Kind.of(t.getString("Kind"));
         int n = Math.max(1, Math.min(10, t.getInt("Times")));
         if (k == null) {
            return;
         }

         String no = buy(p, k, k.fp ? 1 : n, t.getInt("Price"));
         shop(p, false, no != null ? no : (k.fp ? "Куплено! «" + k.title + "» у тебя в инвентаре." : "Куплено! Забери закладку, метка на экране."), no == null);
      }
   }

   private static void shop(ServerPlayer p, boolean opens, String text, boolean ok) {
      if (Flp.nearSanta(p)) {
         if (opens) {
            deliver(p);
         }

         Server.Person q = person(p);
         CompoundTag t = new CompoundTag();
         t.putBoolean("Open", opens);
         t.putBoolean("Sale", open());
         t.putLong("Left", Math.max(0L, ms(config.until) - System.currentTimeMillis()));
         t.putString("Text", text);
         t.putBoolean("Ok", ok);
         t.putLong("Dollars", Flp.dollars(p));
         t.putInt("Coins", Flp.coins(p));
         CompoundTag pr = new CompoundTag();
         CompoundTag bo = new CompoundTag();

         for (Kind k : Kind.values()) {
            pr.putInt(k.id, price(k));
            bo.putInt(k.id, q.bought.getOrDefault(k.id, 0));
         }

         t.put("Prices", pr);
         t.put("Bought", bo);
         Net.to(p, 2, t);
      }
   }

   private static String buy(ServerPlayer p, Kind k, int n, int seen) {
      if (Flp.broken) {
         return "Продажа временно закрыта.";
      } else if (!open()) {
         return "Продажа закончилась.";
      } else if (!Flp.nearSanta(p)) {
         return "Подойди к Деду Морозу.";
      } else if (seen != price(k)) {
         return "Цена изменилась, посмотри ещё раз.";
      } else {
         Server.Person q = person(p);
         if (k.fp) {
            if (p.getInventory().getFreeSlot() < 0) {
               return "Освободи место в инвентаре.";
            } else {
               String id = UUID.randomUUID().toString().substring(0, 13);
               Server.Ticket t = new Server.Ticket();
               t.kind = k.id;
               t.price = price(k);
               t.name = p.getGameProfile().getName();
               t.at = System.currentTimeMillis();
               t.before = Flp.coins(p);
               q.tickets.put(id, t);
               save();

               String no;
               try {
                  no = Flp.payCoins(p, t.price, k.title);
               } catch (Throwable var10) {
                  Salut.LOG.error("[Salut] списание FP у {} не удалось, билет {}", new Object[]{t.name, id, var10});
                  return "Не получилось, FP проверит администрация. Билет " + id;
               }

               if (no != null) {
                  q.tickets.remove(id);
                  save();
                  return no;
               } else {
                  t.status = "paid";
                  save();
                  deliver(p);
                  return null;
               }
            }
         } else {
            int had = q.bought.getOrDefault(k.id, 0);
            if (k.daily > 0 && had + n > k.daily) {
               return had >= k.daily ? "На сегодня хватит: " + k.daily + " в день." : "Сегодня можно ещё " + (k.daily - had) + ".";
            } else {
               int cost = price(k) * n;
               String nox = Flp.payDollars(p, cost, k.title + (n > 1 ? " x" + n : ""));
               if (nox != null) {
                  return nox;
               } else {
                  q.bought.merge(k.id, n, Integer::sum);
                  boolean fresh = q.stash == null;
                  if (fresh) {
                     q.stash = spot(p);
                  }

                  q.stash.goods.merge(k.id, k.pack * n, Integer::sum);
                  save();
                  mark(p, q.stash);
                  if (fresh) {
                     int d = (int)Math.hypot((double)q.stash.x - p.getX(), (double)q.stash.z - p.getZ());
                     p.sendSystemMessage(
                        Component.literal(
                           "§b[Дед Мороз] §fТвоя закладка в §e"
                              + d
                              + " м§f отсюда: X "
                              + q.stash.x
                              + ", Z "
                              + q.stash.z
                              + ". Метка и стрелка на экране. Чужие её не возьмут."
                        )
                     );
                  }

                  return null;
               }
            }
         }
      }
   }

   private static void deliver(ServerPlayer p) {
      Server.Person q = person(p);

      for (Entry<String, Server.Ticket> en : q.tickets.entrySet()) {
         Server.Ticket t = en.getValue();
         Kind k = Kind.of(t.kind);
         if (k != null && "paid".equals(t.status) && !over()) {
            if (p.getInventory().getFreeSlot() < 0) {
               p.sendSystemMessage(Component.literal("§b[Дед Мороз] §fДля «" + k.title + "» нет места. Освободи слот и подойди ещё раз."));
               return;
            }

            t.status = "given";
            save();
            ItemStack s = new ItemStack((ItemLike)Salut.ITEM.get(k).get());
            s.getOrCreateTag().putString("Serial", en.getKey());
            p.getInventory().add(s);
            p.inventoryMenu.broadcastChanges();
            Flp.log(p, "выдан " + k.title + ", билет " + en.getKey());
         }
      }
   }

   private static Server.Stash spot(ServerPlayer p) {
      double bx = p.getX();
      double bz = p.getZ();
      double best = Double.MAX_VALUE;
      List<double[]> bases = new ArrayList<>();

      try {
         for (String l : Files.readAllLines(file("spawns.txt"))) {
            String[] a = l.trim().split(":");
            if (a.length >= 5 && a[0].equals("base")) {
               bases.add(new double[]{Double.parseDouble(a[2]), Double.parseDouble(a[4])});
            }
         }
      } catch (Exception var14) {
      }

      for (double[] b : bases) {
         double d = Math.hypot(b[0] - p.getX(), b[1] - p.getZ());
         if (d < best && d < 3000.0) {
            best = d;
            bx = b[0];
            bz = b[1];
         }
      }

      Server.Stash s = new Server.Stash();

      for (int i = 0; i < 60; i++) {
         double a = RND.nextDouble() * Math.PI * 2.0;
         double r = (double)config.stashMin + RND.nextDouble() * (double)Math.max(1, config.stashMax - config.stashMin);
         s.x = (int)(bx + Math.cos(a) * r);
         s.z = (int)(bz + Math.sin(a) * r);
         if (bases.isEmpty() || Math.abs(s.x) < 2500 && (double)Math.abs(s.z) < Math.abs(bz) - 200.0) {
            break;
         }
      }

      return s;
   }

   static void mark(ServerPlayer p, Server.Stash s) {
      CompoundTag t = new CompoundTag();
      if (s != null) {
         t.putInt("X", s.x);
         t.putInt("Z", s.z);
         t.putInt("Y", s.y);
         t.putBoolean("On", true);
      }

      Net.to(p, 3, t);
   }

   private static void near(ServerPlayer p) {
      Server.Person q = state.people.get(p.getUUID().toString());
      if (q != null && q.stash != null && p.level().dimension() == Level.OVERWORLD) {
         Server.Stash s = q.stash;
         double dx = (double)s.x + 0.5 - p.getX();
         double dz = (double)s.z + 0.5 - p.getZ();
         StashEntity e = SHOWN.get(p.getUUID());
         if (e == null || e.isRemoved()) {
            if (!(dx * dx + dz * dz > 6400.0)) {
               ServerLevel l = p.serverLevel();

               for (int i = 0; i < 80; i++) {
                  int x = s.x + (i == 0 ? 0 : RND.nextInt(49) - 24);
                  int z = s.z + (i == 0 ? 0 : RND.nextInt(49) - 24);
                  if (!l.hasChunk(x >> 4, z >> 4)) {
                     return;
                  }

                  int y = l.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                  BlockPos g = new BlockPos(x, y - 1, z);
                  BlockState b = l.getBlockState(g);
                  boolean good = b.getFluidState().isEmpty() && b.isFaceSturdy(l, g, Direction.UP) && l.getBlockState(g.above()).getFluidState().isEmpty();
                  if (!good && b.is(Blocks.SNOW)) {
                     good = true;
                  }

                  if (good || i >= 79) {
                     s.x = x;
                     s.z = z;
                     s.y = y;
                     break;
                  }
               }

               e = new StashEntity((EntityType<? extends StashEntity>)Salut.STASH.get(), l);
               e.owner = p.getUUID();
               e.setPos((double)s.x + 0.5, (double)s.y, (double)s.z + 0.5);
               e.setYRot((float)RND.nextInt(360));
               if (l.addFreshEntity(e)) {
                  SHOWN.put(p.getUUID(), e);
               }

               dirty = true;
               mark(p, s);
            }
         }
      }
   }

   static boolean stashStands(StashEntity e) {
      return e.owner != null && SHOWN.get(e.owner) == e && ((ServerLevel)e.level()).getServer().getPlayerList().getPlayer(e.owner) != null;
   }

   static void take(ServerPlayer p, StashEntity e) {
      if (!e.isRemoved()) {
         if (!p.getUUID().equals(e.owner)) {
            p.displayClientMessage(Component.literal("§eЧужая закладка."), true);
         } else {
            Server.Person q = person(p);
            if (q.stash == null) {
               e.discard();
            } else {
               boolean full = false;
               StringBuilder got = new StringBuilder();

               for (Kind k : Kind.values()) {
                  int n = q.stash.goods.getOrDefault(k.id, 0);
                  int put = 0;

                  while (n > 0) {
                     ItemStack s = new ItemStack((ItemLike)Salut.ITEM.get(k).get(), Math.min(n, 16));
                     int c = s.getCount();
                     p.getInventory().add(s);
                     int in = c - s.getCount();
                     n -= in;
                     put += in;
                     if (in < c) {
                        full = true;
                        break;
                     }
                  }

                  if (n > 0) {
                     q.stash.goods.put(k.id, n);
                  } else {
                     q.stash.goods.remove(k.id);
                  }

                  if (put > 0) {
                     got.append(got.isEmpty() ? "" : ", ").append(k.title).append(" ×").append(put);
                  }
               }

               p.inventoryMenu.broadcastChanges();
               if (!got.isEmpty()) {
                  Flp.log(p, "забрал закладку: " + got);
                  p.sendSystemMessage(
                     Component.literal(
                        "§a[Закладка] §f"
                           + got
                           + ". §7Клади в быстрые слоты 5–9. Петарду правая кнопка сразу поджигает и бросает, остальное ставь и поджигай зажигалкой."
                     )
                  );
                  p.level().playSound(null, p.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 1.0F, 0.8F);
               }

               if (q.stash.goods.isEmpty()) {
                  q.stash = null;
                  SHOWN.remove(p.getUUID());
                  e.discard();
                  mark(p, null);
               } else if (full) {
                  p.displayClientMessage(Component.literal("§eНет места, остальное лежит здесь."), true);
               }

               save();
            }
         }
      }
   }

   static DeviceEntity device(ServerPlayer p, Kind k, ItemStack s) {
      DeviceEntity e = new DeviceEntity((EntityType<? extends DeviceEntity>)Salut.DEVICE.get(), p.level());
      e.kind(k);
      e.owner = p.getUUID();
      e.ownerName = p.getGameProfile().getName();
      e.serial = s.hasTag() ? s.getTag().getString("Serial") : "";
      return e;
   }

   static ItemStack stack(DeviceEntity e) {
      ItemStack s = new ItemStack((ItemLike)Salut.ITEM.get(e.kind()).get());
      if (!e.serial.isEmpty()) {
         s.getOrCreateTag().putString("Serial", e.serial);
      }

      return s;
   }

   private static boolean spent(String serial) {
      if (serial.isEmpty()) {
         return false;
      } else {
         for (Server.Person q : state.people.values()) {
            Server.Ticket t = q.tickets.get(serial);
            if (t != null) {
               return t.status.equals("fired") || t.status.equals("back");
            }
         }

         return false;
      }
   }

   static String refusal(ServerPlayer p, Kind k, ItemStack s, Vec3 at, boolean thrown) {
      if (over()) {
         return "Праздник закончился, запускать больше нельзя.";
      } else if (s.hasTag() && spent(s.getTag().getString("Serial"))) {
         s.setCount(0);
         return "Этот заряд уже использован.";
      } else if (!thrown) {
         int n = 0;

         for (DeviceEntity e : p.serverLevel().getEntitiesOfClass(DeviceEntity.class, p.getBoundingBox().inflate(48.0))) {
            if (p.getUUID().equals(e.owner)) {
               n++;
            }
         }

         return n >= 10 ? "Рядом уже стоит десять твоих. Сначала запусти их." : null;
      } else {
         String wait = wait(p, k);
         return wait != null ? wait : Flp.zone(p, at);
      }
   }

   private static String wait(ServerPlayer p, Kind k) {
      Long last = LAST.get(p.getUUID());
      long gap = k.small ? 700L : 1500L;
      return last != null && System.currentTimeMillis() - last < gap ? "Не так быстро." : null;
   }

   static String lightRefusal(ServerPlayer p, DeviceEntity e) {
      if (over()) {
         return "Праздник закончился, запускать больше нельзя.";
      } else if (spent(e.serial)) {
         e.discard();
         return "Этот заряд уже использован.";
      } else {
         String w = wait(p, e.kind());
         if (w != null) {
            return w;
         } else {
            return !e.kind().small
                  && e.kind() != Kind.FOUNT
                  && (double)e.level().getHeight(Types.MOTION_BLOCKING, e.getBlockX(), e.getBlockZ()) > e.getY() + 2.0
               ? "Сверху крыша или ветки. Поставь под открытым небом."
               : Flp.zone(p, e.position());
         }
      }
   }

   static void lit(ServerPlayer p, DeviceEntity e) {
      LAST.put(p.getUUID(), System.currentTimeMillis());
      e.level().playSound(null, e.blockPosition(), SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 1.0F, 1.0F);
   }

   static boolean mayFire(DeviceEntity e) {
      long now = System.currentTimeMillis();

      while (!SKY.isEmpty() && now - SKY.peek() > 7000L) {
         SKY.poll();
      }

      while (!PLAIN.isEmpty() && now - PLAIN.peek() > 1000L) {
         PLAIN.poll();
      }

      return e.kind() == Kind.T150 ? SKY.size() < 3 : PLAIN.size() < 8;
   }

   static void fire(DeviceEntity e) {
      Kind k = e.kind();
      if (spent(e.serial)) {
         e.discard();
      } else {
         (k == Kind.T150 ? SKY : PLAIN).add(System.currentTimeMillis());
         if (!e.serial.isEmpty()) {
            for (Server.Person q : state.people.values()) {
               if (q.tickets.containsKey(e.serial)) {
                  q.tickets.get(e.serial).status = "fired";
               }
            }

            save();
         }

         state.fired.merge(k.id, 1, Integer::sum);
         dirty = true;
         show(e, k);
         if (k == Kind.T150) {
            Component c = Component.literal("§6[Салют] §e" + e.ownerName + " §fзапускает салют 150 мм! §7Смотри в небо.");

            for (ServerPlayer p : ((ServerLevel)e.level()).getServer().getPlayerList().getPlayers()) {
               p.sendSystemMessage(c);
            }
         }

         if (k.fp) {
            Salut.LOG.info("[Salut] {} запустил {} ({}), {}", new Object[]{e.ownerName, k.id, e.serial, e.blockPosition().toShortString()});
         }
      }
   }

   static void show(DeviceEntity e, Kind k) {
      show((ServerLevel)e.level(), e.position(), e.getId(), k);
   }

   private static void show(ServerLevel l, Vec3 at, int id, Kind k) {
      CompoundTag t = new CompoundTag();
      t.putByte("Kind", (byte)k.ordinal());
      t.putDouble("X", at.x);
      t.putDouble("Y", at.y);
      t.putDouble("Z", at.z);
      t.putInt("Id", id);
      t.putLong("Seed", RND.nextLong());

      for (ServerPlayer p : l.players()) {
         if (k == Kind.T150 || p.distanceToSqr(at) <= 1048576.0) {
            Net.to(p, 1, t);
         }
      }
   }

   static void wet(DeviceEntity e) {
      e.spawnAtLocation(stack(e));
      e.discard();
   }

   static void back(DeviceEntity e) {
      e.spawnAtLocation(stack(e));
      e.discard();
   }

   @SubscribeEvent
   public static void tick(ServerTickEvent e) {
      if (e.phase == Phase.END && ++ticks % 20 == 7) {
         MinecraftServer s = e.getServer();

         for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            near(p);
         }

         if (dirty && ticks % 600 < 20) {
            save();
         }
      }
   }

   @SubscribeEvent
   public static void login(PlayerLoggedInEvent e) {
      if (e.getEntity() instanceof ServerPlayer p) {
         Server.Person q = state.people.get(p.getUUID().toString());
         if (q != null) {
            if (q.stash != null) {
               mark(p, q.stash);
            }

            if (over() && !Flp.broken) {
               for (Entry<String, Server.Ticket> en : q.tickets.entrySet()) {
                  Server.Ticket t = en.getValue();
                  if (t.status.equals("paid") || t.status.equals("given")) {
                     t.status = "back";
                     save();

                     try {
                        Flp.backCoins(p, t.price, t.kind);
                        p.sendSystemMessage(Component.literal("§b[Дед Мороз] §fНезапущенный фейерверк: вернули §e" + t.price + " FP§f."));
                     } catch (Throwable var7) {
                        t.status = "paid";
                        save();
                        Salut.LOG.error("[Salut] возврат {} FP игроку {} не удался", new Object[]{t.price, t.name, var7});
                     }
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void logout(PlayerLoggedOutEvent e) {
      StashEntity s = SHOWN.remove(e.getEntity().getUUID());
      if (s != null) {
         s.discard();
      }

      LAST.remove(e.getEntity().getUUID());
   }

   @SubscribeEvent
   public static void commands(RegisterCommandsEvent e) {
      RequiredArgumentBuilder<CommandSourceStack, String> kinds = Commands.argument("kind", StringArgumentType.word()).suggests((c, b) -> {
         for (Kind k : Kind.values()) {
            b.suggest(k.id);
         }

         return b.buildFuture();
      });
      e.getDispatcher()
         .register(
            (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                              "fpsalut"
                           )
                           .requires(s -> s.hasPermission(2)))
                        .then(Commands.literal("give").then(Commands.argument("player", EntityArgument.player()).then(kinds.executes(c -> {
                           Kind k = Kind.of(StringArgumentType.getString(c, "kind"));
                           if (k == null) {
                              return 0;
                           } else {
                              ServerPlayer p = EntityArgument.getPlayer(c, "player");
                              p.getInventory().add(new ItemStack((ItemLike)Salut.ITEM.get(k).get(), k.fp ? 1 : 16));
                              Flp.log(p, "выдано командой: " + k.title);
                              return 1;
                           }
                        })))))
                     .then(
                        Commands.literal("test")
                           .then(
                              ((RequiredArgumentBuilder)Commands.argument("kind", StringArgumentType.word()).executes(c -> {
                                    Kind k = Kind.of(StringArgumentType.getString(c, "kind"));
                                    if (k == null) {
                                       return 0;
                                    } else {
                                       show(((CommandSourceStack)c.getSource()).getLevel(), ((CommandSourceStack)c.getSource()).getPosition(), -1, k);
                                       return 1;
                                    }
                                 }))
                                 .then(
                                    Commands.argument("away", IntegerArgumentType.integer(0, 30000))
                                       .executes(
                                          c -> {
                                             Kind k = Kind.of(StringArgumentType.getString(c, "kind"));
                                             if (k == null) {
                                                return 0;
                                             } else {
                                                show(
                                                   ((CommandSourceStack)c.getSource()).getLevel(),
                                                   ((CommandSourceStack)c.getSource())
                                                      .getPosition()
                                                      .add(0.0, 0.0, (double)(-IntegerArgumentType.getInteger(c, "away"))),
                                                   -1,
                                                   k
                                                );
                                                return 1;
                                             }
                                          }
                                       )
                                 )
                           )
                     ))
                  .then(
                     ((LiteralArgumentBuilder)Commands.literal("sale").then(Commands.literal("on").executes(c -> sale(true))))
                        .then(Commands.literal("off").executes(c -> sale(false)))
                  ))
               .then(
                  Commands.literal("status")
                     .executes(
                        c -> {
                           int st = 0;
                           int tk = 0;

                           for (Server.Person q : state.people.values()) {
                              if (q.stash != null) {
                                 st++;
                              }

                              tk += q.tickets.size();
                           }

                           String s = "Продажа "
                              + (open() ? "идёт" : "закрыта")
                              + " до "
                              + config.until
                              + ". Закладок лежит: "
                              + st
                              + ", куплено за FP: "
                              + tk
                              + ", запущено: "
                              + state.fired;
                           ((CommandSourceStack)c.getSource()).sendSuccess(() -> Component.literal(s), false);
                           return 1;
                        }
                     )
               )
         );
   }

   private static int sale(boolean on) {
      config.sale = on;
      write("fpsalut.json", config);
      return 1;
   }

   public static final class Config {
      public boolean sale = true;
      public String until = "2027-01-03T00:00";
      public String launchUntil = "2027-01-15T00:00";
      public int stashMin = 1000;
      public int stashMax = 2000;
      public Map<String, Integer> prices = new TreeMap<>();
   }

   static final class Person {
      String day = "";
      Map<String, Integer> bought = new TreeMap<>();
      Server.Stash stash;
      Map<String, Server.Ticket> tickets = new LinkedHashMap<>();
   }

   static final class Stash {
      int x;
      int z;
      int y = -999;
      Map<String, Integer> goods = new TreeMap<>();
   }

   static final class State {
      Map<String, Server.Person> people = new HashMap<>();
      Map<String, Integer> fired = new TreeMap<>();
   }

   static final class Ticket {
      String kind;
      String status = "start";
      String name;
      long at;
      int price;
      int before;
   }
}
