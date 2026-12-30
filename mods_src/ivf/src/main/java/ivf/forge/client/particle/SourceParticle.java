package ivf.forge.client.particle;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.VertexConsumer;
import ivf.forge.client.ForgeModelResources;
import ivf.forge.client.IrisCompat;
import ivf.forge.client.PerformanceMetrics;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.render.model.ObjModel;
import ivf.render.particle.SourceParticleMath;
import java.io.IOException;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.client.model.data.ModelData;
import org.joml.Vector3f;

class SourceParticle extends TextureSheetParticle {
   private final SourceParticleSettings settings;
   private final VehicleParticleClient.Context context;
   private final Vec3 initial;
   private final String type;
   private final String rendering;
   private final double entityScale;
   private final List<String> textures;
   private final int[] textureDelays;
   private final int[] colorDelays;
   private final int[] colors;
   private final boolean constantColor;
   private final float constantRed;
   private final float constantGreen;
   private final float constantBlue;
   private final SourceParticleRotation spriteRotation = new SourceParticleRotation();
   private final ObjModel model;
   private final SourceParticleGeometry geometry;
   private Quat orientation;
   private Quat previousOrientation;
   private int textureIndex;
   private int textureDelayIndex;
   private int colorIndex;
   private int colorDelayIndex;
   private float nextTexture;
   private float nextColor;
   private float currentColor;
   private boolean frozen;
   private int waiting;
   private final SpriteSet sprites;
   private final boolean big;
   static final Set<SourceParticle> OBSERVED = Boolean.getBoolean("ivf.impactEffectsSmoke") ? Collections.newSetFromMap(new WeakHashMap<>()) : null;
   final Vec3 spawned;
   private Vec3 carry;
   private double carriedFrom;
   private double settling;
   private boolean rides;
   boolean windable;
   private float windX;
   private float windY;
   private float windZ;
   private static final double[] WIND = new double[3];
   double drift;
   static double STEADY_X;
   static double STEADY_Z;
   private static long packTick = -1L;
   private static boolean packNow;
   static final double NEAR_FULL = 0.5;
   static final double NEAR_GONE = 0.15;
   private int crumbU = -1;
   private int crumbV;
   private static final double WIDE = 3.0;
   private static final float UNSEEN = 0.008F;

   void carry(Vec3 velocity, double from) {
      double speed = velocity.length();
      if (speed > 0.02) {
         this.carry = velocity;
         this.carriedFrom = from;
         this.rides = this.lifetime <= 8;
         this.settling = Math.min(3.0, 2.0 / speed);
      }
   }

   private double carried(float partial) {
      double t = Math.max(0.0, Math.min((double)(this.lifetime + 4), VehicleParticleClient.clock(partial) - this.carriedFrom));
      return this.rides ? t : this.settling * (1.0 - Math.exp(-t / this.settling));
   }

