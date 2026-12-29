package com.irondrone.test;

import com.irondrone.IronDrone;
import com.irondrone.entity.AirDefence;
import com.irondrone.entity.ContainerEntity;
import com.irondrone.entity.GepardEntity;
import com.irondrone.entity.GuidedMunition;
import com.irondrone.entity.Strela10Entity;
import com.irondrone.menu.StoreMenu;
import com.irondrone.mission.AirDefenceSites;
import com.irondrone.mission.Supplies;
import com.irondrone.registry.ModEntities;
import com.irondrone.registry.ModItems;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("irondrone")
@PrefixGameTestTemplate(false)
public class ContainerStoreTests {
    private static <T extends Entity> T put(GameTestHelper helper, T e, BlockPos at) {
        Vec3 v = Vec3.atBottomCenterOf(helper.absolutePos(at));
        e.moveTo(v.x, v.y, v.z, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(e);
        return e;
    }

    private static ContainerEntity store(GameTestHelper helper, BlockPos at, int crates) {
        ContainerEntity store = put(helper, (ContainerEntity)((EntityType)ModEntities.CONTAINER_CAMO.get()).create(helper.getLevel()), at);
        store.store().setItem(0, new ItemStack((ItemLike)ModItems.AMMO_CRATE.get(), crates));
        return store;
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 300,
        batch = "storeSupplies"
    )
    public static void storeTopsUpTheAirDefenceAboutIt(GameTestHelper helper) {
        UUID me = UUID.randomUUID();
        ContainerEntity store = store(helper, new BlockPos(20, 2, 20), 10);
        store.setOwner(me);
        GepardEntity gepard = put(helper, (GepardEntity)((EntityType)ModEntities.GEPARD.get()).create(helper.getLevel()), new BlockPos(40, 2, 20));
        Strela10Entity strela = put(helper, (Strela10Entity)((EntityType)ModEntities.STRELA10.get()).create(helper.getLevel()), new BlockPos(20, 2, 60));
        GepardEntity theirs = put(helper, (GepardEntity)((EntityType)ModEntities.GEPARD.get()).create(helper.getLevel()), new BlockPos(20, 2, 35));
        gepard.setOwner(me);
        strela.setOwner(me);
        theirs.setOwner(UUID.randomUUID());

        for (AirDefence d : new AirDefence[]{gepard, strela, theirs}) {
            d.setMode(Strela10Entity.Mode.OFF);
            d.setReserve(0);
        }

        int crate = AirDefence.crateRounds((byte)1);
        helper.succeedWhen(() -> {
            helper.assertTrue(gepard.reserve() >= 2 * crate && strela.reserve() >= 2, "not two crates each yet: " + gepard.reserve() + ", " + strela.reserve());
            helper.assertTrue(theirs.reserve() == 0, "someone else's Gepard got rounds: " + theirs.reserve());
            helper.assertTrue(store.crates() == 10 - gepard.reserve() / crate - strela.reserve(), "its crates do not add up: " + store.crates());
        });
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 400,
        batch = "storeVehicleAway"
    )
    public static void vehicleAwayIsOwedItsRounds(GameTestHelper helper) {
        UUID me = UUID.randomUUID();
        ContainerEntity store = store(helper, new BlockPos(20, 2, 20), 20);
        store.setOwner(me);
        GepardEntity gepard = put(helper, (GepardEntity)((EntityType)ModEntities.GEPARD.get()).create(helper.getLevel()), new BlockPos(40, 2, 20));
        GepardEntity far = put(helper, (GepardEntity)((EntityType)ModEntities.GEPARD.get()).create(helper.getLevel()), new BlockPos(40, 2, 60));

        for (GepardEntity g : new GepardEntity[]{gepard, far}) {
            g.setOwner(me);
            g.setMode(Strela10Entity.Mode.OFF);
            g.setReserve(g.maxReserve());
        }

        Supplies supplies = Supplies.get(helper.getLevel().getServer());
        AirDefenceSites sites = AirDefenceSites.get(helper.getLevel().getServer());
        int crate = AirDefence.crateRounds((byte)1);
        CompoundTag[] left = new CompoundTag[1];
        helper.startSequence()
            .thenExecuteAfter(25, () -> {
                gepard.setReserve(0);
                far.setReserve(0);
                left[0] = gepard.saveWithoutId(new CompoundTag());
                gepard.remove(RemovalReason.UNLOADED_TO_CHUNK);
                far.remove(RemovalReason.UNLOADED_TO_CHUNK);
                far.moveTo(store.getX() + 512.0, far.getY(), store.getZ() + 10.0);
                sites.update(far);
            })
            .thenWaitUntil(
                () -> helper.assertTrue(supplies.owed(gepard.getUUID()) >= 2 * crate, "the Gepard away is owed only " + supplies.owed(gepard.getUUID()))
            )
            .thenExecute(
                () -> {
                    int owed = supplies.owed(gepard.getUUID());
                    helper.assertTrue(supplies.owed(far.getUUID()) == 0, "the Gepard beyond its reach is owed rounds");
                    helper.assertTrue(store.crates() == 20 - owed / crate, "the crates for the Gepard away did not come out of it: " + store.crates());
                    GepardEntity back = (GepardEntity)((EntityType)ModEntities.GEPARD.get()).create(helper.getLevel());
                    back.load(left[0]);
                    helper.getLevel().addFreshEntity(back);
                    helper.assertTrue(
                        back.reserve() == owed && supplies.owed(back.getUUID()) == 0,
                        "back, it has " + back.reserve() + " rounds in reserve, not the " + owed + " it was owed"
                    );
                    back.packUp();
                }
            )
            .thenSucceed();
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 400,
        batch = "storeAway"
    )
    public static void storeAwayStillSupplies(GameTestHelper helper) {
        UUID me = UUID.randomUUID();
        ContainerEntity store = store(helper, new BlockPos(20, 2, 20), 10);
        store.setOwner(me);
        GepardEntity gepard = put(helper, (GepardEntity)((EntityType)ModEntities.GEPARD.get()).create(helper.getLevel()), new BlockPos(40, 2, 20));
        gepard.setOwner(me);
        gepard.setMode(Strela10Entity.Mode.OFF);
        gepard.setReserve(gepard.maxReserve());
        Supplies supplies = Supplies.get(helper.getLevel().getServer());
        int crate = AirDefence.crateRounds((byte)1);
        CompoundTag[] left = new CompoundTag[1];
        helper.startSequence()
            .thenExecuteAfter(25, () -> {
                left[0] = store.saveWithoutId(new CompoundTag());
                store.remove(RemovalReason.UNLOADED_TO_CHUNK);
                gepard.setReserve(0);
            })
            .thenWaitUntil(() -> helper.assertTrue(gepard.reserve() >= 2 * crate, "the Gepard got only " + gepard.reserve() + " from the store away"))
            .thenExecute(
                () -> {
                    int gave = supplies.taken(store.getUUID());
                    helper.assertTrue(gave == gepard.reserve() / crate, "it counts " + gave + " crates given, not " + gepard.reserve() / crate);
                    ContainerEntity back = (ContainerEntity)((EntityType)ModEntities.CONTAINER_CAMO.get()).create(helper.getLevel());
                    back.load(left[0]);
                    helper.getLevel().addFreshEntity(back);
                    helper.assertTrue(
                        back.crates() == 10 - gave && supplies.taken(back.getUUID()) == 0, "back, it has " + back.crates() + " crates, not " + (10 - gave)
                    );
                    back.packUp();
                }
            )
            .thenSucceed();
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 200,
        batch = "storeWake"
    )
    public static void farLauncherIsWokenToReload(GameTestHelper helper) {
        Strela10Entity empty = put(helper, (Strela10Entity)((EntityType)ModEntities.STRELA10.get()).create(helper.getLevel()), new BlockPos(30, 2, 30));
        Strela10Entity full = put(helper, (Strela10Entity)((EntityType)ModEntities.STRELA10.get()).create(helper.getLevel()), new BlockPos(60, 2, 60));

        for (Strela10Entity s : new Strela10Entity[]{empty, full}) {
            s.setOwner(UUID.randomUUID());
            s.setMode(Strela10Entity.Mode.OFF);
        }

        CompoundTag fired = empty.saveWithoutId(new CompoundTag());
        fired.putInt("Ammo", 0);
        empty.load(fired);
        helper.startSequence()
            .thenExecuteAfter(25, () -> {
                empty.remove(RemovalReason.UNLOADED_TO_CHUNK);
                full.remove(RemovalReason.UNLOADED_TO_CHUNK);
            })
            .thenWaitUntil(() -> helper.assertTrue(Supplies.awake(empty.getUUID()), "the empty launcher away was not woken to load"))
            .thenExecute(() -> helper.assertFalse(Supplies.awake(full.getUUID()), "a full launcher was woken"))
            .thenSucceed();
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 800,
        batch = "gunReloads"
    )
    public static void gunsReloadFromTheirReserve(GameTestHelper helper) {
        GepardEntity dry = put(helper, (GepardEntity)((EntityType)ModEntities.GEPARD.get()).create(helper.getLevel()), new BlockPos(20, 2, 20));
        GepardEntity half = put(helper, (GepardEntity)((EntityType)ModEntities.GEPARD.get()).create(helper.getLevel()), new BlockPos(60, 2, 60));

        for (GepardEntity g : new GepardEntity[]{dry, half}) {
            g.setMode(Strela10Entity.Mode.OFF);
        }

        CompoundTag tag = dry.saveWithoutId(new CompoundTag());
        tag.putInt("Ammo", 0);
        dry.load(tag);
        tag = half.saveWithoutId(new CompoundTag());
        tag.putInt("Ammo", 320);
        half.load(tag);
        int reserve = dry.reserve();
        helper.succeedWhen(
            () -> {
                helper.assertTrue(
                    dry.ammo() == 640 && dry.reserve() == reserve - 640, "the dry one has " + dry.ammo() + " rounds loaded, " + dry.reserve() + " in reserve"
                );
                helper.assertTrue(half.ammo() == 640, "the half-loaded one has " + half.ammo() + " rounds loaded");
            }
        );
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 1200,
        batch = "botReloads",
        skyAccess = true
    )
    public static void botReloadsAfterItsLastRounds(GameTestHelper helper) {
        GepardEntity gepard = put(helper, (GepardEntity)((EntityType)ModEntities.GEPARD.get()).create(helper.getLevel()), new BlockPos(48, 2, 48));
        CompoundTag tag = gepard.saveWithoutId(new CompoundTag());
        tag.putInt("Ammo", 3);
        gepard.load(tag);
        gepard.setMode(Strela10Entity.Mode.ALL);
        GuidedMunition drone = (GuidedMunition)((EntityType)ModEntities.GERAN2.get()).create(helper.getLevel());
        Vec3 start = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(4, 30, 4)));
        drone.moveTo(start.x, start.y, start.z, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(drone);
        drone.launch(List.of(), Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(92, 2, 92))), 30.0, UUID.randomUUID());
        boolean[] dry = new boolean[]{false};
        helper.onEachTick(
            () -> {
                if (gepard.ammo() <= 0) {
                    dry[0] = true;
                }

                if (helper.getTick() % 100L == 0L) {
                    IronDrone.LOGGER
                        .info(
                            "BOTRELOAD t={} ammo={} reserve={} reloadSeconds={} dry={}",
                            new Object[]{helper.getTick(), gepard.ammo(), gepard.reserve(), gepard.reloadSeconds(), dry[0]}
                        );
                }
            }
        );
        helper.succeedWhen(
            () -> helper.assertTrue(
                dry[0] && gepard.ammo() == 640, "fired dry: " + dry[0] + ", " + gepard.ammo() + " rounds loaded, " + gepard.reserve() + " in reserve"
            )
        );
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 300,
        batch = "storeReach"
    )
    public static void itsReachIsSetInItsWindow(GameTestHelper helper) {
        UUID me = UUID.randomUUID();
        final ContainerEntity store = store(helper, new BlockPos(20, 2, 20), 10);
        store.setOwner(me);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        StoreMenu menu = new StoreMenu(0, player.getInventory(), store.store(), new ContainerData() {
            public int get(int index) {
                return store.range();
            }

            public void set(int index, int value) {
                store.setRange(value);
            }

            public int getCount() {
                return 1;
            }
        });
        menu.clickMenuButton(player, 3);
        helper.assertTrue(store.range() == 48, "its reach is " + store.range() + ", not the 48 set");
        menu.clickMenuButton(player, 100000);
        helper.assertTrue(store.range() == 2560, "its reach went past its most: " + store.range());
        store.setRange(48);
        GepardEntity near = put(helper, (GepardEntity)((EntityType)ModEntities.GEPARD.get()).create(helper.getLevel()), new BlockPos(50, 2, 20));
        GepardEntity far = put(helper, (GepardEntity)((EntityType)ModEntities.GEPARD.get()).create(helper.getLevel()), new BlockPos(20, 2, 90));

        for (GepardEntity g : new GepardEntity[]{near, far}) {
            g.setOwner(me);
            g.setMode(Strela10Entity.Mode.OFF);
            g.setReserve(0);
        }

        AirDefenceSites sites = AirDefenceSites.get(helper.getLevel().getServer());
        helper.succeedWhen(() -> {
            AirDefenceSites.Site site = sites.all().stream().filter(t -> t.uuid().equals(store.getUUID())).findFirst().orElse(null);
            helper.assertTrue(site != null && site.bearing() == 48.0F, "its reach is not on the map: " + (site == null ? "none" : site.bearing()));
            helper.assertTrue(near.reserve() > 0, "the Gepard within its reach got nothing");
            helper.assertTrue(far.reserve() == 0, "the Gepard beyond its reach got rounds: " + far.reserve());
        });
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 60,
        batch = "storeOnTheMap"
    )
    public static void storeIsOnItsOwnersMap(GameTestHelper helper) {
        UUID me = UUID.randomUUID();
        ContainerEntity store = store(helper, new BlockPos(30, 2, 30), 7);
        store.setOwner(me);
        AirDefenceSites sites = AirDefenceSites.get(helper.getLevel().getServer());
        helper.runAtTickTime(
            25L,
            () -> {
                AirDefenceSites.Site site = sites.all().stream().filter(s -> s.uuid().equals(store.getUUID())).findFirst().orElse(null);
                helper.assertTrue(
                    site != null && site.kind() == 11 && site.ammo() == 7 && me.equals(site.owner()),
                    "not on its owner's map as a store with its crates: " + site
                );
                store.packUp();
            }
        );
        helper.runAtTickTime(
            27L,
            () -> {
                helper.assertTrue(sites.all().stream().noneMatch(s -> s.uuid().equals(store.getUUID())), "packed up, still on the map");
                Vec3 at = store.position();
                List<ItemEntity> items = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(at, at).inflate(3.0));
                helper.assertTrue(
                    items.stream().filter(i -> i.getItem().is((Item)ModItems.AMMO_CRATE.get())).mapToInt(i -> i.getItem().getCount()).sum() == 7
                        && items.stream().anyMatch(i -> i.getItem().is((Item)ModItems.CONTAINER_CAMO.get())),
                    "its crates or its item did not come out"
                );
                helper.succeed();
            }
        );
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 300,
        batch = "storeGoesUp"
    )
    public static void hitStoreGoesUp(GameTestHelper helper) {
        ContainerEntity full = store(helper, new BlockPos(48, 2, 30), 20);
        ContainerEntity empty = store(helper, new BlockPos(48, 2, 80), 0);
        helper.runAtTickTime(5L, () -> {
            full.hurt(helper.getLevel().damageSources().explosion(null, null), 12.0F);
            empty.hurt(helper.getLevel().damageSources().explosion(null, null), 12.0F);
            helper.assertTrue(full.cookingOff(), "a blast by it did not set its crates off");
            helper.assertTrue(full.crates() == 0, "its crates are still in it");

            for (BlockPos in : new BlockPos[]{new BlockPos(48, 1, 30), new BlockPos(51, 1, 30), new BlockPos(48, 1, 27)}) {
                helper.assertTrue(helper.getBlockState(in).isAir(), "no crater at " + in);
            }

            helper.assertFalse(helper.getBlockState(new BlockPos(48, 1, 45)).isAir(), "the ground 15 blocks off was blown out");
            helper.assertFalse(empty.cookingOff(), "an empty one went up");
        });
        helper.succeedWhen(() -> helper.assertTrue(full.isRemoved() && !empty.isRemoved(), "still burning off"));
    }
}
