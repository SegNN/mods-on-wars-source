package ivf.forge.aircraft.rotorwash;

import ivf.aircraft.rotorwash.RotorWashField;
import ivf.aircraft.rotorwash.WashDrag;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class RotorWashEntities {
   static final int PER_WASH = 96;
   static final int PER_TICK = 256;
   private static final double[] WIND = new double[3];
   private static final double[] DV = new double[3];
   private static final List<Entity> FOUND = new ArrayList<>(96);
   private static final EntityTypeTest<Entity, Entity> ANY = EntityTypeTest.forClass(Entity.class);
   private static long budgetTick = Long.MIN_VALUE;
   private static int budget;
   private static final float[] BOX_WIDTH = new float[32];
   private static final float[] BOX_HEIGHT = new float[32];
   private static final WashDrag.Body[] BOX_BODY = new WashDrag.Body[32];
   private static int boxes;

   private RotorWashEntities() {
   }

   static boolean pushable(Entity e) {
      if (e.isRemoved() || e.isPassenger() || e.isSpectator()) {
         return false;
      } else {
         return e instanceof Player p
            ? !p.getAbilities().flying && !p.isFallFlying()
            : e instanceof ItemEntity
               || e instanceof ExperienceOrb
               || e instanceof FallingBlockEntity
               || e instanceof AbstractArrow
               || e instanceof Boat
               || e instanceof Mob;
      }
   }

   static WashDrag.Body body(Entity e) {
      if (e instanceof ItemEntity) {
         return WashDrag.ITEM;
      } else if (e instanceof ExperienceOrb) {
         return WashDrag.ORB;
      } else if (e instanceof FallingBlockEntity) {
         return WashDrag.BLOCK;
      } else if (e instanceof AbstractArrow) {
         return e.getDeltaMovement().lengthSqr() < 0.01 ? null : WashDrag.ARROW;
      } else {
         return e instanceof Boat ? WashDrag.boat(e.getPassengers().size()) : living(e.getBbWidth(), e.getBbHeight());
      }
   }

   private static WashDrag.Body living(float width, float height) {
      for (int i = 0; i < boxes; i++) {
         if (BOX_WIDTH[i] == width && BOX_HEIGHT[i] == height) {
            return BOX_BODY[i];
         }
      }

      WashDrag.Body made = WashDrag.living(width, height);
      if (boxes < BOX_BODY.length) {
         BOX_WIDTH[boxes] = width;
         BOX_HEIGHT[boxes] = height;
         BOX_BODY[boxes++] = made;
      }

      return made;
   }

   static void push(ServerLevel level, RotorWashField field, long now) {
      if (now != budgetTick) {
         budgetTick = now;
         budget = 256;
      }

      if (budget > 0) {
         double r = field.reach;
         AABB box = new AABB(field.footX - r, field.groundY - 1.5, field.footZ - r, field.footX + r, field.hubY + 1.0, field.footZ + r);
         FOUND.clear();
         level.getEntities(ANY, box, RotorWashEntities::pushable, FOUND, 96);

         for (int i = 0; i < FOUND.size() && budget > 0; i++) {
            apply(level, field, FOUND.get(i));
            budget--;
         }

         FOUND.clear();
      }
   }

   private static void apply(ServerLevel level, RotorWashField f, Entity e) {
      WashDrag.Body body = body(e);
      if (body != null && (!e.isInWater() || e instanceof Boat)) {
         double x = e.getX();
         double z = e.getZ();
         double height = e.getBbHeight();
         int top = level.getHeight(Types.MOTION_BLOCKING, (int)Math.floor(x), (int)Math.floor(z));
         if (!(top > e.getY() + height + 0.5)) {
            f.sample(x, Math.max(0.0, e.getY() - top) + height * 0.5, z, WIND);
            if (WIND[0] != 0.0 || WIND[1] != 0.0 || WIND[2] != 0.0) {
               double gust = f.gust(x, z);
               WIND[0] = WIND[0] * gust;
               WIND[1] = WIND[1] * gust;
               WIND[2] = WIND[2] * gust;
               if (e instanceof ServerPlayer player && RotorWashNetwork.live(player)) {
                  RotorWashNetwork.wind(player, WIND[0], WIND[1], WIND[2], f.density);
               } else {
                  move(e, body, WIND[0], WIND[1], WIND[2], f.density);
               }
            }
         }
      }
   }

   static void move(Entity e, WashDrag.Body body, double wx, double wy, double wz, double density) {
      Vec3 v = e.getDeltaMovement();
      WashDrag.step(body, wx, wy, wz, v.x * 20.0, v.y * 20.0, v.z * 20.0, density, e.onGround(), DV);
      e.setDeltaMovement(v.x + DV[0] * 0.05, v.y + DV[1] * 0.05, v.z + DV[2] * 0.05);
      e.hasImpulse = true;
   }
}
