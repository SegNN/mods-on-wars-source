package com.fullfud.fullfud.client.screen;

public final class ControllerInstruction {
   private static final long LETTER_NANOS = 22000000L;
   private String text = "";
   private long started;

   public String visible(String instruction, long now) {
      if (!this.text.equals(instruction)) {
         this.text = instruction;
         this.started = now;
      }

      int length = this.text.codePointCount(0, this.text.length());
      long elapsed = Math.max(0L, now - this.started);
      int count = (int)Math.min((long)length, elapsed / 22000000L);
      return this.text.substring(0, this.text.offsetByCodePoints(0, count));
   }
}
