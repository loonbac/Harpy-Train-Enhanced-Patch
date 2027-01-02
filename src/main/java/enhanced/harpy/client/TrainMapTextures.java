package enhanced.harpy.client;

import dev.doctor4t.wathe.cca.MapVariablesWorldComponent;
import dev.doctor4t.wathe.cca.TrainWorldComponent;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockRenderType;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.model.BakedModel;
import net.minecraft.client.render.model.BakedQuad;
import net.minecraft.client.texture.AbstractTexture;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.texture.Sprite;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.fluid.FluidState;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.Heightmap;
import net.minecraft.world.chunk.Chunk;

/**
 * Live overhead map textures generated from the loaded world: block
 * top-face sprites from the atlas (real textures, biome tint, height
 * shading, interior sampling inside the train). Shared by the held
 * tablet renderer; generation happens on the client render thread and
 * is cached per view bounds / items state.
 */
public final class TrainMapTextures {
    public static final int TERRAIN_TILE = 8;
    private static final int SCROLL_RESERVE = 160;
    private static final int FALLBACK = 0x3A3A3A;

    private static String terrainKey;
    private static NativeImageBackedTexture terrainTexture;
    private static Identifier terrainTextureId;
    private static float terrainU0Px;
    // Client scenery offset grows by speed/73.8 per tick (see
    // SceneryWorldRendererMixin); the map wrap itself uses loopSpan of
    // loaded chunks, never the 3D wrap of 1536 (docs/TRAIN_ILLUSION.md §5).

    private static String trainKey;
    private static NativeImageBackedTexture trainTexture;
    private static Identifier trainTextureId;
    private static int trainTile = 16;

    public static float terrainU0Px() {
        return terrainU0Px;
    }

    public static int trainTile() {
        return trainTile;
    }

    private TrainMapTextures() {
    }

    private static boolean isReindeer(BlockState state) {
        return Registries.BLOCK.getId(state.getBlock()).getPath().contains("reindeer");
    }

    private static boolean skipBlock(BlockState state) {
        if (state.isAir()) {
            return true;
        }
        if (state.getRenderType() == BlockRenderType.INVISIBLE) {
            // Invisible render type usually means no visible geometry, but a
            // reindeer section may still carry a particle sprite worth drawing.
            if (!isReindeer(state)) {
                return true;
            }
            try {
                return false;
            } catch (RuntimeException ignored) {
                return true;
            }
        }
        return false;
    }

    private record Column(BlockState state, BlockState below, FluidState fluid, int y) {
    }

    private static boolean scenerySourceLoaded(MinecraftClient client, int sourceX, int sourceZ) {
        if (!client.world.getChunkManager().isChunkLoaded(sourceX >> 4, sourceZ >> 4)) {
            return false;
        }
        Chunk chunk = client.world.getChunk(sourceX >> 4, sourceZ >> 4);
        int topY = chunk.getHeightmap(Heightmap.Type.WORLD_SURFACE).get(sourceX & 15, sourceZ & 15);
        return topY > client.world.getBottomY();
    }

    private static boolean isReindeerReins(BlockState state) {
        return Registries.BLOCK.getId(state.getBlock()).getPath().contains("reindeer_reins");
    }

    private static boolean isClosedCarColumn(MinecraftClient client, BlockPos.Mutable mutable,
                                             int worldX, int worldZ, int topY) {
        int floorY = (int) Math.floor(client.world.getBottomY());
        for (int y = topY - 4; y > Math.max(floorY, topY - 12); y--) {
            mutable.set(worldX, y, worldZ);
            if (skipBlock(client.world.getBlockState(mutable))) {
                continue;
            }
            mutable.set(worldX, y + 1, worldZ);
            return skipBlock(client.world.getBlockState(mutable));
        }
        return false;
    }

    /**
     * The front sleigh carries the hollow Santa statue: its top is well
     * above the uniform car roof and the first ~20 blocks from the
     * sleigh front are never closed passenger cars. Never cut there.
     */
    private static boolean isSleighStatueZone(MinecraftClient client, Box box, int worldX, int worldZ, int topY) {
        Box trainBox = trainBounds(client, box);
        int sleighMinX = (int) Math.floor(trainBox.minX);
        if (worldX < sleighMinX + 18) {
            return true;
        }
        int carRoofY = (int) Math.floor(box.minY) + 6;
        return topY >= carRoofY + 4;
    }

