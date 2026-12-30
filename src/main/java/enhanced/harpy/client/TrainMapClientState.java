package enhanced.harpy.client;

import enhanced.harpy.network.TrainMapPositionsPayload;
import enhanced.harpy.network.TrainMapTexturePayload;
import java.util.List;

/**
 * Latest position dots received from the server for the map screen. Holds
 * only coordinates — never player names.
 */
public final class TrainMapClientState {
    private static volatile List<TrainMapPositionsPayload.Dot> dots = List.of();
    private static volatile TrainMapTexturePayload texture;

    public static void setTexture(TrainMapTexturePayload newTexture) {
        texture = newTexture;
    }

    public static TrainMapTexturePayload texture() {
        return texture;
    }

    private TrainMapClientState() {
    }

    public static void set(List<TrainMapPositionsPayload.Dot> newDots) {
        dots = List.copyOf(newDots);
    }

    public static List<TrainMapPositionsPayload.Dot> get() {
        return dots;
    }

    public static void clear() {
        dots = List.of();
        texture = null;
    }
}
