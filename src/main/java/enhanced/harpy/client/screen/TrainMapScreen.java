package enhanced.harpy.client.screen;

import java.util.Arrays;
import dev.doctor4t.wathe.cca.MapVariablesWorldComponent;
import enhanced.harpy.client.TrainMapClientState;
import enhanced.harpy.network.TrainMapPositionsPayload;
import java.util.List;
import java.util.Optional;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.block.BlockState;
import net.minecraft.block.MapColor;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.render.model.BakedModel;
import net.minecraft.client.render.model.BakedQuad;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.AbstractTexture;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.registry.RegistryKey;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.client.texture.Sprite;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.math.Box;
import net.minecraft.world.Heightmap;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.chunk.Chunk;

/**
 * The Localizador's train map: a client-rendered overhead minimap like the
 * train-route references — biome-tinted terrain, the train seen from above
 * with its interior exposed (roofs skipped), labeled cars, compass, grid
 * and an info box. Every alive player is a nameless dot; the viewer's own
 * dot is cyan. Zoom buttons (+) / (−) shrink/grow the visible bounds.
 */
public class TrainMapScreen extends Screen {
    private static final int TILE = 3;
    private static final int PANEL_W = 560;
    private static final int PANEL_H = 300;
    private static final int MARGIN_X = 24;
    private static final int MARGIN_Z = 84;
    private static final int[] ZOOMS = {1, 2, 3};
    private static final String[] CAR_LABELS = {
            "screen.harpy_train_enhanced.train_map.car.locomotive",
            "screen.harpy_train_enhanced.train_map.car.crew",
            "screen.harpy_train_enhanced.train_map.car.passengers",
            "screen.harpy_train_enhanced.train_map.car.dining",
            "screen.harpy_train_enhanced.train_map.car.sleeping",
            "screen.harpy_train_enhanced.train_map.car.cargo",
            "screen.harpy_train_enhanced.train_map.car.observation"
    };
    private static final String CAR_GENERIC_KEY = "screen.harpy_train_enhanced.train_map.car.generic";

    private static String cachedKey;
    private static NativeImageBackedTexture cachedTexture;
    private static Identifier cachedTextureId;

    private int zoomIdx;
    private int zoomInX, zoomInY, zoomOutX, zoomOutY;

