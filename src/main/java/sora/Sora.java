package sora;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.relauncher.Side;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;

import java.io.IOException;

@Mod(
        modid = Sora.MODID,
        name = Sora.NAME,
        version = Sora.VERSION,
        clientSideOnly = true
)
public class Sora {
    public static final String MODID = "sora";
    public static final String NAME = "Sora";
    public static final String VERSION = "1.0";

    private static KeyBinding openMenuKey;

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        if (event.getSide() != Side.CLIENT) return;

        openMenuKey = new KeyBinding(
                "key.sora.menu",
                Keyboard.KEY_RSHIFT,
                "key.categories.sora"
        );

        ClientRegistry.registerKeyBinding(openMenuKey);
        MinecraftForge.EVENT_BUS.register(this);
        MinecraftForge.EVENT_BUS.register(new SoraMenu());
    }

    @SubscribeEvent
    public void onKeyInput(InputEvent.KeyInputEvent event) {
        if (openMenuKey != null && openMenuKey.isPressed()) {
            Minecraft.getMinecraft().displayGuiScreen(new SoraMenu());
        }
    }

    public static class SoraMenu extends GuiScreen {
        private static final int PANEL_W = 360;
        private static final int PANEL_H = 230;

        private float openProgress = 0.0F;
        private long startTime;

        @Override
        public void initGui() {
            startTime = System.currentTimeMillis();
            openProgress = 0.0F;
        }

        @Override
        public void drawScreen(int mouseX, int mouseY, float partialTicks) {
            ScaledResolution sr = new ScaledResolution(mc);
            int sw = sr.getScaledWidth();
            int sh = sr.getScaledHeight();

            float elapsed = (System.currentTimeMillis() - startTime) / 240.0F;
            openProgress = Math.min(1.0F, elapsed);
            float eased = 1.0F - (float) Math.pow(1.0F - openProgress, 3.0F);

            drawRect(0, 0, sw, sh, 0xB0000000);

            int panelW = (int) (PANEL_W * eased);
            int panelH = (int) (PANEL_H * eased);
            int left = (sw - panelW) / 2;
            int top = (sh - panelH) / 2;

            drawRoundedRect(left, top, left + panelW, top + panelH, 14, 0xF014151A);
            drawRoundedRect(left + 1, top + 1, left + panelW - 1, top + panelH - 1, 13, 0xF0191A20);

            if (openProgress < 0.98F) {
                super.drawScreen(mouseX, mouseY, partialTicks);
                return;
            }

            int orange = 0xFFFF8A32;
            int white = 0xFFF2F2F4;
            int muted = 0xFF92949D;

            // Оранжевая иконка S
            drawRoundedRect(left + 18, top + 17, left + 52, top + 51, 10, orange);
            mc.fontRenderer.drawString("S", left + 29, top + 26, 0xFFFFFFFF, false);

            mc.fontRenderer.drawString("SORA", left + 62, top + 20, white, false);
            mc.fontRenderer.drawString("VISUAL CLIENT", left + 62, top + 33, muted, false);

            String version = "1.12.2";
            mc.fontRenderer.drawString(
                    version,
                    left + panelW - mc.fontRenderer.getStringWidth(version) - 18,
                    top + 27,
                    muted,
                    false
            );

            drawRect(left + 18, top + 62, left + panelW - 18, top + 63, 0xFF303139);

            mc.fontRenderer.drawString("МОДУЛИ", left + 20, top + 76, orange, false);

            drawModuleCard(left + 18, top + 94, left + 174, top + 146,
                    "HUD", "Настройки интерфейса", true, mouseX, mouseY);
            drawModuleCard(left + 184, top + 94, left + panelW - 18, top + 146,
                    "Animations", "Плавность интерфейса", true, mouseX, mouseY);
            drawModuleCard(left + 18, top + 154, left + 174, top + 206,
                    "Theme", "Цветовая тема", false, mouseX, mouseY);
            drawModuleCard(left + 184, top + 154, left + panelW - 18, top + 206,
                    "About", "Информация о Sora", false, mouseX, mouseY);

            String hint = "Правый Shift — закрыть";
            mc.fontRenderer.drawString(
                    hint,
                    left + panelW - mc.fontRenderer.getStringWidth(hint) - 19,
                    top + panelH - 15,
                    muted,
                    false
            );

            super.drawScreen(mouseX, mouseY, partialTicks);
        }

        private void drawModuleCard(int x1, int y1, int x2, int y2,
                                    String title, String subtitle, boolean enabled,
                                    int mouseX, int mouseY) {
            boolean hovered = mouseX >= x1 && mouseX <= x2 && mouseY >= y1 && mouseY <= y2;
            int background = hovered ? 0xFF292A32 : 0xFF22232A;

            drawRoundedRect(x1, y1, x2, y2, 8, background);
            drawRoundedRect(x1 + 10, y1 + 12, x1 + 13, y1 + 38,
                    2, enabled ? 0xFFFF8A32 : 0xFF555762);

            mc.fontRenderer.drawString(
                    title,
                    x1 + 21,
                    y1 + 12,
                    enabled ? 0xFFF4F4F5 : 0xFFB8B9C0,
                    false
            );
            mc.fontRenderer.drawString(subtitle, x1 + 21, y1 + 27, 0xFF898B95, false);

            int switchColor = enabled ? 0xFFFF8A32 : 0xFF4A4B54;
            drawRoundedRect(x2 - 32, y1 + 17, x2 - 13, y1 + 27, 5, switchColor);
            drawCircle(enabled ? x2 - 19 : x2 - 27, y1 + 22, 4, 0xFFFFFFFF);
        }

        @Override
        protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
            super.mouseClicked(mouseX, mouseY, mouseButton);

            int left = (width - PANEL_W) / 2;
            int top = (height - PANEL_H) / 2;

            if (mouseButton != 0) return;

            // Декоративные переключатели: пока только меняют вид, без игровых функций.
            if (inside(mouseX, mouseY, left + 18, top + 94, left + 174, top + 146)) {
                mc.displayGuiScreen(null);
            } else if (inside(mouseX, mouseY, left + 184, top + 94, left + PANEL_W - 18, top + 146)) {
                mc.displayGuiScreen(null);
            }
        }

        private boolean inside(int mx, int my, int x1, int y1, int x2, int y2) {
            return mx >= x1 && mx <= x2 && my >= y1 && my <= y2;
        }

        @Override
        public boolean doesGuiPauseGame() {
            return false;
        }

        @Override
        public void onGuiClosed() {
            super.onGuiClosed();
        }

        private void drawRoundedRect(int x1, int y1, int x2, int y2, int radius, int color) {
            if (x2 <= x1 || y2 <= y1) return;

            int r = Math.max(0, Math.min(radius, Math.min((x2 - x1) / 2, (y2 - y1) / 2)));

            drawRect(x1 + r, y1, x2 - r, y2, color);
            drawRect(x1, y1 + r, x2, y2 - r, color);

            drawCircle(x1 + r, y1 + r, r, color);
            drawCircle(x2 - r, y1 + r, r, color);
            drawCircle(x1 + r, y2 - r, r, color);
            drawCircle(x2 - r, y2 - r, r, color);
        }

        private void drawCircle(int centerX, int centerY, int radius, int color) {
            if (radius <= 0) return;

            float alpha = (color >> 24 & 255) / 255.0F;
            float red = (color >> 16 & 255) / 255.0F;
            float green = (color >> 8 & 255) / 255.0F;
            float blue = (color & 255) / 255.0F;

            GL11.glEnable(GL11.GL_BLEND);
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glColor4f(red, green, blue, alpha);

            GL11.glBegin(GL11.GL_TRIANGLE_FAN);
            GL11.glVertex2f(centerX, centerY);

            for (int i = 0; i <= 24; i++) {
                double angle = Math.PI * 2.0 * i / 24.0;
                GL11.glVertex2d(
                        centerX + Math.cos(angle) * radius,
                        centerY + Math.sin(angle) * radius
                );
            }

            GL11.glEnd();
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            GL11.glDisable(GL11.GL_BLEND);
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        }
    }
}
