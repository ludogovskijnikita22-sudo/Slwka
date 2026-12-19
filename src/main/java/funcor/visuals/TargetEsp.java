package funcor.visuals;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.opengl.GL11;

@Mod.EventBusSubscriber(modid = FuncorVisuals.MODID)
public final class TargetEsp {

    /** Можно выключать извне: TargetEsp.enabled = false; */
    public static boolean enabled = true;

    /** Радиус поиска цели в блоках. */
    private static final double RANGE = 30.0;

    /** Длина «уголка» в блоках (обрезается до 35% от размера бокса). */
    private static final double CORNER_LEN = 0.16;

    private static final float LINE_WIDTH = 2.0f;

    private TargetEsp() {}

    @SubscribeEvent
    public static void onRenderWorldLast(RenderWorldLastEvent event) {
        if (!enabled) return;

        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null || mc.world == null) return;

        EntityLivingBase target = findNearest(mc);
        if (target == null) return;

        float pt = event.getPartialTicks();

        // Интерполированная позиция сущности (чтобы бокс не дёргался)
        double ix = target.lastTickPosX + (target.posX - target.lastTickPosX) * pt;
        double iy = target.lastTickPosY + (target.posY - target.lastTickPosY) * pt;
        double iz = target.lastTickPosZ + (target.posZ - target.lastTickPosZ) * pt;

        // Позиция камеры
        double rx = mc.getRenderManager().viewerPosX;
        double ry = mc.getRenderManager().viewerPosY;
        double rz = mc.getRenderManager().viewerPosZ;

        // AABB в локальных координатах относительно позиции сущности
        AxisAlignedBB bb = target.getEntityBoundingBox();
        double minX = bb.minX - target.posX;
        double minY = bb.minY - target.posY;
        double minZ = bb.minZ - target.posZ;
        double maxX = bb.maxX - target.posX;
        double maxY = bb.maxY - target.posY;
        double maxZ = bb.maxZ - target.posZ;

        double boxW = maxX - minX;
        double boxH = maxY - minY;
        double boxD = maxZ - minZ;
        double len = Math.min(CORNER_LEN, Math.min(boxW, Math.min(boxH, boxD)) * 0.35);

        int accent = FuncorVisuals.ACCENT;
        float a = ((accent >>> 24) & 255) / 255f;
        float r = ((accent >> 16) & 255) / 255f;
        float g = ((accent >> 8) & 255) / 255f;
        float b = (accent & 255) / 255f;

        GlStateManager.pushMatrix();
        GlStateManager.pushAttrib();
        GlStateManager.translate(ix - rx, iy - ry, iz - rz);
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.disableDepth();          // рисуем сквозь стены
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(
                GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA,
                GL11.GL_ONE, GL11.GL_ZERO);
        GL11.glLineWidth(LINE_WIDTH);

        Tessellator ts = Tessellator.getInstance();
        BufferBuilder buf = ts.getBuffer();
        buf.begin(GL11.GL_LINES, DefaultVertexFormats.POSITION_COLOR);

        // 8 уголков (знаки dx/dy/dz — направление «внутрь» бокса)
        corner(buf, minX, minY, minZ, +1, +1, +1, len, r, g, b, a);
        corner(buf, maxX, minY, minZ, -1, +1, +1, len, r, g, b, a);
        corner(buf, maxX, minY, maxZ, -1, +1, -1, len, r, g, b, a);
        corner(buf, minX, minY, maxZ, +1, +1, -1, len, r, g, b, a);

        corner(buf, minX, maxY, minZ, +1, -1, +1, len, r, g, b, a);
        corner(buf, maxX, maxY, minZ, -1, -1, +1, len, r, g, b, a);
        corner(buf, maxX, maxY, maxZ, -1, -1, -1, len, r, g, b, a);
        corner(buf, minX, maxY, maxZ, +1, -1, -1, len, r, g, b, a);

        ts.draw();

        GlStateManager.popAttrib();
        GlStateManager.popMatrix();
    }

    private static EntityLivingBase findNearest(Minecraft mc) {
        EntityLivingBase best = null;
        double bestSq = RANGE * RANGE;

        Entity view = mc.getRenderViewEntity();

        for (Entity e : mc.world.loadedEntityList) {
            if (!(e instanceof EntityLivingBase)) continue;
            if (e == mc.player) continue;
            if (e == view) continue; // защита от freecam-подобных модов

            EntityLivingBase living = (EntityLivingBase) e;
            if (living.isDead || living.getHealth() <= 0f) continue;

            double d2 = mc.player.getDistanceSq(living);
            if (d2 > bestSq) continue;

            bestSq = d2;
            best = living;
        }
        return best;
    }

    private static void corner(BufferBuilder buf,
                               double x, double y, double z,
                               double dx, double dy, double dz,
                               double len,
                               float r, float g, float b, float a) {
        line(buf, x, y, z, x + dx * len, y, z, r, g, b, a);
        line(buf, x, y, z, x, y + dy * len, z, r, g, b, a);
        line(buf, x, y, z, x, y, z + dz * len, r, g, b, a);
    }

    private static void line(BufferBuilder buf,
                             double x1, double y1, double z1,
                             double x2, double y2, double z2,
                             float r, float g, float b, float a) {
        buf.pos(x1, y1, z1).color(r, g, b, a).endVertex();
        buf.pos(x2, y2, z2).color(r, g, b, a).endVertex();
    }
}
