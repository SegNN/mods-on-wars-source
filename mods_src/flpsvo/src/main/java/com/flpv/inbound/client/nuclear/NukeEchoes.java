package com.flpv.inbound.client.nuclear;

import com.flpv.inbound.client.sound.BlastEchoes;
import com.flpv.inbound.client.sound.TerrainEcho;
import com.flpv.inbound.nuclear.Detonation;
import com.flpv.inbound.registry.ModSounds;
import net.minecraft.sounds.SoundEvent;

final class NukeEchoes extends BlastEchoes {
   NukeEchoes(ClientNuclear.Active var1) {
      super(var1::ticks, var1.d.burst(), blast(var1.d), (SoundEvent)ModSounds.NUKE_BOOM_FAR.get(), var1.d.seed() ^ 60480L);
   }

   static TerrainEcho.Blast blast(final Detonation var0) {
      return new TerrainEcho.Blast() {
         @Override
         public double arrivalTicks(double var1) {
            return var0.arrivalTicks(var1);
         }

         @Override
         public double pressure(double var1) {
            return var0.groundOverpressureKpa(var0.groundOf(var1));
         }
      };
   }
}
