package example.skins;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.client.event.RenderGuiEvent;
@Mod.EventBusSubscriber(modid="exampleskins",value=Dist.CLIENT)
public final class WorldNotice{
 @SubscribeEvent public static void render(RenderGuiEvent.Post event){
  var mc=Minecraft.m_91087_();
  if(mc.f_91074_==null || !BuildCheck.inMenu())return;
  var g=event.getGuiGraphics();
  String a="Нужно перезапустить клиент",b="для обновления!";
  int w=Math.min(300,g.m_280182_()-16),x=(g.m_280182_()-w)/2,y=12;
  g.m_280509_(x,y,x+w,y+38,0xee191711);
  g.m_280509_(x,y,x+3,y+38,0xffffae38);
  g.m_280056_(mc.f_91062_,a,x+(w-mc.f_91062_.m_92895_(a))/2,y+7,0xffffc15a,true);
  g.m_280056_(mc.f_91062_,b,x+(w-mc.f_91062_.m_92895_(b))/2,y+22,0xfffff1d8,true);
 }
}