   SourceParticle(
      ClientLevel level, JsonObject d, VehicleParticleClient.Context context, Vec3 position, Quat spawning, Quat renderOrientation, int life, SpriteSet sprites
   ) {
      super(level, position.x(), position.y(), position.z());
      this.settings = SourceParticleSettings.get(d);
      this.context = context;
      this.sprites = sprites;
      this.entityScale = context.scale();
      this.spawned = position;
      if (OBSERVED != null) {
         OBSERVED.add(this);
      }

      this.type = this.settings.type;
      this.rendering = this.settings.rendering;
      this.textures = this.settings.textures;
      this.lifetime = life;
      double hitbox = this.settings.hitbox;
      this.setSize((float)hitbox, (float)hitbox);
      this.setBoundingBox(
         new AABB(
            this.x - hitbox / 2.0,
            this.y - hitbox / 2.0,
            this.z - hitbox / 2.0,
            this.x + hitbox / 2.0,
            this.y + hitbox / 2.0,
            this.z + hitbox / 2.0
         )
      );
      this.big = this.settings.big && this.settings.size * this.entityScale > 2.0;
      this.hasPhysics = this.settings.collision && !this.big;
      Vec3 noise = new Vec3(this.random.nextDouble() * 2.0 - 1.0, this.random.nextDouble() * 2.0 - 1.0, this.random.nextDouble() * 2.0 - 1.0);
      Vec3 motion = spawning.rotate(SourceParticleMath.initial(this.settings.initial, this.settings.spread, noise));
      if (this.settings.scaleVelocity) {
         motion = motion.multiply(Math.sqrt(Math.max(0.05, this.entityScale)));
      }

      if (this.settings.scaleMotion) {
         motion = motion.multiply(this.entityScale);
      }

      this.waiting = this.settings.delay;
      this.drift = this.settings.wind;
      Vec3 inherited = this.settings.inherited;
      if (inherited != null && context.velocity().lengthSquared() > 1.0E-16) {
         Quat facing = SourceParticleDefinitions.facing(context.velocity());
         Vec3 local = facing.conjugate().rotate(context.velocity());
         motion = motion.add(facing.rotate(new Vec3(local.x() * inherited.x(), local.y() * inherited.y(), local.z() * inherited.z())));
      }

      if (inherited == null && context.variables().applyAsDouble("part_removed_vehicle") == 1.0) {
         motion = motion.add(context.velocity());
      }

      this.initial = motion;
      this.setParticleSpeed(motion.x(), motion.y(), motion.z());
      Vec3 rotation = this.settings.rotation;
      Vec3 randomness = this.settings.rotationRandom;
      Vec3 randomRotation = new Vec3(
         (this.random.nextDouble() * 2.0 - 1.0) * randomness.x(),
         (this.random.nextDouble() * 2.0 - 1.0) * randomness.y(),
         (this.random.nextDouble() * 2.0 - 1.0) * randomness.z()
      );
      this.orientation = renderOrientation.multiply(SourceParticleDefinitions.angles(rotation)).multiply(SourceParticleDefinitions.angles(randomRotation));
      this.previousOrientation = this.orientation;
      this.textureDelays = this.settings.textureDelays;
      this.colorDelays = this.settings.colorDelays;
      if (!this.textures.isEmpty()) {
         if (this.settings.randomTexture) {
            this.textureIndex = this.random.nextInt(this.textures.size());
         }

         this.nextTexture = this.type.equals("smoke")
            ? (int)(this.lifetime / 12.0F)
            : (this.textureDelays.length > 0 ? this.textureDelays[0] : this.lifetime);
         this.updateSprite();
      } else if (this.type.equals("break")) {
         this.setSprite(Minecraft.getInstance().getBlockRenderer().getBlockModelShaper().getBlockModel(context.state()).getParticleIcon(ModelData.EMPTY));
         if (this.settings.crumb) {
            this.crumbU = this.random.nextInt(4) * 4;
            this.crumbV = this.random.nextInt(4) * 4;
         }
      }

      if (this.settings.blockColor) {
         int c = Minecraft.getInstance().getBlockColors().getColor(context.state(), level, context.block(), 0);
         this.colors = new int[]{c == -1 ? 16777215 : c};
      } else {
         this.colors = this.settings.colors;
      }

      this.constantColor = Arrays.stream(this.colors).allMatch(c -> c == this.colors[0]);
      this.constantRed = channel(this.colors[0], this.colors[0], 16, 0.0F);
      this.constantGreen = channel(this.colors[0], this.colors[0], 8, 0.0F);
      this.constantBlue = channel(this.colors[0], this.colors[0], 0, 0.0F);
      if (this.settings.randomColor) {
         this.colorIndex = this.random.nextInt(this.colors.length);
      }

      this.nextColor = this.colorDelays.length > 0 ? this.colorDelays[0] : this.lifetime;
      ObjModel loaded = null;
      if (d.has("model")) {
         try {
            loaded = ForgeModelResources.get().model(d.get("model").getAsString());
         } catch (IOException var19) {
            throw new IllegalStateException("Missing imported source particle model", var19);
         }
      }

      this.model = loaded;
      this.geometry = loaded == null ? null : SourceParticleGeometry.get(loaded);
   }

