package com.flpv.data;

public final class ReportData {
   private ReportData() {
   }

   public record Msg(String sender, String text, boolean fromAdmin, long at) {
      public Msg(String var1, String var2, boolean var3) {
         this(var1, var2, var3, 0L);
      }
   }

   public record Ticket(int id, String sender, String violator, int status, String adminName, String message, String date) {
   }
}
