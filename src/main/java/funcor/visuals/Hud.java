package funcor.visuals;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import org.lwjgl.input.Keyboard;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;

@Mod.EventBusSubscriber(modid = FuncorVisuals.MODID)
public final class Hud {

    static final Minecraft mc = Minecraft.getMinecraft();

    static final int BG = 0xF20A0B12;
    static final int SEP = 0xFF22263A;
    static final int ACCENT = 0xFF8C9BFF;
    static final int TXT = 0xFFFFFFFF;
    static final int DIM = 0xFF9096AD;
    static final int SUB = 0xFFDADDEB;

    static final String[] ARMOR_NAMES = {"Boots", "Legs", "Chest", "Helm"};

    private Hud() {}

    // ------------------------------------------------------------------
    // Позиции / конфиг
    // ------------------------------------------------------------------

    static final Properties props = new Properties();
    static File cfgFile;
    static boolean loaded;

    static final List<String> staffNames = new ArrayList<String>();

    static {
        staffNames.add("Admin");
        staffNames.add("Owner");
        staffNames.add("Moderator");
        staffNames.add("Helper");
        staffNames.add("Mod");
        staffNames.add("Staff");
    }

    static final Map<String, Widget> WIDGETS = new LinkedHashMap<String, Widget>();

    static int S(float v) { return Math.round(v * FuncorVisuals.sf); }
    static int uiPx() { return Math.round(9.5f * FuncorVisuals.sf); }
    static int lineH() { return Math.round(12f * FuncorVisuals.sf); }

    static void txt(int px, String s, float x, float cy, int color) {
        FuncorVisuals.rtext(px, 0, s, Math.round(x), Math.round(cy), color);
    }

    static int txtW(int px, String s) {
        return FuncorVisuals.rtextW(px, 0, s);
    }

    static void dtxt(int px, String s, float x, float cy, int color) {
        FuncorVisuals.rtextDyn(px, 0, s, Math.round(x), Math.round(cy), color);
    }

    static int dtxtW(int px, String s) {
        return FuncorVisuals.rtextDynW(px, 0, s);
    }

    static void frame(float x, float y, float w, float h) {
        float sf = FuncorVisuals.sf;
        FuncorVisuals.rrect(x, y, x + w, y + h, 6f * sf, BG);
        float bw = Math.max(1f, 2.2f * sf);
        FuncorVisuals.rrect(x + 2f * sf, y + 3f * sf,
                x + 2f * sf + bw, y + h - 3f * sf, bw / 2f, ACCENT);
    }

    static class Bounds {
        float x1, y1, x2, y2;

        Bounds(float x1, float y1, float x2, float y2) {
            this.x1 = x1;
            this.y1 = y1;
            this.x2 = x2;
            this.y2 = y2;
        }

        boolean contains(float x, float y) {
            return x >= x1 && x <= x2 && y >= y1 && y <= y2;
        }
    }

    static abstract class Widget {
        final String id;
        float nx, ny;

        Widget(String id, float nx, float ny) {
            this.id = id;
            this.nx = nx;
            this.ny = ny;
        }

        abstract Bounds draw(int W, int H, boolean editor, int mx, int my);
    }

    // ------------------------------------------------------------------
    // Общий рендер списка
    // ------------------------------------------------------------------

    static Bounds listPanel(float nx, float ny, int W, int H,
                            List<String> lines, String emptyText,
                            boolean editor, boolean hideWhenEmpty, int color) {
        int px = uiPx();
        int lh = lineH();
        float pad = S(5);
        float x = nx * W;
        float y = ny * H;

        if (lines.isEmpty() && hideWhenEmpty && !editor) {
            return new Bounds(x, y, x, y);
        }

        List<String> show = lines;
        boolean empty = show.isEmpty();
        if (empty) {
            show = new ArrayList<String>();
            show.add(emptyText);
        }

        int maxW = 0;
        for (String s : show) {
            maxW = Math.max(maxW, dtxtW(px, s));
        }

        float w = S(8) + maxW + S(6);
        float h = pad * 2 + show.size() * lh;

        frame(x, y, w, h);

        float cy = y + pad;
        for (String s : show) {
            dtxt(px, s, x + S(8), cy + lh / 2f, empty ? DIM : color);
            cy += lh;
        }
        return new Bounds(x, y, x + w, y + h);
    }

