package ivf.aircraft.heli;

final class MainRotor {
   static final int AZIMUTHS = 16;
   static final int LIFTING = 8;
   static final int TIP = 2;
   static final int STATIONS = 10;
   private static final double[] GAUSS_X = new double[]{
      -0.9602898564975363,
      -0.7966664774136267,
      -0.525532409916329,
      -0.1834346424956498,
      0.1834346424956498,
      0.525532409916329,
      0.7966664774136267,
      0.9602898564975363
   };
   private static final double[] GAUSS_W = new double[]{
      0.1012285362903763,
      0.2223810344533745,
      0.3137066458778873,
      0.362683783378362,
      0.362683783378362,
      0.3137066458778873,
      0.2223810344533745,
      0.1012285362903763
   };
   private static final double FLAP_LIMIT = 0.35;
   final RotorData data;
   private final Airfoil foil;
   private final double[] r = new double[10];
   private final double[] dr = new double[10];
   private final double[] cos = new double[16];
   private final double[] sin = new double[16];
   private final double spring;
   private final double liftEnd;
   private final double r4;
   private final double r2;
   final Inflow inflow;
   double a0;
   double a1;
   double b1;
   double v1c;
   double v1s;
   double forceX;
   double forceY;
   double forceZ;
   double momentX;
   double momentY;
   double torque;
   double power;
   double stalled;
   double advancingMach;

   MainRotor(RotorData data) {
      this.data = data;
      this.foil = data.airfoil();
      double R = data.radius();
      double r0 = data.rootCutout();
      double b = data.tipLoss() * R;

      for (int i = 0; i < 8; i++) {
         this.r[i] = (r0 + b) / 2.0 + GAUSS_X[i] * (b - r0) / 2.0;
         this.dr[i] = GAUSS_W[i] * (b - r0) / 2.0;
      }

      for (int i = 0; i < 2; i++) {
         this.dr[8 + i] = (R - b) / 2.0;
         this.r[8 + i] = b + (i + 0.5) * (R - b) / 2.0;
      }

      for (int j = 0; j < 16; j++) {
         double psi = (Math.PI * 2) * j / 16.0;
         this.cos[j] = Math.cos(psi);
         this.sin[j] = Math.sin(psi);
      }

      this.spring = data.flapSpring();
      this.liftEnd = b;
      this.r4 = (Math.pow(b, 4.0) - Math.pow(r0, 4.0)) / 4.0;
      this.r2 = (b * b - r0 * r0) / 2.0;
      this.inflow = new Inflow(R, data.inducedFactor());
   }

