package enhanced.harpy.client.render;

import dev.doctor4t.wathe.cca.GameWorldComponent;
import enhanced.harpy.client.TrainMapClientState;
import enhanced.harpy.client.TrainMapTextures;
import enhanced.harpy.localizador.LocalizadorRole;
import enhanced.harpy.localizador.TrainMapItem;
import enhanced.harpy.network.TrainMapPositionsPayload;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.ItemRenderer;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;

/**
 * First-person held train tablet, replicating Harpy's HeldCallPhone
 * pattern: the ItemInHandRenderer mixin cancels the vanilla item render
 * while the tablet is raised, the arm is posed, and the tablet body is
 * drawn as a textured quad whose screen shows the live overhead map
 * (terrain scrolling underneath by UV offset, train layer static over
 * it, player dots and HUD as further layers toward the camera).
 */
public final class HeldTrainMap {
    private static final Identifier BODY = Identifier.of("harpy_train_enhanced", "textures/gui/tablet_body.png");
    private static final Identifier COMPASS = Identifier.of("harpy_train_enhanced", "textures/gui/compass.png");
    private static Identifier whiteTex;
    private static float animProgress;
    private static long lastAnimMs;
    private static int lastSelectedSlot = -1;
    private static boolean allowEquipAnim = false;
    private static final int FULL_BRIGHT = 0xF000F0;

    private static boolean prevPlus;
    private static boolean prevMinus;

    private HeldTrainMap() {
    }

    public interface ArmRenderer {
        void render(MatrixStack matrices, VertexConsumerProvider consumers, int light,
                    float equipProgress, float swingProgress, Arm arm);
    }

    public static boolean active(AbstractClientPlayerEntity player, Hand hand, ItemStack stack) {
        if (hand != Hand.MAIN_HAND || !stack.isOf(TrainMapItem.ITEM)) {
            return false;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.currentScreen != null) {
            return false;
        }
        if (InputUtil.isKeyPressed(client.getWindow().getHandle(), GLFW.GLFW_KEY_TAB)) {
            return false;
        }
        GameWorldComponent game = GameWorldComponent.KEY.get(player.getWorld());
        return game != null && game.isRole(player, LocalizadorRole.LOCALIZADOR);
    }

