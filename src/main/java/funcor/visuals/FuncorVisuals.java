package funcor.visuals;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.gui.GuiMultiplayer;
import net.minecraft.client.gui.GuiOptions;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiWorldSelection;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.client.event.RenderBlockOverlayEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Random;

@Mod(modid = FuncorVisuals.MODID, name = "FuncorVisuals", version = "1.0",
        clientSideOnly = true, acceptedMinecraftVersions = "[1.12.2]")
public class FuncorVisuals {

    public static final String MODID = "funcorvisuals";
    static final Minecraft mc = Minecraft.getMinecraft();
    static final int ACCENT = 0xFF8C9BFF;

    // ------------------------------------------------------------------
    // Модули
    // ------------------------------------------------------------------

    public enum Category {
        VISUALS("Visuals"), HUD("HUD"), PLAYER("Player");

        final String label;

        Category(String label) {
            this.label = label;
        }
    }

    public static class Module {
        final String name;
        final Category category;
        boolean enabled;

        Module(String name, Category category) {
            this.name = name;
            this.category = category;
        }

        void toggle() {
            enabled = !enabled;
            if (enabled) onEnable(); else onDisable();
        }

        void onEnable() {}
        void onDisable() {}
        void onTick() {}
    }

    static final List<Module> MODULES = new ArrayList<Module>();

    static Module add(Module m) {
        MODULES.add(m);
        return m;
    }

    static Module on(Module m) {
        m.enabled = true;
        return m;
    }

    static List<Module> of(Category c) {
        List<Module> list = new ArrayList<Module>();
        for (Module m : MODULES) {
            if (m.category == c) list.add(m);
        }
        return list;
    }

    // Visuals
    static final Module FULLBRIGHT = add(new Module("Fullbright", Category.VISUALS) {
        float old = 1f;

        @Override void onEnable() {
            old = mc.gameSettings.gammaSetting;
            mc.gameSettings.gammaSetting = 1000f;
        }

        @Override void onDisable() {
            mc.gameSettings.gammaSetting = old;
        }

        @Override void onTick() {
            if (mc.gameSettings.gammaSetting < 1000f) mc.gameSettings.gammaSetting = 1000f;
        }
    });
    static final Module ZOOM = add(new Module("Zoom", Category.VISUALS));
    static final Module NO_FIRE = add(new Module("No Fire Overlay", Category.VISUALS));

    // HUD
    static final Module WATERMARK = add(on(new Module("Watermark", Category.HUD)));
    static final Module FPS = add(on(new Module("FPS", Category.HUD)));
    static final Module COORDS = add(on(new Module("Coordinates", Category.HUD)));
    static final Module ARRAYLIST = add(on(new Module("Module List", Category.HUD)));

    // Player
    static final Module SPRINT = add(new Module("Auto Sprint", Category.PLAYER) {
        @Override void onTick() {
            if (mc.player.moveForward > 0 && !mc.player.isSneaking()
                    && !mc.player.collidedHorizontally
                    && mc.player.getFoodStats().getFoodLevel() > 6) {
                mc.player.setSprinting(true);
            }
        }
    });

    static final KeyBinding GUI_KEY = new KeyBinding("Open menu", Keyboard.KEY_RSHIFT, "FuncorVisuals");
    static final KeyBinding ZOOM_KEY = new KeyBinding("Zoom", Keyboard.KEY_C, "FuncorVisuals");

    static boolean zooming;
    static float savedSensitivity;

    // ------------------------------------------------------------------
    // Инициализация и события
    // ------------------------------------------------------------------

    @Mod.EventHandler
    public void init(FMLInitializationEvent e) {
        ClientRegistry.registerKeyBinding(GUI_KEY);
        ClientRegistry.registerKeyBinding(ZOOM_KEY);
        MinecraftForge.EVENT_BUS.register(this);
    }

    @SubscribeEvent
    public void onGuiOpen(GuiOpenEvent e) {
        if (e.getGui() instanceof GuiMainMenu) {
            e.setGui(new MainMenu());
        }
    }

