package enhanced.harpy.network;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/**
 * Server-to-client train map positions. Sent only to Localizador players:
 * coordinates of every alive player as dots, with no names attached, plus the
 * measured X boundaries between the train's cars.
 */
public record TrainMapPositionsPayload(List<Dot> dots, List<Integer> carBoundaries) implements CustomPayload {
    public record Dot(java.util.UUID id, float x, float z, boolean self) {
    }

    public static final CustomPayload.Id<TrainMapPositionsPayload> ID =
            new CustomPayload.Id<>(Identifier.of("harpy_train_enhanced", "train_map_positions"));

    public static final PacketCodec<PacketByteBuf, TrainMapPositionsPayload> CODEC =
            PacketCodec.of(TrainMapPositionsPayload::write, TrainMapPositionsPayload::read);

    private void write(PacketByteBuf buf) {
        buf.writeInt(this.dots.size());
        for (Dot dot : this.dots) {
            buf.writeUuid(dot.id());
            buf.writeFloat(dot.x());
            buf.writeFloat(dot.z());
            buf.writeBoolean(dot.self());
        }
        buf.writeInt(this.carBoundaries.size());
        for (int boundary : this.carBoundaries) {
            buf.writeInt(boundary);
        }
    }

    private static TrainMapPositionsPayload read(PacketByteBuf buf) {
        int size = buf.readInt();
        List<Dot> dots = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            dots.add(new Dot(buf.readUuid(), buf.readFloat(), buf.readFloat(), buf.readBoolean()));
        }
        List<Integer> boundaries = List.of();
        if (buf.readableBytes() >= 4) {
            int boundaryCount = buf.readInt();
            if (boundaryCount > 0) {
                List<Integer> readBoundaries = new ArrayList<>(boundaryCount);
                for (int i = 0; i < boundaryCount && buf.readableBytes() >= 4; i++) {
                    readBoundaries.add(buf.readInt());
                }
                boundaries = List.copyOf(readBoundaries);
            }
        }
        return new TrainMapPositionsPayload(dots, boundaries);
    }

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