    static Column sampleColumn(MinecraftClient client, BlockPos.Mutable mutable, Box box, int worldX, int worldZ, boolean interior) {
        Chunk chunk = client.world.getChunk(worldX >> 4, worldZ >> 4);
        int topY = chunk.getHeightmap(Heightmap.Type.WORLD_SURFACE).get(worldX & 15, worldZ & 15);
        int bottom = client.world.getBottomY();
        int chosenY = Math.max(bottom, topY - 1);
        int minInteriorY = Math.max(bottom, (int) Math.floor(box.minY));
        boolean roofHeight = topY >= (int) Math.floor(box.minY) + 6;
        boolean reindeerTop = false;
        for (int dy = 1; dy <= 3 && topY - dy >= minInteriorY; dy++) {
            mutable.set(worldX, topY - dy, worldZ);
            if (isReindeer(client.world.getBlockState(mutable))) {
                reindeerTop = true;
                break;
            }
        }
        boolean closedCar = interior && roofHeight && !reindeerTop && topY - 1 >= minInteriorY
                && isClosedCarColumn(client, mutable, worldX, worldZ, topY)
                && !isSleighStatueZone(client, box, worldX, worldZ, topY);
        if (closedCar) {
            for (int y = topY - 4; y > minInteriorY; y--) {
                mutable.set(worldX, y, worldZ);
                if (skipBlock(client.world.getBlockState(mutable))) {
                    continue;
                }
                mutable.set(worldX, y + 1, worldZ);
                if (skipBlock(client.world.getBlockState(mutable))) {
                    chosenY = y;
                    break;
                }
            }
            if (chosenY < minInteriorY) {
                chosenY = Math.max(bottom, topY - 1);
            }
        }
        int guardDown = 0;
        while (guardDown++ < 8) {
            mutable.set(worldX, chosenY, worldZ);
            if (!skipBlock(client.world.getBlockState(mutable))) {
                break;
            }
            if (chosenY <= bottom + 1) {
                break;
            }
            chosenY--;
        }
        mutable.set(worldX, chosenY, worldZ);
        BlockState state = client.world.getBlockState(mutable);
        BlockState below = null;
        for (int y = chosenY - 1; y > bottom && y >= chosenY - 6; y--) {
            mutable.set(worldX, y, worldZ);
            BlockState under = client.world.getBlockState(mutable);
            if (!skipBlock(under)) {
                below = under;
                break;
            }
        }
        FluidState fluid = state.getFluidState();
        return new Column(state, below, fluid.isEmpty() ? null : fluid, chosenY);
    }

