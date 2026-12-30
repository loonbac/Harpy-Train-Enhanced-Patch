package enhanced.harpy.network;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/**
 * Server-to-client train map positions. Sent only to Localizador players:
 * coordinates of every alive player as dots, with no names attached.
 */
public record TrainMapPositionsPayload(List<Dot> dots) implements CustomPayload {
    public record Dot(float x, float z, boolean self) {
    }

    public static final CustomPayload.Id<TrainMapPositionsPayload> ID =
            new CustomPayload.Id<>(Identifier.of("harpy_train_enhanced", "train_map_positions"));

    public static final PacketCodec<PacketByteBuf, TrainMapPositionsPayload> CODEC =
            PacketCodec.of(TrainMapPositionsPayload::write, TrainMapPositionsPayload::read);

    private void write(PacketByteBuf buf) {
        buf.writeInt(this.dots.size());
        for (Dot dot : this.dots) {
            buf.writeFloat(dot.x());
            buf.writeFloat(dot.z());
            buf.writeBoolean(dot.self());
        }
    }

    private static TrainMapPositionsPayload read(PacketByteBuf buf) {
        int size = buf.readInt();
        List<Dot> dots = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            dots.add(new Dot(buf.readFloat(), buf.readFloat(), buf.readBoolean()));
        }
        return new TrainMapPositionsPayload(dots);
    }

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