    // ------------------------------------------------------------------
    // Виджеты
    // ------------------------------------------------------------------

    static {
        WIDGETS.put("watermark", new Widget("watermark", 0.012f, 0.012f) {
            @Override
            Bounds draw(int W, int H, boolean editor, int mx, int my) {
                int px = S(11);
                String name = "FuncorVisuals";
                int tw = FuncorVisuals.rtextW(px, 1, name);
                float pad = S(5), dot = S(4), gap = S(4);
                float w = pad * 2 + dot + gap + tw;
                float h = S(20);
                float x = nx * W, y = ny * H;

                FuncorVisuals.rrect(x, y, x + w, y + h, 6f * FuncorVisuals.sf, BG);
                FuncorVisuals.rrect(x + pad, y + h / 2f - dot / 2f,
                        x + pad + dot, y + h / 2f + dot / 2f, dot / 2f, ACCENT);
                FuncorVisuals.rtext(px, 1, name,
                        Math.round(x + pad + dot + gap), Math.round(y + h / 2f), TXT);
                return new Bounds(x, y, x + w, y + h);
            }
        });

        WIDGETS.put("serverip", new Widget("serverip", 0.012f, 0.055f) {
            @Override
            Bounds draw(int W, int H, boolean editor, int mx, int my) {
                int px = uiPx();
                int lh = lineH();
                float pad = S(5);

                ServerData sd = mc.getCurrentServerData();
                String ip = sd != null ? sd.serverIP
                        : (mc.isSingleplayer() ? "Singleplayer" : "-");
                String s = "IP  " + ip;

                int tw = dtxtW(px, s);
                float w = S(8) + tw + S(6);
                float h = pad * 2 + lh;
                float x = nx * W, y = ny * H;

                frame(x, y, w, h);
                dtxt(px, s, x + S(8), y + h / 2f, TXT);
                return new Bounds(x, y, x + w, y + h);
            }
        });

        WIDGETS.put("modules", new Widget("modules", 0.80f, 0.012f) {
            @Override
            Bounds draw(int W, int H, boolean editor, int mx, int my) {
                List<String> lines = new ArrayList<String>();
                for (FuncorVisuals.Module m : FuncorVisuals.MODULES) {
                    if (m.enabled) lines.add(m.name);
                }
                return listPanel(nx, ny, W, H, lines, "No modules",
                        editor, false, TXT);
            }
        });

        WIDGETS.put("staff", new Widget("staff", 0.80f, 0.12f) {
            @Override
            Bounds draw(int W, int H, boolean editor, int mx, int my) {
                List<String> lines = new ArrayList<String>();
                if (mc.world != null) {
                    for (EntityPlayer p : mc.world.playerEntities) {
                        if (p == null || p == mc.player) continue;
                        if (isStaff(p.getName())) lines.add(p.getName());
                    }
                }
                if (!lines.isEmpty()) {
                    lines.add(0, "Staff (" + lines.size() + ")");
                }
                return listPanel(nx, ny, W, H, lines, "Staff: none",
                        editor, false, TXT);
            }
        });

        WIDGETS.put("target", new Widget("target", 0.40f, 0.12f) {
            @Override
            Bounds draw(int W, int H, boolean editor, int mx, int my) {
                int px = uiPx(), lh = lineH();
                float pad = S(5);
                float x = nx * W, y = ny * H;

                EntityLivingBase t = TargetEsp.currentTarget;

                if (t == null || t.isDead || t.getHealth() <= 0f) {
                    if (!editor) return new Bounds(x, y, x, y);
                    String s = "Target HUD (no target)";
                    int tw = dtxtW(px, s);
                    float w = S(8) + tw + S(6);
                    float h = pad * 2 + lh;
                    frame(x, y, w, h);
                    dtxt(px, s, x + S(8), y + h / 2f, DIM);
                    return new Bounds(x, y, x + w, y + h);
                }

                String name = t.getName();
                double dist = mc.player != null ? mc.player.getDistance(t) : 0.0;
                String left = name + "  " + String.format(Locale.US, "%.1fm", dist);

                float hp = t.getHealth();
                float maxHp = Math.max(1f, t.getMaxHealth());
                String right = String.format(Locale.US, "%.1f/%.1f", hp, maxHp);

                int leftW = dtxtW(px, left);
                int rightW = dtxtW(px, right);
                float barW = S(96);
                float contentW = Math.max(barW, leftW + S(8) + rightW);

                List<String> armorLines = new ArrayList<String>();
                int ai = 0;
                for (ItemStack st : t.getArmorInventoryList()) {
                    if (st != null && !st.isEmpty()) {
                        String lab = ARMOR_NAMES[Math.min(ai, 3)];
                        int maxD = st.getMaxDamage();
                        String dur = maxD <= 0 ? "∞"
                                : (maxD - st.getItemDamage()) + "/" + maxD;
                        armorLines.add(lab + " " + dur);
                    }
                    ai++;
                }

                List<String> fxLines = new ArrayList<String>();
                for (PotionEffect pe : t.getActivePotionEffects()) {
                    String nm = pe.getPotion().getRegistryName() != null
                            ? pe.getPotion().getRegistryName().getResourcePath()
                            : "effect";
                    if (!nm.isEmpty()) {
                        nm = Character.toUpperCase(nm.charAt(0)) + nm.substring(1);
                    }
                    int amp = pe.getAmplifier();
                    String lvl = amp > 0 ? " " + roman(amp + 1) : "";
                    fxLines.add(nm + lvl + " " + fmtTime(pe.getDuration()));
                }

                for (String s : armorLines) contentW = Math.max(contentW, dtxtW(px, s));
                for (String s : fxLines) contentW = Math.max(contentW, dtxtW(px, s));

                float barH = S(4);
                float h = pad + lh + S(3) + barH + S(4) + pad;
                if (!armorLines.isEmpty()) h += armorLines.size() * lh + S(3);
                if (!fxLines.isEmpty()) h += fxLines.size() * lh + S(3);
                float w = S(8) + contentW + S(6);

                frame(x, y, w, h);

                float cy = y + pad;
                dtxt(px, left, x + S(8), cy + lh / 2f, TXT);
                dtxt(px, right, x + S(8) + contentW - rightW, cy + lh / 2f, TXT);
                cy += lh + S(3);

                float bx1 = x + S(8), bx2 = bx1 + contentW;
                FuncorVisuals.rrect(bx1, cy, bx2, cy + barH, barH / 2f, SEP);
                float fill = contentW * Math.max(0f, Math.min(1f, hp / maxHp));
                if (fill > 0.5f) {
                    FuncorVisuals.rrect(bx1, cy, bx1 + fill, cy + barH,
                            Math.min(barH / 2f, fill / 2f), ACCENT);
                }
                cy += barH + S(4);

                if (!armorLines.isEmpty()) {
                    for (String s : armorLines) {
                        dtxt(px, s, x + S(8), cy + lh / 2f, SUB);
                        cy += lh;
                    }
                    cy += S(3);
                }
                if (!fxLines.isEmpty()) {
                    for (String s : fxLines) {
                        dtxt(px, s, x + S(8), cy + lh / 2f, SUB);
                        cy += lh;
                    }
                }
                return new Bounds(x, y, x + w, y + h);
            }
        });

        WIDGETS.put("armor", new Widget("armor", 0.012f, 0.86f) {
            @Override
            Bounds draw(int W, int H, boolean editor, int mx, int my) {
                List<String> lines = new ArrayList<String>();
                if (mc.player != null) {
                    for (int i = 3; i >= 0; i--) {
                        ItemStack st = mc.player.inventory.armorInventory.get(i);
                        if (st != null && !st.isEmpty()) {
                            String lab = ARMOR_NAMES[i];
                            int maxD = st.getMaxDamage();
                            String dur = maxD <= 0 ? "∞"
                                    : (maxD - st.getItemDamage()) + "/" + maxD;
                            lines.add(lab + " " + dur);
                        }
                    }
                }
                return listPanel(nx, ny, W, H, lines, "No armor",
                        editor, true, SUB);
            }
        });

        WIDGETS.put("effects", new Widget("effects", 0.80f, 0.86f) {
            @Override
            Bounds draw(int W, int H, boolean editor, int mx, int my) {
                List<String> lines = new ArrayList<String>();
                if (mc.player != null) {
                    for (PotionEffect pe : mc.player.getActivePotionEffects()) {
                        String nm = pe.getPotion().getRegistryName() != null
                                ? pe.getPotion().getRegistryName().getResourcePath()
                                : "effect";
                        if (!nm.isEmpty()) {
                            nm = Character.toUpperCase(nm.charAt(0)) + nm.substring(1);
                        }
                        int amp = pe.getAmplifier();
                        String lvl = amp > 0 ? " " + roman(amp + 1) : "";
                        lines.add(nm + lvl + " " + fmtTime(pe.getDuration()));
                    }
                }
                return listPanel(nx, ny, W, H, lines, "No effects",
                        editor, true, SUB);
            }
        });
    }

