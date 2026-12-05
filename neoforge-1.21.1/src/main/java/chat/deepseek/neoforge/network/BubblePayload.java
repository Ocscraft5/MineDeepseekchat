package chat.deepseek.neoforge.network;

import chat.deepseek.DeepSeekChatNeoForge;
import chat.deepseek.neoforge.client.BubbleClientState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to client speech bubble. */
public record BubblePayload(int entityId, String text, int durationMillis, int argb) implements CustomPacketPayload {

    public static final Type<BubblePayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(DeepSeekChatNeoForge.MODID, "bubble"));

    public static final StreamCodec<FriendlyByteBuf, BubblePayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, BubblePayload::entityId,
            ByteBufCodecs.STRING_UTF8, BubblePayload::text,
            ByteBufCodecs.VAR_INT, BubblePayload::durationMillis,
            ByteBufCodecs.INT, BubblePayload::argb,
            BubblePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(BubblePayload payload, IPayloadContext context) {
        DeepSeekChatNeoForge.LOGGER.info("[deepseekchat] bubble payload received entity={} len={}",
                payload.entityId, payload.text == null ? 0 : payload.text.length());
        context.enqueueWork(() -> BubbleClientState.put(payload.entityId, payload.text, payload.durationMillis, payload.argb));
    }
}