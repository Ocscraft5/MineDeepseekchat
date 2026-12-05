package chat.deepseek.neoforge.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.Entity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import org.joml.Matrix4f;

import java.util.List;

@EventBusSubscriber(modid = chat.deepseek.DeepSeekChatNeoForge.MODID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
public final class BubbleRenderer {

    private static final java.util.Set<Integer> RENDER_LOGGED = java.util.concurrent.ConcurrentHashMap.newKeySet();
    private static final java.util.concurrent.atomic.AtomicInteger EVENTS = new java.util.concurrent.atomic.AtomicInteger();

    private BubbleRenderer() {
    }

    @SubscribeEvent
    public static void onRenderLiving(RenderLivingEvent.Post<?, ?> event) {
        Entity entity = event.getEntity();
        if (EVENTS.incrementAndGet() <= 3) {
            chat.deepseek.DeepSeekChatNeoForge.LOGGER.info("[deepseekchat] render event seen for {} ({})",
                    entity.getName().getString(), entity.getId());
        }
        BubbleClientState.Entry bubble = BubbleClientState.get(entity.getId());
        if (bubble == null) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        boolean firstRender = RENDER_LOGGED.add(entity.getId());
        if (minecraft.player == null || entity.distanceToSqr(minecraft.player) > 4096.0D) {
            return;
        }

        long remaining = bubble.expiresAt() - System.currentTimeMillis();
        float fade = remaining < 600L ? Math.max(0.0F, remaining / 600.0F) : 1.0F;

        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(0.0D, entity.getBbHeight() + 0.45D, 0.0D);
        pose.mulPose(minecraft.getEntityRenderDispatcher().cameraOrientation());
        pose.scale(0.025F, -0.025F, 0.025F);

        Font font = minecraft.font;
        List<FormattedCharSequence> lines = font.split(Component.literal(bubble.text()), 180);
        int width = 0;
        for (FormattedCharSequence line : lines) {
            width = Math.max(width, font.width(line));
        }
        int height = lines.size() * 10;
        if (firstRender) {
            chat.deepseek.DeepSeekChatNeoForge.LOGGER.info(
                    "[deepseekchat] bubble render entity={} textLen={} argb=#{} lines={} size={}x{}",
                    entity.getId(), bubble.text().length(), String.format("%08X", bubble.argb()),
                    lines.size(), width, height);
        }

        Matrix4f matrix = pose.last().pose();
        MultiBufferSource buffer = event.getMultiBufferSource();
        int argb = bubble.argb();
        int alpha = (int) (((argb >>> 24) & 0xFF) * fade);
        int red = (argb >> 16) & 0xFF;
        int green = (argb >> 8) & 0xFF;
        int blue = argb & 0xFF;

        float left = -width / 2.0F - 3.0F;
        float right = width / 2.0F + 3.0F;
        float top = -height - 2.0F;
        float bottom = 2.0F;

        int light = 0xF000F0;
        int background = 0;

        VertexConsumer vertex = buffer.getBuffer(RenderType.debugQuads());
        vertex.addVertex(matrix, left, top, 0.0F).setColor(red, green, blue, alpha);
        vertex.addVertex(matrix, right, top, 0.0F).setColor(red, green, blue, alpha);
        vertex.addVertex(matrix, right, bottom, 0.0F).setColor(red, green, blue, alpha);
        vertex.addVertex(matrix, left, bottom, 0.0F).setColor(red, green, blue, alpha);
        if (buffer instanceof MultiBufferSource.BufferSource source) {
            source.endBatch(RenderType.debugQuads());
        }

        float y = top + 1.0F;
        int textColor = ((int) (255 * fade) << 24) | 0xFFFFFF;
        int drawn = 0;
        for (FormattedCharSequence line : lines) {
            drawn = Math.max(drawn, font.drawInBatch(line, -font.width(line) / 2.0F, y, textColor, false, matrix,
                    buffer, Font.DisplayMode.SEE_THROUGH, background, light));
            y += 10.0F;
        }
        if (firstRender) {
            chat.deepseek.DeepSeekChatNeoForge.LOGGER.info(
                    "[deepseekchat] bubble text drawn width={} buffer={}", drawn,
                    buffer.getClass().getSimpleName());
        }

        pose.popPose();
    }
}