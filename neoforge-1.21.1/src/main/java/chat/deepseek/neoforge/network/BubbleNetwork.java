package chat.deepseek.neoforge.network;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class BubbleNetwork {

    private BubbleNetwork() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1").optional();
        registrar.playToClient(BubblePayload.TYPE, BubblePayload.CODEC, BubblePayload::handle);
    }

    public static void sendTo(ServerPlayer player, int entityId, String text, int durationMillis, int argb) {
        PacketDistributor.sendToPlayer(player, new BubblePayload(entityId, text, durationMillis, argb));
    }
}