   static boolean pack(ClientLevel level) {
      long tick = level.getGameTime();
      if (tick != packTick) {
         packTick = tick;
         packNow = IrisCompat.shaderPackInUse();
      }

      return packNow;
   }

   static int life(JsonObject d, double random, double durationRandom) {
      SourceParticleSettings settings = SourceParticleSettings.get(d);
      int explicit = settings.duration;
      if (explicit != 0) {
         return Math.max(1, explicit + (int)(settings.durationRandom * (durationRandom * 2.0 - 1.0)));
      } else {
         String var7 = settings.type;

         return switch (var7) {
            case "flame" -> 33;
            case "smoke", "bubble" -> (int)(8.0 / (random * 0.8 + 0.2)) + 4;
            case "break" -> (int)(4.0 / (random * 0.9 + 0.1));
            default -> (int)(8.0 / (random * 0.8 + 0.2));
         };
      }
   }

   protected float getU0() {
      return this.crumbU < 0 ? super.getU0() : this.sprite.getU(this.crumbU);
   }

   protected float getU1() {
      return this.crumbU < 0 ? super.getU1() : this.sprite.getU(this.crumbU + 4);
   }

   protected float getV0() {
      return this.crumbU < 0 ? super.getV0() : this.sprite.getV(this.crumbV);
   }

   protected float getV1() {
      return this.crumbU < 0 ? super.getV1() : this.sprite.getV(this.crumbV + 4);
   }

   private void updateSprite() {
      if (this.sprites != null && !this.textures.isEmpty()) {
         int index = SourceParticleDefinitions.spriteIndex.getOrDefault(this.textures.get(this.textureIndex), 0);
         this.setSprite(this.sprites.get(index, Math.max(1, SourceParticleDefinitions.sprites.size() - 1)));
      }
   }

