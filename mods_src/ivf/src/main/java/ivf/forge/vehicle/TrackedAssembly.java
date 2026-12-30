package ivf.forge.vehicle;

import ivf.forge.ForgeAssemblyBinding;
import ivf.forge.ForgeTerrainBridge;
import ivf.humvee.ParkedPoseGate;
import ivf.humvee.VehiclePoseBuffer;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.bridge.BlockColliderCache;
import ivf.physics.bridge.CollisionBox;
import ivf.physics.math.Vec3;
import ivf.physics.tracks.Bmp2Rig;
import ivf.physics.tracks.TrackedSpec;
import ivf.physics.world.PhysicsWorld;
import ivf.physics.world.WorldSnapshot;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.network.PacketDistributor;

public final class TrackedAssembly implements VehicleWorld.Auxiliary {
   private final Bmp2Entity entity;
   private final VehicleWorld owner;
   private final Bmp2Rig rig;
   private final boolean chain;
   private final ForgeAssemblyBinding binding;
   private final List<BodyHandle> bodies;
   private final VehiclePoseBuffer timeline = new VehiclePoseBuffer();
   private final ParkedPoseGate publication = new ParkedPoseGate();
   private final TrackedBallistics ballistics;
   private Map<String, BodyState> last = Map.of();
   private long step = -1L;
   private final VehicleWorld.Drivable drivable;
   public static final boolean CLIMB_ASSIST = true;

   public TrackedAssembly(Bmp2Entity entity, VehicleWorld owner) {
      this.entity = entity;
      this.owner = owner;
      PhysicsWorld world = owner.physics();
      this.chain = entity.chain();
      Vec3 origin = new Vec3(entity.getX(), entity.getY(), entity.getZ());
      TrackedSpec spec = entity.spec();
      Object tag = world.tagHooks(entity);

      try {
         this.rig = this.chain
            ? Bmp2Rig.spawnChain(world, entity.physicsId(), spec, origin, entity.initialRotation(), Vec3.ZERO, Vec3.ZERO)
            : Bmp2Rig.spawnGameplay(world, entity.physicsId(), spec, origin, entity.initialRotation(), Vec3.ZERO, Vec3.ZERO);
      } finally {
         world.tagHooks(tag);
      }

      this.rig.bindGround(new ru.front.field.TrackSurface(entity.level()));
      this.bodies = this.rig.bodies();
      if (!entity.level().isClientSide) {
         this.rig.setClimbAssist(true);
      }

      this.rig.water().field(new WaterColumns(entity.level()));
      this.rig.water().authority(!entity.level().isClientSide);
      this.ballistics = new TrackedBallistics(this);
      if (!entity.level().isClientSide) {
         entity.restorePhysics(world, this.bodies);
      }

      if (!entity.level().isClientSide && entity.exhibit()) {
         world.setContactPeer(this.bodies, VehicleWorld.exhibitKey(entity));
      }

      this.binding = new ForgeAssemblyBinding(world, entity, this.rig.hull(), this.bodies);
      this.binding.presentationSupports(this.rig.rollers().stream().map(Bmp2Rig.Roller::body).toList());
      if (entity.level().isClientSide) {
         this.timeline.serverTimeline();
         this.binding.renderTimeline(this.timeline, owner::clientRenderTick);
      }

      this.drivable = this.chain ? null : new TrackedAssembly.Driving();
      owner.attach(this);
   }

   @Override
   public VehicleWorld.Drivable drivable() {
      return this.drivable;
   }

   double[] driverAim() {
      BodyState hull = this.last.get(this.rig.hull().id());
      BodyState turret = this.last.get(this.rig.turret().id());
      BodyState gun = this.last.get(this.rig.gun().id());
      if (hull != null && turret != null && gun != null) {
         Vec3 cradle = turret.rotation().conjugate().multiply(gun.rotation()).rotate(Vec3.Z);
         Vec3 ring = hull.rotation().conjugate().multiply(turret.rotation()).rotate(Vec3.Z);
         return new double[]{Math.toDegrees(Math.atan2(ring.x(), ring.z())), Math.toDegrees(Math.asin(Math.max(-1.0, Math.min(1.0, cradle.y()))))};
      } else {
         return null;
      }
   }

   public VehicleWorld owner() {
      return this.owner;
   }

   public Bmp2Rig rig() {
      return this.rig;
   }

   public VehiclePoseBuffer timeline() {
      return this.owner.drawnTimeline(this.entity, this.timeline);
   }

   public boolean chain() {
      return this.chain;
   }

   public TrackedBallistics ballistics() {
      return this.ballistics;
   }