    public TrainMapScreen() {
        super(Text.translatable("screen.harpy_train_enhanced.train_map.title"));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.renderBackground(context, mouseX, mouseY, delta);
        int panelW = Math.min(PANEL_W, this.width - 32);
        int panelH = Math.min(PANEL_H, this.height - 90);
        int x0 = (this.width - panelW) / 2;
        int y0 = (this.height - panelH) / 2;

        context.drawCenteredTextWithShadow(this.textRenderer, this.title.getString(), this.width / 2, y0 - 24, 0xFFFFFF);

        Box box = this.playArea();
        double centerX = (box.minX + box.maxX) / 2.0;
        double centerZ = (box.minZ + box.maxZ) / 2.0;
        double spanX = (box.maxX - box.minX) + MARGIN_X * 2;
        double spanZ = (box.maxZ - box.minZ) + MARGIN_Z * 2;
        int zoom = ZOOMS[this.zoomIdx];
        int originX = (int) Math.floor(centerX - spanX / zoom / 2.0);
        int originZ = (int) Math.floor(centerZ - spanZ / zoom / 2.0);
        int mapW = (int) Math.ceil(spanX / zoom);
        int mapH = (int) Math.ceil(spanZ / zoom);

        Identifier textureId = this.overheadTexture(box, originX, originZ, mapW, mapH);
        if (textureId != null) {
            var matrices = context.getMatrices();
            matrices.push();
            matrices.translate(x0, y0, 0);
            matrices.scale(panelW / (float) (mapW * TILE), panelH / (float) (mapH * TILE), 1.0F);
            context.drawTexture(textureId, 0, 0, 0.0F, 0.0F, mapW * TILE, mapH * TILE, mapW * TILE, mapH * TILE);
            matrices.pop();
        } else {
            context.fill(x0, y0, x0 + panelW, y0 + panelH, 0xFF33502F);
        }

        drawGrid(context, x0, y0, panelW, panelH, originX, originZ, mapW, mapH);
        drawDots(context, x0, y0, panelW, panelH, originX, originZ, mapW, mapH);
        drawInfoBox(context, x0, y0);
        drawCompassAndZoom(context, x0, y0, panelW);

        context.drawCenteredTextWithShadow(this.textRenderer,
                Text.translatable("screen.harpy_train_enhanced.train_map.hint").getString(),
                this.width / 2, y0 + panelH + 12, 0xAAAAAA);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            if (mouseX >= this.zoomInX && mouseX < this.zoomInX + 18
                    && mouseY >= this.zoomInY && mouseY < this.zoomInY + 18
                    && this.zoomIdx < ZOOMS.length - 1) {
                this.zoomIdx++;
                return true;
            }
            if (mouseX >= this.zoomOutX && mouseX < this.zoomOutX + 18
                    && mouseY >= this.zoomOutY && mouseY < this.zoomOutY + 18
                    && this.zoomIdx > 0) {
                this.zoomIdx--;
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void drawDots(DrawContext context, int x0, int y0, int panelW, int panelH,
                          double originX, double originZ, double spanX, double spanZ) {
        for (TrainMapPositionsPayload.Dot dot : TrainMapClientState.get()) {
            int px = x0 + (int) ((dot.x() - originX) / Math.max(1.0, spanX) * panelW);
            int py = y0 + (int) ((dot.z() - originZ) / Math.max(1.0, spanZ) * panelH);
            if (px < x0 || px > x0 + panelW - 5 || py < y0 || py > y0 + panelH - 5) {
                continue;
            }
            context.fill(px - 1, py - 1, px + 5, py + 5, 0xFF141414);
            context.fill(px, py, px + 4, py + 4, dot.self() ? 0xFF55FFFF : 0xFFFFFFFF);
        }
    }

    private void drawGrid(DrawContext context, int x0, int y0, int panelW, int panelH,
                          int originX, int originZ, int mapW, int mapH) {
        int grid = 0x1AFFFFFF;
        int startX = ((originX / 32) + 1) * 32;
        for (int gx = startX; gx < originX + mapW; gx += 32) {
            int px = x0 + (gx - originX) * panelW / mapW;
            context.fill(px, y0, px + 1, y0 + panelH, grid);
        }
        int startZ = ((originZ / 32) + 1) * 32;
        for (int gz = startZ; gz < originZ + mapH; gz += 32) {
            int py = y0 + (gz - originZ) * panelH / mapH;
            context.fill(x0, py, x0 + panelW, py + 1, grid);
        }
    }

    private void drawCarLabels(DrawContext context, int x0, int y0, int panelW, int panelH,
                               Box box, int originX, int originZ, int mapW, int mapH) {
        List<Integer> boundaries = TrainMapClientState.getCarBoundaries();
        if (boundaries.isEmpty()) {
            return;
        }
        int stripTop = y0 + (int) ((box.minZ - originZ) / (double) mapH * panelH);
        int stripBot = y0 + (int) ((box.maxZ - originZ) / (double) mapH * panelH);
        for (int boundary : boundaries) {
            int px = x0 + (int) ((boundary - originX) / (double) mapW * panelW);
            if (px >= x0 && px <= x0 + panelW) {
                context.fill(px, stripTop, px + 1, stripBot, 0xCCCCCCCC);
            }
        }
        int cars = boundaries.size() + 1;
        for (int c = 0; c < cars; c++) {
            double segStart = c == 0 ? box.minX : boundaries.get(c - 1);
            double segEnd = c == boundaries.size() ? box.maxX : boundaries.get(c);
            int cx = x0 + (int) (((segStart + segEnd) / 2.0 - originX) / mapW * panelW);
            if (cx < x0 || cx > x0 + panelW) {
                continue;
            }
            Text label = c < CAR_LABELS.length
                    ? Text.translatable(CAR_LABELS[c])
                    : Text.translatable(CAR_GENERIC_KEY, c - CAR_LABELS.length + 1);
            int textW = this.textRenderer.getWidth(label);
            int labelY = c % 2 == 0 ? stripTop - 15 : stripBot + 4;
            context.fill(cx - textW / 2 - 4, labelY - 3, cx + textW / 2 + 4, labelY + 11, 0xCC101010);
            context.drawCenteredTextWithShadow(this.textRenderer, label.getString(), cx, labelY, 0xF2F2F2);
            int lineY0 = c % 2 == 0 ? labelY + 11 : stripBot;
            int lineY1 = c % 2 == 0 ? stripTop : labelY - 3;
            context.fill(cx, Math.min(lineY0, lineY1), cx + 1, Math.max(lineY0, lineY1), 0xFFCCCCCC);
        }
    }

    private void drawInfoBox(DrawContext context, int x0, int y0) {
        if (this.client == null || this.client.player == null || this.client.world == null) {
            return;
        }
        BlockPos pos = this.client.player.getBlockPos();
        Optional<RegistryKey<Biome>> biomeKey = this.client.world.getBiome(pos).getKey();
        String biome = biomeKey.map(k -> k.getValue().getPath()).orElse("?");
        String mapName = Text.translatable("screen.harpy_train_enhanced.train_map.info_map").getString();
        String biomeLabel = Text.translatable("screen.harpy_train_enhanced.train_map.info_biome", biome).getString();
        int w = Math.max(this.textRenderer.getWidth(mapName),
                Math.max(this.textRenderer.getWidth(biomeLabel), 110)) + 12;
        context.fill(x0 + 8, y0 + 8, x0 + 8 + w, y0 + 44, 0xCC101216);
        context.drawTextWithShadow(this.textRenderer, mapName.toUpperCase(), x0 + 14, y0 + 13, 0xFFFFFF);
        context.drawTextWithShadow(this.textRenderer,
                Text.translatable("screen.harpy_train_enhanced.train_map.info_xyz",
                        pos.getX(), pos.getY(), pos.getZ()).getString().toUpperCase(), x0 + 14, y0 + 24, 0xBBBBBB);
        context.drawTextWithShadow(this.textRenderer, biomeLabel.toUpperCase(), x0 + 14, y0 + 35, 0xBBBBBB);
    }

    private void drawCompassAndZoom(DrawContext context, int x0, int y0, int panelW) {
        int cx = x0 + panelW - 22;
        int cy = y0 + 22;
        context.fill(cx - 13, cy - 13, cx + 14, cy + 14, 0x99101216);
        context.fill(cx - 1, cy - 9, cx + 2, cy + 9, 0xFFCCCCCC);
        context.fill(cx - 9, cy - 1, cx + 10, cy + 2, 0xFF888888);
        context.fill(cx - 3, cy - 12, cx + 4, cy - 8, 0xFFFF5555);
        context.drawCenteredTextWithShadow(this.textRenderer, "N", cx, cy - 24, 0xFF5555);

        this.zoomInX = x0 + panelW - 40;
        this.zoomInY = cy + 18;
        this.zoomOutX = x0 + panelW - 20;
        this.zoomOutY = cy + 18;
        drawZoomButton(context, this.zoomInX, this.zoomInY, "+", this.zoomIdx < ZOOMS.length - 1);
        drawZoomButton(context, this.zoomOutX, this.zoomOutY, "−", this.zoomIdx > 0);
    }

    private void drawZoomButton(DrawContext context, int x, int y, String glyph, boolean enabled) {
        context.fill(x, y, x + 18, y + 18, enabled ? 0xCC20242E : 0x66101216);
        context.drawCenteredTextWithShadow(this.textRenderer, glyph, x + 9, y + 5, enabled ? 0xFFFFFF : 0x777777);
    }

    /**
     * Renders the overhead minimap texture live from the world: one
     * textured tile (3x3 px sampled from the block model's real top-face
     * sprite) per block column, biome-tinted where the quad asks for it
     * and mildly height-shaded. Inside the train the sample comes from
     * the car interior (roof layers skipped), like an aerial dollhouse
     * view. Cached per bounds; regenerated when the view changes.
     */
    private Identifier overheadTexture(Box box, int originX, int originZ, int mapW, int mapH) {
        String key = originX + ":" + originZ + ":" + mapW + "x" + mapH + ":"
                + this.client.world.getRegistryKey().getValue();
        if (key.equals(cachedKey) && cachedTextureId != null) {
            return cachedTextureId;
        }
        try {
            int[] heights = new int[mapW * mapH];
            BlockState[] chosen = new BlockState[mapW * mapH];
            int minY = Integer.MAX_VALUE;
            int maxY = Integer.MIN_VALUE;
            BlockPos.Mutable mutable = new BlockPos.Mutable();
            for (int z = 0; z < mapH; z++) {
                int worldZ = originZ + z;
                for (int x = 0; x < mapW; x++) {
                    int worldX = originX + x;
                    int idx = z * mapW + x;
                    Chunk chunk = this.client.world.getChunk(worldX >> 4, worldZ >> 4);
                    int topY = chunk.getHeightmap(Heightmap.Type.WORLD_SURFACE).get(worldX & 15, worldZ & 15);
                    boolean insideTrain = worldX >= box.minX && worldX < box.maxX
                            && worldZ >= box.minZ && worldZ < box.maxZ;
                    int chosenY = Math.max(this.client.world.getBottomY(), topY - 1);
                    if (insideTrain && topY > this.client.world.getBottomY() + 4) {
                        for (int y = topY - 4; y > this.client.world.getBottomY(); y--) {
                            mutable.set(worldX, y, worldZ);
                            if (this.client.world.getBlockState(mutable).isAir()) {
                                continue;
                            }
                            mutable.set(worldX, y + 1, worldZ);
                            if (this.client.world.getBlockState(mutable).isAir()) {
                                chosenY = y;
                                break;
                            }
                        }
                    }
                    heights[idx] = chosenY;
                    if (chosenY > this.client.world.getBottomY()) {
                        minY = Math.min(minY, chosenY);
                        maxY = Math.max(maxY, chosenY);
                    }
                    mutable.set(worldX, chosenY, worldZ);
                    chosen[idx] = this.client.world.getBlockState(mutable);
                }
            }

            int bigW = mapW * TILE;
            int bigH = mapH * TILE;
            NativeImage image = new NativeImage(bigW, bigH, false);
            Map<BlockState, int[]> tileCache = new HashMap<>();
            double range = Math.max(1.0, (double) maxY - minY);
            BlockPos.Mutable tintPos = new BlockPos.Mutable();
            for (int z = 0; z < mapH; z++) {
                for (int x = 0; x < mapW; x++) {
                    int idx = z * mapW + x;
                    BlockState state = chosen[idx];
                    int shade = heights[idx] <= this.client.world.getBottomY()
                            ? 140 : (int) (215 + 40 * ((heights[idx] - minY) / range));
                    int[] tile = tileFor(state, tileCache);
                    int tint = -1;
                    if (tile[9] >= 0) {
                        tintPos.set(originX + x, heights[idx], originZ + z);
                        tint = this.client.getBlockColors().getColor(state, this.client.world, tintPos, tile[9]);
                    }
                    for (int ty = 0; ty < TILE; ty++) {
                        for (int tx = 0; tx < TILE; tx++) {
                            int rgb = tile[ty * TILE + tx];
                            int r = ((rgb >> 16) & 0xFF) * shade / 255;
                            int g = ((rgb >> 8) & 0xFF) * shade / 255;
                            int b = (rgb & 0xFF) * shade / 255;
                            if (tint != -1) {
                                r = r * ((tint >> 16) & 0xFF) / 255;
                                g = g * ((tint >> 8) & 0xFF) / 255;
                                b = b * (tint & 0xFF) / 255;
                            }
                            image.setColor(x * TILE + tx, z * TILE + ty,
                                    0xFF000000 | (b << 16) | (g << 8) | r);
                        }
                    }
                }
            }
            if (cachedTexture != null) {
                cachedTexture.close();
            }
            cachedTexture = new NativeImageBackedTexture(image);
            cachedTextureId = this.client.getTextureManager()
                    .registerDynamicTexture("harpy_train_enhanced/train_map_overhead", cachedTexture);
            cachedKey = key;
            return cachedTextureId;
        } catch (RuntimeException e) {
            return null;
        }
    }

    /**
     * 3x3 mini-tile sampled from a block state's real top-face sprite
     * (untinted), plus its tint index at slot 9. Cached per block state;
     * falls back to the flat map color when no usable top quad exists.
     */
    private int[] tileFor(BlockState state, Map<BlockState, int[]> cache) {
        int[] tile = cache.get(state);
        if (tile != null) {
            return tile;
        }
        tile = new int[TILE * TILE + 1];
        tile[TILE * TILE] = -1;
        int fallback = -1;
        try {
            MapColor mapColor = state.getMapColor(this.client.world, BlockPos.ORIGIN);
            fallback = mapColor != null ? (mapColor.color & 0xFFFFFF) : 0x33502F;
        } catch (RuntimeException ignored) {
            fallback = 0x33502F;
        }
        Arrays.fill(tile, 0, TILE * TILE, fallback);
        try {
            BakedModel model = this.client.getBlockRenderManager().getModel(state);
            List<BakedQuad> quads = model.getQuads(state, Direction.UP, Random.create());
            if (!quads.isEmpty()) {
                BakedQuad quad = quads.get(0);
                tile[TILE * TILE] = quad.hasColor() ? quad.getColorIndex() : -1;
                Sprite sprite = quad.getSprite();
                AbstractTexture atlasTexture = this.client.getTextureManager().getTexture(sprite.getAtlasId());
                if (atlasTexture instanceof NativeImageBackedTexture backed && backed.getImage() != null) {
                    NativeImage atlas = backed.getImage();
                    int sx = sprite.getX();
                    int sy = sprite.getY();
                    int sw = Math.max(1, sprite.getContents().getWidth());
                    int sh = Math.max(1, sprite.getContents().getHeight());
                    for (int ty = 0; ty < TILE; ty++) {
                        for (int tx = 0; tx < TILE; tx++) {
                            int px = atlas.getColor(sx + (2 * tx + 1) * sw / (2 * TILE),
                                    sy + (2 * ty + 1) * sh / (2 * TILE));
                            if ((px >>> 24) >= 16) {
                                tile[ty * TILE + tx] = px & 0xFFFFFF;
                            }
                        }
                    }
                }
            }
        } catch (RuntimeException ignored) {
            // keep flat fallback tile
        }
        cache.put(state, tile);
        return tile;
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
