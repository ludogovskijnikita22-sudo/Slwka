package ru.sora;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.text.TextFormatting;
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
        modid = SoraMod.MODID,
        name = SoraMod.NAME,
        version = SoraMod.VERSION,
        acceptedMinecraftVersions = "[1.12.2]",
        clientSideOnly = true
)
public class SoraMod {
    public static final String MODID = "sora";
    public static final String NAME = "Sora";
    public static final String VERSION = "1.0";

    @Mod.Instance(MODID)
    public static SoraMod instance;

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        if (event.getSide().isClient()) {
            ModuleManager.init();
            MinecraftForge.EVENT_BUS.register(new EventHandler());
        }
    }

    // ==================== CONFIG ====================
    public static class Config {
        public static final int BG_DARK = 0xE6121520;
        public static final int BG_PANEL = 0xE61B1F2E;
        public static final int BG_PILL = 0xE6171B28;
        public static final int ACCENT_RED = 0xFFFF4D5A;
        public static final int ACCENT_BLUE = 0xFF4C6FFF;
        public static final int TEXT_WHITE = 0xFFFFFFFF;
        public static final int TEXT_MUTED = 0xFF8C93A8;
        public static final int BORDER = 0x335A6380;

        public static int CLICK_GUI_KEY = Keyboard.KEY_RSHIFT;
    }

    // ==================== CATEGORY ====================
    public enum Category {
        COMBAT("Combat"),
        MOVEMENT("Movement"),
        RENDER("Render"),
        PLAYER("Player"),
        MISC("Misc");

        public final String name;

        Category(String name) {
            this.name = name;
        }
    }

    // ==================== SETTINGS ====================
    public static class BooleanSetting {
        public final String name;
        public boolean value;

        public BooleanSetting(String name, boolean value) {
            this.name = name;
            this.value = value;
        }
    }

    public static class NumberSetting {
        public final String name;
        public double value, min, max, step;

        public NumberSetting(String name, double value, double min, double max, double step) {
            this.name = name;
            this.value = value;
            this.min = min;
            this.max = max;
            this.step = step;
        }

        public void setValue(double v) {
            double rounded = Math.round(v / step) * step;
            this.value = Math.max(min, Math.min(max, rounded));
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

        public final List<BooleanSetting> booleans = new ArrayList<>();
        public final List<NumberSetting> numbers = new ArrayList<>();
        public final List<ModeSetting> modes = new ArrayList<>();

        public Module(String name, String description, Category category) {
            this.name = name;
            this.description = description;
            this.category = category;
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
            } else {
                if (!mc.player.capabilities.isCreativeMode) {
                    mc.player.capabilities.allowFlying = false;
                    mc.player.capabilities.isFlying = false;
                }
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
        public SpeedModule() {
            super("Speed", "Ускорение движения", Category.MOVEMENT);
        }

        @Override
        public void onTick() {
            if (!toggled) return;
            Minecraft mc = Minecraft.getMinecraft();
            if (mc.player == null || mc.world == null) return;
            if (!mc.player.isSprinting()) mc.player.setSprinting(true);
            mc.player.motionX *= 1.04D;
            mc.player.motionZ *= 1.04D;
        }
    }

    public static class TracersModule extends Module {
        public final BooleanSetting onlyPlayers = addBool("Только игроки", true);

        public TracersModule() {
            super("Tracers", "Линии к сущностям / целям", Category.RENDER);
        }
    }

    public static class TargetHudModule extends Module {
        public final BooleanSetting showAvatar = addBool("Показывать аватар", true);

        public TargetHudModule() {
            super("TargetHUD", "Панель цели как в Westra", Category.RENDER);
            this.toggled = true;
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

    // ==================== RENDER UTILS ====================
    public static class RenderUtils {
        public static void drawRoundedRect(float x, float y, float w, float h, float r, int color) {
            float maxR = Math.min(w, h) / 2F;
            if (r > maxR) r = maxR;

            float a = (color >> 24 & 255) / 255F;
            float red = (color >> 16 & 255) / 255F;
            float green = (color >> 8 & 255) / 255F;
            float blue = (color & 255) / 255F;

            GL11.glPushMatrix();
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glColor4f(red, green, blue, a);

            GL11.glBegin(GL11.GL_QUADS);
            GL11.glVertex2f(x + r, y);
            GL11.glVertex2f(x + w - r, y);
            GL11.glVertex2f(x + w - r, y + h);
            GL11.glVertex2f(x + r, y + h);

            GL11.glVertex2f(x, y + r);
            GL11.glVertex2f(x + w, y + r);
            GL11.glVertex2f(x + w, y + h - r);
            GL11.glVertex2f(x, y + h - r);
            GL11.glEnd();

            drawCorner(x + r, y + r, r, 180, 270);
            drawCorner(x + w - r, y + r, r, 270, 360);
            drawCorner(x + w - r, y + h - r, r, 0, 90);
            drawCorner(x + r, y + h - r, r, 90, 180);

            GL11.glEnable(GL11.GL_TEXTURE_2D);
            GL11.glDisable(GL11.GL_BLEND);
            GL11.glPopMatrix();
        }

        private static void drawCorner(float cx, float cy, float r, int startDeg, int endDeg) {
            GL11.glBegin(GL11.GL_TRIANGLE_FAN);
            GL11.glVertex2f(cx, cy);
            for (int i = startDeg; i <= endDeg; i += 10) {
                double rad = Math.toRadians(i);
                GL11.glVertex2f(cx + (float) (Math.cos(rad) * r), cy + (float) (Math.sin(rad) * r));
            }
            GL11.glEnd();
        }

        public static void drawOutlineRounded(float x, float y, float w, float h, float r, int color) {
            drawRoundedRect(x, y, w, 1, 0.5F, color);
            drawRoundedRect(x, y + h - 1, w, 1, 0.5F, color);
            drawRoundedRect(x, y, 1, h, 0.5F, color);
            drawRoundedRect(x + w - 1, y, 1, h, 0.5F, color);
        }

        public static void drawSLogo(float cx, float cy, float scale, int color) {
            float r = 14F * scale;
            float thickness = 4F * scale;

            GL11.glPushMatrix();
            GL11.glTranslatef(cx, cy, 0);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);

            float a = (color >> 24 & 255) / 255F;
            float red = (color >> 16 & 255) / 255F;
            float g = (color >> 8 & 255) / 255F;
            float b = (color & 255) / 255F;
            GL11.glColor4f(red, g, b, a);

            GL11.glLineWidth(thickness);
            GL11.glBegin(GL11.GL_LINE_STRIP);
            for (int i = 0; i <= 12; i++) {
                double deg = Math.toRadians(250 - i * 15);
                GL11.glVertex2f((float) (Math.cos(deg) * r), (float) (-Math.sin(deg) * r - r * 0.55F));
            }
            for (int i = 0; i <= 12; i++) {
                double deg = Math.toRadians(70 + i * 15);
                GL11.glVertex2f((float) (Math.cos(deg) * r), (float) (-Math.sin(deg) * r + r * 0.55F));
            }
            GL11.glEnd();

            GL11.glEnable(GL11.GL_TEXTURE_2D);
            GL11.glDisable(GL11.GL_BLEND);
            GL11.glPopMatrix();
        }
    }

    // ==================== CLICK GUI ====================
    public static class GuiSoraClickGui extends GuiScreen {
        private Category selectedCategory = Category.COMBAT;
        private Module selectedModule = null;
        private NumberSetting draggingSetting = null;

        @Override
        public void drawScreen(int mouseX, int mouseY, float partialTicks) {
            drawDefaultBackground();

            int w = 520;
            int h = 300;
            int x = (width - w) / 2;
            int y = (height - h) / 2;

            RenderUtils.drawRoundedRect(x, y, w, h, 12, Config.BG_DARK);
            RenderUtils.drawOutlineRounded(x, y, w, h, 12, Config.BORDER);

            RenderUtils.drawSLogo(x + 30, y + 28, 1.2F, Config.ACCENT_RED);
            fontRenderer.drawStringWithShadow("Sora", x + 52, y + 20, Config.TEXT_WHITE);
            fontRenderer.drawStringWithShadow("1.12.2 • Singleplayer", x + 52, y + 32, Config.TEXT_MUTED);

            int cy = y + 70;
            for (Category cat : Category.values()) {
                boolean active = cat == selectedCategory;
                if (active) RenderUtils.drawRoundedRect(x + 10, cy - 4, 110, 22, 6, Config.BG_PANEL);
                int textCol = active ? Config.ACCENT_RED : Config.TEXT_MUTED;
                fontRenderer.drawStringWithShadow(cat.name, x + 22, cy, textCol);
                cy += 28;
            }

            List<Module> modules = ModuleManager.byCategory(selectedCategory);
            int my = y + 70;
            for (Module m : modules) {
                boolean hover = mouseX >= x + 130 && mouseX <= x + 280 && mouseY >= my - 4 && mouseY <= my + 18;
                if (hover || m == selectedModule) {
                    RenderUtils.drawRoundedRect(x + 128, my - 4, 150, 22, 6, Config.BG_PANEL);
                }
                int col = m.toggled ? Config.ACCENT_RED : Config.TEXT_WHITE;
                fontRenderer.drawStringWithShadow(m.name, x + 140, my, col);
                my += 28;
            }

            int px = x + 295;
            int py = y + 70;
            RenderUtils.drawRoundedRect(px - 10, py - 10, 220, h - 80, 10, Config.BG_PANEL);

            if (selectedModule == null) {
                RenderUtils.drawSLogo(px + 100, y + 145, 2.4F, Config.ACCENT_RED);
                fontRenderer.drawStringWithShadow("Выберите модуль", px + 70, y + 190, Config.TEXT_MUTED);
            } else {
                fontRenderer.drawStringWithShadow(selectedModule.name, px, py, Config.TEXT_WHITE);
                fontRenderer.drawStringWithShadow(selectedModule.description, px, py + 12, Config.TEXT_MUTED);
                int sy = py + 36;

                for (BooleanSetting bs : selectedModule.booleans) {
                    fontRenderer.drawStringWithShadow(bs.name, px, sy, Config.TEXT_WHITE);
                    int tx = px + 175;
                    RenderUtils.drawRoundedRect(tx, sy - 2, 24, 10, 5, Config.BG_DARK);
                    RenderUtils.drawRoundedRect(bs.value ? tx + 14 : tx + 2, sy - 4, 8, 8, 4,
                            bs.value ? Config.ACCENT_RED : Config.TEXT_MUTED);
                    sy += 22;
                }

                for (ModeSetting ms : selectedModule.modes) {
                    fontRenderer.drawStringWithShadow(ms.name + ": " + ms.current(), px, sy, Config.TEXT_WHITE);
                    sy += 20;
                }

                for (NumberSetting ns : selectedModule.numbers) {
                    fontRenderer.drawStringWithShadow(ns.name, px, sy, Config.TEXT_WHITE);
                    fontRenderer.drawStringWithShadow(String.format("%.2f", ns.value), px + 165, sy, Config.ACCENT_BLUE);
                    float barW = 190;
                    RenderUtils.drawRoundedRect(px, sy + 12, barW, 4, 2, Config.BG_DARK);
                    float fill = (float) ((ns.value - ns.min) / (ns.max - ns.min)) * barW;
                    RenderUtils.drawRoundedRect(px, sy + 12, fill, 4, 2, Config.ACCENT_RED);
                    sy += 34;
                }
            }

            super.drawScreen(mouseX, mouseY, partialTicks);
        }

        @Override
        protected void mouseClicked(int mouseX, int mouseY, int mouseButton) {
            int w = 520, h = 300;
            int x = (width - w) / 2;
            int y = (height - h) / 2;

            int cy = y + 70;
            for (Category cat : Category.values()) {
                if (mouseX >= x + 10 && mouseX <= x + 120 && mouseY >= cy - 4 && mouseY <= cy + 18) {
                    selectedCategory = cat;
                    selectedModule = null;
                    return;
                }
                cy += 28;
            }

            List<Module> modules = ModuleManager.byCategory(selectedCategory);
            int my = y + 70;
            for (Module m : modules) {
                if (mouseX >= x + 128 && mouseX <= x + 280 && mouseY >= my - 4 && mouseY <= my + 18) {
                    if (mouseButton == 0) selectedModule = m;
                    if (mouseButton == 1) m.toggle();
                    return;
                }
                my += 28;
            }

            if (selectedModule != null) {
                int px = x + 295;
                int py = y + 70;
                int sy = py + 36;

                for (BooleanSetting bs : selectedModule.booleans) {
                    if (mouseX >= px + 170 && mouseX <= px + 204 && mouseY >= sy - 6 && mouseY <= sy + 12) {
                        bs.value = !bs.value;
                        return;
                    }
                    sy += 22;
                }
                for (ModeSetting ms : selectedModule.modes) {
                    if (mouseX >= px && mouseX <= px + 190 && mouseY >= sy - 4 && mouseY <= sy + 14) {
                        ms.next();
                        return;
                    }
                    sy += 20;
                }

                for (NumberSetting ns : selectedModule.numbers) {
                    if (mouseX >= px && mouseX <= px + 190 && mouseY >= sy + 8 && mouseY <= sy + 18) {
                        double val = ns.min + (double) (mouseX - px) / 190D * (ns.max - ns.min);
                        ns.setValue(val);
                        draggingSetting = ns;
                        return;
                    }
                    sy += 34;
                }
            }

            super.mouseClicked(mouseX, mouseY, mouseButton);
        }

        @Override
        protected void mouseClickMove(int mouseX, int mouseY, int clickedMouseButton, long timeSinceLastClick) {
            if (draggingSetting != null) {
                int w = 520;
                int x = (width - w) / 2;
                int px = x + 295;
                double val = draggingSetting.min + (double) (mouseX - px) / 190D * (draggingSetting.max - draggingSetting.min);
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

    // ==================== HUD ====================
    public static class HudOverlay {
        private static final SimpleDateFormat TIME_FMT = new SimpleDateFormat("HH:mm");

        public static void render(ScaledResolution sr) {
            Minecraft mc = Minecraft.getMinecraft();
            if (mc.player == null || mc.world == null || mc.gameSettings.showDebugInfo) return;

            String fps = "fps " + mc.getDebugFPS();
            String ping = "ping " + getPing(mc);
            String tps = "tps 20,0";
            String coords = String.format("xyz %d %d %d",
                    (int) mc.player.posX, (int) mc.player.posY, (int) mc.player.posZ);
            String time = TIME_FMT.format(new Date());

            String topText = TextFormatting.WHITE + "Sora" + TextFormatting.GRAY + "  ·  "
                    + fps + "  ·  " + ping + "  ·  " + tps + "  ·  " + coords + "  ·  " + time;

            float topW = mc.fontRenderer.getStringWidth(topText) + 44;
            float topH = 18;
            float topX = 8;
            float topY = 8;

            RenderUtils.drawRoundedRect(topX, topY, topW, topH, 9, Config.BG_PILL);
            RenderUtils.drawSLogo(topX + 14, topY + 9, 0.35F, Config.ACCENT_RED);
            mc.fontRenderer.drawStringWithShadow(topText, topX + 26, topY + 5, Config.TEXT_WHITE);

            int my = (int) (topY + topH + 8);
            for (Module m : ModuleManager.MODULES) {
                if (!m.toggled) continue;
                String text = m.name;
                int tw = mc.fontRenderer.getStringWidth(text);
                RenderUtils.drawRoundedRect(8, my, tw + 24, 16, 8, Config.BG_PILL);
                RenderUtils.drawRoundedRect(12, my + 5, 6, 6, 3, Config.ACCENT_RED);
                mc.fontRenderer.drawStringWithShadow(text, 22, my + 4, Config.TEXT_WHITE);
                my += 20;
            }

            int pillX = 8;
            int pillY = my + 6;
            pillY = drawPill(mc, pillX, pillY, "Эффекты", String.valueOf(mc.player.getActivePotionEffects().size()));
            drawPill(mc, pillX, pillY + 4, "Окружение", String.valueOf(mc.world.loadedEntityList.size()));

            Module targetHud = ModuleManager.byName("TargetHUD");
            if (targetHud != null && targetHud.toggled) {
                EntityLivingBase target = findTarget(mc);
                if (target != null) {
                    drawTargetHud(mc, sr, target);
                }
            }
        }

        private static int drawPill(Minecraft mc, int x, int y, String label, String value) {
            String text = label + "  " + value;
            int tw = mc.fontRenderer.getStringWidth(text);
            RenderUtils.drawRoundedRect(x, y, tw + 34, 18, 9, Config.BG_PILL);
            RenderUtils.drawRoundedRect(x + 6, y + 5, 8, 8, 4, Config.ACCENT_BLUE);
            mc.fontRenderer.drawStringWithShadow(label, x + 18, y + 5, Config.TEXT_WHITE);
            mc.fontRenderer.drawStringWithShadow(value, x + 18 + mc.fontRenderer.getStringWidth(label) + 10, y + 5, Config.ACCENT_BLUE);
            return y + 22;
        }

        private static void drawTargetHud(Minecraft mc, ScaledResolution sr, EntityLivingBase target) {
            int w = sr.getScaledWidth();
            int h = sr.getScaledHeight();

            float boxW = 190;
            float boxH = 42;
            float x = (w - boxW) / 2F;
            float y = h - 70;

            RenderUtils.drawRoundedRect(x, y, boxW, boxH, 10, Config.BG_PILL);
            RenderUtils.drawRoundedRect(x + 6, y + 6, 30, 30, 8, Config.ACCENT_RED);

            String name = target.getName();
            mc.fontRenderer.drawStringWithShadow(name, x + 44, y + 8, Config.TEXT_WHITE);

            String hp = String.format("%.1f", target.getHealth());
            mc.fontRenderer.drawStringWithShadow(hp, x + boxW - 30, y + 8, Config.ACCENT_BLUE);

            float barX = x + 44;
            float barY = y + 22;
            float barW = boxW - 54;
            RenderUtils.drawRoundedRect(barX, barY, barW, 7, 3.5F, Config.BG_DARK);
            float ratio = Math.max(0F, Math.min(1F, target.getHealth() / target.getMaxHealth()));
            RenderUtils.drawRoundedRect(barX, barY, barW * ratio, 7, 3.5F, Config.ACCENT_BLUE);

            float dist = mc.player.getDistance(target);
            mc.fontRenderer.drawStringWithShadow(String.format("%.1f м", dist), x + 44, y + 31, Config.TEXT_MUTED);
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

    // ==================== EVENT HANDLER ====================
    public static class EventHandler {
        private boolean keyWasDown = false;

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
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glLineWidth(2F);

            for (Entity e : mc.world.loadedEntityList) {
                if (e == mc.player || e.isDead) continue;
                if (tm.onlyPlayers.value && !(e instanceof EntityPlayer)) continue;

                double ex = e.lastTickPosX + (e.posX - e.lastTickPosX) * partial - px;
                double ey = e.lastTickPosY + (e.posY - e.lastTickPosY) * partial - py + e.height * 0.6;
                double ez = e.lastTickPosZ + (e.posZ - e.lastTickPosZ) * partial - pz;

                GL11.glColor4f(1F, 0.30F, 0.35F, 0.85F);
                GL11.glBegin(GL11.GL_LINES);
                GL11.glVertex3d(0, -0.2, 0);
                GL11.glVertex3d(ex, ey, ez);
                GL11.glEnd();
            }

            GL11.glEnable(GL11.GL_DEPTH_TEST);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            GL11.glDisable(GL11.GL_BLEND);
            GlStateManager.popMatrix();
        }
    }
}
