package chat.deepseek.forge.network;

import chat.deepseek.DeepSeekChat;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class BubbleNetwork {

    private static final String PROTOCOL = "1";

    private static final SimpleChannel CHANNEL = NetworkRegistry.ChannelBuilder
            .named(new ResourceLocation(DeepSeekChat.MODID, "bubbles"))
            .networkProtocolVersion(() -> PROTOCOL)
            .clientAcceptedVersions(PROTOCOL::equals)
            .serverAcceptedVersions(PROTOCOL::equals)
            .simpleChannel();

    private BubbleNetwork() {
    }

    public static void register() {
        CHANNEL.messageBuilder(BubbleMessage.class, 0, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(BubbleMessage::encode)
                .decoder(BubbleMessage::decode)
                .consumerMainThread(BubbleMessage::handle)
                .add();
    }

    public static void sendTo(ServerPlayer player, int entityId, String text, int durationMillis, int argb) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new BubbleMessage(entityId, text, durationMillis, argb));
    }
}