    @SubscribeEvent
    public void onKey(InputEvent.KeyInputEvent e) {
        if (GUI_KEY.isPressed() && mc.currentScreen == null) {
            mc.displayGuiScreen(new ClickGui());
        }
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;

        boolean z = ZOOM.enabled && mc.player != null && mc.currentScreen == null && ZOOM_KEY.isKeyDown();
        if (z && !zooming) {
            savedSensitivity = mc.gameSettings.mouseSensitivity;
            mc.gameSettings.mouseSensitivity = savedSensitivity * 0.35f;
        } else if (!z && zooming) {
            mc.gameSettings.mouseSensitivity = savedSensitivity;
        }
        zooming = z;

        if (mc.player == null) return;
        for (Module m : MODULES) {
            if (m.enabled) m.onTick();
        }
    }

    @SubscribeEvent
    public void onFov(EntityViewRenderEvent.FOVModifier e) {
        if (zooming) e.setFOV(e.getFOV() / 4f);
    }

    @SubscribeEvent
    public void onOverlay(RenderBlockOverlayEvent e) {
        if (NO_FIRE.enabled && e.getOverlayType() == RenderBlockOverlayEvent.OverlayType.FIRE) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onRender(RenderGameOverlayEvent.Post e) {
        if (e.getType() != RenderGameOverlayEvent.ElementType.TEXT) return;
        if (mc.player == null || mc.gameSettings.showDebugInfo) return;

        FontRenderer fr = mc.fontRenderer;
        int y = 4;

        if (WATERMARK.enabled) {
            fr.drawStringWithShadow("FuncorVisuals", 4, y, ACCENT);
            y += 11;
        }
        if (FPS.enabled) {
            fr.drawStringWithShadow("FPS: " + Minecraft.getDebugFPS(), 4, y, 0xFFFFFFFF);
            y += 11;
        }
        if (COORDS.enabled) {
            String s = String.format(Locale.US, "XYZ: %.1f / %.1f / %.1f",
                    mc.player.posX, mc.player.posY, mc.player.posZ);
            fr.drawStringWithShadow(s, 4, y, 0xFFFFFFFF);
        }
        if (ARRAYLIST.enabled) {
            List<String> names = new ArrayList<String>();
            for (Module m : MODULES) {
                if (m.enabled && m.category != Category.HUD) names.add(m.name);
            }
            Collections.sort(names, (a, b) -> fr.getStringWidth(b) - fr.getStringWidth(a));
            int ry = 4;
            for (String n : names) {
                int w = fr.getStringWidth(n);
                fr.drawStringWithShadow(n, e.getResolution().getScaledWidth() - w - 4, ry, ACCENT);
                ry += 10;
            }
        }
    }

    // ------------------------------------------------------------------
    // ClickGUI
    // ------------------------------------------------------------------

    public static class ClickGui extends GuiScreen {
        static final int W = 110, HEAD = 18, ROW = 15, GAP = 12, TOP = 30;

        @Override
        public void drawScreen(int mx, int my, float pt) {
            drawRect(0, 0, width, height, 0x77000000);
            Category[] cats = Category.values();
            int x = (width - (cats.length * W + (cats.length - 1) * GAP)) / 2;

            for (Category c : cats) {
                List<Module> ms = of(c);
                int h = HEAD + ms.size() * ROW + 6;
                drawRect(x, TOP, x + W, TOP + h, 0xEE0F1224);
                drawCenteredString(fontRenderer, c.label, x + W / 2, TOP + 5, 0xFFFFFFFF);

                int ry = TOP + HEAD;
                for (Module m : ms) {
                    boolean hover = mx >= x + 4 && mx <= x + W - 4 && my >= ry && my < ry + ROW - 1;
                    if (m.enabled) {
                        drawRect(x + 4, ry, x + W - 4, ry + ROW - 1, 0xFF2B3160);
                    } else if (hover) {
                        drawRect(x + 4, ry, x + W - 4, ry + ROW - 1, 0xFF1A1E3A);
                    }
                    drawString(fontRenderer, m.name, x + 9, ry + 3, m.enabled ? 0xFFFFFFFF : 0xFFA0A4B8);
                    ry += ROW;
                }
                x += W + GAP;
            }
            super.drawScreen(mx, my, pt);
        }

        @Override
        protected void mouseClicked(int mx, int my, int button) throws IOException {
            super.mouseClicked(mx, my, button);
            if (button != 0) return;

            Category[] cats = Category.values();
            int x = (width - (cats.length * W + (cats.length - 1) * GAP)) / 2;
            for (Category c : cats) {
                int ry = TOP + HEAD;
                for (Module m : of(c)) {
                    if (mx >= x + 4 && mx <= x + W - 4 && my >= ry && my < ry + ROW - 1) {
                        m.toggle();
                        return;
                    }
                    ry += ROW;
                }
                x += W + GAP;
            }
        }

        @Override
        protected void keyTyped(char c, int key) throws IOException {
            if (key == Keyboard.KEY_RSHIFT) {
                mc.displayGuiScreen(null);
            } else {
                super.keyTyped(c, key);
            }
        }

        @Override
        public boolean doesGuiPauseGame() {
            return false;
        }
    }

    // ------------------------------------------------------------------
    // Главное меню
    // ------------------------------------------------------------------

    public static class MainMenu extends GuiScreen {

        @Override
        public void initGui() {
            buttonList.clear();
            int bx = width / 2 - 60;
            int by = height / 2 + 5;
            buttonList.add(new FlatButton(0, bx, by, 120, 20, "singleplayer"));
            buttonList.add(new FlatButton(1, bx, by + 25, 120, 20, "multiplayer"));
            buttonList.add(new FlatButton(2, bx, by + 50, 120, 20, "options"));
            buttonList.add(new FlatButton(3, bx, by + 75, 120, 20, "exit"));
        }

        @Override
        protected void actionPerformed(GuiButton b) throws IOException {
            switch (b.id) {
                case 0: mc.displayGuiScreen(new GuiWorldSelection(this)); break;
                case 1: mc.displayGuiScreen(new GuiMultiplayer(this)); break;
                case 2: mc.displayGuiScreen(new GuiOptions(this, mc.gameSettings)); break;
                case 3: mc.shutdown(); break;
                default: break;
            }
        }

        @Override
        public void drawScreen(int mx, int my, float pt) {
            drawGradientRect(0, 0, width, height, 0xFF040509, 0xFF1A1C26);

            // Звёздное небо (случайные точки, слегка мерцают)
            Random r = new Random(1337);
            long t = Minecraft.getSystemTime();
            for (int i = 0; i < 220; i++) {
                int sx = r.nextInt(Math.max(width, 1));
                int sy = r.nextInt(Math.max(height, 1));
                int base = 70 + r.nextInt(150);
                int tw = (int) (Math.sin(t / 600.0 + i) * 35);
                int v = Math.max(0, Math.min(255, base + tw));
                int col = 0xFF000000 | (v << 16) | (v << 8) | v;
                drawRect(sx, sy, sx + 1, sy + 1, col);
            }

            GlStateManager.pushMatrix();
            GlStateManager.scale(2f, 2f, 1f);
            drawCenteredString(fontRenderer, "FuncorVisuals", width / 4, (height / 2 - 50) / 2, 0xFFFFFFFF);
            GlStateManager.popMatrix();

            super.drawScreen(mx, my, pt);
        }

        @Override
        public boolean doesGuiPauseGame() {
            return false;
        }
    }

    static class FlatButton extends GuiButton {
        FlatButton(int id, int x, int y, int w, int h, String text) {
            super(id, x, y, w, h, text);
        }

        @Override
        public void drawButton(Minecraft mc, int mouseX, int mouseY, float partialTicks) {
            if (!visible) return;
            hovered = mouseX >= x && mouseY >= y && mouseX < x + width && mouseY < y + height;
            int col = hovered ? 0xFFFFFFFF : 0xFF8A8F9C;
            drawRect(x, y, x + width, y + height, hovered ? 0x55FFFFFF : 0x33000000);
            drawRect(x, y, x + width, y + 1, col);
            drawRect(x, y + height - 1, x + width, y + height, col);
            drawRect(x, y, x + 1, y + height, col);
            drawRect(x + width - 1, y, x + width, y + height, col);
            drawCenteredString(mc.fontRenderer, displayString, x + width / 2, y + (height - 8) / 2, col);
        }
    }
}
