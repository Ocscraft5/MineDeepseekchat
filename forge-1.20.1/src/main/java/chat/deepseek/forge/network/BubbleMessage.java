package chat.deepseek.forge.network;

import chat.deepseek.forge.client.BubbleClientState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.fml.DistExecutor;

import java.util.function.Supplier;

/** Server to client speech bubble. */
public final class BubbleMessage {

    private final int entityId;
    private final String text;
    private final int durationMillis;
    private final int argb;

    public BubbleMessage(int entityId, String text, int durationMillis, int argb) {
        this.entityId = entityId;
        this.text = text;
        this.durationMillis = durationMillis;
        this.argb = argb;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(entityId);
        buf.writeUtf(text, 512);
        buf.writeVarInt(durationMillis);
        buf.writeInt(argb);
    }

    public static BubbleMessage decode(FriendlyByteBuf buf) {
        return new BubbleMessage(buf.readVarInt(), buf.readUtf(512), buf.readVarInt(), buf.readInt());
    }

    public static void handle(BubbleMessage message, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> BubbleClientState.put(message.entityId, message.text, message.durationMillis, message.argb)));
        context.setPacketHandled(true);
    }
}