package funcor.visuals;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.gui.GuiMultiplayer;
import net.minecraft.client.gui.GuiOptions;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiWorldSelection;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;

import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

@Mod(modid = FuncorVisuals.MODID, name = "FuncorVisuals", version = "1.0",
        clientSideOnly = true, acceptedMinecraftVersions = "[1.12.2]")
public class FuncorVisuals {

    public static final String MODID = "funcorvisuals";
    static final Minecraft mc = Minecraft.getMinecraft();

    // ------------------------------------------------------------------
    // Модули (рабочий только Auto Sprint, остальные - просто оформление)
    // ------------------------------------------------------------------

    public enum Category {
        COMBAT("Combat"), MOVEMENT("Movement"), VISUALS("Visuals"),
        PLAYER("Player"), MISC("Miscellaneous");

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
        }

        void onTick() {}
    }

    static final List<Module> MODULES = new ArrayList<Module>();

    static Module add(Module m) {
        MODULES.add(m);
        return m;
    }

    static void cat(Category c, String... names) {
        for (String n : names) add(new Module(n, c));
    }

    static List<Module> of(Category c) {
        List<Module> list = new ArrayList<Module>();
        for (Module m : MODULES) {
            if (m.category == c) list.add(m);
        }
        return list;
    }

    static {
        cat(Category.COMBAT, "Anti Bot", "Attack Aura", "Auto Explosion", "Auto Swap", "Auto Totem",
                "Fast Bow", "Hit Boxes", "No Friend Damage", "No Player Trace", "No Server Desync",
                "No Velocity", "Trigger Bot");

        cat(Category.MOVEMENT, "Air Jump", "Auto Jump");
        add(new Module("Auto Sprint", Category.MOVEMENT) {
            @Override void onTick() {
                if (mc.player.moveForward > 0 && !mc.player.isSneaking()
                        && !mc.player.collidedHorizontally
                        && mc.player.getFoodStats().getFoodLevel() > 6) {
                    mc.player.setSprinting(true);
                }
            }
        });
        cat(Category.MOVEMENT, "Dragon Flight", "Elytra Flight", "Flight", "Free Camera", "Gui Move",
                "No Jump Delay", "No Push", "No Slow", "Phase", "Speed");

        cat(Category.VISUALS, "Pearl Prediction", "Removals", "See Invisibles", "Shulker Preview",
                "Sword Animations", "Tags", "Third Person", "Tracers", "Trails", "View Model");

        cat(Category.PLAYER, "Anti AFK", "Auto Armor", "Auto Eat", "Auto Eat GApple", "Auto Fish",
                "Auto Myst", "Auto Potion", "Auto Respawn", "Auto Tool", "Blink", "Chest Stealer",
                "Click Pearl");

        cat(Category.MISC, "Auto Trade", "Auto Transfer", "Click Friend", "Discord Activity",
                "Elytra Helper", "Exp Bottle Filling", "Funtime Helper", "Inventory Plus",
                "Leave Tracker", "Multi Actions", "Name Protect", "Open Walls", "Really World Helper");
    }

    static final KeyBinding GUI_KEY = new KeyBinding("Open menu", Keyboard.KEY_RSHIFT, "FuncorVisuals");

    // ------------------------------------------------------------------
    // Инициализация и события
    // ------------------------------------------------------------------

    @Mod.EventHandler
    public void init(FMLInitializationEvent e) {
        ClientRegistry.registerKeyBinding(GUI_KEY);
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
        if (e.phase != TickEvent.Phase.END || mc.player == null) return;
        for (Module m : MODULES) {
            if (m.enabled) m.onTick();
        }
    }

    // ------------------------------------------------------------------
    // Гладкий шрифт (через java.awt). Если AWT недоступен - обычный шрифт игры.
    // ------------------------------------------------------------------

    static final int UI = 0, TITLE = 1, BIG = 2;
    static final SmoothFont[] FONTS = new SmoothFont[3];
    static boolean fontsTried;

    static void initFonts() {
        if (fontsTried) return;
        fontsTried = true;
        try {
            FONTS[UI] = new SmoothFont(10, 0);     // 0 = PLAIN
            FONTS[TITLE] = new SmoothFont(13, 1);  // 1 = BOLD
            FONTS[BIG] = new SmoothFont(28, 1);
        } catch (Throwable t) {
            FONTS[UI] = FONTS[TITLE] = FONTS[BIG] = null;
        }
    }

    static void text(int f, String s, int x, int cy, int color) {
        initFonts();
        if (FONTS[f] != null) FONTS[f].draw(s, x, cy, color);
        else mc.fontRenderer.drawString(s, x, cy - 4, color);
    }

    static void textC(int f, String s, int cx, int cy, int color) {
        initFonts();
        if (FONTS[f] != null) {
            FONTS[f].draw(s, cx - FONTS[f].width(s) / 2, cy, color);
        } else {
            mc.fontRenderer.drawString(s, cx - mc.fontRenderer.getStringWidth(s) / 2, cy - 4, color);
        }
    }

    static class SmoothFont {
        static final int SS = 2; // рисуем в 2 раза крупнее и сжимаем - получается гладко

        final java.awt.Font font;
        boolean ok = true;
        int counter;
        final Map<String, Tex> cache = new HashMap<String, Tex>();

        static class Tex {
            final ResourceLocation loc;
            final int w, h;

            Tex(ResourceLocation loc, int w, int h) {
                this.loc = loc;
                this.w = w;
                this.h = h;
            }
        }

        SmoothFont(int size, int style) {
            font = new java.awt.Font("SansSerif", style, size * SS);
        }

        Tex get(String s) {
            Tex t = cache.get(s);
            if (t != null || !ok) return t;
            try {
                BufferedImage m = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
                Graphics2D g = m.createGraphics();
                g.setFont(font);
                FontMetrics fm = g.getFontMetrics();
                int w = Math.max(1, fm.stringWidth(s)) + 4;
                int h = fm.getHeight() + 4;
                int asc = fm.getAscent();
                g.dispose();
                w += w & 1;
                h += h & 1;

                BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
                Graphics2D g2 = img.createGraphics();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
                g2.setFont(font);
                g2.setColor(Color.WHITE);
                g2.drawString(s, 2, 2 + asc);
                g2.dispose();

                DynamicTexture dt = new DynamicTexture(img);
                ResourceLocation loc = mc.getTextureManager().getDynamicTextureLocation("fvfont" + (counter++), dt);
                GlStateManager.bindTexture(dt.getGlTextureId());
                GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
                GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);

                t = new Tex(loc, w, h);
                cache.put(s, t);
                return t;
            } catch (Throwable ex) {
                ok = false;
                return null;
            }
        }

        int width(String s) {
            Tex t = get(s);
            if (t == null) return mc.fontRenderer.getStringWidth(s);
            return (t.w - 4) / SS;
        }

        void draw(String s, int x, int cy, int color) {
            Tex t = get(s);
            if (t == null) {
                mc.fontRenderer.drawString(s, x, cy - 4, color);
                return;
            }
            int dw = t.w / SS, dh = t.h / SS;
            float a = ((color >> 24) & 255) / 255f;
            float r = ((color >> 16) & 255) / 255f;
            float g = ((color >> 8) & 255) / 255f;
            float b = (color & 255) / 255f;

            GlStateManager.enableTexture2D();
            GlStateManager.enableBlend();
            GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
            GlStateManager.color(r, g, b, a);
            mc.getTextureManager().bindTexture(t.loc);
            Gui.drawScaledCustomSizeModalRect(x - 1, cy - dh / 2, 0, 0, t.w, t.h, dw, dh, t.w, t.h);
            GlStateManager.color(1f, 1f, 1f, 1f);
        }
    }

    // Прямоугольник со скруглёнными углами
    static void rrect(int x1, int y1, int x2, int y2, int r, int color) {
        Gui.drawRect(x1, y1 + r, x2, y2 - r, color);
        for (int i = 0; i < r; i++) {
            double d = r - i - 0.5;
            int inset = (int) Math.round(r - Math.sqrt(r * r - d * d));
            Gui.drawRect(x1 + inset, y1 + i, x2 - inset, y1 + i + 1, color);
            Gui.drawRect(x1 + inset, y2 - i - 1, x2 - inset, y2 - i, color);
        }
    }

    // ------------------------------------------------------------------
    // ClickGUI (5 колонок)
    // ------------------------------------------------------------------

    public static class ClickGui extends GuiScreen {
        static final int HEAD = 22, ROW = 14, GAP = 8, TOP = 20;

        int panelW() {
            return Math.max(60, Math.min(104, (width - 24 - 4 * GAP) / 5));
        }

        int startX() {
            return (width - (5 * panelW() + 4 * GAP)) / 2;
        }

        @Override
        public void drawScreen(int mx, int my, float pt) {
            Gui.drawRect(0, 0, width, height, 0x66000000);
            int pw = panelW();
            int x = startX();

            for (Category c : Category.values()) {
                List<Module> ms = of(c);
                int h = HEAD + ms.size() * ROW + 6;
                rrect(x, TOP, x + pw, TOP + h, 5, 0xF2121526);
                textC(TITLE, c.label, x + pw / 2, TOP + HEAD / 2 + 1, 0xFFFFFFFF);

                int ry = TOP + HEAD;
                for (Module m : ms) {
                    boolean hover = mx >= x + 4 && mx <= x + pw - 4 && my >= ry && my < ry + ROW - 1;
                    if (m.enabled) {
                        rrect(x + 4, ry, x + pw - 4, ry + ROW - 1, 3, 0xFF2A3060);
                    } else if (hover) {
                        rrect(x + 4, ry, x + pw - 4, ry + ROW - 1, 3, 0xFF1A1E3C);
                    }
                    text(UI, m.name, x + 9, ry + (ROW - 1) / 2, m.enabled ? 0xFFFFFFFF : 0xFFC9CCDD);
                    ry += ROW;
                }
                x += pw + GAP;
            }

            // Поле поиска (только оформление)
            int sw = 130, sh = 16;
            int sx = (width - sw) / 2, sy = height - 28;
            rrect(sx, sy, sx + sw, sy + sh, 5, 0xF2121526);
            text(UI, "Поиск", sx + 8, sy + sh / 2, 0xFF8A8FA8);

            super.drawScreen(mx, my, pt);
        }

        @Override
        protected void mouseClicked(int mx, int my, int button) throws IOException {
            super.mouseClicked(mx, my, button);
            if (button != 0) return;

            int pw = panelW();
            int x = startX();
            for (Category c : Category.values()) {
                int ry = TOP + HEAD;
                for (Module m : of(c)) {
                    if (mx >= x + 4 && mx <= x + pw - 4 && my >= ry && my < ry + ROW - 1) {
                        m.toggle();
                        return;
                    }
                    ry += ROW;
                }
                x += pw + GAP;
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

            Random r = new Random(1337);
            long t = Minecraft.getSystemTime();
            for (int i = 0; i < 220; i++) {
                int sx = r.nextInt(Math.max(width, 1));
                int sy = r.nextInt(Math.max(height, 1));
                int base = 70 + r.nextInt(150);
                int tw = (int) (Math.sin(t / 600.0 + i) * 35);
                int v = Math.max(0, Math.min(255, base + tw));
                Gui.drawRect(sx, sy, sx + 1, sy + 1, 0xFF000000 | (v << 16) | (v << 8) | v);
            }

            textC(BIG, "FuncorVisuals", width / 2, height / 2 - 40, 0xFFFFFFFF);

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
            int border = hovered ? 0xFFFFFFFF : 0xFF8A8F9C;
            rrect(x, y, x + width, y + height, 4, border);
            rrect(x + 1, y + 1, x + width - 1, y + height - 1, 3, hovered ? 0xFF1E202D : 0xFF0B0C12);
            textC(UI, displayString, x + width / 2, y + height / 2, border);
        }
    }
}
