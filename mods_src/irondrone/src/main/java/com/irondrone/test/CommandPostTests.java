package com.irondrone.test;

import com.irondrone.entity.CommandPostEntity;
import com.irondrone.entity.GepardEntity;
import com.irondrone.entity.GuidedMunition;
import com.irondrone.entity.RadarTruckEntity;
import com.irondrone.entity.SkynexEntity;
import com.irondrone.entity.Strela10Entity;
import com.irondrone.registry.ModEntities;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("irondrone")
@PrefixGameTestTemplate(false)
public class CommandPostTests {
    @GameTest(
        template = "flat",
        timeoutTicks = 300,
        batch = "commandPostDesignatesTarget",
        skyAccess = true
    )
    public static void commandPostDesignatesTarget(GameTestHelper helper) {
        CommandPostEntity post = (CommandPostEntity)((EntityType)ModEntities.KAMAZ_KP.get()).create(helper.getLevel());
        Vec3 at = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(20, 1, 20)));
        post.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(post);
        Player commander = helper.makeMockPlayer(GameType.SURVIVAL);
        commander.moveTo(at.x, at.y, at.z);
        helper.assertTrue(post.boardConsole(commander), "could not sit at a console");
        helper.assertTrue(post.atConsole(commander), "not at a console");
        GepardEntity gepard = (GepardEntity)((EntityType)ModEntities.GEPARD.get()).create(helper.getLevel());
        Vec3 site = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(48, 1, 48)));
        gepard.moveTo(site.x, site.y, site.z, 0.0F, 0.0F);
        gepard.setMode(Strela10Entity.Mode.OFF);
        helper.getLevel().addFreshEntity(gepard);
        UUID enemy = UUID.randomUUID();
        GuidedMunition near = launch(helper, new BlockPos(58, 1, 8), new BlockPos(58, 1, 95), enemy);
        GuidedMunition far = launch(helper, new BlockPos(14, 1, 8), new BlockPos(14, 1, 95), enemy);
        RadarTruckEntity radar = radar(helper, new BlockPos(30, 1, 4));
        helper.runAtTickTime(5L, () -> {
            helper.assertTrue(post.sites(commander).contains(gepard), "the Gepard is not under the post's command");
            post.setSiteMode(commander, gepard.getId(), Strela10Entity.Mode.HOSTILE);
            helper.assertTrue(gepard.mode() == Strela10Entity.Mode.HOSTILE, "the mode did not change remotely");
            helper.assertTrue(post.airPicture(commander).contains(near) && post.airPicture(commander).contains(far), "the post does not see both drones");
            post.designate(commander, gepard.getId(), far.getId());
            helper.assertTrue(gepard.designated() == far.getId(), "the order did not reach the Gepard");
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(gepard.currentTarget() == far, "the Gepard is not engaging the designated drone");
            helper.assertTrue(near.isFlying() && near.distanceTo(gepard) < far.distanceTo(gepard), "the other drone is not the nearer one");
            near.discard();
            far.discard();
            radar.discard();
        });
    }

    static RadarTruckEntity radar(GameTestHelper helper, BlockPos at) {
        RadarTruckEntity radar = (RadarTruckEntity)((EntityType)ModEntities.MAN_TRML.get()).create(helper.getLevel());
        Vec3 p = Vec3.atBottomCenterOf(helper.absolutePos(at));
        radar.moveTo(p.x, p.y, p.z, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(radar);
        radar.setRadarUp(true);
        return radar;
    }

    private static GuidedMunition launch(GameTestHelper helper, BlockPos from, BlockPos to, UUID owner) {
        GuidedMunition drone = (GuidedMunition)((EntityType)ModEntities.GERAN2.get()).create(helper.getLevel());
        Vec3 start = Vec3.atBottomCenterOf(helper.absolutePos(from));
        drone.moveTo(start.x, start.y, start.z, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(drone);
        drone.launch(List.of(), Vec3.atBottomCenterOf(helper.absolutePos(to)), 20.0, owner);
        return drone;
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 60
    )
    public static void commandPostDoorSitsAtAConsole(GameTestHelper helper) {
        CommandPostEntity post = (CommandPostEntity)((EntityType)ModEntities.KAMAZ_KP.get()).create(helper.getLevel());
        Vec3 at = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(40, 2, 40)));
        post.moveTo(at.x, at.y, at.z, -60.0F, 0.0F);
        helper.getLevel().addFreshEntity(post);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Function<Vec3, Vec3> world = v -> post.position().add(post.onHull(v.x, v.y, v.z));
        helper.runAtTickTime(10L, () -> {
            Vec3 eye = world.apply(new Vec3(0.0, 2.0, -5.6));
            Vec3 chair = world.apply(new Vec3(-0.5, 2.0, -1.6875)).subtract(eye).normalize();
            helper.assertTrue(post.useAt(player, eye, chair), "the click reached nothing");
            helper.assertTrue(post.atConsole(player), "a click on the shelter door did not sit the player at a console");
            player.stopRiding();
            helper.succeed();
        });
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 200,
        batch = "commandPostSeesThroughRadars",
        skyAccess = true
    )
    public static void commandPostSeesThroughItsRadars(GameTestHelper helper) {
        CommandPostEntity post = (CommandPostEntity)((EntityType)ModEntities.KAMAZ_KP.get()).create(helper.getLevel());
        Vec3 at = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(20, 1, 20)));
        post.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(post);
        Player commander = helper.makeMockPlayer(GameType.SURVIVAL);
        GuidedMunition drone = launch(helper, new BlockPos(1520, 1, 20), new BlockPos(1520, 1, 900), UUID.randomUUID());
        GuidedMunition own = launch(helper, new BlockPos(40, 1, 40), new BlockPos(40, 1, 400), commander.getUUID());
        ChunkPos far = new ChunkPos(helper.absolutePos(new BlockPos(1220, 1, 20)));
        helper.getLevel().setChunkForced(far.x, far.z, true);
        GepardEntity[] gepard = new GepardEntity[]{null};
        RadarTruckEntity[] radar = new RadarTruckEntity[]{null};
        helper.runAtTickTime(20L, () -> {
            helper.assertTrue(post.airPicture(commander).contains(own), "the post does not see its own side's drone");
            helper.assertFalse(post.airPicture(commander).contains(drone), "the post sees someone else's drone with no radar up");
            radar[0] = radar(helper, new BlockPos(30, 1, 20));
            gepard[0] = (GepardEntity)((EntityType)ModEntities.GEPARD.get()).create(helper.getLevel());
            Vec3 site = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(1220, 1, 20)));
            gepard[0].moveTo(site.x, helper.getLevel().getHeight(Types.MOTION_BLOCKING, (int)site.x, (int)site.z), site.z, 0.0F, 0.0F);
            gepard[0].setMode(Strela10Entity.Mode.OFF);
            helper.getLevel().addFreshEntity(gepard[0]);
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(radar[0] != null, "no radar yet");
            helper.assertTrue(post.airPicture(commander).contains(drone), "the post does not see a drone 1500 blocks off through a radar");
            helper.assertTrue(post.sites(commander).contains(gepard[0]), "a Gepard 1200 blocks off is not under the post's command");
            drone.discard();
            own.discard();
            gepard[0].discard();
            radar[0].discard();
            helper.getLevel().setChunkForced(far.x, far.z, false);
        });
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 400,
        batch = "postDeploys"
    )
    public static void consoleSetsUpAndFoldsRadarsAndTheSkynex(GameTestHelper helper) {
        CommandPostEntity post = (CommandPostEntity)((EntityType)ModEntities.KAMAZ_KP.get()).create(helper.getLevel());
        Vec3 at = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(20, 1, 20)));
        post.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(post);
        Player commander = helper.makeMockPlayer(GameType.SURVIVAL);
        RadarTruckEntity radar = (RadarTruckEntity)((EntityType)ModEntities.MAN_TRML.get()).create(helper.getLevel());
        Vec3 r = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(50, 1, 50)));
        radar.moveTo(r.x, r.y, r.z, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(radar);
        SkynexEntity skynex = (SkynexEntity)((EntityType)ModEntities.SKYNEX.get()).create(helper.getLevel());
        Vec3 k = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(50, 1, 20)));
        skynex.moveTo(k.x, k.y, k.z, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(skynex);
        helper.runAtTickTime(20L, () -> {
            post.deploy(commander, radar.getId(), true);
            post.deploy(commander, skynex.getId(), true);
            helper.assertTrue(radar.stance() == RadarTruckEntity.Stance.RAISING, "the radar is not rising: " + radar.stance());
        });
        helper.runAtTickTime(200L, () -> {
            helper.assertTrue(radar.radarUp(), "the radar's antenna is not up: " + radar.stance());
            helper.assertTrue(skynex.deployed(), "the Skynex is not on its jacks: " + skynex.stance());
            post.deploy(commander, radar.getId(), false);
            post.deploy(commander, skynex.getId(), false);
        });
        helper.runAtTickTime(380L, () -> {
            helper.assertTrue(radar.stance() == RadarTruckEntity.Stance.STOWED, "the radar did not fold: " + radar.stance());
            helper.assertTrue(skynex.stance() == SkynexEntity.Stance.STOWED, "the Skynex is not back on its wheels: " + skynex.stance());
            helper.succeed();
        });
    }
}
