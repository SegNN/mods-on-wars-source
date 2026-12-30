package com.flpv.client.gui.screen;

import com.flpv.WalkieTalkieUtil;
import com.flpv.client.FLPVClientData;
import com.flpv.client.gui.work.RadioApp;
import com.flpv.client.kpk.AppHostScreen;
import com.flpv.client.org.OrgTags;
import com.flpv.config.WalkieTalkieFrequencyManager;
import com.flpv.data.FLPVTeam;
import com.flpv.network.FLPVNetwork;
import com.flpv.network.FLPVUpdateWalkieTalkiePacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public class WalkieTalkieScreen extends AppHostScreen {
   private static final String FREQUENCY = "walkietalkie.frequency";
   private static WalkieTalkieScreen instance;
   private final WalkieTalkieScreen.Held radio;

   public WalkieTalkieScreen(ItemStack var1) {
      this(new WalkieTalkieScreen.Held(var1));
   }

   private WalkieTalkieScreen(WalkieTalkieScreen.Held var1) {
      super(Component.translatable("gui.walkietalkie.title"), var1x -> new RadioApp(var1x, var1));
      this.radio = var1;
      instance = this;
   }

   public static void open(ItemStack var0) {
      Minecraft.getInstance().setScreen(new WalkieTalkieScreen(var0));
   }

   public void updateButtons(ItemStack var1) {
      if (var1.getTag() != null) {
         this.radio.stack.setTag(var1.getTag().copy());
         LocalPlayer var2 = Minecraft.getInstance().player;
         if (var2 != null) {
            ItemStack var3 = WalkieTalkieUtil.getWalkieTalkieInHand(var2);
            if (var3 != null && var3.getItem() == this.radio.stack.getItem()) {
               var3.setTag(var1.getTag().copy());
            }
         }
      }
   }

   public static WalkieTalkieScreen getInstance() {
      return instance;
   }

   @Override
   public void removed() {
      super.removed();
      if (instance == this) {
         instance = null;
      }
   }

   private record Held(ItemStack stack) implements RadioApp.Radio {
      @Override
      public boolean on() {
         return this.stack.getTag() != null && this.stack.getTag().getBoolean("walkietalkie.activate");
      }

      @Override
      public double frequency() {
         double var1 = this.stack.getTag() == null ? 0.0 : this.stack.getTag().getDouble("walkietalkie.frequency");
         return var1 > 0.0 ? var1 : this.side();
      }

      @Override
      public double side() {
         OrgTags.Tag var1 = OrgTags.ownPmc();
         return var1 != null
            ? WalkieTalkieFrequencyManager.getPmcFrequency(var1.id())
            : WalkieTalkieFrequencyManager.getTeamFrequency(FLPVClientData.localTeam());
      }

      @Override
      public double squad() {
         String var1 = this.leader();
         return var1.isEmpty() ? 0.0 : WalkieTalkieFrequencyManager.getSquadFrequency(FLPVClientData.localTeam(), var1);
      }

      @Override
      public String sideName() {
         OrgTags.Tag var1 = OrgTags.ownPmc();
         if (var1 != null) {
            return "ЧВК «" + var1.name() + "»";
         } else {
            FLPVTeam var2 = FLPVClientData.localTeam();
            return var2.isPlayable() ? var2.label() : "";
         }
      }

      @Override
      public String leader() {
         String var1 = FLPVClientData.getOwnSquadLeaderName();
         return var1 == null ? "" : var1;
      }

      @Override
      public void tune(double var1) {
         this.stack.getOrCreateTag().putDouble("walkietalkie.frequency", var1);
         FLPVNetwork.CHANNEL.sendToServer(new FLPVUpdateWalkieTalkiePacket(false, false, var1));
      }

      @Override
      public void toggle() {
         FLPVNetwork.CHANNEL.sendToServer(new FLPVUpdateWalkieTalkiePacket(true, false, 0.0));
      }
   }
}
