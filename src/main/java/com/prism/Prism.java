package com.prism;

/*
 * ╔══════════════════════════════════════════════════════════════════╗
 * ║  Prism — клиентский мод для Minecraft Forge 1.12.2               ║
 * ║                                                                  ║
 * ║  ФОНОВАЯ КАРТИНКА (bg.png) ИСПОЛЬЗУЕТСЯ ТОЛЬКО В ГЛАВНОМ МЕНЮ:   ║
 * ║    src/main/resources/assets/prism/textures/gui/bg.png           ║
 * ║                                                                  ║
 * ║  В GuiPrism фон НЕ рисуется (как ты просил).                     ║
 * ╚══════════════════════════════════════════════════════════════════╝
 */

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import javax.imageio.ImageIO;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.resources.IResource;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;

import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.SidedProxy;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;

@Mod(modid = Prism.MODID, name = Prism.NAME, version = Prism.VERSION,
     acceptedMinecraftVersions = "[1.12.2]")
public class Prism {

    public static final String MODID   = "prism";
    public static final String NAME    = "Prism";
    public static final String VERSION = "1.0.0";

    public static final Logger LOGGER = LogManager.getLogger(MODID);

    @SidedProxy(clientSide = "com.prism.Prism$ClientProxy",
                serverSide = "com.prism.Prism$CommonProxy")
    public static CommonProxy proxy;

    public static final List<Module> modules = new ArrayList<Module>();

