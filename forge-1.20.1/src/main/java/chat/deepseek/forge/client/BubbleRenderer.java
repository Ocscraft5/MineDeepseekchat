package chat.deepseek.forge.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.client.event.RenderLivingEvent;
import org.joml.Matrix4f;

import java.util.List;

/** Draws the bubble above the entity head, billboarded to the camera. */
public final class BubbleRenderer {

    private BubbleRenderer() {
    }

    public static void onRenderLiving(RenderLivingEvent.Post<?, ?> event) {
        Entity entity = event.getEntity();
        BubbleClientState.Entry bubble = BubbleClientState.get(entity.getId());
        if (bubble == null) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || entity.distanceToSqr(minecraft.player) > 4096.0D) {
            return;
        }

        long remaining = bubble.expiresAt() - System.currentTimeMillis();
        float fade = remaining < 600L ? Math.max(0.0F, remaining / 600.0F) : 1.0F;

        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(0.0D, entity.getBbHeight() + 0.45D, 0.0D);
        pose.mulPose(minecraft.getEntityRenderDispatcher().cameraOrientation());
        pose.scale(-0.025F, -0.025F, 0.025F);

        Font font = minecraft.font;
        List<FormattedCharSequence> lines = font.split(Component.literal(bubble.text()), 180);
        int width = 0;
        for (FormattedCharSequence line : lines) {
            width = Math.max(width, font.width(line));
        }
        int height = lines.size() * 10;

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

        VertexConsumer vertex = buffer.getBuffer(RenderType.debugQuads());
        int light = 0xF000F0;
        vertex.vertex(matrix, left, top, 0.0F).color(red, green, blue, alpha).endVertex();
        vertex.vertex(matrix, right, top, 0.0F).color(red, green, blue, alpha).endVertex();
        vertex.vertex(matrix, right, bottom, 0.0F).color(red, green, blue, alpha).endVertex();
        vertex.vertex(matrix, left, bottom, 0.0F).color(red, green, blue, alpha).endVertex();

        float y = top + 1.0F;
        int textColor = ((int) (255 * fade) << 24) | 0xFFFFFF;
        for (FormattedCharSequence line : lines) {
            font.drawInBatch(line, -font.width(line) / 2.0F, y, textColor, false, matrix, buffer,
                    Font.DisplayMode.SEE_THROUGH, 0, light);
            y += 10.0F;
        }

        pose.popPose();
    }
}