package com.flpv.compat.c4;

public interface FLPVC4Charge {
   boolean flpv$stuck();

   void flpv$setStuck(boolean var1);

   int flpv$stuckEntity();

   void flpv$setStuckEntity(int var1);

   boolean flpv$vehicleAttached();

   int flpv$supportFace();

   float flpv$offsetX();

   float flpv$offsetY();

   float flpv$offsetZ();

   void flpv$setOffsets(float var1, float var2, float var3);

   void flpv$setStuckAngles(float var1, float var2);
}
