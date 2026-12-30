package ivf.forge.vehicle;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

public final class IvfSettings extends SavedData {
   public static final String NAME = "ivf_settings";
   private static final String MODE = "VehicleMode";
   private static final String TRACKS = "TrackMode";
   private static final String GUARD = "TrackGuard";
   private static final String WRECKS = "VehicleWrecks";
   private static final String WINTER = "WinterGround";
   private VehicleMode mode = VehicleMode.DEFAULT;
   private TrackMode tracks = TrackMode.DEFAULT;
   private boolean guard = true;
   private boolean wrecks;
   private boolean winterGround = true;

   public static IvfSettings get(MinecraftServer server) {
      return (IvfSettings)server.overworld().getDataStorage().computeIfAbsent(IvfSettings::load, IvfSettings::new, "ivf_settings");
   }

   public static IvfSettings load(CompoundTag tag) {
      IvfSettings settings = new IvfSettings();
      if (tag.contains("VehicleMode", 8)) {
         settings.mode = VehicleMode.parse(tag.getString("VehicleMode")).orElse(VehicleMode.DEFAULT);
      }

      if (tag.contains("TrackMode", 8)) {
         settings.tracks = TrackMode.parse(tag.getString("TrackMode")).orElse(TrackMode.DEFAULT);
      }

      if (tag.contains("TrackGuard", 1)) {
         settings.guard = tag.getBoolean("TrackGuard");
      }

      settings.wrecks = tag.getBoolean("VehicleWrecks");
      if (tag.contains("WinterGround", 1)) {
         settings.winterGround = tag.getBoolean("WinterGround");
      }

      return settings;
   }

   public CompoundTag save(CompoundTag tag) {
      tag.putString("VehicleMode", this.mode.id());
      tag.putString("TrackMode", this.tracks.id());
      tag.putBoolean("TrackGuard", this.guard);
      tag.putBoolean("VehicleWrecks", this.wrecks);
      tag.putBoolean("WinterGround", this.winterGround);
      return tag;
   }

   public boolean wrecks() {
      return this.wrecks;
   }

   public boolean setWrecks(boolean value) {
      if (value == this.wrecks) {
         return false;
      } else {
         this.wrecks = value;
         this.setDirty();
         return true;
      }
   }

   public boolean winterGround() {
      return this.winterGround;
   }

   public boolean setWinterGround(boolean value) {
      if (value == this.winterGround) {
         return false;
      } else {
         this.winterGround = value;
         this.setDirty();
         return true;
      }
   }

   public VehicleMode mode() {
      return this.mode;
   }

   public boolean set(VehicleMode value) {
      if (value == null) {
         throw new IllegalArgumentException("Vehicle mode");
      } else if (value == this.mode) {
         return false;
      } else {
         this.mode = value;
         this.setDirty();
         return true;
      }
   }

   public boolean guard() {
      return this.guard;
   }

   public boolean setGuard(boolean value) {
      if (value == this.guard) {
         return false;
      } else {
         this.guard = value;
         this.setDirty();
         return true;
      }
   }

   public TrackMode tracks() {
      return this.tracks;
   }

   public boolean setTracks(TrackMode value) {
      if (value == null) {
         throw new IllegalArgumentException("Track mode");
      } else if (value == this.tracks) {
         return false;
      } else {
         this.tracks = value;
         this.setDirty();
         return true;
      }
   }
}
