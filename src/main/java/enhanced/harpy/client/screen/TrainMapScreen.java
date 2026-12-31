package enhanced.harpy.client.screen;

import dev.doctor4t.wathe.cca.MapVariablesWorldComponent;
import enhanced.harpy.client.TrainMapClientState;
import enhanced.harpy.network.TrainMapPositionsPayload;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockRenderType;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.render.model.BakedModel;
import net.minecraft.client.render.model.BakedQuad;
import net.minecraft.client.texture.AbstractTexture;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.texture.Sprite;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.fluid.FluidState;
import net.minecraft.registry.RegistryKey;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.Heightmap;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.chunk.Chunk;
import org.lwjgl.glfw.GLFW;

/**
 * The Localizador's overhead minimap, rendered live from the world in two
 * layers: terrain blocks sampled from the world scrolling past (the train
 * is "moving", so the landscape flows by), and the train itself sampled
 * with roofs skipped so its interiors read from above, drawn static and
 * aligned over the terrain. Player dots (never names) float over both;
 * the viewer's own dot is cyan. Hold Tab to peek at the game, E to close.
 */
public class TrainMapScreen extends Screen {
    private static final int[] ZOOMS = {24, 16, 8, 4};
    private static final int TERRAIN_TILE = 8;
    private static final int SCROLL_RESERVE = 160;
    private static final double SCROLL_SPEED = 6.0; // blocks per second
    private static final int FALLBACK = 0x3A3A3A;

    private static String terrainKey;
    private static float terrainU0Px;
    private static NativeImageBackedTexture terrainTexture;
    private static Identifier terrainTextureId;

    private static String trainKey;
    private static NativeImageBackedTexture trainTexture;
    private static Identifier trainTextureId;
    private static int trainTile = 16;

    private int zoomIdx = 1;
    private boolean tabHeld;
    private int zoomInX, zoomInY, zoomOutX, zoomOutY;

