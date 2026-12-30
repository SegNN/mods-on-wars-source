package com.fullfud.fullfud.common.entity;

public record CameraDroneControl(float forward, float right, float throttle, float yaw, float gimbal, float zoom, int zoomStep, int commands) {
   public static final int TAKEOFF_LAND = 1;
   public static final int RETURN_HOME = 2;
   public static final int MODE = 4;
   public static final int VIEW = 8;
   public static final int PALETTE = 16;
   public static final int GAIN = 32;
   public static final int GIMBAL_RECENTER = 64;
   public static final int GIMBAL_DOWN = 128;
   public static final int PIN = 256;
   public static final int RELEASE = 512;
   private static final int SELECT_VIEW = 10;
   public static final CameraDroneControl NEUTRAL = new CameraDroneControl(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0, 0);

   public CameraDroneControl(float forward, float right, float throttle, float yaw, float gimbal, float zoom, int zoomStep, int commands) {
      forward = clamp(forward);
      right = clamp(right);
      throttle = clamp(throttle);
      yaw = clamp(yaw);
      gimbal = clamp(gimbal);
      zoom = clamp(zoom);
      zoomStep = Integer.signum(zoomStep);
      this.forward = forward;
      this.right = right;
      this.throttle = throttle;
      this.yaw = yaw;
      this.gimbal = gimbal;
      this.zoom = zoom;
      this.zoomStep = zoomStep;
      this.commands = commands;
   }

   public static int selectView(int view) {
      return 1 << 10 + Math.max(0, Math.min(2, view));
   }

   public int selectedView() {
      for (int view = 0; view < 3; view++) {
         if (this.has(selectView(view))) {
            return view;
         }
      }

      return -1;
   }

   public boolean has(int command) {
      return (this.commands & command) != 0;
   }

   public CameraDroneControl withCommands(int commands) {
      return new CameraDroneControl(this.forward, this.right, this.throttle, this.yaw, this.gimbal, this.zoom, this.zoomStep, commands);
   }

   public CameraDroneControl withoutOneShots() {
      return new CameraDroneControl(this.forward, this.right, this.throttle, this.yaw, this.gimbal, this.zoom, 0, 0);
   }

   private static float clamp(float value) {
      return Float.isFinite(value) ? Math.max(-1.0F, Math.min(1.0F, value)) : 0.0F;
   }
}
