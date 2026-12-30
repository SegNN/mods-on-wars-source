package com.fullfud.fullfud.client.input;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;

public final class ControllerCalibrationStore {
   private static final String FILE_NAME = "fpv_controller.snbt";

   private ControllerCalibrationStore() {
   }

   public static void loadInto(ControllerCalibration calibration) {
      if (calibration != null) {
         calibration.reset();
         Path path = resolvePath();
         if (path != null && Files.exists(path)) {
            try {
               String snbt = Files.readString(path, StandardCharsets.UTF_8).trim();
               if (snbt.isEmpty()) {
                  return;
               }

               CompoundTag tag = TagParser.parseTag(snbt);
               calibration.load(tag);
            } catch (Exception var4) {
            }
         }
      }
   }

   public static void save(ControllerCalibration calibration) {
      if (calibration != null) {
         Path path = resolvePath();
         if (path != null) {
            try {
               Files.createDirectories(path.getParent());
               Files.writeString(path, calibration.save().toString(), StandardCharsets.UTF_8);
            } catch (IOException var3) {
            }
         }
      }
   }

   private static Path resolvePath() {
      Minecraft minecraft = Minecraft.getInstance();
      return minecraft != null && minecraft.gameDirectory != null
         ? minecraft.gameDirectory.toPath().resolve("config").resolve("fullfud").resolve("fpv_controller.snbt")
         : null;
   }
}