   public void tick() {
      this.xo = this.x;
      this.yo = this.y;
      this.zo = this.z;
      this.previousOrientation = this.orientation;
      if (this.waiting > 0) {
         this.waiting--;
      } else if (++this.age >= this.lifetime) {
         this.remove();
      } else {
         if (!this.frozen) {
            Vec3 motion = new Vec3(this.xd, this.yd, this.zd);
            Vec3 relative = this.settings.relative;
            if (relative != null) {
               relative = SourceParticleDefinitions.facing(motion).rotate(relative);
            }

            motion = SourceParticleMath.movement(
               motion, this.initial, this.settings.movementDuration, this.age, this.settings.movement, relative, this.settings.terminal, this.type
            );
            this.setParticleSpeed(motion.x(), motion.y(), motion.z());
            this.move(this.xd, this.yd, this.zd);
            if (this.onGround && !this.frozen) {
               Vec3 rest = SourceParticleMath.groundFriction(new Vec3(this.xd, this.yd, this.zd), this.settings.movement);
               this.xd = rest.x();
               this.zd = rest.z();
            }

            if (this.type.equals("bubble") && this.level.getFluidState(BlockPos.containing(this.x, this.y, this.z)).isEmpty()) {
               this.remove();
               return;
            }

            if (this.windable) {
               VehicleParticleClient.Wind field = VehicleParticleClient.wind;
               boolean blown = field != null && field.sample(this.x, this.y, this.z, WIND);
               double k = blown ? 0.3 : 0.12;
               this.windX = (float)(this.windX + ((blown ? WIND[0] * 0.05 : 0.0) - this.windX) * k);
               this.windY = (float)(this.windY + ((blown ? WIND[1] * 0.05 : 0.0) - this.windY) * k);
               this.windZ = (float)(this.windZ + ((blown ? WIND[2] * 0.05 : 0.0) - this.windZ) * k);
               if (this.windX * this.windX + this.windY * this.windY + this.windZ * this.windZ > 1.0E-8) {
                  this.move(this.windX, this.windY, this.windZ);
               }
            }

            if (this.drift > 0.0 && (STEADY_X != 0.0 || STEADY_Z != 0.0)) {
               double carried = this.drift * Math.min(1.0, this.age / 40.0);
               this.move(STEADY_X * carried, 0.0, STEADY_Z * carried);
            }

            if (this.settings.spinRotation != null) {
               this.orientation = this.orientation.multiply(this.settings.spinRotation);
            }
         }

         if (!this.textures.isEmpty() && this.age >= this.nextTexture) {
            this.textureIndex = (this.textureIndex + 1) % this.textures.size();
            this.updateSprite();
            if (this.textureDelays.length > 0) {
               this.textureDelayIndex = (this.textureDelayIndex + 1) % this.textureDelays.length;
               this.nextTexture = this.nextTexture + this.textureDelays[this.textureDelayIndex];
            } else {
               this.nextTexture = this.nextTexture + this.lifetime / 12.0F;
            }
         }

         if (this.colorDelays.length > 0 && this.age == (int)this.nextColor) {
            this.colorIndex = (this.colorIndex + 1) % this.colors.length;
            this.colorDelayIndex = (this.colorDelayIndex + 1) % this.colorDelays.length;
            this.currentColor = this.nextColor;
            this.nextColor = this.nextColor + this.colorDelays[this.colorDelayIndex];
         }

         for (SourceParticleSettings.Child child : this.settings.children) {
            if (SourceParticleMath.subparticle(child.time(), this.age, child.everyTick())) {
               VehicleParticleClient.emitChild(
                  child.definition(),
                  this.context
                     .at(new Vec3(this.x, this.y, this.z), this.orientation, new Vec3(this.xd, this.yd, this.zd)),
                  "subparticle"
               );
            }
         }
      }
   }

   void advance(int ticks) {
      for (int i = 0; i < ticks && this.isAlive(); i++) {
         this.tick();
      }

      this.xo = this.x;
      this.yo = this.y;
      this.zo = this.z;
      this.previousOrientation = this.orientation;
   }

   boolean burning() {
      return this.settings.bright && this.lifetime >= 300 && !this.textures.isEmpty() && this.textures.get(0).contains("/fire");
   }

   double horizontalSpeed() {
      return Math.hypot(this.xd, this.zd) * 20.0;
   }

   boolean grounded() {
      return this.onGround;
   }

   Vec3 position() {
      return new Vec3(this.x, this.y, this.z);
   }

   public boolean shouldCull() {
      return this.carry == null && (this.model != null || this.settings.size * this.entityScale < 3.0);
   }

   public void move(double dx, double dy, double dz) {
      net.minecraft.world.phys.Vec3 requested = new net.minecraft.world.phys.Vec3(dx, dy, dz);
      net.minecraft.world.phys.Vec3 moved = requested;
      if (this.hasPhysics && requested.lengthSqr() > 0.0) {
         moved = ParticleCollisionSpace.collide(this.level, requested, this.getBoundingBox());
      }

      AABB box = this.getBoundingBox().move(moved);
      this.setBoundingBox(box);
      this.x = (box.minX + box.maxX) / 2.0;
      this.y = (box.minY + box.maxY) / 2.0;
      this.z = (box.minZ + box.maxZ) / 2.0;
      boolean collision = Math.abs(dx - moved.x) > 1.0E-9 || Math.abs(dy - moved.y) > 1.0E-9 || Math.abs(dz - moved.z) > 1.0E-9;
      this.onGround = dy != moved.y && dy < 0.0;
      if (dx != moved.x) {
         this.xd = 0.0;
      }

      if (dy != moved.y) {
         this.yd = 0.0;
      }

      if (dz != moved.z) {
         this.zd = 0.0;
      }

      if (collision && this.settings.stops) {
         this.frozen = true;
         this.xd = this.yd = this.zd = 0.0;
      }
   }

