package enhanced.harpy.localizador;

import dev.doctor4t.wathe.block.SmallDoorBlock;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.block.BlockState;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

/**
 * Measures the real car divisions of the active train by finding the
 * cross-wall doors that sit on the train's centre line. The result is cached
 * by play-area bounds because the train layout only changes with the map.
 */
public final class TrainCarBoundaries {
    private static String cachedKey;
    private static List<Integer> cachedBoundaries = List.of();

    private TrainCarBoundaries() {
    }

    public static List<Integer> boundaries(ServerWorld world, Box playArea) {
        if (playArea == null) {
            return List.of();
        }
        String key = playArea.minX + ":" + playArea.minY + ":" + playArea.minZ + ":"
                + playArea.maxX + ":" + playArea.maxY + ":" + playArea.maxZ;
        if (key.equals(cachedKey)) {
            return cachedBoundaries;
        }
        List<Integer> measured = measure(world, playArea);
        cachedKey = key;
        cachedBoundaries = measured;
        return measured;
    }

    private static List<Integer> measure(ServerWorld world, Box playArea) {
        int minX = (int) Math.floor(playArea.minX);
        int maxX = (int) Math.ceil(playArea.maxX);
        int minY = (int) Math.floor(playArea.minY);
        int maxY = (int) Math.ceil(playArea.maxY);
        double centerZ = (playArea.minZ + playArea.maxZ) / 2.0;
        int interiorCenterZ = (int) Math.floor(centerZ);
        int wallZMin = interiorCenterZ - 3;
        int wallZMax = interiorCenterZ + 3;
        int scanZMin = (int) Math.floor(centerZ - 1.5);
        int scanZMax = (int) Math.ceil(centerZ + 1.5);
        int wallPositions = wallZMax - wallZMin;

        List<Integer> doorXs = new ArrayList<>();
        BlockPos.Mutable pos = new BlockPos.Mutable();
        for (int x = minX; x <= maxX; x++) {
            boolean found = false;
            for (int z = scanZMin; z <= scanZMax && !found; z++) {
                for (int y = minY; y <= maxY; y++) {
                    pos.set(x, y, z);
                    BlockState state = world.getBlockState(pos);
                    if (!(state.getBlock() instanceof SmallDoorBlock)) {
                        continue;
                    }
                    int solid = 0;
                    for (int wallZ = wallZMin; wallZ <= wallZMax; wallZ++) {
                        if (wallZ == z) {
                            continue;
                        }
                        pos.set(x, y, wallZ);
                        if (!world.getBlockState(pos).isAir()) {
                            solid++;
                        }
                    }
                    if (solid >= wallPositions) {
                        doorXs.add(x);
                        found = true;
                        break;
                    }
                }
            }
        }
        if (doorXs.isEmpty()) {
            return List.of();
        }
        Collections.sort(doorXs);
        List<Integer> boundaries = new ArrayList<>();
        int i = 0;
        while (i < doorXs.size()) {
            int start = doorXs.get(i);
            int end = start;
            int j = i + 1;
            while (j < doorXs.size() && doorXs.get(j) - end <= 4) {
                end = doorXs.get(j);
                j++;
            }
            int boundary = (start + end) / 2;
            if (boundary > playArea.minX && boundary < playArea.maxX) {
                boundaries.add(boundary);
            }
            i = j;
        }
        return List.copyOf(boundaries);
    }
}