    public static Identifier terrainTexture(MinecraftClient client, Box box, double originX, int originZ, int visibleW, int visibleH, float partialTick) {
        Box trainBox = trainBounds(client, box);
        TrainWorldComponent train = null;
        try {
            train = TrainWorldComponent.KEY.get(client.world);
        } catch (RuntimeException ignored) {
            train = null;
        }
        double scrollOffset = (train != null && train.getSpeed() > 0)
                ? (train.getTime() + partialTick) / 73.8 * train.getSpeed()
                : 0.0;
        int loopMinX = (int) Math.floor(box.minX);
        int loopSpan = 128;
        if (client.player != null) {
            int centerCx = client.player.getBlockX() >> 4;
            int centerCz = (int) Math.floor((box.minZ + box.maxZ) / 2.0) >> 4;
            int minCx = centerCx;
            for (int step = 0; step < 4 && client.world.getChunkManager().isChunkLoaded(minCx - 1, centerCz); step++) {
                minCx--;
            }
            int maxCx = centerCx;
            for (int step = 0; step < 4 && client.world.getChunkManager().isChunkLoaded(maxCx + 1, centerCz); step++) {
                maxCx++;
            }
            loopMinX = minCx << 4;
            loopSpan = Math.max(16, (maxCx - minCx + 1) << 4);
        }
        double anchorF = originX;
        long anchor = (long) Math.floor(anchorF);
        int genOriginX = (int) (Math.floorDiv(anchor, 64) * 64 - 64);
        terrainU0Px = (float) ((anchorF - genOriginX) * TERRAIN_TILE);
        int genW = visibleW + SCROLL_RESERVE;
        int genOriginZ = originZ - 8;
        int genH = visibleH + 16;
        String key = genOriginX + ":" + originZ + ":" + genW + "x" + genH + ":"
                + (long) Math.floor(scrollOffset) + ":"
                + client.world.getRegistryKey().getValue();
        if (key.equals(terrainKey) && terrainTextureId != null) {
            return terrainTextureId;
        }
        int railBaseX = findEmptyRailBase(client, box, trainBox);
        try {
            Column[] columns = new Column[genW * genH];
            int[] heights = new int[genW * genH];
            BlockPos.Mutable mutable = new BlockPos.Mutable();
            int minY = Integer.MAX_VALUE;
            int maxY = Integer.MIN_VALUE;
            for (int z = 0; z < genH; z++) {
                int worldZ = genOriginZ + z;
                for (int x = 0; x < genW; x++) {
                    int worldX = genOriginX + x;
                    int idx = z * genW + x;
                    boolean onTrackStrip = worldZ >= trainBox.minZ && worldZ < trainBox.maxZ;
                    int sampleX = Integer.MIN_VALUE;
                    int sampleZ = worldZ;
                    if (onTrackStrip) {
                        sampleX = railBaseX + Math.floorMod(worldX, 4);
                    } else {
                        int shiftX = 0;
                        if (scrollOffset != 0.0) {
                            shiftX = Math.floorMod((int) Math.floor(scrollOffset), 1536) - 768;
                        }
                        int drawLimit = 160;
                        try {
                            if (train != null && train.getTimeOfDay() == TrainWorldComponent.TimeOfDay.SUNDOWN) {
                                drawLimit = 320;
                            }
                        } catch (RuntimeException ignored) {
                            // keep the default limit
                        }
                        boolean moving = scrollOffset != 0.0;
                        if (!moving || Math.abs(shiftX) < drawLimit) {
                            int[][] candidates = moving
                                    ? new int[][]{{worldX - shiftX, worldZ}, {worldX + 512 - shiftX, worldZ - 240}, {worldX - 512 - shiftX, worldZ + 240}}
                                    : new int[][]{{worldX, worldZ}};
                            for (int[] candidate : candidates) {
                                if (scenerySourceLoaded(client, candidate[0], candidate[1])) {
                                    sampleX = candidate[0];
                                    sampleZ = candidate[1];
                                    break;
                                }
                            }
                        }
                    }
                    columns[idx] = sampleX == Integer.MIN_VALUE ? null
                            : sampleColumn(client, mutable, box, sampleX, sampleZ, false);
                    heights[idx] = columns[idx] != null ? columns[idx].y() : 0;
                    if (columns[idx] != null && heights[idx] > client.world.getBottomY()) {
                        minY = Math.min(minY, heights[idx]);
                        maxY = Math.max(maxY, heights[idx]);
                    }
                }
            }
            NativeImage image = new NativeImage(genW * TERRAIN_TILE, genH * TERRAIN_TILE, false);
            Map<BlockState, int[]> tileCache = new HashMap<>();
            Map<FluidState, int[]> fluidCache = new HashMap<>();
            BlockPos.Mutable tintPos = new BlockPos.Mutable();
            double range = Math.max(1.0, (double) maxY - minY);
            for (int z = 0; z < genH; z++) {
                for (int x = 0; x < genW; x++) {
                    int idx = z * genW + x;
                    Column column = columns[idx];
                    if (column == null) {
                        fillRect(image, x * TERRAIN_TILE, z * TERRAIN_TILE, TERRAIN_TILE, TERRAIN_TILE, 0xFF0E121B);
                        continue;
                    }
                    writeColumn(client, image, box, column, heights, idx, x, z, genW, genH,
                            genOriginX, genOriginZ, TERRAIN_TILE, tileCache, fluidCache, tintPos, range);
                }
            }
            if (terrainTexture != null) {
                terrainTexture.close();
            }
            terrainTexture = new NativeImageBackedTexture(image);
            terrainTextureId = client.getTextureManager()
                    .registerDynamicTexture("harpy_train_enhanced/train_map_terrain", terrainTexture);
            terrainKey = key;
            return terrainTextureId;
        } catch (RuntimeException e) {
            return null;
        }
    }
    public static Identifier trainTexture(MinecraftClient client, Box box) {
        Box trainBox = trainBounds(client, box);
        int originX = (int) Math.floor(trainBox.minX);
        int originZ = (int) Math.floor(trainBox.minZ);
        int stripW = (int) Math.ceil(trainBox.maxX) - originX;
        int stripH = (int) Math.ceil(trainBox.maxZ) - originZ;
        int tile = stripW * 16 > 8192 || stripH * 16 > 8192 ? 8 : 16;
        trainTile = tile;
        java.util.List<ItemEntity> droppedItems = new java.util.ArrayList<>();
        long itemsHash = 1;
        for (Entity entity : client.world.getEntities()) {
            if (entity instanceof ItemEntity item
                    && item.getX() >= originX && item.getX() < originX + stripW
                    && item.getZ() >= originZ && item.getZ() < originZ + stripH) {
                droppedItems.add(item);
                itemsHash = itemsHash * 31 + entity.getId()
                        + (long) (entity.getX() * 16) * 7 + (long) (entity.getZ() * 16);
            }
        }
        String key = originX + ":" + originZ + ":" + stripW + "x" + stripH + ":t" + tile + ":"
                + client.world.getRegistryKey().getValue() + ":i" + itemsHash;
        if (key.equals(trainKey) && trainTextureId != null) {
            return trainTextureId;
        }
        try {
            Column[] columns = new Column[stripW * stripH];
            int[] heights = new int[stripW * stripH];
            BlockPos.Mutable mutable = new BlockPos.Mutable();
            int minY = Integer.MAX_VALUE;
            int maxY = Integer.MIN_VALUE;
            for (int z = 0; z < stripH; z++) {
                for (int x = 0; x < stripW; x++) {
                    int idx = z * stripW + x;
                    columns[idx] = sampleColumn(client, mutable, box, originX + x, originZ + z, true);
                    heights[idx] = columns[idx].y();
                    if (heights[idx] > client.world.getBottomY()) {
                        minY = Math.min(minY, heights[idx]);
                        maxY = Math.max(maxY, heights[idx]);
                    }
                }
            }
            int sleighMinX = findSleighMinX(client, mutable, originX, originZ, stripW, stripH);
            NativeImage image = new NativeImage(stripW * tile, stripH * tile, false);
            Map<BlockState, int[]> tileCache = new HashMap<>();
            Map<FluidState, int[]> fluidCache = new HashMap<>();
            BlockPos.Mutable tintPos = new BlockPos.Mutable();
            double range = Math.max(1.0, (double) maxY - minY);
            for (int z = 0; z < stripH; z++) {
                for (int x = 0; x < stripW; x++) {
                    int idx = z * stripW + x;
                    Column column = columns[idx];
                    boolean reindeer = isReindeer(column.state()) && !isReindeerReins(column.state());
                    int worldColX = originX + x;
                    boolean aheadOfSleigh = sleighMinX != Integer.MAX_VALUE && worldColX < sleighMinX;
                    if (aheadOfSleigh || isTrackOnlyColumn(client, mutable, worldColX, originZ + z, column)) {
                        // Transparent: the scrolling rails of terrainTexture
                        // show through; only a reindeer silhouette is painted.
                        if (reindeer) {
                            paintReindeerSilhouette(image, x, z, tile);
                        }
                        continue;
                    }
                    writeColumn(client, image, box, column, heights, idx,
                            x, z, stripW, stripH, originX, originZ, tile, tileCache, fluidCache, tintPos, range);
                }
            }
            for (ItemEntity item : droppedItems) {
                try {
                    Sprite sprite = client.getItemRenderer()
                            .getModel(item.getStack(), client.world, client.player, 0)
                            .getParticleSprite();
                    int[] itemTile = new int[tile * tile + 1];
                    Arrays.fill(itemTile, 0, tile * tile, 0);
                    fillTileFromSprite(client, sprite, itemTile, tile);
                    int baseX = (int) ((item.getX() - originX) * tile) - tile / 2;
                    int baseY = (int) ((item.getZ() - originZ) * tile) - tile / 2;
                    for (int ty = 0; ty < tile; ty++) {
                        for (int tx = 0; tx < tile; tx++) {
                            int argb = itemTile[ty * tile + tx];
                            if (((argb >>> 24) & 0xFF) < 16) {
                                continue;
                            }
                            int px = baseX + tx;
                            int py = baseY + ty;
                            if (px < 0 || py < 0 || px >= stripW * tile || py >= stripH * tile) {
                                continue;
                            }
                            image.setColor(px, py, 0xFF000000
                                    | ((argb & 0xFF) << 16) | (argb & 0xFF00) | ((argb >>> 16) & 0xFF));
                        }
                    }
                } catch (RuntimeException ignored) {
                    // item without a usable model: skip it
                }
            }
            if (trainTexture != null) {
                trainTexture.close();
            }
            trainTexture = new NativeImageBackedTexture(image);
            trainTextureId = client.getTextureManager()
                    .registerDynamicTexture("harpy_train_enhanced/train_map_train", trainTexture);
            trainKey = key;
            return trainTextureId;
        } catch (RuntimeException e) {
            return null;
        }
    }
    static void writeColumn(MinecraftClient client, NativeImage image, Box box, Column column, int[] heights, int idx,
                             int x, int z, int mapW, int mapH,
                             int originX, int originZ, int tile,
                             Map<BlockState, int[]> tileCache, Map<FluidState, int[]> fluidCache,
                             BlockPos.Mutable tintPos, double range) {
        int h = heights[idx];
        int west = h - (x > 0 ? heights[idx - 1] : h);
        int north = h - (z > 0 ? heights[idx - mapW] : h);
        double shade = Math.max(0.5, Math.min(1.35, 0.88 + west * 0.13 + north * 0.07));
        boolean eastTall = x + 1 < mapW && heights[idx + 1] >= h + 2;
        boolean southTall = z + 1 < mapH && heights[idx + mapW] >= h + 2;

        int[] topTile;
        int topTint = -1;
        if (column.fluid() != null) {
            topTile = fluidTile(client, column.fluid(), fluidCache, tile);
            tintPos.set(originX + x, h, originZ + z);
            topTint = client.world.getBiome(tintPos).value().getWaterColor();
        } else {
            topTile = tileFor(client, column.state(), tileCache, tile);
            if (topTile[tile * tile] >= 0) {
                tintPos.set(originX + x, h, originZ + z);
                topTint = client.getBlockColors()
                        .getColor(column.state(), client.world, tintPos, topTile[tile * tile]);
            }
        }
        int[] belowTile = null;
        int belowTint = -1;
        if (column.below() != null && hasTransparency(topTile, tile)) {
            belowTile = tileFor(client, column.below(), tileCache, tile);
            if (belowTile[tile * tile] >= 0) {
                tintPos.set(originX + x, h, originZ + z);
                belowTint = client.getBlockColors()
                        .getColor(column.below(), client.world, tintPos, belowTile[tile * tile]);
            }
        }

        for (int ty = 0; ty < tile; ty++) {
            for (int tx = 0; tx < tile; tx++) {
                int p = ty * tile + tx;
                int argb = topTile[p];
                int alpha = (argb >>> 24) & 0xFF;
                int r = (argb >> 16) & 0xFF;
                int g = (argb >> 8) & 0xFF;
                int b = argb & 0xFF;
                if (belowTile != null && alpha < 255) {
                    int bp = belowTile[p];
                    int br = tinted(bp >> 16 & 0xFF, belowTint, 16);
                    int bg = tinted(bp >> 8 & 0xFF, belowTint, 8);
                    int bb = tinted(bp & 0xFF, belowTint, 0);
                    r = (r * alpha + br * (255 - alpha)) / 255;
                    g = (g * alpha + bg * (255 - alpha)) / 255;
                    b = (b * alpha + bb * (255 - alpha)) / 255;
                }
                r = tinted(r, topTint, 16);
                g = tinted(g, topTint, 8);
                b = tinted(b, topTint, 0);
                double f = shade;
                if (eastTall && tx < 3) {
                    f *= 0.55 + 0.15 * tx;
                }
                if (southTall && ty >= tile - 3) {
                    f *= 0.55 + 0.15 * (tile - 1 - ty);
                }
                image.setColor(x * tile + tx, z * tile + ty, 0xFF000000
                        | (Math.min(255, (int) (b * f)) << 16)
                        | (Math.min(255, (int) (g * f)) << 8)
                        | Math.min(255, (int) (r * f)));
            }
        }
    }
    private static int tinted(int channel, int tint, int shift) {
        if (tint == -1) {
            return channel;
        }
        return channel * ((tint >> shift) & 0xFF) / 255;
    }
    private static boolean hasTransparency(int[] tile, int tileSize) {
        for (int i = 0; i < tileSize * tileSize; i++) {
            if (((tile[i] >>> 24) & 0xFF) < 255) {
                return true;
            }
        }
        return false;
    }

