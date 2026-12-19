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
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;

@SideOnly(Side.CLIENT)
@Mod.EventBusSubscriber(modid = FuncorVisuals.MODID)
public class TargetEsp {

    public static boolean enabled = true;
    public static EntityLivingBase currentTarget;

    private static final double RANGE = 35.0;
    private static final int ACCENT = 0xFF8C9BFF;

    @SubscribeEvent
    public static void onRenderWorldLast(RenderWorldLastEvent event) {
        if (!enabled) {
            currentTarget = null;
            return;
        }

        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null || mc.world == null) {
            currentTarget = null;
            return;
        }

        EntityLivingBase target = findNearest(mc);
        currentTarget = target;
        if (target == null) return;

        float pt = event.getPartialTicks();

        // Интерполяция позиции цели
        double ix = target.lastTickPosX + (target.posX - target.lastTickPosX) * pt;
        double iy = target.lastTickPosY + (target.posY - target.lastTickPosY) * pt;
        double iz = target.lastTickPosZ + (target.posZ - target.lastTickPosZ) * pt;

        // Позиция камеры
        double rx = mc.getRenderManager().viewerPosX;
        double ry = mc.getRenderManager().viewerPosY;
        double rz = mc.getRenderManager().viewerPosZ;

        AxisAlignedBB bb = target.getEntityBoundingBox();
        double entityW = Math.max(bb.maxX - bb.minX, bb.maxZ - bb.minZ);
        double entityH = bb.maxY - bb.minY;

        // Центр на уровне груди/торса
        double cx = ix - rx;
        double cy = iy - ry + entityH * 0.55;
        double cz = iz - rz;

        // Размер кольца подбирается под игрока/моба
        float radius = (float) Math.max(0.48, Math.min(0.95, entityW * 0.72 + 0.28));

        long time = System.currentTimeMillis();
        float angleY = (time % 3600L) / 3600f * 360f;
        float bob = (float) Math.sin(time / 320.0) * 0.06f;
        float pulse = 0.96f + (float) Math.sin(time / 240.0) * 0.04f;

        float aA = ((ACCENT >>> 24) & 255) / 255f;
        float aR = ((ACCENT >> 16) & 255) / 255f;
        float aG = ((ACCENT >> 8) & 255) / 255f;
        float aB = (ACCENT & 255) / 255f;

        GlStateManager.pushMatrix();
        GlStateManager.translate(cx, cy + bob, cz);
        GlStateManager.rotate(angleY, 0f, 1f, 0f);
        GlStateManager.rotate(28f, 1f, 0f, 0.35f);
        GlStateManager.scale(pulse, pulse, pulse);

        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.disableDepth();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(
                GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA,
                GL11.GL_ONE, GL11.GL_ZERO);
        GL11.glEnable(GL11.GL_LINE_SMOOTH);
        GL11.glHint(GL11.GL_LINE_SMOOTH_HINT, GL11.GL_NICEST);

        // Многослойное свечение: от широкого полупрозрачного к тонкому белому
        float[] widths = {9.0f, 6.5f, 4.5f, 3.0f, 1.8f};
        float[] alphas = {0.08f, 0.16f, 0.28f, 0.55f, 1.0f};
        boolean[] whiteCore = {false, false, false, true, true};

        for (int pass = 0; pass < widths.length; pass++) {
            float r = whiteCore[pass] ? 1f : aR;
            float g = whiteCore[pass] ? 1f : aG;
            float b = whiteCore[pass] ? 1f : aB;
            float a = alphas[pass] * aA;

            GL11.glLineWidth(widths[pass]);
            drawOctagonRing(radius, 0.14f, r, g, b, a);
        }

        // Второе перекрестное кольцо чуть меньше — даёт 3D-объём как на скрине
        GlStateManager.rotate(90f, 0f, 0f, 1f);
        for (int pass = 0; pass < widths.length; pass++) {
            float r = whiteCore[pass] ? 1f : aR;
            float g = whiteCore[pass] ? 1f : aG;
            float b = whiteCore[pass] ? 1f : aB;
            float a = alphas[pass] * aA * 0.75f;

            GL11.glLineWidth(widths[pass] * 0.85f);
            drawOctagonRing(radius * 0.86f, 0.10f, r, g, b, a);
        }

        GL11.glDisable(GL11.GL_LINE_SMOOTH);
        GlStateManager.enableDepth();
        GlStateManager.enableLighting();
        GlStateManager.enableTexture2D();
        GlStateManager.disableBlend();
        GlStateManager.color(1f, 1f, 1f, 1f);
        GlStateManager.popMatrix();
    }

    /** Рисует 3D-октагон (ромбовидное кольцо) вокруг центра. */
    private static void drawOctagonRing(float radius, float depth, float r, float g, float b, float a) {
        Tessellator ts = Tessellator.getInstance();
        BufferBuilder buf = ts.getBuffer();
        buf.begin(GL11.GL_LINE_LOOP, DefaultVertexFormats.POSITION_COLOR);

        int sides = 8;
        for (int i = 0; i < sides; i++) {
            double ang = Math.toRadians(i * (360.0 / sides));
            double x = Math.cos(ang) * radius;
            double z = Math.sin(ang) * radius;
            double y = Math.sin(ang * 2.0) * depth;
            buf.pos(x, y, z).color(r, g, b, a).endVertex();
        }
        ts.draw();
    }

    private static EntityLivingBase findNearest(Minecraft mc) {
        EntityLivingBase best = null;
        double bestSq = RANGE * RANGE;
        Entity view = mc.getRenderViewEntity();

        for (Entity e : mc.world.loadedEntityList) {
            if (!(e instanceof EntityLivingBase)) continue;
            if (e == mc.player || e == view) continue;

            EntityLivingBase living = (EntityLivingBase) e;
            if (living.isDead || living.getHealth() <= 0f) continue;

            double dist = mc.player.getDistanceSq(living);
            if (dist > bestSq) continue;

            bestSq = dist;
            best = living;
        }
        return best;
    }
}
