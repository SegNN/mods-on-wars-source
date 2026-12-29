package dev.mcsrts.fort;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.Direction;

public final class FortTemplates {
    private FortTemplates() {
    }

    public static Template template(FortType type) {
        return switch (type) {
            case DUGOUT -> dugout();
            case NEST -> nest();
            case DZOT -> dzot();
            case TOWER -> tower();
            case MEDPOST -> medpost();
            case OUTPOST -> outpost();
            case TRENCH, COMM, SANDBAGS, WIRE -> throw new IllegalArgumentException(type.key + " is drawn as a line");
        };
    }

    private static Template dugout() {
        List<BlockPart> parts = new ArrayList<>();
        parts.add(new BlockPart(0, -3, -1, PartKind.DIG));
        parts.add(new BlockPart(0, -2, -1, PartKind.DIG));
        parts.add(new BlockPart(0, -2, -2, PartKind.DIG));

        for (int y = -1; y >= -2; y--) {
            parts.add(new BlockPart(0, -1, y, PartKind.DIG));
            for (int fwd = 0; fwd <= 3; fwd++) {
                for (int right = -2; right <= 2; right++) {
                    parts.add(new BlockPart(right, fwd, y, PartKind.DIG));
                }
            }
        }

        for (int y = -2; y <= -1; y++) {
            for (int fwd = -1; fwd <= 4; fwd++) {
                for (int right = -3; right <= 3; right++) {
                    boolean perimeter = right == -3 || right == 3 || fwd == -1 || fwd == 4;
                    if (perimeter && (right != 0 || fwd != -1)) {
                        parts.add(new BlockPart(right, fwd, y, PartKind.WALL));
                    }
                }
            }
        }

        for (int fwd = -1; fwd <= 4; fwd++) {
            for (int right = -3; right <= 3; right++) {
                parts.add(new BlockPart(right, fwd, 0, PartKind.ROOF));
            }
        }

        for (int fwd = 0; fwd <= 3; fwd++) {
            for (int right = -2; right <= 2; right++) {
                parts.add(new BlockPart(right, fwd, 1, PartKind.EARTH));
            }
        }

        List<GridOffset> footprints = rect(-3, 3, -1, 4);
        footprints.add(new GridOffset(0, -2, 0));
        footprints.add(new GridOffset(0, -3, 0));

        List<GridOffset> slots = List.of(
                new GridOffset(-2, 3, -2),
                new GridOffset(0, 3, -2),
                new GridOffset(2, 3, -2),
                new GridOffset(-2, 1, -2),
                new GridOffset(2, 1, -2),
                new GridOffset(0, 1, -2)
        );
        return new Template(parts, footprints, slots, new GridOffset(0, -4, 0));
    }

    private static Template nest() {
        List<BlockPart> parts = new ArrayList<>();
        for (int right = -2; right <= 2; right++) {
            parts.add(new BlockPart(right, 1, 0, PartKind.SANDBAG));
        }
        for (int fwd = 0; fwd >= -1; fwd--) {
            parts.add(new BlockPart(-2, fwd, 0, PartKind.SANDBAG));
            parts.add(new BlockPart(2, fwd, 0, PartKind.SANDBAG));
        }

        List<GridOffset> slots = List.of(
                new GridOffset(0, 0, 0),
                new GridOffset(-1, 0, 0),
                new GridOffset(1, 0, 0),
                new GridOffset(0, -1, 0),
                new GridOffset(-1, -1, 0),
                new GridOffset(1, -1, 0)
        );
        return new Template(parts, rect(-2, 2, -1, 1), slots, new GridOffset(0, -2, 0));
    }

    private static Template dzot() {
        List<BlockPart> parts = new ArrayList<>();
        for (int fwd = -1; fwd <= 1; fwd++) {
            for (int right = -2; right <= 2; right++) {
                parts.add(new BlockPart(right, fwd, -1, PartKind.DIG));
            }
        }
        parts.add(new BlockPart(0, -3, -1, PartKind.DIG));
        parts.add(new BlockPart(0, -2, -1, PartKind.DIG));

        for (int y = -1; y <= 0; y++) {
            for (int fwd = -2; fwd <= 2; fwd++) {
                for (int right = -3; right <= 3; right++) {
                    boolean wall = Math.abs(right) == 3 || Math.abs(fwd) == 2;
                    boolean entrance = right == 0 && fwd == -2;
                    boolean embrasure = y == 0 && fwd == 2 && Math.abs(right) <= 2;
                    if (wall && !entrance && !embrasure) {
                        parts.add(new BlockPart(right, fwd, y, PartKind.WALL));
                    }
                }
            }
        }

        for (int fwd = -2; fwd <= 2; fwd++) {
            for (int right = -3; right <= 3; right++) {
                parts.add(new BlockPart(right, fwd, 1, PartKind.ROOF));
            }
        }
        for (int fwd = -1; fwd <= 1; fwd++) {
            for (int right = -2; right <= 2; right++) {
                parts.add(new BlockPart(right, fwd, 2, PartKind.EARTH));
            }
        }

        List<GridOffset> slots = List.of(
                new GridOffset(0, 1, -1),
                new GridOffset(-2, 1, -1),
                new GridOffset(2, 1, -1),
                new GridOffset(-2, -1, -1)
        );
        List<GridOffset> footprints = rect(-3, 3, -2, 2);
        footprints.add(new GridOffset(0, -3, 0));
        return new Template(parts, footprints, slots, new GridOffset(0, -4, 0));
    }

