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
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerList;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.util.ChatAllowedCharacters;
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
import java.util.Locale;
import java.util.Map;
import java.util.Random;

@Mod(modid = FuncorVisuals.MODID, name = "FuncorVisuals", version = "1.0",
        clientSideOnly = true, acceptedMinecraftVersions = "[1.12.2]")
public class FuncorVisuals {

    public static final String MODID = "funcorvisuals";
    static final Minecraft mc = Minecraft.getMinecraft();

    static final int ACCENT = 0xFF8C9BFF;
    static final String SERVER_NAME = "FunCore";
    static final String SERVER_IP = "f1.rustix.me:30487";

    // ------------------------------------------------------------------
    // Модули — остался только Auto Sprint
    // ------------------------------------------------------------------

    public enum Category {
        COMBAT("Combat"), MOVEMENT("Movement"), VISUALS("Visuals"),
        PLAYER("Player"), MISC("Misc");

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

    static final Module SPRINT = add(new Module("Auto Sprint", Category.MOVEMENT) {
        @Override void onTick() {
            if (mc.player.moveForward > 0 && !mc.player.isSneaking()
                    && !mc.player.collidedHorizontally
                    && mc.player.getFoodStats().getFoodLevel() > 6) {
                mc.player.setSprinting(true);
            }
        }
    });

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
            addServer();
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
        if (mc.player == null || mc.world == null) return;
        for (Module m : MODULES) {
            if (m.enabled) m.onTick();
        }
    }

    static boolean serverChecked;

    static void addServer() {
        if (serverChecked) return;
        serverChecked = true;
        try {
            ServerList list = new ServerList(mc);
            list.loadServerList();
            for (int i = 0; i < list.countServers(); i++) {
                if (SERVER_IP.equalsIgnoreCase(list.getServerData(i).serverIP)) return;
            }
            list.addServerData(new ServerData(SERVER_NAME, SERVER_IP, false));
            for (int i = list.countServers() - 1; i > 0; i--) {
                list.swapServers(i, i - 1);
            }
            list.saveServerList();
        } catch (Throwable t) {
        }
    }

    // ------------------------------------------------------------------
    // Рисование в реальных пикселях экрана
    // ------------------------------------------------------------------

    static int sf = 1;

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

    static void solid(float x1, float y1, float x2, float y2, int color) {
        float a = ((color >>> 24) & 255) / 255f;
        float r = ((color >> 16) & 255) / 255f;
        float g = ((color >> 8) & 255) / 255f;
        float b = (color & 255) / 255f;

        GlStateManager.disableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
        GlStateManager.color(r, g, b, a);

        Tessellator ts = Tessellator.getInstance();
        BufferBuilder bb = ts.getBuffer();
        bb.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION);
        bb.pos(x1, y1, 0).endVertex();
        bb.pos(x1, y2, 0).endVertex();
        bb.pos(x2, y2, 0).endVertex();
        bb.pos(x2, y1, 0).endVertex();
        ts.draw();

