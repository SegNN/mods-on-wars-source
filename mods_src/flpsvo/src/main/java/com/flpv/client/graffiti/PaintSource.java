package com.flpv.client.graffiti;

public interface PaintSource {
   Object identity();

   boolean valid();

   double x();

   double y();

   double z();

   PaintMesh mesh();

   void pose(PaintObject var1, float var2);
}
