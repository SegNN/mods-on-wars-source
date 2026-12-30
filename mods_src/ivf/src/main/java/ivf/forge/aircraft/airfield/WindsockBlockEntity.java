package ivf.forge.aircraft.airfield;

import ivf.aircraft.airfield.AirfieldWind;
import ivf.aircraft.airfield.Windsock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public final class WindsockBlockEntity extends BlockEntity {
   public static final double SWIVEL = 5.0;
   public static final double TURN = 1.2;
   public static final double FILL = 0.7;
   private double knots = -1.0;
   private double direction;
   private double flutter;
   private double gust;
   private double lastKnots;
   private double lastDirection;
   private double lastFlutter;
   public static volatile double forcedKnots = Double.NaN;
   public static volatile double forcedDirection = 0.0;

   public WindsockBlockEntity(BlockPos pos, BlockState state) {
      super((BlockEntityType)AirfieldRegistry.WINDSOCK_ENTITY.get(), pos, state);
   }

   void clientTick() {
      if (this.level != null) {
         AirfieldWind.Sample w = !Double.isNaN(forcedKnots)
            ? forced()
            : AirfieldWeather.windAt(this.level, this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 5.0, this.worldPosition.getZ() + 0.5);
         double target = w.knots();
         double to = Math.atan2(w.x(), w.z());
         this.lastKnots = this.knots < 0.0 ? target : this.knots;
         this.lastDirection = this.knots < 0.0 ? to : this.direction;
         this.lastFlutter = this.flutter;
         if (this.knots < 0.0) {
            this.knots = target;
            this.direction = to;
         } else {
            this.knots = Windsock.approach(this.knots, target, 0.7, 0.05);
            if (target > 0.5) {
               this.direction = Windsock.approachAngle(this.direction, to, 1.2, 0.05);
            }
         }

         this.gust = w.gust();
         this.flutter = this.flutter + 0.05 * (1.5 + 0.45 * this.knots);
      }
   }

   public double knots(float partial) {
      return this.lastKnots + (this.knots - this.lastKnots) * partial;
   }

   public double direction(float partial) {
      return this.lastDirection + Math.IEEEremainder(this.direction - this.lastDirection, Math.PI * 2) * partial;
   }

   public double flutter(float partial) {
      return this.lastFlutter + (this.flutter - this.lastFlutter) * partial;
   }

   public double gust() {
      return this.gust;
   }

   public boolean live() {
      return this.knots >= 0.0;
   }

   public AABB getRenderBoundingBox() {
      return new AABB(
         this.worldPosition.getX() - 3,
         this.worldPosition.getY(),
         this.worldPosition.getZ() - 3,
         this.worldPosition.getX() + 4,
         this.worldPosition.getY() + 6.5,
         this.worldPosition.getZ() + 4
      );
   }

   static AirfieldWind.Sample forced() {
      return new AirfieldWind.Sample(
         Math.sin(forcedDirection) * forcedKnots * 0.514444, Math.cos(forcedDirection) * forcedKnots * 0.514444, forcedKnots * 0.514444, 0.0
      );
   }
}