        GlStateManager.color(1f, 1f, 1f, 1f);
        GlStateManager.enableTexture2D();
    }

    static int withAlpha(int color, float a) {
        int al = Math.round(Math.max(0f, Math.min(1f, a)) * 255f);
        return (al << 24) | (color & 0xFFFFFF);
    }

    static int lerpColor(int a, int b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int aa = (a >>> 24) & 255, ra = (a >> 16) & 255, ga = (a >> 8) & 255, ba = a & 255;
        int ab = (b >>> 24) & 255, rb = (b >> 16) & 255, gb = (b >> 8) & 255, bb = b & 255;
        int al = Math.round(aa + (ab - aa) * t);
        int rr = Math.round(ra + (rb - ra) * t);
        int gg = Math.round(ga + (gb - ga) * t);
        int bl = Math.round(ba + (bb - ba) * t);
        return (al << 24) | (rr << 16) | (gg << 8) | bl;
    }

    // ------------------------------------------------------------------
    // Гладкий шрифт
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

    static void vanillaText(int px, String s, int x, int cy, int color) {
        float sc = px / 9f;
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, cy - 4f * sc, 0);
        GlStateManager.scale(sc, sc, 1f);
        mc.fontRenderer.drawString(s, 0, 0, color);
        GlStateManager.popMatrix();
    }

    static void rtext(int px, int style, String s, int x, int cy, int color) {
        SmoothFont f = font(px, style);
        if (f != null && f.draw(s, x, cy, color)) return;
        vanillaText(px, s, x, cy, color);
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

    static void rtextDyn(int px, int style, String s, int x, int cy, int color) {
        SmoothFont f = font(px, style);
        if (f != null && f.drawDyn(s, x, cy, color)) return;
        vanillaText(px, s, x, cy, color);
    }

    static int rtextDynW(int px, int style, String s) {
        SmoothFont f = font(px, style);
        if (f != null) {
            int w = f.dynWidth(s);
            if (w >= 0) return w;
        }
        return (int) (mc.fontRenderer.getStringWidth(s) * px / 9f);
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
            final int w, h, asc, adv;

            Tex(ResourceLocation loc, int w, int h, int asc, int adv) {
                this.loc = loc;
                this.w = w;
                this.h = h;
                this.asc = asc;
                this.adv = adv;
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
                int adv = fm.stringWidth(s);
                int w = Math.max(1, adv) + PAD * 2;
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

                t = new Tex(loc, w, h, asc, adv);
                cache.put(s, t);
                return t;
            } catch (Throwable ex) {
                ok = false;
                return null;
            }
        }

        int width(String s) {
            Tex t = get(s);
            return t == null ? -1 : t.adv;
        }

        int dynWidth(String s) {
            int w = 0;
            for (int i = 0; i < s.length(); i++) {
                Tex t = get(s.substring(i, i + 1));
                if (t == null) return -1;
                w += t.adv;
            }
            return w;
        }

        void drawTex(Tex t, int x, int cy, int color) {
            float a = ((color >>> 24) & 255) / 255f;
            float r = ((color >> 16) & 255) / 255f;
            float g = ((color >> 8) & 255) / 255f;
            float b = (color & 255) / 255f;

            GlStateManager.enableTexture2D();
            GlStateManager.enableBlend();
            GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
            GlStateManager.color(r, g, b, a);
            mc.getTextureManager().bindTexture(t.loc);

            int top = cy + Math.round(0.36f * px) - PAD - t.asc;
            Gui.drawScaledCustomSizeModalRect(x - PAD, top, 0, 0, t.w, t.h, t.w, t.h, t.w, t.h);
            GlStateManager.color(1f, 1f, 1f, 1f);
        }

        boolean draw(String s, int x, int cy, int color) {
            Tex t = get(s);
            if (t == null) return false;
            drawTex(t, x, cy, color);
            return true;
        }

        boolean drawDyn(String s, int x, int cy, int color) {
            int cx = x;
            for (int i = 0; i < s.length(); i++) {
                Tex t = get(s.substring(i, i + 1));
                if (t == null) return false;
                drawTex(t, cx, cy, color);
                cx += t.adv;
            }
            return true;
        }
    }

    // ------------------------------------------------------------------
    // ClickGUI в стиле RiseVisuals (палитра под меню)
    // ------------------------------------------------------------------

    public static class ClickGui extends GuiScreen {

        // ---- палитра под небулу/меню ----
        static final int C_BG        = 0xF50A0B12;
        static final int C_FIELD     = 0xFF0F1119;
        static final int C_SEP       = 0xFF22263A;
        static final int C_ROW_HOV   = 0xFF161927;
        static final int C_ROW_ON    = 0xFF1B1F35;
        static final int C_ACCENT    = 0xFF8C9BFF;
        static final int C_TXT       = 0xFFFFFFFF;
        static final int C_TXT_DIM   = 0xFF9096AD;
        static final int C_TRACK_OFF = 0xFF262A3D;
        static final int C_KNOB_OFF  = 0xFF6E7488;
        static final int C_KNOB_ON   = 0xFFFFFFFF;

        // ---- размеры в du (design units) ----
        static final float PAD_TOP = 10, TAB_H = 30, GAP_TAB = 8;
        static final float SEARCH_H = 26, GAP_SEARCH = 10, ROW = 26, PAD_BOTTOM = 10;
        static final int ROWS_MAX = 5;

        static final Map<String, Float> ANIM = new HashMap<String, Float>();
        static long lastFrame;

        String query = "";
        Category active = Category.MOVEMENT;

        float s, px, py, pw, ph;
        int uiPx, tabPx;

        // ---- геометрия ----
        void layout() {
            float W = mc.displayWidth, H = mc.displayHeight;
            s = Math.min(W / 720f, H / 480f);
            if (s < 0.6f) s = 0.6f;
            pw = 420 * s;
            ph = (PAD_TOP + TAB_H + GAP_TAB + SEARCH_H + GAP_SEARCH + ROWS_MAX * ROW + PAD_BOTTOM) * s;
            px = (W - pw) / 2f;
            py = (H - ph) / 2f;
            uiPx = Math.round(9.5f * s);
            tabPx = Math.round(9f * s);
        }

        float tabTop()    { return py + PAD_TOP * s; }
        float tabBottom() { return py + (PAD_TOP + TAB_H) * s; }
        float searchTop() { return tabBottom() + GAP_TAB * s; }
        float listTop()   { return searchTop() + SEARCH_H * s + GAP_SEARCH * s; }
        float padX()      { return 12 * s; }

        List<Module> visible() {
            List<Module> list = new ArrayList<Module>();
            String q = query.trim().toLowerCase(Locale.ROOT);
            for (Module m : MODULES) {
                if (!q.isEmpty()) {
                    if (m.name.toLowerCase(Locale.ROOT).contains(q)) list.add(m);
                } else if (m.category == active) {
                    list.add(m);
                }
            }
            return list;
        }

        static float anim(String key, boolean target, float dt) {
            Float prev = ANIM.get(key);
            float cur = prev == null ? (target ? 1f : 0f) : prev;
            float tgt = target ? 1f : 0f;
            cur += (tgt - cur) * (1f - (float) Math.exp(-dt * 16f));
            if (Math.abs(tgt - cur) < 0.002f) cur = tgt;
            ANIM.put(key, cur);
            return cur;
        }

        @Override
        public void drawScreen(int mxGui, int myGui, float pt) {
            updateScale();
            layout();
            int mx = mxGui * sf;
            int my = myGui * sf;

            long now = System.nanoTime();
            float dt = lastFrame == 0 ? 0.016f : Math.min(0.05f, (now - lastFrame) / 1_000_000_000f);
            lastFrame = now;

            List<Module> rows = visible();
            float padX = padX();

            rawBegin();

            // Панель
            rrect(px, py, px + pw, py + ph, 10 * s, C_BG);

            // Вкладки
            Category[] cats = Category.values();
            float slot = (pw - padX * 2) / cats.length;
            float tTop = tabTop(), tBot = tabBottom();
            float tCy = (tTop + tBot) / 2f;
            boolean searching = !query.trim().isEmpty();
            for (int i = 0; i < cats.length; i++) {
                Category c = cats[i];
                float sx = px + padX + i * slot;
                boolean hov = mx >= sx && mx < sx + slot && my >= tTop && my < tBot;
                boolean act = c == active && !searching;

                int tw = rtextW(tabPx, 0, c.label);
                int col = act ? C_ACCENT : (hov ? C_TXT : C_TXT_DIM);
                rtext(tabPx, 0, c.label, Math.round(sx + (slot - tw) / 2f), Math.round(tCy), col);

                if (act) {
                    float uw = tw + 10 * s;
                    float ux = sx + (slot - uw) / 2f;
                    float uy = tBot - 3.5f * s;
                    rrect(ux, uy, ux + uw, uy + 2.5f * s, 1.25f * s, C_ACCENT);
                }
            }
            solid(px + padX, tBot, px + pw - padX, tBot + Math.max(1f, s * 0.5f), C_SEP);

            // Поиск
            float sy = searchTop();
            float sh = SEARCH_H * s;
            float sx1 = px + padX, sx2 = px + pw - padX;
            rrect(sx1, sy, sx2, sy + sh, 6 * s, C_SEP);
            float b = 1.5f * s;
            rrect(sx1 + b, sy + b, sx2 - b, sy + sh - b, Math.max(1f, 6 * s - b), C_FIELD);

            int tx = Math.round(sx1 + 10 * s);
            int tcy = Math.round(sy + sh / 2f);
            int qw = 0;
            if (query.isEmpty()) {
                rtext(uiPx, 0, "Поиск", tx, tcy, C_TXT_DIM);
            } else {
                rtextDyn(uiPx, 0, query, tx, tcy, C_TXT);
                qw = rtextDynW(uiPx, 0, query);
            }
            if ((System.currentTimeMillis() / 500) % 2 == 0) {
                float cx = tx + qw + 2 * s;
                solid(cx, tcy - 6 * s, cx + Math.max(1f, s * 0.8f), tcy + 6 * s, C_ACCENT);
            }

            // Строки
            float listY = listTop();
            float rowX = px + padX;
            float rowW = pw - padX * 2;
            if (rows.isEmpty()) {
                rtextC(uiPx, 0, searching ? "Ничего не найдено" : "Нет модулей",
                        Math.round(px + pw / 2f), Math.round(listY + ROW * s / 2f), C_TXT_DIM);
            }

            for (int i = 0; i < rows.size(); i++) {
                Module m = rows.get(i);
                float ry = listY + i * ROW * s + 2 * s;
                float rh = (ROW - 4) * s;
                boolean hov = mx >= rowX && mx <= rowX + rowW && my >= ry && my <= ry + rh;

                float hp = anim("h:" + m.name, hov, dt);
                float ep = anim("e:" + m.name, m.enabled, dt);

                int bg = lerpColor(withAlpha(C_ROW_HOV, hp), C_ROW_ON, ep);
                rrect(rowX, ry, rowX + rowW, ry + rh, 6 * s, bg);

                int txtCol = lerpColor(C_TXT_DIM, C_TXT, ep);
                rtext(uiPx, 0, m.name, Math.round(rowX + 12 * s), Math.round(ry + rh / 2f), txtCol);

                // Переключатель-пилюля
                float tw = 26 * s, th = 14 * s;
                float ttx = rowX + rowW - 12 * s - tw;
                float tty = ry + (rh - th) / 2f;
                int track = lerpColor(C_TRACK_OFF, C_ACCENT, ep);
                rrect(ttx, tty, ttx + tw, tty + th, th / 2f, track);

                float kr = 5 * s;
                float kx = ttx + th / 2f + (tw - th) * ep;
                float ky = tty + th / 2f;
                rrect(kx - kr, ky - kr, kx + kr, ky + kr, kr, lerpColor(C_KNOB_OFF, C_KNOB_ON, ep));
            }

            rawEnd();
        }

        @Override
        protected void mouseClicked(int mxGui, int myGui, int button) throws IOException {
            super.mouseClicked(mxGui, myGui, button);
            if (button != 0) return;

            updateScale();
            layout();
            int mx = mxGui * sf;
            int my = myGui * sf;
            float padX = padX();

            // Вкладки
            Category[] cats = Category.values();
            float slot = (pw - padX * 2) / cats.length;
            float tTop = tabTop(), tBot = tabBottom();
            if (my >= tTop && my < tBot && mx >= px + padX && mx < px + pw - padX) {
                int idx = (int) ((mx - (px + padX)) / slot);
                if (idx >= 0 && idx < cats.length) {
                    active = cats[idx];
                    query = "";
                    return;
                }
            }

            // Строки
            List<Module> rows = visible();
            float listY = listTop();
            float rowX = px + padX;
            float rowW = pw - padX * 2;
            for (int i = 0; i < rows.size(); i++) {
                float ry = listY + i * ROW * s + 2 * s;
                float rh = (ROW - 4) * s;
                if (mx >= rowX && mx <= rowX + rowW && my >= ry && my <= ry + rh) {
                    rows.get(i).toggle();
                    return;
                }
            }
        }

        @Override
        protected void keyTyped(char c, int key) throws IOException {
            if (key == Keyboard.KEY_RSHIFT || key == Keyboard.KEY_ESCAPE) {
                mc.displayGuiScreen(null);
            } else if (key == Keyboard.KEY_BACK) {
                if (!query.isEmpty()) query = query.substring(0, query.length() - 1);
            } else if (ChatAllowedCharacters.isAllowedCharacter(c) && query.length() < 24) {
                query += c;
            }
        }

        @Override
        public boolean doesGuiPauseGame() {
            return false;
        }
    }

    // ------------------------------------------------------------------
    // Главное меню (без изменений)
    // ------------------------------------------------------------------

    static ResourceLocation nebulaLoc;
    static boolean nebulaTried;
    static final int NEB_W = 320, NEB_H = 200;

    static float hash(int x, int y) {
        int h = x * 374761393 + y * 668265263;
        h = (h ^ (h >>> 13)) * 1274126177;
        h ^= h >>> 16;
        return (h & 0xFFFFFF) / (float) 0x1000000;
    }

    static float vnoise(float x, float y) {
        int xi = (int) Math.floor(x), yi = (int) Math.floor(y);
        float xf = x - xi, yf = y - yi;
        float u = xf * xf * (3 - 2 * xf), v = yf * yf * (3 - 2 * yf);
        float a = hash(xi, yi), b = hash(xi + 1, yi), c = hash(xi, yi + 1), d = hash(xi + 1, yi + 1);
        return a + (b - a) * u + (c - a) * v + (a - b - c + d) * u * v;
    }

    static float fbm(float x, float y) {
        float sum = 0f, amp = 0.5f;
        for (int i = 0; i < 5; i++) {
            sum += amp * vnoise(x, y);
            x *= 2.03f;
            y *= 2.03f;
            amp *= 0.5f;
        }
        return sum / 0.96875f;
    }

    static void ensureNebula() {
        if (nebulaTried) return;
        nebulaTried = true;
        try {
            DynamicTexture dt = new DynamicTexture(NEB_W, NEB_H);
            int[] px = dt.getTextureData();
            for (int y = 0; y < NEB_H; y++) {
                for (int x = 0; x < NEB_W; x++) {
                    float u = x / (float) NEB_W, v = y / (float) NEB_H;
                    float wx = fbm(u * 3f + 1.7f, v * 3f + 9.2f);
                    float wy = fbm(u * 3f + 8.3f, v * 3f + 2.8f);
                    float n = fbm(u * 4f + wx * 1.6f, v * 4f + wy * 1.6f);
                    float lane = fbm(u * 2.2f + 5f, v * 2.2f + 1f);

                    float dx = (u - 0.46f) * 1.6f, dy = v - 0.34f;
                    float glow = (float) Math.exp(-(dx * dx + dy * dy) * 9.0);

                    float val = 0.10f + 0.50f * n * n + glow * (0.30f + 0.70f * n);
                    val *= 0.45f + lane * 0.9f;
                    float vx = u - 0.5f, vy = v - 0.5f;
                    val *= 1f - 0.9f * (vx * vx + vy * vy);

                    int c = Math.max(0, Math.min(255, (int) (val * 255f)));
                    px[y * NEB_W + x] = 0xFF000000 | (c << 16) | (c << 8) | c;
                }
            }
            dt.updateDynamicTexture();
            nebulaLoc = mc.getTextureManager().getDynamicTextureLocation("fvnebula", dt);
            GlStateManager.bindTexture(dt.getGlTextureId());
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        } catch (Throwable t) {
            nebulaLoc = null;
        }
    }

    static long introStart = -1;
    static boolean introDone;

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
            ensureNebula();

            rawBegin();
            if (nebulaLoc != null) {
                GlStateManager.disableBlend();
                GlStateManager.enableTexture2D();
                GlStateManager.color(1f, 1f, 1f, 1f);
                mc.getTextureManager().bindTexture(nebulaLoc);
                Gui.drawScaledCustomSizeModalRect(0, 0, 0, 0, NEB_W, NEB_H, W, H, NEB_W, NEB_H);
            } else {
                drawGradientRect(0, 0, W, H, 0xFF040509, 0xFF1A1C26);
            }

            Random r = new Random(1337);
            long now = System.currentTimeMillis();
            int star = Math.max(2, sf);
            for (int i = 0; i < 260; i++) {
                int sx = r.nextInt(Math.max(W, 1));
                int sy = r.nextInt(Math.max(H, 1));
                int base = 90 + r.nextInt(150);
                int tw = (int) (Math.sin(now / 600.0 + i) * 35);
                int v = Math.max(0, Math.min(255, base + tw));
                Gui.drawRect(sx, sy, sx + star, sy + star, 0xFF000000 | (v << 16) | (v << 8) | v);
            }

            rtextC(Math.round(22f * sf), 1, "FuncorVisuals", W / 2, Math.round(H / 2f - 44f * sf), 0xFFFFFFFF);
            rtextC(Math.round(7.5f * sf), 0, "client for 1.12.2", W / 2, Math.round(H / 2f - 26f * sf), 0xFF9096AD);
            rawEnd();

            super.drawScreen(mx, my, pt);

            if (!introDone) {
                if (introStart < 0) introStart = now;
                float p = Math.min(1f, (now - introStart) / 2600f);
                if (p >= 1f) introDone = true;
                float a = p < 0.35f ? 1f : 1f - (p - 0.35f) / 0.65f;
                float ta = Math.min(1f, p / 0.2f) * a;

                rawBegin();
                Gui.drawRect(0, 0, W, H, (((int) (255 * a)) << 24) | 0x050609);
                rtextC(Math.round(30f * sf), 1, "FuncorVisuals", W / 2, H / 2 - Math.round(6f * sf),
                        (((int) (255 * ta)) << 24) | 0xFFFFFF);
                float lw = 170f * sf * Math.min(1f, p / 0.5f);
                int la = (int) (255 * ta);
                rrect(W / 2f - lw / 2f, H / 2f + 20f * sf, W / 2f + lw / 2f, H / 2f + 22.5f * sf, sf,
                        (la << 24) | 0x8C9BFF);
                rawEnd();
            }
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
            rrect(x1 + th, y1 + th, x2 - th, y2 - th, 4 * sf - th, hovered ? 0xE61E202D : 0xE60B0C12);
            rtextC(Math.round(8.5f * sf), 0, displayString, Math.round((x1 + x2) / 2f), Math.round((y1 + y2) / 2f), border);
            rawEnd();
        }
    }
}
