package ivf.aircraft.heli;

final class TailRotor {
   final TailRotorData data;
   final Inflow inflow;
   private final double sigma;
   private final double area;
   private final double b;
   double thrust;
   double hForce;
   double torque;
   double power;

   TailRotor(TailRotorData data) {
      this.data = data;
      this.sigma = data.solidity();
      this.area = data.discArea();
      this.b = data.tipLoss();
      this.inflow = new Inflow(data.radius(), data.inducedFactor());
   }

   void step(double dt, double omega, double rho, double climb, double edgewise, double theta) {
      double tip = omega * this.data.radius();
      if (tip < 1.0) {
         this.thrust = this.hForce = this.torque = this.power = 0.0;
         this.inflow.update(dt, rho, 0.0, 0.0, climb, edgewise);
      } else {
         double mu = edgewise / tip;
         double lambda = (climb + this.inflow.v) / tip;
         double a = this.data.liftSlope();
         double linear = this.sigma
            * a
            / 2.0
            * (theta * (this.b * this.b * this.b / 3.0 + mu * mu * this.b / 2.0) - this.data.twist() * mu * mu / 8.0 - this.b * this.b * lambda / 2.0);
         double top = this.data.maxLoading() * this.sigma;
         double ct = top * Math.tanh(linear / top);
         double sech = 1.0 - Math.tanh(linear / top) * Math.tanh(linear / top);
         double dyn = rho * this.area * tip * tip;
         this.thrust = ct * dyn;
         double mean = 6.0 * ct / (this.sigma * a);
         double cd = this.data.cd0() + this.data.cd2() * mean * mean;
         double cq = ct * lambda + this.sigma * cd / 8.0 * (1.0 + 4.65 * mu * mu);
         this.torque = cq * dyn * this.data.radius();
         this.power = this.torque * omega;
         this.hForce = this.sigma * cd * mu / 4.0 * dyn;
         double dThrust = this.sigma * a * this.b * this.b / 4.0 * rho * this.area * tip * sech;
         this.inflow.update(dt, rho, this.thrust, dThrust, climb, edgewise);
      }
   }
}