    /**
     * Tile x tile ARGB samples from a block state's real top texture:
     * first UP quad (from the full quad list, so slabs/stairs/carpets/
     * rails are found too), else the particle sprite (beds/chests/etc).
     * Slot tile*tile holds the quad tint index (-1 = untinted).
     */    static int[] tileFor(MinecraftClient client, BlockState state, Map<BlockState, int[]> cache, int tile) {
        int[] entry = cache.get(state);
        if (entry != null) {
            return entry;
        }
        int[] result = new int[tile * tile + 1];
        Arrays.fill(result, 0, tile * tile, 0xFF3A3A3A);
        result[tile * tile] = -1;
        try {
            BakedModel model = client.getBlockRenderManager().getModel(state);
            BakedQuad quad = null;
            for (BakedQuad candidate : model.getQuads(state, null, Random.create())) {
                if (candidate.getFace() == Direction.UP) {
                    quad = candidate;
                    break;
                }
            }
            if (quad == null) {
                List<BakedQuad> upQuads = model.getQuads(state, Direction.UP, Random.create());
                quad = upQuads.isEmpty() ? null : upQuads.get(0);
            }
            Sprite sprite = quad != null ? quad.getSprite() : model.getParticleSprite();
            if (quad != null && quad.hasColor()) {
                result[tile * tile] = quad.getColorIndex();
            }
            fillTileFromSprite(client, sprite, result, tile);
        } catch (RuntimeException ignored) {
            // keep the flat fallback tile
        }
        cache.put(state, result);
        return result;
    }

