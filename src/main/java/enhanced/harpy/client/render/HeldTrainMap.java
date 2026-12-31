package enhanced.harpy.client.render;

import dev.doctor4t.wathe.cca.GameWorldComponent;
import enhanced.harpy.client.TrainMapClientState;
import enhanced.harpy.client.TrainMapTextures;
import enhanced.harpy.localizador.LocalizadorRole;
import enhanced.harpy.localizador.TrainMapItem;
import enhanced.harpy.network.TrainMapPositionsPayload;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.ItemRenderer;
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
    private static final float K = 0.46f;
    private static final float BODY_W = 232.0f * K;
    private static final float BODY_H = 136.0f * K;
    private static final float SCREEN_INSET_X = 16.0f * K;
    private static final float SCREEN_INSET_Y = 14.0f * K;
    private static final float SCREEN_W = 200.0f * K;
    private static final float SCREEN_H = 108.0f * K;
    private static final int FULL_BRIGHT = 0xF000F0;

    private static boolean prevPlus;
    private static boolean prevMinus;

    private HeldTrainMap() {
    }

    public interface ArmRenderer {
        void render(MatrixStack matrices, VertexConsumerProvider consumers, int light,
                    float equipProgress, float swingProgress);
    }

    public static boolean active(AbstractClientPlayerEntity player, Hand hand, ItemStack stack) {
        if (!TrainMapClientState.tabletRaised) {
            return false;
        }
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

    public static void render(MatrixStack matrices, VertexConsumerProvider consumers, int light,
                              float equipProgress, float swingProgress, float partialTick,
                              ArmRenderer arm) {
        float side = -1.0f;
        matrices.push();
        matrices.translate(side * 0.125f, -0.125f, 0.0f);
        matrices.push();
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * 10.0f));
        arm.render(matrices, consumers, light, equipProgress, swingProgress);
        matrices.pop();
        matrices.push();
        matrices.translate(side * 0.42f, -0.02f + equipProgress * -1.2f, -0.72f);
        float g = (float) Math.sqrt(swingProgress);
        float h = (float) Math.sin((double) g * Math.PI);
        matrices.translate(side * -0.5f * h, 0.4f * (float) Math.sin((double) g * Math.PI * 2.0) - 0.3f * h,
                -0.3f * (float) Math.sin((double) swingProgress * Math.PI));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(h * -45.0f));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * h * -30.0f + 8.0f));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(180.0f));
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180.0f));
        matrices.scale(0.5f, 0.5f, 0.5f);
        matrices.translate(-0.5f, -0.5f, 0.0f);
        matrices.scale(0.0078125f, 0.0078125f, 0.0078125f);
        drawTablet(matrices, consumers, light, partialTick);
        matrices.pop();
        matrices.pop();
    }

    private static void drawTablet(MatrixStack matrices, VertexConsumerProvider consumers, int light, float partialTick) {
        float left = (256.0f - 232.0f * K) / 2.0f;
        float top = (256.0f - 136.0f * K) / 2.0f;
        Matrix4f matrix = matrices.peek().getPositionMatrix();
        quad(consumers.getBuffer(RenderLayer.getText(BODY)), matrix,
                left, top, BODY_W, BODY_H, 0.0f,
                12.0f / 256.0f, 60.0f / 256.0f, 244.0f / 256.0f, 196.0f / 256.0f, FULL_BRIGHT, -1);

        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null || client.player == null) {
            return;
        }
        pollZoomKeys(client);
        Box box = TrainMapTextures.playArea(client);
        int visibleW = TrainMapClientState.HELD_WIDTHS[TrainMapClientState.heldZoomIdx];
        int visibleH = Math.max(8, Math.round(visibleW * SCREEN_H / SCREEN_W));
        double px = MathHelper.lerp(partialTick, client.player.prevX, client.player.getX());
        double pz = MathHelper.lerp(partialTick, client.player.prevZ, client.player.getZ());
        double viewOriginX = px - visibleW / 2.0;
        int originX = (int) Math.floor(viewOriginX);
        int centerZ = (int) Math.round((box.minZ + box.maxZ) / 2.0);
        int originZ = centerZ - visibleH / 2;

        float sx = left + SCREEN_INSET_X;
        float sy = top + SCREEN_INSET_Y;
        float sw = SCREEN_W;
        float sh = SCREEN_H;
        colorQuad(consumers, matrix, sx, sy, sw, sh, -0.399f, 0xFF000000);

        Identifier terrainId = TrainMapTextures.terrainTexture(client, box, originX, originZ, visibleW, visibleH);
        if (terrainId != null) {
            int texW = (visibleW + 160) * TrainMapTextures.TERRAIN_TILE;
            float u0 = TrainMapTextures.terrainU0Px() / texW;
            float u1 = u0 + (float) visibleW / (visibleW + 160);
            quad(consumers.getBuffer(RenderLayer.getText(terrainId)), matrix,
                    sx, sy, sw, sh, -0.400f, u0, 0.0f, u1, 1.0f, FULL_BRIGHT, -1);
        }

        Identifier trainId = TrainMapTextures.trainTexture(client, box);
        if (trainId != null) {
            int stripOriginX = (int) Math.floor(box.minX);
            int stripOriginZ = (int) Math.floor(box.minZ);
            int stripW = (int) Math.ceil(box.maxX) - stripOriginX;
            int stripH = (int) Math.ceil(box.maxZ) - stripOriginZ;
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
                quad(consumers.getBuffer(RenderLayer.getText(trainId)), matrix,
                        x0c, y0c, x1c - x0c, y1c - y0c, -0.401f, u0, v0, u1, v1, FULL_BRIGHT, -1);
            }
        }

        drawDots(consumers, matrix, sx, sy, sw, sh, viewOriginX, originZ, visibleW, visibleH, partialTick, px, pz);
        drawHud(matrices, consumers, sx, sy, sw, sh);
    }

    private static void drawDots(VertexConsumerProvider consumers, Matrix4f matrix,
                                 float sx, float sy, float sw, float sh,
                                 double originX, double originZ, int visibleW, int visibleH,
                                 float partialTick, double selfPx, double selfPz) {
        MinecraftClient client = MinecraftClient.getInstance();
        float dot = 5.0f * K;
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
            colorQuad(consumers, matrix, dx - dot * 0.75f, dy - dot * 0.75f, dot * 1.5f, dot * 1.5f,
                    -0.4015f, 0xFF141414);
            colorQuad(consumers, matrix, dx - dot / 2.0f, dy - dot / 2.0f, dot, dot,
                    -0.402f, dotData.self() ? 0xFF55FFFF : 0xFFFFFFFF);
        }
    }

    private static void drawHud(MatrixStack matrices, VertexConsumerProvider consumers,
                                float sx, float sy, float sw, float sh) {
        MinecraftClient client = MinecraftClient.getInstance();
        Matrix4f matrix = matrices.peek().getPositionMatrix();
        float compassSize = 30.0f * K;
        quad(consumers.getBuffer(RenderLayer.getText(COMPASS)), matrix,
                sx + sw - compassSize - 3.0f, sy + 3.0f, compassSize, compassSize,
                -0.403f, 0.0f, 0.0f, 1.0f, 1.0f, FULL_BRIGHT, -1);

        TextRenderer font = client.textRenderer;
        String biome = "plains";
        if (client.world != null && client.player != null) {
            biome = client.world.getBiome(client.player.getBlockPos()).getKey()
                    .map(k -> k.getValue().getPath()).orElse("?");
        }
        String line1 = Text.translatable("screen.harpy_train_enhanced.train_map.info_map").getString().toUpperCase();
        String line2 = client.player != null
                ? Text.translatable("screen.harpy_train_enhanced.train_map.info_xyz",
                        client.player.getBlockX(), client.player.getBlockY(), client.player.getBlockZ())
                        .getString().toUpperCase()
                : "";
        String line3 = Text.translatable("screen.harpy_train_enhanced.train_map.info_biome", biome)
                .getString().toUpperCase();
        matrices.push();
        matrices.translate(sx + 3.0f, sy + 3.0f, -0.403f);
        matrices.scale(0.3f, 0.3f, 0.3f);
        Matrix4f textMatrix = matrices.peek().getPositionMatrix();
        font.draw(Text.literal(line1), 0.0f, 0.0f, 0xFFFFFF, true,
                textMatrix, consumers, TextRenderer.TextLayerType.NORMAL, 0, FULL_BRIGHT);
        font.draw(Text.literal(line2), 0.0f, 10.0f, 0xBBBBBB, true,
                textMatrix, consumers, TextRenderer.TextLayerType.NORMAL, 0, FULL_BRIGHT);
        font.draw(Text.literal(line3), 0.0f, 20.0f, 0xBBBBBB, true,
                textMatrix, consumers, TextRenderer.TextLayerType.NORMAL, 0, FULL_BRIGHT);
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

    private static void quad(VertexConsumer buffer, Matrix4f matrix, float x, float y, float w, float h,
                             float z, float u0, float v0, float u1, float v1, int light, int color) {
        buffer.vertex(matrix, x, y + h, z).color(color).texture(u0, v1).light(light);
        buffer.vertex(matrix, x + w, y + h, z).color(color).texture(u1, v1).light(light);
        buffer.vertex(matrix, x + w, y, z).color(color).texture(u1, v0).light(light);
        buffer.vertex(matrix, x, y, z).color(color).texture(u0, v0).light(light);
    }

    private static void colorQuad(VertexConsumerProvider consumers, Matrix4f matrix,
                                  float x, float y, float w, float h, float z, int color) {
        VertexConsumer buffer = consumers.getBuffer(RenderLayer.getTextBackground());
        buffer.vertex(matrix, x, y + h, z).color(color).texture(0.0f, 0.0f).light(FULL_BRIGHT);
        buffer.vertex(matrix, x + w, y + h, z).color(color).texture(0.0f, 0.0f).light(FULL_BRIGHT);
        buffer.vertex(matrix, x + w, y, z).color(color).texture(0.0f, 0.0f).light(FULL_BRIGHT);
        buffer.vertex(matrix, x, y, z).color(color).texture(0.0f, 0.0f).light(FULL_BRIGHT);
    }
}
