package com.fullfud.fullfud.client.input;

import java.util.List;
import java.util.Locale;

public final class ControllerDeviceSelection {
   private ControllerDeviceSelection() {
   }

   public static int choose(List<ControllerDeviceSelection.Device> devices, String guid, String name, int forcedId, int previousId) {
      if (guid != null && !guid.isBlank()) {
         int first = -1;

         for (ControllerDeviceSelection.Device device : devices) {
            if (guid.equalsIgnoreCase(device.guid())) {
               if (device.id() == previousId) {
                  return previousId;
               }

               if (first < 0) {
                  first = device.id();
               }
            }
         }

         return first;
      } else if (name != null && !name.isBlank()) {
         String expected = normalized(name);

         for (ControllerDeviceSelection.Device devicex : devices) {
            if (name.equalsIgnoreCase(devicex.name()) || !expected.isEmpty() && expected.equals(normalized(devicex.name()))) {
               return devicex.id();
            }
         }

         return -1;
      } else if (forcedId >= 0) {
         return devices.stream().anyMatch(devicexx -> devicexx.id() == forcedId) ? forcedId : -1;
      } else {
         int chosen = -1;
         int best = -1;

         for (ControllerDeviceSelection.Device devicexx : devices) {
            String lower = devicexx.name().toLowerCase(Locale.ROOT);
            boolean radio = lower.contains("edgetx")
               || lower.contains("opentx")
               || lower.contains("radiomaster")
               || lower.contains("taranis")
               || lower.contains("frsky")
               || lower.contains("flysky")
               || lower.contains("jumper");
            int score = radio ? 3 : (devicexx.gamepad() ? 2 : 1);
            if (score > best) {
               best = score;
               chosen = devicexx.id();
            }
         }

         return chosen;
      }
   }

   private static String normalized(String name) {
      return name.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{Nd}]+", "");
   }

   public record Device(int id, String name, String guid, boolean gamepad) {
   }
}