    private static Template tower() {
        List<BlockPart> parts = new ArrayList<>();
        for (int y = 0; y <= 2; y++) {
            for (int side : new int[]{-1, 1}) {
                parts.add(new BlockPart(side, -1, y, PartKind.POLE));
                parts.add(new BlockPart(side, 1, y, PartKind.POLE));
            }
            parts.add(new BlockPart(0, -1, y, PartKind.PILLAR));
        }

        for (int fwd = -1; fwd <= 1; fwd++) {
            for (int right = -1; right <= 1; right++) {
                parts.add(new BlockPart(right, fwd, 3, PartKind.PLANKS));
            }
        }
        for (int y = 0; y <= 3; y++) {
            parts.add(new BlockPart(0, -2, y, PartKind.LADDER));
        }
        for (int fwd = -1; fwd <= 1; fwd++) {
            for (int right = -1; right <= 1; right++) {
                if (right != 0 || fwd == 1) {
                    parts.add(new BlockPart(right, fwd, 4, PartKind.SHIELD));
                }
            }
        }

        List<GridOffset> footprints = rect(-1, 1, -1, 1);
        footprints.add(new GridOffset(0, -2, 0));
        return new Template(
                parts,
                footprints,
                List.of(new GridOffset(0, 1, 4), new GridOffset(0, 0, 4)),
                new GridOffset(0, -3, 0)
        );
    }

    private static Template medpost() {
        List<BlockPart> parts = new ArrayList<>();
        parts.add(new BlockPart(0, 0, 0, PartKind.CRATE));
        for (int y = 0; y <= 1; y++) {
            for (int side : new int[]{-1, 1}) {
                parts.add(new BlockPart(side, -1, y, PartKind.POLE));
                parts.add(new BlockPart(side, 1, y, PartKind.POLE));
            }
        }
        for (int fwd = -1; fwd <= 1; fwd++) {
            for (int right = -1; right <= 1; right++) {
                parts.add(new BlockPart(right, fwd, 2, right != 0 && fwd != 0 ? PartKind.CANVAS : PartKind.RED_CANVAS));
            }
        }

        List<GridOffset> slots = List.of(
                new GridOffset(-1, 0, 0),
                new GridOffset(1, 0, 0),
                new GridOffset(0, 1, 0),
                new GridOffset(0, -1, 0)
        );
        return new Template(parts, rect(-1, 1, -1, 1), slots, new GridOffset(0, -2, 0));
    }

    private static Template outpost() {
        List<BlockPart> parts = new ArrayList<>();
        parts.add(new BlockPart(0, 0, 0, PartKind.AMMO));
        for (int y = 0; y <= 1; y++) {
            for (int side : new int[]{-1, 1}) {
                parts.add(new BlockPart(side, -1, y, PartKind.POLE));
                parts.add(new BlockPart(side, 1, y, PartKind.POLE));
            }
        }
        for (int fwd = -1; fwd <= 1; fwd++) {
            for (int right = -1; right <= 1; right++) {
                parts.add(new BlockPart(right, fwd, 2, PartKind.CANVAS));
            }
        }
        for (int right = -2; right <= 2; right++) {
            parts.add(new BlockPart(right, 2, 0, PartKind.SANDBAG));
        }

        List<GridOffset> slots = List.of(
                new GridOffset(-1, 0, 0),
                new GridOffset(1, 0, 0),
                new GridOffset(0, 1, 0),
                new GridOffset(0, -1, 0),
                new GridOffset(-2, 0, 0),
                new GridOffset(2, 0, 0)
        );
        return new Template(parts, rect(-2, 2, -1, 2), slots, new GridOffset(0, -2, 0));
    }

    private static List<GridOffset> rect(int minX, int maxX, int minZ, int maxZ) {
        List<GridOffset> result = new ArrayList<>();
        for (int z = minZ; z <= maxZ; z++) {
            for (int x = minX; x <= maxX; x++) {
                result.add(new GridOffset(x, z, 0));
            }
        }
        return result;
    }

    public static Direction facing(int rotation) {
        return Direction.from2DDataValue(Math.floorMod(rotation, 4));
    }

    public static int[] rotateOffset(int rotation, int right, int forward) {
        Direction fwdDir = facing(rotation);
        Direction rightDir = fwdDir.getClockWise();
        return new int[]{
                rightDir.getStepX() * right + fwdDir.getStepX() * forward,
                rightDir.getStepZ() * right + fwdDir.getStepZ() * forward
        };
    }

    public static List<LineRasterizer.Cell> footprints(FortType type, int centerX, int centerZ, int rotation) {
        Set<LineRasterizer.Cell> cells = new LinkedHashSet<>();
        for (GridOffset fp : template(type).footprints()) {
            int[] rotated = rotateOffset(rotation, fp.right(), fp.forward());
            cells.add(new LineRasterizer.Cell(centerX + rotated[0], centerZ + rotated[1]));
        }
        return new ArrayList<>(cells);
    }

    public enum PartKind {
        DIG,
        WALL,
        ROOF,
        EARTH,
        SANDBAG,
        PILLAR,
        PLANKS,
        SHIELD,
        LADDER,
        POLE,
        CANVAS,
        RED_CANVAS,
        CRATE,
        AMMO
    }

    public record BlockPart(int right, int forward, int up, PartKind kind) {
    }

    public record GridOffset(int right, int forward, int up) {
    }

    public record Template(List<BlockPart> parts, List<GridOffset> footprints, List<GridOffset> slots, GridOffset origin) {
    }
}
