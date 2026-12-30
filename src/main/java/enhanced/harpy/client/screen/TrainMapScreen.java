package enhanced.harpy.client.screen;

import dev.doctor4t.wathe.cca.MapVariablesWorldComponent;
import enhanced.harpy.client.TrainMapClientState;
import enhanced.harpy.network.TrainMapPositionsPayload;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockRenderType;
import net.minecraft.client.render.model.BakedModel;
import net.minecraft.client.render.model.BakedQuad;
import net.minecraft.client.texture.AbstractTexture;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.texture.Sprite;
import net.minecraft.fluid.FluidState;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.registry.RegistryKey;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.Heightmap;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.chunk.Chunk;
import org.lwjgl.glfw.GLFW;

/**
 * The Localizador's overhead minimap: a live top-down rendering built from
 * the world itself. Each visible block is drawn with its real top-face
 * texture sampled from the block atlas (8px per block stored, shown at
 * integer zoom scales), biome-tinted where the model asks for it, and
 * hill-shaded from height differences between neighbor columns. Inside
 * the train the roof layers are skipped so cars read like an aerial
 * dollhouse view. Player dots (never names) come from the server feed.
 */
public class TrainMapScreen extends Screen {
    private static final int TILE = 8;
    private static final int[] ZOOMS = {16, 8, 4};
    private static final int FALLBACK = 0x3A3A3A;

    private static String cachedKey;
    private static NativeImageBackedTexture cachedTexture;
    private static Identifier cachedTextureId;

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
        int centerZ = this.client.player != null ? this.client.player.getBlockZ() : (int) box.getCenter().z;
        int snapStep = Math.max(1, 64 / pxPerBlock);
        int originX = snap(centerX - visibleW / 2, snapStep);
        int originZ = snap(centerZ - visibleH / 2, snapStep);

        Identifier textureId = this.overheadTexture(box, originX, originZ, visibleW, visibleH);
        if (textureId != null) {
            var matrices = context.getMatrices();
            matrices.push();
            matrices.translate(x0, y0, 0);
            matrices.scale(panelW / (float) (visibleW * TILE), panelH / (float) (visibleH * TILE), 1.0F);
            context.drawTexture(textureId, 0, 0, 0.0F, 0.0F, visibleW * TILE, visibleH * TILE, visibleW * TILE, visibleH * TILE);
            matrices.pop();
        } else {
            context.fill(x0, y0, x0 + panelW, y0 + panelH, 0xFF22301E);
        }