    public static boolean isConsulting() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || !active(client.player, Hand.MAIN_HAND, client.player.getMainHandStack())) {
            animProgress = 0.0f;
            return false;
        }
        return animProgress > 0.5f;
    }

    public static void render(MatrixStack matrices, VertexConsumerProvider consumers, int light,
                              float equipProgress, float swingProgress, float partialTick,
                              ArmRenderer arm) {
        long now = System.currentTimeMillis();
        if (lastAnimMs == 0) {
            lastAnimMs = now;
        }
        float dt = Math.min(0.1f, (now - lastAnimMs) / 1000.0f);
        lastAnimMs = now;
        var playerRef = MinecraftClient.getInstance().player;
        boolean consult = playerRef != null && playerRef.isUsingItem();
        float target = consult ? 1.0f : 0.0f;
        float step = dt * 2.2f;
        animProgress += Math.max(-step, Math.min(step, target - animProgress));
        float a = animProgress;
        float swingAmt = 1.0f - a;
        int slot = playerRef != null ? playerRef.getInventory().selectedSlot : -1;
        if (slot != lastSelectedSlot) {
            lastSelectedSlot = slot;
            allowEquipAnim = true;
        }
        if (equipProgress <= 0.01f) {
            allowEquipAnim = false;
        }
        float effEquip = (allowEquipAnim && !consult && a <= 0.01f) ? equipProgress : 0.0f;
        if (consult || a > 0.01f) {
            swingProgress = 0.0f;
        }

        matrices.push();
        float bob = -0.2f * (float) Math.sin((double) swingProgress * Math.PI);
        float bobZ = -0.4f * (float) Math.sin((double) Math.sqrt(swingProgress) * Math.PI);
        matrices.translate(0.0f, -bob / 2.0f * swingAmt, bobZ * swingAmt);
        float ty = -0.14f + 0.10f * a + effEquip * -1.2f;
        float tz = -0.72f + 0.08f * a;
        matrices.translate(0.0f, ty, tz);
        float g = (float) Math.sqrt(swingProgress);
        float h = (float) Math.sin((double) g * Math.PI);
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(h * -20.0f * swingAmt));
        matrices.push();
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(90.0f));
        arm.render(matrices, consumers, light, equipProgress, swingProgress, Arm.RIGHT);
        arm.render(matrices, consumers, light, equipProgress, swingProgress, Arm.LEFT);
        matrices.pop();
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180.0f));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(180.0f));
        matrices.scale(0.5f, 0.5f, 0.5f);
        matrices.translate(-0.5f, -0.5f, 0.0f);
        matrices.scale(0.0078125f, 0.0078125f, 0.0078125f);
        drawTablet(matrices, consumers, light, partialTick, 0.68f + 0.18f * a);
        matrices.pop();
    }

    private static void drawTablet(MatrixStack matrices, VertexConsumerProvider consumers, int light, float partialTick, float k) {
        float bodyW = 232.0f * k;
        float bodyH = 136.0f * k;
        float left = (128.0f - bodyW) / 2.0f;
        float top = 134.0f - bodyH;
        float screenInsetX = 16.0f * k;
        float screenInsetY = 14.0f * k;
        float screenW = 200.0f * k;
        float screenH = 108.0f * k;
        quad(consumers.getBuffer(RenderLayer.getEntityTranslucent(BODY)), matrices.peek(),
                left, top, bodyW, bodyH, 0.0f,
                12.0f / 256.0f, 60.0f / 256.0f, 244.0f / 256.0f, 196.0f / 256.0f, FULL_BRIGHT, -1);

        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null || client.player == null) {
            return;
        }
        pollZoomKeys(client);
        Box box = TrainMapTextures.playArea(client);
        int visibleW = TrainMapClientState.HELD_WIDTHS[TrainMapClientState.heldZoomIdx];
        int visibleH = Math.max(8, Math.round(visibleW * screenH / screenW));
        double px = MathHelper.lerp(partialTick, client.player.prevX, client.player.getX());
        double pz = MathHelper.lerp(partialTick, client.player.prevZ, client.player.getZ());
        double viewOriginX = px - visibleW / 2.0;
        int centerZ = (int) Math.round((box.minZ + box.maxZ) / 2.0);
        int originZ = centerZ - visibleH / 2;

        float sx = left + screenInsetX;
        float sy = top + screenInsetY;
        float sw = screenW;
        float sh = screenH;
        colorQuad(consumers, matrices.peek(), sx, sy, sw, sh, -0.01f, 0xFF000000);

        Identifier terrainId = TrainMapTextures.terrainTexture(client, box, viewOriginX, originZ, visibleW, visibleH, partialTick);
        if (terrainId != null) {
            int texW = (visibleW + 160) * TrainMapTextures.TERRAIN_TILE;
            float u0 = TrainMapTextures.terrainU0Px() / texW;
            float u1 = u0 + (float) visibleW / (visibleW + 160);
            quad(consumers.getBuffer(RenderLayer.getEntityTranslucent(terrainId)), matrices.peek(),
                    sx, sy, sw, sh, -0.02f, u0, 8.0f / (visibleH + 16), u1, (8.0f + visibleH) / (visibleH + 16), FULL_BRIGHT, -1);
        }

        Identifier trainId = TrainMapTextures.trainTexture(client, box);
        if (trainId != null) {
            Box trainBox = TrainMapTextures.trainBounds(client, box);
            int stripOriginX = (int) Math.floor(trainBox.minX);
            int stripOriginZ = (int) Math.floor(trainBox.minZ);
            int stripW = (int) Math.ceil(trainBox.maxX) - stripOriginX;
            int stripH = (int) Math.ceil(trainBox.maxZ) - stripOriginZ;
            float tx = sx + (float) ((stripOriginX - viewOriginX) / visibleW * sw);
            float ty = sy + (float) ((stripOriginZ - originZ) / (double) visibleH * sh);
            float tw = (float) stripW / visibleW * sw;
            float th = (float) stripH / visibleH * sh;
            float x0c = Math.max(tx, sx);
            float y0c = Math.max(ty, sy);
            float x1c = Math.min(tx + tw, sx + sw);
            float y1c = Math.min(ty + th, sy + sh);
            if (x1c > x0c && y1c > y0c) {
                float u0 = (x0c - tx) / tw;
                float v0 = (y0c - ty) / th;
                float u1 = u0 + (x1c - x0c) / tw;
                float v1 = v0 + (y1c - y0c) / th;
                quad(consumers.getBuffer(RenderLayer.getEntityTranslucent(trainId)), matrices.peek(),
                        x0c, y0c, x1c - x0c, y1c - y0c, -0.03f, u0, v0, u1, v1, FULL_BRIGHT, -1);
            }
        }

        drawDots(consumers, matrices.peek(), sx, sy, sw, sh, k, viewOriginX, originZ, visibleW, visibleH, partialTick, px, pz);
        drawHud(matrices, consumers, sx, sy, sw, sh, k);
    }

    private static void drawDots(VertexConsumerProvider consumers, MatrixStack.Entry entry,
                                 float sx, float sy, float sw, float sh, float k,
                                 double originX, double originZ, int visibleW, int visibleH,
                                 float partialTick, double selfPx, double selfPz) {
        MinecraftClient client = MinecraftClient.getInstance();
        float blockPx = sw / (float) visibleW;
        float dot = Math.max(1.3f * k, Math.min(2.0f * k, blockPx * 0.85f));
        float border = dot + 0.7f * k;
        for (TrainMapPositionsPayload.Dot dotData : TrainMapClientState.getInterpolated()) {
            double wx;
            double wz;
            if (dotData.self()) {
                wx = selfPx;
                wz = selfPz;
            } else {
                var other = client.world != null ? client.world.getPlayerByUuid(dotData.id()) : null;
                if (other != null) {
                    wx = MathHelper.lerp(partialTick, other.prevX, other.getX());
                    wz = MathHelper.lerp(partialTick, other.prevZ, other.getZ());
                } else {
                    wx = dotData.x();
                    wz = dotData.z();
                }
            }
            float dx = sx + (float) ((wx - originX) / visibleW * sw);
            float dy = sy + (float) ((wz - originZ) / (double) visibleH * sh);
            if (dx < sx || dx > sx + sw || dy < sy || dy > sy + sh) {
                continue;
            }
            colorQuad(consumers, entry, dx - border / 2.0f, dy - border / 2.0f, border, border,
                    -0.04f, 0xFF141414);
            colorQuad(consumers, entry, dx - dot / 2.0f, dy - dot / 2.0f, dot, dot,
                    -0.045f, dotData.self() ? 0xFF55FFFF : 0xFFFFFFFF);
        }
    }

    private static void drawHud(MatrixStack matrices, VertexConsumerProvider consumers,
                                float sx, float sy, float sw, float sh, float k) {
        MinecraftClient client = MinecraftClient.getInstance();
        float compassSize = 30.0f * k;
        float margin = 5.0f * k;
        float cx = sx + sw - compassSize - margin;
        float cy = sy + margin;
        float discCx = cx + compassSize / 2.0f;
        float discCy = cy + compassSize / 2.0f;
        float discR = compassSize / 2.0f + 2.0f * k;
        for (float dy = -discR; dy <= discR; dy += 0.5f) {
            float half = (float) Math.sqrt(Math.max(0.0f, discR * discR - dy * dy));
            colorQuad(consumers, matrices.peek(), discCx - half, discCy + dy, half * 2.0f, 0.55f, -0.05f, 0x99101216);
        }
        quad(consumers.getBuffer(RenderLayer.getEntityTranslucent(COMPASS)), matrices.peek(),
                cx, cy, compassSize, compassSize,
                -0.06f, 0.0f, 0.0f, 1.0f, 1.0f, FULL_BRIGHT, -1);

        TextRenderer font = client.textRenderer;
        String biome = "plains";
        if (client.world != null && client.player != null) {
            biome = client.world.getBiome(client.player.getBlockPos()).getKey()
                    .map(key -> key.getValue().getPath()).orElse("?");
        }
        String line1 = Text.translatable("screen.harpy_train_enhanced.train_map.info_map").getString().toUpperCase();
        String line2 = client.player != null
                ? Text.translatable("screen.harpy_train_enhanced.train_map.info_xyz",
                        client.player.getBlockX(), client.player.getBlockY(), client.player.getBlockZ())
                        .getString().toUpperCase()
                : "";
        String line3 = Text.translatable("screen.harpy_train_enhanced.train_map.info_biome", biome)
                .getString().toUpperCase();
        int infoW = Math.max(font.getWidth(line1), Math.max(font.getWidth(line2), font.getWidth(line3)));
        float ts = Math.max(0.38f, 0.50f * k);
        colorQuad(consumers, matrices.peek(), sx + 2.0f, sy + 2.0f, infoW * ts + 4.0f * k, 3 * 10.0f * ts + 4.0f * k, -0.05f, 0xCC0A0C10);
        matrices.push();
        matrices.translate(sx + 2.0f + 2.0f * k, sy + 2.0f + 2.0f * k, -0.07f);
        matrices.scale(ts, ts, ts);
        Matrix4f textMatrix = matrices.peek().getPositionMatrix();
        font.draw(Text.literal(line1), 0.0f, 0.0f, 0xFFFFFFFF, false,
                textMatrix, consumers, TextRenderer.TextLayerType.POLYGON_OFFSET, 0, FULL_BRIGHT);
        font.draw(Text.literal(line2), 0.0f, 10.0f, 0xFFBBBBBB, false,
                textMatrix, consumers, TextRenderer.TextLayerType.POLYGON_OFFSET, 0, FULL_BRIGHT);
        font.draw(Text.literal(line3), 0.0f, 20.0f, 0xFFBBBBBB, false,
                textMatrix, consumers, TextRenderer.TextLayerType.POLYGON_OFFSET, 0, FULL_BRIGHT);
        matrices.pop();
    }

    private static void pollZoomKeys(MinecraftClient client) {
        long handle = client.getWindow().getHandle();
        boolean plus = InputUtil.isKeyPressed(handle, GLFW.GLFW_KEY_EQUAL);
        boolean minus = InputUtil.isKeyPressed(handle, GLFW.GLFW_KEY_MINUS);
        if (plus && !prevPlus && TrainMapClientState.heldZoomIdx > 0) {
            TrainMapClientState.heldZoomIdx--;
        }
        if (minus && !prevMinus && TrainMapClientState.heldZoomIdx < TrainMapClientState.HELD_WIDTHS.length - 1) {
            TrainMapClientState.heldZoomIdx++;
        }
        prevPlus = plus;
        prevMinus = minus;
    }

    private static void quad(VertexConsumer buffer, MatrixStack.Entry entry, float x, float y, float w, float h,
                             float z, float u0, float v0, float u1, float v1, int light, int color) {
        Matrix4f matrix = entry.getPositionMatrix();
        buffer.vertex(matrix, x, y + h, z).color(color).texture(u0, v1).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0.0f, 0.0f, -1.0f);
        buffer.vertex(matrix, x + w, y + h, z).color(color).texture(u1, v1).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0.0f, 0.0f, -1.0f);
        buffer.vertex(matrix, x + w, y, z).color(color).texture(u1, v0).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0.0f, 0.0f, -1.0f);
        buffer.vertex(matrix, x, y, z).color(color).texture(u0, v0).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0.0f, 0.0f, -1.0f);
    }

    private static Identifier whiteTexture() {
        if (whiteTex == null) {
            NativeImage image = new NativeImage(1, 1, false);
            image.setColor(0, 0, 0xFFFFFFFF);
            NativeImageBackedTexture texture = new NativeImageBackedTexture(image);
            whiteTex = MinecraftClient.getInstance().getTextureManager()
                    .registerDynamicTexture("harpy_train_enhanced/white_pixel", texture);
        }
        return whiteTex;
    }

    private static void colorQuad(VertexConsumerProvider consumers, MatrixStack.Entry entry,
                                  float x, float y, float w, float h, float z, int color) {
        quad(consumers.getBuffer(RenderLayer.getEntityTranslucent(whiteTexture())), entry,
                x, y, w, h, z, 0.0f, 0.0f, 1.0f, 1.0f, FULL_BRIGHT, color);
    }
}
