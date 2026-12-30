package enhanced.harpy.client.screen;

import dev.doctor4t.wathe.cca.HarpyMapVariables;
import dev.doctor4t.wathe.cca.MapVariablesWorldComponent;
import enhanced.harpy.client.TrainMapClientState;
import enhanced.harpy.network.TrainMapPositionsPayload;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Box;

/**
 * The Localizador's train map: the active map's preview art (or a schematic
 * panel) with every alive player as a nameless dot, positioned by world
 * coordinates over the synced play area. The viewer's own dot is cyan.
 */
public class TrainMapScreen extends Screen {
    private static final int PANEL_W = 520;
    private static final int PANEL_H = 292;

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
        Identifier texture = this.mapTexture();
        if (texture != null) {
            context.drawTexture(texture, x0, y0, 0.0F, 0.0F, panelW, panelH, 512, 288);
        } else {
            context.fill(x0, y0, x0 + panelW, y0 + panelH, 0xFF2B2B33);
            context.fill(x0, y0, x0 + panelW, y0 + 2, 0xFF8A8F98);
            context.fill(x0, y0 + panelH - 2, x0 + panelW, y0 + panelH, 0xFF8A8F98);
            context.fill(x0, y0, x0 + 2, y0 + panelH, 0xFF8A8F98);
            context.fill(x0 + panelW - 2, y0, x0 + panelW, y0 + panelH, 0xFF8A8F98);
        }

        if (box != null) {
            double spanX = Math.max(1.0, box.maxX - box.minX);
            double spanZ = Math.max(1.0, box.maxZ - box.minZ);
            for (TrainMapPositionsPayload.Dot dot : TrainMapClientState.get()) {
                int px = x0 + (int) ((dot.x() - box.minX) / spanX * panelW);
                int py = y0 + (int) ((dot.z() - box.minZ) / spanZ * panelH);
                px = Math.max(x0, Math.min(x0 + panelW - 4, px));
                py = Math.max(y0, Math.min(y0 + panelH - 4, py));
                context.fill(px, py, px + 4, py + 4, dot.self() ? 0xFF55FFFF : 0xFFFFFFFF);
            }
        }

        context.drawCenteredTextWithShadow(this.textRenderer,
                Text.translatable("screen.harpy_train_enhanced.train_map.hint").getString(),
                this.width / 2, y0 + panelH + 12, 0xAAAAAA);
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

    private Identifier mapTexture() {
        if (this.client == null || this.client.world == null) {
            return null;
        }
        try {
            Object variables = MapVariablesWorldComponent.KEY.get(this.client.world);
            String mapId = ((HarpyMapVariables) variables).getActiveMapId();
            if (mapId == null || mapId.isBlank()) {
                return null;
            }
            String[] candidates = {mapId + "_1", mapId, "harpy_express_1", "harpy_express"};
            for (String candidate : candidates) {
                Identifier id = Identifier.of("wathe", "textures/gui/maps/" + candidate + ".png");
                if (this.client.getResourceManager().getResource(id).isPresent()) {
                    return id;
                }
            }
            return null;
        } catch (RuntimeException e) {
            return null;
        }
    }
}
