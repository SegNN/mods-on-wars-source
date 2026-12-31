package com.fullfud.fullfud.client.particle;

import com.fullfud.fullfud.client.FpvClientHandler;
import com.fullfud.fullfud.client.ShahedClientHandler;
import com.fullfud.fullfud.client.ThermalSignatures;
import com.fullfud.fullfud.client.render.DistantModelRendering;
import com.fullfud.fullfud.client.screen.ShahedMonitorScreen;
import com.fullfud.fullfud.client.sound.BlastAcoustics;
import com.fullfud.fullfud.client.vfx.AtmosphericSkyGlow;
import com.fullfud.fullfud.client.vfx.BlastFlashProfile;
import com.fullfud.fullfud.client.vfx.BlastFlashRenderer;
import com.fullfud.fullfud.client.vfx.BlastWaveRenderer;
import com.fullfud.fullfud.client.vfx.LongRangeVisibility;
import com.fullfud.fullfud.client.vfx.SoftParticleDepth;
import com.fullfud.fullfud.client.vfx.VfxLightingRegistry;
import com.fullfud.fullfud.client.vfx.VfxRenderPipeline;
import com.fullfud.fullfud.common.entity.Shahed238DroneEntity;
import com.fullfud.fullfud.core.config.FullfudClientConfig;
import com.fullfud.fullfud.core.network.packet.DroneExplosionPacket;
import com.mojang.blaze3d.platform.GlStateManager.DestFactor;
import com.mojang.blaze3d.platform.GlStateManager.SourceFactor;
import com.mojang.blaze3d.shaders.Uniform;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.blaze3d.vertex.BufferBuilder.RenderedBuffer;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import com.mojang.math.Axis;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.level.LevelEvent.Unload;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

@OnlyIn(Dist.CLIENT)
public final class DroneParticleManager {
   private static final int MAX_PARTICLES = 2500;
   private static final int EXHAUST_FADE_RESERVE = 500;
   private static final int EXHAUST_FADE_TICKS = 10;
   private static final List<DroneParticleManager.ExplosionParticle> PARTICLES = new ArrayList<>();
   private static final List<DroneParticleManager.ExplosionParticle> RENDER_CANDIDATES = new ArrayList<>(2500);
   private static final RandomSource RANDOM = RandomSource.create();
   private static final Matrix4f IDENTITY_VIEW = new Matrix4f();
   private static final float[] LIGHT_SAMPLE = new float[3];
   private static final BufferBuilder PARTICLE_VERTEX_BUFFER = new BufferBuilder(8192);
   private static ShaderInstance particleShader;
   private static final com.mojang.blaze3d.shaders.BlendMode OPAQUE_BLEND_BASELINE = new com.mojang.blaze3d.shaders.BlendMode();
   private static final ResourceLocation TEX_FLASH_FLARE = vfx("flash_flare");
   private static final ResourceLocation TEX_FLASH_BRIGHT = vfx("flash_bright");
   private static final ResourceLocation TEX_FLASH_64 = vfx("flash_glow");
   private static final ResourceLocation[] TEX_BANG_FRAMES = vfxFrames("fireball", 5);
   private static final ResourceLocation TEX_SHOCKWAVE = vfx("shockwave_0");
   private static final ResourceLocation TEX_SHOCKWAVE2 = vfx("shockwave_1");
   private static final ResourceLocation[] TEX_FIRE_FRAMES = vfxFrames("fire", 7);
   private static final ResourceLocation[] TEX_SPARK_FRAMES = vfxFrames("spark", 3);
   private static final ResourceLocation TEX_VECSPARK = vfx("spark_streak");
   private static final ResourceLocation[] TEX_SMOKE_CLUSTERS = vfxFrames("smoke", 6);
   private static final ResourceLocation TEX_CHURNING_SMOKE = vfx("smoke_dense_0");
   private static final ResourceLocation[] TEX_ALT_SMOKE = new ResourceLocation[]{TEX_CHURNING_SMOKE, vfx("smoke_1"), vfx("smoke_4")};
   private static final ResourceLocation[] TEX_BIG_SMOKE = vfxFrames("smoke_dense", 3);
   private static final ResourceLocation[] TEX_HOT_CLUSTERS = vfxFrames("ember_cluster", 2);
   private static final ResourceLocation[] TEX_BLAST_FRAGMENTS = vfxFrames("fragments", 5);
   private static final ResourceLocation[] TEX_STREAMER_FRAMES = vfxFrames("streamer", 6);
   private static final ResourceLocation[] TEX_SPARK_CLUSTERS = vfxFrames("spark_cluster", 4);
   private static final ResourceLocation[] TEX_DEBRIS = vfxFrames("debris", 5);
   private static final ResourceLocation[] TEX_SPLASH = vfxFrames("splash", 5);
   private static final float[][] SOOT_PALETTE = new float[][]{
      {0.29F, 0.28F, 0.26F},
      {0.35F, 0.33F, 0.3F},
      {0.41F, 0.38F, 0.34F},
      {0.48F, 0.44F, 0.4F},
      {0.32F, 0.31F, 0.29F},
      {0.39F, 0.37F, 0.34F},
      {0.22F, 0.22F, 0.21F}
   };
   private static final double PLUME_SETTLE_DAMPING = 0.86;
   private static double windX = 0.03;
   private static double windZ = 0.01;
   private static final float DEPTH_SLICES_PER_E_FOLD = 20.0F;
   public static final Comparator<DroneParticleManager.ExplosionParticle> RENDER_ORDER = (p1, p2) -> {
      boolean ground1 = p1.orientation == DroneParticleManager.ParticleOrientation.GROUND_ALIGNED;
      boolean ground2 = p2.orientation == DroneParticleManager.ParticleOrientation.GROUND_ALIGNED;
      if (ground1 != ground2) {
         return ground1 ? -1 : 1;
      } else {
         int cmp = Integer.compare(p2.renderSlice(), p1.renderSlice());
         if (cmp != 0) {
            return cmp;
         } else {
            cmp = Boolean.compare(p1.blendMode == DroneParticleManager.BlendMode.ADDITIVE, p2.blendMode == DroneParticleManager.BlendMode.ADDITIVE);
            if (cmp != 0) {
               return cmp;
            } else {
               cmp = Integer.compare(p1.renderLayer, p2.renderLayer);
               if (cmp != 0) {
                  return cmp;
               } else {
                  ResourceLocation t1 = p1.getActiveTexture();
                  ResourceLocation t2 = p2.getActiveTexture();
                  if (t1 != null && t2 != null) {
                     return t1.compareTo(t2);
                  } else {
                     return t1 == t2 ? 0 : (t1 == null ? -1 : 1);
                  }
               }
            }
         }
      }
   };
   private static final ResourceLocation[] TEX_RPG_SMOKE = rpgFxFrames("trail_smoke", 12);
   private static final ResourceLocation[] TEX_RPG_BURST = rpgFxFrames("burst", 5);
   private static final ResourceLocation[] TEX_RPG_EMBER = rpgFxFrames("ember", 4);
   private static final ResourceLocation[] TEX_RPG_MUZZLE = rpgFxFrames("muzzle", 3);
   private static final int[] RPG_SMOKE_TONES = new int[]{12435650, 11646392, 13422288, 10922927, 10330790, 9672601, 14211546};
   public static final int RPG_TRAIL_TICKS = 25;
   private static final int[] RPG_HIT_SMOKE_TONES = new int[]{
      4867908, 4012340, 4604476, 5393476, 6577749, 4933184, 5722699, 3683375, 3091239, 7828332, 5985871
   };
   private static final ResourceLocation[] TEX_SHAHED_FLAME = shahedFxFrames("booster_flame", 4);
   private static final ResourceLocation[] TEX_SHAHED_SMOKE = shahedFxFrames("booster_smoke", 6);
   private static final ResourceLocation[] TEX_SHAHED_SPARK = shahedFxFrames("booster_spark", 3);
   private static final int[] SHAHED_SMOKE_TONES = new int[]{15921904, 15132387, 14342870, 15592422, 13816526};

   private static ResourceLocation vfx(String name) {
      return new ResourceLocation("fullfud", "textures/particle/explosion/" + name + ".png");
   }

   private static ResourceLocation[] vfxFrames(String name, int count) {
      ResourceLocation[] frames = new ResourceLocation[count];

      for (int i = 0; i < count; i++) {
         frames[i] = vfx(name + "_" + i);
      }

      return frames;
   }

   private DroneParticleManager() {
   }

