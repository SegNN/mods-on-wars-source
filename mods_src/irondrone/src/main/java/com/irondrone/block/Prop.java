package com.irondrone.block;

import net.minecraft.world.level.block.SoundType;

public enum Prop {
    JERRY_CAN("jerry_can", false, 0, SoundType.METAL, 5.0, 0.0, 6.6, 11.0, 8.8, 9.4),
    OIL_DRUM("oil_drum", false, 0, SoundType.METAL, 3.0, 0.0, 3.0, 13.0, 14.05, 13.0),
    CRATE_STACK("crate_stack", false, 0, SoundType.WOOD, 1.0, 0.0, 3.04, 15.5, 14.0, 13.0),
    LONG_CRATES("long_crates", false, 0, SoundType.WOOD, 0.0, 0.0, 1.4, 16.0, 10.0, 14.6),
    PALLET("pallet", false, 0, SoundType.WOOD, 0.0, 0.0, 0.0, 16.0, 2.4, 16.0),
    PALLET_CRATES("pallet_crates", false, 0, SoundType.WOOD, 0.0, 0.0, 0.0, 16.0, 11.3, 16.0),
    PALLET_RACK("pallet_rack", true, 0, SoundType.METAL, 0.0, 0.0, 0.0, 16.0, 29.0, 16.0),
    FIELD_GENERATOR("field_generator", false, 180, SoundType.METAL, 1.0, 0.0, 3.0, 15.0, 13.0, 13.0),
    FIELD_TABLE("field_table", false, 0, SoundType.METAL, 0.0, 0.0, 3.0, 16.0, 16.0, 13.0),
    FOLDING_CHAIR("folding_chair", false, 0, SoundType.METAL, 5.0, 0.0, 5.0, 11.0, 13.51, 14.0),
    PALLET_TRUCK("pallet_truck", false, 0, SoundType.METAL, 4.5, 0.0, 0.0, 11.5, 15.55, 16.0),
    CZECH_HEDGEHOG("czech_hedgehog", false, 0, SoundType.METAL, 0.36, 0.0, 0.36, 15.64, 15.28, 15.64),
    JERSEY_BARRIER("jersey_barrier", false, 0, SoundType.STONE, 0.0, 0.0, 3.5, 16.0, 13.0, 12.5);

    public final String id;
    public final boolean tall;
    public final int turn;
    public final SoundType sound;
    public final double[] box;

    private Prop(String id, boolean tall, int turn, SoundType sound, double... box) {
        this.id = id;
        this.tall = tall;
        this.turn = turn;
        this.sound = sound;
        this.box = box;
    }
}