    private static NativeImage waterStillImage;
    private static final Map<String, NativeImage> SPRITE_IMAGES = new HashMap<>();
    static int[] fluidTile(MinecraftClient client, FluidState fluid, Map<FluidState, int[]> cache, int tile) {
        int[] result = cache.get(fluid);
        if (result != null) {
            return result;
        }
        result = new int[tile * tile + 1];
        Arrays.fill(result, 0, tile * tile, 0xFF3A3A3A);
        result[tile * tile] = -1;
        try {
            if (waterStillImage == null) {
                Identifier id = Identifier.of("minecraft", "textures/block/water_still.png");
                try (var stream = client.getResourceManager().getResource(id).orElseThrow().getInputStream()) {
                    waterStillImage = NativeImage.read(stream);
                }
            }
            int frameH = Math.min(waterStillImage.getWidth(), waterStillImage.getHeight());
            sampleInto(waterStillImage, 0, 0, waterStillImage.getWidth(), frameH, result, tile);
        } catch (Exception ignored) {
            // keep fallback tile
        }
        cache.put(fluid, result);
        return result;
    }
    static void fillTileFromSprite(MinecraftClient client, Sprite sprite, int[] tile, int tileSize) {
        if (sprite == null) {
            return;
        }
        NativeImage image = spriteImage(client, sprite);
        if (image == null) {
            return;
        }
        // spriteImage loads the sprite's OWN texture file, so sampling
        // starts at its origin (0,0), not at the atlas offset. Animated
        // strips (height > width) contribute only their first frame.
        int frameH = Math.min(image.getWidth(), image.getHeight());
        sampleInto(image, 0, 0, Math.max(1, image.getWidth()), Math.max(1, frameH),
                tile, tileSize);
    }

