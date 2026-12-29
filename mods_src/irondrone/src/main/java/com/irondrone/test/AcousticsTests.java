package com.irondrone.test;

import com.irondrone.sound.Acoustics;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("irondrone")
@PrefixGameTestTemplate(false)
public class AcousticsTests {
    private static Vec3 eye(GameTestHelper helper, int x, int z) {
        return Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(x, 2, z))).add(0.0, 1.62, 0.0);
    }

    private static void room(GameTestHelper helper, Block block, int x, int z, int w, int h) {
        for (int dx = -1; dx <= w; dx++) {
            for (int dy = 0; dy <= h; dy++) {
                for (int dz = -1; dz <= w; dz++) {
                    boolean shell = dx == -1 || dx == w || dz == -1 || dz == w || dy == h;
                    helper.setBlock(new BlockPos(x + dx, 2 + dy, z + dz), shell ? block.defaultBlockState() : Blocks.AIR.defaultBlockState());
                }
            }
        }
    }

    @GameTest(
        template = "flat"
    )
    public static void openGroundSoundsOpen(GameTestHelper helper) {
        Acoustics.Room room = Acoustics.measure(helper.getLevel(), eye(helper, 48, 48));
        helper.assertTrue(room.cover() < 0.15F, "open ground closed in by " + room.cover());
        helper.assertTrue(room.sky() > 0.95F, "open ground has only " + room.sky() + " of the sky");
        helper.assertTrue(room.echo() < 0.1F, "open ground echoes " + room.echo());
        helper.succeed();
    }

    @GameTest(
        template = "flat"
    )
    public static void stoneRoomRingsWoolRoomDoesNot(GameTestHelper helper) {
        room(helper, Blocks.STONE, 10, 10, 7, 5);
        room(helper, Blocks.WHITE_WOOL, 30, 10, 7, 5);
        Acoustics.Room stone = Acoustics.measure(helper.getLevel(), eye(helper, 13, 13));
        Acoustics.Room wool = Acoustics.measure(helper.getLevel(), eye(helper, 33, 13));
        helper.assertTrue(stone.cover() > 0.95F, "a closed room closed in by only " + stone.cover());
        helper.assertTrue(stone.sky() < 0.05F, "a roofed room sees " + stone.sky() + " of the sky");
        helper.assertTrue(stone.size() > 2.0F && stone.size() < 5.0F, "a room 7 wide measured " + stone.size());
        helper.assertTrue(stone.hard() > 0.9F, "stone gives back only " + stone.hard());
        helper.assertTrue(wool.hard() < 0.2F, "wool gives back " + wool.hard());
        helper.succeed();
    }

    @GameTest(
        template = "flat"
    )
    public static void aCliffThrowsAnEcho(GameTestHelper helper) {
        for (int y = 2; y < 40; y++) {
            for (int z = 10; z < 86; z++) {
                helper.setBlock(new BlockPos(70, y, z), Blocks.STONE.defaultBlockState());
            }
        }

        Acoustics.Room room = Acoustics.measure(helper.getLevel(), eye(helper, 48, 48));
        helper.assertTrue(room.echo() > 0.05F, "a cliff 22 blocks off echoes only " + room.echo());
        helper.assertTrue(room.echoDistance() > 18.0F && room.echoDistance() < 34.0F, "the cliff's echo from " + room.echoDistance() + " blocks");
        helper.assertTrue(room.sky() > 0.6F, "beside a cliff the sky is still open: " + room.sky());
        helper.succeed();
    }

    @GameTest(
        template = "flat"
    )
    public static void wallsMuffleASound(GameTestHelper helper) {
        for (int y = 2; y < 6; y++) {
            helper.setBlock(new BlockPos(20, y, 20), Blocks.STONE.defaultBlockState());
            helper.setBlock(new BlockPos(20, y, 30), Blocks.GLASS.defaultBlockState());
        }

        Vec3 ear = eye(helper, 15, 20).add(0.0, -1.0, 0.0);
        float open = Acoustics.occlusion(helper.getLevel(), eye(helper, 15, 40), eye(helper, 25, 40));
        float stone = Acoustics.occlusion(helper.getLevel(), ear, ear.add(10.0, 0.0, 0.0));
        float glass = Acoustics.occlusion(helper.getLevel(), ear.add(0.0, 0.0, 10.0), ear.add(10.0, 0.0, 10.0));
        helper.assertTrue(open == 0.0F, "nothing between, yet muffled by " + open);
        helper.assertTrue(stone >= 0.9F && stone <= 1.1F, "a stone wall counts " + stone);
        helper.assertTrue(glass > 0.3F && glass < stone, "glass counts " + glass + ", stone " + stone);
        helper.succeed();
    }
}
