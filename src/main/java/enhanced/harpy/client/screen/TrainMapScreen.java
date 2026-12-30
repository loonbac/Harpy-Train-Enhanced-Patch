package enhanced.harpy.client.screen;

import dev.doctor4t.wathe.cca.MapVariablesWorldComponent;
import enhanced.harpy.client.TrainMapClientState;
import enhanced.harpy.network.TrainMapPositionsPayload;
import enhanced.harpy.network.TrainMapTexturePayload;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Box;

/**
 * The Localizador's train map. Primary view is the server-generated
 * overhead texture (block colors seen from above, like a minimap) with
 * every alive player as a nameless dot; before that texture arrives (or if
 * it never does), a schematic overhead train is drawn from the synced play
 * area instead. The viewer's own dot is cyan.
 */
public class TrainMapScreen extends Screen {
    private static final int PANEL_W = 560;
    private static final int PANEL_H = 300;
    private static final String[] CAR_LABELS = {
            "screen.harpy_train_enhanced.train_map.car.locomotive",
            "screen.harpy_train_enhanced.train_map.car.crew",
            "screen.harpy_train_enhanced.train_map.car.passengers",
            "screen.harpy_train_enhanced.train_map.car.dining",
            "screen.harpy_train_enhanced.train_map.car.sleeping",
            "screen.harpy_train_enhanced.train_map.car.cargo",
            "screen.harpy_train_enhanced.train_map.car.observation"
    };

    private static TrainMapTexturePayload cachedPayload;
    private static NativeImageBackedTexture cachedTexture;
    private static Identifier cachedTextureId;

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

        TrainMapTexturePayload texture = TrainMapClientState.texture();
        Identifier textureId = texture != null ? textureId(texture) : null;
        if (textureId != null) {
            var matrices = context.getMatrices();
            matrices.push();
            matrices.translate(x0, y0, 0);
            matrices.scale(panelW / (float) texture.width(), panelH / (float) texture.height(), 1.0F);
            context.drawTexture(textureId, 0, 0, 0.0F, 0.0F, texture.width(), texture.height(), texture.width(), texture.height());
            matrices.pop();
            drawDots(context, x0, y0, panelW, panelH,
                    texture.originX(), texture.originZ(), texture.width(), texture.height());
        } else {
            Box box = this.playArea();
            drawOverheadSchematic(context, x0, y0, panelW, panelH, box);
            if (box != null) {
                drawDots(context, x0, y0, panelW, panelH,
                        box.minX, box.minZ, box.maxX - box.minX, box.maxZ - box.minZ);
            }
        }

        context.drawCenteredTextWithShadow(this.textRenderer,
                Text.translatable("screen.harpy_train_enhanced.train_map.hint").getString(),
                this.width / 2, y0 + panelH + 12, 0xAAAAAA);
    }

    private void drawDots(DrawContext context, int x0, int y0, int panelW, int panelH,
                          double originX, double originZ, double spanX, double spanZ) {
        for (TrainMapPositionsPayload.Dot dot : TrainMapClientState.get()) {
            int px = x0 + (int) ((dot.x() - originX) / Math.max(1.0, spanX) * panelW);
            int py = y0 + (int) ((dot.z() - originZ) / Math.max(1.0, spanZ) * panelH);
            px = Math.max(x0, Math.min(x0 + panelW - 5, px));
            py = Math.max(y0, Math.min(y0 + panelH - 5, py));
            context.fill(px - 1, py - 1, px + 5, py + 5, 0xFF141414);
            context.fill(px, py, px + 4, py + 4, dot.self() ? 0xFF55FFFF : 0xFFFFFFFF);
        }
    }

    private Identifier textureId(TrainMapTexturePayload payload) {
        if (payload == cachedPayload && cachedTextureId != null) {
            return cachedTextureId;
        }
        try {
            NativeImage image = new NativeImage(payload.width(), payload.height(), false);
            byte[] rgb = payload.rgb();
            for (int y = 0; y < payload.height(); y++) {
                for (int x = 0; x < payload.width(); x++) {
                    int idx = (y * payload.width() + x) * 3;
                    int color = 0xFF000000
                            | ((rgb[idx + 2] & 0xFF) << 16)
                            | ((rgb[idx + 1] & 0xFF) << 8)
                            | (rgb[idx] & 0xFF);
                    image.setColor(x, y, color);
                }
            }
            if (cachedTexture != null) {
                cachedTexture.close();
            }
            cachedTexture = new NativeImageBackedTexture(image);
            cachedTextureId = this.client.getTextureManager()
                    .registerDynamicTexture("harpy_train_enhanced/train_map_overhead", cachedTexture);
            cachedPayload = payload;
            return cachedTextureId;
        } catch (RuntimeException e) {
            return null;
        }
    }

    private void drawOverheadSchematic(DrawContext context, int x0, int y0, int w, int h, Box box) {
        context.fill(x0, y0, x0 + w, y0 + h, 0xFF33502F);
        context.fill(x0, y0 + h / 2, x0 + w, y0 + h, 0xFF2C452A);
        int gridColor = 0x22FFFFFF;
        if (box != null) {
            for (int gx = 0; gx <= 12; gx++) {
                int px = x0 + gx * w / 12;
                context.fill(px, y0, px + 1, y0 + h, gridColor);
            }
            for (int gz = 0; gz <= 4; gz++) {
                int py = y0 + gz * h / 4;
                context.fill(x0, py, x0 + w, py + 1, gridColor);
            }
        }

        int trainY0 = y0 + h * 22 / 100;
        int trainY1 = y0 + h * 78 / 100;
        context.fill(x0, trainY0, x0 + w, trainY1, 0xFF6B4A2F);
        context.fill(x0, trainY0, x0 + w, trainY0 + 3, 0xFF3E2A18);
        context.fill(x0, trainY1 - 3, x0 + w, trainY1, 0xFF3E2A18);
        int midY = (trainY0 + trainY1) / 2;
        context.fill(x0, midY - 1, x0 + w, midY + 1, 0xFF8A6A45);
        for (int wx = x0 + 6; wx < x0 + w - 8; wx += 14) {
            context.fill(wx, trainY0 + 5, wx + 7, trainY0 + 10, 0xFFCFE8FF);
            context.fill(wx, trainY1 - 10, wx + 7, trainY1 - 5, 0xFFCFE8FF);
        }
        int cars = CAR_LABELS.length;
        for (int c = 0; c <= cars; c++) {
            int px = x0 + c * w / cars;
            context.fill(px, trainY0, px + 2, trainY1, 0xFF2A1D10);
        }
        for (int c = 0; c < cars; c++) {
            int cx = x0 + (2 * c + 1) * w / (2 * cars);
            Text label = Text.translatable(CAR_LABELS[c]);
            int labelY = c % 2 == 0 ? trainY0 - 16 : trainY1 + 6;
            context.drawCenteredTextWithShadow(this.textRenderer, label.getString(), cx, labelY, 0xE8E8E8);
        }
        int cx = x0 + w - 14;
        context.drawCenteredTextWithShadow(this.textRenderer, "N", cx, y0 - 24, 0xFF5555);
        context.fill(cx - 1, y0 + 2, cx + 2, y0 + 14, 0xFFCCCCCC);
        context.fill(cx - 4, y0 + 2, cx + 5, y0 + 4, 0xFFCCCCCC);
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
