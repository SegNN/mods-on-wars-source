package com.flpv.client.screens;

public interface FPLoadPen {
   int BLEND = 0;
   int ADD = 1;
   int MULTIPLY = 2;

   void sheet(FPLoadArt.Sheet var1, int var2, float var3, float var4, float var5, float var6, float var7, float var8, float var9, float var10, int var11);

   void begin(FPLoadArt.Sheet var1, int var2, int var3);

   void quad(float var1, float var2, float var3, float var4, float var5, float var6, float var7, float var8, int var9, int var10, int var11, int var12);

   void turned(float var1, float var2, float var3, float var4, float var5, float var6, float var7, float var8, float var9, float var10, int var11);

   void end();

   void text(String var1, float var2, float var3, int var4, int var5, boolean var6);

   float width(String var1, int var2);
}
