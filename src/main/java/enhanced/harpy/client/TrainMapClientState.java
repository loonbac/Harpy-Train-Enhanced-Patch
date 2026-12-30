package enhanced.harpy.client;

import enhanced.harpy.network.TrainMapPositionsPayload;
import java.util.List;

/**
 * Latest position dots and measured car boundaries received from the server
 * for the map screen. Holds only coordinates — never player names.
 */
public final class TrainMapClientState {
    private static volatile List<TrainMapPositionsPayload.Dot> dots = List.of();
    private static volatile List<Integer> carBoundaries = List.of();

    private TrainMapClientState() {
    }

    public static void set(List<TrainMapPositionsPayload.Dot> newDots, List<Integer> newBoundaries) {
        dots = List.copyOf(newDots);
        carBoundaries = List.copyOf(newBoundaries);
    }

    public static List<TrainMapPositionsPayload.Dot> get() {
        return dots;
    }

    public static List<Integer> getCarBoundaries() {
        return carBoundaries;
    }

    public static void clear() {
        dots = List.of();
        carBoundaries = List.of();
    }
}
