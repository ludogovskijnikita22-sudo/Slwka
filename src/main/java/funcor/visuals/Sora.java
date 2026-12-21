package funcor.visuals;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.gui.GuiOptions;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiWorldSelection;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;

@Mod(
        modid = Sora.MODID,
        name = Sora.NAME,
        version = Sora.VERSION,
        acceptedMinecraftVersions = "[1.12.2]",
        clientSideOnly = true
)
public class Sora {
    public static final String MODID = "sora";
    public static final String NAME = "Sora";
    public static final String VERSION = "1.0";

    @Mod.Instance(MODID)
    public static Sora instance;

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        ModuleManager.init();
        MinecraftForge.EVENT_BUS.register(new EventHandler());
    }

    // ==================== CONFIG ====================
    public static class Config {
        public static final int BG_MAIN_TOP = 0xFF232746;
        public static final int BG_MAIN_BOTTOM = 0xFF0B0E1A;

        public static final int BG_WINDOW = 0xF5121623;
        public static final int BG_SIDEBAR = 0xFF141824;
        public static final int BG_PANEL = 0xFF1A1F2E;
        public static final int BG_PILL = 0xE8101320;
        public static final int BG_PILL_HOVER = 0xF5202538;
        public static final int BG_MODULE = 0xFF23283B;

        public static final int ACCENT_RED = 0xFFFF4D5A;
        public static final int ACCENT_BLUE = 0xFF4C6FFF;
        public static final int ACCENT_PURPLE = 0xFF7B61FF;

        public static final int TEXT_WHITE = 0xFFFFFFFF;
        public static final int TEXT_MUTED = 0xFF8C93A8;
        public static final int BORDER = 0xFF2A3048;

        public static int CLICK_GUI_KEY = Keyboard.KEY_RSHIFT;
    }

    // ==================== SMOOTH ANIMATION ====================
    public static class Anim {
        private double current;
        private double target;
        private final double speed;
        private long lastTime = 0L;

        public Anim(double initial, double speed) {
            this.current = initial;
            this.target = initial;
            this.speed = speed;
        }

        public double get() {
            long now = System.nanoTime();
            if (lastTime == 0L) lastTime = now;
            double dt = Math.min(0.05, (now - lastTime) / 1_000_000_000.0);
            lastTime = now;
            double factor = 1.0 - Math.exp(-speed * dt);
            current += (target - current) * factor;
            if (Math.abs(target - current) < 0.0005) current = target;
            return current;
        }

        public void set(double value) {
            this.target = value;
        }

        public void snap(double value) {
            this.current = value;
            this.target = value;
        }
    }

    public static class AnimPool {
        private final Map<String, Anim> map = new HashMap<>();

        public Anim get(String key, double initial, double speed) {
            Anim a = map.get(key);
            if (a == null) {
                a = new Anim(initial, speed);
                map.put(key, a);
            }
            return a;
        }
    }

    // ==================== CATEGORY ====================
    public enum Category {
        COMBAT("Combat", 5),
        MOVEMENT("Movement", 6),
        RENDER("Render", 7),
        PLAYER("Player", 8),
        MISC("Misc", 9);

        public final String name;
        public final int icon;

        Category(String name, int icon) {
            this.name = name;
            this.icon = icon;
        }
    }

    // ==================== SETTINGS ====================
    public static class BooleanSetting {
        public final String name;
        public boolean value;
        public final Anim anim;

        public BooleanSetting(String name, boolean value) {
            this.name = name;
            this.value = value;
            this.anim = new Anim(value ? 1.0 : 0.0, 14.0);
        }
    }

    public static class NumberSetting {
        public final String name;
        public double value, min, max, step;
        public final Anim hoverAnim;
        public final Anim fillAnim;

        public NumberSetting(String name, double value, double min, double max, double step) {
            this.name = name;
            this.value = value;
            this.min = min;
            this.max = max;
            this.step = step;
            this.hoverAnim = new Anim(0.0, 12.0);
            this.fillAnim = new Anim(getRatio(), 14.0);
        }

        public float getRatio() {
            if (max <= min) return 0F;
            return (float) Math.max(0.0, Math.min(1.0, (value - min) / (max - min)));
        }

        public void setValue(double v) {
            double rounded = Math.round(v / step) * step;
            this.value = Math.max(min, Math.min(max, rounded));
            this.fillAnim.set(getRatio());
        }
    }

    public static class ModeSetting {
        public final String name;
        public final List<String> modes;
        public int index;

        public ModeSetting(String name, String defaultMode, String... modes) {
            this.name = name;
            this.modes = Arrays.asList(modes);
            this.index = Math.max(0, this.modes.indexOf(defaultMode));
        }

        public String current() {
            return modes.get(index);
        }

        public void next() {
            index = (index + 1) % modes.size();
        }
    }

    // ==================== MODULE ====================
    public static class Module {
        public final String name;
        public final String description;
        public final Category category;
        public boolean toggled;
        public final Anim toggleAnim;
        public final Anim hoverAnim;

        public final List<BooleanSetting> booleans = new ArrayList<>();
        public final List<NumberSetting> numbers = new ArrayList<>();
        public final List<ModeSetting> modes = new ArrayList<>();

        public Module(String name, String description, Category category) {
            this.name = name;
            this.description = description;
            this.category = category;
            this.toggleAnim = new Anim(0.0, 14.0);
            this.hoverAnim = new Anim(0.0, 14.0);
        }

        protected BooleanSetting addBool(String name, boolean val) {
            BooleanSetting s = new BooleanSetting(name, val);
            booleans.add(s);
            return s;
        }

        protected NumberSetting addNum(String name, double val, double min, double max, double step) {
            NumberSetting s = new NumberSetting(name, val, min, max, step);
            numbers.add(s);
            return s;
        }

        protected ModeSetting addMode(String name, String def, String... modes) {
            ModeSetting s = new ModeSetting(name, def, modes);
            this.modes.add(s);
            return s;
        }

        public void toggle() {
            toggled = !toggled;
            toggleAnim.set(toggled ? 1.0 : 0.0);
            onToggle();
        }

        public void onToggle() {
        }

        public void onTick() {
        }
    }

    // ==================== MODULES IMPL ====================
    public static class FullbrightModule extends Module {
        private float oldGamma = 0.5F;

        public FullbrightModule() {
            super("Fullbright", "Максимальная яркость", Category.RENDER);
        }

        @Override
        public void onToggle() {
            Minecraft mc = Minecraft.getMinecraft();
            if (toggled) {
                oldGamma = mc.gameSettings.gammaSetting;
                mc.gameSettings.gammaSetting = 100F;
            } else {
                mc.gameSettings.gammaSetting = oldGamma;
            }
        }
    }

    public static class FlyModule extends Module {
        public FlyModule() {
            super("Fly", "Полёт в одиночной игре", Category.MOVEMENT);
        }

        @Override
        public void onToggle() {
            Minecraft mc = Minecraft.getMinecraft();
            if (mc.player == null) return;
            if (toggled) {
                mc.player.capabilities.allowFlying = true;
            } else if (!mc.player.capabilities.isCreativeMode) {
                mc.player.capabilities.allowFlying = false;
                mc.player.capabilities.isFlying = false;
            }
        }

        @Override
        public void onTick() {
            if (!toggled) return;
            Minecraft mc = Minecraft.getMinecraft();
            if (mc.player == null || mc.world == null) return;

            EntityPlayerSP p = mc.player;
            p.capabilities.isFlying = true;
            p.capabilities.allowFlying = true;
            p.motionY = 0.0D;
            p.onGround = true;
        }
    }

    public static class SpeedModule extends Module {
        public final NumberSetting multiplier = addNum("Множитель", 1.15, 1.05, 1.80, 0.05);
        public final ModeSetting mode = addMode("Режим", "Плавный", "Плавный", "Рывок");

        public SpeedModule() {
            super("Speed", "Ускорение движения", Category.MOVEMENT);
        }

        @Override
        public void onTick() {
            if (!toggled) return;
            Minecraft mc = Minecraft.getMinecraft();
            if (mc.player == null || mc.world == null) return;
            if (!mc.player.isSprinting()) mc.player.setSprinting(true);
            double m = multiplier.value;
            if ("Рывок".equals(mode.current())) m += 0.15;
            mc.player.motionX *= m;
            mc.player.motionZ *= m;
        }
    }

    public static class TracersModule extends Module {
        public final BooleanSetting onlyPlayers = addBool("Только игроки", true);
        public final BooleanSetting showDistance = addBool("Дистанция", true);
        public final NumberSetting width = addNum("Толщина", 2.0, 1.0, 4.0, 0.5);

        public TracersModule() {
            super("Tracers", "Линии к сущностям / целям", Category.RENDER);
        }
    }

    public static class TargetHudModule extends Module {
        public final BooleanSetting showAvatar = addBool("Показывать аватар", true);
        public final BooleanSetting showDistance = addBool("Дистанция", true);

        public TargetHudModule() {
            super("TargetHUD", "Панель цели как в Westra", Category.RENDER);
            this.toggled = true;
            this.toggleAnim.snap(1.0);
        }
    }

    // ==================== MODULE MANAGER ====================
    public static class ModuleManager {
        public static final List<Module> MODULES = new ArrayList<>();

        public static void init() {
            MODULES.add(new FullbrightModule());
            MODULES.add(new FlyModule());
            MODULES.add(new SpeedModule());
            MODULES.add(new TracersModule());
            MODULES.add(new TargetHudModule());
        }

        public static List<Module> byCategory(Category category) {
            List<Module> list = new ArrayList<>();
            for (Module m : MODULES) {
                if (m.category == category) list.add(m);
            }
            return list;
        }

        public static Module byName(String name) {
            for (Module m : MODULES) {
                if (m.name.equalsIgnoreCase(name)) return m;
            }
            return null;
        }
    }

    // ==================== RENDER 2D (GLES SAFE + SMOOTH) ====================
    public static class Render2D {

        public static void color(int color) {
            float a = (color >> 24 & 255) / 255F;
            float r = (color >> 16 & 255) / 255F;
            float g = (color >> 8 & 255) / 255F;
            float b = (color & 255) / 255F;
            GlStateManager.color(r, g, b, a);
        }

        private static void beginBlend() {
            GlStateManager.enableBlend();
            GlStateManager.disableTexture2D();
            GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
            GL11.glEnable(GL11.GL_LINE_SMOOTH);
            GL11.glHint(GL11.GL_LINE_SMOOTH_HINT, GL11.GL_NICEST);
        }

        private static void endBlend() {
            GlStateManager.enableTexture2D();
            GlStateManager.disableBlend();
        }

        public static void rect(float x, float y, float w, float h, int color) {
            if (w <= 0 || h <= 0) return;
            GL11.glPushMatrix();
            beginBlend();
            color(color);

            GL11.glBegin(GL11.GL_TRIANGLES);
            GL11.glVertex2f(x, y);
            GL11.glVertex2f(x + w, y);
            GL11.glVertex2f(x + w, y + h);

            GL11.glVertex2f(x, y);
            GL11.glVertex2f(x + w, y + h);
            GL11.glVertex2f(x, y + h);
            GL11.glEnd();

            endBlend();
            GL11.glPopMatrix();
        }

        public static void gradient(float x, float y, float w, float h, int topColor, int bottomColor) {
            if (w <= 0 || h <= 0) return;

            float ta = (topColor >> 24 & 255) / 255F;
            float tr = (topColor >> 16 & 255) / 255F;
            float tg = (topColor >> 8 & 255) / 255F;
            float tb = (topColor & 255) / 255F;

            float ba = (bottomColor >> 24 & 255) / 255F;
            float br = (bottomColor >> 16 & 255) / 255F;
            float bg = (bottomColor >> 8 & 255) / 255F;
            float bb = (bottomColor & 255) / 255F;

            GL11.glPushMatrix();
            beginBlend();

            GL11.glBegin(GL11.GL_TRIANGLES);
            GlStateManager.color(tr, tg, tb, ta);
            GL11.glVertex2f(x, y);
            GL11.glVertex2f(x + w, y);

            GlStateManager.color(br, bg, bb, ba);
            GL11.glVertex2f(x + w, y + h);

            GlStateManager.color(tr, tg, tb, ta);
            GL11.glVertex2f(x, y);

            GlStateManager.color(br, bg, bb, ba);
            GL11.glVertex2f(x + w, y + h);
            GL11.glVertex2f(x, y + h);
            GL11.glEnd();

            endBlend();
            GL11.glPopMatrix();
        }

        public static void gradientH(float x, float y, float w, float h, int leftColor, int rightColor) {
            if (w <= 0 || h <= 0) return;

            float la = (leftColor >> 24 & 255) / 255F;
            float lr = (leftColor >> 16 & 255) / 255F;
            float lg = (leftColor >> 8 & 255) / 255F;
            float lb = (leftColor & 255) / 255F;

            float ra = (rightColor >> 24 & 255) / 255F;
            float rr = (rightColor >> 16 & 255) / 255F;
            float rg = (rightColor >> 8 & 255) / 255F;
            float rb = (rightColor & 255) / 255F;

            GL11.glPushMatrix();
            beginBlend();

            GL11.glBegin(GL11.GL_TRIANGLES);
            GlStateManager.color(lr, lg, lb, la);
            GL11.glVertex2f(x, y);
            GlStateManager.color(rr, rg, rb, ra);
            GL11.glVertex2f(x + w, y);
            GL11.glVertex2f(x + w, y + h);

            GlStateManager.color(lr, lg, lb, la);
            GL11.glVertex2f(x, y);
            GlStateManager.color(rr, rg, rb, ra);
            GL11.glVertex2f(x + w, y + h);
            GlStateManager.color(lr, lg, lb, la);
            GL11.glVertex2f(x, y + h);
            GL11.glEnd();

            endBlend();
            GL11.glPopMatrix();
        }

        public static void circle(float cx, float cy, float r, int color) {
            if (r <= 0) return;
            GL11.glPushMatrix();
            beginBlend();
            color(color);

            GL11.glBegin(GL11.GL_TRIANGLE_FAN);
            GL11.glVertex2f(cx, cy);
            for (int i = 0; i <= 360; i += 10) {
                double rad = Math.toRadians(i);
                GL11.glVertex2f(cx + (float) (Math.cos(rad) * r), cy + (float) (Math.sin(rad) * r));
            }
            GL11.glEnd();

            endBlend();
            GL11.glPopMatrix();
        }

        public static void ring(float cx, float cy, float r, float thickness, int color) {
            circle(cx, cy, r, color);
            circle(cx, cy, Math.max(0, r - thickness), 0x00000000); // no-op if not transparent; better use triangle ring
        }

        public static void drawRing(float cx, float cy, float outerR, float thickness, int color) {
            float innerR = Math.max(0, outerR - thickness);
            GL11.glPushMatrix();
            beginBlend();
            color(color);

            GL11.glBegin(GL11.GL_TRIANGLE_STRIP);
            for (int i = 0; i <= 360; i += 10) {
                double rad = Math.toRadians(i);
                float cos = (float) Math.cos(rad);
                float sin = (float) Math.sin(rad);
                GL11.glVertex2f(cx + cos * outerR, cy + sin * outerR);
                GL11.glVertex2f(cx + cos * innerR, cy + sin * innerR);
            }
            GL11.glEnd();

            endBlend();
            GL11.glPopMatrix();
        }

        public static void roundedRect(float x, float y, float w, float h, float r, int color) {
            if (w <= 0 || h <= 0) return;
            float maxR = Math.min(w, h) / 2F;
            if (r > maxR) r = maxR;
            if (r < 0) r = 0;

            rect(x + r, y, w - r * 2, h, color);
            rect(x, y + r, w, h - r * 2, color);

            GL11.glPushMatrix();
            beginBlend();
            color(color);

            drawCorner(x + r, y + r, r, 180, 270);
            drawCorner(x + w - r, y + r, r, 270, 360);
            drawCorner(x + w - r, y + h - r, r, 0, 90);
            drawCorner(x + r, y + h - r, r, 90, 180);

            endBlend();
            GL11.glPopMatrix();
        }

        private static void drawCorner(float cx, float cy, float r, int startDeg, int endDeg) {
            GL11.glBegin(GL11.GL_TRIANGLE_FAN);
            GL11.glVertex2f(cx, cy);
            int steps = 16;
            for (int i = 0; i <= steps; i++) {
                double deg = startDeg + (endDeg - startDeg) * ((double) i / steps);
                double rad = Math.toRadians(deg);
                GL11.glVertex2f(cx + (float) (Math.cos(rad) * r), cy + (float) (Math.sin(rad) * r));
            }
            GL11.glEnd();
        }

        public static void outlinedRoundedRect(float x, float y, float w, float h, float r, int borderColor, int fillColor) {
            roundedRect(x, y, w, h, r, borderColor);
            roundedRect(x + 1, y + 1, w - 2, h - 2, Math.max(0, r - 1), fillColor);
        }

        public static void softShadow(float x, float y, float w, float h, float r, int color) {
            roundedRect(x - 2, y - 2, w + 4, h + 4, r + 2, (color & 0x00FFFFFF) | 0x22000000);
            roundedRect(x - 1, y - 1, w + 2, h + 2, r + 1, (color & 0x00FFFFFF) | 0x44000000);
        }

        // ===== GLADKAYA BUKVA S =====
        public static void drawSLogo(float cx, float cy, float scale, int color) {
            float[][] pts = buildSPoints(44);
            float thickness = 0.27F * scale;
            float half = thickness * 0.5F;
            float slant = -0.16F;

            for (int i = 0; i < pts.length - 1; i++) {
                float x1 = cx + (pts[i][0] + slant * pts[i][1]) * scale;
                float y1 = cy + pts[i][1] * scale;
                float x2 = cx + (pts[i + 1][0] + slant * pts[i + 1][1]) * scale;
                float y2 = cy + pts[i + 1][1] * scale;

                drawCapsule(x1, y1, x2, y2, half, color);
            }
            for (int i = 0; i < pts.length; i += 2) {
                float x = cx + (pts[i][0] + slant * pts[i][1]) * scale;
                float y = cy + pts[i][1] * scale;
                circle(x, y, half, color);
            }
            float lx = cx + (pts[pts.length - 1][0] + slant * pts[pts.length - 1][1]) * scale;
            float ly = cy + pts[pts.length - 1][1] * scale;
            circle(lx, ly, half, color);
        }

        public static void drawSLogoGlow(float cx, float cy, float scale, int color, float pulse) {
            int glow1 = ((int) (45 * pulse) << 24) | (color & 0x00FFFFFF);
            int glow2 = ((int) (85 * pulse) << 24) | (color & 0x00FFFFFF);
            drawSLogo(cx, cy, scale * 1.14F, glow1);
            drawSLogo(cx, cy, scale * 1.06F, glow2);
            drawSLogo(cx, cy, scale, color);
        }

        private static void drawCapsule(float x1, float y1, float x2, float y2, float half, int color) {
            float dx = x2 - x1;
            float dy = y2 - y1;
            float len = (float) Math.sqrt(dx * dx + dy * dy);
            if (len < 0.0001F) return;

            float nx = -dy / len * half;
            float ny = dx / len * half;

            GL11.glPushMatrix();
            beginBlend();
            color(color);

            GL11.glBegin(GL11.GL_TRIANGLES);
            GL11.glVertex2f(x1 + nx, y1 + ny);
            GL11.glVertex2f(x1 - nx, y1 - ny);
            GL11.glVertex2f(x2 - nx, y2 - ny);

            GL11.glVertex2f(x1 + nx, y1 + ny);
            GL11.glVertex2f(x2 - nx, y2 - ny);
            GL11.glVertex2f(x2 + nx, y2 + ny);
            GL11.glEnd();

            endBlend();
            GL11.glPopMatrix();
        }

        private static float[][] buildSPoints(int steps) {
            List<float[]> list = new ArrayList<>();

            // Верхняя петля S: центр (0, -0.38), радиус 0.38, углы от -25° до -270° против часовой (в экранных координатах)
            for (int i = 0; i <= steps; i++) {
                float t = (float) i / steps;
                double deg = -25.0 - t * 245.0;
                double rad = Math.toRadians(deg);
                list.add(new float[]{
                        (float) (Math.cos(rad) * 0.38),
                        (float) (-0.38 + Math.sin(rad) * 0.38)
                });
            }
            // Нижняя петля S: центр (0, +0.38), радиус 0.38, углы от -90° до +155°
            for (int i = 0; i <= steps; i++) {
                float t = (float) i / steps;
                double deg = -90.0 + t * 245.0;
                double rad = Math.toRadians(deg);
                list.add(new float[]{
                        (float) (Math.cos(rad) * 0.38),
                        (float) (0.38 + Math.sin(rad) * 0.38)
                });
            }
            return list.toArray(new float[0][]);
        }

        // ===== IKONKI =====
        public static void drawIcon(int type, float cx, float cy, float s, int color) {
            switch (type) {
                case 0: // часы / задержки
                    drawRing(cx, cy, s, s * 0.25F, color);
                    drawLine(cx, cy, cx, cy - s * 0.55F, s * 0.22F, color);
                    drawLine(cx, cy, cx + s * 0.38F, cy + s * 0.15F, s * 0.22F, color);
                    break;
                case 1: // клавиатура
                    roundedRect(cx - s, cy - s * 0.6F, s * 2, s * 1.2F, s * 0.25F, color);
                    rect(cx - s * 0.6F, cy + s * 0.25F, s * 1.2F, s * 0.25F, Config.BG_PILL);
                    break;
                case 2: // персонал / человек
                case 8: // player
                    circle(cx, cy - s * 0.35F, s * 0.42F, color);
                    roundedRect(cx - s * 0.75F, cy + s * 0.15F, s * 1.5F, s * 0.65F, s * 0.3F, color);
                    break;
                case 3: // эффекты / зелье
                    drawRing(cx, cy + s * 0.15F, s * 0.8F, s * 0.25F, color);
                    rect(cx - s * 0.25F, cy - s * 0.85F, s * 0.5F, s * 0.4F, color);
                    break;
                case 4: // окружение / компас
                    drawRing(cx, cy, s * 0.9F, s * 0.22F, color);
                    drawLine(cx - s * 0.4F, cy + s * 0.4F, cx + s * 0.4F, cy - s * 0.4F, s * 0.25F, color);
                    break;
                case 5: // combat / прицел
                    drawRing(cx, cy, s * 0.85F, s * 0.22F, color);
                    drawLine(cx - s, cy, cx - s * 0.4F, cy, s * 0.2F, color);
                    drawLine(cx + s * 0.4F, cy, cx + s, cy, s * 0.2F, color);
                    drawLine(cx, cy - s, cx, cy - s * 0.4F, s * 0.2F, color);
                    drawLine(cx, cy + s * 0.4F, cx, cy + s, s * 0.2F, color);
                    break;
                case 6: // movement / стрелки
                    drawLine(cx - s * 0.5F, cy - s * 0.5F, cx + s * 0.3F, cy, s * 0.24F, color);
                    drawLine(cx + s * 0.3F, cy, cx - s * 0.5F, cy + s * 0.5F, s * 0.24F, color);
                    drawLine(cx - s * 0.1F, cy - s * 0.5F, cx + s * 0.7F, cy, s * 0.24F, color);
                    drawLine(cx + s * 0.7F, cy, cx - s * 0.1F, cy + s * 0.5F, s * 0.24F, color);
                    break;
                case 7: // render / глаз
                    circle(cx, cy, s * 0.9F, color);
                    circle(cx, cy, s * 0.45F, Config.BG_SIDEBAR);
                    circle(cx, cy, s * 0.22F, color);
                    break;
                case 9: // misc / 3 точки
                    circle(cx - s * 0.65F, cy, s * 0.22F, color);
                    circle(cx, cy, s * 0.22F, color);
                    circle(cx + s * 0.65F, cy, s * 0.22F, color);
                    break;
                default:
                    circle(cx, cy, s * 0.7F, color);
            }
        }

        public static void drawLine(float x1, float y1, float x2, float y2, float thickness, int color) {
            drawCapsule(x1, y1, x2, y2, thickness * 0.5F, color);
        }

        // ===== GLADKIY TEKST =====
        public static void text(String str, float x, float y, int color, boolean shadow, float scale) {
            Minecraft mc = Minecraft.getMinecraft();
            GL11.glPushMatrix();
            GlStateManager.enableTexture2D();
            GlStateManager.enableBlend();
            GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);

            GlStateManager.translate(x, y, 0);
            GlStateManager.scale(scale, scale, 1F);

            if (shadow) {
                mc.fontRenderer.drawString(str, 1, 1, 0x66000000, false);
                mc.fontRenderer.drawString(str, 0, 1, 0x33000000, false);
            }
            mc.fontRenderer.drawString(str, 0, 0, color, false);

            GlStateManager.disableBlend();
            GL11.glPopMatrix();
        }

        public static void textShadow(String str, float x, float y, int color, float scale) {
            text(str, x, y, color, true, scale);
        }

        public static int textWidth(String str, float scale) {
            return (int) (Minecraft.getMinecraft().fontRenderer.getStringWidth(str) * scale);
        }
    }

    // ==================== MAIN MENU (AIMWARE STYLE) ====================
    public static class GuiSoraMainMenu extends GuiScreen {
        private final AnimPool anims = new AnimPool();
        private final long startTime = System.currentTimeMillis();

        @Override
        public void drawScreen(int mouseX, int mouseY, float partialTicks) {
            int w = this.width;
            int h = this.height;
            long now = System.currentTimeMillis();
            float time = (now - startTime) / 1000F;
            double open = anims.get("open", 0.0, 8.0).get();

            // Фон: глубокий сине-фиолетовый градиент
            Render2D.gradient(0, 0, w, h, Config.BG_MAIN_TOP, Config.BG_MAIN_BOTTOM);

            // Анимированные лучи света сверху по центру
            for (int i = -7; i <= 7; i++) {
                float angle = i * 7.5F + (float) Math.sin(time * 0.6F + i * 0.4F) * 3F;
                float spread = (float) Math.tan(Math.toRadians(angle)) * h;
                float alpha = (float) (0.07 + 0.03 * Math.sin(time * 1.4F + i));
                int col = ((int) (alpha * 255) << 24) | 0x8A9BFF;

                float topWidth = 18F;
                float bx = w / 2F + spread;

                GL11.glPushMatrix();
                GlStateManager.enableBlend();
                GlStateManager.disableTexture2D();
                GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);

                float a = (col >> 24 & 255) / 255F;
                float r = (col >> 16 & 255) / 255F;
                float g = (col >> 8 & 255) / 255F;
                float b = (col & 255) / 255F;

                GL11.glBegin(GL11.GL_TRIANGLES);
                GlStateManager.color(r, g, b, a);
                GL11.glVertex2f(w / 2F - topWidth, -10);
                GL11.glVertex2f(w / 2F + topWidth, -10);

                GlStateManager.color(r, g, b, 0F);
                GL11.glVertex2f(bx + topWidth * 4F, h + 10);

                GlStateManager.color(r, g, b, a);
                GL11.glVertex2f(w / 2F - topWidth, -10);

                GlStateManager.color(r, g, b, 0F);
                GL11.glVertex2f(bx + topWidth * 4F, h + 10);
                GL11.glVertex2f(bx - topWidth * 4F, h + 10);
                GL11.glEnd();

                GlStateManager.enableTexture2D();
                GlStateManager.disableBlend();
                GL11.glPopMatrix();
            }

            // Парящий логотип S с пульсацией
            float logoY = h / 2F - 92F + (float) Math.sin(time * 1.8F) * 3F;
            float pulse = 0.75F + 0.25F * (float) Math.sin(time * 3.0F);
            Render2D.drawSLogoGlow(w / 2F, logoY, 34F, Config.ACCENT_RED, pulse * (float) open);

            // Подписи
            String title = "Sora";
            String sub = "PREMIUM 1.12.2 CLIENT";
            float ts = 1.2F * (float) open;
            int alpha = (int) (255 * open) << 24;
            Render2D.text(title, w / 2F - Render2D.textWidth(title, ts) / 2F, h / 2F - 44, (alpha & 0xFF000000) | 0xFFFFFF, true, ts);
            Render2D.text(sub, w / 2F - Render2D.textWidth(sub, 0.75F) / 2F, h / 2F - 28, (alpha & 0xFF000000) | 0x8C93A8, true, 0.75F);

            // Кнопки в стиле AIMWARE V6
            int bw = 230;
            int bh = 26;
            int bx = (w - bw) / 2;
            int by = h / 2 - 2;
            String[] labels = {"Одиночная игра", "Настройки", "Выход"};
            int[] icons = {6, 9, 4};

            for (int i = 0; i < labels.length; i++) {
                int y = by + i * (bh + 7);
                boolean hover = mouseX >= bx && mouseX <= bx + bw && mouseY >= y && mouseY <= y + bh;
                Anim ha = anims.get("btn_" + i, 0.0, 12.0);
                ha.set(hover ? 1.0 : 0.0);
                double hv = ha.get();

                float slide = (float) (hv * 6.0);
                int bgCol = interpolateColor(0xE6141826, 0xFF232A42, (float) hv);
                int borderCol = interpolateColor(Config.BORDER, Config.ACCENT_RED, (float) hv);

                Render2D.roundedRect(bx, y, bw, bh, 8, borderCol);
                Render2D.roundedRect(bx + 1, y + 1, bw - 2, bh - 2, 7, bgCol);

                if (hv > 0.01) {
                    Render2D.roundedRect(bx + 5, y + 6, (float) (3 * hv), bh - 12, 1.5F, Config.ACCENT_RED);
                }

                Render2D.drawIcon(icons[i], bx + 18 + slide, y + bh / 2F, 5F,
                        hover ? Config.ACCENT_RED : Config.TEXT_MUTED);

                Render2D.textShadow(labels[i], bx + 34 + slide, y + (bh - 8) / 2F + 1,
                        hover ? Config.TEXT_WHITE : 0xFFD0D6E8, 0.9F);
            }

            // Нижняя подпись
            String footer = "Sora 1.0 • Forge 1.12.2 • Singleplayer Utility";
            Render2D.textShadow(footer, (w - Render2D.textWidth(footer, 0.72F)) / 2F, h - 20, 0xFF6A718A, 0.72F);
        }

        @Override
        protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
            if (mouseButton != 0) return;
            int bw = 230, bh = 26;
            int bx = (width - bw) / 2;
            int by = height / 2 - 2;

            if (mouseX >= bx && mouseX <= bx + bw && mouseY >= by && mouseY <= by + bh) {
                mc.displayGuiScreen(new GuiWorldSelection(this));
                return;
            }
            if (mouseX >= bx && mouseX <= bx + bw && mouseY >= by + bh + 7 && mouseY <= by + bh * 2 + 7) {
                mc.displayGuiScreen(new GuiOptions(this, mc.gameSettings));
                return;
            }
            if (mouseX >= bx && mouseX <= bx + bw && mouseY >= by + (bh + 7) * 2 && mouseY <= by + (bh + 7) * 2 + bh) {
                mc.shutdown();
                return;
            }
            super.mouseClicked(mouseX, mouseY, mouseButton);
        }

        @Override
        public boolean doesGuiPauseGame() {
            return false;
        }
    }

    // ==================== CLICK GUI (ROCKSTAR 2.1 STYLE) ====================
    public static class GuiSoraClickGui extends GuiScreen {
        private Category selectedCategory = Category.COMBAT;
        private Module selectedModule = null;
        private NumberSetting draggingSetting = null;
        private final AnimPool anims = new AnimPool();
        private final long openTime = System.currentTimeMillis();

        private int winW() { return Math.min(560, this.width - 30); }
        private int winH() { return Math.min(330, this.height - 30); }
        private int winX() { return (this.width - winW()) / 2; }
        private int winY() { return (this.height - winH()) / 2; }

        @Override
        public void drawScreen(int mouseX, int mouseY, float partialTicks) {
            float open = anims.get("open", 0.0, 9.0).get();
            long elapsed = System.currentTimeMillis() - openTime;
            if (elapsed > 5) anims.get("open", 0.0, 9.0).set(1.0);
            open = anims.get("open", 0.0, 9.0).get();

            // Плавное затемнение
            Render2D.rect(0, 0, width, height, ((int) (120 * open) << 24));

            float scale = 0.93F + 0.07F * (float) open;
            GL11.glPushMatrix();
            GlStateManager.translate(width / 2F, height / 2F, 0F);
            GlStateManager.scale(scale, scale, 1F);
            GlStateManager.translate(-width / 2F, -height / 2F, 0F);

            int x = winX();
            int y = winY();
            int w = winW();
            int h = winH();

            // Тень и основное окно
            Render2D.softShadow(x, y, w, h, 14, 0x00000000);
            Render2D.outlinedRoundedRect(x, y, w, h, 14, Config.BORDER, Config.BG_WINDOW);

            int sidebarW = 128;
            int midW = 154;
            int rightW = w - sidebarW - midW - 18;

            // Левая панель категорий
            Render2D.roundedRect(x + 8, y + 8, sidebarW, h - 16, 10, Config.BG_SIDEBAR);

            // Логотип в сайдбаре
            float pulse = 0.8F + 0.2F * (float) Math.sin((System.currentTimeMillis() % 2000) / 2000.0 * Math.PI * 2);
            Render2D.drawSLogoGlow(x + 26, y + 28, 11F, Config.ACCENT_RED, pulse);
            Render2D.textShadow("Sora", x + 42, y + 19, Config.TEXT_WHITE, 0.95F);
            Render2D.textShadow("1.12.2", x + 42, y + 30, Config.TEXT_MUTED, 0.72F);

            // Плавный скользящий индикатор категории
            int catStartY = y + 56;
            int activeCatIndex = selectedCategory.ordinal();
            Anim catAnim = anims.get("catY", catStartY, 14.0);
            catAnim.set(catStartY + activeCatIndex * 28);
            float catY = (float) catAnim.get();

            Render2D.roundedRect(x + 12, catY - 4, sidebarW - 8, 24, 6, Config.BG_MODULE);
            Render2D.roundedRect(x + 12, catY - 4, 3, 24, 1.5F, Config.ACCENT_RED);

            int cy = catStartY;
            for (Category cat : Category.values()) {
                boolean active = cat == selectedCategory;
                Render2D.drawIcon(cat.icon, x + 26, cy + 8, 5F,
                        active ? Config.ACCENT_RED : Config.TEXT_MUTED);
                Render2D.textShadow(cat.name, x + 38, cy + 4,
                        active ? Config.TEXT_WHITE : Config.TEXT_MUTED, 0.88F);
                cy += 28;
            }

            // Средняя панель: список модулей
            int mx = x + sidebarW + 18;
            int my = y + 46;
            Render2D.textShadow(selectedCategory.name.toUpperCase(), mx, y + 20, Config.TEXT_MUTED, 0.78F);
            Render2D.rect(mx, y + 33, midW - 8, 1, 0x332A3048);

            List<Module> modules = ModuleManager.byCategory(selectedCategory);
            int rowY = my;
            for (Module m : modules) {
                boolean hover = mouseX >= mx && mouseX <= mx + midW - 8 && mouseY >= rowY - 3 && mouseY <= rowY + 21;
                Anim ha = anims.get("mh_" + m.name, 0.0, 14.0);
                ha.set((hover || m == selectedModule) ? 1.0 : 0.0);
                double hv = ha.get();

                if (hv > 0.01) {
                    Render2D.roundedRect(mx - 2, rowY - 3, midW - 4, 24, 6,
                            interpolateColor(0x0023283B, Config.BG_MODULE, (float) hv));
                }

                float toggleP = (float) m.toggleAnim.get();
                int nameCol = interpolateColor(0xFFD0D6E8, Config.ACCENT_RED, toggleP);
                Render2D.textShadow(m.name, mx + 6, rowY + 3, nameCol, 0.88F);

                // Анимированный тумблер-точка
                float tx = mx + midW - 22;
                float ty = rowY + 9;
                Render2D.circle(tx, ty, 5.5F, interpolateColor(0xFF2B3145, 0x33FF4D5A, toggleP));
                Render2D.circle(tx, ty, 3.0F, interpolateColor(0xFF4A5270, Config.ACCENT_RED, toggleP));

                rowY += 28;
            }

            // Правая панель настроек
            int px = mx + midW + 4;
            int py = y + 14;
            int ph = h - 28;
            Render2D.roundedRect(px, py, rightW, ph, 10, Config.BG_PANEL);

            Anim modAnim = anims.get("modPanel", 0.0, 12.0);
            modAnim.set(selectedModule != null ? 1.0 : 0.0);
            float mp = (float) modAnim.get();

            if (mp < 0.98F) {
                float pulseBig = 0.7F + 0.3F * (float) Math.sin((System.currentTimeMillis() % 2400) / 2400.0 * Math.PI * 2);
                Render2D.drawSLogoGlow(px + rightW / 2F, py + ph / 2F - 22, 26F, Config.ACCENT_RED, pulseBig * (1F - mp));
                String txt = "Выберите модуль";
                Render2D.textShadow(txt, px + (rightW - Render2D.textWidth(txt, 0.85F)) / 2F, py + ph / 2F + 16, Config.TEXT_MUTED, 0.85F);
            }

            if (selectedModule != null && mp > 0.05F) {
                int alpha = (int) (255 * mp) << 24;

                Render2D.textShadow(selectedModule.name, px + 14, py + 12, (alpha & 0xFF000000) | 0xFFFFFF, 1.15F);
                Render2D.textShadow(selectedModule.description, px + 14, py + 27, (alpha & 0xFF000000) | 0x8C93A8, 0.75F);
                Render2D.rect(px + 14, py + 40, rightW - 28, 1, 0x332A3048);

                int sy = py + 52;

                for (BooleanSetting bs : selectedModule.booleans) {
                    Render2D.textShadow(bs.name, px + 14, sy + 2, Config.TEXT_WHITE, 0.85F);

                    float tx = px + rightW - 42;
                    float knob = (float) bs.anim.get();
                    int trackCol = interpolateColor(0xFF2B3145, Config.ACCENT_RED, knob);
                    Render2D.roundedRect(tx, sy, 30, 14, 7, trackCol);
                    Render2D.circle(tx + 7 + knob * 16, sy + 7, 5.0F, Config.TEXT_WHITE);

                    sy += 26;
                }

                for (ModeSetting ms : selectedModule.modes) {
                    Render2D.textShadow(ms.name, px + 14, sy + 2, Config.TEXT_WHITE, 0.85F);
                    String mode = ms.current();
                    int mw = Render2D.textWidth(mode, 0.78F) + 16;
                    Render2D.roundedRect(px + rightW - mw - 14, sy - 2, mw, 18, 5, 0xFF252B40);
                    Render2D.textShadow(mode, px + rightW - mw - 6, sy + 2, Config.ACCENT_BLUE, 0.78F);
                    sy += 26;
                }

                for (NumberSetting ns : selectedModule.numbers) {
                    Render2D.textShadow(ns.name, px + 14, sy, Config.TEXT_WHITE, 0.85F);
                    String val = String.format("%.2f", ns.value);
                    Render2D.textShadow(val, px + rightW - 14 - Render2D.textWidth(val, 0.82F), sy, Config.ACCENT_BLUE, 0.82F);

                    float barX = px + 14;
                    float barY = sy + 15;
                    float barW = rightW - 28;
                    Render2D.roundedRect(barX, barY, barW, 5, 2.5F, 0xFF2B3145);

                    float ratio = (float) ns.fillAnim.get();
                    if (ratio > 0.01) {
                        Render2D.roundedRect(barX, barY, barW * ratio, 5, 2.5F, Config.ACCENT_PURPLE);
                    }

                    float knobSize = 4.5F + (float) ns.hoverAnim.get() * 1.5F;
                    Render2D.circle(barX + barW * ratio, barY + 2.5F, knobSize, Config.TEXT_WHITE);

                    sy += 36;
                }
            }

            GL11.glPopMatrix();
            super.drawScreen(mouseX, mouseY, partialTicks);
        }

        @Override
        protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
            int x = winX();
            int y = winY();
            int w = winW();
            int sidebarW = 128;
            int midW = 154;

            // Категории
            int cy = y + 56;
            for (Category cat : Category.values()) {
                if (mouseX >= x + 12 && mouseX <= x + sidebarW && mouseY >= cy - 4 && mouseY <= cy + 20) {
                    selectedCategory = cat;
                    selectedModule = null;
                    return;
                }
                cy += 28;
            }

            // Модули
            int mx = x + sidebarW + 18;
            int my = y + 46;
            for (Module m : ModuleManager.byCategory(selectedCategory)) {
                if (mouseX >= mx - 2 && mouseX <= mx + midW - 10 && mouseY >= my - 3 && mouseY <= my + 21) {
                    if (mouseButton == 0) selectedModule = m;
                    if (mouseButton == 1) m.toggle();
                    return;
                }
                my += 28;
            }

            // Настройки
            if (selectedModule != null) {
                int px = mx + midW + 4;
                int py = y + 14;
                int rightW = w - sidebarW - midW - 18;
                int sy = py + 52;

                for (BooleanSetting bs : selectedModule.booleans) {
                    if (mouseX >= px + rightW - 46 && mouseX <= px + rightW - 10 && mouseY >= sy - 3 && mouseY <= sy + 17) {
                        bs.value = !bs.value;
                        bs.anim.set(bs.value ? 1.0 : 0.0);
                        return;
                    }
                    sy += 26;
                }
                for (ModeSetting ms : selectedModule.modes) {
                    if (mouseX >= px + rightW - 90 && mouseX <= px + rightW - 12 && mouseY >= sy - 4 && mouseY <= sy + 18) {
                        ms.next();
                        return;
                    }
                    sy += 26;
                }
                for (NumberSetting ns : selectedModule.numbers) {
                    if (mouseX >= px + 14 && mouseX <= px + rightW - 14 && mouseY >= sy + 8 && mouseY <= sy + 24) {
                        double val = ns.min + (double) (mouseX - (px + 14)) / (rightW - 28) * (ns.max - ns.min);
                        ns.setValue(val);
                        draggingSetting = ns;
                        return;
                    }
                    sy += 36;
                }
            }

            super.mouseClicked(mouseX, mouseY, mouseButton);
        }

        @Override
        protected void mouseClickMove(int mouseX, int mouseY, int clickedMouseButton, long timeSinceLastClick) {
            if (draggingSetting != null) {
                int w = winW();
                int sidebarW = 128;
                int midW = 154;
                int px = winX() + sidebarW + 18 + midW + 4;
                int rightW = w - sidebarW - midW - 18;
                double val = draggingSetting.min + (double) (mouseX - (px + 14)) / (rightW - 28) * (draggingSetting.max - draggingSetting.min);
                draggingSetting.setValue(val);
            }
            super.mouseClickMove(mouseX, mouseY, clickedMouseButton, timeSinceLastClick);
        }

        @Override
        protected void mouseReleased(int mouseX, int mouseY, int state) {
            draggingSetting = null;
            super.mouseReleased(mouseX, mouseY, state);
        }

        @Override
        public boolean doesGuiPauseGame() {
            return false;
        }
    }

    // ==================== HUD (WESTRA RECODE STYLE) ====================
    public static class HudOverlay {
        private static final SimpleDateFormat TIME_FMT = new SimpleDateFormat("HH:mm");
        private static final AnimPool anims = new AnimPool();
        private static double displayHp = 20.0;
        private static String lastTargetName = "";

        public static void render(ScaledResolution sr) {
            Minecraft mc = Minecraft.getMinecraft();
            if (mc.player == null || mc.world == null || mc.gameSettings.showDebugInfo) return;

            long now = System.currentTimeMillis();
            float pulse = 0.75F + 0.25F * (float) Math.sin(now / 400.0);

            double hudIn = anims.get("hudIn", 0.0, 8.0).get();
            anims.get("hudIn", 0.0, 8.0).set(1.0);
            float slide = (float) ((1.0 - hudIn) * 30.0);

            String fps = "fps " + mc.getDebugFPS();
            String ping = "ping " + getPing(mc) + "ms";
            String tps = "tps 20,0";
            String coords = String.format("xyz %d %d %d",
                    (int) mc.player.posX, (int) mc.player.posY, (int) mc.player.posZ);
            String time = TIME_FMT.format(new Date());

            // 1. Верхняя широкая плашка (Westra Recode)
            String prefix = "Sora Recode";
            String stats = "  ·  " + fps + "  ·  " + ping + "  ·  " + tps + "  ·  " + coords + "  ·  " + time;

            float prefixW = Render2D.textWidth(prefix, 0.92F);
            float statsW = Render2D.textWidth(stats, 0.88F);
            int pw = (int) (prefixW + statsW + 48);
            int ph = 24;
            int px = 8 - (int) slide;
            int py = 8;

            Render2D.roundedRect(px, py, pw, ph, 12, Config.BG_PILL);
            Render2D.outlinedRoundedRect(px + 3, py + 3, 18, 18, 9, Config.ACCENT_RED, 0xFF1C2133);
            Render2D.drawSLogo(px + 12, py + 12, 7.5F, Config.ACCENT_RED);

            Render2D.textShadow(prefix, px + 26, py + 7, Config.TEXT_WHITE, 0.92F);
            Render2D.textShadow(stats, px + 26 + prefixW, py + 7, 0xFFB8C0D8, 0.88F);

            // 2. Пилюли статусов с иконками (Westra)
            int rowY = py + ph + 6;
            int curX = 8;

            curX = drawStatusPill(mc, curX, rowY, "Задержки", "0", 0, pulse) + 6;
            curX = drawStatusPill(mc, curX, rowY, "Клавиши", "0", 1, pulse) + 6;
            drawStatusPill(mc, curX, rowY, "Персонал", "0", 2, pulse);

            int row2Y = rowY + 25;
            int effectCount = mc.player.getActivePotionEffects().size();
            int effW = drawStatusPill(mc, 8, row2Y, "Эффекты", String.valueOf(effectCount), 3, pulse);

            // Если есть активный эффект — показываем как в Westra
            if (!mc.player.getActivePotionEffects().isEmpty()) {
                PotionEffect pe = mc.player.getActivePotionEffects().iterator().next();
                String effName = pe.getEffectName();
                if (effName.startsWith("effect.")) effName = effName.substring(7);
                int durSec = pe.getDuration() / 20;
                String dur = String.format("%d:%02d", durSec / 60, durSec % 60);

                Render2D.roundedRect(8, row2Y + 23, 150, 22, 10, Config.BG_PILL);
                Render2D.textShadow(effName, 16, row2Y + 30, Config.TEXT_WHITE, 0.82F);
                Render2D.textShadow(dur, 150 - 16 - Render2D.textWidth(dur, 0.80F), row2Y + 30, Config.ACCENT_BLUE, 0.80F);
            }

            drawStatusPill(mc, effW + 12, row2Y, "Окружение", String.valueOf(mc.world.loadedEntityList.size()), 4, pulse);

            // 3. Анимированный список активных модулей справа
            int modY = 8;
            for (Module m : ModuleManager.MODULES) {
                float anim = (float) m.toggleAnim.get();
                if (anim < 0.02F) continue;

                int tw = Render2D.textWidth(m.name, 0.84F);
                int bw = tw + 28;
                int bx = sr.getScaledWidth() - bw - 8 + (int) ((1F - anim) * 40F);

                Render2D.roundedRect(bx, modY, bw, 20, 10, (int) (anim * 0xD8101320));
                Render2D.circle(bx + 10, modY + 10, 3.2F, Config.ACCENT_RED);
                Render2D.textShadow(m.name, bx + 17, modY + 6, 0xFFFFFF, 0.84F);
                modY += 24;
            }

            // 4. TargetHUD внизу по центру
            Module targetHud = ModuleManager.byName("TargetHUD");
            if (targetHud != null && targetHud.toggled) {
                EntityLivingBase target = findTarget(mc);
                Anim ta = anims.get("targetAnim", 0.0, 10.0);
                ta.set(target != null ? 1.0 : 0.0);
                float tAnim = (float) ta.get();

                if (target != null && tAnim > 0.02F) {
                    if (!target.getName().equals(lastTargetName)) {
                        displayHp = target.getHealth();
                        lastTargetName = target.getName();
                    } else {
                        displayHp += (target.getHealth() - displayHp) * 0.15;
                    }
                    drawTargetHud(mc, sr, target, tAnim);
                }
            }
        }

        private static int drawStatusPill(Minecraft mc, int x, int y, String label, String value, int icon, float pulse) {
            float lw = Render2D.textWidth(label, 0.86F);
            float vw = Render2D.textWidth(value, 0.86F);
            int w = (int) (lw + vw + 46);
            int h = 20;

            Render2D.roundedRect(x, y, w, h, 10, Config.BG_PILL);
            Render2D.drawRing(x + 11, y + 10, 7.5F, 1.4F, (int) (pulse * 255) << 24 | (Config.ACCENT_BLUE & 0x00FFFFFF));
            Render2D.drawIcon(icon, x + 11, y + 10, 3.8F, Config.ACCENT_BLUE);

            Render2D.textShadow(label, x + 22, y + 6, Config.TEXT_WHITE, 0.86F);
            Render2D.textShadow(value, x + 22 + lw + 10, y + 6, Config.ACCENT_BLUE, 0.86F);
            return x + w;
        }

        private static void drawTargetHud(Minecraft mc, ScaledResolution sr, EntityLivingBase target, float anim) {
            int w = sr.getScaledWidth();
            int h = sr.getScaledHeight();

            float scale = 0.88F + 0.12F * anim;
            float boxW = 200;
            float boxH = 54;
            float x = (w - boxW) / 2F;
            float y = h - 82F + (1F - anim) * 12F;

            GL11.glPushMatrix();
            GlStateManager.translate(x + boxW / 2F, y + boxH / 2F, 0F);
            GlStateManager.scale(scale, scale, 1F);
            GlStateManager.translate(-(x + boxW / 2F), -(y + boxH / 2F), 0F);

            Render2D.softShadow(x, y, boxW, boxH, 12, 0x00000000);
            Render2D.outlinedRoundedRect(x, y, boxW, boxH, 12, 0xFF2B3147, (int) (anim * 0xF2101320));

            // Аватар (реальная голова игрока или иконка моба)
            float ax = x + 7;
            float ay = y + 8;
            float as = 38;

            Render2D.roundedRect(ax, ay, as, as, 9, 0xFF2A3048);

            if (target instanceof EntityPlayer) {
                try {
                    ResourceLocation skin = AbstractClientPlayer.getLocationSkin(target.getName());
                    AbstractClientPlayer.getDownloadImageSkin(skin, target.getName());
                    mc.getTextureManager().bindTexture(skin);
                    GlStateManager.color(1F, 1F, 1F, 1F);
                    Gui.drawScaledCustomSizeModalRect((int) (ax + 2), (int) (ay + 2), 8F, 8F, 8, 8, (int) (as - 4), (int) (as - 4), 64F, 64F);
                } catch (Exception ignored) {
                }
            } else {
                Render2D.circle(ax + as / 2F, ay + as / 2F, 13F, Config.ACCENT_RED);
                Render2D.circle(ax + as / 2F - 5, ay + as / 2F - 2, 2.2F, Config.TEXT_WHITE);
                Render2D.circle(ax + as / 2F + 5, ay + as / 2F - 2, 2.2F, Config.TEXT_WHITE);
            }

            // Имя и HP
            Render2D.textShadow(target.getName(), x + 52, y + 10, Config.TEXT_WHITE, 0.95F);
            String hpStr = String.format("%.1f", displayHp);
            Render2D.textShadow(hpStr, x + boxW - 12 - Render2D.textWidth(hpStr, 0.92F), y + 10, Config.ACCENT_BLUE, 0.92F);

            // Полоска здоровья с градиентом
            float barX = x + 52;
            float barY = y + 25;
            float barW = boxW - 66;
            Render2D.roundedRect(barX, barY, barW, 7, 3.5F, 0xFF23283B);

            float ratio = (float) Math.max(0.0, Math.min(1.0, displayHp / target.getMaxHealth()));
            if (ratio > 0.01F) {
                Render2D.gradientH(barX, barY, barW * ratio, 7, Config.ACCENT_BLUE, 0xFF8A9BFF);
            }

            // Дистанция
            float dist = mc.player.getDistance(target);
            Render2D.textShadow(String.format("%.1f м", dist), x + 52, y + 37, Config.TEXT_MUTED, 0.80F);

            GL11.glPopMatrix();
        }

        private static EntityLivingBase findTarget(Minecraft mc) {
            if (mc.pointedEntity instanceof EntityLivingBase) {
                EntityLivingBase e = (EntityLivingBase) mc.pointedEntity;
                if (e != mc.player) return e;
            }
            return null;
        }

        private static int getPing(Minecraft mc) {
            try {
                NetworkPlayerInfo info = mc.getConnection().getPlayerInfo(mc.player.getUniqueID());
                return info != null ? info.getResponseTime() : 0;
            } catch (Exception e) {
                return 0;
            }
        }
    }

    // ==================== UTIL ====================
    public static int interpolateColor(int c1, int c2, float t) {
        t = Math.max(0F, Math.min(1F, t));
        int a1 = (c1 >> 24 & 255), r1 = (c1 >> 16 & 255), g1 = (c1 >> 8 & 255), b1 = (c1 & 255);
        int a2 = (c2 >> 24 & 255), r2 = (c2 >> 16 & 255), g2 = (c2 >> 8 & 255), b2 = (c2 & 255);

        int a = (int) (a1 + (a2 - a1) * t);
        int r = (int) (r1 + (r2 - r1) * t);
        int g = (int) (g1 + (g2 - g1) * t);
        int b = (int) (b1 + (b2 - b1) * t);

        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    // ==================== EVENT HANDLER ====================
    public static class EventHandler {
        private boolean keyWasDown = false;

        @SubscribeEvent
        public void onGuiOpen(GuiOpenEvent event) {
            if (event.getGui() != null && event.getGui().getClass() == GuiMainMenu.class) {
                event.setGui(new GuiSoraMainMenu());
            }
        }

        @SubscribeEvent
        public void onClientTick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END) return;

            boolean down = Keyboard.isKeyDown(Config.CLICK_GUI_KEY);
            if (down && !keyWasDown) {
                Minecraft mc = Minecraft.getMinecraft();
                if (mc.currentScreen == null) {
                    mc.displayGuiScreen(new GuiSoraClickGui());
                }
            }
            keyWasDown = down;

            for (Module m : ModuleManager.MODULES) {
                if (m.toggled) m.onTick();
            }
        }

        @SubscribeEvent
        public void onOverlay(RenderGameOverlayEvent.Post event) {
            if (event.getType() != RenderGameOverlayEvent.ElementType.ALL) return;
            HudOverlay.render(new ScaledResolution(Minecraft.getMinecraft()));
        }

        @SubscribeEvent
        public void onRenderWorld(RenderWorldLastEvent event) {
            Module tracers = ModuleManager.byName("Tracers");
            if (tracers == null || !tracers.toggled) return;

            TracersModule tm = (TracersModule) tracers;
            Minecraft mc = Minecraft.getMinecraft();
            if (mc.player == null || mc.world == null) return;

            float partial = event.getPartialTicks();
            double px = mc.player.lastTickPosX + (mc.player.posX - mc.player.lastTickPosX) * partial;
            double py = mc.player.lastTickPosY + (mc.player.posY - mc.player.lastTickPosY) * partial;
            double pz = mc.player.lastTickPosZ + (mc.player.posZ - mc.player.lastTickPosZ) * partial;

            GlStateManager.pushMatrix();
            GlStateManager.enableBlend();
            GlStateManager.disableTexture2D();
            GlStateManager.disableDepth();
            GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
            GlStateManager.color(1F, 0.30F, 0.35F, 0.88F);

            for (Entity e : mc.world.loadedEntityList) {
                if (e == mc.player || e.isDead) continue;
                if (tm.onlyPlayers.value && !(e instanceof EntityPlayer)) continue;

                double ex = e.lastTickPosX + (e.posX - e.lastTickPosX) * partial - px;
                double ey = e.lastTickPosY + (e.posY - e.lastTickPosY) * partial - py + e.height * 0.6;
                double ez = e.lastTickPosZ + (e.posZ - e.lastTickPosZ) * partial - pz;

                GL11.glBegin(GL11.GL_LINES);
                GL11.glVertex3d(0, -0.2, 0);
                GL11.glVertex3d(ex, ey, ez);
                GL11.glEnd();
            }

            GlStateManager.enableDepth();
            GlStateManager.enableTexture2D();
            GlStateManager.disableBlend();
            GlStateManager.popMatrix();
        }
    }
}
