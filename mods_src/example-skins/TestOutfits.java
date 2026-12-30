import example.skins.Outfits;
import java.util.zip.ZipFile;
import javax.imageio.ImageIO;
public class TestOutfits {
    public static void main(String[] args) throws Exception {
        try(var mod=new ZipFile(args[0])){
            for(String[] pair:new String[][]{
                {"pendos_1","pendos_5"},{"igil_1","igil_5"},{"adm_m","adm_w"},
                {"chvk_1","chvk_w"},{"love_2","love_1"}}){
                for(String start:pair)for(int i=0;i<2;i++){
                    String result=Outfits.select(start,i==1);
                    if(!pair[i].equals(result))throw new AssertionError(start+" -> "+result);
                    var entry=mod.getEntry("assets/flpv/textures/entity/"+result+".png");
                    try(var stream=mod.getInputStream(entry)){
                        var image=ImageIO.read(stream);
                        if(image.getWidth()!=image.getHeight()||image.getWidth()%64!=0)throw new AssertionError(result);
                    }
                }
            }
            if(!"chvk_w".equals(Outfits.select(null,true))||!"chvk_1".equals(Outfits.select("",false))
                ||!"igil_4".equals(Outfits.select("igil_4",false)))throw new AssertionError();
            System.out.println("Outfits OK");
        }
    }
}
