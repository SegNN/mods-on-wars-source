package ivf.forge.aircraft.helictl;

import ivf.aircraft.ah1z.Ah1zGeometry;
import ivf.aircraft.mi8.Mi8Geometry;
import ivf.forge.aircraft.helictl.RotorStrike.Pose;
import ivf.physics.math.Vec3;
import net.minecraft.world.phys.AABB;

public final class RotorStrikeTest {
   public static void verify() {
      RotorStrike mi = new RotorStrike(1.2, Mi8Geometry.ROTOR_RADIUS);
      RotorStrike ah = new RotorStrike(.9, Ah1zGeometry.ROTOR_RADIUS);
      RotorStrike tail = new RotorStrike(.30, Mi8Geometry.TAIL_ROTOR_RADIUS);
      Pose level = new Pose(new Vec3(0,5,0), Vec3.Y, 0);
      AABB floor = new AABB(6,-1,0,7,0,1);
      assert !mi.intersects(level, floor) : "clear on landing gear";
      assert !mi.intersects(level, new AABB(-.4,4,-.4,.4,6,.4)) : "hub clearance";
      assert !mi.intersects(level, new AABB(10,4,10,11,6,11)) : "empty corners of bounding box";
      AABB wall = new AABB(12,4,0,13,6,1);
      assert mi.intersects(level, wall) && !ah.intersects(level, wall) : "different radii";
      assert ah.intersects(level, new AABB(9,4,0,10,6,1)) : "AH-1Z tip";
      assert !mi.intersects(level, new AABB(7,4,0,8,4.5,1)) : "half slab below";
      assert mi.intersects(new Pose(new Vec3(0,-.15,0), Vec3.Y.multiply(-1),0), floor) : "inverted";
      assert mi.intersects(new Pose(new Vec3(0,6,0),new Vec3(1,1,0).normalized(),0), floor) : "bank";
      assert mi.intersects(new Pose(level.center(),Vec3.Y,.1),new AABB(10,5.9,0,11,6.1,1)) : "coning";
      Pose vertical = new Pose(Vec3.ZERO,Vec3.X,0);
      assert tail.intersects(vertical,new AABB(-.1,1,0,.1,2,1)) : "tail";
      assert !tail.intersects(vertical,new AABB(.25,1,0,1,2,1)) : "tail lateral clearance";
      Pose low = new Pose(new Vec3(0,-2,0),Vec3.Y,0);
      boolean hit = false;
      for (Pose p : mi.sweep(level,low)) hit |= mi.intersects(p,floor);
      assert hit && !mi.intersects(low,floor) : "crossed ground in one tick";
      assert mi.sweep(level,new Pose(new Vec3(0,-40,0),Vec3.Y,0)).length == 1 : "teleport";
      System.out.println("ROTOR CHECK OK");
   }
}
