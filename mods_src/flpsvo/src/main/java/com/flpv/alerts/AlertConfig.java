package com.flpv.alerts;

public final class AlertConfig {
   public int version = 1;
   public boolean enabled = false;
   public int longPollWaitSeconds = 25;
   public int maxShowPerSecond = 5;
   public int freshMinutes = 30;
   public int logEverySeconds = 300;

   public AlertConfig normalized() {
      if (this.version < 1) {
         this.version = 1;
      }

      this.longPollWaitSeconds = Math.max(0, Math.min(25, this.longPollWaitSeconds));
      this.maxShowPerSecond = Math.max(1, Math.min(50, this.maxShowPerSecond));
      this.freshMinutes = Math.max(1, Math.min(1440, this.freshMinutes));
      this.logEverySeconds = Math.max(10, Math.min(3600, this.logEverySeconds));
      return this;
   }
}
