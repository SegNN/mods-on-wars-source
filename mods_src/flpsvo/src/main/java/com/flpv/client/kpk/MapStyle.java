package com.flpv.client.kpk;

final class MapStyle {
   static final int WHITE = -1;
   static final int TEXT = -1055018;
   static final int MUTED = -6056318;
   static final int FAINT = -8227222;
   static final int INK = -15068147;
   static final int GOOD = -7552913;
   static final int BAD = -2070182;
   static final int GOLD = -998837;
   static final int SAND = -2307672;
   static final int SAND_HI = -990520;
   static final int SAND_LOW = -4217476;
   static final int CARD = -15265008;
   static final int LINE = -12963544;
   static final int KEY = -14870251;
   static final int KEY_HI = -13686752;
   static final int PICK = -14015977;
   static final int HOLLOW = -15791094;
   static final int TRACK = -14015716;
   static final int BLUE = -11233568;
   static final int RED = -1947074;
   static final int NEUTRAL = -4274998;
   static final int BLUE_BAR = -11563048;
   static final int RED_BAR = -2602948;

   private MapStyle() {
   }

   record Style(int edge, int fill, int highlight, int shade) {
   }
}
