package ivf.render.particle;

public record ParticleProfile(
   int lifetime, float startSize, float endSize, float startAlpha, float endAlpha, float gravity, float drag, boolean bright, boolean collision, float spin
) {
   public ParticleProfile(
      int lifetime, float startSize, float endSize, float startAlpha, float endAlpha, float gravity, float drag, boolean bright, boolean collision, float spin
   ) {
      for (float value : new float[]{startSize, endSize, startAlpha, endAlpha, gravity, drag, spin}) {
         if (!Float.isFinite(value)) {
            throw new IllegalArgumentException("Non-finite particle profile");
         }
      }

      if (lifetime >= 1
         && lifetime <= 240
         && !(startSize < 0.0F)
         && !(endSize < 0.0F)
         && !(startSize > 16.0F)
         && !(endSize > 16.0F)
         && !(startAlpha < 0.0F)
         && !(startAlpha > 1.0F)
         && !(endAlpha < 0.0F)
         && !(endAlpha > 1.0F)
         && !(drag < 0.0F)
         && !(drag > 1.0F)) {
         this.lifetime = lifetime;
         this.startSize = startSize;
         this.endSize = endSize;
         this.startAlpha = startAlpha;
         this.endAlpha = endAlpha;
         this.gravity = gravity;
         this.drag = drag;
         this.bright = bright;
         this.collision = collision;
         this.spin = spin;
      } else {
         throw new IllegalArgumentException("Particle profile outside client limits");
      }
   }

   public float size(double age) {
      return this.interpolate(this.startSize, this.endSize, age);
   }

   public float alpha(double age) {
      return this.interpolate(this.startAlpha, this.endAlpha, age);
   }

   private float interpolate(float start, float end, double age) {
      if (!Double.isFinite(age)) {
         throw new IllegalArgumentException("Particle age");
      } else {
         return (float)(start + (end - start) * Math.max(0.0, Math.min(1.0, age / this.lifetime)));
      }
   }
}
