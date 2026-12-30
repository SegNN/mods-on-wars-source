package com.flpv.heads;

public final class HeadConfig {
   public int version = 1;
   public boolean enabled = false;
   public int longPollWaitSeconds = 25;
   public int batchSize = 32;
   public int fallbackPollSeconds = 2;
   public int logEverySeconds = 300;
   public int keepAfterLogoutMinutes = 5;

   public HeadConfig normalized() {
      this.longPollWaitSeconds = Math.max(0, Math.min(25, this.longPollWaitSeconds));
      this.batchSize = Math.max(1, Math.min(32, this.batchSize));
      this.fallbackPollSeconds = Math.max(1, Math.min(30, this.fallbackPollSeconds));
      this.logEverySeconds = Math.max(10, Math.min(3600, this.logEverySeconds));
      this.keepAfterLogoutMinutes = Math.max(1, Math.min(120, this.keepAfterLogoutMinutes));
      return this;
   }
}
