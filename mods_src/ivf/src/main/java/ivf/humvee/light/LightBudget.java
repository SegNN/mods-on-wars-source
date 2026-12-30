package ivf.humvee.light;

public final class LightBudget {
   public static final int MAX_BEAMS = 8;

   private LightBudget() {
   }

   public static int select(double[] score, boolean[] visible, int count, int max, int[] out, boolean[] taken) {
      if (count <= score.length && count <= visible.length && count <= taken.length) {
         int limit = Math.min(Math.min(max, out.length), count);
         int chosen = 0;

         for (int i = 0; i < count; i++) {
            taken[i] = false;
         }

         while (chosen < limit) {
            int best = -1;

            for (int i = 0; i < count; i++) {
               if (visible[i] && !taken[i] && (best < 0 || score[i] < score[best] || score[i] == score[best] && i < best)) {
                  best = i;
               }
            }

            if (best < 0) {
               break;
            }

            taken[best] = true;
            out[chosen++] = best;
         }

         return chosen;
      } else {
         throw new IllegalArgumentException("Budget arrays");
      }
   }
}
