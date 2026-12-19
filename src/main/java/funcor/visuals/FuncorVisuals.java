package funcor.visuals;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.gui.GuiMultiplayer;
import net.minecraft.client.gui.GuiOptions;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiWorldSelection;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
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
import org.lwjgl.input.Mouse;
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
    // Модули (рабочий только Auto Sprint, остальные - оформление)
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

    // у этих пунктов справа рисуем три точки (как на образце)
    static final String DOTS = "|Attack Aura|Auto Explosion|Auto Swap|Auto Totem|Fast Bow|Hit Boxes|No Velocity|Trigger Bot"
            + "|Auto Jump|Auto Sprint|Elytra Flight|Flight|Free Camera|No Slow|Speed"
            + "|Pearl Prediction|Removals|Tags|Third Person|Tracers|Trails|View Model"
            + "|Auto Armor|Auto Eat|Auto Eat GApple|Auto Fish|Auto Potion|Auto Respawn|Auto Tool|Blink|Chest Stealer"
            + "|Click Friend|Elytra Helper|Exp Bottle Filling|Funtime Helper|Multi Actions|";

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
    // События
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
    // Рисование в РЕАЛЬНЫХ пикселях экрана (без крупной сетки игры),
    // поэтому углы и текст получаются гладкими.
    // ------------------------------------------------------------------

    static int sf = 1; // масштаб интерфейса игры

    static void updateScale() {
        sf = Math.max(1, new ScaledResolution(mc).getScaleFactor());
    }

    static void rawBegin() {
        GlStateManager.pushMatrix();
        GlStateManager.scale(1f / sf, 1f / sf, 1f);
    }

    static void rawEnd() {
        GlStateManager.popMatrix();
    }

    // Скруглённый прямоугольник (с лёгким сглаживанием краёв)
    static void rrect(float x1, float y1, float x2, float y2, float r, int color) {
        r = Math.min(r, Math.min(x2 - x1, y2 - y1) / 2f);
        fan(x1, y1, x2, y2, r, color);
        int fa = ((color >>> 24) & 255) * 2 / 5;
        if (fa > 0) {
            fan(x1 - 0.6f, y1 - 0.6f, x2 + 0.6f, y2 + 0.6f, r + 0.6f, (fa << 24) | (color & 0xFFFFFF));
        }
    }

    static void fan(float x1, float y1, float x2, float y2, float r, int color) {
        float a = ((color >>> 24) & 255) / 255f;
        float rr = ((color >> 16) & 255) / 255f;
        float gg = ((color >> 8) & 255) / 255f;
        float bb = (color & 255) / 255f;

        GlStateManager.disableTexture2D();
        GlStateManager.disableCull();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
        GlStateManager.color(rr, gg, bb, a);

        Tessellator ts = Tessellator.getInstance();
        BufferBuilder b = ts.getBuffer();
        b.begin(GL11.GL_TRIANGLE_FAN, DefaultVertexFormats.POSITION);
        b.pos((x1 + x2) / 2f, (y1 + y2) / 2f, 0).endVertex();

        int seg = 10;
        float[][] corners = {
                {x2 - r, y1 + r, -90f}, {x2 - r, y2 - r, 0f}, {x1 + r, y2 - r, 90f}, {x1 + r, y1 + r, 180f}
        };
        for (float[] k : corners) {
            for (int i = 0; i <= seg; i++) {
                double ang = Math.toRadians(k[2] + 90.0 * i / seg);
                b.pos(k[0] + r * Math.cos(ang), k[1] + r * Math.sin(ang), 0).endVertex();
            }
        }
        b.pos(x2 - r, y1, 0).endVertex();
        ts.draw();

        GlStateManager.color(1f, 1f, 1f, 1f);
        GlStateManager.enableTexture2D();
    }

    // ------------------------------------------------------------------
    // Гладкий шрифт (java.awt). Если AWT недоступен - обычный шрифт игры.
    // ------------------------------------------------------------------

    static final Map<String, SmoothFont> FONTS = new HashMap<String, SmoothFont>();
    static boolean awtBroken;

    static SmoothFont font(int px, int style) {
        if (awtBroken) return null;
        String key = px + "_" + style;
        SmoothFont f = FONTS.get(key);
        if (f == null) {
            try {
                f = new SmoothFont(px, style);
                FONTS.put(key, f);
            } catch (Throwable t) {
                awtBroken = true;
                return null;
            }
        }
        return f;
    }

    // Текст: x - левый край, cy - вертикальный центр (в пикселях экрана)
    static void rtext(int px, int style, String s, int x, int cy, int color) {
        SmoothFont f = font(px, style);
        if (f != null && f.draw(s, x, cy, color)) return;
        float sc = px / 9f;
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, cy - 4f * sc, 0);
        GlStateManager.scale(sc, sc, 1f);
        mc.fontRenderer.drawString(s, 0, 0, color);
        GlStateManager.popMatrix();
    }

    static int rtextW(int px, int style, String s) {
        SmoothFont f = font(px, style);
        if (f != null) {
            int w = f.width(s);
            if (w >= 0) return w;
        }
        return (int) (mc.fontRenderer.getStringWidth(s) * px / 9f);
    }

    static void rtextC(int px, int style, String s, int cx, int cy, int color) {
        rtext(px, style, s, cx - rtextW(px, style, s) / 2, cy, color);
    }

    static int fontCounter;

    static class SmoothFont {
        static final int PAD = 2;

        final java.awt.Font font;
        final int px;
        boolean ok = true;
        final Map<String, Tex> cache = new HashMap<String, Tex>();

        static class Tex {
            final ResourceLocation loc;
            final int w, h, asc;

            Tex(ResourceLocation loc, int w, int h, int asc) {
                this.loc = loc;
                this.w = w;
                this.h = h;
                this.asc = asc;
            }
        }

        SmoothFont(int px, int style) {
            this.px = px;
            this.font = new java.awt.Font("SansSerif", style, px);
        }

        Tex get(String s) {
            Tex t = cache.get(s);
            if (t != null || !ok) return t;
            try {
                BufferedImage m = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
                Graphics2D g = m.createGraphics();
                g.setFont(font);
                FontMetrics fm = g.getFontMetrics();
                int w = Math.max(1, fm.stringWidth(s)) + PAD * 2;
                int h = fm.getHeight() + PAD * 2;
                int asc = fm.getAscent();
                g.dispose();

                BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
                Graphics2D g2 = img.createGraphics();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
                g2.setFont(font);
                g2.setColor(Color.WHITE);
                g2.drawString(s, PAD, PAD + asc);
                g2.dispose();

                DynamicTexture dt = new DynamicTexture(img);
                ResourceLocation loc = mc.getTextureManager().getDynamicTextureLocation("fvfont" + (fontCounter++), dt);
                GlStateManager.bindTexture(dt.getGlTextureId());
                GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
                GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);

                t = new Tex(loc, w, h, asc);
                cache.put(s, t);
                return t;
            } catch (Throwable ex) {
                ok = false;
                return null;
            }
        }

        int width(String s) {
            Tex t = get(s);
            return t == null ? -1 : t.w - PAD * 2;
        }

        boolean draw(String s, int x, int cy, int color) {
            Tex t = get(s);
            if (t == null) return false;

            float a = ((color >>> 24) & 255) / 255f;
            float r = ((color >> 16) & 255) / 255f;
            float g = ((color >> 8) & 255) / 255f;
            float b = (color & 255) / 255f;

            GlStateManager.enableTexture2D();
            GlStateManager.enableBlend();
            GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
            GlStateManager.color(r, g, b, a);
            mc.getTextureManager().bindTexture(t.loc);

            // середина заглавных букв попадает ровно на cy
            int top = cy + Math.round(0.36f * px) - PAD - t.asc;
            Gui.drawScaledCustomSizeModalRect(x - PAD, top, 0, 0, t.w, t.h, t.w, t.h, t.w, t.h);
            GlStateManager.color(1f, 1f, 1f, 1f);
            return true;
        }
    }

    // ------------------------------------------------------------------
    // ClickGUI. Размеры взяты с образца (кадр 792x387) и масштабируются
    // под ваш экран.
    // ------------------------------------------------------------------

    public static class ClickGui extends GuiScreen {
        // размеры образца
        static final float PANEL_W = 140, GAP = 9, HEAD = 29, ROW = 24, BOTTOM = 9;
        static final float SEARCH_W = 143, SEARCH_H = 28;

        float s, pw, gap, x0, top;
        int uiPx, titlePx;

        void compute() {
            float W = mc.displayWidth, H = mc.displayHeight;
            s = Math.min(W / 792f, H / 387f);
            pw = PANEL_W * s;
            gap = GAP * s;
            x0 = (W - (5 * pw + 4 * gap)) / 2f;
            float tallest = HEAD + 13 * ROW + BOTTOM;
            float block = tallest + 14 + SEARCH_H;
            top = Math.max(8 * s, (H - block * s) / 2f);
            uiPx = Math.round(10f * s);
            titlePx = Math.round(12.5f * s);
        }

        @Override
        public void drawScreen(int mxGui, int myGui, float pt) {
            updateScale();
            compute();
            int mx = Mouse.getX();
            int my = mc.displayHeight - Mouse.getY() - 1;

            rawBegin();
            float x = x0;
            for (Category c : Category.values()) {
                List<Module> ms = of(c);
                float h = (HEAD + ms.size() * ROW + BOTTOM) * s;
                rrect(x, top, x + pw, top + h, 8 * s, 0xF2111329);
                rtextC(titlePx, 0, c.label, Math.round(x + pw / 2f), Math.round(top + 14 * s), 0xFFFFFFFF);

                int i = 0;
                for (Module m : ms) {
                    float cy = top + (HEAD + i * ROW + 12) * s;
                    float ry1 = cy - 10 * s, ry2 = cy + 10 * s;
                    boolean hover = mx >= x && mx <= x + pw && my >= ry1 && my <= ry2;
                    if (m.enabled) {
                        rrect(x + 8 * s, ry1, x + pw - 8 * s, ry2, 4 * s, 0xFF1F2349);
                    } else if (hover) {
                        rrect(x + 8 * s, ry1, x + pw - 8 * s, ry2, 4 * s, 0xFF171A38);
                    }
                    rtext(uiPx, 0, m.name, Math.round(x + 16 * s), Math.round(cy),
                            m.enabled ? 0xFFFFFFFF : 0xFFDADDEB);

                    if (DOTS.contains("|" + m.name + "|")) {
                        float d = 2.2f * s;
                        for (int k = 0; k < 3; k++) {
                            float dx = x + pw - 26 * s + k * 4.6f * s;
                            rrect(dx, cy - d / 2f, dx + d, cy + d / 2f, d / 2f, 0xFFA3A8C0);
                        }
                    }
                    i++;
                }
                x += pw + gap;
            }

            // Поле поиска (только оформление)
            float sw = SEARCH_W * s, sh = SEARCH_H * s;
            float sx = (mc.displayWidth - sw) / 2f;
            float sy = top + (HEAD + 13 * ROW + BOTTOM + 14) * s;
            rrect(sx, sy, sx + sw, sy + sh, 7 * s, 0xF2111329);
            rtext(uiPx, 0, "Поиск", Math.round(sx + 8 * s), Math.round(sy + sh / 2f), 0xFF9096AD);
            rawEnd();
        }

        @Override
        protected void mouseClicked(int mxGui, int myGui, int button) throws IOException {
            super.mouseClicked(mxGui, myGui, button);
            if (button != 0) return;

            updateScale();
            compute();
            int mx = Mouse.getEventX();
            int my = mc.displayHeight - Mouse.getEventY() - 1;

            float x = x0;
            for (Category c : Category.values()) {
                int i = 0;
                for (Module m : of(c)) {
                    float cy = top + (HEAD + i * ROW + 12) * s;
                    if (mx >= x && mx <= x + pw && my >= cy - 10 * s && my <= cy + 10 * s) {
                        m.toggle();
                        return;
                    }
                    i++;
                }
                x += pw + gap;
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
            updateScale();
            int W = mc.displayWidth, H = mc.displayHeight;

            rawBegin();
            drawGradientRect(0, 0, W, H, 0xFF040509, 0xFF1A1C26);

            Random r = new Random(1337);
            long t = Minecraft.getSystemTime();
            int star = Math.max(2, sf);
            for (int i = 0; i < 260; i++) {
                int sx = r.nextInt(Math.max(W, 1));
                int sy = r.nextInt(Math.max(H, 1));
                int base = 70 + r.nextInt(150);
                int tw = (int) (Math.sin(t / 600.0 + i) * 35);
                int v = Math.max(0, Math.min(255, base + tw));
                Gui.drawRect(sx, sy, sx + star, sy + star, 0xFF000000 | (v << 16) | (v << 8) | v);
            }
            rtextC(Math.round(22f * sf), 1, "FuncorVisuals", W / 2, Math.round(H / 2f - 40f * sf), 0xFFFFFFFF);
            rawEnd();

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
            updateScale();
            hovered = mouseX >= x && mouseY >= y && mouseX < x + width && mouseY < y + height;

            float x1 = x * sf, y1 = y * sf, x2 = (x + width) * sf, y2 = (y + height) * sf;
            float th = Math.max(1.5f, sf * 0.5f);
            int border = hovered ? 0xFFFFFFFF : 0xFF8A8F9C;

            rawBegin();
            rrect(x1, y1, x2, y2, 4 * sf, border);
            rrect(x1 + th, y1 + th, x2 - th, y2 - th, 4 * sf - th, hovered ? 0xFF1E202D : 0xFF0B0C12);
            rtextC(Math.round(8.5f * sf), 0, displayString, Math.round((x1 + x2) / 2f), Math.round((y1 + y2) / 2f), border);
            rawEnd();
        }
    }
}
