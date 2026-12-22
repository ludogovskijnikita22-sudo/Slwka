package sora;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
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

    private static KeyBinding menuKey;

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        menuKey = new KeyBinding(
                "key.sora.menu",
                Keyboard.KEY_RSHIFT,
                "key.categories.sora"
        );
        ClientRegistry.registerKeyBinding(menuKey);
        MinecraftForge.EVENT_BUS.register(this);
    }

    @SubscribeEvent
    public void onKeyInput(InputEvent.KeyInputEvent event) {
        if (menuKey != null && menuKey.isPressed()) {
            Minecraft.getMinecraft().displayGuiScreen(new SoraGui());
        }
    }

    public static class SoraGui extends GuiScreen {
        private static final int WIDTH = 330;
        private static final int HEIGHT = 220;

        private long openedAt;

        @Override
        public void initGui() {
            openedAt = System.currentTimeMillis();
        }

        @Override
        public void drawScreen(int mouseX, int mouseY, float partialTicks) {
            int x = (width - WIDTH) / 2;
            int y = (height - HEIGHT) / 2;

            float progress = Math.min(1.0F, (System.currentTimeMillis() - openedAt) / 220.0F);
            float scale = 0.92F + 0.08F * progress;

            drawDefaultBackground();

            GL11.glPushMatrix();
            GL11.glTranslatef(width / 2.0F, height / 2.0F, 0.0F);
            GL11.glScalef(scale, scale, 1.0F);
            GL11.glTranslatef(-width / 2.0F, -height / 2.0F, 0.0F);

            rounded(x, y, x + WIDTH, y + HEIGHT, 8, 0xF20B111C);
            rounded(x + 1, y + 1, x + WIDTH - 1, y + HEIGHT - 1, 7, 0xF20F1826);

            // Заголовок и оранжевый знак
            rounded(x + 16, y + 15, x + 43, y + 42, 7, 0xFFFF8A32);
            fontRenderer.drawString("S", x + 25, y + 22, 0xFFFFFFFF, false);
            fontRenderer.drawString("SORA", x + 53, y + 17, 0xFFF5F6FA, false);
            fontRenderer.drawString("VISUAL CLIENT", x + 53, y + 30, 0xFF8E9AAC, false);
            fontRenderer.drawString("1.12.2", x + WIDTH - 53, y + 25, 0xFF9AA5B5, false);

            // Тонкая оранжевая линия под шапкой
            rounded(x + 16, y + 52, x + WIDTH - 16, y + 54, 1, 0xFFFF8A32);

            fontRenderer.drawString("CLIENT", x + 18, y + 66, 0xFFFF9B4A, false);

            // Строки модулей — пока визуальные переключатели
            drawModule(x + 16, y + 83, WIDTH - 32, "HUD", "Информация на экране", true, mouseX, mouseY);
            drawModule(x + 16, y + 119, WIDTH - 32, "Animations", "Плавность интерфейса", true, mouseX, mouseY);
            drawModule(x + 16, y + 155, WIDTH - 32, "Theme", "Цвет и оформление", false, mouseX, mouseY);

            fontRenderer.drawString("Правый Shift — закрыть", x + 16, y + HEIGHT - 17, 0xFF788497, false);
            fontRenderer.drawString("SORA", x + WIDTH - 49, y + HEIGHT - 17, 0xFFFF8A32, false);

            GL11.glPopMatrix();
            super.drawScreen(mouseX, mouseY, partialTicks);
        }

        private void drawModule(int x, int y, int w, String title, String description,
                                boolean enabled, int mouseX, int mouseY) {
            boolean hover = mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + 30;
            int bg = hover ? 0xFF202B3A : 0xFF172230;

            rounded(x, y, x + w, y + 30, 5, bg);
            rounded(x + 8, y + 7, x + 10, y + 23, 1,
                    enabled ? 0xFFFF8A32 : 0xFF536174);

            fontRenderer.drawString(title, x + 17, y + 5, 0xFFF0F3F8, false);
            fontRenderer.drawString(description, x + 17, y + 17, 0xFF8997A9, false);

            int sx = x + w - 34;
            int sy = y + 10;
            rounded(sx, sy, sx + 23, sy + 11, 5,
                    enabled ? 0xFFFF8A32 : 0xFF455164);
            circle(enabled ? sx + 17 : sx + 6, sy + 5, 4, 0xFFFFFFFF);
        }

        @Override
        protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
            if (button == 0) {
                int x = (width - WIDTH) / 2 + 16;
                int y = (height - HEIGHT) / 2 + 83;
                int w = WIDTH - 32;

                // Демонстрационное поведение: клик по строке закрывает меню.
                // Здесь можно подключить собственные настройки модулей.
                if (mouseX >= x && mouseX <= x + w
                        && mouseY >= y && mouseY <= y + 102) {
                    return;
                }
            }
            super.mouseClicked(mouseX, mouseY, button);
        }

        @Override
        public boolean doesGuiPauseGame() {
            return false;
        }

        private void rounded(int x1, int y1, int x2, int y2, int radius, int color) {
            if (x2 <= x1 || y2 <= y1) return;

            int r = Math.max(0, Math.min(radius,
                    Math.min((x2 - x1) / 2, (y2 - y1) / 2)));

            drawRect(x1 + r, y1, x2 - r, y2, color);
            drawRect(x1, y1 + r, x2, y2 - r, color);
            circle(x1 + r, y1 + r, r, color);
            circle(x2 - r, y1 + r, r, color);
            circle(x1 + r, y2 - r, r, color);
            circle(x2 - r, y2 - r, r, color);
        }

        private void circle(int cx, int cy, int radius, int color) {
            if (radius <= 0) return;

            float a = (color >>> 24 & 255) / 255.0F;
            float r = (color >>> 16 & 255) / 255.0F;
            float g = (color >>> 8 & 255) / 255.0F;
            float b = (color & 255) / 255.0F;

            GL11.glEnable(GL11.GL_BLEND);
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glColor4f(r, g, b, a);

            GL11.glBegin(GL11.GL_TRIANGLE_FAN);
            GL11.glVertex2f(cx, cy);
            for (int i = 0; i <= 24; i++) {
                double angle = Math.PI * 2.0 * i / 24.0;
                GL11.glVertex2d(
                        cx + Math.cos(angle) * radius,
                        cy + Math.sin(angle) * radius
                );
            }
            GL11.glEnd();

            GL11.glEnable(GL11.GL_TEXTURE_2D);
            GL11.glDisable(GL11.GL_BLEND);
            GL11.glColor4f(1F, 1F, 1F, 1F);
        }
    }
}
