package enhanced.harpy.client;

/**
 * Client-only hook holder mirroring Wathe's ExtrasClientHooks: the common
 * TrainMapItem only references this class inside its client branch, and the
 * client entrypoint wires the runnable during initialization.
 */
public final class TrainMapClientHooks {
    public static Runnable openScreen = () -> {
    };

    private TrainMapClientHooks() {
    }
}
