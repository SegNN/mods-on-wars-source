package ivf.forge.client.audio;

public interface AcousticChannel {
   void ivf$acoustics(AcousticSource var1);

   int ivf$source();

   int ivf$filter();

   void ivf$refresh();
}
