package example.bodycam;

import java.util.List;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.registries.*;
import top.theillusivec4.curios.api.CuriosApi;

@Mod("bodycam")
public final class BodyCam {
    private static final DeferredRegister<Item> ITEMS=DeferredRegister.create(ForgeRegistries.ITEMS,"bodycam");
    static final RegistryObject<Item> G0=ITEMS.register("g0",CameraItem::new);

    public BodyCam(){
        var bus=FMLJavaModLoadingContext.get().getModEventBus();
        ITEMS.register(bus);
        bus.addListener(BodyCam::tab);
        MinecraftForge.EVENT_BUS.addListener(BodyCam::commands);
    }

    private static void tab(BuildCreativeModeTabContentsEvent e){
        if(e.getTabKey()==CreativeModeTabs.TOOLS_AND_UTILITIES)e.accept(G0.get());
    }

    static IItemHandler slot(Player p){
        return CuriosApi.getCuriosInventory(p).resolve()
            .flatMap(inv->inv.getStacksHandler("bodycam"))
            .map(stacks->(IItemHandler)stacks.getStacks()).filter(h->h.getSlots()>0).orElse(null);
    }
    static boolean equipped(Player p){
        IItemHandler slot=slot(p);
        return slot!=null && slot.getStackInSlot(0).is(G0.get());
    }

    private static void commands(RegisterCommandsEvent event){
        event.getDispatcher().register(Commands.literal("bodycam")
            .then(Commands.literal("remove").executes(ctx->{
                var player=ctx.getSource().getPlayerOrException();
                var handler=slot(player);
                if(handler==null || !equipped(player)){
                    ctx.getSource().sendFailure(Component.literal("Камера не надета"));
                    return 0;
                }
                if(player.getInventory().getFreeSlot()<0){
                    ctx.getSource().sendFailure(Component.literal("Освободи одно место в инвентаре"));
                    return 0;
                }
                ItemStack stack=handler.extractItem(0,1,false);
                if(stack.isEmpty())return 0;
                player.getInventory().placeItemBackInInventory(stack);
                player.displayClientMessage(Component.literal("G-0  •  Камера снята"),true);
                return 1;
            })));
    }

    static final class CameraItem extends Item {
        CameraItem(){super(new Properties().stacksTo(1));}
        @Override public InteractionResultHolder<ItemStack> use(Level level,Player player,InteractionHand hand){
            ItemStack held=player.getItemInHand(hand);
            if(!level.isClientSide){
                IItemHandler handler=slot(player);
                if(handler==null || !handler.insertItem(0,held.copy(),false).isEmpty()){
                    player.displayClientMessage(Component.literal("Крепление камеры занято или недоступно"),true);
                    return InteractionResultHolder.fail(held);
                }
                held.shrink(1);
                player.displayClientMessage(Component.literal("G-0  •  Камера закреплена. Запись выключена"),true);
            }
            return InteractionResultHolder.sidedSuccess(held,level.isClientSide);
        }
        @Override public void appendHoverText(ItemStack stack,Level level,List<Component> lines,TooltipFlag flags){
            lines.add(Component.literal("§7ПКМ — закрепить на груди поверх брони"));
            lines.add(Component.literal("§7Снять — /bodycam remove"));
            lines.add(Component.literal("§8Видеозапись игры сохраняется только на этом ПК"));
        }
    }
}
