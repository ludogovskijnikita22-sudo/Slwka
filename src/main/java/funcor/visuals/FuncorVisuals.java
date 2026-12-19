package funcor.visuals;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiGameOver;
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
import net.minecraft.util.Session;
import net.minecraft.unit.SoundEvents;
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
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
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
    // Звук капли при наведении
    // ------------------------------------------------------------------

    static int lastHoverId = 0;

    static void hoverSound(int id) {
        if (id != lastHoverId) {
            lastHoverId = id;
            float pitch = 1.15f + (System.currentTimeMillis() % 250) / 1000f;
            mc.getSoundHandler().playSound(PositionedSoundRecord.getMasterRecord(
                    SoundEvents.BLOCK_WATERLILY_PLACE, pitch));
        }
    }

    static void clearHoverSound() {
        lastHoverId = 0;
    }

    // ------------------------------------------------------------------
    // Модули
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
        boolean hud;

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

    static Module hud(Module m) {
        m.hud = true;
        return m;
    }

    static List<Module> of(Category c) {
        List<Module> list = new ArrayList<Module>();
        for (Module m : MODULES) {
            if (m.category == c) list.add(m);
        }
        return list;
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
    static final Module NO_WEATHER = add(new Module("No Weather", Category.VISUALS) {
        @Override void onTick() {
            mc.world.setRainStrength(0f);
            mc.world.setThunderStrength(0f);
        }
    });
    static final Module ALWAYS_DAY = add(new Module("Always Day", Category.VISUALS) {
        @Override void onTick() {
            mc.world.setWorldTime(6000L);
        }
    });

    static final Module RESPAWN = add(new Module("Auto Respawn", Category.PLAYER) {
        @Override void onTick() {
            if (mc.currentScreen instanceof GuiGameOver) {
                mc.player.respawnPlayer();
            }
        }
    });

    static final Module FPS_MOD = add(hud(new Module("FPS Counter", Category.MISC)));
    static final Module COORDS = add(hud(new Module("Coordinates", Category.MISC)));
    static final Module CLOCK = add(hud(new Module("Clock", Category.MISC)));
    static final Module MODLIST = add(hud(new Module("Module List", Category.MISC)));

    static final KeyBinding GUI_KEY = new KeyBinding("Open menu", Keyboard.KEY_RSHIFT, "FuncorVisuals");
    static final KeyBinding ZOOM_KEY = new KeyBinding("Zoom", Keyboard.KEY_C, "FuncorVisuals");
    static final KeyBinding ALT_KEY = new KeyBinding("Alt Manager", Keyboard.KEY_F6, "FuncorVisuals");

    static boolean zooming;
    static float savedSensitivity;

    // ------------------------------------------------------------------
    // События
    // ------------------------------------------------------------------

    @Mod.EventHandler
    public void init(FMLInitializationEvent e) {
        ClientRegistry.registerKeyBinding(GUI_KEY);
        ClientRegistry.registerKeyBinding(ZOOM_KEY);
        ClientRegistry.registerKeyBinding(ALT_KEY);
        MinecraftForge.EVENT_BUS.register(this);
        AltManager.loadAlts();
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
        if (ALT_KEY.isPressed() && mc.currentScreen == null) {
            mc.displayGuiScreen(new AltManager(false));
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

        if (mc.player == null || mc.world == null) return;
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
        if (!(FPS_MOD.enabled || COORDS.enabled || CLOCK.enabled || MODLIST.enabled)) return;

        updateScale();
        int px = Math.round(8.5f * sf);
        int pad = 4 * sf;
        int line = Math.round(11f * sf);

        rawBegin();
        int y = pad + line / 2;
        if (FPS_MOD.enabled) {
            rtextDyn(px, 0, "FPS: " + Minecraft.getDebugFPS(), pad, y, 0xFFFFFFFF);
            y += line;
        }
        if (COORDS.enabled) {
            String s = String.format(Locale.US, "XYZ: %.1f / %.1f / %.1f",
                    mc.player.posX, mc.player.posY, mc.player.posZ);
            rtextDyn(px, 0, s, pad, y, 0xFFFFFFFF);
            y += line;
        }
        if (CLOCK.enabled) {
            rtextDyn(px, 0, new SimpleDateFormat("HH:mm:ss").format(new Date()), pad, y, 0xFFFFFFFF);
        }
        if (MODLIST.enabled) {
            final int fpx = px;
            List<String> names = new ArrayList<String>();
            for (Module m : MODULES) {
                if (m.enabled && !m.hud) names.add(m.name);
            }
            Collections.sort(names, (a, b) -> rtextW(fpx, 0, b) - rtextW(fpx, 0, a));
            int ry = pad + line / 2;
            for (String n : names) {
                int w = rtextW(px, 0, n);
                rtext(px, 0, n, mc.displayWidth - w - pad, ry, ACCENT);
                ry += line;
            }
        }
        rawEnd();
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
    // Рисование в реальных пикселях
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
    // ClickGUI
    // ------------------------------------------------------------------

    public static class ClickGui extends GuiScreen {
        static final float PANEL_W = 140, GAP = 9, HEAD = 29, ROW = 24, BOTTOM = 9;
        static final float SEARCH_W = 170, SEARCH_H = 28;

        static class PhotoItem {
            final String name;
            final boolean dots;

            PhotoItem(String name, boolean dots) {
                this.name = name;
                this.dots = dots;
            }
        }

        static final Map<Category, List<PhotoItem>> PHOTO = new HashMap<Category, List<PhotoItem>>();

        static {
            List<PhotoItem> combat = new ArrayList<PhotoItem>();
            combat.add(new PhotoItem("Anti Bot", false));
            combat.add(new PhotoItem("Attack Aura", true));
            combat.add(new PhotoItem("Auto Explosion", true));
            combat.add(new PhotoItem("Auto Swap", true));
            combat.add(new PhotoItem("Auto Totem", true));
            combat.add(new PhotoItem("Fast Bow", true));
            combat.add(new PhotoItem("Hit Boxes", true));
            combat.add(new PhotoItem("No Friend Damage", false));
            combat.add(new PhotoItem("No Player Trace", false));
            combat.add(new PhotoItem("No Server Desync", false));
            combat.add(new PhotoItem("No Velocity", true));
            combat.add(new PhotoItem("Trigger Bot", true));
            PHOTO.put(Category.COMBAT, combat);

            List<PhotoItem> movement = new ArrayList<PhotoItem>();
            movement.add(new PhotoItem("Air Jump", false));
            movement.add(new PhotoItem("Auto Jump", true));
            movement.add(new PhotoItem("Auto Sprint", true));
            movement.add(new PhotoItem("Dragon Flight", false));
            movement.add(new PhotoItem("Elytra Flight", true));
            movement.add(new PhotoItem("Flight", true));
            movement.add(new PhotoItem("Free Camera", true));
            movement.add(new PhotoItem("Gui Move", false));
            movement.add(new PhotoItem("No Jump Delay", false));
            movement.add(new PhotoItem("No Push", false));
            movement.add(new PhotoItem("No Slow", true));
            movement.add(new PhotoItem("Phase", false));
            movement.add(new PhotoItem("Speed", true));
            PHOTO.put(Category.MOVEMENT, movement);

            List<PhotoItem> visuals = new ArrayList<PhotoItem>();
            visuals.add(new PhotoItem("Pearl Prediction", true));
            visuals.add(new PhotoItem("Removals", true));
            visuals.add(new PhotoItem("See Invisibles", false));
            visuals.add(new PhotoItem("Shulker Preview", false));
            visuals.add(new PhotoItem("Sword Animations", false));
            visuals.add(new PhotoItem("Tags", true));
            visuals.add(new PhotoItem("Third Person", true));
            visuals.add(new PhotoItem("Tracers", true));
            visuals.add(new PhotoItem("Trails", true));
            visuals.add(new PhotoItem("View Model", true));
            PHOTO.put(Category.VISUALS, visuals);

            List<PhotoItem> player = new ArrayList<PhotoItem>();
            player.add(new PhotoItem("Anti AFK", false));
            player.add(new PhotoItem("Auto Armor", true));
            player.add(new PhotoItem("Auto Eat", true));
            player.add(new PhotoItem("Auto Eat GApple", true));
            player.add(new PhotoItem("Auto Fish", true));
            player.add(new PhotoItem("Auto Myst", false));
            player.add(new PhotoItem("Auto Potion", true));
            player.add(new PhotoItem("Auto Respawn", true));
            player.add(new PhotoItem("Auto Tool", true));
            player.add(new PhotoItem("Blink", true));
            player.add(new PhotoItem("Chest Stealer", true));
            player.add(new PhotoItem("Click Pearl", false));
            PHOTO.put(Category.PLAYER, player);

            List<PhotoItem> misc = new ArrayList<PhotoItem>();
            misc.add(new PhotoItem("Auto Trade", false));
            misc.add(new PhotoItem("Auto Transfer", false));
            misc.add(new PhotoItem("Click Friend", true));
            misc.add(new PhotoItem("Discord Activity", false));
            misc.add(new PhotoItem("Elytra Helper", true));
            misc.add(new PhotoItem("Exp Bottle Filling", true));
            misc.add(new PhotoItem("Funtime Helper", true));
            misc.add(new PhotoItem("Inventory Plus", false));
            misc.add(new PhotoItem("Leave Tracker", false));
            misc.add(new PhotoItem("Multi Actions", true));
            misc.add(new PhotoItem("Name Protect", false));
            misc.add(new PhotoItem("Open Walls", false));
            misc.add(new PhotoItem("Really World Helper", false));
            PHOTO.put(Category.MISC, misc);
        }

        String query = "";
        float s, pw, gap, x0, top, searchY;
        int uiPx, titlePx;

        final List<Category> cats = new ArrayList<Category>();
        final List<List<PhotoItem>> shown = new ArrayList<List<PhotoItem>>();

        static int maxRows() {
            int max = 1;
            for (Category c : Category.values()) max = Math.max(max, PHOTO.get(c).size());
            return max;
        }

        void compute() {
            cats.clear();
            shown.clear();
            String q = query.trim().toLowerCase();

            for (Category c : Category.values()) {
                List<PhotoItem> l = new ArrayList<PhotoItem>();
                for (PhotoItem it : PHOTO.get(c)) {
                    if (q.isEmpty() || it.name.toLowerCase().contains(q)) l.add(it);
                }
                if (!l.isEmpty()) {
                    cats.add(c);
                    shown.add(l);
                }
            }

            float W = mc.displayWidth, H = mc.displayHeight;
            // Ограничиваем по высоте с запасом под хотбар
            s = Math.min(W / 792f, (H * 0.82f) / 387f);
            pw = PANEL_W * s;
            gap = GAP * s;
            int n = cats.size();
            x0 = (W - (n * pw + Math.max(0, n - 1) * gap)) / 2f;

            float tallest = HEAD + maxRows() * ROW + BOTTOM;
            float block = tallest + 14 + SEARCH_H;
            top = Math.max(8 * s, (H - block * s) / 2f - 8 * s);
            searchY = top + (tallest + 14) * s;
            uiPx = Math.round(10f * s);
            titlePx = Math.round(12.5f * s);
        }

        boolean isAutoSprint(PhotoItem it) {
            return it.name.equalsIgnoreCase("Auto Sprint");
        }

        @Override
        public void drawScreen(int mxGui, int myGui, float pt) {
            updateScale();
            compute();
            int mx = Mouse.getX();
            int my = mc.displayHeight - Mouse.getY() - 1;
            boolean anyHover = false;

            rawBegin();
            float x = x0;
            for (int ci = 0; ci < cats.size(); ci++) {
                Category c = cats.get(ci);
                List<PhotoItem> ms = shown.get(ci);
                float h = (HEAD + ms.size() * ROW + BOTTOM) * s;
                rrect(x, top, x + pw, top + h, 8 * s, 0xF2111329);
                rtextC(titlePx, 0, c.label, Math.round(x + pw / 2f), Math.round(top + 14 * s), 0xFFFFFFFF);

                int i = 0;
                for (PhotoItem it : ms) {
                    float cy = top + (HEAD + i * ROW + 12) * s;
                    float ry1 = cy - 10 * s, ry2 = cy + 10 * s;
                    boolean hover = mx >= x && mx <= x + pw && my >= ry1 && my <= ry2;
                    boolean enabled = isAutoSprint(it) && SPRINT.enabled;

                    if (hover) {
                        anyHover = true;
                        hoverSound(2000 + ci * 100 + i);
                    }

                    if (enabled) {
                        rrect(x + 8 * s, ry1, x + pw - 8 * s, ry2, 4 * s, 0xFF1F2349);
                    } else if (hover) {
                        rrect(x + 8 * s, ry1, x + pw - 8 * s, ry2, 4 * s, 0xFF171A38);
                    }

                    rtext(uiPx, 0, it.name, Math.round(x + 16 * s), Math.round(cy),
                            enabled ? 0xFFFFFFFF : 0xFFDADDEB);

                    if (it.dots) {
                        rtext(uiPx, 0, "...", Math.round(x + pw - 20 * s), Math.round(cy), 0xFF9096AD);
                    }
                    i++;
                }
                x += pw + gap;
            }

            float sw = SEARCH_W * s, sh = SEARCH_H * s;
            float sx = (mc.displayWidth - sw) / 2f;
            rrect(sx, searchY, sx + sw, searchY + sh, 7 * s, 0xF2111329);
            int tx = Math.round(sx + 10 * s);
            int ty = Math.round(searchY + sh / 2f);
            int cw = 0;
            if (query.isEmpty()) {
                rtext(uiPx, 0, "Поиск", tx, ty, 0xFF9096AD);
            } else {
                rtextDyn(uiPx, 0, query, tx, ty, 0xFFFFFFFF);
                cw = rtextDynW(uiPx, 0, query);
            }
            if ((System.currentTimeMillis() / 500) % 2 == 0) {
                int cx = tx + cw + Math.round(2 * s * 0.5f);
                Gui.drawRect(cx, Math.round(ty - 0.45f * uiPx), cx + Math.max(1, Math.round(s * 0.5f)),
                        Math.round(ty + 0.45f * uiPx), 0xFFFFFFFF);
            }
            if (!anyHover) clearHoverSound();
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
            for (int ci = 0; ci < cats.size(); ci++) {
                int i = 0;
                for (PhotoItem it : shown.get(ci)) {
                    float cy = top + (HEAD + i * ROW + 12) * s;
                    if (mx >= x && mx <= x + pw && my >= cy - 10 * s && my <= cy + 10 * s) {
                        if (isAutoSprint(it)) {
                            SPRINT.toggle();
                        }
                        return;
                    }
                    i++;
                }
                x += pw + gap;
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
    // ALT MANAGER
    // ------------------------------------------------------------------

    static class Rect {
        final float x1, y1, x2, y2;

        Rect(float x1, float y1, float x2, float y2) {
            this.x1 = x1;
            this.y1 = y1;
            this.x2 = x2;
            this.y2 = y2;
        }

        boolean contains(int mx, int my) {
            return mx >= x1 && mx <= x2 && my >= y1 && my <= y2;
        }
    }

    public static class AltManager extends GuiScreen {
        static final File ALT_DIR = new File(mc.gameDir, "FuncorVisuals");
        static final File ALT_FILE = new File(ALT_DIR, "alts.txt");
        static final List<String> ALTS = new ArrayList<String>();
        static String CURRENT = null;
        static boolean loaded = false;

        static void loadAlts() {
            if (loaded) return;
            loaded = true;
            try {
                if (ALT_FILE.exists()) {
                    List<String> lines = Files.readAllLines(ALT_FILE.toPath(), StandardCharsets.UTF_8);
                    for (String line : lines) {
                        String l = line.trim();
                        if (!l.isEmpty()) ALTS.add(l);
                    }
                }
            } catch (Throwable t) {}
        }

        static void saveAlts() {
            try {
                if (!ALT_DIR.exists()) ALT_DIR.mkdirs();
                Files.write(ALT_FILE.toPath(), ALTS, StandardCharsets.UTF_8);
            } catch (Throwable t) {}
        }

        static String nameOf(String entry) {
            int i = entry.indexOf('|');
            return i >= 0 ? entry.substring(0, i) : entry;
        }

        static void useAlt(String entry) {
            String name = nameOf(entry);
            CURRENT = name;
            try {
                Session s = new Session(name, "", "", "legacy");
                Field f;
                try {
                    f = Minecraft.class.getDeclaredField("session");
                } catch (NoSuchFieldException e) {
                    f = Minecraft.class.getDeclaredField("field_71449_j");
                }
                f.setAccessible(true);
                f.set(mc, s);
            } catch (Throwable t) {}
        }

        final boolean fromMenu;
        final Random rand = new Random();

        String fieldUser = "";
        String fieldPass = "";
        int focused = 0;

        float s;
        float px1, py1, px2, py2;
        float listTop, listBottom, rowH, rowGap;
        int visibleRows;
        int scrollStart;
        int uiPx, titlePx;

        Rect userRect, passRect, addRect, randomRect, clearRect;

        AltManager(boolean fromMenu) {
            this.fromMenu = fromMenu;
            loadAlts();
        }

        void computeLayout() {
            int W = mc.displayWidth, H = mc.displayHeight;
            s = Math.min(W / 792f, (H * 0.88f) / 387f);
            float pw = 400 * s, ph = 300 * s;
            px1 = (W - pw) / 2f;
            py1 = (H - ph) / 2f;
            px2 = px1 + pw;
            py2 = py1 + ph;
            titlePx = Math.round(13 * s);
            uiPx = Math.round(9.5f * s);

            listTop = py1 + 44 * s;
            listBottom = py2 - 92 * s;
            rowH = 26 * s;
            rowGap = 4 * s;
            visibleRows = Math.max(1, (int) ((listBottom - listTop) / (rowH + rowGap)));

            int maxScroll = Math.max(0, ALTS.size() - visibleRows);
            if (scrollStart > maxScroll) scrollStart = maxScroll;
            if (scrollStart < 0) scrollStart = 0;

            float pad = 14 * s;
            float inH = 26 * s;
            float by = py2 - 84 * s;
            float half = (pw - pad * 2 - 8 * s) / 2f;
            userRect = new Rect(px1 + pad, by, px1 + pad + half, by + inH);
            passRect = new Rect(px1 + pad + half + 8 * s, by, px2 - pad, by + inH);

            float btnY = by + inH + 8 * s;
            float btnH = 24 * s;
            float bw = (pw - pad * 2 - 16 * s) / 3f;
            addRect = new Rect(px1 + pad, btnY, px1 + pad + bw, btnY + btnH);
            randomRect = new Rect(px1 + pad + bw + 8 * s, btnY, px1 + pad + 2 * bw + 8 * s, btnY + btnH);
            clearRect = new Rect(px1 + pad + 2 * (bw + 8 * s), btnY, px2 - pad, btnY + btnH);
        }

        Rect rowRect(int i) {
            float y = listTop + i * (rowH + rowGap);
            return new Rect(px1 + 12 * s, y, px2 - 12 * s, y + rowH);
        }

        Rect delBtn(int i) {
            Rect r = rowRect(i);
            return new Rect(r.x2 - 26 * s, r.y1 + 4 * s, r.x2 - 6 * s, r.y2 - 4 * s);
        }

        Rect useBtn(int i) {
            Rect r = rowRect(i);
            Rect d = delBtn(i);
            return new Rect(d.x1 - 70 * s - 6 * s, r.y1 + 4 * s, d.x1 - 6 * s, r.y2 - 4 * s);
        }

        void addCurrent() {
            String u = fieldUser.trim();
            if (u.isEmpty()) return;
            String p = fieldPass.trim();
            String entry = p.isEmpty() ? u : u + "|" + p;
            if (!ALTS.contains(entry)) ALTS.add(entry);
            fieldUser = "";
            fieldPass = "";
            focused = 0;
            saveAlts();
        }

        void addRandom() {
            String[] pre = {"Player", "Alt", "User", "Pro", "Fun"};
            String name = pre[rand.nextInt(pre.length)] + (1000 + rand.nextInt(9000));
            if (!ALTS.contains(name)) ALTS.add(name);
            saveAlts();
        }

        void drawButton(Rect r, String label, boolean hover) {
            int bg = hover ? 0xFF232752 : 0xFF181B36;
            rrect(r.x1, r.y1, r.x2, r.y2, 6 * s, bg);
            rtextC(uiPx, 0, label, Math.round((r.x1 + r.x2) / 2f), Math.round((r.y1 + r.y2) / 2f), 0xFFE6E9F5);
        }

        void drawField(Rect r, String text, boolean isPass, boolean foc, String placeholder) {
            rrect(r.x1, r.y1, r.x2, r.y2, 6 * s, foc ? 0xFF0F1228 : 0xFF0E1024);
            if (foc) {
                rrect(r.x1, r.y1, r.x2, r.y1 + Math.max(1.5f, s), 1f, ACCENT);
            }
            float tx = r.x1 + 8 * s;
            float ty = (r.y1 + r.y2) / 2f;
            String show = text;
            if (isPass && !text.isEmpty()) {
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < text.length(); i++) sb.append('•');
                show = sb.toString();
            }
            if (show.isEmpty()) {
                rtext(uiPx, 0, placeholder, Math.round(tx), Math.round(ty), 0xFF6E7391);
            } else {
                rtextDyn(uiPx, 0, show, Math.round(tx), Math.round(ty), 0xFFFFFFFF);
                if (foc && (System.currentTimeMillis() / 500) % 2 == 0) {
                    int cw = rtextDynW(uiPx, 0, show);
                    int cx = Math.round(tx + cw + 1);
                    Gui.drawRect(cx, Math.round(ty - 0.45f * uiPx), cx + Math.max(1, Math.round(0.5f * s)),
                            Math.round(ty + 0.45f * uiPx), 0xFFFFFFFF);
                }
            }
        }

        @Override
        public void drawScreen(int mxGui, int myGui, float pt) {
            updateScale();
            computeLayout();
            int mx = Mouse.getX();
            int my = mc.displayHeight - Mouse.getY() - 1;
            boolean anyHover = false;

            int W = mc.displayWidth, H = mc.displayHeight;

            rawBegin();
            drawGradientRect(0, 0, W, H, 0xE6040509, 0xE61A1C26);
            rrect(px1, py1, px2, py2, 12 * s, 0xF2111329);

            rtextC(titlePx, 0, "Alt Manager", Math.round((px1 + px2) / 2f), Math.round(py1 + 18 * s), 0xFFFFFFFF);
            String cnt = String.valueOf(ALTS.size());
            rtext(uiPx, 0, cnt, Math.round(px2 - 14 * s - rtextW(uiPx, 0, cnt)), Math.round(py1 + 18 * s), 0xFF9096AD);
            Gui.drawRect(Math.round(px1 + 14 * s), Math.round(py1 + 32 * s),
                    Math.round(px2 - 14 * s), Math.round(py1 + 33 * s), 0xFF2A2E4A);

            if (ALTS.isEmpty()) {
                rtextC(uiPx, 0, "Нет аккаунтов", Math.round((px1 + px2) / 2f),
                        Math.round((listTop + listBottom) / 2f), 0xFF6E7391);
            } else {
                for (int i = 0; i < visibleRows; i++) {
                    int idx = scrollStart + i;
                    if (idx >= ALTS.size()) break;
                    String entry = ALTS.get(idx);
                    String name = nameOf(entry);
                    boolean cur = name.equals(CURRENT);

                    Rect r = rowRect(i);
                    boolean hover = r.contains(mx, my);
                    int bg = cur ? 0xFF1F2349 : (hover ? 0xFF181B36 : 0xFF141731);
                    rrect(r.x1, r.y1, r.x2, r.y2, 6 * s, bg);

                    if (hover) {
                        anyHover = true;
                        hoverSound(3000 + idx);
                    }

                    rtext(uiPx, 0, name, Math.round(r.x1 + 10 * s),
                            Math.round((r.y1 + r.y2) / 2f), cur ? ACCENT : 0xFFDADDEB);

                    Rect u = useBtn(i);
                    Rect d = delBtn(i);
                    boolean hu = u.contains(mx, my);
                    boolean hd = d.contains(mx, my);
                    if (hu) { anyHover = true; hoverSound(3100 + idx); }
                    if (hd) { anyHover = true; hoverSound(3200 + idx); }

                    drawButton(u, "Войти", hu);
                    drawButton(d, "X", hd);
                }

                if (ALTS.size() > visibleRows) {
                    float trackX1 = px2 - 10 * s;
                    float trackX2 = px2 - 6 * s;
                    rrect(trackX1, listTop, trackX2, listBottom, 2 * s, 0xFF1A1D34);
                    float totalH = ALTS.size() * (rowH + rowGap);
                    float viewH = visibleRows * (rowH + rowGap);
                    float thumbH = Math.max(12 * s, (listBottom - listTop) * (viewH / totalH));
                    float maxScroll = Math.max(1, ALTS.size() - visibleRows);
                    float thumbY = listTop + (listBottom - listTop - thumbH) * (scrollStart / maxScroll);
                    rrect(trackX1, thumbY, trackX2, thumbY + thumbH, 2 * s, ACCENT);
                }
            }

            drawField(userRect, fieldUser, false, focused == 1, "Логин / ник");
            drawField(passRect, fieldPass, true, focused == 2, "Пароль (необяз.)");

            boolean ha = addRect.contains(mx, my);
            boolean hr = randomRect.contains(mx, my);
            boolean hc = clearRect.contains(mx, my);
            if (ha) { anyHover = true; hoverSound(3301); }
            if (hr) { anyHover = true; hoverSound(3302); }
            if (hc) { anyHover = true; hoverSound(3303); }

            drawButton(addRect, "Добавить", ha);
            drawButton(randomRect, "Случайный", hr);
            drawButton(clearRect, "Очистить", hc);

            rtextC(Math.round(7.5f * s), 0, "Enter — добавить  ·  Esc — закрыть",
                    Math.round((px1 + px2) / 2f), Math.round(py2 - 12 * s), 0xFF6E7391);

            if (!anyHover) clearHoverSound();
            rawEnd();
        }

        @Override
        protected void mouseClicked(int mxGui, int myGui, int button) throws IOException {
            super.mouseClicked(mxGui, myGui, button);
            if (button != 0) return;

            updateScale();
            computeLayout();
            int mx = Mouse.getEventX();
            int my = mc.displayHeight - Mouse.getEventY() - 1;

            if (userRect.contains(mx, my)) { focused = 1; return; }
            if (passRect.contains(mx, my)) { focused = 2; return; }

            if (addRect.contains(mx, my)) { addCurrent(); return; }
            if (randomRect.contains(mx, my)) { addRandom(); return; }
            if (clearRect.contains(mx, my)) { ALTS.clear(); saveAlts(); return; }

            for (int i = 0; i < visibleRows; i++) {
                int idx = scrollStart + i;
                if (idx >= ALTS.size()) break;
                Rect r = rowRect(i);
                if (r.contains(mx, my)) {
                    if (delBtn(i).contains(mx, my)) {
                        ALTS.remove(idx);
                        saveAlts();
                        return;
                    }
                    useAlt(ALTS.get(idx));
                    saveAlts();
                    return;
                }
            }

            focused = 0;
        }

        @Override
        public void handleMouseInput() throws IOException {
            super.handleMouseInput();
            int wheel = Mouse.getEventDWheel();
            if (wheel != 0) {
                computeLayout();
                scrollStart += wheel > 0 ? -1 : 1;
                int max = Math.max(0, ALTS.size() - visibleRows);
                if (scrollStart < 0) scrollStart = 0;
                if (scrollStart > max) scrollStart = max;
            }
        }

        @Override
        protected void keyTyped(char c, int key) throws IOException {
            if (key == Keyboard.KEY_ESCAPE) {
                mc.displayGuiScreen(fromMenu ? new MainMenu() : null);
                return;
            }
            if (key == Keyboard.KEY_RETURN) {
                addCurrent();
                return;
            }
            if (focused == 0) return;

            if (key == Keyboard.KEY_BACK) {
                if (focused == 1 && !fieldUser.isEmpty()) fieldUser = fieldUser.substring(0, fieldUser.length() - 1);
                if (focused == 2 && !fieldPass.isEmpty()) fieldPass = fieldPass.substring(0, fieldPass.length() - 1);
            } else if (ChatAllowedCharacters.isAllowedCharacter(c)) {
                if (focused == 1 && fieldUser.length() < 32) fieldUser += c;
                if (focused == 2 && fieldPass.length() < 32) fieldPass += c;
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

                    float dx = (u - 0.46f) * 1.6f, dy = v - 0.30f;
                    float glow = (float) Math.exp(-(dx * dx + dy * dy) * 10.0);

                    float val = 0.08f + 0.38f * n * n + glow * (0.18f + 0.42f * n);
                    val *= 0.45f + lane * 0.85f;
                    float vx = u - 0.5f, vy = v - 0.5f;
                    val *= 1f - 0.85f * (vx * vx + vy * vy);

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
        int groupStartY;

        @Override
        public void initGui() {
            buttonList.clear();
            int bw = 130, bh = 20, gap = 6;
            int count = 5;
            int totalH = 42 + count * bh + (count - 1) * gap;
            groupStartY = height / 2 - totalH / 2;
            int bx = width / 2 - bw / 2;

            String[] labels = {"Singleplayer", "Multiplayer", "Alt Manager", "Options", "Exit"};
            for (int i = 0; i < count; i++) {
                buttonList.add(new FlatButton(i, bx, groupStartY + 42 + i * (bh + gap), bw, bh, labels[i]));
            }
        }

        @Override
        protected void actionPerformed(GuiButton b) throws IOException {
            switch (b.id) {
                case 0: mc.displayGuiScreen(new GuiWorldSelection(this)); break;
                case 1: mc.displayGuiScreen(new GuiMultiplayer(this)); break;
                case 2: mc.displayGuiScreen(new AltManager(true)); break;
                case 3: mc.displayGuiScreen(new GuiOptions(this, mc.gameSettings)); break;
                case 4: mc.shutdown(); break;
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

            int titleCy = Math.round((groupStartY + 11) * sf);
            int subCy = Math.round((groupStartY + 27) * sf);
            rtextC(Math.round(22f * sf), 1, "FuncorVisuals", W / 2, titleCy, 0xFFFFFFFF);
            rtextC(Math.round(7.5f * sf), 0, "client for 1.12.2", W / 2, subCy, 0xFF9096AD);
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

            if (hovered) {
                hoverSound(1000 + id);
            }

            float x1 = x * sf, y1 = y * sf, x2 = (x + width) * sf, y2 = (y + height) * sf;
            float r = 6 * sf;

            rawBegin();
            int bg = hovered ? 0xFF1F2349 : 0xF2111329;
            rrect(x1, y1, x2, y2, r, bg);
            if (hovered) {
                rrect(x1, y2 - Math.max(1.5f, sf * 0.7f), x2, y2, 1f, ACCENT);
            }
            int textCol = hovered ? 0xFFFFFFFF : 0xFFDADDEB;
            rtextC(Math.round(9.5f * sf), 0, displayString, Math.round((x1 + x2) / 2f), Math.round((y1 + y2) / 2f), textCol);
            rawEnd();
        }
    }
}