    // ------------------------------------------------------------------
    // Утилиты
    // ------------------------------------------------------------------

    static String roman(int n) {
        String[] r = {"", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};
        return n >= 0 && n < r.length ? r[n] : String.valueOf(n);
    }

    static String fmtTime(int ticks) {
        if (ticks <= 0) return "0:00";
        int sec = ticks / 20;
        if (sec >= 3600) {
            return String.format(Locale.US, "%d:%02d:%02d", sec / 3600, (sec % 3600) / 60, sec % 60);
        }
        return String.format(Locale.US, "%d:%02d", sec / 60, sec % 60);
    }

    static boolean isStaff(String name) {
        for (String s : staffNames) {
            if (s.equalsIgnoreCase(name)) return true;
        }
        return false;
    }

    // ------------------------------------------------------------------
    // Конфиг
    // ------------------------------------------------------------------

    static void ensureLoaded() {
        if (loaded) return;
        loaded = true;
        try {
            cfgFile = new File(mc.mcDataDir, "config/funcorvisuals_hud.properties");
            if (cfgFile.exists()) {
                try (FileInputStream in = new FileInputStream(cfgFile)) {
                    props.load(in);
                }
            }
        } catch (Throwable ignored) {}

        for (Widget w : WIDGETS.values()) {
            String sx = props.getProperty(w.id + ".nx");
            String sy = props.getProperty(w.id + ".ny");
            if (sx != null) {
                try { w.nx = Float.parseFloat(sx); } catch (Throwable ignored) {}
            }
            if (sy != null) {
                try { w.ny = Float.parseFloat(sy); } catch (Throwable ignored) {}
            }
        }

        String st = props.getProperty("staff");
        if (st != null && !st.trim().isEmpty()) {
            staffNames.clear();
            for (String s : st.split(",")) {
                String t = s.trim();
                if (!t.isEmpty()) staffNames.add(t);
            }
        }
    }