   protected int getLightColor(float partial) {
      return !this.settings.bright || this.settings.packLit && pack(this.level)
         ? SourceParticleLighting.sample(
            this.level, BlockPos.asLong(Mth.floor(this.x), Mth.floor(this.y), Mth.floor(this.z))
         )
         : 15728880;
   }

   public ParticleRenderType getRenderType() {
      if (this.model != null) {
         return SourceParticleOrder.legacy ? ParticleRenderType.CUSTOM : SourceParticleRenderTypes.TRANSLUCENT;
      } else if (this.type.equals("break")) {
         return ParticleRenderType.TERRAIN_SHEET;
      } else {
         return this.settings.surface && !SourceParticleOrder.legacy ? SourceParticleRenderTypes.SURFACE : SourceParticleRenderTypes.TRANSLUCENT;
      }
   }

   boolean modelParticle() {
      return this.model != null;
   }

   boolean opaqueModel(float partial) {
      return this.model != null
         && !this.settings.blended
         && this.opacity(partial) == 1.0F
         && ParticleTextureOpacity.binary(this.settings.modelTextures[this.textureIndex]);
   }

   private float opacity(float partial) {
      float a = (float)SourceParticleMath.alpha(
         this.settings.alpha, this.settings.toAlpha, this.lifetime, this.age, partial, this.settings.alphaIn, this.settings.alphaOut
      );
      if (this.settings.daytime != 0.0) {
         a = (float)(
            a
               * (
                  1.0
                     - this.settings.daytime
                        * this.level.getBrightness(LightLayer.SKY, BlockPos.containing(this.x, this.y, this.z))
                        / 15.0
               )
         );
      }

      return a;
   }

   void sortPoint(Vector3f point, Camera camera, float partial) {
      net.minecraft.world.phys.Vec3 p = camera.getPosition();
      point.set(
         (float)(Mth.lerp(partial, this.xo, this.x) - p.x),
         (float)(Mth.lerp(partial, this.yo, this.y) - p.y),
         (float)(Mth.lerp(partial, this.zo, this.z) - p.z)
      );
      if (this.carry != null) {
         double k = this.carried(partial);
         point.add((float)(this.carry.x() * k), (float)(this.carry.y() * k), (float)(this.carry.z() * k));
      }
   }

