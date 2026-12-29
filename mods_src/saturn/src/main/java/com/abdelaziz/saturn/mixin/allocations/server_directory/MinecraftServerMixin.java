package com.abdelaziz.saturn.mixin.allocations.server_directory;

import com.abdelaziz.saturn.common.util.constants.SaturnConstants;
import java.io.File;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;

@Mixin({MinecraftServer.class})
public class MinecraftServerMixin {
   @Overwrite
   public File getServerDirectory() {
      return SaturnConstants.SERVER_DIRECTORY;
   }
}
