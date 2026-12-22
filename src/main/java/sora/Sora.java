package me.sora;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.gui.GuiMultiplayer;
import net.minecraft.client.gui.GuiOptions;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiWorldSelection;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Mod(
        modid = "sora",
        name = "Sora",
        version = "1.0",
        acceptedMinecraftVersions = "[1.12.2]",
        clientSideOnly = true
)
public class SoraMod {

    public static final Minecraft mc = Minecraft.getMinecraft();
    public static boolean hudVisible = true;

    public static final Map<String, Boolean> modules = new LinkedHashMap<>();
    public static final Map<String, List<String>> categories = new LinkedHashMap<>();
    public static final List<String> activeOrder = new ArrayList<>();

    public static String searchText = "";
    public static boolean searchFocused = false;

    private boolean clickGuiKey;
    private boolean menuKey;
    private boolean hudKey;
    private boolean searchKey;

    // ==================== INIT & EVENTS ====================

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        initModules();
        MinecraftForge.EVENT_BUS.register(this);
    }

    private void initModules() {
        categories.put("Combat", toList("AntiBot", "AutoSwap", "NoFriendDamage", "NoEntityTrace"));
        categories.put("Movement", toList("Sprint", "NoPush", "InvWalk", "AutoLeave", "FreeCamera", "AntiAFK"));
        categories.put("Render", toList("CustomWorld", "Animations", "HUD", "BlockOverlay", "Trails", "JumpCircle", "Arrows", "BlockESP", "WorldParticles", "SparkTrails", "AirParticles", "JumpRings", "Chams"));
        categories.put("Player", toList("VBSucker", "AutoBrewing", "AutoTpacept", "FastEXP", "ItemCrafter", "PotionCombiner", "MineBartone", "AutoEventLoot", "AutoLooter", "XrayBartone", "BaseFinder", "EventHelper", "NoJumpDelay"));
        categories.put("Utils", toList("AutoCaptcha", "Optimization", "FTHelper", "SplashHelper", "Bots", "ClickHelper", "BetterMinecraft", "ItemScroller", "AutoAuth", "InfoSpoot", "AutoClanInvest", "FreeLook", "AutoReconnect"));

        for (List<String> list : categories.values()) {
            for (String name : list) {
                modules.put(name, name.equals("HUD") || name.equals("Animations") || name.equals("Sprint"));
            }
        }
        addActive("MiddleClickPearl", true);
        addActive("AutoTotem", true);
        addActive("HandTransform", true);
        addActive("SwingAnimations", true);
        addActive("GlowHands", true);
    }

    private List<String> toList(String... s) {
        List<String> l = new ArrayList<>();
        for (String v : s) l.add(v);
        return l;
    }

    private void addActive(String name, boolean state) {
        modules.put(name, state);
        activeOrder.add(name);
    }

    @SubscribeEvent
    public void onGuiOpen(GuiOpenEvent event) {
        if (event.getGui() != null && event.getGui().getClass() == GuiMainMenu.class) {
            event.setGui(new SoraMainMenu());
        }
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (mc.player == null || mc.world == null) return;

        boolean cg = Keyboard.isKeyDown(Keyboard.KEY_RSHIFT);
        if (cg && !clickGuiKey) {
            mc.displayGuiScreen(new SoraClickGui());
        }
        clickGuiKey = cg;

        boolean mk = Keyboard.isKeyDown(Keyboard.KEY_F6);
        if (mk && !menuKey) {
            mc.displayGuiScreen(new SoraMainMenu());
        }
        menuKey = mk;

        boolean hk = Keyboard.isKeyDown(Keyboard.KEY_F7);
        if (hk && !hudKey) {
            hudVisible = !hudVisible;
            modules.put("HUD", hudVisible);
        }
        hudKey = hk;
    }

    @SubscribeEvent
    public void onRenderOverlay(RenderGameOverlayEvent.Post event) {
        if (event.getType() != RenderGameOverlayEvent.ElementType.ALL) return;
        if (mc.player == null || mc.gameSettings.hideGUI || !hudVisible) return;
        renderHud(event.getResolution());
    }

    // ==================== HUD ====================

    private void renderHud(ScaledResolution sr) {
        int sw = sr.getScaledWidth();
        int sh = sr.getScaledHeight();

        GlStateManager.pushMatrix();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.disableTexture2D();

        // 1. Top server bar
        drawPanel(12, 12, 190, 22);
        drawBadge(16, 15, 16, 16, "B");
        drawText("mc.reallyworld.me", 38, 19, 0xFFE8EEF5);
        drawBoltIcon(134, 19, 0xFF38BDF8);
        drawText("20 tick/s", 145, 19, 0xFFB8C2D1);

        // 2. Bottom player bar
        drawPanel(12, sh - 34, 214, 22);
        drawBadge(16, sh - 31, 16, 16, "T");
        drawText(trim(mc.getSession().getUsername(), 12) + "...", 38, sh - 27, 0xFFE8EEF5);
        drawBoltIcon(128, sh - 27, 0xFF38BDF8);
        drawText(mc.getDebugFPS() + " fps", 139, sh - 27, 0xFFD0D7E2);
        drawSignalIcon(175, sh - 27, 0xFF38BDF8);
        drawText("73 ms", 187, sh - 27, 0xFF8A94A6);

        // 3. Armor
        int ax = 14, ay = 54, aw = 186, ah = 108;
        drawPanel(ax, ay, aw, ah);
        drawPanelHeader(ax, ay, aw, "Armor", 0);
        renderArmorRows(ax + 10, ay + 27);

        // 4. TargetHUD
        int tx = sw / 2 - 90, ty = 38, tw = 180, th = 42;
        drawPanel(tx, ty, tw, th);
        drawAvatar(tx + 8, ty + 9, 24);
        drawText("armanbob", tx + 38, ty + 9, 0xFFE8EEF5);
        drawProgressBar(tx + 38, ty + 25, 84, 4, 0.78f, 0xFF38BDF8);
        drawCircularBadge(tx + tw - 30, ty + 9, 22, "15");

        // 5. Inventory
        int ix = sw - 206, iy = 54, iw = 194, ih = 104;
        drawPanel(ix, iy, iw, ih);
        drawPanelHeader(ix, iy, iw, "Inventory", 1);
        renderInventoryGrid(ix + 10, iy + 26);

        // 6. Cooldowns
        int cx = sw - 206, cy = iy + ih + 10, cw = 194, ch = 50;
        drawPanel(cx, cy, cw, ch);
        drawPanelHeader(cx, cy, cw, "Cooldowns", 2);
        drawAppleIcon(cx + 10, cy + 29, 0xFFFFD166);
        drawText("Golden Apple", cx + 26, cy + 28, 0xFFD0D7E2);
        drawText("0:01", cx + cw - 38, cy + 28, 0xFF8A94A6);
        drawSmallCircle(cx + cw - 16, cy + 28, 4, 0xFF4B5563);

        // 7. Potions
        int px = sw - 206, py = cy + ch + 10, pw = 194, ph = 90;
        drawPanel(px, py, pw, ph);
        drawPanelHeader(px, py, pw, "Potions", 3);
        renderPotions(px + 10, py + 27);

        // 8. Active modules
        int mx = 14, my = sh - 190, mw = 188, mh = 138;
        drawPanel(mx, my, mw, mh);
        drawPanelHeader(mx, my, mw, "Active modules", 4);
        renderActiveModules(mx + 10, my + 27, mw);

        // 9. Top-right FPS / controls
        drawText("FPS:" + mc.getDebugFPS(), sw - 86, 18, 0xFFFFFFFF);
        drawMiniBtn(sw - 46, 14, 14, 14, "■");
        drawMiniBtn(sw - 29, 14, 14, 14, "×");

        GlStateManager.enableTexture2D();
        GlStateManager.disableBlend();
        GlStateManager.popMatrix();
    }

    private void renderArmorRows(int x, int y) {
        String[] names = {"Netherite Helmet", "Netherite Chestplate", "Netherite Leggings", "Netherite Boots"};
        int[] percents = {90, 92, 91, 91};
        for (int i = 0; i < 4; i++) {
            int rowY = y + i * 19;
            ItemStack stack = mc.player.inventory.armorInventory.get(3 - i);
            String title = stack.isEmpty() ? names[i] : trim(stack.getDisplayName(), 18);
            int pct = stack.isEmpty() ? percents[i] : calcArmorPercent(stack);
            drawArmorMiniIcon(x, rowY - 1, i);
            drawText(title, x + 14, rowY, 0xFFD0D7E2);
            drawText(pct + "%", x + 136, rowY, 0xFF8A94A6);
            drawRing(x + 166, rowY + 3, 6.5f, 1.6f, 0xFF38BDF8, 0xFF374151);
        }
    }

    private int calcArmorPercent(ItemStack stack) {
        if (stack.getMaxDamage() <= 0) return 100;
        return Math.max(0, Math.round((stack.getMaxDamage() - stack.getItemDamage()) * 100f / stack.getMaxDamage()));
    }

    private void renderInventoryGrid(int x, int y) {
        int idx = 9;
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 9; c++) {
                int sx = x + c * 19;
                int sy = y + r * 22;
                drawRoundedRect(sx, sy, 15, 15, 2, 0x18FFFFFF);
                if (idx < mc.player.inventory.mainInventory.size()) {
                    ItemStack st = mc.player.inventory.mainInventory.get(idx++);
                    if (!st.isEmpty()) {
                        RenderHelper.enableGUIStandardItemLighting();
                        mc.getRenderItem().renderItemAndEffectIntoGUI(st, sx, sy - 1);
                        mc.getRenderItem().renderItemOverlayIntoGUI(mc.fontRenderer, st, sx, sy - 1, null);
                        RenderHelper.disableStandardItemLighting();
                    } else if ((r == 0 || r == 1) && c >= 6 && c <= 7 || r == 2 && c >= 6 && c <= 8) {
                        drawGoldenAppleSlot(sx + 3, sy + 2);
                    } else {
                        drawCross(sx + 7, sy + 7, 0xFF444B55);
                    }
                }
            }
        }
    }

    private void renderPotions(int x, int y) {
        List<PotionEffect> effects = new ArrayList<>(mc.player.getActivePotionEffects());
        if (effects.isEmpty()) {
            String[] n = {"Fire Resistance", "Regeneration 2", "Absorption"};
            String[] t = {"0:33", "0:30", "1:55"};
            for (int i = 0; i < 3; i++) {
                int ry = y + i * 19;
                drawPotionIcon(x, ry - 1, 0xFF38BDF8);
                drawText(n[i], x + 14, ry, 0xFFD0D7E2);
                drawText(t[i], x + 148, ry, 0xFF8A94A6);
            }
            return;
        }
        int count = Math.min(3, effects.size());
        for (int i = 0; i < count; i++) {
            PotionEffect ef = effects.get(i);
            int ry = y + i * 19;
            String name = I18n.format(ef.getPotion().getName());
            int sec = ef.getDuration() / 20;
            String time = String.format("%d:%02d", sec / 60, sec % 60);
            drawPotionIcon(x, ry - 1, 0xFF38BDF8);
            drawText(trim(name, 18), x + 14, ry, 0xFFD0D7E2);
            drawText(time, x + 148, ry, 0xFF8A94A6);
        }
    }

    private void renderActiveModules(int x, int y, int w) {
        int row = 0;
        for (String name : activeOrder) {
            if (row >= 5) break;
            boolean on = modules.getOrDefault(name, false);
            int ry = y + row * 19;
            drawEyeIcon(x, ry - 1, on ? 0xFF38BDF8 : 0xFF555E6B);
            drawText(name, x + 14, ry, 0xFFD0D7E2);
            drawText(on ? "On" : "Off", x + w - 42, ry, on ? 0xFF9CA8B8 : 0xFF5B6472);
            row++;
        }
    }

    // ==================== CLICK GUI ====================

    public static class SoraClickGui extends GuiScreen {
        private static final int COL_W = 102;
        private static final int COL_GAP = 6;

        @Override
        public void initGui() {
            searchFocused = false;
        }

        @Override
        public boolean doesGuiPauseGame() {
            return false;
        }

        @Override
        public void drawScreen(int mouseX, int mouseY, float partialTicks) {
            drawRectFull(0, 0, width, height, 0x33000000);

            int totalW = categories.size() * COL_W + (categories.size() - 1) * COL_GAP;
            int startX = (width - totalW) / 2;
            int startY = 46;
            int colH = 210;

            GlStateManager.pushMatrix();
            GlStateManager.enableBlend();
            GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
            GlStateManager.disableTexture2D();

            int colIndex = 0;
            for (Map.Entry<String, List<String>> entry : categories.entrySet()) {
                int x = startX + colIndex * (COL_W + COL_GAP);
                drawRoundedOutline(x, startY, COL_W, colH, 6, 1f, 0x552D3747);
                drawRoundedRect(x + 1, startY + 1, COL_W - 2, colH - 2, 5, 0xCC141820);

                String cat = entry.getKey();
                drawCategoryIcon(x + 8, startY + 7, colIndex);
                drawText(cat, x + 21, startY + 7, 0xFFE8EEF5);
                drawRect(x + 6, startY + 21, COL_W - 12, 1, 0x33FFFFFF);

                int ry = startY + 27;
                for (String mod : entry.getValue()) {
                    if (!searchText.isEmpty() && !mod.toLowerCase().contains(searchText.toLowerCase())) continue;
                    boolean hover = mouseX >= x + 4 && mouseX <= x + COL_W - 4 && mouseY >= ry - 2 && mouseY <= ry + 14;
                    if (hover) drawRoundedRect(x + 4, ry - 2, COL_W - 8, 16, 3, 0x22FFFFFF);

                    drawText(mod, x + 9, ry + 1, hover ? 0xFFFFFFFF : 0xFFB8C2D1);
                    boolean on = modules.getOrDefault(mod, false);
                    drawRoundedRect(x + COL_W - 18, ry + 2, 8, 8, 2, on ? 0xFF38BDF8 : 0x00000000);
                    drawRoundedOutline(x + COL_W - 18, ry + 2, 8, 8, 2, 1f, on ? 0xFF7DD3FC : 0x668A94A6);

                    ry += 17;
                }
                colIndex++;
            }

            // Bottom search bar
            int sw = 118, sx = width / 2 - sw / 2, sy = startY + colH + 14;
            drawRoundedRect(sx, sy, sw, 20, 5, 0xCC141820);
            drawRoundedOutline(sx, sy, sw, 20, 5, 1f, searchFocused ? 0xFF38BDF8 : 0x55374455);
            String txt = searchFocused ? "Search: " + searchText + (System.currentTimeMillis() % 1000 < 500 ? "_" : "") : "CTRL + F for Search";
            drawText(txt, sx + 12, sy + 6, searchFocused ? 0xFFFFFFFF : 0xFF8A94A6);

            // Bottom-right small button
            drawMiniBtn(sx + sw + 8, sy, 20, 20, "⌂");

            // Top-right FPS + small square buttons
            drawText("FPS:" + Minecraft.getMinecraft().getDebugFPS(), width - 92, 16, 0xFFFFFFFF);
            drawMiniBtn(width - 48, 12, 14, 14, "■");
            drawMiniBtn(width - 32, 12, 14, 14, "↻");
            drawMiniBtn(width - 16, 12, 14, 14, "×");

            GlStateManager.enableTexture2D();
            GlStateManager.disableBlend();
            GlStateManager.popMatrix();

            super.drawScreen(mouseX, mouseY, partialTicks);
        }

        @Override
        protected void mouseClicked(int mouseX, int mouseY, int mouseButton) {
            int totalW = categories.size() * COL_W + (categories.size() - 1) * COL_GAP;
            int startX = (width - totalW) / 2;
            int startY = 46;
            int colH = 210;

            int colIndex = 0;
            for (Map.Entry<String, List<String>> entry : categories.entrySet()) {
                int x = startX + colIndex * (COL_W + COL_GAP);
                if (mouseX >= x && mouseX <= x + COL_W && mouseY >= startY && mouseY <= startY + colH) {
                    int ry = startY + 27;
                    for (String mod : entry.getValue()) {
                        if (!searchText.isEmpty() && !mod.toLowerCase().contains(searchText.toLowerCase())) continue;
                        if (mouseY >= ry - 2 && mouseY <= ry + 14) {
                            modules.put(mod, !modules.getOrDefault(mod, false));
                            if (mod.equals("HUD")) hudVisible = modules.get(mod);
                            return;
                        }
                        ry += 17;
                    }
                }
                colIndex++;
            }

            int sw = 118, sx = width / 2 - sw / 2, sy = startY + colH + 14;
            if (mouseX >= sx && mouseX <= sx + sw && mouseY >= sy && mouseY <= sy + 20) {
                searchFocused = true;
                return;
            }
            searchFocused = false;
            super.mouseClicked(mouseX, mouseY, mouseButton);
        }

        @Override
        protected void keyTyped(char typedChar, int keyCode) {
            if (keyCode == Keyboard.KEY_F && GuiScreen.isCtrlKeyDown()) {
                searchFocused = true;
                return;
            }
            if (searchFocused) {
                if (keyCode == Keyboard.KEY_BACK) {
                    if (!searchText.isEmpty()) searchText = searchText.substring(0, searchText.length() - 1);
                    return;
                }
                if (keyCode == Keyboard.KEY_ESCAPE || keyCode == Keyboard.KEY_RETURN) {
                    searchFocused = false;
                    return;
                }
                if (typedChar >= 32 && typedChar != 127 && searchText.length() < 20) {
                    searchText += typedChar;
                }
                return;
            }
            if (keyCode == Keyboard.KEY_ESCAPE || keyCode == Keyboard.KEY_RSHIFT) {
                Minecraft.getMinecraft().displayGuiScreen(null);
                return;
            }
            super.keyTyped(typedChar, keyCode);
        }
    }

    // ==================== MAIN MENU ====================

    public static class SoraMainMenu extends GuiScreen {
        private int btnX, btnY, btnW, btnH;
        private final String[] labels = {"Singleplayer", "Multiplayer", "Accounts", "Settings"};

        @Override
        public void initGui() {
            btnW = 190;
            btnH = 22;
            btnX = width / 2 - btnW / 2;
            btnY = height / 2 - 10;
        }

        @Override
        public boolean doesGuiPauseGame() {
            return false;
        }

        @Override
        public void drawScreen(int mouseX, int mouseY, float partialTicks) {
            // Deep blue background
            drawGradient(0, 0, width, height, 0xFF080C15, 0xFF1B2740);

            GlStateManager.pushMatrix();
            GlStateManager.enableBlend();
            GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
            GlStateManager.disableTexture2D();

            // Radial light beams from top-center
            float cx = width / 2f;
            float cy = -height * 0.35f;
            for (int i = -12; i <= 12; i++) {
                float ang = i * 0.085f - (float) Math.PI / 2f;
                drawBeam(cx, cy, ang, 0.09f, Math.max(width, height) * 1.35f, 0x12BFD4FF);
            }
            // Soft central glow
            drawCircle(cx, height * 0.24f, 145, 0x1E9EC5FF);
            drawCircle(cx, height * 0.24f, 85, 0x229EC5FF);

            // Aimware/Sora mountain logo
            drawSoraLogo(cx, height * 0.24f, 46);

            // Subtitle
            String sub = "crack by SORA V6 | PREMIUM CLIENT";
            drawText(sub, (int) (cx - mc.fontRenderer.getStringWidth(sub) / 2f), (int) (height * 0.24f + 42), 0xFFE8EEF5);

            // Menu buttons
            for (int i = 0; i < 3; i++) {
                drawMainButton(btnX, btnY + i * 26, btnW, btnH, labels[i], i, mouseX, mouseY);
            }
            // Settings + small square button
            drawMainButton(btnX, btnY + 3 * 26, btnW - 26, btnH, "Settings", 3, mouseX, mouseY);
            drawMainButton(btnX + btnW - 22, btnY + 3 * 26, 22, btnH, "", 4, mouseX, mouseY);

            // Bottom 2 small icon buttons
            int bw = 24, bh = 22, by = height - 36;
            drawBottomIconBtn(cx - 30, by, bw, bh, 0, mouseX, mouseY);
            drawBottomIconBtn(cx + 6, by, bw, bh, 1, mouseX, mouseY);

            GlStateManager.enableTexture2D();
            GlStateManager.disableBlend();
            GlStateManager.popMatrix();

            super.drawScreen(mouseX, mouseY, partialTicks);
        }

        private void drawMainButton(int x, int y, int w, int h, String label, int iconType, int mx, int my) {
            boolean hover = mx >= x && mx <= x + w && my >= y && my <= y + h;
            drawRoundedRect(x, y, w, h, 4, hover ? 0xEE1B202B : 0xDD11151D);
            drawRoundedOutline(x, y, w, h, 4, 1f, hover ? 0x8838BDF8 : 0x44374455);

            if (iconType < 4 && w > 30) {
                drawMenuIcon(x + 7, y + 5, 12, iconType, hover ? 0xFFFFFFFF : 0xFFB8C2D1);
                int tw = mc.fontRenderer.getStringWidth(label);
                drawText(label, x + w / 2 - tw / 2 + 4, y + (h - 8) / 2, 0xFFFFFFFF);
            } else if (iconType == 4) {
                drawWindowIcon(x + 4, y + 5, hover ? 0xFFFFFFFF : 0xFFB8C2D1);
            }
        }

        private void drawBottomIconBtn(int x, int y, int w, int h, int type, int mx, int my) {
            boolean hover = mx >= x && mx <= x + w && my >= y && my <= y + h;
            drawRoundedRect(x, y, w, h, 4, hover ? 0xEE1B202B : 0xDD11151D);
            drawRoundedOutline(x, y, w, h, 4, 1f, 0x44374455);
            if (type == 0) {
                drawCircle(x + w / 2f, y + h / 2f, 5, 0xFF9EC5FF);
                drawCircle(x + w / 2f, y + h / 2f, 2, 0xFF11151D);
            } else {
                drawMiniBtn(x + 4, y + 4, w - 8, h - 8, "◉");
            }
        }

        @Override
        protected void mouseClicked(int mouseX, int mouseY, int mouseButton) {
            for (int i = 0; i < 3; i++) {
                if (isIn(mouseX, mouseY, btnX, btnY + i * 26, btnW, btnH)) {
                    if (i == 0) Minecraft.getMinecraft().displayGuiScreen(new GuiWorldSelection(this));
                    if (i == 1) Minecraft.getMinecraft().displayGuiScreen(new GuiMultiplayer(this));
                    if (i == 2) Minecraft.getMinecraft().displayGuiScreen(new SoraClickGui());
                    return;
                }
            }
            if (isIn(mouseX, mouseY, btnX, btnY + 3 * 26, btnW - 26, btnH)) {
                Minecraft.getMinecraft().displayGuiScreen(new GuiOptions(this, Minecraft.getMinecraft().gameSettings));
                return;
            }
            if (isIn(mouseX, mouseY, btnX + btnW - 22, btnY + 3 * 26, 22, btnH)) {
                Minecraft.getMinecraft().displayGuiScreen(new SoraClickGui());
                return;
            }
            super.mouseClicked(mouseX, mouseY, mouseButton);
        }

        @Override
        protected void keyTyped(char typedChar, int keyCode) {
            if (keyCode == Keyboard.KEY_ESCAPE || keyCode == Keyboard.KEY_F6) {
                if (Minecraft.getMinecraft().world != null) {
                    Minecraft.getMinecraft().displayGuiScreen(null);
                }
                return;
            }
            super.keyTyped(typedChar, keyCode);
        }
    }

    // ==================== DRAW HELPERS ====================

    private static boolean isIn(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    private static String trim(String s, int max) {
        return s.length() > max ? s.substring(0, max) : s;
    }

    private static void drawText(String text, int x, int y, int color) {
        mc.fontRenderer.drawStringWithShadow(text, x, y, color);
    }

    private static void drawPanel(int x, int y, int w, int h) {
        drawRoundedOutline(x, y, w, h, 5, 1f, 0x554B5A70);
        drawRoundedRect(x + 1, y + 1, w - 2, h - 2, 4, 0xD611141A);
        drawGradientRoundedTop(x + 1, y + 1, w - 2, 22, 4, 0x18FFFFFF, 0x00FFFFFF);
    }

    private static void drawPanelHeader(int x, int y, int w, String title, int icon) {
        drawText(title, x + 10, y + 8, 0xFFE8EEF5);
        int bx = x + w - 24;
        drawRoundedRect(bx, y + 5, 16, 16, 3, 0x8838BDF8);
        drawHeaderIcon(bx + 3, y + 8, icon);
    }

    private static void drawBadge(int x, int y, int w, int h, String ch) {
        drawRoundedRect(x, y, w, h, 3, 0xAA38BDF8);
        drawText(ch, x + 5, y + 4, 0xFFFFFFFF);
    }

    private static void drawMiniBtn(int x, int y, int w, int h, String ch) {
        drawRoundedRect(x, y, w, h, 3, 0xCC1C222D);
        drawRoundedOutline(x, y, w, h, 3, 1f, 0x44374455);
        drawText(ch, x + w / 2 - 2, y + h / 2 - 4, 0xFFD0D7E2);
    }

    private static void drawRectFull(int x, int y, int w, int h, int color) {
        drawRoundedRect(x, y, w, h, 0, color);
    }

    private static void drawRoundedRect(int x, int y, int w, int h, int r, int color) {
        if (w <= 0 || h <= 0) return;
        float a = ((color >> 24) & 0xFF) / 255f;
        float rr = ((color >> 16) & 0xFF) / 255f;
        float g = ((color >> 8) & 0xFF) / 255f;
        float b = (color & 0xFF) / 255f;
        GlStateManager.color(rr, g, b, a);

        Tessellator t = Tessellator.getInstance();
        BufferBuilder bb = t.getBuffer();
        bb.begin(GL11.GL_POLYGON, DefaultVertexFormats.POSITION);
        float rad = Math.min(r, Math.min(w, h) / 2f);
        int seg = 6;
        // top-left
        addArcPoints(bb, x + rad, y + rad, rad, 180, 270, seg);
        // top-right
        addArcPoints(bb, x + w - rad, y + rad, rad, 270, 360, seg);
        // bottom-right
        addArcPoints(bb, x + w - rad, y + h - rad, rad, 0, 90, seg);
        // bottom-left
        addArcPoints(bb, x + rad, y + h - rad, rad, 90, 180, seg);
        t.draw();
        GlStateManager.color(1f, 1f, 1f, 1f);
    }

    private static void drawRoundedOutline(int x, int y, int w, int h, int r, float th, int color) {
        drawRoundedRect(x, y, w, h, r, color);
        int inner = (color & 0x00FFFFFF) | 0xFF000000;
        drawRoundedRect(x + (int) th, y + (int) th, w - (int) (th * 2), h - (int) (th * 2), Math.max(0, r - 1), 0x00000000);
    }

    private static void addArcPoints(BufferBuilder bb, float cx, float cy, float r, float startDeg, float endDeg, int seg) {
        for (int i = 0; i <= seg; i++) {
            double a = Math.toRadians(startDeg + (endDeg - startDeg) * i / seg);
            bb.pos(cx + (float) Math.cos(a) * r, cy + (float) Math.sin(a) * r, 0).endVertex();
        }
    }

    private static void drawCircle(float cx, float cy, float r, int color) {
        float a = ((color >> 24) & 0xFF) / 255f;
        float rr = ((color >> 16) & 0xFF) / 255f;
        float g = ((color >> 8) & 0xFF) / 255f;
        float b = (color & 0xFF) / 255f;
        GlStateManager.color(rr, g, b, a);

        Tessellator t = Tessellator.getInstance();
        BufferBuilder bb = t.getBuffer();
        bb.begin(GL11.GL_TRIANGLE_FAN, DefaultVertexFormats.POSITION);
        bb.pos(cx, cy, 0).endVertex();
        for (int i = 0; i <= 32; i++) {
            double ang = Math.toRadians(i * 360.0 / 32.0);
            bb.pos(cx + (float) Math.cos(ang) * r, cy + (float) Math.sin(ang) * r, 0).endVertex();
        }
        t.draw();
        GlStateManager.color(1f, 1f, 1f, 1f);
    }

    private static void drawRing(float cx, float cy, float r, float thickness, int color, int bgColor) {
        drawCircle(cx, cy, r, bgColor);
        drawCircle(cx, cy, Math.max(0.5f, r - thickness), 0x00000000);
        // Arc highlight top 300 deg
        drawArc(cx, cy, r - thickness / 2f, thickness, 0, 300, color);
    }

    private static void drawArc(float cx, float cy, float r, float thickness, float startDeg, float endDeg, int color) {
        float a = ((color >> 24) & 0xFF) / 255f;
        float rr = ((color >> 16) & 0xFF) / 255f;
        float g = ((color >> 8) & 0xFF) / 255f;
        float b = (color & 0xFF) / 255f;
        GlStateManager.color(rr, g, b, a);

        Tessellator t = Tessellator.getInstance();
        BufferBuilder bb = t.getBuffer();
        bb.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION);
        int steps = 24;
        for (int i = 0; i < steps; i++) {
            float a1 = (float) Math.toRadians(startDeg + (endDeg - startDeg) * i / steps);
            float a2 = (float) Math.toRadians(startDeg + (endDeg - startDeg) * (i + 1) / steps);
            float rOut = r + thickness / 2f;
            float rIn = r - thickness / 2f;
            bb.pos(cx + Math.cos(a1) * rOut, cy + Math.sin(a1) * rOut, 0).endVertex();
            bb.pos(cx + Math.cos(a1) * rIn, cy + Math.sin(a1) * rIn, 0).endVertex();
            bb.pos(cx + Math.cos(a2) * rIn, cy + Math.sin(a2) * rIn, 0).endVertex();
            bb.pos(cx + Math.cos(a2) * rOut, cy + Math.sin(a2) * rOut, 0).endVertex();
        }
        t.draw();
        GlStateManager.color(1f, 1f, 1f, 1f);
    }

    private static void drawCircularBadge(int x, int y, int size, String val) {
        float cx = x + size / 2f;
        float cy = y + size / 2f;
        drawCircle(cx, cy, size / 2f, 0xCC1C222D);
        drawArc(cx, cy, size / 2f - 1.5f, 1.8f, -90, 210, 0xFF38BDF8);
        int tw = mc.fontRenderer.getStringWidth(val);
        drawText(val, (int) (cx - tw / 2f), (int) (cy - 4), 0xFFFFFFFF);
    }

    private static void drawProgressBar(int x, int y, int w, int h, float pct, int color) {
        drawRoundedRect(x, y, w, h, h / 2, 0x55374455);
        drawRoundedRect(x, y, (int) (w * pct), h, h / 2, color);
    }

    private static void drawAvatar(int x, int y, int size) {
        drawRoundedRect(x, y, size, size, 2, 0xFFDCE6F2);
        drawRoundedRect(x + 3, y + 3, 6, 6, 1, 0xFF3A2D5C);
        drawRoundedRect(x + 14, y + 4, 7, 8, 1, 0xFF3A2D5C);
        drawRoundedRect(x + 3, y + 14, 5, 7, 1, 0xFF3A2D5C);
        drawRoundedRect(x + 10, y + 15, 4, 6, 1, 0xFF3A2D5C);
    }

    private static void drawBoltIcon(int x, int y, int color) {
        drawRoundedRect(x, y, 3, 5, 1, color);
        drawRoundedRect(x + 1, y + 4, 4, 4, 1, color);
        drawRoundedRect(x + 2, y + 8, 2, 3, 1, color);
    }

    private static void drawSignalIcon(int x, int y, int color) {
        drawRoundedRect(x, y + 6, 2, 4, 0, color);
        drawRoundedRect(x + 4, y + 4, 2, 6, 0, color);
        drawRoundedRect(x + 8, y + 2, 2, 8, 0, color);
    }

    private static void drawAppleIcon(int x, int y, int color) {
        drawCircle(x + 4, y + 5, 4, color);
        drawRoundedRect(x + 4, y, 1, 3, 0, 0xFF4ADE80);
    }

    private static void drawPotionIcon(int x, int y, int color) {
        drawRoundedRect(x + 3, y, 3, 3, 1, color);
        drawRoundedRect(x + 1, y + 2, 7, 7, 2, color);
        drawRoundedRect(x + 3, y + 4, 3, 3, 1, 0xFF11151D);
    }

    private static void drawEyeIcon(int x, int y, int color) {
        drawRoundedRect(x, y + 3, 10, 4, 2, color);
        drawCircle(x + 5, y + 5, 2, 0xFF11151D);
    }

    private static void drawCross(int x, int y, int color) {
        drawRoundedRect(x - 3, y, 6, 1, 0, color);
        drawRoundedRect(x, y - 3, 1, 6, 0, color);
    }

    private static void drawGoldenAppleSlot(int x, int y) {
        drawCircle(x + 5, y + 6, 5, 0xFFD4A373);
        drawCircle(x + 4, y + 4, 2, 0xFFFFE29A);
        drawRoundedRect(x + 5, y, 1, 3, 0, 0xFF4ADE80);
    }

    private static void drawArmorMiniIcon(int x, int y, int idx) {
        int c = 0xFF6D4AFF;
        if (idx == 0) {
            drawRoundedRect(x, y + 1, 8, 4, 1, c);
            drawRoundedRect(x + 1, y + 4, 6, 3, 1, c);
        } else if (idx == 1) {
            drawRoundedRect(x, y, 9, 6, 1, c);
            drawRoundedRect(x - 1, y + 1, 2, 4, 1, c);
            drawRoundedRect(x + 8, y + 1, 2, 4, 1, c);
        } else if (idx == 2) {
            drawRoundedRect(x + 1, y, 7, 3, 1, c);
            drawRoundedRect(x + 2, y + 3, 3, 5, 1, c);
            drawRoundedRect(x + 5, y + 3, 3, 5, 1, c);
        } else {
            drawRoundedRect(x + 1, y, 3, 6, 1, c);
            drawRoundedRect(x + 5, y, 3, 6, 1, c);
        }
    }

    private static void drawHeaderIcon(int x, int y, int type) {
        int c = 0xFFE0F2FE;
        if (type == 0) { // shield
            drawRoundedRect(x, y, 8, 6, 1, c);
            drawRoundedRect(x + 2, y + 5, 4, 3, 1, c);
        } else if (type == 1) { // grid
            drawRoundedRect(x, y, 3, 3, 0, c);
            drawRoundedRect(x + 4, y, 3, 3, 0, c);
            drawRoundedRect(x, y + 4, 3, 3, 0, c);
            drawRoundedRect(x + 4, y + 4, 3, 3, 0, c);
        } else if (type == 2) { // clock
            drawRing(x + 4, y + 4, 4, 1.4f, c, 0x00000000);
            drawRoundedRect(x + 4, y + 2, 1, 3, 0, c);
            drawRoundedRect(x + 4, y + 4, 3, 1, 0, c);
        } else if (type == 3) { // potion
            drawPotionIcon(x, y, c);
        } else { // bolt
            drawBoltIcon(x, y, c);
        }
    }

    private static void drawCategoryIcon(int x, int y, int idx) {
        int c = 0xFFB8C2D1;
        if (idx == 0) { // combat
            drawRoundedRect(x, y + 2, 8, 2, 0, c);
            drawRoundedRect(x + 3, y, 2, 7, 0, c);
        } else if (idx == 1) { // movement
            drawRoundedRect(x, y + 2, 8, 2, 0, c);
            drawRoundedRect(x + 2, y, 2, 6, 0, c);
        } else if (idx == 2) { // render eye
            drawEyeIcon(x, y, c);
        } else if (idx == 3) { // player
            drawCircle(x + 4, y + 2, 2, c);
            drawRoundedRect(x + 1, y + 5, 6, 3, 1, c);
        } else { // utils
            drawCross(x + 4, y + 4, c);
        }
    }

    private static void drawSoraLogo(float cx, float cy, float size) {
        int white = 0xFFFFFFFF;
        // Outer chevron mountain
        drawPoly(cx, cy - size, cx - size * 1.15f, cy + size * 0.72f, cx - size * 0.55f, cy + size * 0.72f, white);
        drawPoly(cx, cy - size, cx + size * 1.15f, cy + size * 0.72f, cx + size * 0.55f, cy + size * 0.72f, white);
        // Inner dark cutout
        drawPoly(cx, cy - size * 0.55f, cx - size * 0.38f, cy + size * 0.22f, cx + size * 0.38f, cy + size * 0.22f, 0xFF101B2D);
        // Inner white peak
        drawPoly(cx, cy + size * 0.05f, cx - size * 0.55f, cy + size * 0.72f, cx + size * 0.55f, cy + size * 0.72f, white);
        drawPoly(cx, cy + size * 0.26f, cx - size * 0.24f, cy + size * 0.62f, cx + size * 0.24f, cy + size * 0.62f, 0xFF101B2D);
    }

    private static void drawPoly(float x1, float y1, float x2, float y2, float x3, float y3, int color) {
        float a = ((color >> 24) & 0xFF) / 255f;
        float rr = ((color >> 16) & 0xFF) / 255f;
        float g = ((color >> 8) & 0xFF) / 255f;
        float b = (color & 0xFF) / 255f;
        GlStateManager.color(rr, g, b, a);

        Tessellator t = Tessellator.getInstance();
        BufferBuilder bb = t.getBuffer();
        bb.begin(GL11.GL_TRIANGLES, DefaultVertexFormats.POSITION);
        bb.pos(x1, y1, 0).endVertex();
        bb.pos(x2, y2, 0).endVertex();
        bb.pos(x3, y3, 0).endVertex();
        t.draw();
        GlStateManager.color(1f, 1f, 1f, 1f);
    }

    private static void drawBeam(float cx, float cy, float angle, float widthRad, float len, int color) {
        float a1 = angle - widthRad / 2f;
        float a2 = angle + widthRad / 2f;
        float x1 = cx + (float) Math.cos(a1) * len;
        float y1 = cy + (float) Math.sin(a1) * len;
        float x2 = cx + (float) Math.cos(a2) * len;
        float y2 = cy + (float) Math.sin(a2) * len;
        drawPoly(cx, cy, x1, y1, x2, y2, color);
    }

    private static void drawGradient(int x, int y, int w, int h, int top, int bottom) {
        float a1 = ((top >> 24) & 0xFF) / 255f, r1 = ((top >> 16) & 0xFF) / 255f, g1 = ((top >> 8) & 0xFF) / 255f, b1 = (top & 0xFF) / 255f;
        float a2 = ((bottom >> 24) & 0xFF) / 255f, r2 = ((bottom >> 16) & 0xFF) / 255f, g2 = ((bottom >> 8) & 0xFF) / 255f, b2 = (bottom & 0xFF) / 255f;
        Tessellator t = Tessellator.getInstance();
        BufferBuilder bb = t.getBuffer();
        bb.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        bb.pos(x + w, y, 0).color(r1, g1, b1, a1).endVertex();
        bb.pos(x, y, 0).color(r1, g1, b1, a1).endVertex();
        bb.pos(x, y + h, 0).color(r2, g2, b2, a2).endVertex();
        bb.pos(x + w, y + h, 0).color(r2, g2, b2, a2).endVertex();
        t.draw();
    }

    private static void drawGradientRoundedTop(int x, int y, int w, int h, int r, int top, int bottom) {
        // simple soft highlight strip
        drawGradient(x + 2, y + 1, w - 4, 1, top, bottom);
    }

    private static void drawMenuIcon(int x, int y, int size, int type, int color) {
        if (type == 0) {
            drawPoly(x + 6, y, x + 12, y + 10, x, y + 10, color);
        } else if (type == 1) {
            drawRoundedRect(x, y + 2, 12, 2, 0, color);
            drawRoundedRect(x + 2, y + 5, 8, 2, 0, color);
            drawRoundedRect(x + 4, y + 8, 4, 2, 0, color);
        } else if (type == 2) {
            drawCircle(x + 6, y + 3, 3, color);
            drawRoundedRect(x + 1, y + 7, 10, 4, 2, color);
        } else {
            drawRing(x + 6, y + 6, 5, 2f, color, 0x00000000);
            drawCircle(x + 6, y + 6, 2, 0xFF11151D);
        }
    }

    private static void drawWindowIcon(int x, int y, int color) {
        drawRoundedOutline(x, y, 8, 8, 1, 1f, color);
        drawRoundedRect(x + 2, y + 2, 4, 4, 1, color);
    }
}
