
package dobry.visuals;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import org.lwjgl.opengl.GL11;
import java.awt.Color;

public class Gfx {
    static int color() {
        DobryVisuals.Module t = DobryVisuals.m("Theme");
        if (t.get(3) >= .5F)
            return Color.HSBtoRGB(System.currentTimeMillis() % 4000 / 4000F, .6F, 1) & 0xFFFFFF;
        return (int) t.get(0) << 16 | (int) t.get(1) << 8 | (int) t.get(2);
    }

    static int accent() { return 0xFF000000 | color(); }

    static void begin() {
        GlStateManager.disableTexture2D();
        GlStateManager.disableAlpha();
        GlStateManager.disableCull();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.shadeModel(GL11.GL_SMOOTH);
    }

    static void end() {
        GlStateManager.shadeModel(GL11.GL_FLAT);
        GlStateManager.disableBlend();
        GlStateManager.enableCull();
        GlStateManager.enableAlpha();
        GlStateManager.enableTexture2D();
        GlStateManager.color(1, 1, 1, 1);
    }

    static void vertex(BufferBuilder b, double x, double y, double z, int argb) {
        b.pos(x, y, z).color(argb >> 16 & 255, argb >> 8 & 255, argb & 255, argb >>> 24).endVertex();
    }

    static void round(double x, double y, double w, double h, double r, int argb) {
        r = Math.min(r, Math.min(w, h) / 2);
        begin();
        BufferBuilder b = Tessellator.getInstance().getBuffer();
        b.begin(GL11.GL_POLYGON, DefaultVertexFormats.POSITION_COLOR);
        double[][] corners = {{x + w - r, y + r, -90}, {x + w - r, y + h - r, 0},
            {x + r, y + h - r, 90}, {x + r, y + r, 180}};
        for (double[] c : corners)
            for (int i = 0; i <= 8; i++) {
                double a = Math.toRadians(c[2] + i * 90 / 8.0);
                vertex(b, c[0] + Math.cos(a) * r, c[1] + Math.sin(a) * r, 0, argb);
            }
        Tessellator.getInstance().draw();
        end();
    }

    static void panel(double x, double y, double w, double h) {
        DobryVisuals.Module t = DobryVisuals.m("Theme");
        float r = t.get(5);
        for (int i = 3; i > 0; i--) round(x - i, y - i, w + i * 2, h + i * 2, r + i, 0x18000000);
        round(x, y, w, h, r, (int) t.get(4) << 24 | 0x101018);
    }

    static void text(String s, double x, double y, int color) {
        Minecraft.getMinecraft().fontRenderer.drawStringWithShadow(s, (float) x, (float) y, color);
    }

    static int width(String s) { return Minecraft.getMinecraft().fontRenderer.getStringWidth(s); }
}
