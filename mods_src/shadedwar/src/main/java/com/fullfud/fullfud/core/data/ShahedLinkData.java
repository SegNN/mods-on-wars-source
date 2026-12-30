package com.fullfud.fullfud.core.data;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.saveddata.SavedData;

public class ShahedLinkData extends SavedData {
   private static final String DATA_NAME = "fullfud_shahed_links";
   private final Map<UUID, UUID> droneOwners = new HashMap<>();
   private final Map<UUID, ChunkPos> droneChunks = new HashMap<>();

   public ShahedLinkData() {
   }

   public ShahedLinkData(CompoundTag tag) {
      ListTag list = tag.getList("Links", 10);

      for (int i = 0; i < list.size(); i++) {
         CompoundTag entry = list.getCompound(i);
         if (entry.hasUUID("Drone") && entry.hasUUID("Owner")) {
            this.droneOwners.put(entry.getUUID("Drone"), entry.getUUID("Owner"));
         }
      }

      ListTag chunks = tag.getList("DroneChunks", 10);

      for (int ix = 0; ix < chunks.size(); ix++) {
         CompoundTag entry = chunks.getCompound(ix);
         if (entry.hasUUID("Drone")) {
            this.droneChunks.put(entry.getUUID("Drone"), new ChunkPos(entry.getInt("X"), entry.getInt("Z")));
         }
      }
   }

   public static ShahedLinkData get(ServerLevel level) {
      return (ShahedLinkData)level.getDataStorage().computeIfAbsent(ShahedLinkData::new, ShahedLinkData::new, "fullfud_shahed_links");
   }

   public void link(UUID droneId, UUID ownerId) {
      this.droneOwners.put(droneId, ownerId);
      this.setDirty();
   }

   public void unlink(UUID droneId) {
      if (this.droneOwners.remove(droneId) != null) {
         this.setDirty();
      }
   }

   public Optional<UUID> owner(UUID droneId) {
      return Optional.ofNullable(this.droneOwners.get(droneId));
   }

   public void forget(UUID droneId) {
      boolean removedOwner = this.droneOwners.remove(droneId) != null;
      boolean removedChunk = this.droneChunks.remove(droneId) != null;
      if (removedOwner || removedChunk) {
         this.setDirty();
      }
   }

   public Optional<ChunkPos> lastChunk(UUID droneId) {
      return Optional.ofNullable(this.droneChunks.get(droneId));
   }

   public void updateChunk(UUID droneId, ChunkPos pos) {
      if (!pos.equals(this.droneChunks.put(droneId, pos))) {
         this.setDirty();
      }
   }

   public CompoundTag save(CompoundTag tag) {
      ListTag list = new ListTag();

      for (Entry<UUID, UUID> entry : this.droneOwners.entrySet()) {
         CompoundTag entryTag = new CompoundTag();
         entryTag.putUUID("Drone", entry.getKey());
         entryTag.putUUID("Owner", entry.getValue());
         list.add(entryTag);
      }

      tag.put("Links", list);
      ListTag chunks = new ListTag();

      for (Entry<UUID, ChunkPos> entry : this.droneChunks.entrySet()) {
         CompoundTag chunk = new CompoundTag();
         chunk.putUUID("Drone", entry.getKey());
         chunk.putInt("X", entry.getValue().x);
         chunk.putInt("Z", entry.getValue().z);
         chunks.add(chunk);
      }

      tag.put("DroneChunks", chunks);
      return tag;
   }
}
