package enhanced.harpy.client;

import enhanced.harpy.network.TrainMapPositionsPayload;
import java.util.List;

/**
 * Latest position dots received from the server for the map screen. Holds
 * only coordinates — never player names.
 */
public final class TrainMapClientState {
    private static volatile List<TrainMapPositionsPayload.Dot> dots = List.of();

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
    }
}