    static void save() {
        ensureLoaded();
        try {
            if (cfgFile == null) {
                cfgFile = new File(mc.mcDataDir, "config/funcorvisuals_hud.properties");
            }
            File dir = cfgFile.getParentFile();
            if (dir != null && !dir.exists()) dir.mkdirs();

            for (Widget w : WIDGETS.values()) {
                props.setProperty(w.id + ".nx", Float.toString(w.nx));
                props.setProperty(w.id + ".ny", Float.toString(w.ny));
            }
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < staffNames.size(); i++) {
                if (i > 0) sb.append(',');
                sb.append(staffNames.get(i));
            }
            props.setProperty("staff", sb.toString());

            try (FileOutputStream out = new FileOutputStream(cfgFile)) {
                props.store(out, "FuncorVisuals HUD");
            }
        } catch (Throwable ignored) {}
    }

    // ------------------------------------------------------------------
    // События
    // ------------------------------------------------------------------

    @SubscribeEvent
    public static void onRender(RenderGameOverlayEvent.Post e) {
        if (e.getType() != RenderGameOverlayEvent.ElementType.TEXT) return;
        if (mc.player == null || mc.world == null) return;
        if (mc.currentScreen != null) return;
        if (mc.gameSettings.showDebugInfo) return;

        ensureLoaded();
        FuncorVisuals.updateScale();

        int W = mc.displayWidth, H = mc.displayHeight;
        FuncorVisuals.rawBegin();
        for (Widget w : WIDGETS.values()) {
            w.draw(W, H, false, 0, 0);
        }
        FuncorVisuals.rawEnd();
    }

    @SubscribeEvent
    public static void onKey(InputEvent.KeyInputEvent e) {
        if (!Keyboard.getEventKeyState()) return;
        if (Keyboard.getEventKey() == Keyboard.KEY_RCONTROL
                && mc.currentScreen == null && mc.player != null) {
            mc.displayGuiScreen(new HudEditor());
        }
    }

    // ------------------------------------------------------------------
    // Редактор HUD
    // ------------------------------------------------------------------

    public static class HudEditor extends GuiScreen {

        static Widget dragging;
        static float offX, offY;
        static final Map<String, Bounds> last = new HashMap<String, Bounds>();

        static Widget findAt(int x, int y) {
            List<Widget> order = new ArrayList<Widget>(WIDGETS.values());
            for (int i = order.size() - 1; i >= 0; i--) {
                Widget w = order.get(i);
                Bounds b = last.get(w.id);
                if (b != null && b.contains(x, y)) return w;
            }
            return null;
        }

        @Override
        public void drawScreen(int mx, int my, float pt) {
            FuncorVisuals.updateScale();
            ensureLoaded();

            int W = mc.displayWidth, H = mc.displayHeight;
            int sf = FuncorVisuals.sf;
            int rmx = mx * sf, rmy = my * sf;

            FuncorVisuals.rawBegin();
            Gui.drawRect(0, 0, W, H, 0x99000000);

            last.clear();
            for (Widget w : WIDGETS.values()) {
                Bounds b = w.draw(W, H, true, rmx, rmy);
                last.put(w.id, b);
            }

            Widget hov = findAt(rmx, rmy);
            if (hov != null) {
                Bounds b = last.get(hov.id);
                if (b != null) {
                    int c = ACCENT;
                    int x1 = Math.round(b.x1) - 1, y1 = Math.round(b.y1) - 1;
                    int x2 = Math.round(b.x2) + 1, y2 = Math.round(b.y2) + 1;
                    Gui.drawRect(x1, y1, x2, y1 + 1, c);
                    Gui.drawRect(x1, y2, x2, y2 + 1, c);
                    Gui.drawRect(x1, y1, x1 + 1, y2 + 1, c);
                    Gui.drawRect(x2 - 1, y1, x2, y2 + 1, c);
                }
            }

            FuncorVisuals.rtextC(S(11), 0,
                    "HUD Editor — перетаскивай элементы мышью, ESC — сохранить",
                    W / 2, S(20), TXT);
            FuncorVisuals.rawEnd();
        }

        @Override
        protected void mouseClicked(int mx, int my, int btn) throws IOException {
            super.mouseClicked(mx, my, btn);
            if (btn != 0) return;

            FuncorVisuals.updateScale();
            int sf = FuncorVisuals.sf;
            int rmx = mx * sf, rmy = my * sf;

            Widget w = findAt(rmx, rmy);
            if (w != null) {
                Bounds b = last.get(w.id);
                dragging = w;
                offX = rmx - b.x1;
                offY = rmy - b.y1;
            }
        }

        @Override
        protected void mouseClickMove(int mx, int my, int btn, long time) {
            if (dragging == null) return;

            FuncorVisuals.updateScale();
            int sf = FuncorVisuals.sf;
            int W = mc.displayWidth, H = mc.displayHeight;
            int rmx = mx * sf, rmy = my * sf;

            float nx = (rmx - offX) / (float) W;
            float ny = (rmy - offY) / (float) H;
            dragging.nx = Math.max(-0.1f, Math.min(1.1f, nx));
            dragging.ny = Math.max(-0.1f, Math.min(1.1f, ny));
        }

        @Override
        protected void mouseReleased(int mx, int my, int state) {
            if (dragging != null) {
                dragging = null;
                save();
            }
            super.mouseReleased(mx, my, state);
        }

        @Override
        protected void keyTyped(char c, int key) throws IOException {
            if (key == Keyboard.KEY_ESCAPE || key == Keyboard.KEY_RCONTROL) {
                save();
                mc.displayGuiScreen(null);
            }
        }

        @Override
        public boolean doesGuiPauseGame() {
            return false;
        }
    }
}
