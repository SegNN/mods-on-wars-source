package com.abdelaziz.saturn.common.util.constants;

import java.io.File;
import net.minecraft.world.phys.Vec3;

public interface SaturnConstants {
   File SERVER_DIRECTORY = new File(".");
   int[] ZERO = new int[0];
   int[] MULTI_ZERO = new int[]{0};
   Vec3 EMPTY_VECTOR3 = new Vec3(0.0, 0.0, 1.0);
}