    public TrainMapScreen() {
        super(Text.translatable("screen.harpy_train_enhanced.train_map.title"));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        if (this.tabHeld) {
            return;
        }
        this.renderBackground(context, mouseX, mouseY, delta);
        int x0 = 8;
        int y0 = 30;
        int panelW = this.width - 16;
        int panelH = this.height - 58;

        Box box = this.playArea();
        int pxPerBlock = ZOOMS[this.zoomIdx];
        int visibleW = Math.max(8, panelW / pxPerBlock);
        int visibleH = Math.max(8, panelH / pxPerBlock);
        int centerX = this.client.player != null ? this.client.player.getBlockX() : (int) box.getCenter().x;
        double px = this.client.player != null
                ? MathHelper.lerp(delta, this.client.player.prevX, this.client.player.getX()) : box.getCenter().x;
        double pz = this.client.player != null
                ? MathHelper.lerp(delta, this.client.player.prevZ, this.client.player.getZ()) : box.getCenter().z;
        double exactCenterX = px;
        int centerZ = (int) Math.round((box.minZ + box.maxZ) / 2.0);
        int snapStep = Math.max(1, 64 / pxPerBlock);
        int originX = snap(centerX - visibleW / 2, snapStep);
        int originZ = centerZ - visibleH / 2;
        float finePx = (float) ((exactCenterX - visibleW / 2.0 - originX) * pxPerBlock);

        Identifier terrainId = this.terrainTexture(box, originX, originZ, visibleW, visibleH);
        context.enableScissor(x0, y0, x0 + panelW, y0 + panelH);
        var matrices = context.getMatrices();
        matrices.push();
        matrices.translate(-finePx, 0.0F, 0.0F);
        if (terrainId != null) {
            drawTerrainLayer(context, terrainId, x0, y0, panelW, panelH, visibleW, visibleH);
        } else {
            context.fill(x0, y0, x0 + panelW, y0 + panelH, 0xFF22301E);
        }

        Identifier trainId = this.trainTexture(box);
        if (trainId != null) {
            drawTrainLayer(context, trainId, x0, y0, panelW, panelH, box, originX, originZ, visibleW, visibleH);
        }

        drawTabletFrame(context, x0, y0, panelW, panelH);
        drawChunkGrid(context, x0, y0, panelW, panelH, originX, originZ, visibleW, visibleH);
        drawDots(context, x0, y0, panelW, panelH, originX, originZ, visibleW, visibleH, delta, px, pz);
        matrices.pop();
        context.disableScissor();
        drawInfoBox(context, x0, y0);
        drawCompassAndZoom(context, x0 + panelW, y0);

        context.drawCenteredTextWithShadow(this.textRenderer,
                Text.translatable("screen.harpy_train_enhanced.train_map.hint").getString(),
                this.width / 2, y0 + panelH + 10, 0xAAAAAA);
        context.drawCenteredTextWithShadow(this.textRenderer,
                Text.translatable("screen.harpy_train_enhanced.train_map.controls").getString(),
                this.width / 2, y0 + panelH + 21, 0x777777);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_TAB) {
            enhanced.harpy.client.EnhancedClientMod.tabPeek = true;
            this.client.setScreen(null);
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_E && this.client != null) {
            this.client.setScreen(null);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            if (mouseX >= this.zoomInX && mouseX < this.zoomInX + 18
                    && mouseY >= this.zoomInY && mouseY < this.zoomInY + 18
                    && this.zoomIdx > 0) {
                this.zoomIdx--;
                return true;
            }
            if (mouseX >= this.zoomOutX && mouseX < this.zoomOutX + 18
                    && mouseY >= this.zoomOutY && mouseY < this.zoomOutY + 18
                    && this.zoomIdx < ZOOMS.length - 1) {
                this.zoomIdx++;
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private static int snap(int v, int step) {
        return Math.floorDiv(v, step) * step;
    }

    private static boolean skipBlock(BlockState state) {
        return state.isAir() || state.getRenderType() == BlockRenderType.INVISIBLE;
    }

    private void drawTerrainLayer(DrawContext context, Identifier textureId,
                                  int x0, int y0, int panelW, int panelH, int visibleW, int visibleH) {
        float u0 = terrainU0Px;
        var matrices = context.getMatrices();
        matrices.push();
        matrices.translate(x0, y0, 0);
        matrices.scale(panelW / (float) (visibleW * TERRAIN_TILE),
                panelH / (float) (visibleH * TERRAIN_TILE), 1.0F);
        context.drawTexture(textureId, 0, 0, u0, 8 * TERRAIN_TILE,
                visibleW * TERRAIN_TILE, visibleH * TERRAIN_TILE,
                (visibleW + SCROLL_RESERVE) * TERRAIN_TILE, (visibleH + 16) * TERRAIN_TILE);
        matrices.pop();
    }

    private void drawTrainLayer(DrawContext context, Identifier textureId,
                                int x0, int y0, int panelW, int panelH, Box box,
                                int originX, int originZ, int visibleW, int visibleH) {
        int stripOriginX = (int) Math.floor(box.minX);
        int stripOriginZ = (int) Math.floor(box.minZ);
        int stripW = (int) Math.ceil(box.maxX) - stripOriginX;
        int stripH = (int) Math.ceil(box.maxZ) - stripOriginZ;
        float scaleX = panelW / (float) visibleW;
        float scaleY = panelH / (float) visibleH;
        int destX = x0 + Math.round((stripOriginX - originX) * scaleX);
        int destY = y0 + Math.round((stripOriginZ - originZ) * scaleY);
        var matrices = context.getMatrices();
        matrices.push();
        matrices.translate(destX - 1, destY - 1, 0);
        matrices.scale((stripW * scaleX + 2) / (float) (stripW * trainTile),
                (stripH * scaleY + 2) / (float) (stripH * trainTile), 1.0F);
        context.drawTexture(textureId, 0, 0, 0.0F, 0.0F,
                stripW * trainTile, stripH * trainTile, stripW * trainTile, stripH * trainTile);
        matrices.pop();
    }

    private void drawDots(DrawContext context, int x0, int y0, int panelW, int panelH,
                          double originX, double originZ, double spanX, double spanZ,
                          float partialTick, double selfPx, double selfPz) {
        for (TrainMapPositionsPayload.Dot dot : TrainMapClientState.getInterpolated()) {
            double wx;
            double wz;
            if (dot.self()) {
                wx = selfPx;
                wz = selfPz;
            } else {
                var other = this.client.world != null ? this.client.world.getPlayerByUuid(dot.id()) : null;
                if (other != null) {
                    wx = MathHelper.lerp(partialTick, other.prevX, other.getX());
                    wz = MathHelper.lerp(partialTick, other.prevZ, other.getZ());
                } else {
                    wx = dot.x();
                    wz = dot.z();
                }
            }
            float sx = x0 + (float) ((wx - originX) / Math.max(1.0, spanX) * panelW);
            float sy = y0 + (float) ((wz - originZ) / Math.max(1.0, spanZ) * panelH);
            if (sx < x0 - 8 || sx > x0 + panelW + 8 || sy < y0 - 8 || sy > y0 + panelH + 8) {
                continue;
            }
            var matrices = context.getMatrices();
            matrices.push();
            matrices.translate(sx, sy, 0.0F);
            context.fill(-4, -4, 4, 4, 0xFF141414);
            context.fill(-3, -3, 3, 3, dot.self() ? 0xFF55FFFF : 0xFFFFFFFF);
            matrices.pop();
        }
    }

    private void drawTabletFrame(DrawContext context, int x0, int y0, int w, int h) {
        int bezel = 10;
        int outer = 0xFF15151A;
        int edge = 0xFF3A3A42;
        context.fill(x0 - bezel, y0 - bezel, x0 + w + bezel, y0, outer);
        context.fill(x0 - bezel, y0 + h, x0 + w + bezel, y0 + h + bezel, outer);
        context.fill(x0 - bezel, y0, x0, y0 + h, outer);
        context.fill(x0 + w, y0, x0 + w + bezel, y0 + h, outer);
        context.fill(x0 - 1, y0 - 1, x0 + w + 1, y0, edge);
        context.fill(x0 - 1, y0 + h, x0 + w + 1, y0 + h + 1, edge);
        context.fill(x0 - 1, y0, x0, y0 + h, edge);
        context.fill(x0 + w, y0, x0 + w + 1, y0 + h, edge);
    }

    private void drawChunkGrid(DrawContext context, int x0, int y0, int panelW, int panelH,
                               int originX, int originZ, int mapW, int mapH) {
        int grid = 0x14FFFFFF;
        int startX = ((originX / 16) + 1) * 16;
        for (int gx = startX; gx < originX + mapW; gx += 16) {
            int px = x0 + (gx - originX) * panelW / mapW;
            context.fill(px, y0, px + 1, y0 + panelH, grid);
        }
        int startZ = ((originZ / 16) + 1) * 16;
        for (int gz = startZ; gz < originZ + mapH; gz += 16) {
            int py = y0 + (gz - originZ) * panelH / mapH;
            context.fill(x0, py, x0 + panelW, py + 1, grid);
        }
    }

    private void drawInfoBox(DrawContext context, int x0, int y0) {
        if (this.client == null || this.client.player == null || this.client.world == null) {
            return;
        }
        BlockPos pos = this.client.player.getBlockPos();
        Optional<RegistryKey<Biome>> biomeKey = this.client.world.getBiome(pos).getKey();
        String biome = biomeKey.map(k -> k.getValue().getPath()).orElse("?");
        String mapName = Text.translatable("screen.harpy_train_enhanced.train_map.info_map").getString().toUpperCase();
        String biomeLabel = Text.translatable("screen.harpy_train_enhanced.train_map.info_biome", biome).getString().toUpperCase();
        int w = Math.max(this.textRenderer.getWidth(mapName),
                Math.max(this.textRenderer.getWidth(biomeLabel), 110)) + 12;
        context.fill(x0 + 8, y0 + 8, x0 + 8 + w, y0 + 44, 0xCC101216);
        context.drawTextWithShadow(this.textRenderer, mapName, x0 + 14, y0 + 13, 0xFFFFFF);
        context.drawTextWithShadow(this.textRenderer,
                Text.translatable("screen.harpy_train_enhanced.train_map.info_xyz",
                        pos.getX(), pos.getY(), pos.getZ()).getString().toUpperCase(), x0 + 14, y0 + 24, 0xBBBBBB);
        context.drawTextWithShadow(this.textRenderer, biomeLabel, x0 + 14, y0 + 35, 0xBBBBBB);
    }

    private void drawCompassAndZoom(DrawContext context, int rightX, int y0) {
        int compass = 48;
        int cx = rightX - compass - 8;
        int discCx = cx + compass / 2;
        int discCy = y0 + 4 + compass / 2;
        for (int dy = -26; dy <= 26; dy++) {
            int half = (int) Math.sqrt(26 * 26 - dy * dy);
            context.fill(discCx - half, discCy + dy, discCx + half + 1, discCy + dy + 1, 0x99101216);
        }
        context.drawTexture(Identifier.of("harpy_train_enhanced", "textures/gui/compass.png"),
                cx, y0 + 4, 0.0F, 0.0F, compass, compass, compass, compass);
        this.zoomInX = rightX - 44;
        this.zoomOutX = rightX - 22;
        this.zoomInY = y0 + 58;
        this.zoomOutY = y0 + 58;
        drawZoomButton(context, this.zoomInX, this.zoomInY, "+", this.zoomIdx > 0);
        drawZoomButton(context, this.zoomOutX, this.zoomOutY, "−", this.zoomIdx < ZOOMS.length - 1);
    }

    private void drawZoomButton(DrawContext context, int x, int y, String glyph, boolean enabled) {
        context.fill(x, y, x + 18, y + 18, enabled ? 0xCC20242E : 0x66101216);
        context.drawCenteredTextWithShadow(this.textRenderer, glyph, x + 9, y + 5, enabled ? 0xFFFFFF : 0x777777);
    }

    /** One sampled column: chosen surface block, the solid below it, fluid and height. */
    private record Column(BlockState state, BlockState below, FluidState fluid, int y) {
    }

    private Column sampleColumn(BlockPos.Mutable mutable, Box box, int worldX, int worldZ, boolean interior) {
        Chunk chunk = this.client.world.getChunk(worldX >> 4, worldZ >> 4);
        int topY = chunk.getHeightmap(Heightmap.Type.WORLD_SURFACE).get(worldX & 15, worldZ & 15);
        int bottom = this.client.world.getBottomY();
        int chosenY = Math.max(bottom, topY - 1);
        if (interior && topY > bottom + 4) {
            for (int y = topY - 4; y > bottom; y--) {
                mutable.set(worldX, y, worldZ);
                if (skipBlock(this.client.world.getBlockState(mutable))) {
                    continue;
                }
                mutable.set(worldX, y + 1, worldZ);
                if (skipBlock(this.client.world.getBlockState(mutable))) {
                    chosenY = y;
                    break;
                }
            }
        }
        int guardDown = 0;
        while (guardDown++ < 8) {
            mutable.set(worldX, chosenY, worldZ);
            if (!skipBlock(this.client.world.getBlockState(mutable))) {
                break;
            }
            if (chosenY <= bottom + 1) {
                break;
            }
            chosenY--;
        }
        mutable.set(worldX, chosenY, worldZ);
        BlockState state = this.client.world.getBlockState(mutable);
        BlockState below = null;
        for (int y = chosenY - 1; y > bottom && y >= chosenY - 6; y--) {
            mutable.set(worldX, y, worldZ);
            BlockState under = this.client.world.getBlockState(mutable);
            if (!skipBlock(under)) {
                below = under;
                break;
            }
        }
        FluidState fluid = state.getFluidState();
        return new Column(state, below, fluid.isEmpty() ? null : fluid, chosenY);
    }

    private Identifier terrainTexture(Box box, int originX, int originZ, int visibleW, int visibleH) {
        double scrollTotal = System.currentTimeMillis() / 1000.0 * SCROLL_SPEED;
        double anchorF = originX - scrollTotal;
        long anchor = (long) Math.floor(anchorF);
        int genOriginX = (int) (Math.floorDiv(anchor, 64) * 64 - 64);
        terrainU0Px = (float) ((anchorF - genOriginX) * TERRAIN_TILE);
        int genW = visibleW + SCROLL_RESERVE;
        int genOriginZ = originZ - 8;
        int genH = visibleH + 16;
        String key = genOriginX + ":" + originZ + ":" + genW + "x" + genH + ":"
                + this.client.world.getRegistryKey().getValue();
        if (key.equals(terrainKey) && terrainTextureId != null) {
            return terrainTextureId;
        }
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
                    boolean insideTrain = worldX >= box.minX + 1 && worldX < box.maxX - 1
                            && worldZ >= box.minZ + 1 && worldZ < box.maxZ - 1;
                    columns[idx] = insideTrain ? null : sampleColumn(mutable, box, worldX, worldZ, false);
                    heights[idx] = columns[idx] != null ? columns[idx].y() : 0;
                    if (columns[idx] != null && heights[idx] > this.client.world.getBottomY()) {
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
                        continue;
                    }
                    writeColumn(image, box, column, heights, idx, x, z, genW, genH,
                            genOriginX, genOriginZ, TERRAIN_TILE, tileCache, fluidCache, tintPos, range);
                }
            }
            if (terrainTexture != null) {
                terrainTexture.close();
            }
            terrainTexture = new NativeImageBackedTexture(image);
            terrainTextureId = this.client.getTextureManager()
                    .registerDynamicTexture("harpy_train_enhanced/train_map_terrain", terrainTexture);
            terrainKey = key;
            return terrainTextureId;
        } catch (RuntimeException e) {
            return null;
        }
    }

    private Identifier trainTexture(Box box) {
        int originX = (int) Math.floor(box.minX);
        int originZ = (int) Math.floor(box.minZ);
        int stripW = (int) Math.ceil(box.maxX) - originX;
        int stripH = (int) Math.ceil(box.maxZ) - originZ;
        int tile = stripW * 16 > 8192 || stripH * 16 > 8192 ? 8 : 16;
        trainTile = tile;
        java.util.List<ItemEntity> droppedItems = new java.util.ArrayList<>();
        long itemsHash = 1;
        for (Entity entity : this.client.world.getEntities()) {
            if (entity instanceof ItemEntity item
                    && item.getX() >= originX && item.getX() < originX + stripW
                    && item.getZ() >= originZ && item.getZ() < originZ + stripH) {
                droppedItems.add(item);
                itemsHash = itemsHash * 31 + entity.getId()
                        + (long) (entity.getX() * 16) * 7 + (long) (entity.getZ() * 16);
            }
        }
        String key = originX + ":" + originZ + ":" + stripW + "x" + stripH + ":t" + tile + ":"
                + this.client.world.getRegistryKey().getValue() + ":i" + itemsHash;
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
                    columns[idx] = sampleColumn(mutable, box, originX + x, originZ + z, true);
                    heights[idx] = columns[idx].y();
                    if (heights[idx] > this.client.world.getBottomY()) {
                        minY = Math.min(minY, heights[idx]);
                        maxY = Math.max(maxY, heights[idx]);
                    }
                }
            }
            NativeImage image = new NativeImage(stripW * tile, stripH * tile, false);
            Map<BlockState, int[]> tileCache = new HashMap<>();
            Map<FluidState, int[]> fluidCache = new HashMap<>();
            BlockPos.Mutable tintPos = new BlockPos.Mutable();
            double range = Math.max(1.0, (double) maxY - minY);
            for (int z = 0; z < stripH; z++) {
                for (int x = 0; x < stripW; x++) {
                    writeColumn(image, box, columns[z * stripW + x], heights, z * stripW + x,
                            x, z, stripW, stripH, originX, originZ, tile, tileCache, fluidCache, tintPos, range);
                }
            }
            for (ItemEntity item : droppedItems) {
                try {
                    Sprite sprite = this.client.getItemRenderer()
                            .getModel(item.getStack(), this.client.world, this.client.player, 0)
                            .getParticleSprite();
                    int[] itemTile = new int[tile * tile + 1];
                    Arrays.fill(itemTile, 0, tile * tile, 0);
                    fillTileFromSprite(sprite, itemTile, tile);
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
            trainTextureId = this.client.getTextureManager()
                    .registerDynamicTexture("harpy_train_enhanced/train_map_train", trainTexture);
            trainKey = key;
            return trainTextureId;
        } catch (RuntimeException e) {
            return null;
        }
    }

    private void writeColumn(NativeImage image, Box box, Column column, int[] heights, int idx,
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
            topTile = fluidTile(column.fluid(), fluidCache, tile);
            tintPos.set(originX + x, h, originZ + z);
            topTint = this.client.world.getBiome(tintPos).value().getWaterColor();
        } else {
            topTile = tileFor(column.state(), tileCache, tile);
            if (topTile[tile * tile] >= 0) {
                tintPos.set(originX + x, h, originZ + z);
                topTint = this.client.getBlockColors()
                        .getColor(column.state(), this.client.world, tintPos, topTile[tile * tile]);
            }
        }
        int[] belowTile = null;
        int belowTint = -1;
        if (column.below() != null && hasTransparency(topTile, tile)) {
            belowTile = tileFor(column.below(), tileCache, tile);
            if (belowTile[tile * tile] >= 0) {
                tintPos.set(originX + x, h, originZ + z);
                belowTint = this.client.getBlockColors()
                        .getColor(column.below(), this.client.world, tintPos, belowTile[tile * tile]);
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
     */
    private int[] tileFor(BlockState state, Map<BlockState, int[]> cache, int tile) {
        int[] entry = cache.get(state);
        if (entry != null) {
            return entry;
        }
        int[] result = new int[tile * tile + 1];
        Arrays.fill(result, 0, tile * tile, 0xFF3A3A3A);
        result[tile * tile] = -1;
        try {
            BakedModel model = this.client.getBlockRenderManager().getModel(state);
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
            fillTileFromSprite(sprite, result, tile);
        } catch (RuntimeException ignored) {
            // keep the flat fallback tile
        }
        cache.put(state, result);
        return result;
    }

    private static NativeImage waterStillImage;
    private static final Map<String, NativeImage> SPRITE_IMAGES = new HashMap<>();

    private int[] fluidTile(FluidState fluid, Map<FluidState, int[]> cache, int tile) {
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
                try (var stream = this.client.getResourceManager().getResource(id).orElseThrow().getInputStream()) {
                    waterStillImage = NativeImage.read(stream);
                }
            }
            sampleInto(waterStillImage, 0, 0, waterStillImage.getWidth(), waterStillImage.getHeight(), result, tile);
        } catch (Exception ignored) {
            // keep fallback tile
        }
        cache.put(fluid, result);
        return result;
    }

    private void fillTileFromSprite(Sprite sprite, int[] tile, int tileSize) {
        if (sprite == null) {
            return;
        }
        NativeImage image = spriteImage(sprite);
        if (image == null) {
            return;
        }
        // spriteImage loads the sprite's OWN texture file, so sampling
        // starts at its origin (0,0), not at the atlas offset.
        sampleInto(image, 0, 0, Math.max(1, image.getWidth()), Math.max(1, image.getHeight()),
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
    private NativeImage spriteImage(Sprite sprite) {
        Identifier sid = sprite.getContents().getId();
        String key = sid.getNamespace() + ":" + sid.getPath();
        NativeImage cached = SPRITE_IMAGES.get(key);
        if (cached != null) {
            return cached;
        }
        Identifier resource = Identifier.of(sid.getNamespace(), "textures/" + sid.getPath() + ".png");
        try (var stream = this.client.getResourceManager().getResource(resource).orElseThrow().getInputStream()) {
            NativeImage image = NativeImage.read(stream);
            SPRITE_IMAGES.put(key, image);
            return image;
        } catch (Exception e) {
            return null;
        }
    }

    private Box playArea() {
        if (this.client == null || this.client.world == null) {
            return new Box(-140.0, 0.0, -550.5, 230.0, 0.0, -520.5);
        }
        try {
            Box box = MapVariablesWorldComponent.KEY.get(this.client.world).getPlayArea();
            return box != null ? box : new Box(-140.0, 0.0, -550.5, 230.0, 0.0, -520.5);
        } catch (RuntimeException e) {
            return new Box(-140.0, 0.0, -550.5, 230.0, 0.0, -520.5);
        }
    }
}
