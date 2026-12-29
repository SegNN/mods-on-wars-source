package com.irondrone.test;

import com.irondrone.entity.CommandPostEntity;
import com.irondrone.entity.GepardEntity;
import com.irondrone.entity.Geran2Entity;
import com.irondrone.entity.GuidedMunition;
import com.irondrone.entity.OrionEntity;
import com.irondrone.entity.RadarTruckEntity;
import com.irondrone.entity.Strela10Entity;
import com.irondrone.mission.AirDefenceSites;
import com.irondrone.mission.Detour;
import com.irondrone.registry.ModEntities;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("irondrone")
@PrefixGameTestTemplate(false)
public class AirDefenceCommandTests {
    private static <T extends Entity> T put(GameTestHelper helper, T e, BlockPos at) {
        Vec3 p = Vec3.atBottomCenterOf(helper.absolutePos(at));
        e.moveTo(p.x, p.y, p.z, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(e);
        return e;
    }

    private static GuidedMunition geran(GameTestHelper helper, BlockPos from, BlockPos to) {
        GuidedMunition drone = put(helper, (Geran2Entity)((EntityType)ModEntities.GERAN2.get()).create(helper.getLevel()), from);
        drone.launch(List.of(), Vec3.atBottomCenterOf(helper.absolutePos(to)), 20.0, UUID.randomUUID());
        return drone;
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 100,
        batch = "autoAssignByKind",
        skyAccess = true
    )
    public static void commandPostGivesASlowDroneToTheGuns(GameTestHelper helper) {
        CommandPostEntity post = put(helper, (CommandPostEntity)((EntityType)ModEntities.KAMAZ_KP.get()).create(helper.getLevel()), new BlockPos(20, 1, 20));
        Strela10Entity strela = put(helper, (Strela10Entity)((EntityType)ModEntities.STRELA10.get()).create(helper.getLevel()), new BlockPos(8, 1, 30));
        GepardEntity gepard = put(helper, (GepardEntity)((EntityType)ModEntities.GEPARD.get()).create(helper.getLevel()), new BlockPos(40, 1, 30));
        strela.setMode(Strela10Entity.Mode.HOSTILE);
        gepard.setMode(Strela10Entity.Mode.HOSTILE);
        post.setAuto(true);
        RadarTruckEntity radar = CommandPostTests.radar(helper, new BlockPos(20, 1, 6));
        GuidedMunition drone = geran(helper, new BlockPos(24, 1, 70), new BlockPos(90, 1, 70));
        helper.succeedWhen(() -> {
            helper.assertTrue(gepard.designated() == drone.getId(), "the drone was not handed to the Gepard");
            helper.assertTrue(strela.designated() < 0, "the Strela was given it too");
            drone.discard();
            strela.discard();
            gepard.discard();
            post.discard();
            radar.discard();
        });
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 120,
        batch = "autoAssignHandsOn",
        skyAccess = true
    )
    public static void commandPostHandsOnADroneAGunCannotTake(GameTestHelper helper) {
        CommandPostEntity post = put(helper, (CommandPostEntity)((EntityType)ModEntities.KAMAZ_KP.get()).create(helper.getLevel()), new BlockPos(20, 1, 20));
        helper.assertTrue(post.autoAssign(), "a new post does not hand out targets");
        Strela10Entity strela = put(helper, (Strela10Entity)((EntityType)ModEntities.STRELA10.get()).create(helper.getLevel()), new BlockPos(8, 1, 30));
        GepardEntity gepard = put(helper, (GepardEntity)((EntityType)ModEntities.GEPARD.get()).create(helper.getLevel()), new BlockPos(40, 1, 30));
        strela.setMode(Strela10Entity.Mode.HOSTILE);
        gepard.setMode(Strela10Entity.Mode.HOSTILE);
        RadarTruckEntity radar = CommandPostTests.radar(helper, new BlockPos(20, 1, 6));
        GuidedMunition drone = geran(helper, new BlockPos(24, 1, 70), new BlockPos(90, 1, 70));
        boolean[] off = new boolean[]{false};
        helper.onEachTick(() -> {
            if (!off[0] && gepard.designated() == drone.getId()) {
                off[0] = true;
                gepard.setMode(Strela10Entity.Mode.OFF);
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(off[0], "the Gepard was never given the drone");
            helper.assertTrue(gepard.designated() < 0, "the Gepard switched off still holds the drone");
            helper.assertTrue(strela.designated() == drone.getId(), "the drone was not handed on to the Strela");
            drone.discard();
            strela.discard();
            gepard.discard();
            post.discard();
            radar.discard();
        });
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 120,
        batch = "orionSpots",
        skyAccess = true
    )
    public static void orionSpotsSomeoneElsesAirDefence(GameTestHelper helper) {
        Strela10Entity strela = put(helper, (Strela10Entity)((EntityType)ModEntities.STRELA10.get()).create(helper.getLevel()), new BlockPos(40, 1, 40));
        strela.setMode(Strela10Entity.Mode.OFF);
        CommandPostEntity post = put(helper, (CommandPostEntity)((EntityType)ModEntities.KAMAZ_KP.get()).create(helper.getLevel()), new BlockPos(50, 1, 20));
        OrionEntity orion = put(helper, (OrionEntity)((EntityType)ModEntities.ORION.get()).create(helper.getLevel()), new BlockPos(8, 1, 8));
        UUID operator = UUID.randomUUID();
        orion.launch(List.of(), Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(60, 1, 60))), 120.0, operator);
        AirDefenceSites sites = AirDefenceSites.get(helper.getLevel().getServer());
        helper.succeedWhen(() -> {
            AirDefenceSites.Spotted seen = sites.spotted(operator, strela.getUUID());
            helper.assertTrue(seen != null, "the Strela is not on the operator's map");
            helper.assertTrue(Math.abs(seen.x() - strela.getX()) < 1.0 && Math.abs(seen.z() - strela.getZ()) < 1.0, "it is on the map in the wrong place");
            helper.assertTrue(sites.spotted(UUID.randomUUID(), strela.getUUID()) == null, "someone else's map shows it too");
            AirDefenceSites.Spotted cp = sites.spotted(operator, post.getUUID());
            helper.assertTrue(cp != null && cp.kind() == 10, "the command post is not on the operator's map");
            sites.remove(strela.getUUID());
            sites.remove(post.getUUID());
            orion.discard();
        });
    }