   public static void handleExplosionPacket(DroneExplosionPacket packet) {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft != null && minecraft.level != null) {
         double x = packet.x();
         double y = packet.y();
         double z = packet.z();
         if (Double.isFinite(x) && Double.isFinite(y) && Double.isFinite(z)) {
            float nx = packet.normalX();
            float ny = packet.normalY();
            float nz = packet.normalZ();
            byte expType = packet.explosionType();
            byte matType = packet.materialType();
            float power = Float.isFinite(packet.power()) ? Math.max(1.0F, packet.power()) : 1.0F;
            DroneParticleManager.ExplosionVisualProfile profile = resolveExplosionVisualProfile(expType, power);
            if (profile != null) {
               FpvClientHandler.onDroneExplosion(packet);
               ThermalSignatures.addExplosion(x, y, z, power);
               ShahedMonitorScreen.onDroneExplosion(packet);
               Camera mainCamera = minecraft.gameRenderer.getMainCamera();
               Entity receiver = minecraft.getCameraEntity();
               Vec3 listenerPosition = receiver != null && mainCamera.getEntity() != receiver ? receiver.getEyePosition() : mainCamera.getPosition();
               BlastAcoustics.onBlast(x, y, z, matType, profile);
               if (listenerPosition.distanceToSqr(new Vec3(x,y,z))<=262144.0) ShahedClientHandler.onExplosion(x,y,z,32.0);
               if (ru.front.field.client.FieldBlast.begin(ru.front.field.client.FieldBlast.DRONE,x,y,z)) {
                  Vec3 origin = new Vec3(x,y,z);
                  Vec3 normal = normalizedImpactNormal(nx,ny,nz);
                  double visual = 5*Math.pow(profile.visualScale()/1.1F,3);
                  fieldEffect(origin,visual,normal,matType,false,false,0,true,true,packet);
                  if(expType==DroneExplosionPacket.TYPE_SHAHED || expType==DroneExplosionPacket.TYPE_FLAMINGO)
                     crashAftermath(origin,expType==DroneExplosionPacket.TYPE_FLAMINGO,matType==4);
               }
            }
         }
      }
   }

   public static int fieldCount(){
      synchronized(PARTICLES){
         int active=0;
         for(ExplosionParticle element:PARTICLES)if(element.blastParticle)active++;
         return active;
      }
   }

   /** Дорожная пыль. Занимает максимум часть бюджета, чтобы оставить место для взрыва. */
   /** Отдельный короткий выхлоп, без подсветки огня. Общий бюджет оставляет место авариям. */
   public static boolean fieldExhaust(Vec3 at,Vec3 v,Vec3 normal,boolean tracked,double load){
      Minecraft mc=Minecraft.getInstance();
      if(mc.level==null||mc.player==null||mc.isPaused())return false;
      double d=mc.gameRenderer.getMainCamera().getPosition().distanceToSqr(at);
      if(d>88*88||d>42*42&&RANDOM.nextFloat()>.27F)return false;
      if(fieldCount()>=ru.front.field.FieldDynamics.PARTICLES.get()*.31||RANDOM.nextFloat()>particleDensity())return false;
      float throttle=(float)Mth.clamp(load,0,1);
      float color=(tracked?.25F:.35F)-.11F*throttle+RANDOM.nextFloat()*.07F;
      float size=(tracked?.58F:.38F)+.34F*throttle;
      float opacity=(tracked?.245F:.156F)+throttle*.145F;
      double speed=.036+throttle*.079;
      ExplosionParticle p=new ExplosionParticle(at.x,at.y,at.z,
         v.x*.45+normal.x*speed,v.y*.36+normal.y*speed+.019+RANDOM.nextDouble()*.016,v.z*.45+normal.z*speed,
         size*.20F,size,opacity,0F,color,color+.01F,color+.022F,
         RANDOM.nextFloat()*6.28F,(RANDOM.nextFloat()-.5F)*.044F,
         0,14+RANDOM.nextInt(tracked?16:9),-.0007F,.923F,false,false,ParticleOrientation.BILLBOARD,BlendMode.ALPHA,
         TEX_SMOKE_CLUSTERS[RANDOM.nextInt(TEX_SMOKE_CLUSTERS.length)],null,1,0F,1F,0F);
      p.blastParticle=true;p.fieldMaterial=5;p.litFactor=.36F;p.fadeInTicks=2;
      p.alphaGamma=1.02F;p.windFactor=.34F;p.renderDistance=88F;
      enqueueParticles(java.util.List.of(p));
      return true;
   }

   public static boolean fieldTrail(Vec3 at,Vec3 v,int tint,boolean track,double slip){
      Minecraft mc=Minecraft.getInstance();
      if(mc.level==null||mc.player==null||mc.isPaused())return false;
      double d=mc.gameRenderer.getMainCamera().getPosition().distanceToSqr(at);
      if(d>112*112||d>52*52&&RANDOM.nextFloat()>.28F)return false;
      double speed=v.horizontalDistance();
      if(speed<.015||fieldCount()>=ru.front.field.FieldDynamics.PARTICLES.get()*.46)return false;
      float amount=(float)Mth.clamp(speed*1.72+Math.abs(slip)*.003,.12,.95);
      if(RANDOM.nextFloat()>(.48F+amount)*particleDensity())return false;
      float base=track?.46F:.29F;
      float color=(.88F+RANDOM.nextFloat()*.13F);
      float r=(.43F+.25F*((tint>>16)&255)/255F)*color;
      float g=(.34F+.19F*((tint>>8)&255)/255F)*color;
      float b=(.26F+.22F*(tint&255)/255F)*color;
      ExplosionParticle p=new ExplosionParticle(at.x,at.y+.03,at.z,
         -v.x*.095+(RANDOM.nextDouble()-.5)*.063,.014+.027*amount,-v.z*.095+(RANDOM.nextDouble()-.5)*.063,
         base*.72F,base*(2.8F+1.86F*amount),.18F+.20F*amount,.0F,r,g,b,RANDOM.nextFloat()*6.28F,
         (RANDOM.nextFloat()-.5F)*.05F,0,17+RANDOM.nextInt(19),-.00012F,.939F,false,false,ParticleOrientation.BILLBOARD,BlendMode.ALPHA,
         TEX_SMOKE_CLUSTERS[RANDOM.nextInt(TEX_SMOKE_CLUSTERS.length)],null,1,0F,1F,0F);
      p.blastParticle=true;p.fieldMaterial=3;p.alphaGamma=1.18F;p.fadeInTicks=3;p.litFactor=.36F;
      p.windFactor=.51F;p.renderDistance=112F;
      enqueueParticles(java.util.List.of(p));
      return true;
   }

   /** Летящие осколки стёкол и искры. Общий предел учитывает и их, и дым. */
   public static void fieldChips(Vec3 at,double radius,int count,boolean glass){
      Minecraft mc=Minecraft.getInstance();
      if(mc.level==null||mc.player==null||mc.isPaused())return;
      double d=mc.gameRenderer.getMainCamera().getPosition().distanceToSqr(at);
      if(d>96*96)return;
      int n=Math.min(Math.min(count,18),ru.front.field.FieldDynamics.PARTICLES.get()-fieldCount());
      if(n<1)return;
      radius=Mth.clamp(radius,.02,1.3);
      float density=Math.min(1F,particleDensity()*(d>42*42?.34F:1F));
      List<ExplosionParticle> local=new ArrayList<>(n);
      for(int i=0;i<n;i++){
         if(RANDOM.nextFloat()>density)continue;
         double a=RANDOM.nextDouble()*Math.PI*2, r=Math.sqrt(RANDOM.nextDouble())*radius;
         double dx=Math.cos(a),dz=Math.sin(a), speed=(glass?.07:.15)+RANDOM.nextDouble()*(glass?.22:.29);
         float size=(glass?.065F:.092F)+RANDOM.nextFloat()*(glass?.095F:.138F);
         var p=new ExplosionParticle(at.x+dx*r,at.y+(RANDOM.nextDouble()-.25)*radius,at.z+dz*r,
            dx*speed,.045+RANDOM.nextDouble()*.24,dz*speed,size,size*.41F,glass?.78F:.98F,0F,
            glass?.67F:1F,glass?.85F:.62F,glass?.96F:.18F,
            RANDOM.nextFloat()*6.28F,(RANDOM.nextFloat()-.5F)*.81F,0,9+RANDOM.nextInt(14),.026F,.97F,
            false,false,ParticleOrientation.BILLBOARD,glass?BlendMode.ALPHA:BlendMode.ADDITIVE,TEX_SPARK_FRAMES[0],null,1,0F,1F,0F);
         p.blastParticle=true;p.fieldBounces=1;p.fieldMaterial=glass?6:7;p.litFactor=.12F;p.renderDistance=96F;
         local.add(p);
      }
      enqueueParticles(local);
   }

   /** Тлеющий двигатель и горящий остов используют тот же материал, но без повторных детонаций. */
   public static void fieldEngine(Vec3 at,Vec3 v,int smoke,boolean burning,boolean ammo){
      Minecraft mc=Minecraft.getInstance();
      if(mc.level==null||mc.player==null||mc.isPaused())return;
      double d=mc.gameRenderer.getMainCamera().getPosition().distanceToSqr(at);
      if(d>512*512||d>48*48&&RANDOM.nextFloat()>(d>132*132?.14F:.46F))return;
      float quality=particleDensity();
      boolean fire=burning||ammo;
      boolean gas=fire||smoke>=2;
      if(!gas&&(smoke==0||RANDOM.nextFloat()>.35*quality))return;
      int limit=ru.front.field.FieldDynamics.PARTICLES.get(), room=limit-fieldCount();
      if(room<1)return;
      List<ExplosionParticle> local=new ArrayList<>(2);
      if(fire){
         float f=ammo?1.32F:.86F;
         ExplosionParticle p=new ExplosionParticle(at.x,at.y+.1,at.z,
            v.x*.66+(RANDOM.nextDouble()-.5)*.032,v.y*.72+.054+RANDOM.nextDouble()*.035,v.z*.66+(RANDOM.nextDouble()-.5)*.032,
            f*.52F,f*(.73F+RANDOM.nextFloat()*.37F),.88F,.0F,1F,.45F,.04F,
            RANDOM.nextFloat()*6.28F,.032F,0,9+RANDOM.nextInt(9),-.0016F,.956F,false,false,ParticleOrientation.BILLBOARD,
            RANDOM.nextInt(5)==0?BlendMode.ADDITIVE:BlendMode.ALPHA,
            null,TEX_FIRE_FRAMES,2,0F,1F,0F);
         p.blastParticle=true;p.fieldMaterial=1;p.scaleGamma=.54F;p.alphaGamma=1.6F;
         local.add(p);
      }
      if(room>local.size()&&RANDOM.nextFloat()<(fire?.6F:1F)*Math.min(1,quality+.2F)){
         float color=(gas?.095F:.44F)+RANDOM.nextFloat()*.083F;
         ExplosionParticle p=new ExplosionParticle(at.x,at.y+(fire?.39:.08),at.z,
            v.x*.81,v.y+.067+RANDOM.nextDouble()*.04,v.z*.81,
            gas?.6F:.3F,gas?2.45F:1.28F,gas?.70F:.43F,.0F,color,color,color,
            RANDOM.nextFloat()*6.28F,(RANDOM.nextFloat()-.5F)*.031F,
            0,(gas?80:34)+RANDOM.nextInt(36),-.001F,.989F,false,false,ParticleOrientation.BILLBOARD,BlendMode.ALPHA,
            TEX_SMOKE_CLUSTERS[RANDOM.nextInt(TEX_SMOKE_CLUSTERS.length)],null,1,0F,1F,0F);
         p.blastParticle=true;p.fieldMaterial=fire?2:5;
         p.toRed=color+.22F;p.toGreen=color+.23F;p.toBlue=color+.24F;
         p.noiseSeed=RANDOM.nextInt();p.fadeInTicks=fire?6:3;p.windFactor=.7F;p.litFactor=.36F;
         p.settleTicks=5;p.buoyancy=fire?.082F:.043F;p.plumeCeilingY=at.y+8;p.alphaGamma=1.19F;
         local.add(p);
      }
      enqueueParticles(local);
   }

   /** Единый вход в штатный VFX-рендер. Серверный пакет, звук и события урона остаются в своих модах. */
   public static int fieldEffect(Vec3 at,double amount,Vec3 normal,byte material,boolean fuel,boolean buried,
                                 int late,boolean cloud,boolean hasShake) {
      return fieldEffect(at,amount,normal,material,fuel,buried,late,cloud,hasShake,null);
   }

   private static int fieldEffect(Vec3 at,double amount,Vec3 normal,byte material,boolean fuel,boolean buried,
                                  int late,boolean cloud,boolean hasShake,DroneExplosionPacket drone) {
      Minecraft mc=Minecraft.getInstance();
      if(mc.level==null || !Double.isFinite(amount+at.x+at.y+at.z) || amount<=0)return 0;
      float kg=(float)Math.min(1000,amount);
      float s=(float)ru.front.field.physics.BlastModel.scale(amount);
      double distance=mc.gameRenderer.getMainCamera().getPosition().distanceTo(at);
      if(distance>4096)return 0;
      boolean air=normal.lengthSqr()<1.0E-4,water=material==4;
      int limit=ru.front.field.FieldDynamics.PARTICLES.get(),active=fieldCount();
      double quality=ru.front.field.physics.BlastModel.density(distance,active,limit);
      int target=(int)Math.max(7,Math.min(110,(12+11*s)*quality));
      float size=(float)Math.min(5.4,(buried?.83:1.04)*s);
      float glare=ru.front.field.FieldDynamics.LIGHT.get().floatValue();
      var profile=new ExplosionVisualProfile(size,target,(int)(target*(fuel?2.45:1.67)),
          Math.max(4,target*3/4),Math.max(3,target/2),Math.max(5,target),9.2F*s,5,
          6+14*s,(.12F+.32F*Math.min(s,2.1F))*glare,1,(byte)(kg>420?3:kg>45?2:1),kg);
      if(late<=1){
         if(glare>0&&amount>=.16){
            BlastFlashRenderer.trigger(explosionLightPosition(at,normal,profile),kg);
            AtmosphericSkyGlow.triggerFlash(at.x,at.y,at.z,profile.visualScale()*glare,profile.heavy()?62:34);
            registerExplosionLights(at,normal,material,profile);
         }
         if(!hasShake&&amount>=.16)ru.front.field.client.FieldBlast.impulse(at,s);
         if(!water&&distance<390&&amount>=.4)BlastWaveRenderer.trigger(at,profile.haloRadius()*.5F);
      }
      if(!cloud)return 0;
      int capacity=Math.min(300,Math.max(0,limit-active));
      if(capacity<6){
         synchronized(PARTICLES){
            int retired=0;
            java.util.Iterator<ExplosionParticle> old=PARTICLES.iterator();
            while(old.hasNext()&&retired<Math.max(8,limit/12)){
               ExplosionParticle p=old.next();
               if(p.blastParticle&&p.age>12){old.remove();retired++;}
            }
            capacity+=retired;
         }
         if(capacity<6)return 0;
      }
      List<ExplosionParticle> burst=new ArrayList<>(Math.min(600,profile.particleBudget()));
      float density=particleDensity();
      int a=0;
      if(!water){
         if(late<=1 && glare>0){
            spawnFlashLayer(burst,at,normal,air,profile,density*.38F);
            for(ExplosionParticle p:burst){p.maxAge=Math.min(5,p.maxAge);p.alpha*=.22F*glare;}
         }
         a=burst.size();
         spawnFireShell(burst,at,normal,air,profile,density*.9F);
         spawnFragmentedFireball(burst,at,normal,air,profile,density*.64F);
         for(int i=a;i<burst.size();i++){
            ExplosionParticle p=burst.get(i);p.fieldMaterial=1;
            // A compact, opaque flame front against the sky, with a much fainter additive core.
            double v=Math.sqrt(p.vx*p.vx+p.vy*p.vy+p.vz*p.vz);
            double shrink=Math.min(.55, (.095+.14*RANDOM.nextDouble())*s/Math.max(.001,v));
            p.vx*=shrink;p.vz*=shrink;p.vy=p.vy*shrink+.034*s;
            if(!air){
               double lift=(.20+RANDOM.nextDouble()*.41)*s;
               p.y+=lift;p.prevY+=lift;p.vy=Math.max(p.vy,.045*s);
            }
            p.maxAge=(fuel?21:10)+RANDOM.nextInt(fuel?17:10);
            p.scale=Math.max(p.scale,.6F*s);
            p.toScale=Math.max(p.toScale,(1.9F+RANDOM.nextFloat()*1.75F)*s);
            p.scaleGamma=.54F;p.alphaGamma=1.86F;p.gravity=-.004F;p.drag=.876F;
            boolean bright=i%7==0;
            p.blendMode=bright?BlendMode.ADDITIVE:BlendMode.ALPHA;
            p.alpha=bright?.32F:.98F;
            p.toAlpha=0;p.toGreen*=.56F;p.toBlue*=.27F;
         }
         int smoke=burst.size();
         spawnSmokeCloud(burst,at,normal,air,profile,density);
         applyPlumeMotion(burst,smoke,at,air,profile,false);
         for(int i=smoke;i<burst.size();i++){
            var p=burst.get(i);p.fieldMaterial=2;
            p.maxAge=ru.front.field.physics.BlastModel.smokeLife(ru.front.field.FieldDynamics.SMOKE_SECONDS.get(),RANDOM.nextDouble());
            p.fadeInTicks=9+RANDOM.nextInt(12);p.alphaGamma=.72F;
            float soot=.126F+RANDOM.nextFloat()*.125F;
            p.r=soot*1.07F;p.g=soot*.98F;p.b=soot*.95F;
            p.toRed=soot+.24F;p.toGreen=soot+.245F;p.toBlue=soot+.255F;
            p.alpha=Math.min(.93F,Math.max(.59F,p.alpha*1.21F));p.toAlpha=0;
            p.litFactor=.215F;p.scaleGamma=.64F;p.toScale=Math.max(p.toScale,2.1F*s);
            p.windFactor=Math.max(.7F,p.windFactor);p.rotVel*=.58F;p.buoyancy=Math.min(.062F,p.buoyancy*1.4F+.018F);
            p.settleTicks=13+RANDOM.nextInt(12);
            p.plumeCeilingY=Double.NaN; // A rising plume must disperse instead of collecting at a fixed ceiling.
         }
      }
      if(!air){
         int dust=burst.size();
         spawnGroundDust(burst,at,normal,false,material,profile,density);
         applyPlumeMotion(burst,dust,at,false,profile,true);
         for(int i=dust;i<burst.size();i++){
            var p=burst.get(i);p.fieldMaterial=3;
            p.maxAge=Math.min(p.maxAge,58+RANDOM.nextInt(55));p.toAlpha=0;
            p.windFactor*=.67F;p.buoyancy=.0005F;
            p.plumeCeilingY=at.y+.65+RANDOM.nextDouble()*.92*Math.min(2,s);
            if(material==6){p.r=.94F;p.g=.965F;p.b=1;p.toRed=.73F;p.toGreen=.84F;p.toBlue=.94F;}
         }
      }
      int fragments=burst.size();
      if(!air)spawnDebris(burst,at,normal,material,profile,density);
      if(!water)spawnSparkShrapnel(burst,at,normal,air,material,profile,density);
      int ribbons=0;
      for(int i=fragments;i<burst.size();i++){
         var p=burst.get(i);p.fieldMaterial=water?3:4;
         if(i-fragments<18&&distance<128&&!water){
            p.fieldBounces=2;
            p.gravity=Math.max(p.gravity,.026F);
            p.drag=Math.min(.986F,Math.max(.91F,p.drag));
            p.stopsOnGround=false;
            p.emitsSmoke=(i-fragments)%3==0&&ribbons++<5;
            if(p.emitsSmoke){p.smokeEmissionIntervalTicks=2;p.maxAge=Math.max(p.maxAge,23);}
         }
      }
      if(drone!=null)deformByDetonationAngle(burst,at,normal,air,drone.dirX(),drone.dirY(),drone.dirZ());
      late=Math.max(0,Math.min(1200,late));
      int count=burst.size();
      if(count==0)return 0;
      // Выборка из каждой фазы в исходном порядке при заполненном буфере, без вытеснения всей гари искрами.
      List<ExplosionParticle> chosen=new ArrayList<>(Math.min(capacity,count));
      for(int i=0;i<Math.min(capacity,count);i++){
         ExplosionParticle p=burst.get(count<=capacity?i:i*count/capacity);
         p.blastParticle=true;
         if(p.fieldMaterial!=4||p.fieldBounces<=0)p.emitsSmoke=false;
         if(late>0){
            int dt=Math.max(0,late-p.delayTicks);
            p.delayTicks=Math.max(0,p.delayTicks-late);p.age+=dt;
            if(p.age>=p.maxAge)continue;
            double adv=Math.min(8,dt);
            p.x+=p.vx*adv;p.y+=p.vy*adv;p.z+=p.vz*adv;
            if(dt>8&&p.fieldMaterial==2){p.x+=windX*(dt-8)*p.windFactor;p.y+=p.buoyancy*(dt-8);p.z+=windZ*(dt-8)*p.windFactor;}
            p.prevX=p.x;p.prevY=p.y;p.prevZ=p.z;
         }
         chosen.add(p);
      }
      enqueueParticles(chosen);
      return chosen.size();
   }


   private static void crashAftermath(Vec3 at,boolean heavy,boolean water){
      Minecraft mc=Minecraft.getInstance();
      if(mc.level==null || mc.getCameraEntity()==null)return;
      double distance=mc.gameRenderer.getMainCamera().getPosition().distanceTo(at);
      if(distance>192)return;
      int available=Math.max(0,ru.front.field.FieldDynamics.PARTICLES.get()-fieldCount());
      int count=Math.min(available,qualityCount(heavy?24:14,particleDensity()));
      List<ExplosionParticle> debris=new ArrayList<>(count);
      for(int i=0;i<count;i++){
         double angle=RANDOM.nextDouble()*Math.PI*2,speed=.12+RANDOM.nextDouble()*(heavy?.62:.4);
         float size=.18F+RANDOM.nextFloat()*(heavy?.64F:.38F),tone=.14F+RANDOM.nextFloat()*.16F;
         var p=new ExplosionParticle(at.x,at.y+.18,at.z,Math.cos(angle)*speed,.12+RANDOM.nextDouble()*.38,Math.sin(angle)*speed,
            size,size,.98F,0F,tone*.9F,tone,tone*1.04F,RANDOM.nextFloat()*6.28F,(RANDOM.nextFloat()-.5F)*.4F,
            0,500+RANDOM.nextInt(180),.024F,.988F,false,false,ParticleOrientation.BILLBOARD,BlendMode.ALPHA,
            TEX_DEBRIS[RANDOM.nextInt(TEX_DEBRIS.length)],null,1,0F,1F,0F);
         p.fieldMaterial=8;p.fieldBounces=3;p.blastParticle=true;p.alphaGamma=5;p.litFactor=.8F;
         debris.add(p);
      }
      enqueueParticles(debris);
   }

   /** Проверка отрезка, а не только конечного блока. Не загружаем чанки ради эффектов. */
   private static void rebound(Level level,ExplosionParticle p){
      if(p.fieldBounces<=0||(p.fieldMaterial!=8&&p.age>42)||!level.hasChunkAt(BlockPos.containing(p.x,p.y,p.z)))return;
      Entity camera=Minecraft.getInstance().getCameraEntity();
      if(camera==null)return;
      Vec3 a=new Vec3(p.prevX,p.prevY,p.prevZ), b=new Vec3(p.x,p.y,p.z);
      if(a.distanceToSqr(b)<.00001)return;
      var hit=level.clip(new net.minecraft.world.level.ClipContext(a,b,net.minecraft.world.level.ClipContext.Block.COLLIDER,
                  net.minecraft.world.level.ClipContext.Fluid.NONE,camera));
      if(hit.getType()==net.minecraft.world.phys.HitResult.Type.MISS)return;
      Vec3 n=Vec3.atLowerCornerOf(hit.getDirection().getNormal());
      Vec3 v=new Vec3(p.vx,p.vy,p.vz);
      if(v.dot(n)>=0)return;
      Vec3 next=v.subtract(n.scale(1.47*v.dot(n))).scale(.67);
      Vec3 at=hit.getLocation().add(n.scale(.022));p.x=at.x;p.y=at.y;p.z=at.z;
      p.vx=next.x;p.vy=next.y;p.vz=next.z;p.rotVel*=-.67F;
      if(--p.fieldBounces==0||next.lengthSqr()<.005){
         p.fieldBounces=0;p.gravity=0;p.vx=p.vy=p.vz=0;p.emitsSmoke=false;
         if(p.fieldMaterial==8){
            p.orientation=ParticleOrientation.GROUND_ALIGNED;p.normX=(float)n.x;p.normY=(float)n.y;p.normZ=(float)n.z;
            p.rotVel=0;p.y+=.015;
         }else p.maxAge=Math.min(p.maxAge,p.age+5);
      }
   }

   public static DroneParticleManager.ExplosionVisualProfile resolveExplosionVisualProfile(byte explosionType, float power) {
      float nominalPower = switch (explosionType) {
         case 1, 5 -> 1.15F;
         case 2 -> 4.8F;
         case 3 -> 8.0F;
         case 4 -> 5.28F;
         default -> 1.0F;
      };
      float safePower = Float.isFinite(power) ? Math.max(0.1F, power) : nominalPower;
      float powerFactor = Mth.clamp((float)Math.cbrt(safePower / nominalPower), 0.8F, 1.2F);

      return switch (explosionType) {
         case 0 -> new DroneParticleManager.ExplosionVisualProfile(
            visualScaleForCharge(1.0F) * powerFactor,
            10,
            16,
            14,
            8,
            18,
            visualRadiusForCharge(1.0F) * powerFactor,
            9,
            18.0F * powerFactor,
            1.1F * powerFactor,
            1.0F,
            (byte)0,
            1.0F
         );
         case 1 -> new DroneParticleManager.ExplosionVisualProfile(
            visualScaleForCharge(5.0F) * powerFactor,
            18,
            28,
            26,
            15,
            30,
            visualRadiusForCharge(5.0F) * powerFactor,
            11,
            25.0F * powerFactor,
            1.8F * powerFactor,
            1.15F,
            (byte)1,
            5.0F
         );
         case 2 -> new DroneParticleManager.ExplosionVisualProfile(
            visualScaleForCharge(100.0F) * powerFactor,
            90,
            150,
            100,
            42,
            110,
            visualRadiusForCharge(100.0F) * powerFactor,
            15,
            90.0F * powerFactor,
            6.0F * powerFactor,
            2.5F,
            (byte)2,
            100.0F
         );
         case 3 -> new DroneParticleManager.ExplosionVisualProfile(
            visualScaleForCharge(1000.0F) * powerFactor,
            180,
            260,
            160,
            65,
            170,
            visualRadiusForCharge(1000.0F) * powerFactor,
            22,
            200.0F * powerFactor,
            14.0F * powerFactor,
            4.5F,
            (byte)3,
            1000.0F
         );
         case 4 -> new DroneParticleManager.ExplosionVisualProfile(
            visualScaleForCharge(100.0F) * 1.1F * powerFactor,
            99,
            165,
            110,
            46,
            121,
            visualRadiusForCharge(100.0F) * 1.1F * powerFactor,
            15,
            99.0F * powerFactor,
            6.6F * powerFactor,
            1.0F,
            (byte)4,
            90.0F
         );
         case 5 -> new DroneParticleManager.ExplosionVisualProfile(
            visualScaleForCharge(5.0F) * powerFactor,
            18,
            28,
            26,
            15,
            30,
            visualRadiusForCharge(5.0F) * powerFactor,
            11,
            25.0F * powerFactor,
            1.8F * powerFactor,
            1.15F,
            (byte)5,
            5.0F
         );
         default -> null;
      };
   }

   public static float visualScaleForCharge(float chargeKg) {
      return 1.1F * (float)Math.cbrt(Math.max(0.1F, chargeKg) / 5.0F);
   }

   public static float visualRadiusForCharge(float chargeKg) {
      return 10.0F * (float)Math.cbrt(Math.max(0.1F, chargeKg) / 5.0F);
   }

   public static boolean isAirburst(float nx, float ny, float nz) {
      return !Float.isFinite(nx) || !Float.isFinite(ny) || !Float.isFinite(nz) || nx * nx + ny * ny + nz * nz < 1.0E-4F;
   }

   private static boolean spawnLayeredExplosion(
      List<DroneParticleManager.ExplosionParticle> spawnList,
      double x,
      double y,
      double z,
      float nx,
      float ny,
      float nz,
      byte materialType,
      DroneParticleManager.ExplosionVisualProfile profile
   ) {
      if (profile == null) {
         return false;
      } else {
         Vec3 center = new Vec3(x, y, z);
         Vec3 normal = normalizedImpactNormal(nx, ny, nz);
         boolean airburst = isAirburst(nx, ny, nz);
         float density = particleDensity();
         spawnPressureHalo(spawnList, center, normal, airburst, profile, density);
         spawnFlashLayer(spawnList, center, normal, airburst, profile, density);
         spawnFireShell(spawnList, center, normal, airburst, profile, density);
         spawnFragmentedFireball(spawnList, center, normal, airburst, profile, density);
         int layerStart = spawnList.size();
         spawnSmokeCloud(spawnList, center, normal, airburst, profile, density);
         applyPlumeMotion(spawnList, layerStart, center, airburst, profile, false);
         layerStart = spawnList.size();
         spawnGroundDust(spawnList, center, normal, airburst, materialType, profile, density);
         applyPlumeMotion(spawnList, layerStart, center, airburst, profile, true);
         spawnDebris(spawnList, center, normal, materialType, profile, density);
         spawnSparkShrapnel(spawnList, center, normal, airburst, materialType, profile, density);

         for (DroneParticleManager.ExplosionParticle particle : spawnList) {
            particle.blastParticle = true;
         }

         registerExplosionLights(center, normal, materialType, profile);
         return true;
      }
   }

   private static void deformByDetonationAngle(
      List<DroneParticleManager.ExplosionParticle> particles, Vec3 center, Vec3 normal, boolean airburst, float dirX, float dirY, float dirZ
   ) {
      Vec3 flight = new Vec3(dirX, dirY, dirZ);
      boolean knownFlight = Double.isFinite(flight.x)
         && Double.isFinite(flight.y)
         && Double.isFinite(flight.z)
         && flight.lengthSqr() > 1.0E-4;
      flight = knownFlight ? flight.normalize() : null;
      Vec3 axis;
      if (airburst) {
         axis = flight != null ? flight : randomUnit();
      } else if (flight != null) {
         Vec3 bounce = flight.subtract(normal.scale(2.0 * flight.dot(normal)));
         axis = normal.scale(1.0).add(bounce.scale(0.75));
      } else {
         axis = normal;
      }

      Vec3 jitter = randomUnit();
      axis = axis.normalize().add(jitter.subtract(axis.normalize().scale(jitter.dot(axis.normalize()))).scale(0.2 + RANDOM.nextDouble() * 0.33));
      if (axis.lengthSqr() < 1.0E-6) {
         axis = new Vec3(0.0, 1.0, 0.0);
      }

      axis = axis.normalize();
      float stretch = 1.35F + RANDOM.nextFloat() * 0.45F;
      float squash = 0.7F + RANDOM.nextFloat() * 0.15F;
      Vec3 lobe = perpendicular(axis, randomUnit());
      float lobeGain = 0.25F + RANDOM.nextFloat() * 0.35F;
      float lean = (RANDOM.nextFloat() - 0.5F) * 0.5F;

      for (DroneParticleManager.ExplosionParticle p : particles) {
         if (p.orientation == DroneParticleManager.ParticleOrientation.BILLBOARD) {
            double dx = p.x - center.x;
            double dy = p.y - center.y;
            double dz = p.z - center.z;
            double[] o = shape(dx, dy, dz, axis, stretch, squash, lobe, lobeGain, lean);
            p.x = center.x + o[0];
            p.y = center.y + o[1];
            p.z = center.z + o[2];
            p.prevX = p.x;
            p.prevY = p.y;
            p.prevZ = p.z;
            double[] v = shape(p.vx, p.vy, p.vz, axis, stretch, squash, lobe, lobeGain, lean);
            p.vx = v[0];
            p.vy = v[1];
            p.vz = v[2];
         }
      }
   }

   private static double[] shape(double x, double y, double z, Vec3 axis, float stretch, float squash, Vec3 lobe, float lobeGain, float lean) {
      double along = x * axis.x + y * axis.y + z * axis.z;
      double px = x - axis.x * along;
      double py = y - axis.y * along;
      double pz = z - axis.z * along;
      double radial = Math.sqrt(px * px + py * py + pz * pz);
      double side = squash;
      if (radial > 1.0E-6) {
         double facing = (px * lobe.x + py * lobe.y + pz * lobe.z) / radial;
         if (facing > 0.0) {
            side *= 1.0 + lobeGain * facing * facing;
         }
      }

      double a = along * stretch;
      double shear = Math.max(0.0, a) * lean;
      return new double[]{
         axis.x * a + px * side + lobe.x * shear,
         axis.y * a + py * side + lobe.y * shear,
         axis.z * a + pz * side + lobe.z * shear
      };
   }

   private static Vec3 randomUnit() {
      double u = RANDOM.nextDouble() * 2.0 - 1.0;
      double t = RANDOM.nextDouble() * Math.PI * 2.0;
      double r = Math.sqrt(1.0 - u * u);
      return new Vec3(r * Math.cos(t), u, r * Math.sin(t));
   }

   private static Vec3 perpendicular(Vec3 axis, Vec3 hint) {
      Vec3 p = hint.subtract(axis.scale(hint.dot(axis)));
      if (p.lengthSqr() < 1.0E-6) {
         p = Math.abs(axis.y) < 0.9 ? new Vec3(0.0, 1.0, 0.0).cross(axis) : new Vec3(1.0, 0.0, 0.0).cross(axis);
      }

      return p.normalize();
   }

   private static void applyPlumeMotion(
      List<DroneParticleManager.ExplosionParticle> particles,
      int from,
      Vec3 center,
      boolean airburst,
      DroneParticleManager.ExplosionVisualProfile profile,
      boolean groundDust
   ) {
      for (int i = from; i < particles.size(); i++) {
         DroneParticleManager.ExplosionParticle p = particles.get(i);
         if (p.blendMode == DroneParticleManager.BlendMode.ALPHA && p.orientation == DroneParticleManager.ParticleOrientation.BILLBOARD) {
            p.settleTicks = 18 + RANDOM.nextInt(12);
            p.windFactor = groundDust ? 0.45F + RANDOM.nextFloat() * 0.2F : 0.75F + RANDOM.nextFloat() * 0.48F;
            p.buoyancy = groundDust ? 0.002F : Mth.clamp((float)p.vy * 0.07F, 0.008F, 0.06F);
            p.noiseSeed = RANDOM.nextInt();
            if (!airburst) {
               p.plumeCeilingY = center.y + (groundDust ? 1.5 + profile.visualScale() : 6.0 * profile.visualScale());
            }
         }
      }
   }

   private static void applyPlumeDrift(DroneParticleManager.ExplosionParticle p) {
      if (p.age < p.settleTicks) {
         p.vx *= 0.86;
         p.vy *= 0.86;
         p.vz *= 0.86;
      } else {
         float t = p.age * 0.045F;
         if(p.fieldMaterial==2||p.fieldMaterial==5){
            float heat=1.0F-p.age/(float)Math.max(1,p.maxAge);
            double swirl=.021*heat;
            double vortexX=plumeNoise(p.noiseSeed+61,t*.67F)+.48*plumeNoise(p.noiseSeed+43,t*2.35F);
            double vortexZ=plumeNoise(p.noiseSeed+57,t*.67F)+.48*plumeNoise(p.noiseSeed+11,t*2.35F);
            p.vx=Mth.lerp(.105,p.vx,windX*p.windFactor+vortexX*swirl);
            p.vz=Mth.lerp(.105,p.vz,windZ*p.windFactor+vortexZ*swirl);
            p.vy=Mth.lerp(.078,p.vy,(.15+.85*heat)*p.buoyancy+.011*plumeNoise(p.noiseSeed+17,t));
            if(!Double.isNaN(p.plumeCeilingY)&&p.y>p.plumeCeilingY)p.vy*=.74;
            return;
         }
         p.vx = Mth.lerp(0.08, p.vx, windX * p.windFactor + plumeNoise(p.noiseSeed, t) * 0.012);
         p.vz = Mth.lerp(0.08, p.vz, windZ * p.windFactor + plumeNoise(p.noiseSeed + 17, t) * 0.012);
         p.vy = Mth.lerp(0.08, p.vy, p.buoyancy + plumeNoise(p.noiseSeed + 41, t) * 0.008);
         if (!Double.isNaN(p.plumeCeilingY) && p.y > p.plumeCeilingY) {
            p.vy = p.vy - Math.min(0.045, (p.y - p.plumeCeilingY) * 0.012);
         }
      }
   }

   private static float plumeNoise(int seed, float t) {
      int cell = Mth.floor(t);
      float f = t - cell;
      f = f * f * (3.0F - 2.0F * f);
      return Mth.lerp(f, plumeHash(seed, cell), plumeHash(seed, cell + 1)) * 2.0F - 1.0F;
   }

   private static float plumeHash(int seed, int cell) {
      long h = cell * 374761393L ^ seed;
      h = (h ^ h >>> 13) * 1274126177L;
      return (float)((h ^ h >>> 16) & 65535L) / 65535.0F;
   }

   private static void updateWind(Level level) {
      long time = level.getGameTime();
      long day = level.getDayTime() / 24000L;
      double heading = plumeHash(24301, (int)day) * Math.PI * 2.0 + Math.sin(time * 7.0E-4) * 0.6;
      double speed = 0.035 + Math.sin(time * 0.0013 + 1.3) * 0.015 + level.getRainLevel(1.0F) * 0.03;
      windX = Math.cos(heading) * speed;
      windZ = Math.sin(heading) * speed;
   }

   private static Vec3 normalizedImpactNormal(float nx, float ny, float nz) {
      if (isAirburst(nx, ny, nz)) {
         return Vec3.ZERO;
      } else {
         float length = (float)Math.sqrt(nx * nx + ny * ny + nz * nz);
         return Float.isFinite(length) && !(length < 1.0E-4F) ? new Vec3(nx / length, ny / length, nz / length) : Vec3.ZERO;
      }
   }

   private static float particleDensity() {
      try {
         return switch ((FullfudClientConfig.VfxQuality)FullfudClientConfig.CLIENT.vfxQuality.get()) {
            case LOW -> 0.52F;
            case MEDIUM -> 0.76F;
            case HIGH -> 1.0F;
            case ULTRA -> 1.18F;
            case AUTO -> 1.0F;
         };
      } catch (Throwable var1) {
         return 1.0F;
      }
   }

   private static int qualityCount(int baseCount, float density) {
      return Math.max(1, Math.round(baseCount * density));
   }

   private static void appendParticle(List<DroneParticleManager.ExplosionParticle> particles, DroneParticleManager.ExplosionParticle particle) {
      if (particles.size() < 2500) {
         particles.add(particle);
      }
   }

   private static void enqueueParticles(List<DroneParticleManager.ExplosionParticle> newParticles) {
      if (!newParticles.isEmpty()) {
         synchronized (PARTICLES) {
            int incoming = Math.min(2500, newParticles.size());
            boolean incomingBlast = newParticles.get(0).blastParticle;
            if (incomingBlast) {
               int[] overflow = new int[]{Math.max(0, PARTICLES.size() + incoming - 2500)};
               if (overflow[0] > 0) {
                  PARTICLES.removeIf(particlex -> {
                     if (overflow[0] > 0 && !particlex.blastParticle) {
                        overflow[0]--;
                        return true;
                     } else {
                        return false;
                     }
                  });
               }

               if (incomingBlast && overflow[0] > 0) {
                  PARTICLES.subList(0, overflow[0]).clear();
                  overflow[0] = 0;
               }

               int accepted = incomingBlast ? incoming : incoming - overflow[0];
               if (accepted > 0) {
                  PARTICLES.addAll(newParticles.subList(newParticles.size() - accepted, newParticles.size()));
               }
            } else {
               int fading = 0;

               for (DroneParticleManager.ExplosionParticle particle : PARTICLES) {
                  if (particle.capacityFadeStartAge >= 0) {
                     fading++;
                  }
               }

               int retire = Math.max(0, PARTICLES.size() - fading + incoming - 2000);

               for (DroneParticleManager.ExplosionParticle particlex : PARTICLES) {
                  if (retire == 0) {
                     break;
                  }

                  if (!particlex.blastParticle && particlex.capacityFadeStartAge < 0) {
                     particlex.capacityFadeStartAge = particlex.age;
                     retire--;
                  }
               }

               int accepted = Math.min(incoming, 2500 - PARTICLES.size());
               if (accepted > 0) {
                  PARTICLES.addAll(newParticles.subList(newParticles.size() - accepted, newParticles.size()));
               }
            }
         }
      }
   }

   private static void spawnPressureHalo(
      List<DroneParticleManager.ExplosionParticle> particles,
      Vec3 center,
      Vec3 normal,
      boolean airburst,
      DroneParticleManager.ExplosionVisualProfile profile,
      float density
   ) {
      float radius = Math.max(5.0F, profile.haloRadius());
      float diameter = radius * 2.0F;
      int life = Math.max(8, profile.haloLifetimeTicks());
      int innerLife = Math.max(5, life - 5);
      Vec3 offset = normal.scale(0.12);
      if (!airburst) {
         DroneParticleManager.ExplosionParticle leading = new DroneParticleManager.ExplosionParticle(
            center.x + offset.x,
            center.y + offset.y,
            center.z + offset.z,
            0.0,
            0.0,
            0.0,
            0.45F,
            diameter,
            0.16F,
            0.0F,
            0.9F,
            0.84F,
            0.7F,
            0.0F,
            0.0F,
            0,
            life,
            0.0F,
            0.985F,
            false,
            false,
            DroneParticleManager.ParticleOrientation.GROUND_ALIGNED,
            DroneParticleManager.BlendMode.ALPHA,
            TEX_SHOCKWAVE,
            null,
            1,
            (float)normal.x,
            (float)normal.y,
            (float)normal.z,
            0
         );
         leading.scaleGamma = 0.68F;
         leading.alphaGamma = 1.35F;
         leading.toRed = 0.56F;
         leading.toGreen = 0.45F;
         leading.toBlue = 0.36F;
         appendParticle(particles, leading);
         DroneParticleManager.ExplosionParticle hotLeading = new DroneParticleManager.ExplosionParticle(
            center.x + normal.x * 0.18,
            center.y + normal.y * 0.18,
            center.z + normal.z * 0.18,
            0.0,
            0.0,
            0.0,
            0.22F,
            diameter * 0.62F,
            0.1F,
            0.0F,
            0.95F,
            0.93F,
            0.88F,
            0.0F,
            0.0F,
            1,
            Math.max(5, life - 3),
            0.0F,
            0.975F,
            false,
            false,
            DroneParticleManager.ParticleOrientation.GROUND_ALIGNED,
            DroneParticleManager.BlendMode.ADDITIVE,
            TEX_SHOCKWAVE2,
            null,
            1,
            (float)normal.x,
            (float)normal.y,
            (float)normal.z,
            1
         );
         hotLeading.scaleGamma = 0.62F;
         hotLeading.alphaGamma = 1.55F;
         hotLeading.toRed = 0.55F;
         hotLeading.toGreen = 0.52F;
         hotLeading.toBlue = 0.48F;
         appendParticle(particles, hotLeading);
         DroneParticleManager.ExplosionParticle inner = new DroneParticleManager.ExplosionParticle(
            center.x + normal.x * 0.08,
            center.y + normal.y * 0.08,
            center.z + normal.z * 0.08,
            0.0,
            0.0,
            0.0,
            0.18F,
            diameter * 0.28F,
            0.18F,
            0.0F,
            0.92F,
            0.9F,
            0.85F,
            0.0F,
            0.0F,
            2,
            innerLife,
            0.0F,
            0.96F,
            false,
            false,
            DroneParticleManager.ParticleOrientation.GROUND_ALIGNED,
            DroneParticleManager.BlendMode.ALPHA,
            TEX_SHOCKWAVE,
            null,
            1,
            (float)normal.x,
            (float)normal.y,
            (float)normal.z,
            0
         );
         inner.scaleGamma = 0.74F;
         inner.alphaGamma = 1.2F;
         appendParticle(particles, inner);
      } else {
         DroneParticleManager.ExplosionParticle spherical = new DroneParticleManager.ExplosionParticle(
            center.x,
            center.y,
            center.z,
            0.0,
            0.0,
            0.0,
            0.35F,
            diameter,
            0.16F,
            0.0F,
            0.82F,
            0.76F,
            0.68F,
            0.0F,
            0.0F,
            0,
            life,
            0.0F,
            0.985F,
            false,
            false,
            DroneParticleManager.ParticleOrientation.BILLBOARD,
            DroneParticleManager.BlendMode.ALPHA,
            TEX_SHOCKWAVE,
            null,
            1,
            0.0F,
            0.0F,
            0.0F,
            0
         );
         spherical.scaleGamma = 0.7F;
         spherical.alphaGamma = 1.35F;
         appendParticle(particles, spherical);
         DroneParticleManager.ExplosionParticle hotSpherical = new DroneParticleManager.ExplosionParticle(
            center.x,
            center.y,
            center.z,
            0.0,
            0.0,
            0.0,
            0.18F,
            diameter * 0.58F,
            0.1F,
            0.0F,
            0.95F,
            0.76F,
            0.5F,
            0.0F,
            0.0F,
            1,
            Math.max(5, life - 3),
            0.0F,
            0.97F,
            false,
            false,
            DroneParticleManager.ParticleOrientation.BILLBOARD,
            DroneParticleManager.BlendMode.ADDITIVE,
            TEX_SHOCKWAVE2,
            null,
            1,
            0.0F,
            0.0F,
            0.0F,
            1
         );
         hotSpherical.scaleGamma = 0.62F;
         hotSpherical.alphaGamma = 1.55F;
         hotSpherical.toRed = 0.55F;
         hotSpherical.toGreen = 0.52F;
         hotSpherical.toBlue = 0.48F;
         appendParticle(particles, hotSpherical);
      }

      DroneParticleManager.ExplosionParticle halo = new DroneParticleManager.ExplosionParticle(
         center.x + normal.x * 0.32,
         center.y + normal.y * 0.32,
         center.z + normal.z * 0.32,
         0.0,
         0.0,
         0.0,
         0.28F,
         diameter * 0.76F,
         0.08F,
         0.0F,
         0.92F,
         0.9F,
         0.86F,
         0.0F,
         0.0F,
         1,
         Math.max(5, life - 4),
         0.0F,
         0.975F,
         false,
         false,
         DroneParticleManager.ParticleOrientation.BILLBOARD,
         DroneParticleManager.BlendMode.ADDITIVE,
         TEX_SHOCKWAVE2,
         null,
         1,
         0.0F,
         0.0F,
         0.0F,
         2
      );
      halo.scaleGamma = 0.76F;
      halo.alphaGamma = 1.7F;
      halo.toRed = 0.5F;
      halo.toGreen = 0.48F;
      halo.toBlue = 0.45F;
      appendParticle(particles, halo);
   }

   private static void spawnFlashLayer(
      List<DroneParticleManager.ExplosionParticle> particles,
      Vec3 center,
      Vec3 normal,
      boolean airburst,
      DroneParticleManager.ExplosionVisualProfile profile,
      float density
   ) {
      if (profile.heavy()) {
         DroneParticleManager.ExplosionParticle flareExpand = new DroneParticleManager.ExplosionParticle(
            center.x,
            center.y + 0.1,
            center.z,
            0.0,
            0.0,
            0.0,
            0.8F,
            profile.flamingo() ? 28.0F : 13.0F,
            0.75F,
            0.0F,
            1.0F,
            0.72F,
            0.38F,
            0.0F,
            0.0F,
            0,
            4,
            0.0F,
            1.0F,
            false,
            false,
            DroneParticleManager.ParticleOrientation.BILLBOARD,
            DroneParticleManager.BlendMode.ADDITIVE,
            TEX_FLASH_FLARE,
            null,
            1,
            0.0F,
            0.0F,
            0.0F,
            5
         );
         flareExpand.litFactor = 0.0F;
         appendParticle(particles, flareExpand);
         DroneParticleManager.ExplosionParticle mainBang = new DroneParticleManager.ExplosionParticle(
            center.x,
            center.y + 0.2,
            center.z,
            0.0,
            0.04,
            0.0,
            profile.flamingo() ? 1.8F : 0.9F,
            profile.flamingo() ? 18.0F : 8.5F,
            0.82F,
            0.0F,
            1.0F,
            0.7F,
            0.36F,
            0.0F,
            0.0F,
            0,
            9,
            0.0F,
            0.96F,
            false,
            false,
            DroneParticleManager.ParticleOrientation.BILLBOARD,
            DroneParticleManager.BlendMode.ADDITIVE,
            null,
            TEX_BANG_FRAMES,
            2,
            0.0F,
            0.0F,
            0.0F,
            5
         );
         mainBang.litFactor = 0.0F;
         appendParticle(particles, mainBang);
         DroneParticleManager.ExplosionParticle flareShrink = new DroneParticleManager.ExplosionParticle(
            center.x,
            center.y + 0.2,
            center.z,
            0.0,
            0.0,
            0.0,
            profile.flamingo() ? 20.0F : 9.0F,
            0.08F,
            0.58F,
            0.0F,
            1.0F,
            0.82F,
            0.52F,
            0.0F,
            0.0F,
            0,
            5,
            0.0F,
            1.0F,
            false,
            false,
            DroneParticleManager.ParticleOrientation.BILLBOARD,
            DroneParticleManager.BlendMode.ADDITIVE,
            TEX_FLASH_FLARE,
            null,
            1,
            0.0F,
            0.0F,
            0.0F,
            5
         );
         flareShrink.litFactor = 0.0F;
         appendParticle(particles, flareShrink);
         DroneParticleManager.ExplosionParticle flareLinger = new DroneParticleManager.ExplosionParticle(
            center.x,
            center.y + 0.1,
            center.z,
            0.0,
            0.0,
            0.0,
            3.0F,
            0.15F,
            0.06F,
            0.001F,
            0.92F,
            0.68F,
            0.38F,
            0.0F,
            0.0F,
            0,
            12,
            0.0F,
            1.0F,
            false,
            false,
            DroneParticleManager.ParticleOrientation.BILLBOARD,
            DroneParticleManager.BlendMode.ADDITIVE,
            TEX_FLASH_FLARE,
            null,
            1,
            0.0F,
            0.0F,
            0.0F,
            5
         );
         flareLinger.litFactor = 0.0F;
         appendParticle(particles, flareLinger);
         if (!airburst) {
            DroneParticleManager.ExplosionParticle disc = new DroneParticleManager.ExplosionParticle(
               center.x,
               center.y + 0.05,
               center.z,
               0.0,
               0.0,
               0.0,
               profile.flamingo() ? 22.0F : 10.0F,
               0.01F,
               0.32F,
               0.0F,
               0.95F,
               0.72F,
               0.42F,
               0.0F,
               0.0F,
               0,
               4,
               0.0F,
               1.0F,
               false,
               false,
               DroneParticleManager.ParticleOrientation.GROUND_ALIGNED,
               DroneParticleManager.BlendMode.ADDITIVE,
               TEX_FLASH_FLARE,
               null,
               1,
               (float)normal.x,
               (float)normal.y,
               (float)normal.z,
               4
            );
            disc.litFactor = 0.0F;
            appendParticle(particles, disc);
         }

         DroneParticleManager.ExplosionParticle flashL = new DroneParticleManager.ExplosionParticle(
            center.x,
            center.y + 0.4,
            center.z,
            0.0,
            0.0,
            0.0,
            profile.flamingo() ? 21.0F : 10.0F,
            0.1F,
            0.26F,
            0.0F,
            1.0F,
            0.78F,
            0.46F,
            0.0F,
            0.0F,
            0,
            3,
            0.0F,
            1.0F,
            false,
            false,
            DroneParticleManager.ParticleOrientation.BILLBOARD,
            DroneParticleManager.BlendMode.ADDITIVE,
            TEX_FLASH_64,
            null,
            1,
            0.0F,
            0.0F,
            0.0F,
            5
         );
         flashL.litFactor = 0.0F;
         appendParticle(particles, flashL);
         DroneParticleManager.ExplosionParticle flashM = new DroneParticleManager.ExplosionParticle(
            center.x,
            center.y + 0.4,
            center.z,
            0.0,
            0.0,
            0.0,
            profile.flamingo() ? 15.0F : 7.0F,
            0.1F,
            0.2F,
            0.0F,
            1.0F,
            0.78F,
            0.46F,
            0.0F,
            0.0F,
            0,
            3,
            0.0F,
            1.0F,
            false,
            false,
            DroneParticleManager.ParticleOrientation.BILLBOARD,
            DroneParticleManager.BlendMode.ADDITIVE,
            TEX_FLASH_64,
            null,
            1,
            0.0F,
            0.0F,
            0.0F,
            5
         );
         flashM.litFactor = 0.0F;
         appendParticle(particles, flashM);
         DroneParticleManager.ExplosionParticle farFlash = new DroneParticleManager.ExplosionParticle(
            center.x,
            center.y + 0.6,
            center.z,
            0.0,
            0.0,
            0.0,
            profile.flamingo() ? 23.0F : 11.0F,
            6.0F,
            0.1F,
            0.01F,
            1.0F,
            0.8F,
            0.52F,
            0.0F,
            0.0F,
            0,
            4,
            0.0F,
            1.0F,
            false,
            false,
            DroneParticleManager.ParticleOrientation.BILLBOARD,
            DroneParticleManager.BlendMode.ADDITIVE,
            TEX_FLASH_64,
            null,
            1,
            0.0F,
            0.0F,
            0.0F,
            5
         );
         farFlash.litFactor = 0.0F;
         appendParticle(particles, farFlash);

         for (int k = 0; k < qualityCount(profile.flamingo() ? 22 : 14, density); k++) {
            double theta = RANDOM.nextDouble() * Math.PI * 2.0;
            double spreadR = 0.2 + RANDOM.nextDouble() * 1.5;
            double sx = Math.cos(theta) * spreadR;
            double sz = Math.sin(theta) * spreadR;
            double sy = 1.2 + RANDOM.nextDouble() * 2.2;
            ResourceLocation sparkTex = TEX_BANG_FRAMES[RANDOM.nextInt(TEX_BANG_FRAMES.length)];
            DroneParticleManager.ExplosionParticle fSpark = new DroneParticleManager.ExplosionParticle(
               center.x + sx * 0.1,
               center.y + 0.2,
               center.z + sz * 0.1,
               sx * 0.22,
               sy,
               sz * 0.22,
               0.95F,
               0.001F,
               1.0F,
               0.0F,
               1.0F,
               0.98F,
               0.9F,
               RANDOM.nextFloat() * 6.28F,
               (RANDOM.nextFloat() - 0.5F) * 0.2F,
               0,
               8,
               0.035F,
               0.94F,
               false,
               false,
               DroneParticleManager.ParticleOrientation.BILLBOARD,
               DroneParticleManager.BlendMode.ADDITIVE,
               sparkTex,
               null,
               1,
               0.0F,
               0.0F,
               0.0F,
               5
            );
            fSpark.litFactor = 0.0F;
            appendParticle(particles, fSpark);
         }

         DroneParticleManager.ExplosionParticle coreBurst = new DroneParticleManager.ExplosionParticle(
            center.x,
            center.y + 0.3,
            center.z,
            0.0,
            0.0,
            0.0,
            0.08F,
            5.5F,
            1.0F,
            0.0F,
            1.0F,
            0.95F,
            0.85F,
            0.0F,
            0.0F,
            0,
            5,
            0.0F,
            1.0F,
            false,
            false,
            DroneParticleManager.ParticleOrientation.BILLBOARD,
            DroneParticleManager.BlendMode.ADDITIVE,
            TEX_FLASH_BRIGHT,
            null,
            1,
            0.0F,
            0.0F,
            0.0F,
            5
         );
         coreBurst.litFactor = 0.0F;
         appendParticle(particles, coreBurst);
      } else {
         int petals = qualityCount(Math.max(4, Math.round(5.0F + profile.visualScale())), density);

         for (int i = 0; i < petals; i++) {
            double angle = i * Math.PI * 2.0 / petals + (RANDOM.nextDouble() - 0.5) * 0.28;
            double vertical = (RANDOM.nextDouble() - 0.35) * 0.55;
            Vec3 direction = new Vec3(Math.cos(angle), vertical, Math.sin(angle)).normalize();
            double distance = (0.1 + RANDOM.nextDouble() * 0.48) * Math.min(2.4, profile.visualScale() * 0.55);
            Vec3 position = center.add(direction.scale(distance)).add(normal.scale(0.18));
            DroneParticleManager.ExplosionParticle flash = new DroneParticleManager.ExplosionParticle(
               position.x,
               position.y,
               position.z,
               direction.x * 0.12,
               0.04 + Math.abs(direction.y) * 0.08,
               direction.z * 0.12,
               0.18F + profile.visualScale() * 0.035F,
               (1.25F + RANDOM.nextFloat() * 0.85F) * profile.visualScale(),
               0.55F + RANDOM.nextFloat() * 0.25F,
               0.0F,
               1.0F,
               0.78F + RANDOM.nextFloat() * 0.18F,
               0.42F,
               RANDOM.nextFloat() * 6.28F,
               (RANDOM.nextFloat() - 0.5F) * 0.12F,
               i % 3 == 0 ? 1 : 0,
               4 + RANDOM.nextInt(4),
               -0.002F,
               0.94F,
               false,
               false,
               DroneParticleManager.ParticleOrientation.BILLBOARD,
               DroneParticleManager.BlendMode.ADDITIVE,
               TEX_FLASH_64,
               null,
               1,
               0.0F,
               0.0F,
               0.0F,
               5
            );
            flash.scaleGamma = 0.78F;
            flash.alphaGamma = 1.45F;
            flash.toRed = 0.95F;
            flash.toGreen = 0.2F;
            flash.toBlue = 0.025F;
            flash.litFactor = 0.0F;
            appendParticle(particles, flash);
         }

         DroneParticleManager.ExplosionParticle core = new DroneParticleManager.ExplosionParticle(
            center.x + normal.x * 0.26,
            center.y + normal.y * 0.26 + 0.08,
            center.z + normal.z * 0.26,
            0.0,
            0.06,
            0.0,
            0.28F * profile.visualScale(),
            1.65F * profile.visualScale(),
            0.88F,
            0.0F,
            1.0F,
            0.91F,
            0.7F,
            0.0F,
            0.0F,
            0,
            5,
            0.0F,
            0.9F,
            false,
            false,
            DroneParticleManager.ParticleOrientation.BILLBOARD,
            DroneParticleManager.BlendMode.ADDITIVE,
            TEX_FLASH_BRIGHT,
            null,
            1,
            0.0F,
            0.0F,
            0.0F,
            5
         );
         core.scaleGamma = 0.72F;
         core.alphaGamma = 1.55F;
         core.toRed = 0.92F;
         core.toGreen = 0.18F;
         core.toBlue = 0.02F;
         core.litFactor = 0.0F;
         appendParticle(particles, core);
      }
   }

   private static void spawnFireShell(
      List<DroneParticleManager.ExplosionParticle> particles,
      Vec3 center,
      Vec3 normal,
      boolean airburst,
      DroneParticleManager.ExplosionVisualProfile profile,
      float density
   ) {
      int count = qualityCount(profile.fireParticles(), density);
      float scale = profile.visualScale();
      double heavyExpansion = profile.heavy() ? Math.max(0.8, (double)(scale / visualScaleForCharge(100.0F))) : 1.0;

      for (int i = 0; i < count; i++) {
         double theta = RANDOM.nextDouble() * Math.PI * 2.0;
         double z = RANDOM.nextDouble() * 2.0 - 1.0;
         double planar = Math.sqrt(Math.max(0.0, 1.0 - z * z));
         double dx = planar * Math.cos(theta);
         double dy = z;
         double dz = planar * Math.sin(theta);
         if (!airburst && z < 0.0) {
            dy = -z * 0.3 + 0.12;
         }

         double length = Math.max(1.0E-5, Math.sqrt(dx * dx + dy * dy + dz * dz));
         dx /= length;
         dy /= length;
         dz /= length;
         double distance = profile.heavy()
            ? (0.5 + RANDOM.nextDouble() * 3.0) * heavyExpansion
            : (0.1 + RANDOM.nextDouble() * 0.55) * Math.min(3.0, scale * 0.55);
         Vec3 position = center.add(new Vec3(dx, dy, dz).scale(distance)).add(normal.scale(0.12));
         double speed = profile.heavy()
            ? (0.25 + RANDOM.nextDouble() * 0.55) * heavyExpansion
            : (0.35 + RANDOM.nextDouble() * 1.35) * Math.min(4.5, Math.max(0.8, scale * 0.9));
         Vec3 velocity = profile.heavy()
            ? new Vec3(dx * 0.45, dy * 0.45 + 0.3, dz * 0.45).scale(speed).add(normal.scale(0.12))
            : new Vec3(dx, dy + 0.2, dz).scale(speed).add(normal.scale(0.16));
         float fireG = profile.heavy() ? 0.54F + RANDOM.nextFloat() * 0.24F : 0.34F + RANDOM.nextFloat() * 0.46F;
         float fireB = profile.heavy() ? 0.12F + RANDOM.nextFloat() * 0.18F : 0.025F + RANDOM.nextFloat() * 0.1F;
         DroneParticleManager.ExplosionParticle fire = new DroneParticleManager.ExplosionParticle(
            position.x,
            position.y,
            position.z,
            velocity.x,
            velocity.y,
            velocity.z,
            profile.heavy() ? (0.58F + RANDOM.nextFloat() * 0.3F) * scale : 0.18F + RANDOM.nextFloat() * 0.22F + scale * 0.035F,
            profile.heavy() ? (1.25F + RANDOM.nextFloat() * 0.45F) * scale : Math.min(7.0F, 0.8F + scale * 0.42F + RANDOM.nextFloat() * 0.65F),
            0.72F + RANDOM.nextFloat() * 0.25F,
            0.0F,
            1.0F,
            fireG,
            fireB,
            RANDOM.nextFloat() * 6.28F,
            (RANDOM.nextFloat() - 0.5F) * 0.18F,
            0,
            profile.flamingo() ? 42 + RANDOM.nextInt(26) : (profile.heavy() ? 26 + RANDOM.nextInt(16) : 9 + RANDOM.nextInt(13)),
            -0.006F,
            0.93F,
            false,
            false,
            DroneParticleManager.ParticleOrientation.BILLBOARD,
            DroneParticleManager.BlendMode.ADDITIVE,
            null,
            TEX_FIRE_FRAMES,
            2,
            0.0F,
            0.0F,
            0.0F,
            5
         );
         fire.scaleGamma = 0.8F;
         fire.alphaGamma = 1.18F;
         fire.toRed = profile.heavy() ? 0.28F : 0.88F;
         fire.toGreen = profile.heavy() ? 0.26F : 0.08F;
         fire.toBlue = profile.heavy() ? 0.24F : 0.012F;
         fire.litFactor = profile.heavy() ? 0.08F : 0.22F;
         fire.emitsSmoke = !profile.heavy() || i % 6 == 0;
         if (profile.heavy()) {
            fire.smokeEmissionIntervalTicks = 10;
         }

         appendParticle(particles, fire);
      }

      if (profile.heavy()) {
         for (int k = 0; !airburst && k < (profile.flamingo() ? 12 : 8); k++) {
            double thetax = RANDOM.nextDouble() * Math.PI * 2.0;
            double dist = 0.1 + RANDOM.nextDouble() * 1.2;
            double fx = Math.cos(thetax) * dist;
            double fz = Math.sin(thetax) * dist;
            DroneParticleManager.ExplosionParticle craterFire = new DroneParticleManager.ExplosionParticle(
               center.x + fx,
               center.y + 0.1,
               center.z + fz,
               (RANDOM.nextDouble() - 0.5) * 0.04,
               0.08 + RANDOM.nextDouble() * 0.12,
               (RANDOM.nextDouble() - 0.5) * 0.04,
               profile.flamingo() ? 2.5F + RANDOM.nextFloat() : 1.4F + RANDOM.nextFloat() * 0.5F,
               profile.flamingo() ? 0.45F : 0.25F,
               0.9F,
               0.0F,
               0.95F,
               0.9F,
               0.78F,
               RANDOM.nextFloat() * 6.28F,
               (RANDOM.nextFloat() - 0.5F) * 0.1F,
               0,
               profile.flamingo() ? 480 + RANDOM.nextInt(160) : 220 + RANDOM.nextInt(100),
               -0.005F,
               0.95F,
               true,
               true,
               DroneParticleManager.ParticleOrientation.BILLBOARD,
               DroneParticleManager.BlendMode.ADDITIVE,
               null,
               TEX_FIRE_FRAMES,
               3,
               0.0F,
               0.0F,
               0.0F,
               5
            );
            craterFire.toRed = 0.25F;
            craterFire.toGreen = 0.23F;
            craterFire.toBlue = 0.21F;
            craterFire.litFactor = 0.08F;
            craterFire.smokeEmissionIntervalTicks = 20;
            appendParticle(particles, craterFire);
         }

         for (int j = 0; j < 5; j++) {
            double angle = RANDOM.nextDouble() * Math.PI * 2.0;
            double radVel = 0.15 + RANDOM.nextDouble() * 0.4;
            double upVel = 0.5 + RANDOM.nextDouble() * 0.7;
            DroneParticleManager.ExplosionParticle clump = new DroneParticleManager.ExplosionParticle(
               center.x + normal.x * 0.12,
               center.y + normal.y * 0.12 + 0.1,
               center.z + normal.z * 0.12,
               Math.cos(angle) * radVel,
               upVel,
               Math.sin(angle) * radVel,
               0.8F,
               0.1F,
               0.9F,
               0.0F,
               0.95F,
               0.88F,
               0.72F,
               RANDOM.nextFloat() * 6.28F,
               (RANDOM.nextFloat() - 0.5F) * 0.15F,
               0,
               70 + RANDOM.nextInt(50),
               0.035F,
               0.965F,
               true,
               true,
               DroneParticleManager.ParticleOrientation.BILLBOARD,
               DroneParticleManager.BlendMode.ADDITIVE,
               null,
               TEX_FIRE_FRAMES,
               3,
               0.0F,
               0.0F,
               0.0F,
               5
            );
            clump.toRed = 0.25F;
            clump.toGreen = 0.23F;
            clump.toBlue = 0.21F;
            clump.litFactor = 0.08F;
            clump.smokeEmissionIntervalTicks = 12;
            appendParticle(particles, clump);
         }
      }
   }

   private static void spawnFragmentedFireball(
      List<DroneParticleManager.ExplosionParticle> particles,
      Vec3 center,
      Vec3 normal,
      boolean airburst,
      DroneParticleManager.ExplosionVisualProfile profile,
      float density
   ) {
      if (profile.heavy()) {
         boolean flamingo = profile.flamingo();
         float size = profile.visualScale();
         int hotCount = qualityCount(flamingo ? 68 : 32, density);
         int fragmentCount = qualityCount(flamingo ? 42 : 22, density);
         int streamerCount = qualityCount(flamingo ? 20 : 11, density);

         for (int i = 0; i < hotCount; i++) {
            double azimuth = RANDOM.nextDouble() * Math.PI * 2.0;
            double height = airburst ? RANDOM.nextDouble() * 2.0 - 1.0 : 0.15 + RANDOM.nextDouble() * 0.9;
            Vec3 direction = new Vec3(Math.cos(azimuth), height, Math.sin(azimuth)).normalize();
            Vec3 start = center.add(direction.scale(RANDOM.nextDouble() * size * 1.2)).add(normal.scale(0.15));
            Vec3 motion = direction.scale((0.15 + RANDOM.nextDouble() * 0.42) * size * 0.42).add(0.0, 0.1 + RANDOM.nextDouble() * 0.15, 0.0);
            DroneParticleManager.ExplosionParticle pocket = new DroneParticleManager.ExplosionParticle(
               start.x,
               start.y,
               start.z,
               motion.x,
               motion.y,
               motion.z,
               (0.38F + RANDOM.nextFloat() * 0.24F) * size,
               (1.15F + RANDOM.nextFloat() * 0.65F) * size,
               0.5F + RANDOM.nextFloat() * 0.22F,
               0.0F,
               1.0F,
               0.58F + RANDOM.nextFloat() * 0.22F,
               0.24F + RANDOM.nextFloat() * 0.13F,
               RANDOM.nextFloat() * 6.28F,
               (RANDOM.nextFloat() - 0.5F) * 0.1F,
               0,
               13 + RANDOM.nextInt(13),
               -0.003F,
               0.94F,
               false,
               false,
               DroneParticleManager.ParticleOrientation.BILLBOARD,
               DroneParticleManager.BlendMode.ADDITIVE,
               TEX_HOT_CLUSTERS[RANDOM.nextInt(TEX_HOT_CLUSTERS.length)],
               null,
               1,
               0.0F,
               0.0F,
               0.0F,
               4
            );
            pocket.delayTicks = RANDOM.nextInt(5);
            pocket.fadeInTicks = 2;
            pocket.toRed = 0.5F;
            pocket.toGreen = 0.34F;
            pocket.toBlue = 0.27F;
            pocket.litFactor = 0.06F;
            appendParticle(particles, pocket);
         }

         for (int i = 0; i < fragmentCount; i++) {
            double azimuth = RANDOM.nextDouble() * Math.PI * 2.0;
            double rise = airburst ? RANDOM.nextDouble() * 1.8 - 0.9 : 0.25 + RANDOM.nextDouble() * 0.85;
            Vec3 direction = new Vec3(Math.cos(azimuth), rise, Math.sin(azimuth)).normalize();
            Vec3 start = center.add(direction.scale(RANDOM.nextDouble() * size * 0.9));
            Vec3 motion = direction.scale((0.25 + RANDOM.nextDouble() * 0.55) * size * 0.38);
            DroneParticleManager.ExplosionParticle ejecta = new DroneParticleManager.ExplosionParticle(
               start.x,
               start.y,
               start.z,
               motion.x,
               motion.y,
               motion.z,
               (0.65F + RANDOM.nextFloat() * 0.25F) * size,
               (1.55F + RANDOM.nextFloat() * 0.75F) * size,
               0.72F,
               0.0F,
               0.96F,
               0.75F,
               0.55F,
               RANDOM.nextFloat() * 6.28F,
               (RANDOM.nextFloat() - 0.5F) * 0.16F,
               0,
               16 + RANDOM.nextInt(14),
               0.012F,
               0.95F,
               false,
               false,
               DroneParticleManager.ParticleOrientation.BILLBOARD,
               DroneParticleManager.BlendMode.ALPHA,
               i % 3 == 0 ? TEX_BLAST_FRAGMENTS[RANDOM.nextInt(TEX_BLAST_FRAGMENTS.length)] : TEX_CHURNING_SMOKE,
               null,
               1,
               0.0F,
               0.0F,
               0.0F,
               3
            );
            ejecta.delayTicks = RANDOM.nextInt(4);
            ejecta.toRed = 0.32F;
            ejecta.toGreen = 0.3F;
            ejecta.toBlue = 0.28F;
            ejecta.litFactor = 0.15F;
            appendParticle(particles, ejecta);
         }

         for (int i = 0; i < streamerCount; i++) {
            double azimuth = RANDOM.nextDouble() * Math.PI * 2.0;
            Vec3 direction = new Vec3(Math.cos(azimuth), 0.25 + RANDOM.nextDouble(), Math.sin(azimuth)).normalize();
            Vec3 motion = direction.scale((0.55 + RANDOM.nextDouble() * 0.75) * size * 0.52);
            DroneParticleManager.ExplosionParticle streamer = new DroneParticleManager.ExplosionParticle(
               center.x,
               center.y + 0.3,
               center.z,
               motion.x,
               motion.y,
               motion.z,
               size * (flamingo ? 3.5F : 2.5F),
               size * (flamingo ? 4.2F : 3.0F),
               0.62F,
               0.0F,
               1.0F,
               0.75F,
               0.43F,
               RANDOM.nextFloat() * 6.28F,
               0.0F,
               0,
               12 + RANDOM.nextInt(11),
               0.035F,
               0.96F,
               false,
               false,
               DroneParticleManager.ParticleOrientation.MOTION,
               DroneParticleManager.BlendMode.ADDITIVE,
               null,
               TEX_STREAMER_FRAMES,
               2,
               0.0F,
               0.0F,
               0.0F,
               5
            );
            streamer.delayTicks = RANDOM.nextInt(3);
            streamer.litFactor = 0.0F;
            appendParticle(particles, streamer);
         }
      }
   }

   private static void spawnSmokeCloud(
      List<DroneParticleManager.ExplosionParticle> particles,
      Vec3 center,
      Vec3 normal,
      boolean airburst,
      DroneParticleManager.ExplosionVisualProfile profile,
      float density
   ) {
      int count = qualityCount(profile.smokeParticles(), density);
      float scale = Math.min(4.8F, profile.visualScale());
      float plumeScale = profile.flamingo() ? 2.0F : 1.0F;
      int plumeLifetime = profile.flamingo() ? 480 : 0;
      boolean heavyGrounded = profile.heavy() && !airburst;
      if (!heavyGrounded) {
         for (int i = 0; i < count; i++) {
            double angle = RANDOM.nextDouble() * Math.PI * 2.0;
            double radialDistance;
            double height;
            if (heavyGrounded) {
               int phase = i % 3;
               if (phase == 0) {
                  radialDistance = RANDOM.nextDouble() * 1.2 * Math.min(2.5, (double)scale);
                  height = 0.18 + RANDOM.nextDouble() * 0.85;
               } else if (phase == 1) {
                  radialDistance = (0.8 + RANDOM.nextDouble() * 2.2) * Math.min(2.4, scale * 0.55);
                  height = 1.4 + RANDOM.nextDouble() * 2.1;
               } else {
                  radialDistance = (0.35 + RANDOM.nextDouble() * 1.1) * Math.min(2.0, scale * 0.5);
                  height = 0.35 + RANDOM.nextDouble() * 1.2;
               }
            } else if (airburst) {
               radialDistance = RANDOM.nextDouble() * (profile.flamingo() ? 3.0 : 2.0) * scale;
               height = (RANDOM.nextDouble() - 0.5) * (profile.flamingo() ? 3.0 : 2.0) * scale;
            } else {
               radialDistance = RANDOM.nextDouble() * 1.2 * scale;
               height = 0.12 + RANDOM.nextDouble() * 0.75 * scale;
            }

            double cos = Math.cos(angle);
            double sin = Math.sin(angle);
            Vec3 position = center.add(new Vec3(cos * radialDistance, height, sin * radialDistance));
            double radialSpeed = (0.035 + RANDOM.nextDouble() * (heavyGrounded ? 0.22 : 0.11)) * scale;
            double rise = heavyGrounded ? 0.16 + RANDOM.nextDouble() * 0.42 : 0.07 + RANDOM.nextDouble() * 0.18;
            double driftX = (RANDOM.nextDouble() - 0.5) * 0.012 * scale;
            double driftZ = (RANDOM.nextDouble() - 0.5) * 0.012 * scale;
            Vec3 velocity = new Vec3(cos * radialSpeed + driftX, rise, sin * radialSpeed + driftZ);
            float[] sootColor = SOOT_PALETTE[RANDOM.nextInt(SOOT_PALETTE.length)];
            float soot = 0.11F + RANDOM.nextFloat() * 0.16F;
            int lifetime = profile.heavy() ? (profile.flamingo() ? 600 : 300) + RANDOM.nextInt(profile.flamingo() ? 240 : 150) : 74 + RANDOM.nextInt(95);
            DroneParticleManager.ExplosionParticle smoke = new DroneParticleManager.ExplosionParticle(
               position.x,
               position.y,
               position.z,
               velocity.x,
               velocity.y,
               velocity.z,
               profile.heavy() ? (2.5F + RANDOM.nextFloat() * 1.5F) * (profile.flamingo() ? 2.0F : 1.0F) : 0.85F + RANDOM.nextFloat() * 0.7F,
               profile.heavy()
                  ? (10.0F + RANDOM.nextFloat() * 7.0F) * (profile.flamingo() ? 2.0F : 1.0F)
                  : Math.min(26.0F, (4.0F + RANDOM.nextFloat() * 4.2F) * Math.max(1.0F, scale * 0.95F)),
               profile.heavy() ? 0.65F + RANDOM.nextFloat() * 0.18F : 0.3F + RANDOM.nextFloat() * 0.3F,
               0.0F,
               profile.heavy() ? sootColor[0] : soot,
               profile.heavy() ? sootColor[1] : soot * 0.96F,
               profile.heavy() ? sootColor[2] : soot * 0.9F,
               RANDOM.nextFloat() * 6.28F,
               (RANDOM.nextFloat() - 0.5F) * 0.035F,
               0,
               lifetime,
               heavyGrounded ? -0.0042F : -0.002F,
               0.988F,
               false,
               false,
               DroneParticleManager.ParticleOrientation.BILLBOARD,
               DroneParticleManager.BlendMode.ALPHA,
               TEX_SMOKE_CLUSTERS[RANDOM.nextInt(TEX_SMOKE_CLUSTERS.length)],
               null,
               1,
               0.0F,
               0.0F,
               0.0F,
               3
            );
            smoke.scaleGamma = 0.78F;
            smoke.alphaGamma = profile.heavy() ? 1.75F : 1.22F;
            smoke.fadeInTicks = 6;
            smoke.litFactor = 0.16F;
            smoke.toRed = (profile.heavy() ? sootColor[0] : soot) * 0.72F;
            smoke.toGreen = (profile.heavy() ? sootColor[1] : soot) * 0.7F;
            smoke.toBlue = (profile.heavy() ? sootColor[2] : soot) * 0.68F;
            appendParticle(particles, smoke);
         }
      } else {
         int capCount = Math.round(count * 0.4F);

         for (int i = 0; i < capCount; i++) {
            double angle = RANDOM.nextDouble() * Math.PI * 2.0;
            double radDist = (1.5 + RANDOM.nextDouble() * 7.5) * plumeScale;
            double height = (3.0 + RANDOM.nextDouble() * 5.5) * plumeScale;
            double cos = Math.cos(angle);
            double sin = Math.sin(angle);
            double radSpeed = (0.09 + RANDOM.nextDouble() * 0.16) * plumeScale;
            double rise = (0.36 + RANDOM.nextDouble() * 0.36) * plumeScale;
            double driftX = (RANDOM.nextDouble() - 0.5) * 0.015;
            double driftZ = (RANDOM.nextDouble() - 0.5) * 0.015;
            float[] col = SOOT_PALETTE[RANDOM.nextInt(SOOT_PALETTE.length)];
            ResourceLocation tex = RANDOM.nextBoolean()
               ? TEX_BIG_SMOKE[RANDOM.nextInt(TEX_BIG_SMOKE.length)]
               : TEX_SMOKE_CLUSTERS[RANDOM.nextInt(TEX_SMOKE_CLUSTERS.length)];
            DroneParticleManager.ExplosionParticle smoke = new DroneParticleManager.ExplosionParticle(
               center.x + cos * radDist,
               center.y + height,
               center.z + sin * radDist,
               cos * radSpeed + driftX,
               rise,
               sin * radSpeed + driftZ,
               (5.0F + RANDOM.nextFloat() * 2.5F) * plumeScale,
               (24.0F + RANDOM.nextFloat() * 8.0F) * plumeScale,
               0.7F + RANDOM.nextFloat() * 0.16F,
               0.0F,
               col[0],
               col[1],
               col[2],
               RANDOM.nextFloat() * 6.28F,
               (RANDOM.nextFloat() - 0.5F) * 0.025F,
               0,
               280 + plumeLifetime + RANDOM.nextInt(160),
               -0.0012F,
               0.982F,
               false,
               false,
               DroneParticleManager.ParticleOrientation.BILLBOARD,
               DroneParticleManager.BlendMode.ALPHA,
               tex,
               null,
               1,
               0.0F,
               0.0F,
               0.0F,
               3
            );
            smoke.scaleGamma = 0.75F;
            smoke.alphaGamma = 1.8F;
            smoke.fadeInTicks = 9;
            smoke.delayTicks = 3 + RANDOM.nextInt(6);
            smoke.litFactor = 0.18F;
            smoke.toRed = col[0] * 0.85F;
            smoke.toGreen = col[1] * 0.85F;
            smoke.toBlue = col[2] * 0.85F;
            appendParticle(particles, smoke);
         }

         int stemCount = Math.round(count * 0.25F);

         for (int i = 0; i < stemCount; i++) {
            double angle = RANDOM.nextDouble() * Math.PI * 2.0;
            double radDist = RANDOM.nextDouble() * 1.4 * plumeScale;
            double height = (0.2 + RANDOM.nextDouble() * 4.0) * plumeScale;
            double cos = Math.cos(angle);
            double sin = Math.sin(angle);
            double radSpeed = (0.03 + RANDOM.nextDouble() * 0.06) * plumeScale;
            double rise = (0.48 + RANDOM.nextDouble() * 0.42) * plumeScale;
            float[] col = SOOT_PALETTE[RANDOM.nextInt(SOOT_PALETTE.length)];
            ResourceLocation tex = TEX_BIG_SMOKE[RANDOM.nextInt(TEX_BIG_SMOKE.length)];
            DroneParticleManager.ExplosionParticle stem = new DroneParticleManager.ExplosionParticle(
               center.x + cos * radDist,
               center.y + height,
               center.z + sin * radDist,
               cos * radSpeed,
               rise,
               sin * radSpeed,
               (2.6F + RANDOM.nextFloat() * 1.2F) * plumeScale,
               (6.0F + RANDOM.nextFloat() * 5.0F) * plumeScale,
               0.7F + RANDOM.nextFloat() * 0.15F,
               0.0F,
               col[0],
               col[1],
               col[2],
               RANDOM.nextFloat() * 6.28F,
               (RANDOM.nextFloat() - 0.5F) * 0.02F,
               0,
               300 + plumeLifetime + RANDOM.nextInt(180),
               -0.0014F,
               0.983F,
               false,
               false,
               DroneParticleManager.ParticleOrientation.BILLBOARD,
               DroneParticleManager.BlendMode.ALPHA,
               tex,
               null,
               1,
               0.0F,
               0.0F,
               0.0F,
               3
            );
            stem.scaleGamma = 0.8F;
            stem.alphaGamma = 1.75F;
            stem.fadeInTicks = 7;
            stem.delayTicks = 2 + RANDOM.nextInt(5);
            stem.litFactor = 0.18F;
            stem.toRed = col[0] * 0.8F;
            stem.toGreen = col[1] * 0.8F;
            stem.toBlue = col[2] * 0.8F;
            appendParticle(particles, stem);
         }

         int discCount = Math.round(count * 0.35F);

         for (int i = 0; i < discCount; i++) {
            double angle = RANDOM.nextDouble() * Math.PI * 2.0;
            double radDist = (2.0 + RANDOM.nextDouble() * 7.0) * plumeScale;
            double height = 0.06 + RANDOM.nextDouble() * 0.18;
            double cos = Math.cos(angle);
            double sin = Math.sin(angle);
            double radSpeed = (0.34 + RANDOM.nextDouble() * 0.44) * plumeScale;
            double rise = 0.02 + RANDOM.nextDouble() * 0.08;
            float[] col = SOOT_PALETTE[RANDOM.nextInt(SOOT_PALETTE.length)];
            ResourceLocation tex = i % 3 == 0
               ? TEX_CHURNING_SMOKE
               : (i % 2 == 0 ? TEX_BIG_SMOKE[RANDOM.nextInt(TEX_BIG_SMOKE.length)] : TEX_ALT_SMOKE[RANDOM.nextInt(TEX_ALT_SMOKE.length)]);
            DroneParticleManager.ExplosionParticle groundRing = new DroneParticleManager.ExplosionParticle(
               center.x + cos * radDist,
               center.y + height,
               center.z + sin * radDist,
               cos * radSpeed,
               rise,
               sin * radSpeed,
               (2.5F + RANDOM.nextFloat() * 1.5F) * plumeScale,
               (8.0F + RANDOM.nextFloat() * 6.0F) * plumeScale,
               0.55F + RANDOM.nextFloat() * 0.17F,
               0.0F,
               col[0],
               col[1],
               col[2],
               RANDOM.nextFloat() * 6.28F,
               (RANDOM.nextFloat() - 0.5F) * 0.03F,
               0,
               160 + plumeLifetime / 3 + RANDOM.nextInt(100),
               -8.0E-4F,
               0.973F,
               false,
               false,
               DroneParticleManager.ParticleOrientation.BILLBOARD,
               DroneParticleManager.BlendMode.ALPHA,
               tex,
               null,
               1,
               0.0F,
               0.0F,
               0.0F,
               3
            );
            groundRing.scaleGamma = 0.72F;
            groundRing.alphaGamma = 1.55F;
            groundRing.fadeInTicks = 6;
            groundRing.delayTicks = RANDOM.nextInt(4);
            groundRing.litFactor = 0.16F;
            appendParticle(particles, groundRing);
         }

         for (int k = 0; k < (profile.flamingo() ? 22 : 12); k++) {
            double angle = RANDOM.nextDouble() * Math.PI * 2.0;
            double dist = RANDOM.nextDouble() * 0.9;
            float[] col = SOOT_PALETTE[6];
            ResourceLocation tex = TEX_SMOKE_CLUSTERS[RANDOM.nextInt(TEX_SMOKE_CLUSTERS.length)];
            DroneParticleManager.ExplosionParticle smolder = new DroneParticleManager.ExplosionParticle(
               center.x + Math.cos(angle) * dist,
               center.y + 0.1,
               center.z + Math.sin(angle) * dist,
               (RANDOM.nextDouble() - 0.5) * 0.03,
               0.04 + RANDOM.nextDouble() * 0.06,
               (RANDOM.nextDouble() - 0.5) * 0.03,
               (1.4F + RANDOM.nextFloat() * 0.5F) * plumeScale,
               (3.5F + RANDOM.nextFloat() * 1.8F) * plumeScale,
               0.85F,
               0.001F,
               col[0],
               col[1],
               col[2],
               RANDOM.nextFloat() * 6.28F,
               (RANDOM.nextFloat() - 0.5F) * 0.02F,
               0,
               300 + plumeLifetime + RANDOM.nextInt(160),
               -0.0012F,
               0.988F,
               false,
               false,
               DroneParticleManager.ParticleOrientation.BILLBOARD,
               DroneParticleManager.BlendMode.ALPHA,
               tex,
               null,
               1,
               0.0F,
               0.0F,
               0.0F,
               3
            );
            smolder.scaleGamma = 0.78F;
            smolder.alphaGamma = 1.65F;
            smolder.fadeInTicks = 5;
            smolder.delayTicks = 8 + RANDOM.nextInt(7);
            smolder.litFactor = 0.12F;
            appendParticle(particles, smolder);
         }
      }
   }

   private static void spawnGroundDust(
      List<DroneParticleManager.ExplosionParticle> particles,
      Vec3 center,
      Vec3 normal,
      boolean airburst,
      byte materialType,
      DroneParticleManager.ExplosionVisualProfile profile,
      float density
   ) {
      if (!airburst) {
         int count = qualityCount(profile.dustParticles(), density);
         DroneParticleManager.MaterialPalette palette = paletteFor(materialType);
         float scale = Math.min(4.0F, profile.visualScale());
         float blastScale = profile.flamingo() ? 2.0F : 1.0F;
         if (profile.heavy()) {
            int heavyCount = Math.max(70, qualityCount(profile.dustParticles(), density));

            for (int i = 0; i < heavyCount; i++) {
               double angle = RANDOM.nextDouble() * Math.PI * 2.0;
               double dist = (1.0 + RANDOM.nextDouble() * 5.0) * blastScale;
               double cos = Math.cos(angle);
               double sin = Math.sin(angle);
               double speed = (0.34 + RANDOM.nextDouble() * 0.5) * blastScale;
               ResourceLocation tex = i % 2 == 0
                  ? TEX_BIG_SMOKE[RANDOM.nextInt(TEX_BIG_SMOKE.length)]
                  : TEX_SMOKE_CLUSTERS[RANDOM.nextInt(TEX_SMOKE_CLUSTERS.length)];
               DroneParticleManager.ExplosionParticle dust = new DroneParticleManager.ExplosionParticle(
                  center.x + cos * dist,
                  center.y + 0.08 + RANDOM.nextDouble() * 0.2,
                  center.z + sin * dist,
                  cos * speed,
                  0.05 + RANDOM.nextDouble() * 0.12,
                  sin * speed,
                  (2.6F + RANDOM.nextFloat() * 1.0F) * blastScale,
                  (8.0F + RANDOM.nextFloat() * 5.0F) * blastScale,
                  0.42F + RANDOM.nextFloat() * 0.18F,
                  0.0F,
                  palette.dustRed(),
                  palette.dustGreen(),
                  palette.dustBlue(),
                  RANDOM.nextFloat() * 6.28F,
                  (RANDOM.nextFloat() - 0.5F) * 0.03F,
                  0,
                  (profile.flamingo() ? 220 : 120) + RANDOM.nextInt(profile.flamingo() ? 130 : 80),
                  -8.0E-4F,
                  0.973F,
                  false,
                  false,
                  DroneParticleManager.ParticleOrientation.BILLBOARD,
                  DroneParticleManager.BlendMode.ALPHA,
                  tex,
                  null,
                  1,
                  0.0F,
                  0.0F,
                  0.0F,
                  2
               );
               dust.scaleGamma = 0.74F;
               dust.alphaGamma = 1.25F;
               dust.toRed = palette.dustRed() * 0.78F;
               dust.toGreen = palette.dustGreen() * 0.78F;
               dust.toBlue = palette.dustBlue() * 0.78F;
               appendParticle(particles, dust);
            }
         } else {
            for (int i = 0; i < count; i++) {
               double angle = RANDOM.nextDouble() * Math.PI * 2.0;
               double distance = (0.18 + RANDOM.nextDouble() * 1.15) * scale;
               double cos = Math.cos(angle);
               double sin = Math.sin(angle);
               Vec3 position = center.add(new Vec3(cos * distance, 0.08 + RANDOM.nextDouble() * 0.28, sin * distance));
               double speed = (0.18 + RANDOM.nextDouble() * 0.62) * scale;
               DroneParticleManager.ExplosionParticle dust = new DroneParticleManager.ExplosionParticle(
                  position.x,
                  position.y,
                  position.z,
                  cos * speed,
                  0.015 + RANDOM.nextDouble() * 0.05,
                  sin * speed,
                  0.28F + RANDOM.nextFloat() * 0.38F,
                  Math.min(10.0F, (1.8F + RANDOM.nextFloat() * 2.2F) * Math.max(0.8F, scale * 0.65F)),
                  0.1F + RANDOM.nextFloat() * 0.16F,
                  0.0F,
                  palette.dustRed(),
                  palette.dustGreen(),
                  palette.dustBlue(),
                  RANDOM.nextFloat() * 6.28F,
                  (RANDOM.nextFloat() - 0.5F) * 0.025F,
                  0,
                  24 + RANDOM.nextInt(38),
                  -5.0E-4F,
                  0.968F,
                  false,
                  false,
                  DroneParticleManager.ParticleOrientation.BILLBOARD,
                  DroneParticleManager.BlendMode.ALPHA,
                  TEX_SMOKE_CLUSTERS[RANDOM.nextInt(TEX_SMOKE_CLUSTERS.length)],
                  null,
                  1,
                  0.0F,
                  0.0F,
                  0.0F,
                  2
               );
               dust.scaleGamma = 0.86F;
               dust.alphaGamma = 1.22F;
               dust.toRed = palette.dustRed() * 0.72F;
               dust.toGreen = palette.dustGreen() * 0.72F;
               dust.toBlue = palette.dustBlue() * 0.72F;
               appendParticle(particles, dust);
            }
         }
      }
   }

   private static void spawnDebris(
      List<DroneParticleManager.ExplosionParticle> particles,
      Vec3 center,
      Vec3 normal,
      byte materialType,
      DroneParticleManager.ExplosionVisualProfile profile,
      float density
   ) {
      int count = qualityCount(profile.debrisParticles(), density);
      DroneParticleManager.MaterialPalette palette = paletteFor(materialType);
      float scale = Math.min(3.0F, profile.visualScale());
      if (profile.heavy()) {
         int heavyCount = Math.max(45, qualityCount(profile.debrisParticles(), density));

         for (int i = 0; i < heavyCount; i++) {
            double angle = RANDOM.nextDouble() * Math.PI * 2.0;
            double speed = (0.2 + RANDOM.nextDouble() * 0.6) * (profile.flamingo() ? 1.35 : 1.0);
            double upVel = (0.8 + RANDOM.nextDouble() * 1.4) * (profile.flamingo() ? 1.25 : 1.0);
            Vec3 velocity = new Vec3(Math.cos(angle) * speed, upVel, Math.sin(angle) * speed).add(normal.scale(0.15));
            ResourceLocation texture = materialType == 4 ? TEX_SPLASH[RANDOM.nextInt(TEX_SPLASH.length)] : TEX_DEBRIS[RANDOM.nextInt(TEX_DEBRIS.length)];
            DroneParticleManager.ExplosionParticle debris = new DroneParticleManager.ExplosionParticle(
               center.x + normal.x * 0.15,
               center.y + normal.y * 0.15 + 0.12,
               center.z + normal.z * 0.15,
               velocity.x,
               velocity.y,
               velocity.z,
               0.6F + RANDOM.nextFloat() * 0.4F,
               1.4F + RANDOM.nextFloat() * 0.6F,
               0.88F,
               0.0F,
               palette.debrisRed(),
               palette.debrisGreen(),
               palette.debrisBlue(),
               RANDOM.nextFloat() * 6.28F,
               (RANDOM.nextFloat() - 0.5F) * 0.3F,
               0,
               55 + RANDOM.nextInt(35),
               0.055F,
               0.965F,
               true,
               false,
               DroneParticleManager.ParticleOrientation.BILLBOARD,
               DroneParticleManager.BlendMode.ALPHA,
               texture,
               null,
               1,
               0.0F,
               0.0F,
               0.0F,
               2
            );
            debris.scaleGamma = 0.88F;
            debris.alphaGamma = 1.15F;
            debris.toRed = palette.debrisRed() * 0.62F;
            debris.toGreen = palette.debrisGreen() * 0.62F;
            debris.toBlue = palette.debrisBlue() * 0.62F;
            appendParticle(particles, debris);
         }
      } else {
         for (int i = 0; i < count; i++) {
            double angle = RANDOM.nextDouble() * Math.PI * 2.0;
            double speed = (0.22 + RANDOM.nextDouble() * 0.72) * Math.max(0.7, scale * 0.65);
            Vec3 velocity = new Vec3(Math.cos(angle) * speed, (0.28 + RANDOM.nextDouble() * 0.95) * Math.max(0.55, scale * 0.55), Math.sin(angle) * speed)
               .add(normal.scale(0.12));
            ResourceLocation texture = materialType == 4 ? TEX_SPLASH[RANDOM.nextInt(TEX_SPLASH.length)] : TEX_DEBRIS[RANDOM.nextInt(TEX_DEBRIS.length)];
            DroneParticleManager.ExplosionParticle debris = new DroneParticleManager.ExplosionParticle(
               center.x + normal.x * 0.12,
               center.y + normal.y * 0.12 + 0.12,
               center.z + normal.z * 0.12,
               velocity.x,
               velocity.y,
               velocity.z,
               0.24F + RANDOM.nextFloat() * 0.42F,
               0.55F + RANDOM.nextFloat() * 0.95F,
               0.76F,
               0.0F,
               palette.debrisRed(),
               palette.debrisGreen(),
               palette.debrisBlue(),
               RANDOM.nextFloat() * 6.28F,
               (RANDOM.nextFloat() - 0.5F) * 0.34F,
               0,
               28 + RANDOM.nextInt(42),
               0.06F,
               0.958F,
               true,
               false,
               DroneParticleManager.ParticleOrientation.BILLBOARD,
               DroneParticleManager.BlendMode.ALPHA,
               texture,
               null,
               1,
               0.0F,
               0.0F,
               0.0F,
               2
            );
            debris.scaleGamma = 0.92F;
            debris.alphaGamma = 1.12F;
            debris.toRed = palette.debrisRed() * 0.58F;
            debris.toGreen = palette.debrisGreen() * 0.58F;
            debris.toBlue = palette.debrisBlue() * 0.58F;
            appendParticle(particles, debris);
         }
      }
   }

   private static void spawnSparkShrapnel(
      List<DroneParticleManager.ExplosionParticle> particles,
      Vec3 center,
      Vec3 normal,
      boolean airburst,
      byte materialType,
      DroneParticleManager.ExplosionVisualProfile profile,
      float density
   ) {
      int count = qualityCount(profile.sparkParticles(), density);
      float speedScale = Math.min(3.5F, Math.max(0.85F, profile.visualScale() * 0.6F));
      if (profile.heavy()) {
         int heavySparks = Math.max(100, count);

         for (int i = 0; i < heavySparks; i++) {
            double theta = RANDOM.nextDouble() * Math.PI * 2.0;
            double z = RANDOM.nextDouble() * 2.0 - 1.0;
            double planar = Math.sqrt(Math.max(0.0, 1.0 - z * z));
            double dx = planar * Math.cos(theta);
            double dy = Math.abs(z);
            double dz = planar * Math.sin(theta);
            if (normal.lengthSqr() > 1.0E-4 && i % 4 == 0) {
               dx = normal.x + (RANDOM.nextDouble() - 0.5) * 0.4;
               dy = normal.y + 0.35 + RANDOM.nextDouble() * 0.4;
               dz = normal.z + (RANDOM.nextDouble() - 0.5) * 0.4;
            }

            double len = Math.max(1.0E-5, Math.sqrt(dx * dx + dy * dy + dz * dz));
            dx /= len;
            dy /= len;
            dz /= len;
            double horizSpeed = (0.2 + RANDOM.nextDouble() * 0.7) * (profile.flamingo() ? 1.35 : 1.0);
            double vertSpeed = (1.2 + RANDOM.nextDouble() * 1.5) * (profile.flamingo() ? 1.25 : 1.0);
            ResourceLocation sparkTexture = i % 5 == 1 ? TEX_VECSPARK : null;
            ResourceLocation[] sparkFrames = i % 5 == 0 ? TEX_SPARK_CLUSTERS : (sparkTexture == null ? TEX_SPARK_FRAMES : null);
            DroneParticleManager.ExplosionParticle spark = new DroneParticleManager.ExplosionParticle(
               center.x + normal.x * 0.15,
               center.y + normal.y * 0.15 + 0.12,
               center.z + normal.z * 0.15,
               dx * horizSpeed,
               dy * 0.4 + vertSpeed,
               dz * horizSpeed,
               (profile.flamingo() ? 1.8F : 1.2F) + RANDOM.nextFloat() * (profile.flamingo() ? 1.0F : 0.7F),
               profile.flamingo() ? 0.48F : 0.3F,
               1.0F,
               0.0F,
               1.0F,
               0.72F,
               0.38F,
               0.0F,
               0.0F,
               0,
               (profile.flamingo() ? 60 : 46) + RANDOM.nextInt(32),
               0.04F,
               0.955F,
               true,
               i % 6 == 0,
               DroneParticleManager.ParticleOrientation.MOTION,
               DroneParticleManager.BlendMode.ADDITIVE,
               sparkTexture,
               sparkFrames,
               2,
               0.0F,
               0.0F,
               0.0F,
               5
            );
            spark.scaleGamma = 0.74F;
            spark.alphaGamma = 1.08F;
            spark.toRed = 0.65F;
            spark.toGreen = 0.62F;
            spark.toBlue = 0.58F;
            spark.litFactor = 0.05F;
            spark.smokeEmissionIntervalTicks = 8;
            appendParticle(particles, spark);
         }

         for (int k = 0; k < (profile.flamingo() ? 12 : 8); k++) {
            double angle = RANDOM.nextDouble() * Math.PI * 2.0;
            double sp = 0.1 + RANDOM.nextDouble() * 0.3;
            ResourceLocation tex = k % 3 == 0 ? TEX_BLAST_FRAGMENTS[RANDOM.nextInt(TEX_BLAST_FRAGMENTS.length)] : TEX_VECSPARK;
            DroneParticleManager.ExplosionParticle ember = new DroneParticleManager.ExplosionParticle(
               center.x,
               center.y + 0.25,
               center.z,
               Math.cos(angle) * sp,
               0.8 + RANDOM.nextDouble() * 0.6,
               Math.sin(angle) * sp,
               1.2F,
               2.0F,
               0.9F,
               0.0F,
               0.96F,
               0.95F,
               0.9F,
               RANDOM.nextFloat() * 6.28F,
               (RANDOM.nextFloat() - 0.5F) * 0.05F,
               0,
               90,
               0.015F,
               0.975F,
               false,
               true,
               DroneParticleManager.ParticleOrientation.BILLBOARD,
               DroneParticleManager.BlendMode.ADDITIVE,
               tex,
               null,
               1,
               0.0F,
               0.0F,
               0.0F,
               5
            );
            ember.scaleGamma = 0.85F;
            ember.alphaGamma = 1.15F;
            ember.toRed = 0.55F;
            ember.toGreen = 0.52F;
            ember.toBlue = 0.48F;
            ember.litFactor = 0.08F;
            ember.smokeEmissionIntervalTicks = 12;
            appendParticle(particles, ember);
         }

         DroneParticleManager.ExplosionParticle vCol = new DroneParticleManager.ExplosionParticle(
            center.x,
            center.y + 0.25,
            center.z,
            (RANDOM.nextDouble() - 0.5) * 0.04,
            1.6,
            (RANDOM.nextDouble() - 0.5) * 0.04,
            profile.flamingo() ? 5.0F : 3.4F,
            profile.flamingo() ? 4.0F : 2.8F,
            0.9F,
            0.0F,
            0.98F,
            0.96F,
            0.92F,
            0.0F,
            0.0F,
            0,
            profile.flamingo() ? 82 : 62,
            0.01F,
            0.982F,
            false,
            true,
            DroneParticleManager.ParticleOrientation.BILLBOARD,
            DroneParticleManager.BlendMode.ADDITIVE,
            null,
            TEX_SPARK_FRAMES,
            2,
            0.0F,
            0.0F,
            0.0F,
            5
         );
         vCol.toRed = 0.6F;
         vCol.toGreen = 0.58F;
         vCol.toBlue = 0.55F;
         vCol.litFactor = 0.08F;
         vCol.smokeEmissionIntervalTicks = 8;
         appendParticle(particles, vCol);
      } else {
         for (int i = 0; i < count; i++) {
            double dx;
            double dy;
            double dz;
            if (!airburst && materialType != 4 && normal.lengthSqr() > 1.0E-4 && i % 3 == 0) {
               dx = normal.x + (RANDOM.nextDouble() - 0.5) * 0.85;
               dy = normal.y + (RANDOM.nextDouble() - 0.5) * 0.85 + 0.12;
               dz = normal.z + (RANDOM.nextDouble() - 0.5) * 0.85;
            } else {
               double theta = RANDOM.nextDouble() * Math.PI * 2.0;
               double z = RANDOM.nextDouble() * 2.0 - 1.0;
               double planar = Math.sqrt(Math.max(0.0, 1.0 - z * z));
               dx = planar * Math.cos(theta);
               dy = z;
               dz = planar * Math.sin(theta);
               if (!airburst && z < 0.0) {
                  dy = -z * 0.25;
               }
            }

            double length = Math.max(1.0E-5, Math.sqrt(dx * dx + dy * dy + dz * dz));
            dx /= length;
            dy /= length;
            dz /= length;
            double speed = (0.75 + RANDOM.nextDouble() * 2.35) * speedScale;
            DroneParticleManager.ExplosionParticle spark = new DroneParticleManager.ExplosionParticle(
               center.x + normal.x * 0.22,
               center.y + normal.y * 0.22 + 0.18,
               center.z + normal.z * 0.22,
               dx * speed,
               dy * speed + 0.08,
               dz * speed,
               0.11F + RANDOM.nextFloat() * 0.16F,
               0.025F,
               0.95F,
               0.0F,
               1.0F,
               0.72F + RANDOM.nextFloat() * 0.24F,
               0.18F + RANDOM.nextFloat() * 0.18F,
               0.0F,
               0.0F,
               0,
               12 + RANDOM.nextInt(20),
               profile.heavy() ? 0.04F : 0.025F,
               0.94F,
               profile.heavy(),
               profile.heavy(),
               DroneParticleManager.ParticleOrientation.MOTION,
               DroneParticleManager.BlendMode.ADDITIVE,
               null,
               profile.heavy() ? TEX_SPARK_CLUSTERS : TEX_SPARK_FRAMES,
               2,
               0.0F,
               0.0F,
               0.0F,
               5
            );
            spark.scaleGamma = 0.74F;
            spark.alphaGamma = 1.08F;
            spark.toRed = 0.95F;
            spark.toGreen = 0.18F;
            spark.toBlue = 0.025F;
            spark.litFactor = 0.1F;
            appendParticle(particles, spark);
         }
      }
   }

   private static DroneParticleManager.MaterialPalette paletteFor(byte materialType) {
      return switch (materialType) {
         case 6 -> new DroneParticleManager.MaterialPalette(.96F,.97F,1F,.78F,.85F,.93F);
         case 2 -> new DroneParticleManager.MaterialPalette(0.86F, 0.76F, 0.5F, 0.78F, 0.68F, 0.45F);
         case 3 -> new DroneParticleManager.MaterialPalette(0.62F, 0.64F, 0.66F, 0.52F, 0.54F, 0.56F);
         case 4 -> new DroneParticleManager.MaterialPalette(0.72F, 0.86F, 0.96F, 0.62F, 0.78F, 0.9F);
         case 5 -> new DroneParticleManager.MaterialPalette(0.55F, 0.36F, 0.2F, 0.42F, 0.29F, 0.18F);
         default -> new DroneParticleManager.MaterialPalette(0.46F, 0.34F, 0.23F, 0.38F, 0.28F, 0.19F);
      };
   }

   private static Vec3 explosionLightPosition(Vec3 center, Vec3 normal, DroneParticleManager.ExplosionVisualProfile profile) {
      double height = normal.lengthSqr() > 1.0E-4 ? Math.max(0.65, profile.visualScale() * 0.7) : 0.65;
      return center.add(normal.scale(0.4)).add(0.0, height, 0.0);
   }

   private static void registerExplosionLights(Vec3 center, Vec3 normal, byte materialType, DroneParticleManager.ExplosionVisualProfile profile) {
      Vec3 lightPosition = explosionLightPosition(center, normal, profile);
      boolean water = materialType == 4;
      float coreRed = water ? 1.45F : (profile.heavy() ? 3.4F : 5.1F);
      float coreGreen = water ? 2.05F : (profile.heavy() ? 1.75F : 1.25F);
      float coreBlue = water ? 2.65F : (profile.heavy() ? 0.52F : 0.2F);
      int coreTicks = profile.heavy() ? (profile.flamingo() ? 32 : 24) : 20;
      int afterglowTicks = profile.heavy() ? (profile.flamingo() ? 160 : 130) : 95;
      float emitterRadius = new BlastFlashProfile(profile.nominalChargeKg()).sourceRadius(0.2F);
      long shadowId = VfxLightingRegistry.addDetonationLight(
         lightPosition, profile.lightIntensity() * (water ? 1.6F : 3.2F), profile.lightRadius() * 1.75F, profile.nominalChargeKg()
      );
      VfxLightingRegistry.addWorldExplosionLight(
         lightPosition, coreRed, coreGreen, coreBlue, profile.lightIntensity() * 1.2F, profile.lightRadius() * 0.95F, coreTicks, true, shadowId, emitterRadius
      );
      if (normal.lengthSqr() > 1.0E-4 && !water) {
         VfxLightingRegistry.addWorldExplosionLight(
            center.add(normal.scale(0.22)).add(0.0, 0.28, 0.0),
            profile.heavy() ? 5.8F : 4.2F,
            profile.heavy() ? 3.7F : 2.4F,
            profile.heavy() ? 1.45F : 0.75F,
            profile.lightIntensity() * 1.35F,
            profile.lightRadius() * 0.43F,
            profile.heavy() ? 3 : 2,
            false,
            -1L,
            emitterRadius * 0.3F
         );
      }

      VfxLightingRegistry.addWorldExplosionLight(
         lightPosition,
         water ? 0.46F : (profile.heavy() ? 0.82F : 1.85F),
         water ? 0.72F : (profile.heavy() ? 0.42F : 0.4F),
         water ? 1.05F : (profile.heavy() ? 0.17F : 0.075F),
         profile.lightIntensity() * (profile.heavy() ? 0.48F : 0.58F),
         profile.lightRadius() * 0.82F,
         afterglowTicks,
         true,
         shadowId,
         emitterRadius * 0.55F
      );
      double columnHeight = Math.min(22.0, profile.visualScale() * 2.8);
      VfxLightingRegistry.addWorldExplosionLight(
         center.add(0.0, columnHeight, 0.0),
         water ? 0.36F : (profile.heavy() ? 0.46F : 1.3F),
         water ? 0.55F : (profile.heavy() ? 0.3F : 0.34F),
         water ? 0.82F : (profile.heavy() ? 0.18F : 0.09F),
         profile.lightIntensity() * (profile.heavy() ? 0.35F : 0.52F),
         profile.lightRadius() * 1.35F,
         afterglowTicks,
         true,
         -1L,
         emitterRadius * 0.35F
      );
   }

   public static int explosionSoundTravelTicks(double distance) {
      return !Double.isFinite(distance) ? 0 : Mth.clamp((int)Math.round(Math.max(0.0, distance) / 17.0), 0, 30);
   }

   public static float distantBlastVolume(byte explosionType, double distance) {
      if (Double.isFinite(distance) && !(distance < 0.0)) {
         double range = explosionType == 3 ? 1200.0 : (explosionType != 2 && explosionType != 4 ? 0.0 : 800.0);
         if (!(range <= 0.0) && !(distance >= range)) {
            double fade = 1.0 - distance / range;
            return (float)((explosionType == 3 ? 2.8 : (explosionType == 4 ? 1.5 : 1.7)) * Math.pow(fade, 1.2));
         } else {
            return 0.0F;
         }
      } else {
         return 0.0F;
      }
   }

   public static float heavyBlastShakeStrength(byte explosionType, double distance) {
      if (Double.isFinite(distance) && !(distance < 0.0)) {
         float radius;
         float peak;
         if (explosionType == 3) {
            radius = 165.0F;
            peak = 0.95F;
         } else if (explosionType == 2) {
            radius = 75.0F;
            peak = 0.55F;
         } else {
            if (explosionType != 4) {
               return 0.0F;
            }

            radius = 82.5F;
            peak = 0.58F;
         }

         float fraction = Mth.clamp(1.0F - (float)distance / radius, 0.0F, 1.0F);
         return peak * fraction * fraction;
      } else {
         return 0.0F;
      }
   }

   public static Vec3 nozzleOffset(boolean booster, float yaw, float pitch, float roll) {
      double markerY = booster ? 16.75687 : 30.75687;
      double markerZ = booster ? 20.03455 : 42.53455;
      double pivotY = 22.56254;
      double pivotZ = 13.02244;
      double boneAngle = Math.toRadians(12.5);
      double relativeY = markerY - 22.56254;
      double relativeZ = markerZ - 13.02244;
      double modelY = 22.56254 + relativeY * Math.cos(boneAngle) - relativeZ * Math.sin(boneAngle);
      double modelZ = 13.02244 + relativeY * Math.sin(boneAngle) + relativeZ * Math.cos(boneAngle);
      double pixelScale = 0.140625;
      double yLocal = modelY * 0.140625;
      double zLocal = -modelZ * 0.140625;
      double rollRad = Math.toRadians(roll);
      double pitchRad = Math.toRadians(pitch);
      double yawRad = Math.toRadians(yaw);
      double x1 = -yLocal * Math.sin(rollRad);
      double y1 = yLocal * Math.cos(rollRad);
      double y2 = y1 * Math.cos(pitchRad) - zLocal * Math.sin(pitchRad);
      double z2 = y1 * Math.sin(pitchRad) + zLocal * Math.cos(pitchRad);
      double cosYaw = Math.cos(yawRad);
      double sinYaw = Math.sin(yawRad);
      return new Vec3(x1 * -cosYaw + z2 * sinYaw, y2, -x1 * sinYaw + z2 * -cosYaw);
   }

   public static void spawnFlamingoExhaust(
      double prevX, double prevY, double prevZ, double currX, double currY, double currZ, Vec3 forward, float yaw, float pitch, float roll, boolean booster
   ) {
      List<DroneParticleManager.ExplosionParticle> newParticles = new ArrayList<>();
      double dx = currX - prevX;
      double dy = currY - prevY;
      double dz = currZ - prevZ;
      double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
      int steps = Math.max(1, (int)Math.ceil(dist / 0.8));
      double stepX = dx / steps;
      double stepY = dy / steps;
      double stepZ = dz / steps;
      Vec3 exhaustOffset = nozzleOffset(booster, yaw, pitch, roll);
      Vec3 exhaustBackVel = forward.scale(booster ? -0.42 : -0.28);

      for (int i = 0; i <= steps; i++) {
         double px = prevX + stepX * i + exhaustOffset.x;
         double py = prevY + stepY * i + exhaustOffset.y;
         double pz = prevZ + stepZ * i + exhaustOffset.z;
         if (booster) {
            ResourceLocation smokeTex = TEX_SMOKE_CLUSTERS[RANDOM.nextInt(TEX_SMOKE_CLUSTERS.length)];
            float soot = 0.9F + RANDOM.nextFloat() * 0.08F;
            double svx = exhaustBackVel.x + (RANDOM.nextDouble() - 0.5) * 0.06;
            double svy = exhaustBackVel.y + (RANDOM.nextDouble() - 0.5) * 0.06;
            double svz = exhaustBackVel.z + (RANDOM.nextDouble() - 0.5) * 0.06;
            int smokeLifetime = 90 + RANDOM.nextInt(40);
            newParticles.add(
               new DroneParticleManager.ExplosionParticle(
                  px,
                  py,
                  pz,
                  svx,
                  svy,
                  svz,
                  1.6F,
                  6.8F,
                  0.92F,
                  0.0F,
                  soot,
                  soot,
                  soot,
                  RANDOM.nextFloat() * 6.28F,
                  (RANDOM.nextFloat() - 0.5F) * 0.03F,
                  0,
                  smokeLifetime,
                  -0.0012F,
                  0.985F,
                  false,
                  false,
                  DroneParticleManager.ParticleOrientation.BILLBOARD,
                  DroneParticleManager.BlendMode.ALPHA,
                  smokeTex,
                  null,
                  1,
                  0.0F,
                  0.0F,
                  0.0F,
                  3
               )
            );
            if (i % 2 == 0) {
               newParticles.add(
                  new DroneParticleManager.ExplosionParticle(
                     px,
                     py,
                     pz,
                     exhaustBackVel.x * 1.2,
                     exhaustBackVel.y * 1.2,
                     exhaustBackVel.z * 1.2,
                     2.2F,
                     0.6F,
                     1.0F,
                     0.0F,
                     1.0F,
                     0.88F,
                     0.55F,
                     RANDOM.nextFloat() * 6.28F,
                     (RANDOM.nextFloat() - 0.5F) * 0.15F,
                     0,
                     10 + RANDOM.nextInt(6),
                     -0.002F,
                     0.95F,
                     false,
                     false,
                     DroneParticleManager.ParticleOrientation.BILLBOARD,
                     DroneParticleManager.BlendMode.ADDITIVE,
                     null,
                     TEX_FIRE_FRAMES,
                     2,
                     0.0F,
                     0.0F,
                     0.0F,
                     1
                  )
               );
            }

            if (i % 3 == 0) {
               newParticles.add(
                  new DroneParticleManager.ExplosionParticle(
                     px,
                     py,
                     pz,
                     exhaustBackVel.x * 1.5 + (RANDOM.nextDouble() - 0.5) * 0.25,
                     exhaustBackVel.y * 1.5 + (RANDOM.nextDouble() - 0.5) * 0.25,
                     exhaustBackVel.z * 1.5 + (RANDOM.nextDouble() - 0.5) * 0.25,
                     0.8F,
                     0.1F,
                     1.0F,
                     0.0F,
                     1.0F,
                     0.9F,
                     0.45F,
                     0.0F,
                     0.0F,
                     0,
                     15 + RANDOM.nextInt(12),
                     0.03F,
                     0.96F,
                     false,
                     false,
                     DroneParticleManager.ParticleOrientation.MOTION,
                     DroneParticleManager.BlendMode.ADDITIVE,
                     null,
                     TEX_SPARK_FRAMES,
                     2,
                     0.0F,
                     0.0F,
                     0.0F,
                     1
                  )
               );
            }
         } else if (i % 2 == 0) {
            ResourceLocation smokeTexx = TEX_SMOKE_CLUSTERS[RANDOM.nextInt(TEX_SMOKE_CLUSTERS.length)];
            float sootx = 0.85F + RANDOM.nextFloat() * 0.1F;
            newParticles.add(
               new DroneParticleManager.ExplosionParticle(
                  px,
                  py,
                  pz,
                  exhaustBackVel.x * 0.6,
                  exhaustBackVel.y * 0.6,
                  exhaustBackVel.z * 0.6,
                  0.9F,
                  3.2F,
                  0.55F,
                  0.0F,
                  sootx,
                  sootx,
                  sootx,
                  RANDOM.nextFloat() * 6.28F,
                  (RANDOM.nextFloat() - 0.5F) * 0.02F,
                  0,
                  60 + RANDOM.nextInt(25),
                  -5.0E-4F,
                  0.985F,
                  false,
                  false,
                  DroneParticleManager.ParticleOrientation.BILLBOARD,
                  DroneParticleManager.BlendMode.ALPHA,
                  smokeTexx,
                  null,
                  1,
                  0.0F,
                  0.0F,
                  0.0F,
                  3
               )
            );
         }
      }

      enqueueParticles(newParticles);
   }

   public static void spawnShahed238JetExhaust(Vec3 prevAnchor, Vec3 currAnchor, Vec3 forward, float speed) {
      if (prevAnchor != null && currAnchor != null && forward != null) {
         double dx = currAnchor.x - prevAnchor.x;
         double dy = currAnchor.y - prevAnchor.y;
         double dz = currAnchor.z - prevAnchor.z;
         double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
         if (Double.isFinite(distance) && !(distance < 0.001)) {
            int steps = Math.max(1, Math.min(10, (int)Math.ceil(distance / 0.45)));
            double stepX = dx / steps;
            double stepY = dy / steps;
            double stepZ = dz / steps;
            double backSpeed = 0.14 + Math.min(0.18, speed * 0.06);
            List<DroneParticleManager.ExplosionParticle> newParticles = new ArrayList<>(steps + 3);
            Vec3 right = forward.cross(new Vec3(0.0, 1.0, 0.0));
            if (right.lengthSqr() < 0.01) {
               right = forward.cross(new Vec3(1.0, 0.0, 0.0));
            }

            right = right.normalize();
            Vec3 up = right.cross(forward).normalize();
            Minecraft minecraft = Minecraft.getInstance();
            Entity cameraEntity = minecraft != null ? minecraft.getCameraEntity() : null;
            Camera mainCamera = minecraft != null && minecraft.gameRenderer != null ? minecraft.gameRenderer.getMainCamera() : null;
            Vec3 camPos = mainCamera != null ? mainCamera.getPosition() : null;
            Vec3 camForward = mainCamera != null ? Vec3.directionFromRotation(mainCamera.getXRot(), mainCamera.getYRot()).normalize() : null;
            boolean isFirstPersonCockpit = camPos != null
               && camForward != null
               && camPos.distanceToSqr(currAnchor) < 16.0
               && (cameraEntity instanceof Shahed238DroneEntity || camForward.dot(forward) > 0.65);

            for (int i = 0; i <= steps; i++) {
               double px = prevAnchor.x + stepX * i;
               double py = prevAnchor.y + stepY * i;
               double pz = prevAnchor.z + stepZ * i;
               if (isFirstPersonCockpit && camPos != null && camForward != null) {
                  double toX = px - camPos.x;
                  double toY = py - camPos.y;
                  double toZ = pz - camPos.z;
                  double forwardProj = toX * camForward.x + toY * camForward.y + toZ * camForward.z;
                  if (forwardProj > -1.0) {
                     continue;
                  }
               }

               float spread = i % 4 == 0 ? 0.22F : (i % 3 == 0 ? 0.12F : 0.045F);
               double jitterX = (RANDOM.nextDouble() - 0.5) * spread;
               double jitterY = (RANDOM.nextDouble() - 0.5) * spread;
               double jitterZ = (RANDOM.nextDouble() - 0.5) * spread;
               int strand = i % 3 - 1;
               double strandSpread = (0.1 + (steps - i) * 0.018) * strand;
               double ribbonWave = Math.sin((px + py + pz) * 0.7 + i * 1.8) * 0.05;
               ResourceLocation smokeTex = TEX_SMOKE_CLUSTERS[RANDOM.nextInt(TEX_SMOKE_CLUSTERS.length)];
               float baseColor = (i % 5 == 0 ? 0.48F : (i % 3 == 0 ? 0.63F : 0.78F)) + RANDOM.nextFloat() * 0.08F;
               float startAlpha = (i % 4 == 0 ? 0.22F : 0.32F) + RANDOM.nextFloat() * 0.1F;
               DroneParticleManager.ExplosionParticle smokePuff = new DroneParticleManager.ExplosionParticle(
                  px + right.x * strandSpread + up.x * ribbonWave + jitterX,
                  py + right.y * strandSpread + up.y * ribbonWave + jitterY,
                  pz + right.z * strandSpread + up.z * ribbonWave + jitterZ,
                  -forward.x * backSpeed + right.x * strand * 0.014 + (RANDOM.nextDouble() - 0.5) * 0.025,
                  -forward.y * backSpeed + right.y * strand * 0.014 + 0.012 + (RANDOM.nextDouble() - 0.5) * 0.015,
                  -forward.z * backSpeed + right.z * strand * 0.014 + (RANDOM.nextDouble() - 0.5) * 0.025,
                  (i % 4 == 0 ? 0.28F : 0.42F) + RANDOM.nextFloat() * 0.18F,
                  (i % 3 == 0 ? 2.18F : 1.55F) + RANDOM.nextFloat() * 0.65F,
                  startAlpha,
                  0.0F,
                  baseColor,
                  baseColor * 0.98F,
                  baseColor * 0.96F,
                  RANDOM.nextFloat() * 6.28F,
                  (RANDOM.nextFloat() - 0.5F) * 0.03F,
                  0,
                  60 + RANDOM.nextInt(40),
                  -0.001F,
                  0.978F,
                  false,
                  false,
                  DroneParticleManager.ParticleOrientation.BILLBOARD,
                  DroneParticleManager.BlendMode.ALPHA,
                  smokeTex,
                  null,
                  1,
                  0.0F,
                  0.0F,
                  0.0F,
                  2
               );
               smokePuff.scaleGamma = 0.85F;
               smokePuff.alphaGamma = 1.05F;
               newParticles.add(smokePuff);
               if (i >= steps - 1) {
                  DroneParticleManager.ExplosionParticle nozzleGlow = new DroneParticleManager.ExplosionParticle(
                     px,
                     py,
                     pz,
                     -forward.x * backSpeed * 0.5,
                     -forward.y * backSpeed * 0.5,
                     -forward.z * backSpeed * 0.5,
                     0.28F,
                     0.12F,
                     0.35F,
                     0.0F,
                     1.0F,
                     0.78F,
                     0.42F,
                     0.0F,
                     0.0F,
                     0,
                     2,
                     -0.002F,
                     0.94F,
                     false,
                     false,
                     DroneParticleManager.ParticleOrientation.BILLBOARD,
                     DroneParticleManager.BlendMode.ADDITIVE,
                     TEX_FLASH_64,
                     null,
                     1,
                     0.0F,
                     0.0F,
                     0.0F,
                     0
                  );
                  nozzleGlow.litFactor = 0.0F;
                  newParticles.add(nozzleGlow);
               }
            }

            enqueueParticles(newParticles);
         }
      }
   }

   public static void spawnFlamingoExhaustFromNozzle(Vec3 prevAnchor, Vec3 currAnchor, Vec3 forward, boolean booster, float speed) {
      spawnFlamingoExhaustFromNozzle(prevAnchor, currAnchor, forward, booster, speed, 1.0F);
   }

   public static void spawnFlamingoExhaustFromNozzle(Vec3 prevAnchor, Vec3 currAnchor, Vec3 forward, boolean booster, float speed, float exhaustScale) {
      if (prevAnchor != null && currAnchor != null && forward != null) {
         double dx = currAnchor.x - prevAnchor.x;
         double dy = currAnchor.y - prevAnchor.y;
         double dz = currAnchor.z - prevAnchor.z;
         double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
         if (Double.isFinite(distance)) {
            int steps = Math.max(1, Math.min(24, (int)Math.ceil(distance / 0.7)));
            double stepX = dx / steps;
            double stepY = dy / steps;
            double stepZ = dz / steps;
            double speedFactor = Mth.clamp(speed / 3.0, 0.0, 1.6);
            double backSpeed = booster ? 0.52 + speedFactor * 0.18 : 0.34 + speedFactor * 0.1;
            float density = particleDensity();
            List<DroneParticleManager.ExplosionParticle> newParticles = new ArrayList<>(steps * (booster ? 5 : 3) + 8);

            for (int i = 0; i <= steps; i++) {
               double px = prevAnchor.x + stepX * i;
               double py = prevAnchor.y + stepY * i;
               double pz = prevAnchor.z + stepZ * i;
               double spread = (0.1 + speedFactor * 0.06) * exhaustScale;
               if (booster) {
                  double jitterX = (RANDOM.nextDouble() - 0.5) * spread;
                  double jitterY = (RANDOM.nextDouble() - 0.5) * spread;
                  double jitterZ = (RANDOM.nextDouble() - 0.5) * spread;
                  ResourceLocation coreTex = TEX_SMOKE_CLUSTERS[RANDOM.nextInt(TEX_SMOKE_CLUSTERS.length)];
                  float coreSoot = 0.1F + RANDOM.nextFloat() * 0.08F;
                  DroneParticleManager.ExplosionParticle core = new DroneParticleManager.ExplosionParticle(
                     px + jitterX,
                     py + jitterY,
                     pz + jitterZ,
                     -forward.x * backSpeed + (RANDOM.nextDouble() - 0.5) * 0.1,
                     -forward.y * backSpeed - 0.03 + (RANDOM.nextDouble() - 0.5) * 0.08,
                     -forward.z * backSpeed + (RANDOM.nextDouble() - 0.5) * 0.1,
                     1.1F + RANDOM.nextFloat() * 0.55F,
                     9.5F + RANDOM.nextFloat() * 5.0F,
                     0.62F + RANDOM.nextFloat() * 0.22F,
                     0.0F,
                     coreSoot,
                     coreSoot,
                     coreSoot,
                     RANDOM.nextFloat() * 6.28F,
                     (RANDOM.nextFloat() - 0.5F) * 0.05F,
                     0,
                     95 + RANDOM.nextInt(55),
                     -0.0022F,
                     0.986F,
                     false,
                     false,
                     DroneParticleManager.ParticleOrientation.BILLBOARD,
                     DroneParticleManager.BlendMode.ALPHA,
                     coreTex,
                     null,
                     1,
                     0.0F,
                     0.0F,
                     0.0F,
                     3
                  );
                  core.scaleGamma = 0.8F;
                  core.alphaGamma = 1.25F;
                  newParticles.add(core);
                  ResourceLocation skirtTex = TEX_SMOKE_CLUSTERS[RANDOM.nextInt(TEX_SMOKE_CLUSTERS.length)];
                  float skirt = 0.72F + RANDOM.nextFloat() * 0.22F;
                  DroneParticleManager.ExplosionParticle skirtPuff = new DroneParticleManager.ExplosionParticle(
                     px - jitterX * 1.4,
                     py - jitterY * 0.6,
                     pz - jitterZ * 1.4,
                     -forward.x * backSpeed * 0.72 + (RANDOM.nextDouble() - 0.5) * 0.14,
                     -forward.y * backSpeed * 0.72 + 0.05 + (RANDOM.nextDouble() - 0.5) * 0.1,
                     -forward.z * backSpeed * 0.72 + (RANDOM.nextDouble() - 0.5) * 0.14,
                     1.45F + RANDOM.nextFloat() * 0.85F,
                     13.0F + RANDOM.nextFloat() * 6.5F,
                     0.42F + RANDOM.nextFloat() * 0.24F,
                     0.0F,
                     skirt,
                     skirt * 0.985F,
                     skirt * 0.965F,
                     RANDOM.nextFloat() * 6.28F,
                     (RANDOM.nextFloat() - 0.5F) * 0.03F,
                     0,
                     120 + RANDOM.nextInt(70),
                     -0.0016F,
                     0.989F,
                     false,
                     false,
                     DroneParticleManager.ParticleOrientation.BILLBOARD,
                     DroneParticleManager.BlendMode.ALPHA,
                     skirtTex,
                     null,
                     1,
                     0.0F,
                     0.0F,
                     0.0F,
                     3
                  );
                  skirtPuff.scaleGamma = 0.76F;
                  skirtPuff.alphaGamma = 1.18F;
                  if (density > 0.55F) {
                     newParticles.add(skirtPuff);
                  }

                  if (i >= steps - 1) {
                     DroneParticleManager.ExplosionParticle flame = new DroneParticleManager.ExplosionParticle(
                        px,
                        py,
                        pz,
                        -forward.x * backSpeed * 0.95,
                        -forward.y * backSpeed * 0.95 - 0.01,
                        -forward.z * backSpeed * 0.95,
                        1.1F,
                        0.35F,
                        1.0F,
                        0.0F,
                        1.0F,
                        0.88F,
                        0.52F,
                        RANDOM.nextFloat() * 6.28F,
                        (RANDOM.nextFloat() - 0.5F) * 0.18F,
                        0,
                        4 + RANDOM.nextInt(2),
                        -0.002F,
                        0.94F,
                        false,
                        false,
                        DroneParticleManager.ParticleOrientation.BILLBOARD,
                        DroneParticleManager.BlendMode.ADDITIVE,
                        null,
                        TEX_FIRE_FRAMES,
                        2,
                        0.0F,
                        0.0F,
                        0.0F,
                        1
                     );
                     flame.litFactor = 0.15F;
                     newParticles.add(flame);
                  }

                  if (density > 0.75F && i % 2 == 0) {
                     DroneParticleManager.ExplosionParticle spark = new DroneParticleManager.ExplosionParticle(
                        px,
                        py,
                        pz,
                        -forward.x * backSpeed * 1.6 + (RANDOM.nextDouble() - 0.5) * 0.3,
                        -forward.y * backSpeed * 1.6 + (RANDOM.nextDouble() - 0.5) * 0.3,
                        -forward.z * backSpeed * 1.6 + (RANDOM.nextDouble() - 0.5) * 0.3,
                        0.85F,
                        0.15F,
                        1.0F,
                        0.0F,
                        1.0F,
                        0.9F,
                        0.45F,
                        0.0F,
                        0.0F,
                        0,
                        16 + RANDOM.nextInt(12),
                        0.03F,
                        0.96F,
                        false,
                        false,
                        DroneParticleManager.ParticleOrientation.MOTION,
                        DroneParticleManager.BlendMode.ADDITIVE,
                        null,
                        TEX_SPARK_FRAMES,
                        2,
                        0.0F,
                        0.0F,
                        0.0F,
                        1
                     );
                     spark.litFactor = 0.08F;
                     newParticles.add(spark);
                  }
               } else {
                  ResourceLocation smokeTex = TEX_SMOKE_CLUSTERS[RANDOM.nextInt(TEX_SMOKE_CLUSTERS.length)];
                  float soot = 0.62F + RANDOM.nextFloat() * 0.24F;
                  DroneParticleManager.ExplosionParticle contrail = new DroneParticleManager.ExplosionParticle(
                     px,
                     py,
                     pz,
                     -forward.x * backSpeed + (RANDOM.nextDouble() - 0.5) * 0.06,
                     -forward.y * backSpeed - 0.01 + (RANDOM.nextDouble() - 0.5) * 0.05,
                     -forward.z * backSpeed + (RANDOM.nextDouble() - 0.5) * 0.06,
                     1.05F + RANDOM.nextFloat() * 0.55F,
                     5.5F + RANDOM.nextFloat() * 4.0F,
                     0.3F + RANDOM.nextFloat() * 0.22F,
                     0.0F,
                     soot,
                     soot,
                     soot,
                     RANDOM.nextFloat() * 6.28F,
                     (RANDOM.nextFloat() - 0.5F) * 0.03F,
                     0,
                     68 + RANDOM.nextInt(36),
                     -0.0012F,
                     0.987F,
                     false,
                     false,
                     DroneParticleManager.ParticleOrientation.BILLBOARD,
                     DroneParticleManager.BlendMode.ALPHA,
                     smokeTex,
                     null,
                     1,
                     0.0F,
                     0.0F,
                     0.0F,
                     3
                  );
                  contrail.scaleGamma = 0.82F;
                  contrail.alphaGamma = 1.24F;
                  newParticles.add(contrail);
                  if (i >= steps - 1) {
                     DroneParticleManager.ExplosionParticle nozzleGlow = new DroneParticleManager.ExplosionParticle(
                        px,
                        py,
                        pz,
                        -forward.x * backSpeed * 0.6,
                        -forward.y * backSpeed * 0.6,
                        -forward.z * backSpeed * 0.6,
                        0.45F,
                        0.15F,
                        0.35F,
                        0.0F,
                        0.95F,
                        0.55F,
                        0.28F,
                        0.0F,
                        0.0F,
                        0,
                        3 + RANDOM.nextInt(2),
                        -0.002F,
                        0.94F,
                        false,
                        false,
                        DroneParticleManager.ParticleOrientation.BILLBOARD,
                        DroneParticleManager.BlendMode.ADDITIVE,
                        TEX_FLASH_64,
                        null,
                        1,
                        0.0F,
                        0.0F,
                        0.0F,
                        0
                     );
                     nozzleGlow.litFactor = 0.0F;
                     newParticles.add(nozzleGlow);
                  }
               }
            }

            scaleExhaustParticles(newParticles, exhaustScale);
            enqueueParticles(newParticles);
         }
      }
   }

   private static void scaleExhaustParticles(List<DroneParticleManager.ExplosionParticle> particles, float scale) {
      for (DroneParticleManager.ExplosionParticle particle : particles) {
         particle.scale *= scale;
         particle.toScale *= scale;
         particle.vx *= scale;
         particle.vy *= scale;
         particle.vz *= scale;
      }
   }

   public static void spawnFlamingoLaunchPadCloud(double x, double y, double z, Vec3 forward) {
      spawnFlamingoLaunchPadCloud(x, y, z, forward, 1.0F);
   }

   public static void spawnFlamingoLaunchPadCloud(double x, double y, double z, Vec3 forward, float exhaustScale) {
      List<DroneParticleManager.ExplosionParticle> padParticles = new ArrayList<>();
      padParticles.add(
         new DroneParticleManager.ExplosionParticle(
            x,
            y + 0.2,
            z,
            0.0,
            0.02,
            0.0,
            1.0F,
            8.0F,
            1.0F,
            0.0F,
            1.0F,
            0.9F,
            0.7F,
            0.0F,
            0.0F,
            0,
            8,
            0.0F,
            0.98F,
            false,
            false,
            DroneParticleManager.ParticleOrientation.BILLBOARD,
            DroneParticleManager.BlendMode.ADDITIVE,
            TEX_FLASH_FLARE,
            null,
            1,
            0.0F,
            0.0F,
            0.0F,
            0
         )
      );
      VfxLightingRegistry.addTransientLight(new Vec3(x, y + 1.2 * exhaustScale, z), 6.4F, 4.8F, 3.0F, 15.5F * exhaustScale, 30.0F * exhaustScale, 45, false);

      for (int i = 0; i < 24; i++) {
         double angle = RANDOM.nextDouble() * Math.PI * 2.0;
         double radius = 0.5 + RANDOM.nextDouble() * 2.0;
         double sx = x + Math.cos(angle) * radius;
         double sz = z + Math.sin(angle) * radius;
         double sy = y + 0.2 + RANDOM.nextDouble() * 0.8;
         double svx = Math.cos(angle) * 0.08 - forward.x * 0.12 + (RANDOM.nextDouble() - 0.5) * 0.05;
         double svy = 0.08 + RANDOM.nextDouble() * 0.14;
         double svz = Math.sin(angle) * 0.08 - forward.z * 0.12 + (RANDOM.nextDouble() - 0.5) * 0.05;
         ResourceLocation smokeTex = TEX_SMOKE_CLUSTERS[RANDOM.nextInt(TEX_SMOKE_CLUSTERS.length)];
         float soot = 0.88F + RANDOM.nextFloat() * 0.1F;
         padParticles.add(
            new DroneParticleManager.ExplosionParticle(
               sx,
               sy,
               sz,
               svx,
               svy,
               svz,
               2.2F,
               6.8F,
               0.9F,
               0.0F,
               soot,
               soot,
               soot,
               RANDOM.nextFloat() * 6.28F,
               (RANDOM.nextFloat() - 0.5F) * 0.03F,
               0,
               100 + RANDOM.nextInt(60),
               -0.001F,
               0.98F,
               false,
               false,
               DroneParticleManager.ParticleOrientation.BILLBOARD,
               DroneParticleManager.BlendMode.ALPHA,
               smokeTex,
               null,
               1,
               0.0F,
               0.0F,
               0.0F,
               3
            )
         );
      }

      for (DroneParticleManager.ExplosionParticle particle : padParticles) {
         particle.x = particle.prevX = x + (particle.x - x) * exhaustScale;
         particle.y = particle.prevY = y + (particle.y - y) * exhaustScale;
         particle.z = particle.prevZ = z + (particle.z - z) * exhaustScale;
      }

      scaleExhaustParticles(padParticles, exhaustScale);
      enqueueParticles(padParticles);
   }

   public static void spawnWingBreakDebris(Vec3 wingPos, Vec3 droneVelocity, boolean isLeft) {
      if (wingPos != null) {
         List<DroneParticleManager.ExplosionParticle> particles = new ArrayList<>();
         Vec3 vel = droneVelocity != null ? droneVelocity : Vec3.ZERO;
         particles.add(
            new DroneParticleManager.ExplosionParticle(
               wingPos.x,
               wingPos.y,
               wingPos.z,
               0.0,
               0.01,
               0.0,
               0.8F,
               3.5F,
               0.95F,
               0.0F,
               1.0F,
               0.85F,
               0.4F,
               0.0F,
               0.0F,
               0,
               6,
               0.0F,
               0.98F,
               false,
               false,
               DroneParticleManager.ParticleOrientation.BILLBOARD,
               DroneParticleManager.BlendMode.ADDITIVE,
               TEX_FLASH_FLARE,
               null,
               1,
               0.0F,
               0.0F,
               0.0F,
               0
            )
         );

         for (int i = 0; i < 8; i++) {
            double spx = (RANDOM.nextDouble() - 0.5) * 0.35 + vel.x * 0.4;
            double spy = (RANDOM.nextDouble() - 0.2) * 0.3 + vel.y * 0.4;
            double spz = (RANDOM.nextDouble() - 0.5) * 0.35 + vel.z * 0.4;
            particles.add(
               new DroneParticleManager.ExplosionParticle(
                  wingPos.x,
                  wingPos.y,
                  wingPos.z,
                  spx,
                  spy,
                  spz,
                  0.3F,
                  0.08F,
                  1.0F,
                  0.0F,
                  1.0F,
                  0.9F,
                  0.5F,
                  RANDOM.nextFloat() * 6.28F,
                  (RANDOM.nextFloat() - 0.5F) * 0.2F,
                  0,
                  16 + RANDOM.nextInt(12),
                  0.035F,
                  0.97F,
                  true,
                  false,
                  DroneParticleManager.ParticleOrientation.BILLBOARD,
                  DroneParticleManager.BlendMode.ADDITIVE,
                  null,
                  TEX_SPARK_FRAMES,
                  2,
                  0.0F,
                  0.0F,
                  0.0F,
                  0
               )
            );
         }

         int debrisCount = 3 + RANDOM.nextInt(3);
         double lateralSign = isLeft ? -1.0 : 1.0;

         for (int i = 0; i < debrisCount; i++) {
            double vx = vel.x * 0.6 + lateralSign * (0.08 + RANDOM.nextDouble() * 0.12);
            double vy = vel.y * 0.5 + RANDOM.nextDouble() * 0.1;
            double vz = vel.z * 0.6 + (RANDOM.nextDouble() - 0.5) * 0.1;
            ResourceLocation debrisTex = TEX_DEBRIS[RANDOM.nextInt(TEX_DEBRIS.length)];
            DroneParticleManager.ExplosionParticle debris = new DroneParticleManager.ExplosionParticle(
               wingPos.x + (RANDOM.nextDouble() - 0.5) * 0.3,
               wingPos.y + (RANDOM.nextDouble() - 0.5) * 0.2,
               wingPos.z + (RANDOM.nextDouble() - 0.5) * 0.3,
               vx,
               vy,
               vz,
               0.75F + RANDOM.nextFloat() * 0.45F,
               0.7F,
               1.0F,
               0.0F,
               0.85F,
               0.85F,
               0.85F,
               RANDOM.nextFloat() * 6.28F,
               (RANDOM.nextFloat() - 0.5F) * 0.35F,
               0,
               70 + RANDOM.nextInt(50),
               0.045F,
               0.982F,
               true,
               true,
               DroneParticleManager.ParticleOrientation.BILLBOARD,
               DroneParticleManager.BlendMode.ALPHA,
               debrisTex,
               null,
               1,
               0.0F,
               0.0F,
               0.0F,
               1
            );
            particles.add(debris);
         }

         enqueueParticles(particles);
      }
   }

   public static void spawnDamageFireAndSmoke(Vec3 pos, Vec3 velocity, boolean intense) {
      spawnDamageFireAndSmoke(pos, velocity, intense, 1.0F);
   }

   public static void spawnDamageFireAndSmoke(Vec3 pos, Vec3 velocity, boolean intense, float scale) {
      spawnDamageFireAndSmokeWithVelocity(pos, velocity != null ? velocity.scale(0.3) : Vec3.ZERO, intense, scale);
   }

   public static void spawnDamageFireAndSmokeWithVelocity(Vec3 pos, Vec3 velocity, boolean intense) {
      spawnDamageFireAndSmokeWithVelocity(pos, velocity, intense, 1.0F);
   }

   public static void spawnDamageFireAndSmokeWithVelocity(Vec3 pos, Vec3 velocity, boolean intense, float scale) {
      if (pos != null) {
         List<DroneParticleManager.ExplosionParticle> particles = new ArrayList<>(4);
         Vec3 vel = velocity != null ? velocity : Vec3.ZERO;
         double vx = vel.x + (RANDOM.nextDouble() - 0.5) * 0.04;
         double vy = vel.y + 0.02 + RANDOM.nextDouble() * 0.03;
         double vz = vel.z + (RANDOM.nextDouble() - 0.5) * 0.04;
         ResourceLocation smokeTex = TEX_SMOKE_CLUSTERS[RANDOM.nextInt(TEX_SMOKE_CLUSTERS.length)];
         float soot = 0.08F + RANDOM.nextFloat() * 0.12F;
         float startScale = intense ? 0.75F : 0.45F;
         float endScale = intense ? 2.8F : 1.8F;
         particles.add(
            new DroneParticleManager.ExplosionParticle(
               pos.x + (RANDOM.nextDouble() - 0.5) * 0.15,
               pos.y + (RANDOM.nextDouble() - 0.5) * 0.15,
               pos.z + (RANDOM.nextDouble() - 0.5) * 0.15,
               vx,
               vy,
               vz,
               startScale,
               endScale,
               0.85F,
               0.0F,
               soot,
               soot,
               soot,
               RANDOM.nextFloat() * 6.28F,
               (RANDOM.nextFloat() - 0.5F) * 0.03F,
               0,
               50 + RANDOM.nextInt(35),
               -6.0E-4F,
               0.982F,
               false,
               false,
               DroneParticleManager.ParticleOrientation.BILLBOARD,
               DroneParticleManager.BlendMode.ALPHA,
               smokeTex,
               null,
               1,
               0.0F,
               0.0F,
               0.0F,
               2
            )
         );
         if (intense || RANDOM.nextFloat() < 0.7F) {
            particles.add(
               new DroneParticleManager.ExplosionParticle(
                  pos.x + (RANDOM.nextDouble() - 0.5) * 0.1,
                  pos.y + (RANDOM.nextDouble() - 0.5) * 0.1,
                  pos.z + (RANDOM.nextDouble() - 0.5) * 0.1,
                  vx * 0.8,
                  vy * 0.8,
                  vz * 0.8,
                  0.6F,
                  0.2F,
                  0.95F,
                  0.0F,
                  1.0F,
                  0.85F,
                  0.35F,
                  RANDOM.nextFloat() * 6.28F,
                  0.0F,
                  0,
                  10 + RANDOM.nextInt(8),
                  0.0F,
                  0.98F,
                  false,
                  false,
                  DroneParticleManager.ParticleOrientation.BILLBOARD,
                  DroneParticleManager.BlendMode.ADDITIVE,
                  null,
                  TEX_FIRE_FRAMES,
                  2,
                  0.0F,
                  0.0F,
                  0.0F,
                  0
               )
            );
         }

         for (DroneParticleManager.ExplosionParticle particle : particles) {
            particle.scale *= scale;
            particle.toScale *= scale;
            particle.x = particle.prevX = pos.x + (particle.x - pos.x) * scale;
            particle.y = particle.prevY = pos.y + (particle.y - pos.y) * scale;
            particle.z = particle.prevZ = pos.z + (particle.z - pos.z) * scale;
         }

         enqueueParticles(particles);
      }
   }

   public static void onClientTick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft minecraft = Minecraft.getInstance();
         Level level = minecraft.level;
         BlastAcoustics.tick(minecraft);
         if (level != null) {
            updateWind(level);
            List<DroneParticleManager.ExplosionParticle> toAdd = new ArrayList<>();
            synchronized (PARTICLES) {
               if (!PARTICLES.isEmpty()) {
                  int currentCount = PARTICLES.size();
                  int room=ru.front.field.FieldDynamics.PARTICLES.get();
                  for(ExplosionParticle element:PARTICLES)if(element.blastParticle)room--;
                  final int spaceForTrails=room;
                  PARTICLES.removeIf(
                     p -> {
                        if (p.delayTicks > 0) {
                           p.delayTicks--;
                           return false;
                        } else {
                           p.prevX = p.x;
                           p.prevY = p.y;
                           p.prevZ = p.z;
                           p.x = p.x + p.vx;
                           p.y = p.y + p.vy;
                           p.z = p.z + p.vz;
                           if(p.fieldBounces>0)rebound(level,p);
                           if (p.windFactor > 0.0F && p.age >= p.settleTicks) {
                              applyPlumeDrift(p);
                           } else {
                              p.vy = p.vy - p.gravity;
                              p.vx = p.vx * p.drag;
                              p.vy = p.vy * p.drag;
                              p.vz = p.vz * p.drag;
                              if (p.windFactor > 0.0F) {
                                 applyPlumeDrift(p);
                              }
                           }

                           p.rot = p.rot + p.rotVel;
                           if (p.stopsOnGround && p.vy < 0.0) {
                              BlockPos bp = BlockPos.containing(p.x, p.y - 0.15, p.z);
                              if (level.hasChunkAt(bp) && !level.getBlockState(bp).isAir()) {
                                 p.vy = 0.0;
                                 p.vx *= 0.5;
                                 p.vz *= 0.5;
                                 p.stopsOnGround = false;
                              }
                           }

                           if (p.emitsSmoke
                              && p.age % Math.max(2, p.smokeEmissionIntervalTicks) == 0
                              && p.age < p.maxAge * 0.75F
                              && (!p.blastParticle||toAdd.size()<spaceForTrails)
                              && currentCount + toAdd.size() < 2500) {
                              ResourceLocation smokeTex = TEX_SMOKE_CLUSTERS[RANDOM.nextInt(TEX_SMOKE_CLUSTERS.length)];
                              toAdd.add(
                                 new DroneParticleManager.ExplosionParticle(
                                    p.x,
                                    p.y,
                                    p.z,
                                    (RANDOM.nextDouble() - 0.5) * 0.03,
                                    0.02 + RANDOM.nextDouble() * 0.03,
                                    (RANDOM.nextDouble() - 0.5) * 0.03,
                                    0.6F,
                                    2.2F,
                                    0.6F,
                                    0.0F,
                                    0.3F,
                                    0.3F,
                                    0.3F,
                                    RANDOM.nextFloat() * 6.28F,
                                    0.02F,
                                    0,
                                    30 + RANDOM.nextInt(20),
                                    -0.001F,
                                    0.98F,
                                    false,
                                    false,
                                    DroneParticleManager.ParticleOrientation.BILLBOARD,
                                    DroneParticleManager.BlendMode.ALPHA,
                                    smokeTex,
                                    null,
                                    1,
                                    0.0F,
                                    0.0F,
                                    0.0F,
                                    3
                                 )
                              );
                              if(p.fieldMaterial==4){
                                 ExplosionParticle trail=toAdd.get(toAdd.size()-1);
                                 trail.blastParticle=true;trail.fieldMaterial=2;
                                 trail.scale=.075F;trail.toScale=.42F;trail.alpha=.39F;trail.toAlpha=0;
                                 trail.maxAge=13;trail.vy=.017;trail.windFactor=.31F;
                                 trail.r=.32F;trail.g=.27F;trail.b=.23F;trail.litFactor=.36F;
                              }
                           }
                           p.age++;
                           return p.isExpired();
                        }
                     }
                  );
                  if (!toAdd.isEmpty()) {
                     PARTICLES.addAll(toAdd);
                  }
               }
            }
         }
      }
   }

   public static void clear() {
      ShahedDamageVfx.clear();
      RENDER_CANDIDATES.clear();
      synchronized (PARTICLES) {
         PARTICLES.clear();
      }

      BlastAcoustics.clear();
      AtmosphericSkyGlow.clear();
      ThermalSignatures.clear();
   }

   public static void onLoggingOut(LoggingOut event) {
      clear();
   }

   public static void onLevelUnload(Unload event) {
      if (event.getLevel().isClientSide()) {
         clear();
      }
   }

   public static void onRenderLevelStage(RenderLevelStageEvent event) {
      Stage stage = VfxRenderPipeline.isShaderPackActive() ? Stage.AFTER_LEVEL : Stage.AFTER_WEATHER;
      if (event.getStage() == stage && (stage != Stage.AFTER_LEVEL || !VfxRenderPipeline.isShaderShadowPass())) {
         boolean hasParticles;
         synchronized (PARTICLES) {
            hasParticles = !PARTICLES.isEmpty();
         }

         if (hasParticles) {
            Camera camera = event.getCamera();
            Vec3 camPos = camera.getPosition();
            boolean useSavedFrame = stage == Stage.AFTER_LEVEL && VfxRenderPipeline.hasBlastFrame();
            PoseStack poseStack;
            Matrix4f projMatrix;
            if (useSavedFrame) {
               poseStack = new PoseStack();
               poseStack.last().pose().set(VfxRenderPipeline.blastView());
               projMatrix = VfxRenderPipeline.blastProjection();
            } else {
               poseStack = event.getPoseStack();
               projMatrix = event.getProjectionMatrix();
            }
            float partialTicks = event.getPartialTick();
            LongRangeVisibility visibility = VfxRenderPipeline.isShaderShadowPass()
               ? null
               : new LongRangeVisibility(poseStack.last().pose(), projMatrix, camPos.x, camPos.y, camPos.z);
            Matrix4f savedProj = useSavedFrame ? new Matrix4f(RenderSystem.getProjectionMatrix()) : null;
            VertexSorting savedSort = useSavedFrame ? RenderSystem.getVertexSorting() : null;
            if (useSavedFrame) {
               RenderSystem.setProjectionMatrix(projMatrix, VertexSorting.DISTANCE_TO_ORIGIN);
            }
            PoseStack modelView = RenderSystem.getModelViewStack();
            modelView.pushPose();
            modelView.setIdentity();
            RenderSystem.applyModelViewMatrix();

            try {
               renderParticles(poseStack, camPos, camera, partialTicks, visibility);
            } finally {
               modelView.popPose();
               RenderSystem.applyModelViewMatrix();
               if (useSavedFrame && savedProj != null) {
                  RenderSystem.setProjectionMatrix(savedProj, savedSort);
               }
            }
         }
      }
   }

   public static void registerShader(RegisterShadersEvent event) throws IOException {
      event.registerShader(
         new ShaderInstance(event.getResourceProvider(), new ResourceLocation("fullfud", "vfx_particle"), DefaultVertexFormat.PARTICLE),
         loaded -> particleShader = loaded
      );
   }

   public static int depthSlice(float distance) {
      return (int)(Math.log1p(Math.max(0.0F, distance)) * 20.0);
   }

   private static int softRangeUnits(DroneParticleManager.ExplosionParticle p, float half) {
      if (p.orientation == DroneParticleManager.ParticleOrientation.GROUND_ALIGNED) {
         return 0;
      } else {
         float range = p.orientation == DroneParticleManager.ParticleOrientation.MOTION ? 0.25F : Mth.clamp(half * 0.45F, 0.3F, 6.0F);
         return Math.round(range * 16.0F);
      }
   }

   public static void safeRotateTo(Quaternionf dest, Vector3f from, Vector3f to) {
      if (dest != null) {
         if (from != null && to != null) {
            float fromLenSq = from.lengthSquared();
            float toLenSq = to.lengthSquared();
            if (Float.isFinite(fromLenSq) && Float.isFinite(toLenSq) && !(fromLenSq < 1.0E-4F) && !(toLenSq < 1.0E-4F)) {
               float fromLen = (float)Math.sqrt(fromLenSq);
               float toLen = (float)Math.sqrt(toLenSq);
               float fx = from.x / fromLen;
               float fy = from.y / fromLen;
               float fz = from.z / fromLen;
               float tx = to.x / toLen;
               float ty = to.y / toLen;
               float tz = to.z / toLen;
               if (Float.isFinite(fx) && Float.isFinite(fy) && Float.isFinite(fz) && Float.isFinite(tx) && Float.isFinite(ty) && Float.isFinite(tz)) {
                  float dot = fx * tx + fy * ty + fz * tz;
                  if (!Float.isFinite(dot)) {
                     dest.identity();
                  } else if (dot > 0.999999F) {
                     dest.identity();
                  } else if (dot < -0.999999F) {
                     float ox = 0.0F;
                     float oy = 0.0F;
                     float oz = 1.0F;
                     float crossLen = 0.0F;
                     if (Math.abs(fz) < 0.9F) {
                        ox = fy * 0.0F - fz * 1.0F;
                        oy = fz * 0.0F - fx * 0.0F;
                        oz = fx * 1.0F - fy * 0.0F;
                        crossLen = (float)Math.sqrt(ox * ox + oy * oy + oz * oz);
                     }

                     if (crossLen < 1.0E-4F) {
                        ox = 0.0F;
                        oy = fz;
                        oz = -fy;
                        crossLen = (float)Math.sqrt(ox * ox + fz * fz + oz * oz);
                     }

                     if (crossLen < 1.0E-4F) {
                        ox = 0.0F;
                        oy = 0.0F;
                        oz = 1.0F;
                        crossLen = 1.0F;
                     }

                     dest.setAngleAxis((float) Math.PI, ox / crossLen, oy / crossLen, oz / crossLen);
                  } else {
                     float hx = fx + tx;
                     float hy = fy + ty;
                     float hz = fz + tz;
                     float halfLenSq = hx * hx + hy * hy + hz * hz;
                     if (Float.isFinite(halfLenSq) && !(halfLenSq < 1.0E-8F)) {
                        float ax = fy * hz - fz * hy;
                        float ay = fz * hx - fx * hz;
                        float az = fx * hy - fy * hx;
                        float axisLen = (float)Math.sqrt(ax * ax + ay * ay + az * az);
                        if (Float.isFinite(axisLen) && !(axisLen < 1.0E-6F)) {
                           ax /= axisLen;
                           ay /= axisLen;
                           az /= axisLen;
                           float angle = (float)Math.atan2(axisLen, dot);
                           dest.setAngleAxis(angle, ax, ay, az);
                        } else {
                           dest.identity();
                        }
                     } else {
                        dest.identity();
                     }
                  }
               } else {
                  dest.identity();
               }
            } else {
               dest.identity();
            }
         } else {
            dest.identity();
         }
      }
   }

   private static void forceIdentityModelView() {
      ShaderInstance shader = RenderSystem.getShader();
      if (shader != null) {
         if (shader.MODEL_VIEW_MATRIX != null) {
            shader.MODEL_VIEW_MATRIX.set(IDENTITY_VIEW);
         }

         if (shader.PROJECTION_MATRIX != null) {
            shader.PROJECTION_MATRIX.set(RenderSystem.getProjectionMatrix());
         }
      }
   }

   public static Quaternionf billboardRotationFor(Matrix4f levelPose) {
      return new Quaternionf().setFromNormalized(new Matrix3f(levelPose)).conjugate();
   }

   private static void renderParticles(PoseStack poseStack, Vec3 camPos, Camera camera, float partialTicks, LongRangeVisibility visibility) {
      List<DroneParticleManager.ExplosionParticle> candidates = RENDER_CANDIDATES;
      candidates.clear();
      synchronized (PARTICLES) {
         for (DroneParticleManager.ExplosionParticle p : PARTICLES) {
            if (p.delayTicks == 0 && p.getActiveTexture() != null) {
               double x = Mth.lerp(partialTicks, p.prevX, p.x);
               double y = Mth.lerp(partialTicks, p.prevY, p.y);
               double z = Mth.lerp(partialTicks, p.prevZ, p.z);
               double dx = x - camPos.x;
               double dy = y - camPos.y;
               double dz = z - camPos.z;
               double distSq = dx * dx + dy * dy + dz * dz;
               if (!(distSq > 1.6777216E7) && (visibility == null || visibility.visible(x, y, z, Math.max(p.scale, p.toScale) * 1.5 + 1.0))) {
                  p.renderDistance = (float)Math.sqrt(distSq);
                  candidates.add(p);
               }
            }
         }
      }

      if (!candidates.isEmpty()) {
         candidates.sort(RENDER_ORDER);
         boolean pack = VfxRenderPipeline.isShaderPackActive();
         if (pack) {
            Minecraft.getInstance().getMainRenderTarget().bindWrite(true);
         }

         boolean soft = particleShader != null;
         int depthCopy = soft ? SoftParticleDepth.PARTICLES.capture() : -1;
         VertexFormat vertexFormat = soft ? DefaultVertexFormat.PARTICLE : DefaultVertexFormat.POSITION_TEX_COLOR;
         OPAQUE_BLEND_BASELINE.apply();
         RenderSystem.enableBlend();
         RenderSystem.depthMask(false);
         RenderSystem.enableDepthTest();
         RenderSystem.disableCull();
         if (soft) {
            RenderSystem.setShader(() -> particleShader);
            particleShader.setSampler("DepthSampler", Math.max(0, depthCopy));
            setShaderFloat("SoftParticles", depthCopy > 0 ? 1.0F : 0.0F);
            setShaderFloat("NearPlane", 0.05F);
            setShaderFloat("FarPlane", Minecraft.getInstance().gameRenderer.getDepthFar());
         } else {
            RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
         }

         forceIdentityModelView();
         Matrix3f viewRotation = new Matrix3f(poseStack.last().pose());
         Quaternionf billboardRotation = billboardRotationFor(poseStack.last().pose());
         ResourceLocation currentTex = null;
         DroneParticleManager.BlendMode currentBlend = null;
         BufferBuilder builder = PARTICLE_VERTEX_BUFFER;
         boolean isBuilding = false;

         try {
            float nightBoost = VfxRenderPipeline.nightBoost();
            float dayFactor = VfxRenderPipeline.dayFactor();
            float nightAmount = VfxRenderPipeline.nightAmount();

            for (DroneParticleManager.ExplosionParticle px : candidates) {
               ResourceLocation activeTex = px.getActiveTexture();
               double worldX = Mth.lerp(partialTicks, px.prevX, px.x);
               double worldY = Mth.lerp(partialTicks, px.prevY, px.y);
               double worldZ = Mth.lerp(partialTicks, px.prevZ, px.z);
               double pxx = worldX - camPos.x;
               double py = worldY - camPos.y;
               double pz = worldZ - camPos.z;
               double distSq = pxx * pxx + py * py + pz * pz;
               if (!(distSq > 1.6777216E7)) {
                  float progress = Math.min(1.0F, Math.max(0.0F, (px.age + partialTicks) / px.maxAge));
                  float scaleProgress = (float)Math.pow(progress, Mth.clamp(px.scaleGamma, 0.05F, 8.0F));
                  float curScale = Mth.lerp(scaleProgress, px.scale, px.toScale);
                  float curAlpha = px.alphaAt(partialTicks);
                  float baseR = Mth.lerp(scaleProgress, px.r, px.toRed);
                  float baseG = Mth.lerp(scaleProgress, px.g, px.toGreen);
                  float baseB = Mth.lerp(scaleProgress, px.b, px.toBlue);
                  float lit = Mth.clamp(px.litFactor, 0.0F, 1.0F);
                  if (lit > 0.0F) {
                     VfxLightingRegistry.sampleRadiance(worldX, worldY, worldZ, nightBoost, LIGHT_SAMPLE);
                  } else {
                     LIGHT_SAMPLE[0] = LIGHT_SAMPLE[1] = LIGHT_SAMPLE[2] = 0.0F;
                  }

                  float ambient = lit > 0.0F && px.blendMode == DroneParticleManager.BlendMode.ALPHA
                     ? Mth.lerp(nightAmount, 1.0F, 0.3F)
                     : Mth.lerp(lit, 1.0F, 0.34F + dayFactor * 0.66F);
                  // Smoke reflects incident light through its albedo. Adding radiance
                  // directly makes soot glow white when several VFX lights overlap.
                  boolean reflective = px.blendMode == DroneParticleManager.BlendMode.ALPHA;
                  float shadedR = reflective ? baseR * Math.min(1.35F, ambient + LIGHT_SAMPLE[0] * lit)
                     : baseR * ambient + LIGHT_SAMPLE[0] * lit;
                  float shadedG = reflective ? baseG * Math.min(1.35F, ambient + LIGHT_SAMPLE[1] * lit)
                     : baseG * ambient + LIGHT_SAMPLE[1] * lit;
                  float shadedB = reflective ? baseB * Math.min(1.35F, ambient + LIGHT_SAMPLE[2] * lit)
                     : baseB * ambient + LIGHT_SAMPLE[2] * lit;
                  int r = Mth.clamp((int)(shadedR * 255.0F), 0, 255);
                  int g = Mth.clamp((int)(shadedG * 255.0F), 0, 255);
                  int b = Mth.clamp((int)(shadedB * 255.0F), 0, 255);
                  int a = Mth.clamp((int)(curAlpha * 255.0F), 0, 255);
                  if (a > 2) {
                     float share = DistantModelRendering.farPlaneShare(px.renderDistance);
                     float half = curScale * 0.5F * share;
                     int softUnits = soft ? softRangeUnits(px, half) : -1;
                     if(soft && px.fieldMaterial>0){
                        int phase=(px.fieldMaterial<<12)|Mth.clamp((int)(progress*4095),0,4095);
                        softUnits=(softUnits&65535)|(phase<<16);
                     }
                     if (!activeTex.equals(currentTex) || px.blendMode != currentBlend) {
                        if (isBuilding) {
                           drawParticleBatch(builder);
                           isBuilding = false;
                        }

                        if (px.blendMode != currentBlend) {
                           currentBlend = px.blendMode;
                           boolean additive = currentBlend == DroneParticleManager.BlendMode.ADDITIVE;
                           // The soft shader already multiplied RGB by alpha. Preserve the
                           // resolved scene's alpha, including when Iris has just run a pass.
                           RenderSystem.blendFuncSeparate(soft ? SourceFactor.ONE : SourceFactor.SRC_ALPHA,
                              additive ? DestFactor.ONE : DestFactor.ONE_MINUS_SRC_ALPHA, SourceFactor.ZERO, DestFactor.ONE);
                           if (soft) {
                              setShaderFloat("Additive", additive ? 1.0F : 0.0F);
                           }
                        }

                        currentTex = activeTex;
                        RenderSystem.setShaderTexture(0, activeTex);
                        builder.begin(Mode.QUADS, vertexFormat);
                        isBuilding = true;
                     }

                     poseStack.pushPose();
                     poseStack.translate(pxx * share, py * share, pz * share);
                     if (px.orientation == DroneParticleManager.ParticleOrientation.GROUND_ALIGNED) {
                        Vector3f up = new Vector3f(0.0F, 1.0F, 0.0F);
                        Vector3f norm = new Vector3f(px.normX, px.normY, px.normZ);
                        if (norm.lengthSquared() <= 0.01F) {
                           poseStack.popPose();
                           continue;
                        }

                        norm.normalize();
                        Quaternionf q = new Quaternionf();
                        safeRotateTo(q, up, norm);
                        poseStack.mulPose(q);
                        appendQuad(builder, poseStack, -half, 0.03F, -half, half, 0.03F, half, true, r, g, b, a, softUnits);
                     } else if (px.orientation == DroneParticleManager.ParticleOrientation.MOTION) {
                        Vector3f screenVelocity = viewRotation.transform(new Vector3f((float)px.vx, (float)px.vy, (float)px.vz));
                        float angle = screenVelocity.x * screenVelocity.x + screenVelocity.y * screenVelocity.y > 1.0E-6F
                           ? (float)Math.atan2(-screenVelocity.x, screenVelocity.y)
                           : px.rot;
                        poseStack.mulPose(billboardRotation);
                        poseStack.mulPose(Axis.ZP.rotation(angle));
                        float thickness = half * 0.35F;
                        float length = half * 2.5F;
                        appendQuad(builder, poseStack, -thickness, -length, 0.0F, thickness, length, 0.0F, false, r, g, b, a, softUnits);
                     } else {
                        poseStack.mulPose(billboardRotation);
                        if (Math.abs(px.rot) > 1.0E-4F) {
                           poseStack.mulPose(Axis.ZP.rotation(px.rot+partialTicks*px.rotVel));
                        }

                        appendQuad(builder, poseStack, -half, -half, 0.0F, half, half, 0.0F, false, r, g, b, a, softUnits);
                     }

                     poseStack.popPose();
                  }
               }
            }

            if (isBuilding) {
               drawParticleBatch(builder);
            }
         } finally {
            candidates.clear();
            if (builder.building()) {
               RenderedBuffer unfinished = builder.endOrDiscardIfEmpty();
               if (unfinished != null) {
                  unfinished.release();
               }
            }

            RenderSystem.enableCull();
            RenderSystem.depthMask(true);
            RenderSystem.defaultBlendFunc();
         }
      }
   }

   private static void drawParticleBatch(BufferBuilder builder) {
      RenderedBuffer rendered = builder.endOrDiscardIfEmpty();
      if (rendered != null) {
         BufferUploader.drawWithShader(rendered);
      }
   }

   private static void appendQuad(
      BufferBuilder builder,
      PoseStack poseStack,
      float minX,
      float minY,
      float minZ,
      float maxX,
      float maxY,
      float maxZ,
      boolean horizontal,
      int r,
      int g,
      int b,
      int a,
      int softUnits
   ) {
      Matrix4f pose = poseStack.last().pose();
      if (horizontal) {
         appendVertex(builder, pose, minX, minY, minZ, 0.0F, 0.0F, r, g, b, a, softUnits);
         appendVertex(builder, pose, minX, maxY, maxZ, 0.0F, 1.0F, r, g, b, a, softUnits);
         appendVertex(builder, pose, maxX, maxY, maxZ, 1.0F, 1.0F, r, g, b, a, softUnits);
         appendVertex(builder, pose, maxX, minY, minZ, 1.0F, 0.0F, r, g, b, a, softUnits);
      } else {
         appendVertex(builder, pose, minX, minY, minZ, 0.0F, 1.0F, r, g, b, a, softUnits);
         appendVertex(builder, pose, maxX, minY, minZ, 1.0F, 1.0F, r, g, b, a, softUnits);
         appendVertex(builder, pose, maxX, maxY, maxZ, 1.0F, 0.0F, r, g, b, a, softUnits);
         appendVertex(builder, pose, minX, maxY, maxZ, 0.0F, 0.0F, r, g, b, a, softUnits);
      }
   }

   private static void appendVertex(
      BufferBuilder builder, Matrix4f pose, float x, float y, float z, float u, float v, int r, int g, int b, int a, int softUnits
   ) {
      builder.vertex(pose, x, y, z).uv(u, v).color(r, g, b, a);
      // Packed UV2 contains material bits in the high word and may be negative.
      // BufferBuilder ignores UV2 when the active format has no lightmap element.
      builder.uv2(softUnits & 65535, softUnits >>> 16);

      builder.endVertex();
   }

   private static void setShaderFloat(String name, float value) {
      Uniform uniform = particleShader == null ? null : particleShader.getUniform(name);
      if (uniform != null) {
         uniform.set(value);
      }
   }

   private static ResourceLocation rpgFx(String name) {
      return new ResourceLocation("fullfud", "textures/particle/rpg/" + name + ".png");
   }

   private static ResourceLocation[] rpgFxFrames(String name, int count) {
      ResourceLocation[] frames = new ResourceLocation[count];

      for (int i = 0; i < count; i++) {
         frames[i] = rpgFx(name + "_" + i);
      }

      return frames;
   }

   public static void spawnRpgLaunch(Vec3 muzzle, Vec3 breech, Vec3 heading, Vec3 launcherMotion) {
      Vec3 dir = heading.normalize();
      Vec3 inherited = launcherMotion.scale(0.5);
      List<DroneParticleManager.ExplosionParticle> particles = new ArrayList<>();

      for (int i = 0; i < 10; i++) {
         particles.add(rpgLaunchSmoke(muzzle.add(dir.scale(0.6)), dir.scale(0.8 + (RANDOM.nextDouble() - 0.5) * 0.7), inherited, 0.7F, 3.2F));
      }

      for (int i = 0; i < 14; i++) {
         particles.add(rpgLaunchSmoke(breech, dir.scale(-1.0 - (RANDOM.nextDouble() - 0.5) * 0.8), inherited, 0.9F, 4.0F));
      }

      for (int i = 0; i < 5; i++) {
         Vec3 v = dir.scale(2.0 + (RANDOM.nextDouble() - 0.5) * 1.3).add(scatter(0.4)).add(inherited);
         particles.add(
            new DroneParticleManager.ExplosionParticle(
               muzzle.x,
               muzzle.y,
               muzzle.z,
               v.x,
               v.y,
               v.z,
               0.35F,
               0.001F,
               1.0F,
               1.0F,
               1.0F,
               1.0F,
               1.0F,
               RANDOM.nextFloat() * 6.28F,
               0.0F,
               0,
               20,
               0.008F,
               0.78F,
               false,
               false,
               DroneParticleManager.ParticleOrientation.BILLBOARD,
               DroneParticleManager.BlendMode.ADDITIVE,
               TEX_RPG_EMBER[RANDOM.nextInt(TEX_RPG_EMBER.length)],
               null,
               1,
               0.0F,
               0.0F,
               0.0F,
               1
            )
         );
      }

      for (DroneParticleManager.ExplosionParticle particle : particles) {
         particle.litFactor = particle.blendMode == DroneParticleManager.BlendMode.ADDITIVE ? 0.0F : 0.6F;
      }

      enqueueParticles(particles);
   }

   public static void spawnRpgTrail(Vec3 previous, Vec3 current, Vec3 heading, int age) {
      if (age <= 25) {
         Vec3 dir = heading.normalize();
         List<DroneParticleManager.ExplosionParticle> particles = new ArrayList<>();
         Vec3 path = current.subtract(previous);
         int puffs = Math.min(40, Math.max(1, (int)Math.ceil(path.length() / 0.3)));
         float strength = Mth.clamp((26 - age) / 6.0F, 0.0F, 1.0F);

         for (int i = 0; i < puffs; i++) {
            Vec3 at = previous.add(path.scale((i + RANDOM.nextDouble()) / puffs)).add(scatter(0.02));
            Vec3 v = dir.scale(-0.05).add(scatter(0.02));
            int tone = RPG_SMOKE_TONES[RANDOM.nextInt(RPG_SMOKE_TONES.length)];
            DroneParticleManager.ExplosionParticle puff = new DroneParticleManager.ExplosionParticle(
               at.x,
               at.y,
               at.z,
               v.x,
               v.y,
               v.z,
               0.45F,
               1.6F,
               0.4F * strength,
               0.0F,
               (tone >> 16 & 0xFF) / 255.0F,
               (tone >> 8 & 0xFF) / 255.0F,
               (tone & 0xFF) / 255.0F,
               RANDOM.nextFloat() * 6.28F,
               (RANDOM.nextFloat() - 0.5F) * 0.02F,
               0,
               100 + RANDOM.nextInt(40),
               -6.0E-4F,
               0.96F,
               false,
               false,
               DroneParticleManager.ParticleOrientation.BILLBOARD,
               DroneParticleManager.BlendMode.ALPHA,
               TEX_RPG_SMOKE[RANDOM.nextInt(TEX_RPG_SMOKE.length)],
               null,
               1,
               0.0F,
               0.0F,
               0.0F,
               3
            );
            puff.windFactor = 0.4F;
            particles.add(puff);
         }

         Vec3 tail = current.subtract(dir.scale(0.35));
         DroneParticleManager.ExplosionParticle flame = new DroneParticleManager.ExplosionParticle(
            tail.x,
            tail.y,
            tail.z,
            dir.x * 0.2,
            dir.y * 0.2,
            dir.z * 0.2,
            0.4F * strength + 0.15F,
            0.1F,
            1.0F,
            0.6F,
            1.0F,
            1.0F,
            1.0F,
            RANDOM.nextFloat() * 6.28F,
            0.0F,
            0,
            2,
            0.0F,
            1.0F,
            false,
            false,
            DroneParticleManager.ParticleOrientation.BILLBOARD,
            DroneParticleManager.BlendMode.ADDITIVE,
            TEX_RPG_MUZZLE[RANDOM.nextInt(TEX_RPG_MUZZLE.length)],
            null,
            1,
            0.0F,
            0.0F,
            0.0F,
            1
         );
         flame.litFactor = 0.0F;
         particles.add(flame);
         enqueueParticles(particles);
      }
   }

   public static void spawnRpgImpact(Vec3 at, Vec3 surfaceNormal, byte materialType) {
      boolean onBlock = surfaceNormal.lengthSqr() > 0.5;
      Vec3 up = onBlock ? surfaceNormal : new Vec3(0.0, 1.0, 0.0);
      Vec3 centre = at.add(up.scale(0.3));
      List<DroneParticleManager.ExplosionParticle> particles = new ArrayList<>();
      DroneParticleManager.ExplosionParticle burst = new DroneParticleManager.ExplosionParticle(
         centre.x,
         centre.y,
         centre.z,
         up.x * 0.05,
         up.y * 0.05,
         up.z * 0.05,
         3.5F,
         0.3F,
         1.0F,
         1.0F,
         1.0F,
         1.0F,
         1.0F,
         RANDOM.nextFloat() * 6.28F,
         0.0F,
         0,
         10,
         0.0F,
         1.0F,
         false,
         false,
         DroneParticleManager.ParticleOrientation.BILLBOARD,
         DroneParticleManager.BlendMode.ADDITIVE,
         null,
         TEX_RPG_BURST,
         2,
         0.0F,
         0.0F,
         0.0F,
         1
      );
      burst.litFactor = 0.0F;
      particles.add(burst);

      for (int i = 0; i < 30; i++) {
         Vec3 v = up.scale(0.6 + RANDOM.nextDouble() * 1.0).add(scatter(0.9));
         DroneParticleManager.ExplosionParticle spark = new DroneParticleManager.ExplosionParticle(
            centre.x,
            centre.y,
            centre.z,
            v.x,
            v.y,
            v.z,
            1.0F,
            2.0E-4F,
            1.0F,
            1.0F,
            1.0F,
            1.0F,
            1.0F,
            RANDOM.nextFloat() * 6.28F,
            0.0F,
            0,
            7,
            0.0F,
            0.85F,
            false,
            false,
            DroneParticleManager.ParticleOrientation.BILLBOARD,
            DroneParticleManager.BlendMode.ADDITIVE,
            TEX_RPG_BURST[RANDOM.nextInt(TEX_RPG_BURST.length)],
            null,
            1,
            0.0F,
            0.0F,
            0.0F,
            1
         );
         spark.litFactor = 0.0F;
         particles.add(spark);
      }

      for (int i = 0; i < 20; i++) {
         Vec3 v = up.scale(0.5 + RANDOM.nextDouble() * 0.6).add(scatter(0.6));
         DroneParticleManager.ExplosionParticle ember = new DroneParticleManager.ExplosionParticle(
            centre.x,
            centre.y,
            centre.z,
            v.x,
            v.y,
            v.z,
            0.3F,
            0.03F,
            1.0F,
            1.0F,
            1.0F,
            1.0F,
            1.0F,
            RANDOM.nextFloat() * 6.28F,
            0.0F,
            0,
            50,
            0.02F,
            0.86F,
            true,
            false,
            DroneParticleManager.ParticleOrientation.BILLBOARD,
            DroneParticleManager.BlendMode.ADDITIVE,
            TEX_RPG_EMBER[RANDOM.nextInt(TEX_RPG_EMBER.length)],
            null,
            1,
            0.0F,
            0.0F,
            0.0F,
            1
         );
         ember.litFactor = 0.0F;
         particles.add(ember);
      }

      for (int i = 0; i < 10; i++) {
         Vec3 v = up.scale(0.35 + RANDOM.nextDouble() * 0.3).add(scatter(0.3));
         particles.add(rpgHitSmoke(centre.add(scatter(0.3)), v, 1.2F, 5.5F, 0.6F, 140 + RANDOM.nextInt(40)));
      }

      if (onBlock) {
         for (int i = 0; i < 3; i++) {
            Vec3 v = scatter(0.03);
            particles.add(rpgHitSmoke(centre.add(scatter(1.5).multiply(1.0, 0.15, 1.0)), v, 3.2F, 6.5F, 0.7F, 190 + RANDOM.nextInt(40)));
         }

         DroneParticleManager.MaterialPalette palette = paletteFor(materialType);

         for (int i = 0; i < 12; i++) {
            Vec3 v = up.scale(0.4 + RANDOM.nextDouble() * 0.4).add(scatter(0.3));
            float shade = 0.8F + RANDOM.nextFloat() * 0.3F;
            DroneParticleManager.ExplosionParticle clod = new DroneParticleManager.ExplosionParticle(
               centre.x,
               centre.y,
               centre.z,
               v.x,
               v.y,
               v.z,
               0.25F + RANDOM.nextFloat() * 0.15F,
               0.2F,
               1.0F,
               1.0F,
               palette.debrisRed() * shade,
               palette.debrisGreen() * shade,
               palette.debrisBlue() * shade,
               RANDOM.nextFloat() * 6.28F,
               (RANDOM.nextFloat() - 0.5F) * 0.4F,
               0,
               90,
               0.04F,
               0.98F,
               true,
               false,
               DroneParticleManager.ParticleOrientation.BILLBOARD,
               DroneParticleManager.BlendMode.ALPHA,
               TEX_DEBRIS[RANDOM.nextInt(TEX_DEBRIS.length)],
               null,
               1,
               0.0F,
               0.0F,
               0.0F,
               2
            );
            particles.add(clod);
         }

         for (int i = 0; i < 6; i++) {
            Vec3 v = up.scale(0.3 + RANDOM.nextDouble() * 0.25).add(scatter(0.12));
            DroneParticleManager.ExplosionParticle dust = rpgHitSmoke(centre, v, 1.5F, 4.0F, 0.5F, 70 + RANDOM.nextInt(30));
            dust.r = palette.dustRed();
            dust.g = palette.dustGreen();
            dust.b = palette.dustBlue();
            dust.toRed = dust.r;
            dust.toGreen = dust.g;
            dust.toBlue = dust.b;
            particles.add(dust);
         }
      }

      enqueueParticles(particles);
   }

   private static DroneParticleManager.ExplosionParticle rpgHitSmoke(Vec3 at, Vec3 v, float scale, float toScale, float alpha, int life) {
      int tone = RPG_HIT_SMOKE_TONES[RANDOM.nextInt(RPG_HIT_SMOKE_TONES.length)];
      DroneParticleManager.ExplosionParticle smoke = new DroneParticleManager.ExplosionParticle(
         at.x,
         at.y,
         at.z,
         v.x,
         v.y,
         v.z,
         scale,
         toScale,
         alpha,
         0.0F,
         (tone >> 16 & 0xFF) / 255.0F,
         (tone >> 8 & 0xFF) / 255.0F,
         (tone & 0xFF) / 255.0F,
         RANDOM.nextFloat() * 6.28F,
         (RANDOM.nextFloat() - 0.5F) * 0.02F,
         0,
         life,
         -5.0E-4F,
         0.8F,
         false,
         false,
         DroneParticleManager.ParticleOrientation.BILLBOARD,
         DroneParticleManager.BlendMode.ALPHA,
         TEX_RPG_SMOKE[RANDOM.nextInt(TEX_RPG_SMOKE.length)],
         null,
         1,
         0.0F,
         0.0F,
         0.0F,
         3
      );
      smoke.windFactor = 0.5F;
      smoke.litFactor = 0.8F;
      return smoke;
   }

   private static DroneParticleManager.ExplosionParticle rpgLaunchSmoke(Vec3 at, Vec3 along, Vec3 inherited, float scale, float toScale) {
      Vec3 v = along.add(scatter(0.2)).add(inherited);
      int tone = RPG_SMOKE_TONES[RANDOM.nextInt(RPG_SMOKE_TONES.length)];
      DroneParticleManager.ExplosionParticle smoke = new DroneParticleManager.ExplosionParticle(
         at.x,
         at.y,
         at.z,
         v.x,
         v.y,
         v.z,
         scale,
         toScale,
         0.75F,
         0.0F,
         (tone >> 16 & 0xFF) / 255.0F,
         (tone >> 8 & 0xFF) / 255.0F,
         (tone & 0xFF) / 255.0F,
         RANDOM.nextFloat() * 6.28F,
         (RANDOM.nextFloat() - 0.5F) * 0.03F,
         0,
         100 + RANDOM.nextInt(40),
         -8.0E-4F,
         0.72F,
         false,
         false,
         DroneParticleManager.ParticleOrientation.BILLBOARD,
         DroneParticleManager.BlendMode.ALPHA,
         TEX_RPG_SMOKE[RANDOM.nextInt(TEX_RPG_SMOKE.length)],
         null,
         1,
         0.0F,
         0.0F,
         0.0F,
         3
      );
      smoke.windFactor = 0.5F;
      return smoke;
   }

   private static Vec3 scatter(double amount) {
      return new Vec3((RANDOM.nextDouble() - 0.5) * 2.0 * amount, (RANDOM.nextDouble() - 0.5) * 2.0 * amount, (RANDOM.nextDouble() - 0.5) * 2.0 * amount);
   }

   public static void spawnFlamingoBurnoutPuff(Vec3 prevAnchor, Vec3 currentAnchor, Vec3 forward, float fadeFactor, float speed) {
   }

   private static ResourceLocation[] shahedFxFrames(String name, int count) {
      ResourceLocation[] frames = new ResourceLocation[count];

      for (int i = 0; i < count; i++) {
         frames[i] = new ResourceLocation("fullfud", "textures/particle/shahed/" + name + "_" + i + ".png");
      }

      return frames;
   }

   public static void spawnShahedBoosterIgnition(Vec3 nozzle, Vec3 forward) {
      Vec3 back = forward.normalize().scale(-1.0);
      List<DroneParticleManager.ExplosionParticle> particles = new ArrayList<>();

      for (int i = 0; i < 18; i++) {
         double a = RANDOM.nextDouble() * Math.PI * 2.0;
         double out = 0.12 + RANDOM.nextDouble() * 0.22;
         Vec3 v = new Vec3(Math.cos(a) * out, 0.01 + RANDOM.nextDouble() * 0.03, Math.sin(a) * out).add(back.x * 0.18, 0.0, back.z * 0.18);
         particles.add(shahedSmoke(nozzle.add(scatter(0.4)).add(0.0, -0.6, 0.0), v, 1.0F, 3.6F, 0.85F, 120 + RANDOM.nextInt(60)));
      }

      for (int i = 0; i < 12; i++) {
         Vec3 v = back.scale(0.25 + RANDOM.nextDouble() * 0.35).add(scatter(0.25)).add(0.0, 0.12, 0.0);
         DroneParticleManager.ExplosionParticle spark = new DroneParticleManager.ExplosionParticle(
            nozzle.x,
            nozzle.y,
            nozzle.z,
            v.x,
            v.y,
            v.z,
            0.22F,
            0.12F,
            1.0F,
            0.6F,
            1.0F,
            1.0F,
            1.0F,
            RANDOM.nextFloat() * 6.28F,
            0.0F,
            0,
            14 + RANDOM.nextInt(10),
            0.03F,
            0.94F,
            false,
            false,
            DroneParticleManager.ParticleOrientation.BILLBOARD,
            DroneParticleManager.BlendMode.ADDITIVE,
            TEX_SHAHED_SPARK[RANDOM.nextInt(TEX_SHAHED_SPARK.length)],
            null,
            1,
            0.0F,
            0.0F,
            0.0F,
            1
         );
         spark.litFactor = 0.0F;
         particles.add(spark);
      }

      enqueueParticles(particles);
   }

   public static void spawnShahedBoosterPlume(Vec3 previous, Vec3 current, Vec3 forward, float strength) {
      Vec3 dir = forward.normalize();
      List<DroneParticleManager.ExplosionParticle> particles = new ArrayList<>();
      Vec3 path = current.subtract(previous);
      int puffs = Math.min(30, Math.max(2, (int)Math.ceil(path.length() / 0.33)));

      for (int i = 0; i < puffs; i++) {
         Vec3 at = previous.add(path.scale((i + RANDOM.nextDouble()) / puffs)).add(scatter(0.06));
         Vec3 v = dir.scale(-0.08).add(scatter(0.025)).add(0.0, 0.008, 0.0);
         particles.add(shahedSmoke(at, v, 0.55F, 2.4F + RANDOM.nextFloat() * 0.8F, 0.8F * strength, 80 + RANDOM.nextInt(50)));
      }

      for (int i = 0; i < 3; i++) {
         Vec3 at = current.subtract(dir.scale(0.15 + i * 0.32)).add(scatter(0.04));
         DroneParticleManager.ExplosionParticle flame = new DroneParticleManager.ExplosionParticle(
            at.x,
            at.y,
            at.z,
            -dir.x * 0.1,
            -dir.y * 0.1,
            -dir.z * 0.1,
            (0.85F - i * 0.2F) * (0.5F + 0.5F * strength),
            0.25F,
            1.0F,
            0.4F,
            1.0F,
            1.0F,
            1.0F,
            RANDOM.nextFloat() * 6.28F,
            0.0F,
            0,
            2,
            0.0F,
            1.0F,
            false,
            false,
            DroneParticleManager.ParticleOrientation.BILLBOARD,
            DroneParticleManager.BlendMode.ADDITIVE,
            TEX_SHAHED_FLAME[RANDOM.nextInt(TEX_SHAHED_FLAME.length)],
            null,
            1,
            0.0F,
            0.0F,
            0.0F,
            1
         );
         flame.litFactor = 0.0F;
         particles.add(flame);
      }

      enqueueParticles(particles);
   }

   private static DroneParticleManager.ExplosionParticle shahedSmoke(Vec3 at, Vec3 v, float startSize, float endSize, float alpha, int life) {
      int tone = SHAHED_SMOKE_TONES[RANDOM.nextInt(SHAHED_SMOKE_TONES.length)];
      DroneParticleManager.ExplosionParticle puff = new DroneParticleManager.ExplosionParticle(
         at.x,
         at.y,
         at.z,
         v.x,
         v.y,
         v.z,
         startSize,
         endSize,
         alpha,
         0.0F,
         (tone >> 16 & 0xFF) / 255.0F,
         (tone >> 8 & 0xFF) / 255.0F,
         (tone & 0xFF) / 255.0F,
         RANDOM.nextFloat() * 6.28F,
         (RANDOM.nextFloat() - 0.5F) * 0.02F,
         0,
         life,
         -8.0E-4F,
         0.95F,
         false,
         false,
         DroneParticleManager.ParticleOrientation.BILLBOARD,
         DroneParticleManager.BlendMode.ALPHA,
         TEX_SHAHED_SMOKE[RANDOM.nextInt(TEX_SHAHED_SMOKE.length)],
         null,
         1,
         0.0F,
         0.0F,
         0.0F,
         3
      );
      puff.windFactor = 0.5F;
      puff.litFactor = 0.6F;
      return puff;
   }

   public static enum BlendMode {
      ADDITIVE,
      ALPHA;
   }

   public static class ExplosionParticle {
      public double x;
      public double y;
      public double z;
      public double prevX;
      public double prevY;
      public double prevZ;
      public double vx;
      public double vy;
      public double vz;
      public float scale;
      public float toScale;
      public float alpha;
      public float toAlpha;
      public float r;
      public float g;
      public float b;
      public float toRed;
      public float toGreen;
      public float toBlue;
      public float scaleGamma = 1.0F;
      public float alphaGamma = 1.0F;
      public int fadeInTicks;
      public float rot;
      public float rotVel;
      public int age;
      public int maxAge;
      private int capacityFadeStartAge = -1;
      public int delayTicks;
      public float gravity;
      public float drag;
      public boolean stopsOnGround;
      public boolean emitsSmoke;
      public boolean blastParticle;
      public int fieldMaterial,fieldBounces;
      public int smokeEmissionIntervalTicks = 2;
      public DroneParticleManager.ParticleOrientation orientation;
      public DroneParticleManager.BlendMode blendMode;
      public ResourceLocation staticTexture;
      public ResourceLocation[] animFrames;
      public int frameDelay;
      public float normX;
      public float normY;
      public float normZ;
      public int renderLayer;
      public float litFactor = 1.0F;
      public float renderDistance;
      private float sliceDistance = Float.NaN;
      private int slice;
      public float windFactor;
      public float buoyancy;
      public int settleTicks;
      public int noiseSeed;
      public double plumeCeilingY = Double.NaN;

      int renderSlice() {
         if (this.sliceDistance != this.renderDistance) {
            this.sliceDistance = this.renderDistance;
            this.slice = DroneParticleManager.depthSlice(this.renderDistance);
         }

         return this.slice;
      }

      public ExplosionParticle(
         double x,
         double y,
         double z,
         double vx,
         double vy,
         double vz,
         float scale,
         float toScale,
         float alpha,
         float toAlpha,
         float r,
         float g,
         float b,
         float rot,
         float rotVel,
         int age,
         int maxAge,
         float gravity,
         float drag,
         boolean stopsOnGround,
         boolean emitsSmoke,
         DroneParticleManager.ParticleOrientation orientation,
         DroneParticleManager.BlendMode blendMode,
         ResourceLocation staticTexture,
         ResourceLocation[] animFrames,
         int frameDelay,
         float normX,
         float normY,
         float normZ
      ) {
         this(
            x,
            y,
            z,
            vx,
            vy,
            vz,
            scale,
            toScale,
            alpha,
            toAlpha,
            r,
            g,
            b,
            rot,
            rotVel,
            age,
            maxAge,
            gravity,
            drag,
            stopsOnGround,
            emitsSmoke,
            orientation,
            blendMode,
            staticTexture,
            animFrames,
            frameDelay,
            normX,
            normY,
            normZ,
            0
         );
      }

      public ExplosionParticle(
         double x,
         double y,
         double z,
         double vx,
         double vy,
         double vz,
         float scale,
         float toScale,
         float alpha,
         float toAlpha,
         float r,
         float g,
         float b,
         float rot,
         float rotVel,
         int age,
         int maxAge,
         float gravity,
         float drag,
         boolean stopsOnGround,
         boolean emitsSmoke,
         DroneParticleManager.ParticleOrientation orientation,
         DroneParticleManager.BlendMode blendMode,
         ResourceLocation staticTexture,
         ResourceLocation[] animFrames,
         int frameDelay,
         float normX,
         float normY,
         float normZ,
         int renderLayer
      ) {
         this.x = x;
         this.y = y;
         this.z = z;
         this.prevX = x;
         this.prevY = y;
         this.prevZ = z;
         this.vx = vx;
         this.vy = vy;
         this.vz = vz;
         this.scale = scale;
         this.toScale = toScale;
         this.alpha = alpha;
         this.toAlpha = toAlpha;
         this.r = r;
         this.g = g;
         this.b = b;
         this.toRed = r;
         this.toGreen = g;
         this.toBlue = b;
         this.rot = rot;
         this.rotVel = rotVel;
         this.maxAge = Math.max(1, maxAge);
         this.age = Math.max(0, Math.min(age, this.maxAge - 1));
         this.gravity = gravity;
         this.drag = drag;
         this.stopsOnGround = stopsOnGround;
         this.emitsSmoke = emitsSmoke;
         this.orientation = orientation;
         this.blendMode = blendMode;
         this.staticTexture = staticTexture;
         this.animFrames = animFrames;
         this.frameDelay = Math.max(1, frameDelay);
         this.normX = normX;
         this.normY = normY;
         this.normZ = normZ;
         this.renderLayer = renderLayer;
      }

      public boolean isExpired() {
         return this.age >= this.maxAge || this.capacityFadeStartAge >= 0 && this.age - this.capacityFadeStartAge >= 10;
      }

      public float alphaAt(float partialTicks) {
         float renderAge = this.age + Mth.clamp(partialTicks, 0.0F, 1.0F);
         float progress = Mth.clamp(renderAge / this.maxAge, 0.0F, 1.0F);
         float alphaProgress = (float)Math.pow(progress, Mth.clamp(this.alphaGamma, 0.05F, 8.0F));
         float fadeIn = this.fadeInTicks > 0 ? Mth.clamp(renderAge / this.fadeInTicks, 0.0F, 1.0F) : 1.0F;
         float remaining = this.capacityFadeStartAge < 0 ? 1.0F : Mth.clamp(1.0F - (renderAge - this.capacityFadeStartAge) / 10.0F, 0.0F, 1.0F);
         float capacityFade = remaining * remaining * (3.0F - 2.0F * remaining);
         return Mth.clamp(Mth.lerp(alphaProgress, this.alpha, this.toAlpha) * fadeIn * capacityFade, 0.0F, 1.0F);
      }

      public ResourceLocation getActiveTexture() {
         if (this.staticTexture != null) {
            return this.staticTexture;
         } else if (this.animFrames != null && this.animFrames.length > 0) {
            int rawIdx = this.age / this.frameDelay % this.animFrames.length;
            int frameIdx = (rawIdx + this.animFrames.length) % this.animFrames.length;
            return this.animFrames[frameIdx];
         } else {
            return null;
         }
      }
   }

   public record ExplosionVisualProfile(
      float visualScale,
      int fireParticles,
      int smokeParticles,
      int sparkParticles,
      int debrisParticles,
      int dustParticles,
      float haloRadius,
      int haloLifetimeTicks,
      float lightRadius,
      float lightIntensity,
      float soundScale,
      byte explosionType,
      float nominalChargeKg
   ) {
      public boolean heavy() {
         return this.visualScale >= 2.5F;
      }

      public boolean flamingo() {
         return this.explosionType == 3;
      }

      public int particleBudget() {
         int fragmentedFireball = this.heavy() ? (this.flamingo() ? 130 : 65) : 0;
         return 160 + this.fireParticles + this.smokeParticles + this.sparkParticles + this.debrisParticles + this.dustParticles + fragmentedFireball;
      }
   }

   private record MaterialPalette(float debrisRed, float debrisGreen, float debrisBlue, float dustRed, float dustGreen, float dustBlue) {
   }

   public static enum ParticleOrientation {
      BILLBOARD,
      GROUND_ALIGNED,
      MOTION;
   }
}