    private static void sampleInto(NativeImage image, int sx, int sy, int sw, int sh, int[] tile, int tileSize) {
        for (int ty = 0; ty < tileSize; ty++) {
            for (int tx = 0; tx < tileSize; tx++) {
                int px = image.getColor(sx + (2 * tx + 1) * sw / (2 * tileSize),
                        sy + (2 * ty + 1) * sh / (2 * tileSize));
                if ((px >>> 24) >= 16) {
                    // NativeImage stores ABGR; convert to ARGB for the tile.
                    tile[ty * tileSize + tx] = 0xFF000000
                            | ((px & 0xFF) << 16) | (px & 0xFF00) | ((px >>> 16) & 0xFF);
                }
            }
        }
    }

    /**
     * Loads a sprite's own texture file (textures/<path>.png) from the
     * resource manager, cached per sprite id. This avoids depending on
     * atlas internals, whose concrete texture class varies by state.
     */
    static NativeImage spriteImage(MinecraftClient client, Sprite sprite) {
        Identifier sid = sprite.getContents().getId();
        String key = sid.getNamespace() + ":" + sid.getPath();
        NativeImage cached = SPRITE_IMAGES.get(key);
        if (cached != null) {
            return cached;
        }
        Identifier resource = Identifier.of(sid.getNamespace(), "textures/" + sid.getPath() + ".png");
        try (var stream = client.getResourceManager().getResource(resource).orElseThrow().getInputStream()) {
            NativeImage image = NativeImage.read(stream);
            SPRITE_IMAGES.put(key, image);
            return image;
        } catch (Exception e) {
            return null;
        }
    }

    private static volatile Box cachedTrainBounds;
    private static volatile String cachedTrainBoundsKey;

    /**
     * Tight box of the real train cars inside playArea. Preferred source:
     * the world reset template area (resetTemplateArea + resetPasteOffset)
     * when it lands inside playArea; otherwise a bounded scan around the
     * playArea center for elevated car-roof columns, at most +-6 blocks
     * from the train axis. Everything outside this box belongs to the
     * scrolling terrain layer instead of the static train layer.
     */
    public static Box trainBounds(MinecraftClient client, Box playArea) {
        String key = playArea.minX + ":" + playArea.minZ + ":" + playArea.maxX + ":" + playArea.maxZ
                + ":" + client.world.getRegistryKey().getValue();
        Box cached = cachedTrainBounds;
        if (key.equals(cachedTrainBoundsKey) && cached != null) {
            return cached;
        }
        try {
            var vars = MapVariablesWorldComponent.KEY.get(client.world);
            Box template = vars.getResetTemplateArea();
            net.minecraft.util.math.Vec3i paste = vars.getResetPasteOffset();
            if (template != null && paste != null) {
                Box pasted = new Box(template.minX + paste.getX(), template.minY + paste.getY(),
                        template.minZ + paste.getZ(), template.maxX + paste.getX(),
                        template.maxY + paste.getY(), template.maxZ + paste.getZ());
                if (pasted.minX >= playArea.minX - 0.5 && pasted.maxX <= playArea.maxX + 0.5
                        && pasted.minZ >= playArea.minZ - 0.5 && pasted.maxZ <= playArea.maxZ + 0.5
                        && pasted.maxZ - pasted.minZ <= playArea.maxZ - playArea.minZ) {
                    Box trimmed = new Box(playArea.minX, playArea.minY, pasted.minZ,
                            playArea.maxX, playArea.maxY, pasted.maxZ);
                    Box result = trimTrainEdges(client, playArea, trimmed);
                    if (client.world.getChunkManager().isChunkLoaded(centerChunkX(client, playArea), centerChunkZ(playArea))) {
                        cachedTrainBounds = result;
                        cachedTrainBoundsKey = key;
                    }
                    return result;
                }
            }
        } catch (RuntimeException ignored) {
            // fall through to the scan
        }
        double centerZ = (playArea.minZ + playArea.maxZ) / 2.0;
        int centerXi = (int) Math.floor((playArea.minX + playArea.maxX) / 2.0);
        int centerZi = (int) Math.floor(centerZ);
        int scanMinZ = Math.max((int) Math.floor(playArea.minZ), centerZi - 6);
        int scanMaxZ = Math.min((int) Math.ceil(playArea.maxZ) - 1, centerZi + 6);
        int[] roofHeights = new int[scanMaxZ - scanMinZ + 1];
        java.util.Arrays.fill(roofHeights, Integer.MIN_VALUE);
        for (int z = scanMinZ; z <= scanMaxZ; z++) {
            Chunk chunk = client.world.getChunk(centerXi >> 4, z >> 4);
            roofHeights[z - scanMinZ] = chunk.getHeightmap(Heightmap.Type.WORLD_SURFACE).get(centerXi & 15, z & 15);
        }
        int maxRoof = Integer.MIN_VALUE;
        for (int h : roofHeights) {
            maxRoof = Math.max(maxRoof, h);
        }
        int foundMinZ = scanMaxZ + 1;
        int foundMaxZ = scanMinZ - 1;
        for (int z = scanMinZ; z <= scanMaxZ; z++) {
            if (roofHeights[z - scanMinZ] >= maxRoof - 2) {
                foundMinZ = Math.min(foundMinZ, z);
                foundMaxZ = Math.max(foundMaxZ, z);
            }
        }
        Box result;
        if (foundMaxZ >= foundMinZ) {
            result = new Box(playArea.minX, playArea.minY, Math.max(playArea.minZ, foundMinZ),
                    playArea.maxX, playArea.maxY, Math.min(playArea.maxZ, foundMaxZ + 1.0));
        } else {
            result = new Box(playArea.minX, playArea.minY, centerZ - 5.0,
                    playArea.maxX, playArea.maxY, centerZ + 5.0);
        }
        result = trimTrainEdges(client, playArea, result);
        cachedTrainBounds = result;
        cachedTrainBoundsKey = key;
        return result;
    }