   public void render(VertexConsumer output, Camera camera, float partial) {
      if (this.waiting <= 0) {
         long measured = PerformanceMetrics.start();

         try {
            VehicleParticleClient.rendered(this.model != null, this.sprite);
            double scale = SourceParticleMath.scale(
                  this.settings.scale,
                  this.settings.toScale,
                  this.lifetime,
                  this.age,
                  partial,
                  this.settings.scaleIn,
                  this.settings.scaleOut,
                  this.type.equals("flame")
               )
               * this.entityScale;
            float alpha = this.opacity(partial);
            if (alpha < 0.008F) {
               return;
            }

            double px = Mth.lerp(partial, this.xo, this.x);
            double py = Mth.lerp(partial, this.yo, this.y) + (this.settings.stand ? scale * 0.5 : 0.0);
            double pz = Mth.lerp(partial, this.zo, this.z);
            if (this.carry != null) {
               double k = this.carried(partial);
               px += this.carry.x() * k;
               py += this.carry.y() * k;
               pz += this.carry.z() * k;
            }

            net.minecraft.world.phys.Vec3 cam = camera.getPosition();
            if (this.model == null && scale > 3.0) {
               Vector3f look = camera.getLookVector();
               if ((px - cam.x) * look.x() + (py - cam.y) * look.y() + (pz - cam.z) * look.z() < -scale) {
                  return;
               }
            }

            if (this.big && this.model == null && pack(this.level)) {
               double near = Math.sqrt(
                     (cam.x - px) * (cam.x - px) + (cam.y - py) * (cam.y - py) + (cam.z - pz) * (cam.z - pz)
                  )
                  / Math.max(scale, 0.001);
               if (near < 0.5) {
                  alpha *= (float)Mth.clamp((near - 0.15) / 0.35, 0.0, 1.0);
                  if (alpha < 0.01F) {
                     return;
                  }
               }
            }

            float t = this.constantColor
               ? 0.0F
               : Mth.clamp((this.age + partial - this.currentColor) / Math.max(1.0F, this.nextColor - this.currentColor), 0.0F, 1.0F);
            int from = this.colors[this.colorIndex];
            int to = this.colors[(this.colorIndex + 1) % this.colors.length];
            float r = this.constantColor ? this.constantRed : channel(from, to, 16, t);
            float g = this.constantColor ? this.constantGreen : channel(from, to, 8, t);
            float b = this.constantColor ? this.constantBlue : channel(from, to, 0, t);
            if (this.model != null || this.sprite == null || !SourceParticleVertices.enabled || !(output instanceof BufferBuilder)) {
               Quat q;
               if (this.rendering.equals("player")) {
                  q = SourceParticleDefinitions.facing(cam.x - px, cam.y - py, cam.z - pz);
               } else if (this.rendering.equals("yaxis")) {
                  q = SourceParticleDefinitions.facing(cam.x - px, 0.0, cam.z - pz);
               } else if (this.rendering.equals("motion")) {
                  q = SourceParticleDefinitions.facing(this.xd, this.yd, this.zd);
               } else {
                  q = this.previousOrientation.slerp(this.orientation, partial);
               }

               if (!this.rendering.equals("fixed") && !this.frozen && this.settings.spinRotation != null) {
                  q = q.multiply(this.settings.spinRotation);
               }

               Vec3 center = new Vec3(px - cam.x, py - cam.y, pz - cam.z);
               int light = this.getLightColor(partial);
               this.observeReference(scale, alpha, r, g, b, light);
               if (this.model == null) {
                  if (this.sprite == null) {
                     return;
                  }

                  int marked = this.spriteLight(light);
                  if (!SourceParticleVertices.sprite(
                     output, center, q, scale, this.getU0(), this.getU1(), this.getV0(), this.getV1(), r, g, b, alpha, marked
                  )) {
                     for (int i = 3; i >= 0; i--) {
                        double vx = (i >= 2 ? 0.5 : -0.5) * scale;
                        double vy = (i != 0 && i != 3 ? 0.5 : -0.5) * scale;
                        position(output, center, q, vx, vy, 0.0)
                           .uv(i >= 2 ? this.getU0() : this.getU1(), i != 0 && i != 3 ? this.getV0() : this.getV1())
                           .color(r, g, b, alpha)
                           .uv2(marked)
                           .endVertex();
                     }

                     return;
                  }

                  return;
               }

               if (SourceParticleModelBatch.active()) {
                  SourceParticleModelBatch.append(
                     this.settings.modelTextures[this.textureIndex],
                     this.geometry,
                     center,
                     q,
                     scale,
                     r,
                     g,
                     b,
                     alpha,
                     light,
                     !SourceParticleOrder.legacy && this.opaqueModel(partial)
                  );
                  return;
               }

               BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
               RenderType pass = SourceParticleRenderTypes.model(
                  this.settings.modelTextures[this.textureIndex], !SourceParticleOrder.legacy && this.opaqueModel(partial)
               );
               VertexConsumer target = buffers.getBuffer(pass);
               boolean pack = pack(this.level);
               double[] data = this.geometry.values;

               for (int i = 0; i < this.geometry.vertices; i += 3) {
                  for (int j = 0; j < 4; j++) {
                     int at = (i + Math.min(j, 2)) * 8;
                     if (pack) {
                        position(target, center, q, data[at] * scale, data[at + 1] * scale, data[at + 2] * scale)
                           .uv((float)data[at + 6], (float)data[at + 7])
                           .color(r, g, b, alpha)
                           .uv2(light)
                           .endVertex();
                     } else {
                        VertexConsumer vertex = position(target, center, q, data[at] * scale, data[at + 1] * scale, data[at + 2] * scale)
                           .color(r, g, b, alpha)
                           .uv((float)data[at + 6], (float)data[at + 7])
                           .overlayCoords(OverlayTexture.NO_OVERLAY)
                           .uv2(light);
                        double nx = data[at + 3];
                        double ny = data[at + 4];
                        double nz = data[at + 5];
                        double tx = (q.y() * nz - q.z() * ny) * 2.0;
                        double ty = (q.z() * nx - q.x() * nz) * 2.0;
                        double tz = (q.x() * ny - q.y() * nx) * 2.0;
                        vertex.normal(
                              (float)(nx + tx * q.w() + (q.y() * tz - q.z() * ty)),
                              (float)(ny + ty * q.w() + (q.z() * tx - q.x() * tz)),
                              (float)(nz + tz * q.w() + (q.x() * ty - q.y() * tx))
                           )
                           .endVertex();
                     }
                  }
               }

               buffers.endBatch(pass);
               SourceParticleModelBatch.referenceDraw();
               return;
            }

            if (this.rendering.equals("player")) {
               this.spriteRotation.facing(cam.x - px, cam.y - py, cam.z - pz);
            } else if (this.rendering.equals("yaxis")) {
               this.spriteRotation.facing(cam.x - px, 0.0, cam.z - pz);
            } else if (this.rendering.equals("motion")) {
               this.spriteRotation.facing(this.xd, this.yd, this.zd);
            } else {
               this.spriteRotation.slerp(this.previousOrientation, this.orientation, partial);
            }

            if (!this.rendering.equals("fixed") && !this.frozen && this.settings.spinRotation != null) {
               this.spriteRotation.multiply(this.settings.spinRotation);
            }

            int lightx = this.getLightColor(partial);
            this.observeReference(scale, alpha, r, g, b, lightx);
            SourceParticleVertices.sprite(
               output,
               new Vec3(px - cam.x, py - cam.y, pz - cam.z),
               this.spriteRotation.x,
               this.spriteRotation.y,
               this.spriteRotation.z,
               this.spriteRotation.w,
               scale,
               this.getU0(),
               this.getU1(),
               this.getV0(),
               this.getV1(),
               r,
               g,
               b,
               alpha,
               this.spriteLight(lightx)
            );
         } finally {
            PerformanceMetrics.particle(measured, this.model != null);
         }
      }
   }

   private int spriteLight(int light) {
      return this.settings.blended && !this.type.equals("break") ? light | 256 : light;
   }

   private static float channel(int from, int to, int shift, float t) {
      int a = from >> shift & 0xFF;
      int b = to >> shift & 0xFF;
      return (a + (b - a) * t) / 255.0F;
   }

   private static VertexConsumer position(VertexConsumer output, Vec3 center, Quat q, double vx, double vy, double vz) {
      double tx = (q.y() * vz - q.z() * vy) * 2.0;
      double ty = (q.z() * vx - q.x() * vz) * 2.0;
      double tz = (q.x() * vy - q.y() * vx) * 2.0;
      return output.vertex(
         center.x() + (vx + tx * q.w() + (q.y() * tz - q.z() * ty)),
         center.y() + (vy + ty * q.w() + (q.z() * tx - q.x() * tz)),
         center.z() + (vz + tz * q.w() + (q.x() * ty - q.y() * tx))
      );
   }

   protected void observeReference(double scale, float alpha, float red, float green, float blue, int light) {
   }
}