    @GameTest(
        template = "flat",
        timeoutTicks = 20
    )
    public static void detourBendsRoundAirDefenceCircles(GameTestHelper helper) {
        Detour.Point from = new Detour.Point(0.0, 0.0);
        Detour.Point to = new Detour.Point(2000.0, 0.0);
        Detour.Point kept = new Detour.Point(1500.0, 300.0);
        Detour.Zone across = new Detour.Zone(700.0, 30.0, 400.0);
        Detour.Zone atTarget = new Detour.Zone(2050.0, 0.0, 450.0);
        List<Detour.Point> route = Detour.route(from, List.of(kept), to, List.of(across, atTarget));
        helper.assertTrue(route != null && route.size() > 1, "no way round: " + route);
        helper.assertTrue(route.contains(kept), "the waypoint already set was dropped");
        List<Detour.Point> path = new ArrayList<>(List.of(from));
        path.addAll(route);
        path.add(to);

        for (int i = 0; i + 1 < path.size(); i++) {
            Detour.Point a = path.get(i);
            Detour.Point b = path.get(i + 1);
            double dx = b.x() - a.x();
            double dz = b.z() - a.z();
            double len2 = dx * dx + dz * dz;
            double t = Math.max(0.0, Math.min(1.0, ((across.x() - a.x()) * dx + (across.z() - a.z()) * dz) / len2));
            double miss = Math.hypot(a.x() + dx * t - across.x(), a.z() + dz * t - across.z());
            helper.assertTrue(miss >= across.radius(), "leg " + i + " passes " + miss + " blocks from the circle's middle");
        }

        helper.assertTrue(Detour.route(from, List.of(), new Detour.Point(0.0, 2000.0), List.of(across)).isEmpty(), "bent a route that was clear");
        helper.succeed();
    }
}
