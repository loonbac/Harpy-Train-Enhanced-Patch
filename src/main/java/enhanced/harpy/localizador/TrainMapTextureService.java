package enhanced.harpy.localizador;

import dev.doctor4t.wathe.cca.MapVariablesWorldComponent;
import enhanced.harpy.network.TrainMapTexturePayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.BlockState;
import net.minecraft.block.MapColor;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.Heightmap;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.WorldChunk;

/**
 * Builds the overhead train-map texture on the server from top-block map
 * colors (the vanilla minimap palette) and sends it once to a Localizador.
 * Bounds are the play area expanded a little on every side so the train
 * sits in terrain, like an aerial minimap. Generated at most once per
 * bounds signature and cached for later Localizadores.
 */
public final class TrainMapTextureService {
    private static final int MARGIN_X = 20;
    private static final int MARGIN_Z = 40;

    private static String cachedKey;
    private static TrainMapTexturePayload cachedPayload;

    private TrainMapTextureService() {
    }

    public static void sendTo(ServerPlayerEntity player) {
        TrainMapTexturePayload payload = payloadFor(player.getServerWorld());
        if (payload != null) {
            ServerPlayNetworking.send(player, payload);
        }
    }

    private static TrainMapTexturePayload payloadFor(ServerWorld world) {
        MapVariablesWorldComponent variables = MapVariablesWorldComponent.KEY.get(world);
        Box box = variables != null ? variables.getPlayArea() : null;
        if (box == null) {
            return null;
        }
        int originX = (int) Math.floor(box.minX) - MARGIN_X;
        int originZ = (int) Math.floor(box.minZ) - MARGIN_Z;
        int width = (int) Math.ceil(box.maxX) - originX + MARGIN_X;
        int height = (int) Math.ceil(box.maxZ) - originZ + MARGIN_Z;
        String key = originX + ":" + originZ + ":" + width + "x" + height;
        if (key.equals(cachedKey) && cachedPayload != null) {
            return cachedPayload;
        }
        byte[] rgb = new byte[width * height * 3];
        BlockPos.Mutable mutable = new BlockPos.Mutable();
        for (int z = 0; z < height; z++) {
            int worldZ = originZ + z;
            for (int x = 0; x < width; x++) {
                int worldX = originX + x;
                int color = topColor(world, mutable, worldX, worldZ);
                int idx = (z * width + x) * 3;
                rgb[idx] = (byte) ((color >> 16) & 0xFF);
                rgb[idx + 1] = (byte) ((color >> 8) & 0xFF);
                rgb[idx + 2] = (byte) (color & 0xFF);
            }
        }
        cachedKey = key;
        cachedPayload = new TrainMapTexturePayload(originX, originZ, width, height, rgb);
        return cachedPayload;
    }

    private static int topColor(ServerWorld world, BlockPos.Mutable mutable, int x, int z) {
        Chunk chunk = world.getChunkManager().getWorldChunk(x >> 4, z >> 4, false);
        if (!(chunk instanceof WorldChunk worldChunk)) {
            return 0x33502F;
        }
        int y = worldChunk.getHeightmap(Heightmap.Type.WORLD_SURFACE).get(x & 15, z & 15);
        if (y <= world.getBottomY()) {
            return 0x33502F;
        }
        mutable.set(x, y - 1, z);
        BlockState state = world.getBlockState(mutable);
        if (state.isAir()) {
            return 0x33502F;
        }
        MapColor mapColor = state.getMapColor(world, mutable);
        return mapColor != null ? mapColor.color : 0x33502F;
    }
}
