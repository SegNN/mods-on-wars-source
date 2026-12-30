package ivf.forge.client.audio;

public interface AcousticSource {
   float highFrequencyGain();

   default float reverbSend() {
      return 0.0F;
   }

   default boolean deafened() {
      return true;
   }
}