    private static int centerChunkX(MinecraftClient client, Box playArea) {
        int centerX = client.player != null
                ? client.player.getBlockX()
                : (int) Math.floor((playArea.minX + playArea.maxX) / 2.0);
        return centerX >> 4;
    }

    private static int centerChunkZ(Box playArea) {
        return ((int) Math.floor((playArea.minZ + playArea.maxZ) / 2.0)) >> 4;
    }

    private static Box trimTrainEdges(MinecraftClient client, Box playArea, Box bounds) {
        int minZ = (int) Math.floor(bounds.minZ);
        int maxZ = (int) Math.ceil(bounds.maxZ) - 1;
        int minX = (int) Math.floor(playArea.minX);
        int maxX = (int) Math.ceil(playArea.maxX) - 1;
        if (maxZ - minZ < 4 || maxX <= minX) {
            return bounds;
        }
        int[] sampleXs = new int[5];
        for (int i = 0; i < 5; i++) {
            sampleXs[i] = minX + (maxX - minX) * i / 4;
        }
        if (client.player != null) {
            sampleXs[2] = client.player.getBlockX();
        }
        int globalMaxRoof = Integer.MIN_VALUE;
        int[] rowMax = new int[maxZ - minZ + 1];
        java.util.Arrays.fill(rowMax, Integer.MIN_VALUE);
        for (int z = minZ; z <= maxZ; z++) {
            for (int sx : sampleXs) {
                if (!client.world.getChunkManager().isChunkLoaded(sx >> 4, z >> 4)) {
                    continue;
                }
                Chunk chunk = client.world.getChunk(sx >> 4, z >> 4);
                int topY = chunk.getHeightmap(Heightmap.Type.WORLD_SURFACE).get(sx & 15, z & 15);
                rowMax[z - minZ] = Math.max(rowMax[z - minZ], topY);
                globalMaxRoof = Math.max(globalMaxRoof, topY);
            }
        }
        if (globalMaxRoof == Integer.MIN_VALUE) {
            return bounds;
        }
        int threshold = globalMaxRoof - 2;
        final int origMinZ = minZ;
        while (maxZ - minZ >= 4 && rowMax[minZ - origMinZ] < threshold) {
            minZ++;
        }
        while (maxZ - minZ >= 4 && rowMax[maxZ - origMinZ] < threshold) {
            maxZ--;
        }
        // Trim empty track ends in X: a column stays only if some row in
        // [minZ..maxZ] reaches car-roof height or is a reindeer block, so
        // bare rails ahead/behind scroll with the terrain instead.
        int trimMinX = minX;
        int trimMaxX = maxX;
        BlockPos.Mutable probe = new BlockPos.Mutable();
        while (trimMaxX - trimMinX >= 8 && !columnHasTrainStructure(client, probe, trimMinX, minZ, maxZ, threshold)) {
            trimMinX++;
        }
        while (trimMaxX - trimMinX >= 8 && !columnHasTrainStructure(client, probe, trimMaxX, minZ, maxZ, threshold)) {
            trimMaxX--;
        }
        return new Box(trimMinX, bounds.minY, minZ, trimMaxX + 1.0, bounds.maxY, maxZ + 1.0);
    }

    private static int findEmptyRailBase(MinecraftClient client, Box playArea, Box trainBox) {
        int searchEndX = (int) Math.floor(trainBox.minX) - 1;
        int searchStartX = (int) Math.floor(playArea.minX);
        int minZ = (int) Math.floor(trainBox.minZ);
        int maxZ = (int) Math.ceil(trainBox.maxZ) - 1;
        int threshold = (int) Math.floor(playArea.minY) + 4;
        BlockPos.Mutable probe = new BlockPos.Mutable();
        for (int base = searchEndX - 3; base >= searchStartX; base--) {
            boolean emptyRun = true;
            for (int x = base; x < base + 4 && emptyRun; x++) {
                if (columnHasTrainStructure(client, probe, x, minZ, maxZ, threshold)) {
                    emptyRun = false;
                }
            }
            if (emptyRun) {
                return base;
            }
        }
        return searchEndX - 3;
    }