        drawChunkGrid(context, x0, y0, panelW, panelH, originX, originZ, visibleW, visibleH);
        drawDots(context, x0, y0, panelW, panelH, originX, originZ, visibleW, visibleH);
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
            this.tabHeld = true;
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_E && this.client != null) {
            this.client.setScreen(null);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_TAB) {
            this.tabHeld = false;
            return true;
        }
        return super.keyReleased(keyCode, scanCode, modifiers);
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

    /**
     * Builds (or reuses) the overhead texture for the current view bounds:
     * per column, real top-face sprite pixels (8x8 downsampled from the
     * 16x16 atlas sprite), biome tint per quad, fluids from their still
     * texture, and NW hillshading from neighbor height differences.
     * Inside the train, roof layers are skipped to the first interior
     * surface with air above it.
     */
    private static boolean skipBlock(BlockState state) {
        return state.isAir() || state.getRenderType() == BlockRenderType.INVISIBLE;
    }

    private Identifier overheadTexture(Box box, int originX, int originZ, int mapW, int mapH) {
        String key = originX + ":" + originZ + ":" + mapW + "x" + mapH + ":"
                + this.client.world.getRegistryKey().getValue();
        if (key.equals(cachedKey) && cachedTextureId != null) {
            return cachedTextureId;
        }
        try {
            int[] heights = new int[mapW * mapH];
            BlockState[] chosen = new BlockState[mapW * mapH];
            FluidState[] fluids = new FluidState[mapW * mapH];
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
                    {
                        int guardDown = 0;
                        while (guardDown++ < 8) {
                            mutable.set(worldX, chosenY, worldZ);
                            if (!skipBlock(this.client.world.getBlockState(mutable))) {
                                break;
                            }
                            if (chosenY <= this.client.world.getBottomY() + 1) {
                                break;
                            }
                            chosenY--;
                        }
                    }
                    heights[idx] = chosenY;
                    mutable.set(worldX, chosenY, worldZ);
                    BlockState state = this.client.world.getBlockState(mutable);
                    chosen[idx] = state;
                    FluidState fluid = state.getFluidState();
                    fluids[idx] = fluid.isEmpty() ? null : fluid;
                }
            }

            NativeImage image = new NativeImage(mapW * TILE, mapH * TILE, false);
            Map<BlockState, int[]> tileCache = new HashMap<>();
            Map<FluidState, int[]> fluidCache = new HashMap<>();
            BlockPos.Mutable tintPos = new BlockPos.Mutable();
            for (int z = 0; z < mapH; z++) {
                for (int x = 0; x < mapW; x++) {
                    int idx = z * mapW + x;
                    int west = heights[idx] - (x > 0 ? heights[idx - 1] : heights[idx]);
                    int north = heights[idx] - (z > 0 ? heights[idx - mapW] : heights[idx]);
                    double shade = Math.max(0.55, Math.min(1.25, 0.86 + west * 0.09 + north * 0.05));
                    int[] tile;
                    int tint = -1;
                    if (fluids[idx] != null) {
                        tintPos.set(originX + x, heights[idx], originZ + z);
                        tile = fluidTile(fluids[idx], fluidCache);
                        tint = this.client.world.getBiome(tintPos).value().getWaterColor();
                    } else {
                        tile = tileFor(chosen[idx], tileCache);
                        if (tile[TILE * TILE] >= 0) {
                            tintPos.set(originX + x, heights[idx], originZ + z);
                            tint = this.client.getBlockColors().getColor(chosen[idx], this.client.world, tintPos, tile[TILE * TILE]);
                        }
                    }
                    for (int ty = 0; ty < TILE; ty++) {
                        for (int tx = 0; tx < TILE; tx++) {
                            int rgb = tile[ty * TILE + tx];
                            int r = (int) (((rgb >> 16) & 0xFF) * shade);
                            int g = (int) (((rgb >> 8) & 0xFF) * shade);
                            int b = (int) ((rgb & 0xFF) * shade);
                            if (tint != -1) {
                                r = r * ((tint >> 16) & 0xFF) / 255;
                                g = g * ((tint >> 8) & 0xFF) / 255;
                                b = b * (tint & 0xFF) / 255;
                            }
                            image.setColor(x * TILE + tx, z * TILE + ty,
                                    0xFF000000 | (Math.min(255, b) << 16) | (Math.min(255, g) << 8) | Math.min(255, r));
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
     * 8x8 tile sampled from a block state's real top texture: first the
     * UP quad (from the full quad list, so slabs/stairs/carpets/rails are
     * found too), else the particle icon (beds/chests/shulkers/signs).
     * Slot TILE*TILE holds the quad tint index (-1 = untinted).
     */
    private int[] tileFor(BlockState state, Map<BlockState, int[]> cache) {
        int[] tile = cache.get(state);
        if (tile != null) {
            return tile;
        }
        tile = new int[TILE * TILE + 1];
        java.util.Arrays.fill(tile, 0, TILE * TILE, FALLBACK);
        tile[TILE * TILE] = -1;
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
                tile[TILE * TILE] = quad.getColorIndex();
            }
            fillTileFromSprite(sprite, tile);
        } catch (RuntimeException ignored) {
            // keep the flat fallback tile
        }
        cache.put(state, tile);
        return tile;
    }

    private static NativeImage waterStillImage;

    private int[] fluidTile(FluidState fluid, Map<FluidState, int[]> cache) {
        int[] tile = cache.get(fluid);
        if (tile != null) {
            return tile;
        }
        tile = new int[TILE * TILE + 1];
        java.util.Arrays.fill(tile, 0, TILE * TILE, FALLBACK);
        tile[TILE * TILE] = -1;
        try {
            if (waterStillImage == null) {
                Identifier id = Identifier.of("minecraft", "textures/block/water_still.png");
                try (var stream = this.client.getResourceManager().getResource(id).orElseThrow().getInputStream()) {
                    waterStillImage = NativeImage.read(stream);
                }
            }
            int sw = Math.max(1, waterStillImage.getWidth());
            int sh = Math.max(1, waterStillImage.getHeight());
            for (int ty = 0; ty < TILE; ty++) {
                for (int tx = 0; tx < TILE; tx++) {
                    int px = waterStillImage.getColor((2 * tx + 1) * sw / (2 * TILE), (2 * ty + 1) * sh / (2 * TILE));
                    if ((px >>> 24) >= 16) {
                        tile[ty * TILE + tx] = ((px & 0xFF) << 16) | (px & 0xFF00) | ((px >>> 16) & 0xFF);
                    }
                }
            }
        } catch (Exception ignored) {
            // keep fallback tile
        }
        cache.put(fluid, tile);
        return tile;
    }

    private static final Map<String, NativeImage> SPRITE_IMAGES = new HashMap<>();

    private void fillTileFromSprite(Sprite sprite, int[] tile) {
        if (sprite == null) {
            return;
        }
        NativeImage image = spriteImage(sprite);
        if (image == null) {
            return;
        }
        int sw = Math.max(1, image.getWidth());
        int sh = Math.max(1, image.getHeight());
        for (int ty = 0; ty < TILE; ty++) {
            for (int tx = 0; tx < TILE; tx++) {
                int px = image.getColor((2 * tx + 1) * sw / (2 * TILE), (2 * ty + 1) * sh / (2 * TILE));
                if ((px >>> 24) >= 16) {
                    tile[ty * TILE + tx] = ((px & 0xFF) << 16) | (px & 0xFF00) | ((px >>> 16) & 0xFF);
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