    /* ===================== Forge handlers ===================== */

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        LOGGER.info("Prism preInit");
        proxy.preInit(event);
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        proxy.init(event);
    }

    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        proxy.postInit(event);
    }

    /* ===================== CommonProxy ===================== */

    public static class CommonProxy {
        public void preInit(FMLPreInitializationEvent event) {}
        public void init(FMLInitializationEvent event) {}
        public void postInit(FMLPostInitializationEvent event) {}
    }

    /* ===================== ClientProxy ===================== */

    @SideOnly(Side.CLIENT)
    public static class ClientProxy extends CommonProxy {

        public static KeyBinding keyMenu;
        public static KeyBinding keyHud;

        private float savedGamma = -1f;
        private boolean fullbrightActive = false;
        private boolean smoothCamActive = false;
        private boolean savedSmoothCam = false;
        private static float hudAlpha = 0f;

        @Override
        public void preInit(FMLPreInitializationEvent event) {
            super.preInit(event);

            keyMenu = new KeyBinding("Открыть меню Prism", Keyboard.KEY_RSHIFT, "Prism");
            keyHud  = new KeyBinding("Вкл/выкл HUD", Keyboard.KEY_H, "Prism");
            ClientRegistry.registerKeyBinding(keyMenu);
            ClientRegistry.registerKeyBinding(keyHud);

            Module mHud = new Module("HUD");
            mHud.enabled = true;
            Prism.modules.add(mHud);
            Prism.modules.add(new Module("Fullbright"));
            Prism.modules.add(new Module("Smooth Camera"));
            Prism.modules.add(new Module("Crosshair"));
        }

        @Override
        public void init(FMLInitializationEvent event) {
            super.init(event);
            MinecraftForge.EVENT_BUS.register(this);
        }

        /* -------- Ввод -------- */

        @SubscribeEvent
        public void onKeyInput(InputEvent.KeyInputEvent event) {
            Minecraft mc = Minecraft.getMinecraft();

            if (keyMenu.isPressed()) {
                if (mc.currentScreen == null) {
                    mc.displayGuiScreen(new GuiPrism());
                } else if (mc.currentScreen instanceof GuiPrism) {
                    ((GuiPrism) mc.currentScreen).requestClose();
                }
            }

            if (keyHud.isPressed()) {
                for (Module m : Prism.modules) {
                    if (m.name.equals("HUD")) { m.toggle(); break; }
                }
            }
        }

        /* -------- Тик -------- */

        @SubscribeEvent
        public void onClientTick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END) return;
            Minecraft mc = Minecraft.getMinecraft();
            if (mc.gameSettings == null) return;

            boolean fbOn = false;
            for (Module m : Prism.modules) {
                if (m.name.equals("Fullbright") && m.enabled) { fbOn = true; break; }
            }
            if (fbOn) {
                if (!fullbrightActive) {
                    savedGamma = mc.gameSettings.gammaSetting;
                    fullbrightActive = true;
                }
                mc.gameSettings.gammaSetting = 10.0F;
            } else if (fullbrightActive) {
                mc.gameSettings.gammaSetting = savedGamma;
                fullbrightActive = false;
            }

            boolean scOn = false;
            for (Module m : Prism.modules) {
                if (m.name.equals("Smooth Camera") && m.enabled) { scOn = true; break; }
            }
            if (scOn) {
                if (!smoothCamActive) {
                    savedSmoothCam = mc.gameSettings.smoothCamera;
                    smoothCamActive = true;
                }
                mc.gameSettings.smoothCamera = true;
            } else if (smoothCamActive) {
                mc.gameSettings.smoothCamera = savedSmoothCam;
                smoothCamActive = false;
            }
        }

        /* -------- Фон ТОЛЬКО в главном меню Minecraft -------- */

        @SubscribeEvent
        public void onBackground(GuiScreenEvent.BackgroundDrawnEvent event) {
            if (!(event.getGui() instanceof GuiMainMenu)) return;
            Minecraft mc = Minecraft.getMinecraft();
            ScaledResolution sr = new ScaledResolution(mc);
            RenderUtils.drawTexturedRoundedCover(
                    new ResourceLocation("prism", "textures/gui/bg.png"),
                    sr.getScaledWidth(), sr.getScaledHeight(),
                    1.0f, 0xFFFFFFFF);
        }

        /* -------- Кроссхейр -------- */

        @SubscribeEvent
        public void onRenderOverlayPre(RenderGameOverlayEvent.Pre event) {
            if (event.getType() != RenderGameOverlayEvent.ElementType.CROSSHAIRS) return;
            for (Module m : Prism.modules) {
                if (m.name.equals("Crosshair") && m.enabled) {
                    event.setCanceled(true);
                    renderCustomCrosshair();
                    return;
                }
            }
        }

        private void renderCustomCrosshair() {
            Minecraft mc = Minecraft.getMinecraft();
            if (mc.player == null) return;

            ScaledResolution sr = new ScaledResolution(mc);
            double cx = sr.getScaledWidth()  / 2.0;
            double cy = sr.getScaledHeight() / 2.0;

            RenderUtils.drawRoundedRect(cx - 4, cy - 1, 8, 2, 1, 0xFFFFFFFF);
            RenderUtils.drawRoundedRect(cx - 1, cy - 4, 2, 8, 1, 0xFFFFFFFF);
        }

        /* -------- HUD -------- */

        @SubscribeEvent
        public void onRenderOverlay(RenderGameOverlayEvent.Post event) {
            if (event.getType() != RenderGameOverlayEvent.ElementType.TEXT) return;
            Minecraft mc = Minecraft.getMinecraft();
            if (mc.player == null || mc.fontRenderer == null) return;

            boolean hudOn = false;
            for (Module m : Prism.modules) {
                if (m.name.equals("HUD") && m.enabled) { hudOn = true; break; }
            }

            float target = hudOn ? 1f : 0f;
            hudAlpha += (target - hudAlpha) * 0.15f;
            if (hudAlpha < 0.01f) return;

            ScaledResolution sr = new ScaledResolution(mc);
            int h = sr.getScaledHeight();
            int alpha = (int) (hudAlpha * 255);
            if (alpha <= 0) return;

            String logo = "Prism";
            int logoW = mc.fontRenderer.getStringWidth(logo);
            int badgeW = logoW + 20;
            int badgeH = 20;
            int badgeX = 8, badgeY = 8;

            RenderUtils.drawRoundedRectGradient(badgeX, badgeY, badgeW, badgeH, 6,
                    (alpha << 24) | 0xA78BFA,
                    (alpha << 24) | 0xF472B6);
            mc.fontRenderer.drawString(logo, badgeX + 10, badgeY + 6,
                    (alpha << 24) | 0xFFFFFF);

            int modY = badgeY + badgeH + 4;
            for (Module m : Prism.modules) {
                if (!m.enabled || m.name.equals("HUD")) continue;
                int modW = mc.fontRenderer.getStringWidth(m.name) + 16;
                RenderUtils.drawRoundedRect(badgeX, modY, modW, 16, 6,
                        (alpha << 24) | 0x1E1838);
                mc.fontRenderer.drawString(m.name, badgeX + 8, modY + 4,
                        (alpha << 24) | 0xE0D8FF);
                modY += 20;
            }

            int fps = Minecraft.getDebugFPS();
            int px = (int) mc.player.posX;
            int py = (int) mc.player.posY;
            int pz = (int) mc.player.posZ;
            String info1 = "FPS: " + fps;
            String info2 = "XYZ: " + px + ", " + py + ", " + pz;
            int infoW = Math.max(mc.fontRenderer.getStringWidth(info1),
                                 mc.fontRenderer.getStringWidth(info2)) + 16;
            int infoH = 30;
            int infoX = 8;
            int infoY = h - infoH - 8;

            RenderUtils.drawRoundedRect(infoX, infoY, infoW, infoH, 6,
                    (alpha << 24) | 0x1E1838);
            mc.fontRenderer.drawString(info1, infoX + 8, infoY + 4,
                    (alpha << 24) | 0xE0D8FF);
            mc.fontRenderer.drawString(info2, infoX + 8, infoY + 16,
                    (alpha << 24) | 0xE0D8FF);
        }

        /* -------- Наймтеги: игроки -------- */

        @SubscribeEvent
        public void onRenderPlayerName(RenderPlayerEvent.Specials.Post event) {
            EntityPlayer player = event.getEntityPlayer();
            if (player == null) return;
            renderCustomNametag(player, event.getX(), event.getY(), event.getZ());
        }

        /* -------- Наймтеги: мобы -------- */

        @SubscribeEvent
        public void onRenderLivingName(RenderLivingEvent.Specials.Post event) {
            EntityLivingBase entity = event.getEntity();
            if (entity instanceof EntityPlayer) return;
            renderCustomNametag(entity, event.getX(), event.getY(), event.getZ());
        }

        private void renderCustomNametag(EntityLivingBase entity,
                                         double x, double y, double z) {
            Minecraft mc = Minecraft.getMinecraft();
            if (mc.player == null || entity == null) return;
            if (entity == mc.player) return;

            String name = entity.getName();
            float health = entity.getHealth();
            float maxHealth = entity.getMaxHealth();

            RenderManager rm = mc.getRenderManager();
            if (rm == null || rm.options == null || rm.options.hideGUI) return;

            GlStateManager.pushMatrix();
            GlStateManager.translate((float) x,
                    (float) y + entity.height + 0.5F,
                    (float) z);
            GlStateManager.rotate(-rm.playerViewY, 0.0F, 1.0F, 0.0F);
            GlStateManager.rotate((rm.options.thirdPersonView == 2 ? -1 : 1)
                    * rm.playerViewX, 1.0F, 0.0F, 0.0F);
            GlStateManager.scale(-0.025F, -0.025F, 0.025F);
            GlStateManager.disableLighting();
            GlStateManager.depthMask(false);
            GlStateManager.enableBlend();
            GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
            GlStateManager.disableTexture2D();

            int nameW = mc.fontRenderer.getStringWidth(name);
            int padX = 8;
            int boxW = nameW + padX * 2;
            int boxH = 22;

            RenderUtils.drawRoundedRectGradient(-boxW / 2f, -boxH,
                    boxW, boxH, 6,
                    0xCC1E1838, 0xCC0B0A2E);

            float hpPct = Math.max(0f, Math.min(1f, health / maxHealth));
            int hpColor = RenderUtils.interpolateColor(0xF472B6, 0xA78BFA, hpPct);
            RenderUtils.drawRoundedRect(-boxW / 2f + 4, -6, boxW - 8, 3, 1.5,
                    0xCC444444);
            RenderUtils.drawRoundedRect(-boxW / 2f + 4, -6,
                    (boxW - 8) * hpPct, 3, 1.5, hpColor);

            GlStateManager.enableTexture2D();
            mc.fontRenderer.drawStringWithShadow(name,
                    -nameW / 2, -boxH + 4, 0xE8D8FF);
            GlStateManager.depthMask(true);
            GlStateManager.enableLighting();
            GlStateManager.disableBlend();
            GlStateManager.popMatrix();
        }
    }

    /* ===================== Module ===================== */

    public static class Module {
        public String name;
        public boolean enabled;

        public Module(String name) {
            this.name = name;
            this.enabled = false;
        }

        public void toggle() {
            enabled = !enabled;
            if (enabled) onEnable(); else onDisable();
        }

        public void onEnable()  {}
        public void onDisable() {}
        public void onRender()  {}
        public void onUpdate()  {}
    }

    /* ===================== GuiPrism (без фоновой картинки) ===================== */

    @SideOnly(Side.CLIENT)
    public static class GuiPrism extends GuiScreen {

        private static final String[] TABS = { "Combat", "Visuals", "Misc" };

        private long openTime;
        private long closeTime;
        private long tabChangeTime;
        private int  currentTab = 0;
        private int  previousTab = 0;
        private boolean closing = false;

        private final Map<String, Float> hoverAnim  = new HashMap<String, Float>();
        private final Map<String, Float> toggleAnim = new HashMap<String, Float>();

        public GuiPrism() {
            this.openTime = System.currentTimeMillis();
            this.tabChangeTime = this.openTime;
            this.closing = false;
        }

        @Override
        public void initGui() {
            hoverAnim.clear();
            toggleAnim.clear();
            for (Module m : Prism.modules) {
                toggleAnim.put(m.name, m.enabled ? 1f : 0f);
            }
        }

        public void requestClose() {
            if (!closing) {
                closing = true;
                closeTime = System.currentTimeMillis();
            }
        }

        public boolean isClosing() { return closing; }

        @Override
        public void handleKeyboardInput() throws IOException {
            if (Keyboard.getEventKey() == Keyboard.KEY_ESCAPE
                    && Keyboard.getEventKeyState()) {
                requestClose();
                return;
            }
            super.handleKeyboardInput();
        }

        @Override
        public boolean doesGuiPauseGame() { return false; }

        @Override
        public void drawScreen(int mouseX, int mouseY, float partialTicks) {
            long now = System.currentTimeMillis();

            float openProgress = RenderUtils.clamp((now - openTime) / 300f, 0f, 1f);
            float openEase = RenderUtils.easeOutCubic(openProgress);

            if (closing) {
                float cp = RenderUtils.clamp((now - closeTime) / 150f, 0f, 1f);
                if (cp >= 1f) {
                    mc.displayGuiScreen(null);
                    return;
                }
                openEase = 1f - cp;
            }

            ScaledResolution sr = new ScaledResolution(mc);
            int w = sr.getScaledWidth();
            int h = sr.getScaledHeight();

            // Затемнение фона игры (без картинки)
            RenderUtils.drawRoundedRect(0, 0, w, h, 0,
                    ((int) (0x88 * openEase) << 24));

            float contentScale = 0.92f + 0.08f * openEase;

            GlStateManager.pushMatrix();
            GlStateManager.translate(w / 2f, h / 2f, 0);
            GlStateManager.scale(contentScale, contentScale, 1f);
            GlStateManager.translate(-w / 2f, -h / 2f, 0);

            float invScale = 1f / contentScale;
            float lmx = (mouseX - w / 2f) * invScale + w / 2f;
            float lmy = (mouseY - h / 2f) * invScale + h / 2f;

            float leftX = 40;
            float leftY = 60;
            float leftW = 220;
            float leftH = h - 120;

            RenderUtils.drawSoftShadow(leftX, leftY, leftW, leftH, 12,
                    ((int) (0x55 * openEase) << 24));
            RenderUtils.drawRoundedRect(leftX, leftY, leftW, leftH, 12,
                    ((int) (0xAA * openEase) << 24) | 0x120E24);

            float pulse = (float) (Math.sin(now / 500.0) * 0.5 + 0.5);
            float glowSize = 44 + 10 * pulse;
            int glowAlpha = (int) ((0.15f + 0.25f * pulse) * 255 * openEase);
            RenderUtils.drawRoundedRect(
                    leftX + leftW / 2f - glowSize / 2f,
                    leftY + 24 - glowSize / 2f + 12,
                    glowSize, glowSize, glowSize / 2f,
                    (glowAlpha << 24) | 0xA78BFA);

            String logo = "PRISM";
            int logoW = fontRenderer.getStringWidth(logo);
            fontRenderer.drawString(logo,
                    (int) (leftX + (leftW - logoW) / 2f),
                    (int) (leftY + 16),
                    ((int) (openEase * 255) << 24) | 0xE8D8FF);

            for (int i = 0; i < TABS.length; i++) {
                float tabY = leftY + 80 + i * 40;
                String key = "tab_" + i;

                boolean hovered = lmx >= leftX + 10 && lmx <= leftX + leftW - 10
                        && lmy >= tabY && lmy <= tabY + 32;
                float hover = getAnim(hoverAnim, key, 0f, hovered ? 1f : 0f);

                int baseColor;
                if (i == currentTab) {
                    baseColor = 0xA78BFA;
                } else {
                    baseColor = RenderUtils.interpolateColor(
                            0x2A2450, 0x5B4B9E, hover);
                }
                int tabColor = ((int) (0xCC * openEase) << 24) | (baseColor & 0xFFFFFF);

                RenderUtils.drawRoundedRect(leftX + 10, tabY, leftW - 20, 32, 8, tabColor);

                int textColor = (i == currentTab)
                        ? (((int) (openEase * 255) << 24) | 0xFFFFFF)
                        : (((int) ((0x80 + hover * 0x70) * openEase) << 24) | 0xFFFFFF);
                fontRenderer.drawString(TABS[i],
                        (int) (leftX + 26),
                        (int) (tabY + 12),
                        textColor);
            }

            float rightX = leftX + leftW + 20;
            float rightY = 60;
            float rightW = w - rightX - 40;
            float rightH = h - 120;

            RenderUtils.drawSoftShadow(rightX, rightY, rightW, rightH, 12,
                    ((int) (0x55 * openEase) << 24));
            RenderUtils.drawRoundedRect(rightX, rightY, rightW, rightH, 12,
                    ((int) (0xAA * openEase) << 24) | 0x120E24);

            float tabT = RenderUtils.clamp(
                    (now - tabChangeTime) / 200f, 0f, 1f);
            float slideX = (1f - RenderUtils.easeOutCubic(tabT)) * 20f;

            List<Module> visible = getModulesForTab(currentTab);
            float modX = rightX + 20 + slideX;
            float modY = rightY + 30;
            float modW = rightW - 40;
            float modH = 44;

            for (int i = 0; i < visible.size(); i++) {
                Module m = visible.get(i);
                float y = modY + i * (modH + 8);

                boolean hovered = lmx >= modX && lmx <= modX + modW
                        && lmy >= y && lmy <= y + modH;
                float hover = getAnim(hoverAnim, m.name + "_hover", 0f,
                        hovered ? 1f : 0f);
                float toggle = getAnim(toggleAnim, m.name,
                        m.enabled ? 1f : 0f, m.enabled ? 1f : 0f);

                int bgBase = RenderUtils.interpolateColor(
                        0x1E1838, 0x3A2A6E, hover);
                int bgColor = ((int) ((0x90) * openEase) << 24) | (bgBase & 0xFFFFFF);
                RenderUtils.drawRoundedRect(modX, y, modW, modH, 10, bgColor);

                fontRenderer.drawString(m.name,
                        (int) (modX + 16),
                        (int) (y + 16),
                        ((int) (openEase * 255) << 24) | 0xE0D8FF);

                float swW = 40, swH = 20;
                float swX = modX + modW - swW - 16;
                float swY = y + (modH - swH) / 2f;

                int track = RenderUtils.interpolateColor(
                        0x444444, 0xF472B6, toggle);
                RenderUtils.drawRoundedRect(swX, swY, swW, swH, 10,
                        ((int) (openEase * 255) << 24) | (track & 0xFFFFFF));

                float knobX = swX + 2 + (swW - swH) * toggle;
                RenderUtils.drawRoundedRect(knobX, swY + 2, swH - 4, swH - 4,
                        (swH - 4) / 2f,
                        ((int) (openEase * 255) << 24) | 0xFFFFFF);
            }

            String hint = "Right Shift — закрыть";
            int hintW = fontRenderer.getStringWidth(hint);
            fontRenderer.drawString(hint,
                    (w - hintW) / 2,
                    h - 30,
                    ((int) (openEase * 200) << 24) | 0xAAAAAA);

            GlStateManager.popMatrix();

            super.drawScreen(mouseX, mouseY, partialTicks);
        }

        @Override
        protected void mouseClicked(int mouseX, int mouseY, int mouseButton)
                throws IOException {

            if (closing || mouseButton != 0) {
                super.mouseClicked(mouseX, mouseY, mouseButton);
                return;
            }

            ScaledResolution sr = new ScaledResolution(mc);
            int w = sr.getScaledWidth();
            int h = sr.getScaledHeight();

            long now = System.currentTimeMillis();
            float openProgress = RenderUtils.clamp((now - openTime) / 300f, 0f, 1f);
            float openEase = RenderUtils.easeOutCubic(openProgress);
            float contentScale = 0.92f + 0.08f * openEase;
            float invScale = 1f / contentScale;
            float lmx = (mouseX - w / 2f) * invScale + w / 2f;
            float lmy = (mouseY - h / 2f) * invScale + h / 2f;

            float leftX = 40, leftY = 60, leftW = 220;

            for (int i = 0; i < TABS.length; i++) {
                float tabY = leftY + 80 + i * 40;
                if (lmx >= leftX + 10 && lmx <= leftX + leftW - 10
                        && lmy >= tabY && lmy <= tabY + 32) {
                    if (currentTab != i) {
                        previousTab = currentTab;
                        currentTab = i;
                        tabChangeTime = System.currentTimeMillis();
                    }
                    return;
                }
            }

            float rightX = leftX + leftW + 20;
            float rightY = 60;
            float rightW = w - rightX - 40;
            float modX = rightX + 20;
            float modY = rightY + 30;
            float modW = rightW - 40;
            float modH = 44;

            List<Module> visible = getModulesForTab(currentTab);
            for (int i = 0; i < visible.size(); i++) {
                Module m = visible.get(i);
                float y = modY + i * (modH + 8);
                if (lmx >= modX && lmx <= modX + modW
                        && lmy >= y && lmy <= y + modH) {
                    m.toggle();
                    return;
                }
            }

            super.mouseClicked(mouseX, mouseY, mouseButton);
        }

        private List<Module> getModulesForTab(int tab) {
            List<Module> res = new ArrayList<Module>();
            for (Module m : Prism.modules) {
                if (tab == 0 && m.name.equals("Crosshair"))         res.add(m);
                if (tab == 1 && (m.name.equals("HUD")
                              || m.name.equals("Fullbright")))      res.add(m);
                if (tab == 2 && m.name.equals("Smooth Camera"))      res.add(m);
            }
            return res;
        }

        private static float getAnim(Map<String, Float> map, String key,
                                     float def, float target) {
            Float cur = map.get(key);
            float c = (cur == null) ? def : cur.floatValue();
            c += (target - c) * 0.25f;
            map.put(key, Float.valueOf(c));
            return c;
        }
    }

    /* ===================== RenderUtils ===================== */

    @SideOnly(Side.CLIENT)
    public static class RenderUtils {

        private static final Map<ResourceLocation, int[]> IMG_DIM_CACHE =
                new HashMap<ResourceLocation, int[]>();

        public static float lerp(float a, float b, float t) {
            return a + (b - a) * t;
        }

        public static float easeOutCubic(float t) {
            float f = 1f - t;
            return 1f - f * f * f;
        }

        public static float clamp(float v, float min, float max) {
            return v < min ? min : (v > max ? max : v);
        }

        public static int interpolateColor(int a, int b, float t) {
            int aA = (a >> 24) & 0xFF;
            int rA = (a >> 16) & 0xFF;
            int gA = (a >>  8) & 0xFF;
            int bA =  a        & 0xFF;
            int aB = (b >> 24) & 0xFF;
            int rB = (b >> 16) & 0xFF;
            int gB = (b >>  8) & 0xFF;
            int bB =  b        & 0xFF;
            int a2 = (int) (aA + (aB - aA) * t);
            int r2 = (int) (rA + (rB - rA) * t);
            int g2 = (int) (gA + (gB - gA) * t);
            int b2 = (int) (bA + (bB - bA) * t);
            return (a2 << 24) | (r2 << 16) | (g2 << 8) | b2;
        }

        public static void drawRoundedRect(double x, double y, double w, double h,
                                           double radius, int color) {
            if (w <= 0 || h <= 0) return;

            float a = ((color >> 24) & 0xFF) / 255f;
            float r = ((color >> 16) & 0xFF) / 255f;
            float g = ((color >>  8) & 0xFF) / 255f;
            float b = ( color        & 0xFF) / 255f;

            GlStateManager.pushMatrix();
            GlStateManager.enableBlend();
            GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
            GlStateManager.disableTexture2D();
            GlStateManager.color(r, g, b, a);

            Tessellator tess = Tessellator.getInstance();
            BufferBuilder buf = tess.getBuffer();

            if (radius <= 0.5) {
                buf.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION);
                buf.pos(x,     y + h, 0).endVertex();
                buf.pos(x + w, y + h, 0).endVertex();
                buf.pos(x + w, y,     0).endVertex();
                buf.pos(x,     y,     0).endVertex();
                tess.draw();
            } else {
                double rr = Math.min(radius, Math.min(w / 2.0, h / 2.0));
                int seg = 12;

                buf.begin(GL11.GL_TRIANGLE_FAN, DefaultVertexFormats.POSITION);
                buf.pos(x + w / 2.0, y + h / 2.0, 0).endVertex();

                double tlx = x + rr, tly = y + rr;
                for (int i = 0; i <= seg; i++) {
                    double ang = Math.PI + (Math.PI / 2) * i / seg;
                    buf.pos(tlx + Math.cos(ang) * rr,
                            tly + Math.sin(ang) * rr, 0).endVertex();
                }
                double trx = x + w - rr, try_ = y + rr;
                for (int i = 0; i <= seg; i++) {
                    double ang = 3 * Math.PI / 2 + (Math.PI / 2) * i / seg;
                    buf.pos(trx + Math.cos(ang) * rr,
                            try_ + Math.sin(ang) * rr, 0).endVertex();
                }
                double brx = x + w - rr, bry = y + h - rr;
                for (int i = 0; i <= seg; i++) {
                    double ang = (Math.PI / 2) * i / seg;
                    buf.pos(brx + Math.cos(ang) * rr,
                            bry + Math.sin(ang) * rr, 0).endVertex();
                }
                double blx = x + rr, bly = y + h - rr;
                for (int i = 0; i <= seg; i++) {
                    double ang = Math.PI / 2 + (Math.PI / 2) * i / seg;
                    buf.pos(blx + Math.cos(ang) * rr,
                            bly + Math.sin(ang) * rr, 0).endVertex();
                }
                tess.draw();
            }

            GlStateManager.enableTexture2D();
            GlStateManager.color(1f, 1f, 1f, 1f);
            GlStateManager.popMatrix();
        }

        public static void drawRoundedRectGradient(double x, double y,
                                                   double w, double h,
                                                   double radius,
                                                   int topColor, int bottomColor) {
            if (w <= 0 || h <= 0) return;

            float ta = ((topColor    >> 24) & 0xFF) / 255f;
            float tr = ((topColor    >> 16) & 0xFF) / 255f;
            float tg = ((topColor    >>  8) & 0xFF) / 255f;
            float tb = ( topColor           & 0xFF) / 255f;
            float ba = ((bottomColor >> 24) & 0xFF) / 255f;
            float br = ((bottomColor >> 16) & 0xFF) / 255f;
            float bg = ((bottomColor >>  8) & 0xFF) / 255f;
            float bb = ( bottomColor        & 0xFF) / 255f;

            GlStateManager.pushMatrix();
            GlStateManager.enableBlend();
            GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
            GlStateManager.disableTexture2D();
            GlStateManager.color(1f, 1f, 1f, 1f);

            Tessellator tess = Tessellator.getInstance();
            BufferBuilder buf = tess.getBuffer();

            if (radius <= 0.5) {
                buf.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
                buf.pos(x,     y + h, 0).color(br, bg, bb, ba).endVertex();
                buf.pos(x + w, y + h, 0).color(br, bg, bb, ba).endVertex();
                buf.pos(x + w, y,     0).color(tr, tg, tb, ta).endVertex();
                buf.pos(x,     y,     0).color(tr, tg, tb, ta).endVertex();
                tess.draw();
            } else {
                double rr = Math.min(radius, Math.min(w / 2.0, h / 2.0));
                int seg = 12;

                buf.begin(GL11.GL_TRIANGLE_FAN, DefaultVertexFormats.POSITION_COLOR);

                double cx = x + w / 2.0, cy = y + h / 2.0;
                buf.pos(cx, cy, 0).color(
                        (tr + br) / 2f, (tg + bg) / 2f,
                        (tb + bb) / 2f, (ta + ba) / 2f).endVertex();

                addArcColor(buf, x + rr,     y + rr,     rr, Math.PI,               Math.PI * 1.5, seg, x, y, w, h, tr, tg, tb, ta, br, bg, bb, ba);
                addArcColor(buf, x + w - rr, y + rr,     rr, Math.PI * 1.5,         Math.PI * 2.0, seg, x, y, w, h, tr, tg, tb, ta, br, bg, bb, ba);
                addArcColor(buf, x + w - rr, y + h - rr, rr, 0,                     Math.PI * 0.5, seg, x, y, w, h, tr, tg, tb, ta, br, bg, bb, ba);
                addArcColor(buf, x + rr,     y + h - rr, rr, Math.PI * 0.5,         Math.PI,       seg, x, y, w, h, tr, tg, tb, ta, br, bg, bb, ba);

                tess.draw();
            }

            GlStateManager.enableTexture2D();
            GlStateManager.color(1f, 1f, 1f, 1f);
            GlStateManager.popMatrix();
        }

        private static void addArcColor(BufferBuilder buf,
                                        double cx, double cy, double rr,
                                        double a0, double a1, int seg,
                                        double x, double y, double w, double h,
                                        float tr, float tg, float tb, float ta,
                                        float br, float bg, float bb, float ba) {
            for (int i = 0; i <= seg; i++) {
                double ang = a0 + (a1 - a0) * i / seg;
                double px = cx + Math.cos(ang) * rr;
                double py = cy + Math.sin(ang) * rr;
                float t = (float) ((py - y) / h);
                if (t < 0) t = 0; if (t > 1) t = 1;
                float cr = tr + (br - tr) * t;
                float cg = tg + (bg - tg) * t;
                float cb = tb + (bb - tb) * t;
                float ca = ta + (ba - ta) * t;
                buf.pos(px, py, 0).color(cr, cg, cb, ca).endVertex();
            }
        }

        public static void drawRoundedOutline(double x, double y, double w, double h,
                                              double radius, double thickness,
                                              int color) {
            if (w <= 0 || h <= 0 || thickness <= 0) return;

            float a = ((color >> 24) & 0xFF) / 255f;
            float r = ((color >> 16) & 0xFF) / 255f;
            float g = ((color >>  8) & 0xFF) / 255f;
            float b = ( color        & 0xFF) / 255f;

            GlStateManager.pushMatrix();
            GlStateManager.enableBlend();
            GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
            GlStateManager.disableTexture2D();
            GlStateManager.color(r, g, b, a);

            Tessellator tess = Tessellator.getInstance();
            BufferBuilder buf = tess.getBuffer();

            double rr = Math.min(radius, Math.min(w / 2.0, h / 2.0));
            double innerR = Math.max(0, rr - thickness);
            int seg = 12;

            drawArcStrip(buf, x + rr,     y + rr,     rr, innerR, Math.PI,       Math.PI * 1.5, seg);
            drawArcStrip(buf, x + w - rr, y + rr,     rr, innerR, Math.PI * 1.5, Math.PI * 2.0, seg);
            drawArcStrip(buf, x + w - rr, y + h - rr, rr, innerR, 0,             Math.PI * 0.5, seg);
            drawArcStrip(buf, x + rr,     y + h - rr, rr, innerR, Math.PI * 0.5, Math.PI,       seg);

            buf.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION);

            buf.pos(x + rr, y,               0).endVertex();
            buf.pos(x + w - rr, y,           0).endVertex();
            buf.pos(x + w - rr, y + thickness, 0).endVertex();
            buf.pos(x + rr, y + thickness,   0).endVertex();

            buf.pos(x + rr, y + h - thickness, 0).endVertex();
            buf.pos(x + w - rr, y + h - thickness, 0).endVertex();
            buf.pos(x + w - rr, y + h,         0).endVertex();
            buf.pos(x + rr, y + h,             0).endVertex();

            buf.pos(x, y + rr,             0).endVertex();
            buf.pos(x + thickness, y + rr, 0).endVertex();
            buf.pos(x + thickness, y + h - rr, 0).endVertex();
            buf.pos(x, y + h - rr,         0).endVertex();

            buf.pos(x + w - thickness, y + rr,     0).endVertex();
            buf.pos(x + w, y + rr,                 0).endVertex();
            buf.pos(x + w, y + h - rr,             0).endVertex();
            buf.pos(x + w - thickness, y + h - rr, 0).endVertex();

            tess.draw();

            GlStateManager.enableTexture2D();
            GlStateManager.color(1f, 1f, 1f, 1f);
            GlStateManager.popMatrix();
        }

        private static void drawArcStrip(BufferBuilder buf,
                                         double cx, double cy,
                                         double outerR, double innerR,
                                         double a0, double a1, int seg) {
            Tessellator tess = Tessellator.getInstance();
            buf.begin(GL11.GL_QUAD_STRIP, DefaultVertexFormats.POSITION);
            for (int i = 0; i <= seg; i++) {
                double ang = a0 + (a1 - a0) * i / seg;
                double cos = Math.cos(ang), sin = Math.sin(ang);
                buf.pos(cx + cos * outerR, cy + sin * outerR, 0).endVertex();
                buf.pos(cx + cos * innerR, cy + sin * innerR, 0).endVertex();
            }
            tess.draw();
        }

        public static void drawSoftShadow(double x, double y, double w, double h,
                                          double radius, int color) {
            int baseA = (color >> 24) & 0xFF;
            int rgb = color & 0xFFFFFF;
            if (baseA <= 0) return;

            for (int i = 4; i >= 1; i--) {
                int layerA = baseA / (i * 2);
                double expand = i * 1.5;
                drawRoundedRect(x - expand, y - expand,
                        w + expand * 2, h + expand * 2,
                        radius + expand,
                        (layerA << 24) | rgb);
            }
        }

        public static void drawTexturedRoundedCover(ResourceLocation tex,
                                                    int screenW, int screenH,
                                                    float scale, int tintAlpha) {
            int a = (tintAlpha >> 24) & 0xFF;
            if (a <= 0) return;

            Minecraft mc = Minecraft.getMinecraft();

            if (!textureExists(tex)) {
                drawFallbackBackground(screenW, screenH, a / 255f);
                return;
            }

            int[] dims = getImageDimensions(tex);
            float imgAspect    = (float) dims[0] / dims[1];
            float screenAspect = (float) screenW / screenH;

            float drawW, drawH;
            if (screenAspect > imgAspect) {
                drawW = screenW * scale;
                drawH = drawW / imgAspect;
            } else {
                drawH = screenH * scale;
                drawW = drawH * imgAspect;
            }

            float drawX = (screenW - drawW) / 2f;
            float drawY = (screenH - drawH) / 2f;

            float r = ((tintAlpha >> 16) & 0xFF) / 255f;
            float g = ((tintAlpha >>  8) & 0xFF) / 255f;
            float b = ( tintAlpha        & 0xFF) / 255f;
            float aF = a / 255f;

            GlStateManager.pushMatrix();
            GlStateManager.enableBlend();
            GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
            GlStateManager.color(r, g, b, aF);

            try {
                mc.getTextureManager().bindTexture(tex);
            } catch (Exception e) {
                GlStateManager.color(1f, 1f, 1f, 1f);
                GlStateManager.popMatrix();
                drawFallbackBackground(screenW, screenH, aF);
                return;
            }

            Tessellator tess = Tessellator.getInstance();
            BufferBuilder buf = tess.getBuffer();
            buf.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
            buf.pos(drawX,         drawY + drawH, 0).tex(0, 1).endVertex();
            buf.pos(drawX + drawW, drawY + drawH, 0).tex(1, 1).endVertex();
            buf.pos(drawX + drawW, drawY,          0).tex(1, 0).endVertex();
            buf.pos(drawX,         drawY,          0).tex(0, 0).endVertex();
            tess.draw();

            GlStateManager.color(1f, 1f, 1f, 1f);
            GlStateManager.disableBlend();
            GlStateManager.popMatrix();
        }

        private static boolean textureExists(ResourceLocation tex) {
            try {
                IResourceManager rm =
                        Minecraft.getMinecraft().getResourceManager();
                rm.getResource(tex);
                return true;
            } catch (Exception e) {
                return false;
            }
        }

        private static int[] getImageDimensions(ResourceLocation tex) {
            int[] cached = IMG_DIM_CACHE.get(tex);
            if (cached != null) return cached;

            try {
                IResourceManager rm =
                        Minecraft.getMinecraft().getResourceManager();
                IResource res = rm.getResource(tex);
                BufferedImage img = ImageIO.read(res.getInputStream());
                int[] dims = new int[] { img.getWidth(), img.getHeight() };
                IMG_DIM_CACHE.put(tex, dims);
                return dims;
            } catch (Exception e) {
                int[] dims = new int[] { 1920, 1080 };
                IMG_DIM_CACHE.put(tex, dims);
                return dims;
            }
        }

        public static void drawFallbackBackground(int w, int h, float alpha) {
            int a = (int) (alpha * 255);
            if (a <= 0) return;

            int topColor = (a << 24) | 0x0B0A2E;
            int midColor = (a << 24) | 0x3B1E6E;
            int botColor = (a << 24) | 0xB03375;

            drawRoundedRectGradient(0, 0, w, h / 2.0, 0, topColor, midColor);
            drawRoundedRectGradient(0, h / 2.0, w, h / 2.0, 0, midColor, botColor);

            long now = System.currentTimeMillis();
            Random rand = new Random(12345L);
            for (int i = 0; i < 150; i++) {
                double sx = rand.nextDouble() * w;
                double sy = rand.nextDouble() * h * 0.6;
                int size = rand.nextInt(2) + 1;
                long phase = (long) (rand.nextDouble() * 10000);
                float twinkle = (float) (Math.sin((now + phase) / 500.0) * 0.5 + 0.5);
                int starA = (int) ((40 + 180 * twinkle) * alpha);
                if (starA < 0) starA = 0;
                if (starA > 255) starA = 255;
                drawRoundedRect(sx, sy, size, size, size / 2.0,
                        (starA << 24) | 0xFFFFFF);
            }
        }
    }
}
