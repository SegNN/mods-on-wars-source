package ivf.forge.client;

final class PanelFade {
   static final float IN_SECONDS = 0.2F;
   static final float OUT_SECONDS = 0.4F;
   private float value;
   private long last = System.nanoTime();

   float update(boolean shown) {
      long now = System.nanoTime();
      float dt = Math.max(0.0F, Math.min(0.1F, (float)(now - this.last) / 1.0E9F));
      this.last = now;
      this.value = shown ? Math.min(1.0F, this.value + dt / 0.2F) : Math.max(0.0F, this.value - dt / 0.4F);
      return ease(this.value);
   }

   void reset() {
      this.value = 0.0F;
      this.last = System.nanoTime();
   }

   static float ease(float t) {
      t = Math.max(0.0F, Math.min(1.0F, t));
      return t * t * (3.0F - 2.0F * t);
   }
}
