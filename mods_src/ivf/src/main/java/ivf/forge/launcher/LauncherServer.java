package ivf.forge.launcher;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.network.PacketDistributor;

public final class LauncherServer {
   public static final int SHOULDER_TICKS = 6;
   public static final double EJECT_SPEED = 1.4;
   public static final double BACKBLAST = 5.0;
   public static final int CONE_CLEAR = 0;
   public static final int CONE_WALL = 1;
   public static final int CONE_PERSON = 2;
   public static final int CONE_ROOM = 3;

   private LauncherServer() {
   }

   public static long next(ItemStack stack) {
      return stack.hasTag() ? stack.getTag().getLong("Next") : 0L;
   }

   public static void fire(ServerPlayer player, int targetId) {
      fire(player, targetId, 0);
   }

   public static int cone(Level level, LivingEntity shooter, LauncherSpec spec) {
      if (spec.kick().soft()) {
         return 0;
      } else {
         Vec3 eye = shooter.getEyePosition();
         Vec3 look = shooter.getViewVector(1.0F);
         Vec3 back = look.scale(-1.0);
         Vec3 breech = eye.add(look.scale(-0.6)).add(0.0, -0.12, 0.0);
         if (blocked(level, breech, breech.add(back.scale(2.0)), shooter)) {
            return 1;
         } else {
            double reach = spec.backblast();
            AABB area = new AABB(breech, breech.add(back.scale(reach))).inflate(1.5);

            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, area, ex -> ex != shooter && ex.isAlive() && ex instanceof Player p && !p.isSpectator())) {
               Vec3 to = e.getBoundingBox().getCenter().subtract(breech);
               double along = to.dot(back);
               if (along >= 0.0 && along <= reach && to.subtract(back.scale(along)).length() <= 0.8 + along * 0.3) {
                  return 2;
               }
            }

            if (blocked(level, eye, eye.add(0.0, 6.0, 0.0), shooter)) {
               int walls = 0;

               for (int i = 0; i < 4; i++) {
                  Vec3 d = new Vec3(i == 0 ? 6.0 : (i == 1 ? -6.0 : 0.0), 0.0, i == 2 ? 6.0 : (i == 3 ? -6.0 : 0.0));
                  if (blocked(level, eye, eye.add(d), shooter)) {
                     walls++;
                  }
               }

               if (walls >= 3) {
                  return 3;
               }
            }

            return 0;
         }
      }
   }

   private static boolean blocked(Level level, Vec3 from, Vec3 to, Entity shooter) {
      return level.clip(new ClipContext(from, to, Block.COLLIDER, Fluid.NONE, shooter)).getType() != Type.MISS;
   }

   public static void fire(ServerPlayer player, int targetId, int mode) {
      ItemStack stack = player.getMainHandItem();
      if (stack.getItem() instanceof LauncherItem item && !player.isSpectator() && player.isAlive()) {
         LauncherSpec spec = item.spec;
         ServerLevel level = player.serverLevel();
         if (player.isUsingItem() && player.getUsedItemHand() == InteractionHand.MAIN_HAND && player.getTicksUsingItem() >= 6) {
            if (player.isPassenger()) {
               player.displayClientMessage(Component.literal("§cИз техники гранатомёт не применить: спешьтесь."), true);
            } else if (level.getGameTime() >= next(stack)) {
               LauncherSpec.Ammo ammo = LauncherItem.loaded(stack);
               if (!LauncherItem.ready(stack)) {
                  level.playSound(
                     null, player.getX(), player.getEyeY(), player.getZ(), (SoundEvent)LauncherRegistry.CLICK.get(), SoundSource.PLAYERS, 1.0F, 1.0F
                  );
                  player.displayClientMessage(Component.literal("§cНе заряжен: R — зарядить " + spec.ammo.name), true);
               } else {
                  Entity target = null;
                  if (spec.guidance != LauncherSpec.Guidance.NONE) {
                     if (LauncherItem.battery(stack) <= 0) {
                        level.playSound(
                           null,
                           player.getX(),
                           player.getEyeY(),
                           player.getZ(),
                           (SoundEvent)LauncherRegistry.CLICK.get(),
                           SoundSource.PLAYERS,
                           1.0F,
                           1.0F
                        );
                        player.displayClientMessage(Component.literal("§cБатарея ГСН села: R — поставить новую"), true);
                        return;
                     }

                     target = targetId < 0 ? null : level.getEntity(targetId);
                     if (target == null || player.getTicksUsingItem() < spec.lockTicks - 2 || !LockTargets.held(spec, player, target)) {
                        level.playSound(
                           null,
                           player.getX(),
                           player.getEyeY(),
                           player.getZ(),
                           (SoundEvent)LauncherRegistry.CLICK.get(),
                           SoundSource.PLAYERS,
                           1.0F,
                           1.0F
                        );
                        player.displayClientMessage(Component.literal("§cНет захвата цели: держите цель в круге"), true);
                        return;
                     }
                  }

                  if (spec.guidance == LauncherSpec.Guidance.TOP_ATTACK && mode != 1 && target != null) {
                     double dx = target.getX() - player.getX();
                     double dz = target.getZ() - player.getZ();
                     if (Math.sqrt(dx * dx + dz * dz) < 65.0) {
                        mode = 1;
                        player.displayClientMessage(Component.literal("§eБлиже 65 м: прямая атака"), true);
                     }
                  }

                  int cone = cone(level, player, spec);
                  Vec3 look = player.getViewVector(1.0F);
                  Vec3 right = look.cross(new Vec3(0.0, 1.0, 0.0));
                  right = right.lengthSqr() < 1.0E-6 ? new Vec3(1.0, 0.0, 0.0) : right.normalize();
                  Vec3 muzzle = player.getEyePosition().add(right.scale(0.2)).add(0.0, -0.12, 0.0).add(look.scale(1.0));
                  Vec3 velocity;
                  if (spec.guidance == LauncherSpec.Guidance.NONE) {
                     Vec3 zero = player.getEyePosition().add(look.scale(100.0));
                     velocity = zero.subtract(muzzle).normalize().scale(spec.speed / 20.0);
                  } else {
                     double up = mode == 1 ? 8.0 : 18.0;
                     Vec3 dir = spec.guidance == LauncherSpec.Guidance.TOP_ATTACK
                        ? RocketEntity.rotateToward(look, new Vec3(0.0, 1.0, 0.0), Math.toRadians(up))
                        : look;
                     velocity = dir.scale(1.4);
                  }

                  RocketEntity rocket = RocketEntity.launch(
                     level, player, spec, ammo, muzzle, velocity, target, spec.guidance == LauncherSpec.Guidance.TOP_ATTACK ? mode : 0
                  );
                  level.addFreshEntity(rocket);
                  level.playSound(
                     null,
                     player.getX(),
                     player.getEyeY(),
                     player.getZ(),
                     LauncherRegistry.fireSound(spec),
                     SoundSource.PLAYERS,
                     3.0F,
                     0.95F + level.random.nextFloat() * 0.1F
                  );
                  level.playSound(
                     null,
                     player.getX(),
                     player.getEyeY(),
                     player.getZ(),
                     (SoundEvent)LauncherRegistry.FIRE_FAR.get(),
                     SoundSource.PLAYERS,
                     12.0F,
                     1.0F
                  );
                  backblast(level, player, spec, muzzle, look);
                  if (cone == 1) {
                     player.hurt(level.damageSources().explosion(player, player), 5.0F);
                     player.push(look.x * 0.4, 0.1, look.z * 0.4);
                     player.hurtMarked = true;
                  }

                  if (cone == 1 || cone == 3) {
                     LauncherNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new LauncherNetwork.Blowback(cone == 1 ? 1 : 2));
                  }

                  if (spec.disposable) {
                     if (!player.getAbilities().instabuild) {
                        stack.shrink(1);
                        player.getInventory().setChanged();
                     }
                  } else {
                     LauncherItem.load(stack, null);
                     stack.getOrCreateTag().putLong("Next", level.getGameTime() + 10L);
                  }

                  if (spec.disposable) {
                     player.stopUsingItem();
                  }
               }
            }
         }
      }
   }

   private static void backblast(ServerLevel level, ServerPlayer player, LauncherSpec spec, Vec3 muzzle, Vec3 look) {
      Vec3 breech = player.getEyePosition().add(look.scale(-0.8)).add(0.0, -0.12, 0.0);
      Vec3 back = look.scale(-1.0);
      double reach = spec.backblast();
      boolean soft = spec.kick().soft();
      int i = 0;

      for (int n = soft ? 5 : (int)Math.round(reach * 2.5); i < n; i++) {
         double d = 1.5 + level.random.nextDouble() * Math.max(0.5, reach - 2.0);
         if (!soft || i % 3 != 0) {
            Vec3 p = breech.add(back.scale(d));
            level.sendParticles(
               i % 3 == 0 ? ParticleTypes.FLAME : (i % 3 == 1 ? ParticleTypes.POOF : ParticleTypes.SMOKE),
               p.x,
               p.y,
               p.z,
               1,
               0.1 + d * 0.08,
               0.1 + d * 0.08,
               0.1 + d * 0.08,
               0.02
            );
         }
      }

      Vec3 front = muzzle.add(look.scale(0.8));

      for (ServerPlayer other : level.players()) {
         if (other != player) {
            level.sendParticles(other, ParticleTypes.POOF, false, front.x, front.y, front.z, 2, 0.05, 0.05, 0.05, 0.02);
         }
      }

      AABB area = new AABB(breech, breech.add(back.scale(reach))).inflate(1.5);

      for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, area, ex -> ex != player && ex.isAlive())) {
         Vec3 to = e.getBoundingBox().getCenter().subtract(breech);
         double along = to.dot(back);
         if (!(along < 0.0) && !(along > reach) && !(to.subtract(back.scale(along)).length() > 0.8 + along * 0.3)) {
            float hurt = (float)((soft ? 4 : 12) * (1.0 - along / reach)) + 2.0F;
            e.hurt(level.damageSources().explosion(player, player), hurt);
            e.setSecondsOnFire(2);
            e.push(back.x * 0.6, 0.2, back.z * 0.6);
         }
      }
   }

   public static void reload(ServerPlayer player) {
      ItemStack stack = player.getMainHandItem();
      if (stack.getItem() instanceof LauncherItem item && !item.spec.disposable && !player.isSpectator()) {
         LauncherSpec spec = item.spec;
         ServerLevel level = player.serverLevel();
         if (LauncherItem.loaded(stack) != null && spec.seekerBattery() && LauncherItem.battery(stack) < spec.batteryTicks()) {
            int slot = -1;
            Inventory inv = player.getInventory();

            for (int i = 0; i < inv.getContainerSize() && slot < 0; i++) {
               if (inv.getItem(i).is((Item)LauncherRegistry.SEEKER_BATTERY.get())) {
                  slot = i;
               }
            }

            if (slot < 0 && !player.getAbilities().instabuild) {
               player.displayClientMessage(Component.literal("§cНет запасной батареи ГСН"), true);
            } else {
               if (slot >= 0 && !player.getAbilities().instabuild) {
                  inv.getItem(slot).shrink(1);
                  inv.setChanged();
               }

               stack.getTag().remove("Battery");
               level.playSound(
                  null, player.getX(), player.getEyeY(), player.getZ(), (SoundEvent)LauncherRegistry.RELOAD.get(), SoundSource.PLAYERS, 0.6F, 1.4F
               );
               player.displayClientMessage(Component.literal("§eНовая батарея ГСН: " + spec.batteryTicks() / 20 + " с"), true);
            }
         } else if (LauncherItem.loaded(stack) == null && level.getGameTime() >= next(stack)) {
            LauncherSpec.Ammo found = null;
            if (player.getAbilities().instabuild) {
               found = spec.ammo;
            } else {
               for (LauncherSpec.Ammo a : new LauncherSpec.Ammo[]{spec.ammo, LauncherSpec.Ammo.TBG29V}) {
                  if (spec.takes(a)) {
                     int slot = slotOf(player, a);
                     if (slot >= 0) {
                        player.getInventory().getItem(slot).shrink(1);
                        player.getInventory().setChanged();
                        found = a;
                        break;
                     }
                  }
               }
            }

            if (found == null) {
               player.displayClientMessage(Component.literal("§cНет боеприпаса: нужен " + spec.ammo.name), true);
            } else {
               LauncherItem.load(stack, found);
               stack.getOrCreateTag().putLong("Next", level.getGameTime() + spec.reloadTicks);
               player.stopUsingItem();
               level.playSound(
                  null, player.getX(), player.getEyeY(), player.getZ(), (SoundEvent)LauncherRegistry.RELOAD.get(), SoundSource.PLAYERS, 1.0F, 1.0F
               );
               player.displayClientMessage(Component.literal("§eПерезарядка: " + found.name), true);
            }
         }
      }
   }

   private static int slotOf(ServerPlayer player, LauncherSpec.Ammo a) {
      Inventory inv = player.getInventory();

      for (int i = 0; i < inv.getContainerSize(); i++) {
         ItemStack s = inv.getItem(i);
         if (s.getItem() instanceof LauncherItem.AmmoItem ammo && ammo.ammo == a) {
            return i;
         }
      }

      return -1;
   }
}