   public Bmp2Entity entity() {
      return this.entity;
   }

   @Override
   public List<BodyHandle> bodies() {
      return this.bodies;
   }

   @Override
   public ForgeAssemblyBinding binding() {
      return this.binding;
   }

   @Override
   public void beforeStep() {
      this.entity.beforePhysicsStep();
   }

   @Override
   public void afterTick(List<WorldSnapshot> history) {
      WorldSnapshot now = this.owner.physics().snapshot();
      LinkedHashMap<String, BodyState> poses = new LinkedHashMap<>();

      for (BodyHandle b : this.bodies) {
         poses.put(b.id(), now.bodies().get(b.id()));
      }

      this.last = Map.copyOf(poses);
      this.step = now.step();
      this.rig.setClimbAssist(true);
      this.entity.positionPassengers();
      TrackedAssembly.Telemetry telemetry = new TrackedAssembly.Telemetry(
         this.entity.seatMap(),
         this.entity.running(),
         this.entity.parking(),
         this.entity.weapons().selected().ordinal(),
         this.entity.weapons().loads(),
         this.entity.weapons().reloading(),
         this.entity.damageMask(),
         this.entity.crew().mask(),
         this.entity.crew().times(),
         this.entity.weapons().jam() != 0
      );
      if (this.publication.shouldSend(this.entity.level().getGameTime(), this.last, telemetry, this.entity.parking())) {
         TrackedNetwork.State state = this.packet(history);
         TrackedNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> this.entity), state);
      }
   }

   public TrackedNetwork.State packet(List<WorldSnapshot> history) {
      ArrayList<TrackedNetwork.Pose> frames = new ArrayList<>();

      for (WorldSnapshot shot : history.isEmpty() ? List.of(this.owner.physics().snapshot()) : history) {
         ArrayList<TrackedNetwork.Part> poses = new ArrayList<>();

         for (BodyHandle b : this.bodies) {
            BodyState s = shot.bodies().get(b.id());
            poses.add(new TrackedNetwork.Part(s.position(), s.rotation()));
         }

         BodyState root = shot.bodies().get(this.rig.hull().id());
         frames.add(new TrackedNetwork.Pose(shot.step(), root.linearVelocity(), root.angularVelocity(), poses));
      }

      return new TrackedNetwork.State(
         this.entity.getId(),
         this.entity.getUUID(),
         frames,
         this.entity.seatMap(),
         this.entity.running(),
         this.entity.parking(),
         this.entity.weapons().selected().ordinal(),
         this.entity.weapons().loads(),
         this.entity.weapons().reloads(),
         this.entity.damageMask(),
         this.entity.crew().mask(),
         this.entity.crew().times(),
         this.entity.weapons().jam()
      );
   }

   public void receive(TrackedNetwork.State state) {
      if (this.entity.level().isClientSide && this.entity.getUUID().equals(state.uuid())) {
         if (state.poses().get(0).parts().size() != this.bodies.size()) {
            if (!this.entity.follow(state)) {
               throw new IllegalArgumentException("BMP-2 body inventory");
            }
         } else if (state.poses().get(state.poses().size() - 1).step() > this.step) {
            ArrayList<WorldSnapshot> frames = new ArrayList<>();
            PhysicsWorld world = this.owner.physics();

            for (TrackedNetwork.Pose pose : state.poses()) {
               if (pose.parts().size() != this.bodies.size()) {
                  throw new IllegalArgumentException("BMP-2 body inventory");
               }

               LinkedHashMap<String, BodyState> map = new LinkedHashMap<>();

               for (int i = 0; i < this.bodies.size(); i++) {
                  BodyHandle b = this.bodies.get(i);
                  TrackedNetwork.Part p = pose.parts().get(i);
                  Vec3 center = p.position().add(p.rotation().rotate(world.definition(b).mass().center()));
                  map.put(b.id(), new BodyState(p.position(), p.rotation(), center, pose.velocity(), pose.omega(), true));
               }

               frames.add(new WorldSnapshot(world.snapshot().worldId(), 0L, pose.step(), pose.step() * world.config().fixedStep(), map));
            }

            this.timeline.accept(frames, Set.copyOf(this.bodies), this.owner.arrivalClock());
            this.binding.invalidateRendering();
            this.last = frames.get(frames.size() - 1).bodies();
            this.step = frames.get(frames.size() - 1).step();
            this.entity.receive(state);
         }
      }
   }

   @Override
   public Map<BodyHandle, BodyState> replicaPoses(long clientTick) {
      WorldSnapshot poses = this.timeline.ready(this.bodies)
         ? this.timeline.sample(clientTick, this.rig.hull().id()).snapshot()
         : this.owner.physics().snapshot();
      LinkedHashMap<BodyHandle, BodyState> map = new LinkedHashMap<>();

      for (BodyHandle b : this.bodies) {
         map.put(b, poses.bodies().get(b.id()));
      }

      return map;
   }

   @Override
   public void afterClientTick() {
      this.entity.positionPassengers();
   }

   @Override
   public boolean cameApart() {
      BodyState hull = this.last.get(this.rig.hull().id());
      if (hull == null) {
         return false;
      } else {
         this.entity.remember(Map.of(this.rig.hull().id(), hull, this.rig.barrel().id(), hull));
         this.last = Map.of();
         return true;
      }
   }

   @Override
   public void release(boolean faulted) {
      if (!this.last.isEmpty()) {
         this.entity.remember(this.last);
      }

      if (!faulted) {
         this.rig.close();
      }
   }

   private final class Driving implements VehicleWorld.Drivable {
      private final List<BodyHandle> held;
      private final List<String> layout;

      Driving() {
         HashSet<BodyHandle> apart = new HashSet<>(
            List.of(TrackedAssembly.this.rig.turret(), TrackedAssembly.this.rig.gun(), TrackedAssembly.this.rig.barrel())
         );

         for (Bmp2Rig.Hatch hatch : TrackedAssembly.this.rig.hatches()) {
            apart.add(hatch.body());
         }

         this.held = TrackedAssembly.this.bodies.stream().filter(b -> !apart.contains(b)).toList();
         this.layout = TrackedAssembly.this.bodies.stream().map(BodyHandle::id).toList();
      }

      @Override
      public Entity entity() {
         return TrackedAssembly.this.entity;
      }

      @Override
      public List<BodyHandle> stepped() {
         return TrackedAssembly.this.bodies;
      }

      @Override
      public List<BodyHandle> held() {
         return this.held;
      }

      @Override
      public BodyHandle root() {
         return TrackedAssembly.this.rig.hull();
      }

      @Override
      public List<String> layout() {
         return this.layout;
      }

      @Override
      public ForgeAssemblyBinding binding() {
         return TrackedAssembly.this.binding;
      }

      @Override
      public boolean live() {
         return TrackedAssembly.this.owner.attached(TrackedAssembly.this);
      }

      @Override
      public boolean allowed() {
         return !TrackedAssembly.this.entity.displayFrozen() && !TrackedAssembly.this.entity.exhibit();
      }

      @Override
      public Player driver() {
         return TrackedAssembly.this.entity.getControllingPassenger() instanceof Player p ? p : null;
      }

      @Override
      public boolean ready() {
         return TrackedAssembly.this.timeline.ready(TrackedAssembly.this.bodies);
      }

      @Override
      public boolean layTerrain(ForgeTerrainBridge terrain) {
         try {
            CollisionBox envelope = terrain.sweepEnvelope(TrackedAssembly.this.bodies, 150.0);
            CollisionBox lookahead = TrackedAssembly.this.rig.ledgeLookahead().map(a -> new CollisionBox(a.minimum(), a.maximum())).orElse(null);
            return terrain.available(envelope) && terrain.prepareBounds(List.of(envelope), Collections.singletonList(lookahead)) > 0;
         } catch (BlockColliderCache.UnavailableRegionException var4) {
            return false;
         }
      }

      @Override
      public Object input() {
         TrackedAssembly.this.entity.predictAim();
         return VehicleWorld.localInput(TrackedAssembly.this.entity);
      }

      @Override
      public void step(Object input) {
         TrackedAssembly.this.entity.predictStep((Bmp2Entity.PredictInput)input);
      }

      @Override
      public void send(Map<String, BodyState> pose, long sequence) {
         LinkedHashMap<Integer, BodyState> packet = new LinkedHashMap<>();

         for (int i = 0; i < this.layout.size(); i++) {
            BodyState state = pose.get(this.layout.get(i));
            if (state != null) {
               packet.put(i, state);
            }
         }

         VehicleNetwork.CHANNEL
            .sendToServer(new VehicleNetwork.AuxDrive(TrackedAssembly.this.entity.getId(), TrackedAssembly.this.entity.getUUID(), sequence, packet, 0));
      }

      @Override
      public void climbAssist(boolean enabled) {
         TrackedAssembly.this.rig.setClimbAssist(true);
      }
   }

   private record Telemetry(
      Map<UUID, Integer> seats,
      boolean running,
      boolean parking,
      int selected,
      List<Integer> loads,
      int reloading,
      int damage,
      int hatches,
      List<Float> hatchTimes,
      boolean jammed
   ) {
   }
}
