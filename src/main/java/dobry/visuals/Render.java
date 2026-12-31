
package dobry.visuals;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.opengl.GL11;
import java.util.Iterator;

public class Render {
    @SubscribeEvent
    public void world(RenderWorldLastEvent e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null || mc.world == null) return;
        double px = mc.getRenderManager().viewerPosX;
        double py = mc.getRenderManager().viewerPosY;
        double pz = mc.getRenderManager().viewerPosZ;
        float pt = e.getPartialTicks();

        GlStateManager.pushMatrix();
        GlStateManager.translate(-px, -py, -pz);
        Gfx.begin();

        if (DobryVisuals.on("ChinaHat")) {
            EntityPlayer p = mc.player;
            double x = p.lastTickPosX + (p.posX - p.lastTickPosX) * pt;
            double y = p.lastTickPosY + (p.posY - p.lastTickPosY) * pt + p.height + .15;
            double z = p.lastTickPosZ + (p.posZ - p.lastTickPosZ) * pt;
            double radius = DobryVisuals.m("ChinaHat").get(0);
            double height = DobryVisuals.m("ChinaHat").get(1);
            BufferBuilder b = Tessellator.getInstance().getBuffer();
            b.begin(GL11.GL_TRIANGLE_FAN, DefaultVertexFormats.POSITION_COLOR);
            Gfx.vertex(b, x, y + height, z, Gfx.accent());
            for (int i = 0; i <= 64; i++) {
                double a = Math.PI * 2 * i / 64;
                Gfx.vertex(b, x + Math.cos(a) * radius, y, z + Math.sin(a) * radius,
                    0x887777FF);
            }
            Tessellator.getInstance().draw();
        }

        if (DobryVisuals.on("Trail") && DobryVisuals.trail.size() > 1) {
            BufferBuilder b = Tessellator.getInstance().getBuffer();
            b.begin(GL11.GL_LINE_STRIP, DefaultVertexFormats.POSITION_COLOR);
            int i = 0, count = DobryVisuals.trail.size();
            for (Vec3d v : DobryVisuals.trail) {
                float a = (float) ++i / count;
                Gfx.vertex(b, v.x, v.y + .05, v.z, (int) (a * 180) << 24 | Gfx.color());
            }
            Tessellator.getInstance().draw();
        }

        if (DobryVisuals.on("TargetRing") && DobryVisuals.target != null
                && DobryVisuals.target.isEntityAlive()) {
            Entity t = DobryVisuals.target;
            double x = t.lastTickPosX + (t.posX - t.lastTickPosX) * pt;
            double y = t.lastTickPosY + (t.posY - t.lastTickPosY) * pt + .05;
            double z = t.lastTickPosZ + (t.posZ - t.lastTickPosZ) * pt;
            double phase = System.currentTimeMillis() / 400.0 * DobryVisuals.m("TargetRing").get(0);
            BufferBuilder b = Tessellator.getInstance().getBuffer();
            b.begin(GL11.GL_LINE_LOOP, DefaultVertexFormats.POSITION_COLOR);
            for (int i = 0; i < 64; i++) {
                double a = Math.PI * 2 * i / 64 + phase;
                Gfx.vertex(b, x + Math.cos(a) * .7, y, z + Math.sin(a) * .7, Gfx.accent());
            }
            Tessellator.getInstance().draw();
        }

        if (DobryVisuals.on("JumpCircle")) {
            long now = System.currentTimeMillis();
            Iterator<double[]> it = DobryVisuals.jumps.iterator();
            while (it.hasNext()) {
                double[] j = it.next();
                double age = (now - j[3]) / 1000.0;
                if (age > 1.2) { it.remove(); continue; }
                double radius = age * DobryVisuals.m("JumpCircle").get(0);
                float alpha = (float) (1 - age / 1.2);
                BufferBuilder b = Tessellator.getInstance().getBuffer();
                b.begin(GL11.GL_LINE_LOOP, DefaultVertexFormats.POSITION_COLOR);
                for (int i = 0; i < 64; i++) {
                    double a = Math.PI * 2 * i / 64;
                    Gfx.vertex(b, j[0] + Math.cos(a) * radius, j[1] + .02, j[2] + Math.sin(a) * radius,
                        (int) (alpha * 200) << 24 | Gfx.color());
                }
                Tessellator.getInstance().draw();
            }
        }

        if (DobryVisuals.on("BlockOutline") && mc.objectMouseOver != null
                && mc.objectMouseOver.getBlockPos() != null) {
            net.minecraft.util.math.BlockPos p = mc.objectMouseOver.getBlockPos();
            net.minecraft.util.math.AxisAlignedBB bb = mc.world.getBlockState(p)
                .getSelectedBoundingBox(mc.world, p).grow(.002);
            GlStateManager.disableDepth();
            GlStateManager.glLineWidth(DobryVisuals.m("BlockOutline").get(0));
            BufferBuilder b = Tessellator.getInstance().getBuffer();
            b.begin(GL11.GL_LINES, DefaultVertexFormats.POSITION_COLOR);
            Vec3d[] v = {
                new Vec3d(bb.minX, bb.minY, bb.minZ), new Vec3d(bb.maxX, bb.minY, bb.minZ),
                new Vec3d(bb.maxX, bb.minY, bb.minZ), new Vec3d(bb.maxX, bb.minY, bb.maxZ),
                new Vec3d(bb.maxX, bb.minY, bb.maxZ), new Vec3d(bb.minX, bb.minY, bb.maxZ),
                new Vec3d(bb.minX, bb.minY, bb.maxZ), new Vec3d(bb.minX, bb.minY, bb.minZ),
                new Vec3d(bb.minX, bb.maxY, bb.minZ), new Vec3d(bb.maxX, bb.maxY, bb.minZ),
                new Vec3d(bb.maxX, bb.maxY, bb.minZ), new Vec3d(bb.maxX, bb.maxY, bb.maxZ),
                new Vec3d(bb.maxX, bb.maxY, bb.maxZ), new Vec3d(bb.minX, bb.maxY, bb.maxZ),
                new Vec3d(bb.minX, bb.maxY, bb.maxZ), new Vec3d(bb.minX, bb.maxY, bb.minZ),
                new Vec3d(bb.minX, bb.minY, bb.minZ), new Vec3d(bb.minX, bb.maxY, bb.minZ),
                new Vec3d(bb.maxX, bb.minY, bb.minZ), new Vec3d(bb.maxX, bb.maxY, bb.minZ),
                new Vec3d(bb.maxX, bb.minY, bb.maxZ), new Vec3d(bb.maxX, bb.maxY, bb.maxZ),
                new Vec3d(bb.minX, bb.minY, bb.maxZ), new Vec3d(bb.minX, bb.maxY, bb.maxZ)
            };
            for (Vec3d q : v) Gfx.vertex(b, q.x, q.y, q.z, Gfx.accent());
            Tessellator.getInstance().draw();
            GlStateManager.enableDepth();
        }

        Gfx.end();
        GlStateManager.popMatrix();
    }
}
