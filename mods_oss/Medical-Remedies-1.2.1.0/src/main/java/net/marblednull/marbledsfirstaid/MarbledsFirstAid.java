package net.marblednull.marbledsfirstaid;

import net.marblednull.marbledsfirstaid.event.ModSounds;
import net.marblednull.marbledsfirstaid.init.ModItems;
import net.marblednull.marbledsfirstaid.init.ModTabs;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.brewing.BrewingRecipe;
import net.minecraftforge.common.brewing.BrewingRecipeRegistry;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.util.thread.SidedThreadGroups;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Supplier;

@Mod(MarbledsFirstAid.MODID)
public class MarbledsFirstAid
{
    public static final String MODID = "marbledsfirstaid";

    public MarbledsFirstAid()
    {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        modEventBus.addListener(this::commonSetup);
        MinecraftForge.EVENT_BUS.register(this);
        ModTabs.register(modEventBus);
        ModItems.register(modEventBus);
        ModSounds.register(modEventBus);
    }

    private void commonSetup(final FMLCommonSetupEvent event)
    {
        //medicines
        BrewingRecipeRegistry.addRecipe(new BrewingRecipe(
                Ingredient.of(new ItemStack(ModItems.MEDICINE_BOTTLE.get())),
                Ingredient.of(PotionUtils.setPotion(new ItemStack(Items.POTION), Potions.AWKWARD)),
                new ItemStack(ModItems.AWKWARD_MEDICINE_BOTTLE.get())));

        BrewingRecipeRegistry.addRecipe(new BrewingRecipe(
                Ingredient.of(new ItemStack(ModItems.AWKWARD_MEDICINE_BOTTLE.get())),
                        Ingredient.of(new ItemStack(Items.BONE_MEAL)),
                        new ItemStack(ModItems.EYE_DROPS.get())));

        BrewingRecipeRegistry.addRecipe(new BrewingRecipe(
                        Ingredient.of(new ItemStack(ModItems.AWKWARD_MEDICINE_BOTTLE.get())),
                        Ingredient.of(new ItemStack(Items.AMETHYST_SHARD)),
                        new ItemStack(ModItems.TONIC.get())));

        BrewingRecipeRegistry.addRecipe(new BrewingRecipe(
                        Ingredient.of(new ItemStack(ModItems.AWKWARD_MEDICINE_BOTTLE.get())),
                        Ingredient.of(new ItemStack(Items.COPPER_INGOT)),
                        new ItemStack(ModItems.ANTIDOTE.get())));

        BrewingRecipeRegistry.addRecipe(new BrewingRecipe(
                        Ingredient.of(new ItemStack(ModItems.AWKWARD_MEDICINE_BOTTLE.get())),
                        Ingredient.of(new ItemStack(Items.FERMENTED_SPIDER_EYE)),
                        new ItemStack(ModItems.MORPHINE.get())));

        BrewingRecipeRegistry.addRecipe(new BrewingRecipe(
                        Ingredient.of(
                                new ItemStack(ModItems.AWKWARD_MEDICINE_BOTTLE.get())),
                        Ingredient.of(new ItemStack(Items.IRON_INGOT)),
                        new ItemStack(ModItems.ELIXIR.get())));
        //syringes
        BrewingRecipeRegistry.addRecipe(new BrewingRecipe(
                Ingredient.of(new ItemStack(ModItems.SYRINGE.get())),
                        Ingredient.of(PotionUtils.setPotion(new ItemStack(Items.POTION),
                                Potions.AWKWARD)), new ItemStack(ModItems.AWKWARD_SYRINGE.get())));

        BrewingRecipeRegistry.addRecipe(new BrewingRecipe(
                        Ingredient.of(new ItemStack(ModItems.AWKWARD_SYRINGE.get())),
                        Ingredient.of(new ItemStack(Items.RABBIT_FOOT)),
                        new ItemStack(ModItems.ADRENALINE_SYRINGE.get())));

        BrewingRecipeRegistry.addRecipe(new BrewingRecipe(
                        Ingredient.of(new ItemStack(ModItems.AWKWARD_SYRINGE.get())),
                        Ingredient.of(new ItemStack(Items.FERMENTED_SPIDER_EYE)),
                        new ItemStack(ModItems.MORPHINE_SYRINGE.get())));

        BrewingRecipeRegistry.addRecipe(new BrewingRecipe(
                        Ingredient.of(new ItemStack(ModItems.AWKWARD_SYRINGE.get())),
                        Ingredient.of(new ItemStack(Items.GLOWSTONE_DUST)),
                        new ItemStack(ModItems.STIMPACK.get())));
    }


    private static final String PROTOCOL_VERSION = "1";
    public static final SimpleChannel PACKET_HANDLER = NetworkRegistry.newSimpleChannel(new ResourceLocation(MODID, MODID), () -> PROTOCOL_VERSION, PROTOCOL_VERSION::equals, PROTOCOL_VERSION::equals);
    private static int messageID = 0;

    public static <T> void addNetworkMessage(Class<T> messageType, BiConsumer<T, FriendlyByteBuf> encoder, Function<FriendlyByteBuf, T> decoder, BiConsumer<T, Supplier<NetworkEvent.Context>> messageConsumer) {
        PACKET_HANDLER.registerMessage(messageID, messageType, encoder, decoder, messageConsumer);
        messageID++;
    }

    private static final Collection<AbstractMap.SimpleEntry<Runnable, Integer>> workQueue = new ConcurrentLinkedQueue<>();

    public static void queueServerWork(int tick, Runnable action) {
        if (Thread.currentThread().getThreadGroup() == SidedThreadGroups.SERVER)
            workQueue.add(new AbstractMap.SimpleEntry<>(action, tick));
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            List<AbstractMap.SimpleEntry<Runnable, Integer>> actions = new ArrayList<>();
            workQueue.forEach(work -> {
                work.setValue(work.getValue() - 1);
                if (work.getValue() == 0)
                    actions.add(work);
            });
            actions.forEach(e -> e.getKey().run());
            workQueue.removeAll(actions);
        }
    }
}
