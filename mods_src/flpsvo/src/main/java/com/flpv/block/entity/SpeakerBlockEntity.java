package com.flpv.block.entity;

import com.flpv.WalkieTalkieUtil;
import com.flpv.config.WalkieTalkieConfig;
import com.flpv.screen.SpeakerScreenHandler;
import de.maxhenkel.voicechat.api.Position;
import de.maxhenkel.voicechat.api.VoicechatServerApi;
import de.maxhenkel.voicechat.api.audiochannel.LocationalAudioChannel;
import de.maxhenkel.voicechat.api.events.MicrophonePacketEvent;
import de.maxhenkel.voicechat.api.packets.MicrophonePacket;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class SpeakerBlockEntity extends BlockEntity implements MenuProvider {
   private static final List<SpeakerBlockEntity> speakerBlockEntities = new ArrayList<>();
   public static final String NBT_KEY_ACTIVATE = "speaker.activate";
   public static final String NBT_KEY_FREQUENCY = "speaker.frequency";
   protected final ContainerData propertyDelegate;
   public boolean activated;
   public double frequency = 0.0;
   private final UUID channelId;
   private LocationalAudioChannel channel = null;

   public SpeakerBlockEntity(BlockPos var1, BlockState var2) {
      super((BlockEntityType)FLPVBlockEntities.SPEAKER.get(), var1, var2);
      speakerBlockEntities.add(this);
      this.channelId = UUID.randomUUID();
      this.propertyDelegate = new ContainerData() {
         public int get(int var1) {
            return switch (var1) {
               case 0 -> SpeakerBlockEntity.this.activated ? 1 : 0;
               case 1 -> (int)(SpeakerBlockEntity.this.getFrequency() * 100000.0);
               default -> 0;
            };
         }

         public void set(int var1, int var2x) {
            switch (var1) {
               case 0:
                  SpeakerBlockEntity.this.activated = var2x == 1;
                  break;
               case 1:
                  SpeakerBlockEntity.this.frequency = var2x / 100000.0;
            }
         }

         public int getCount() {
            return 2;
         }
      };
   }

   public double getFrequency() {
      return this.frequency <= 0.0 ? 446.0 : this.frequency;
   }

   public UUID getChannelId() {
      return this.channelId;
   }

   public AbstractContainerMenu createMenu(int var1, Inventory var2, Player var3) {
      return new SpeakerScreenHandler(var1, var2, this.propertyDelegate, ContainerLevelAccess.create(this.level, this.getBlockPos()));
   }

   public Component getDisplayName() {
      return Component.translatable("gui.walkietalkie.speaker.title");
   }

   public void load(CompoundTag var1) {
      super.load(var1);
      this.activated = var1.getBoolean("speaker.activate");
      if (var1.contains("speaker.frequency")) {
         this.frequency = var1.getDouble("speaker.frequency");
      } else if (var1.contains("speaker.canal")) {
         this.frequency = var1.getInt("speaker.canal");
      } else {
         this.frequency = 446.0;
      }
   }

   protected void saveAdditional(CompoundTag var1) {
      super.saveAdditional(var1);
      var1.putBoolean("speaker.activate", this.activated);
      var1.putDouble("speaker.frequency", this.frequency);
   }

   public static List<SpeakerBlockEntity> getSpeakersActivatedInRange(double var0, Level var2, Vec3 var3, int var4) {
      speakerBlockEntities.removeIf(BlockEntity::isRemoved);
      ArrayList var5 = new ArrayList();

      for (SpeakerBlockEntity var7 : speakerBlockEntities) {
         if (var7.hasLevel()
            && (WalkieTalkieConfig.crossDimensionsEnabled || var2.dimension().equals(var7.getLevel().dimension()))
            && var7.canBroadcastToSpeaker(var2, var3, var7, var4)
            && var7.activated
            && Math.abs(var7.getFrequency() - var0) < 1.0E-5) {
            var5.add(var7);
         }
      }

      return var5;
   }

   public void playSound(VoicechatServerApi var1, MicrophonePacketEvent var2) {
      Position var3 = var1.createPosition(this.getBlockPos().getX() + 0.5, this.getBlockPos().getY() + 0.5, this.getBlockPos().getZ() + 0.5);
      if (this.channel == null) {
         this.channel = var1.createLocationalAudioChannel(this.channelId, var1.fromServerLevel(this.level), var3);
         if (this.channel == null) {
            return;
         }

         this.channel.setCategory("speakers");
         this.channel.setDistance(WalkieTalkieConfig.speakerDistance + 1.0F);
         if (!WalkieTalkieConfig.voiceDuplication) {
            this.channel.setFilter(var1x -> !var1x.getEntity().equals(var2.getSenderConnection().getPlayer().getEntity()));
         }
      }

      this.channel.send(((MicrophonePacket)var2.getPacket()).getOpusEncodedData());
   }

   private boolean canBroadcastToSpeaker(Level var1, Vec3 var2, SpeakerBlockEntity var3, int var4) {
      Level var5 = var3.getLevel();
      return var5 == null ? false : WalkieTalkieUtil.canBroadcastToReceiver(var1, var5, var2, Vec3.atCenterOf(var3.worldPosition), var4);
   }
}
