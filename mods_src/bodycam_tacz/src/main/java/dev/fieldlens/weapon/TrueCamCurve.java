package dev.fieldlens.weapon;

public final class TrueCamCurve {
    private final double[] x = new double[]{0.0, 0.3, 0.55, 0.8, 1.0};
    private final double[] y = new double[]{0.8, 2.0, 6.0, 14.0, 30.0};
    private final double[] m = new double[5];
    private final double[] d = new double[4];
    private double shape = Double.NaN;

    public TrueCamCurve() {
        this.configure(new TrueCamSettings());
    }

    public void configure(TrueCamSettings c) {
        if (this.x[1] != c.green || this.x[2] != c.yellow || this.x[3] != c.orange || this.y[4] != c.redRate || this.shape != c.curveShape) {
            this.x[1] = c.green;
            this.x[2] = c.yellow;
            this.x[3] = c.orange;
            this.y[4] = c.redRate;
            this.shape = c.curveShape;

            for (int i = 0; i < 4; i++) {
                this.d[i] = (this.y[i + 1] - this.y[i]) / (this.x[i + 1] - this.x[i]);
            }

            this.m[0] = this.d[0];
            this.m[4] = this.d[3];

            for (int i = 1; i < 4; i++) {
                double a = this.x[i] - this.x[i - 1];
                double b = this.x[i + 1] - this.x[i];
                double w1 = 2.0 * b + a;
                double w2 = b + 2.0 * a;
                this.m[i] = (w1 + w2) / (w1 / this.d[i - 1] + w2 / this.d[i]);
            }
        }
    }

    public double rate(double radius) {
        double r = Math.pow(Math.max(0.0, Math.min(1.0, radius)), this.shape);
        int i = 0;

        while (i < 3 && r > this.x[i + 1]) {
            i++;
        }

        double h = this.x[i + 1] - this.x[i];
        double t = (r - this.x[i]) / h;
        double t2 = t * t;
        double t3 = t2 * t;
        return (2.0 * t3 - 3.0 * t2 + 1.0) * this.y[i]
            + (t3 - 2.0 * t2 + t) * h * this.m[i]
            + (-2.0 * t3 + 3.0 * t2) * this.y[i + 1]
            + (t3 - t2) * h * this.m[i + 1];
    }
}