   void step(
      double dt,
      double omega,
      double rho,
      double sound,
      double u,
      double v,
      double w,
      double p,
      double q,
      double rr,
      double theta0,
      double cycA1,
      double cycB1,
      double ground
   ) {
      double R = this.data.radius();
      double c = this.data.chord();
      double invR = 1.0 / R;
      double tw = this.data.twist();
      double omA = omega + rr;
      double v0 = this.inflow.v * ground;
      double hc = this.v1c * ground;
      double hs = this.v1s * ground;
      double halfRhoC = 0.5 * rho * c;
      double sfx = 0.0;
      double sfy = 0.0;
      double sfz = 0.0;
      double sq = 0.0;
      double m0 = 0.0;
      double m1c = 0.0;
      double m1s = 0.0;
      double stallSum = 0.0;
      double adv = 0.0;

      for (int j = 0; j < 16; j++) {
         double cs = this.cos[j];
         double sn = this.sin[j];
         double beta = this.a0 - this.a1 * cs - this.b1 * sn;
         double betaDot = omega * (this.a1 * sn - this.b1 * cs);
         double thetaC = theta0 - cycA1 * cs - cycB1 * sn;
         double uR = u * cs + v * sn;
         double uT0 = v * cs - u * sn;
         double rate = p * sn - q * cs;
         double harm = (hc * cs + hs * sn) * invR;
         double mf = 0.0;
         double fn = 0.0;
         double ft = 0.0;

         for (int i = 0; i < 10; i++) {
            double x = this.r[i];
            double ut = omA * x + uT0;
            double up = v0 + x * harm + w + x * betaDot - beta * uR + x * rate;
            double w2 = ut * ut + up * up;
            if (!(w2 < 1.0E-8)) {
               double wm = Math.sqrt(w2);
               double mach = wm / sound;
               double alpha = thetaC + tw * (x * invR - 0.75) - Math.atan2(up, ut);
               double cl = i < 8 ? this.foil.lift(alpha, mach) : 0.0;
               double cd = this.foil.drag(alpha, mach, cl);
               double qd = halfRhoC * w2 * this.dr[i];
               double lift = qd * cl;
               double drag = qd * cd;
               double fN = (lift * ut - drag * up) / wm;
               double fT = -(lift * up + drag * ut) / wm;
               mf += x * fN;
               fn += fN;
               ft += fT;
               sq -= x * fT;
               if (i < 8
                  && Math.abs(Airfoil.wrap(alpha))
                     > this.foil.maxLift(mach)
                        / this.foil.liftSlope()
                        * Math.sqrt(1.0 - Math.min(mach, this.foil.prandtlMach()) * Math.min(mach, this.foil.prandtlMach()))) {
                  stallSum += this.dr[i] * x;
               }

               if (i == 9 && mach > adv) {
                  adv = mach;
               }
            }
         }

         m0 += mf;
         m1c += mf * cs;
         m1s += mf * sn;
         sfx += -fn * beta * cs - ft * sn;
         sfy += -fn * beta * sn + ft * cs;
         sfz += fn;
      }

      double bn = this.data.blades() / 16.0;
      this.forceX = sfx * bn;
      this.forceY = sfy * bn;
      this.forceZ = sfz * bn;
      this.torque = sq * bn;
      this.power = this.torque * omega;
      m0 /= 16.0;
      m1c *= 0.125;
      m1s *= 0.125;
      this.stalled = stallSum / (16.0 * this.r2);
      this.advancingMach = adv;
      double half = this.data.blades() / 2.0;
      this.momentX = -half * this.spring * this.b1;
      this.momentY = half * this.spring * this.a1;
      double inertia = this.data.flapInertia();
      double k = inertia * omega * omega;
      double damping = 0.5 * rho * this.foil.liftSlope() * c * omega * omega * this.r4;
      double res0 = m0 - (k + this.spring) * this.a0;
      double res1 = m1c - 2.0 * inertia * omega * p + this.spring * this.a1;
      double res2 = m1s - 2.0 * inertia * omega * q + this.spring * this.b1;
      double det = this.spring * this.spring + damping * damping;
      double da0 = res0 / (k + this.spring);
      double da1 = (-this.spring * res1 + damping * res2) / det;
      double db1 = (-damping * res1 - this.spring * res2) / det;
      double tau = damping > 1.0E-9 ? Math.min(0.3, 2.0 * inertia * omega / damping) : 0.3;
      double f = 1.0 - Math.exp(-dt / Math.max(tau, 1.0E-4));
      this.a0 = clamp(this.a0 + f * da0, 0.35);
      this.a1 = clamp(this.a1 + f * da1, 0.35);
      this.b1 = clamp(this.b1 + f * db1, 0.35);
      double dThrust = this.data.blades() * 0.5 * rho * this.foil.liftSlope() * c * Math.max(0.0, omA) * this.r2 * ground;
      double edge = Math.sqrt(u * u + v * v);
      this.inflow.update(dt, rho, this.forceZ, dThrust, w, edge);
      double through = w + this.inflow.v;
      double vt = Math.sqrt(edge * edge + through * through);
      double vm = vt > 1.0E-6 ? (edge * edge + through * (through + this.inflow.v)) / vt : 0.0;
      vm = Math.max(vm, Math.max(1.0, this.inflow.massFlow));
      double sinA = vt > 1.0E-6 ? Math.abs(through) / vt : 1.0;
      double chi = Math.atan2(edge, Math.abs(through));
      double kx = 1.4726215563702154 * Math.tan(Math.min(chi, 1.4) / 2.0);
      double cw = edge > 0.001 ? -u / edge : 0.0;
      double sw = edge > 0.001 ? -v / edge : 0.0;
      double gain = 2.0 / (rho * Math.PI * R * R * R * vm);
      double tc = kx * this.inflow.v * cw + gain * 2.0 * sinA / (1.0 + sinA) * half * m1c;
      double ts = kx * this.inflow.v * sw + gain * 2.0 / (1.0 + sinA) * half * m1s;
      double f1 = 1.0 - Math.exp(-dt * vm / (0.226 * R));
      this.v1c = this.v1c + f1 * (tc - this.v1c);
      this.v1s = this.v1s + f1 * (ts - this.v1s);
      if (!Double.isFinite(this.v1c + this.v1s + this.a0 + this.a1 + this.b1)) {
         this.v1c = this.v1s = this.a0 = this.a1 = this.b1 = 0.0;
      }
   }

   double thrust() {
      return this.forceZ;
   }

   private static double clamp(double x, double limit) {
      return x > limit ? limit : (x < -limit ? -limit : x);
   }
}
