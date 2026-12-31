package com.fullfud.fullfud.common.entity;

public final class FlightPoseCheck {
   public static void verify() {
      int count = 0;
      for (boolean geran : new boolean[]{true, false}) {
         for (int distance : new int[]{400, 700, 960, 1200, 3500}) {
            double top = geran ? 3.125 : 2.95;
            RailLaunch rail = new RailLaunch(180, -12.5F, geran ? 8.23 : 7.89, geran ? 0.11 : 0.14, top, 70);
            double y = 0, remaining = distance, highest = 0, speed = 0;
            float pitch = -12.5F, rate = 0;
            boolean downhill = false;
            for (int i = 1; i <= 2000 && remaining > 0; i++) {
               float old = pitch;
               if (i <= 70) {
                  var velocity = rail.step(i);
                  pitch = rail.bodyPitch();
                  speed = velocity.length();
                  y += velocity.y;
                  remaining -= velocity.horizontalDistance();
               } else {
                  boolean fade = remaining <= FlightPose.FADE_BLOCKS;
                  float wanted = FlightPose.pitch(Math.min(100.0, distance * 0.06) - y, y, remaining, fade);
                  rate = FlightPose.rate(rate, wanted - pitch, 0.34F);
                  pitch += rate;
                  speed += Math.max(-0.04, Math.min(0.04, (geran ? 3.6458333333333335 : top) - speed));
                  remaining -= speed * Math.cos(Math.toRadians(pitch));
                  y -= speed * Math.sin(Math.toRadians(pitch));
               }
               if (!Double.isFinite(y) || Math.abs(pitch-old) > 0.341 || Math.abs(pitch) > 17.1 || (downhill && pitch < -0.5))
                  throw new AssertionError("pitch " + pitch + " tick " + i + " route " + distance);
               downhill |= pitch > 0.5;
               highest = Math.max(highest, y);
            }
            if (!downhill || remaining > 0 || highest > 105 || (distance == 400 && highest > 35))
               throw new AssertionError("route " + distance + " height " + highest);
            System.out.printf("Rail %s %d maxY %.1f endY %.1f%n", geran ? "Geran" : "FP5", distance, highest, y);
            count++;
         }
      }
      System.out.println("RAIL CHECK OK " + count);
   }
}