    private static int findSleighMinX(MinecraftClient client, BlockPos.Mutable mutable,
                                       int originX, int originZ, int stripW, int stripH) {
        int sleighMinX = Integer.MAX_VALUE;
        for (int x = 0; x < stripW; x++) {
            for (int z = 0; z < stripH; z++) {
                int worldX = originX + x;
                int worldZ = originZ + z;
                if (!client.world.getChunkManager().isChunkLoaded(worldX >> 4, worldZ >> 4)) {
                    continue;
                }
                Chunk chunk = client.world.getChunk(worldX >> 4, worldZ >> 4);
                int topY = chunk.getHeightmap(Heightmap.Type.WORLD_SURFACE).get(worldX & 15, worldZ & 15);
                mutable.set(worldX, topY - 1, worldZ);
                BlockState top = client.world.getBlockState(mutable);
                if (isReindeer(top) || isReindeerReins(top) || isRailPath(top)) {
                    continue;
                }
                if (topY >= (int) Math.floor(client.world.getBottomY()) + 6) {
                    sleighMinX = Math.min(sleighMinX, worldX);
                }
            }
        }
        return sleighMinX;
    }

    private static boolean isRailPath(BlockState state) {
        String path = Registries.BLOCK.getId(state.getBlock()).getPath();
        return path.contains("rail") || path.contains("powered_rail") || path.contains("detector_rail")
                || path.contains("activator_rail");
    }

    private static void fillRect(NativeImage image, int x0, int y0, int w, int h, int argb) {
        for (int py = y0; py < y0 + h; py++) {
            for (int px = x0; px < x0 + w; px++) {
                if (px >= 0 && py >= 0 && px < image.getWidth() && py < image.getHeight()) {
                    image.setColor(px, py, argb);
                }
            }
        }
    }

    private static boolean isTrackOnlyColumn(MinecraftClient client, BlockPos.Mutable mutable,
                                              int worldX, int worldZ, Column column) {
        if (column == null) {
            return false;
        }
        BlockState top = column.state();
        if (isReindeer(top) || isReindeerReins(top)) {
            return true;
        }
        String path = Registries.BLOCK.getId(top.getBlock()).getPath();
        return path.contains("rail") || path.contains("powered_rail") || path.contains("detector_rail")
                || path.contains("activator_rail");
    }

    private static void paintReindeerSilhouette(NativeImage image, int colX, int colZ, int tile) {
        // 3 blocks long (X) by 1.5 blocks wide (Z), centered on the reindeer
        // block: instantly recognizable pulling the sleigh.
        int cx = colX * tile + tile / 2;
        int cy = colZ * tile + tile / 2;
        int w = tile * 3;
        int h = tile * 3 / 2;
        int x0 = cx - w / 2;
        int y0 = cy - h / 2;
        int edgePx = Math.max(1, tile / 8);
        for (int py = y0; py < y0 + h; py++) {
            for (int px = x0; px < x0 + w; px++) {
                if (px < 0 || py < 0 || px >= image.getWidth() || py >= image.getHeight()) {
                    continue;
                }
                boolean edge = px - x0 < edgePx || py - y0 < edgePx
                        || x0 + w - 1 - px < edgePx || y0 + h - 1 - py < edgePx;
                image.setColor(px, py, edge ? 0xFF2A1D12 : 0xFF9C6639);
            }
        }
        // Head/antler detail toward -X: small lighter notch on the front.
        int hx = x0;
        int hy = cy - tile / 4;
        for (int py = hy; py < hy + tile / 2; py++) {
            for (int px = hx; px < hx + tile / 2; px++) {
                if (px < 0 || py < 0 || px >= image.getWidth() || py >= image.getHeight()) {
                    continue;
                }
                image.setColor(px, py, 0xFFC89B6A);
            }
        }
    }

    private static boolean columnHasTrainStructure(MinecraftClient client, BlockPos.Mutable mutable,
                                                   int x, int minZ, int maxZ, int roofThreshold) {
        boolean anyLoaded = false;
        for (int z = minZ; z <= maxZ; z++) {
            if (!client.world.getChunkManager().isChunkLoaded(x >> 4, z >> 4)) {
                continue;
            }
            anyLoaded = true;
            Chunk chunk = client.world.getChunk(x >> 4, z >> 4);
            int topY = chunk.getHeightmap(Heightmap.Type.WORLD_SURFACE).get(x & 15, z & 15);
            if (topY >= roofThreshold) {
                return true;
            }
            mutable.set(x, topY - 1, z);
            if (topY - 1 >= client.world.getBottomY() && isReindeer(client.world.getBlockState(mutable))) {
                return true;
            }
        }
        return !anyLoaded;
    }

    public static Box playArea(MinecraftClient client) {
        if (client == null || client.world == null) {
            return new Box(-140.0, 0.0, -550.5, 230.0, 0.0, -520.5);
        }
        try {
            Box box = MapVariablesWorldComponent.KEY.get(client.world).getPlayArea();
            return box != null ? box : new Box(-140.0, 0.0, -550.5, 230.0, 0.0, -520.5);
        } catch (RuntimeException e) {
            return new Box(-140.0, 0.0, -550.5, 230.0, 0.0, -520.5);
        }
    }
}
