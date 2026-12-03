package com.sky.builder.schematic;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtSizeTracker;
import net.minecraft.registry.Registries;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.Property;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Minimal .litematic reader. Positions are relative to the Litematica placement origin
 * (the origin you see in Litematica's placement menu, with no rotation/mirror).
 */
public class Schematic {
    public final String name;
    public final List<BlockPos> positions = new ArrayList<>();
    public final List<BlockState> states = new ArrayList<>();

    private Schematic(String name) {
        this.name = name;
    }

    public static Schematic load(Path path) throws IOException {
        NbtCompound root = NbtIo.readCompressed(path, NbtSizeTracker.ofUnlimitedBytes());
        Schematic schem = new Schematic(path.getFileName().toString());

        NbtCompound regions = root.getCompoundOrEmpty("Regions");
        for (String key : regions.getKeys()) {
            NbtCompound region = regions.getCompoundOrEmpty(key);
            BlockPos pos = readPos(region.getCompoundOrEmpty("Position"));
            BlockPos size = readPos(region.getCompoundOrEmpty("Size"));

            NbtList paletteNbt = region.getListOrEmpty("BlockStatePalette");
            BlockState[] palette = new BlockState[paletteNbt.size()];
            for (int i = 0; i < palette.length; i++) palette[i] = parseState(paletteNbt.getCompoundOrEmpty(i));
            if (palette.length == 0) continue;

            long[] data = region.getLongArray("BlockStates").orElse(new long[0]);

            int sx = Math.abs(size.getX()), sy = Math.abs(size.getY()), sz = Math.abs(size.getZ());
            int minX = size.getX() < 0 ? pos.getX() + size.getX() + 1 : pos.getX();
            int minY = size.getY() < 0 ? pos.getY() + size.getY() + 1 : pos.getY();
            int minZ = size.getZ() < 0 ? pos.getZ() + size.getZ() + 1 : pos.getZ();

            int bits = Math.max(2, 32 - Integer.numberOfLeadingZeros(palette.length - 1));
            long mask = (1L << bits) - 1L;
            long volume = (long) sx * sy * sz;
            long layer = (long) sx * sz;

            for (long index = 0; index < volume; index++) {
                int id = (int) getPacked(data, index, bits, mask);
                if (id < 0 || id >= palette.length) continue;
                BlockState state = palette[id];
                if (state.isAir()) continue;

                int y = (int) (index / layer);
                long rem = index % layer;
                int z = (int) (rem / sx);
                int x = (int) (rem % sx);

                schem.positions.add(new BlockPos(minX + x, minY + y, minZ + z));
                schem.states.add(state);
            }
        }
        return schem;
    }

    // Litematica's LitematicaBitArray layout (values may span two longs).
    private static long getPacked(long[] data, long index, int bits, long mask) {
        long startOffset = index * bits;
        int startArr = (int) (startOffset >> 6);
        int endArr = (int) (((index + 1) * bits - 1) >> 6);
        int startBit = (int) (startOffset & 63);
        if (startArr >= data.length) return -1;

        if (startArr == endArr) return (data[startArr] >>> startBit) & mask;
        if (endArr >= data.length) return -1;
        int endOffset = 64 - startBit;
        return ((data[startArr] >>> startBit) | (data[endArr] << endOffset)) & mask;
    }

    private static BlockPos readPos(NbtCompound nbt) {
        return new BlockPos(nbt.getInt("x", 0), nbt.getInt("y", 0), nbt.getInt("z", 0));
    }

    private static BlockState parseState(NbtCompound nbt) {
        Identifier id = Identifier.tryParse(nbt.getString("Name", "minecraft:air"));
        if (id == null) return Blocks.AIR.getDefaultState();

        Block block = Registries.BLOCK.get(id);
        BlockState state = block.getDefaultState();
        StateManager<Block, BlockState> manager = block.getStateManager();

        NbtCompound props = nbt.getCompoundOrEmpty("Properties");
        for (String key : props.getKeys()) {
            Property<?> property = manager.getProperty(key);
            if (property != null) state = with(state, property, props.getString(key, ""));
        }
        return state;
    }

    private static <T extends Comparable<T>> BlockState with(BlockState state, Property<T> property, String value) {
        return property.parse(value).map(v -> state.with(property, v)).orElse(state);
    }
}
