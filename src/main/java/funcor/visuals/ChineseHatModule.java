package funcor.visuals;

import funcor.visuals.FuncorVisuals.Category;
import funcor.visuals.FuncorVisuals.Module;
import funcor.visuals.FuncorVisuals.Setting;
import funcor.visuals.FuncorVisuals.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.opengl.Display;
import org.lwjgl.opengl.GL11;

/**
 * Модуль "Chinese Hat" — коническая соломенная шляпа (斗笠) над головой игрока.
 * Регистрируется автоматически, главный класс FuncorVisuals менять не нужно.
 */
@Mod.EventBusSubscriber(modid = "funcorvisuals")
public class ChineseHatModule {

    public static final Module CHINESE_HAT = new Module("Chinese Hat", Category.VISUALS) {
        {
            settings.add(Setting.bool("Glow", true));
            settings.add(Setting.number("Size", 0.5f, 2.0f, 0.1f, 1.0f));
        }
    };

    static {
        // Добавляем в общий список — модуль сам появится в ClickGUI
        FuncorVisuals.MODULES.add(CHINESE_HAT);
    }

    @SubscribeEvent
    public static void onRenderWorldLast(RenderWorldLastEvent event) {
        if (!CHINESE_HAT.enabled) return;

        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null || mc.world == null) return;
        if (!Display.isVisible()) return;

        float pt = event.getPartialTicks();
        EntityPlayer p = mc.player;

        double px = p.lastTickPosX + (p.posX - p.lastTickPosX) * pt;
        double py = p.lastTickPosY + (p.posY - p.lastTickPosY) * pt;
        double pz = p.lastTickPosZ + (p.posZ - p.lastTickPosZ) * pt;

        // Верх головы
        py += p.height + 0.02;

        float size = CHINESE_HAT.getNum("Size", 1.0f);
        boolean glow = CHINESE_HAT.getBool("Glow", true);

        renderHat(px, py, pz, size, glow);
    }

    private static void renderHat(double px, double py, double pz, float size, boolean glow) {
        Minecraft mc = Minecraft.getMinecraft();
        double rx = mc.getRenderManager().viewerPosX;
        double ry = mc.getRenderManager().viewerPosY;
        double rz = mc.getRenderManager().viewerPosZ;

        Theme th = FuncorVisuals.theme();
        int acc = th.accent;
        float aR = ((acc >> 16) & 255) / 255f;
        float aG = ((acc >> 8) & 255) / 255f;
        float aB = (acc & 255) / 255f;

        final int segs = 28;
        final float radius = 0.55f * size;
        final float height = 0.28f * size;

        GlStateManager.pushMatrix();
        GlStateManager.translate(px - rx, py - ry, pz - rz);
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(
                GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
        GlStateManager.disableCull();
        GlStateManager.depthMask(false);

        Tessellator ts = Tessellator.getInstance();
        BufferBuilder buf = ts.getBuffer();

        // 1) Конус шляпы (солома, тёплый цвет)
        buf.begin(GL11.GL_TRIANGLE_FAN, DefaultVertexFormats.POSITION_COLOR);
        buf.pos(0, height, 0).color(aR, aG, aB, 0.95f).endVertex();
        for (int i = 0; i <= segs; i++) {
            double a = i * Math.PI * 2.0 / segs;
            float x = (float) (Math.cos(a) * radius);
            float z = (float) (Math.sin(a) * radius);
            buf.pos(x, 0, z).color(0.85f, 0.72f, 0.32f, 0.95f).endVertex();
        }
        ts.draw();

        // 2) Тёмный ободок внизу конуса
        buf.begin(GL11.GL_QUAD_STRIP, DefaultVertexFormats.POSITION_COLOR);
        for (int i = 0; i <= segs; i++) {
            double a = i * Math.PI * 2.0 / segs;
            float x = (float) (Math.cos(a) * radius);
            float z = (float) (Math.sin(a) * radius);
            float xi = x * 0.78f;
            float zi = z * 0.78f;
            buf.pos(x, 0.0f, z).color(0.55f, 0.42f, 0.18f, 0.95f).endVertex();
            buf.pos(xi, 0.035f, zi).color(0.35f, 0.26f, 0.10f, 0.95f).endVertex();
        }
        ts.draw();

        // 3) Свечение под шляпой (акцент темы)
        if (glow) {
            buf.begin(GL11.GL_QUAD_STRIP, DefaultVertexFormats.POSITION_COLOR);
            for (int i = 0; i <= segs; i++) {
                double a = i * Math.PI * 2.0 / segs;
                float x = (float) (Math.cos(a) * radius * 1.05f);
                float z = (float) (Math.sin(a) * radius * 1.05f);
                buf.pos(x, -0.02f, z).color(aR, aG, aB, 0.35f).endVertex();
                buf.pos(x * 1.15f, -0.10f, z * 1.15f).color(aR, aG, aB, 0.0f).endVertex();
            }
            ts.draw();
        }

        GlStateManager.depthMask(true);
        GlStateManager.enableCull();
        GlStateManager.disableBlend();
        GlStateManager.enableLighting();
        GlStateManager.enableTexture2D();
        GlStateManager.color(1f, 1f, 1f, 1f);
        GlStateManager.popMatrix();
    }
}
