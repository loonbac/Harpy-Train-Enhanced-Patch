package enhanced.harpy.client;

import enhanced.harpy.network.TrainMapPositionsPayload;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Latest position dots received from the server for the map screen,
 * interpolated between the last two snapshots (100 ms apart) so dots
 * glide instead of stepping. Holds only coordinates — never names.
 */
public final class TrainMapClientState {
    /** Held-tablet zoom levels in blocks across the tablet screen. */
    public static final int[] HELD_WIDTHS = {48, 96, 192};
    public static int heldZoomIdx = 1;
    public static boolean tabletRaised = true;
    private static volatile Map<UUID, float[]> previous = Map.of();
    private static volatile Map<UUID, float[]> current = Map.of();
    private static volatile UUID selfId;
    private static volatile long lastUpdateMs;

    private TrainMapClientState() {
    }

    public static void set(List<TrainMapPositionsPayload.Dot> newDots) {
        Map<UUID, float[]> next = new HashMap<>();
        for (TrainMapPositionsPayload.Dot dot : newDots) {
            next.put(dot.id(), new float[]{dot.x(), dot.z()});
            if (dot.self()) {
                selfId = dot.id();
            }
        }
        previous = current;
        current = next;
        lastUpdateMs = System.currentTimeMillis();
    }

    public static List<TrainMapPositionsPayload.Dot> getInterpolated() {
        double fraction = Math.min(1.0, (System.currentTimeMillis() - lastUpdateMs) / 100.0);
        List<TrainMapPositionsPayload.Dot> out = new ArrayList<>(current.size());
        for (Map.Entry<UUID, float[]> entry : current.entrySet()) {
            float[] from = previous.getOrDefault(entry.getKey(), entry.getValue());
            float[] to = entry.getValue();
            float x = (float) (from[0] + (to[0] - from[0]) * fraction);
            float z = (float) (from[1] + (to[1] - from[1]) * fraction);
            out.add(new TrainMapPositionsPayload.Dot(entry.getKey(), x, z, entry.getKey().equals(selfId)));
        }
        return out;
    }

    public static void clear() {
        previous = Map.of();
        current = Map.of();
        lastUpdateMs = 0;
        selfId = null;
    }
}
