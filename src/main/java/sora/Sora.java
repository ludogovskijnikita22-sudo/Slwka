package funcor.visuals;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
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
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemCooldownTracker;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ChatAllowedCharacters;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.client.event.ClientChatEvent;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.client.event.RenderBlockOverlayEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.client.event.RenderSpecificHandEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.BufferUtils;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.Display;
import org.lwjgl.opengl.GL11;

import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.Random;
import java.util.WeakHashMap;

@Mod(modid = FuncorVisuals.MODID, name = "FuncorVisuals", version = "1.0",
        clientSideOnly = true, acceptedMinecraftVersions = "[1.12.2]")
public class FuncorVisuals {

    public static final String MODID = "funcorvisuals";
    static final Minecraft mc = Minecraft.getMinecraft();

    static final int ACCENT = 0xFF8C9BFF;
    static final String SERVER_NAME = "FunCore";
    static final String SERVER_IP = "f1.rustix.me:30487";

    static final long VIS_CACHE_MS = 150;
    static final long TARGET_CACHE_MS = 100;
    static final int FONT_CACHE_MAX = 512;

    // ==================================================================
    // Темы
    // ==================================================================

    public static class Theme {
        public final String name;
        public final int accent;
        public final int bg;
        public final int field;
        public final int sep;
        public final int rowHov;
        public final int rowOn;
        public final int skyTop;
        public final int skyMid;
        public final int skyBottom;
        public final int fog;

        Theme(String name, int accent, int bg, int field, int sep,
              int rowHov, int rowOn, int skyTop, int skyMid, int skyBottom, int fog) {
            this.name = name;
            this.accent = accent;
            this.bg = bg;
            this.field = field;
            this.sep = sep;
            this.rowHov = rowHov;
            this.rowOn = rowOn;
            this.skyTop = skyTop;
            this.skyMid = skyMid;
            this.skyBottom = skyBottom;
            this.fog = fog;
        }
    }

    static final Theme[] THEMES = {
            new Theme("Midnight", 0xFF8C9BFF, 0xF50A0B12, 0xFF0F1119, 0xFF22263A,
                    0xFF161927, 0xFF1B1F35, 0xFF04050B, 0xFF0E1428, 0xFF1E2748, 0xFF1B2238),
            new Theme("Crimson", 0xFFFF5C77, 0xF50D0709, 0xFF140B0E, 0xFF3A1D24,
                    0xFF1F1115, 0xFF2B161C, 0xFF0B0406, 0xFF230D14, 0xFF3D1722, 0xFF2E131A),
            new Theme("Emerald", 0xFF4ADE80, 0xF5070D09, 0xFF0B140E, 0xFF1D3A27,
                    0xFF112016, 0xFF162B1D, 0xFF030A06, 0xFF0B2114, 0xFF163D26, 0xFF12301E),
            new Theme("Cyber", 0xFF22D3EE, 0xF5060C0E, 0xFF0A1317, 0xFF1B3842,
                    0xFF0F1F24, 0xFF142B33, 0xFF02090B, 0xFF081E24, 0xFF103A47, 0xFF0C2C36),
            new Theme("Violet", 0xFFC084FC, 0xF50B0710, 0xFF110C19, 0xFF2E2142,
                    0xFF1B1326, 0xFF251A35, 0xFF06030B, 0xFF1A0E2E, 0xFF321D54, 0xFF25163E),
            new Theme("Amber", 0xFFFBBF24, 0xF50D0A04, 0xFF151008, 0xFF3B2E14,
                    0xFF21190C, 0xFF2E2311, 0xFF0A0702, 0xFF261B08, 0xFF4A3610, 0xFF38290C)
    };

    static int themeIndex = 0;

    static Theme theme() {
        int i = themeIndex;
        if (i < 0) i = 0;
        if (i >= THEMES.length) i = THEMES.length - 1;
        return THEMES[i];
    }

    static int accent() {
        return theme().accent;
    }

    static void setTheme(int idx) {
        int n = THEMES.length;
        themeIndex = ((idx % n) + n) % n;
        Module themesMod = findModule("Themes");
        if (themesMod != null) {
            Setting st = themesMod.findSetting("Theme");
            if (st != null) st.cycleIndex = themeIndex;
        }
        saveConfig();
    }

    static Module findModule(String name) {
        for (Module m : MODULES) {
            if (m.name.equalsIgnoreCase(name)) return m;
        }
        return null;
    }

    static Module findModuleLoose(String name) {
        String n = name.replace(" ", "").toLowerCase(Locale.ROOT);
        for (Module m : MODULES) {
            if (m.name.replace(" ", "").toLowerCase(Locale.ROOT).equals(n)) return m;
        }
        return null;
    }

    // ==================================================================
    // Категории
    // ==================================================================

    public enum Category {
        MOVEMENT("Movement"), VISUALS("Visuals"),
        PLAYER("Player"), CFG("Configs");

        final String label;

        Category(String label) {
            this.label = label;
        }
    }

    public static class Setting {
        public enum Type { BOOL, NUMBER, CYCLE }

        public final String name;
        public final Type type;
        public final float min, max, step;
        public boolean boolValue;
        public float numValue;
        public final String[] options;
        public int cycleIndex;

        private Setting(String name, Type type, boolean b, float min, float max, float step, float num,
                        String[] options, int cycleIndex) {
            this.name = name;
            this.type = type;
            this.boolValue = b;
            this.min = min;
            this.max = max;
            this.step = step;
            this.numValue = num;
            this.options = options;
            this.cycleIndex = cycleIndex;
        }

        public static Setting bool(String name, boolean def) {
            return new Setting(name, Type.BOOL, def, 0, 0, 0, 0, null, 0);
        }

        public static Setting number(String name, float min, float max, float step, float def) {
            return new Setting(name, Type.NUMBER, false, min, max, step, def, null, 0);
        }

        public static Setting cycle(String name, String[] options, int defIndex) {
            int di = Math.max(0, Math.min(options.length - 1, defIndex));
            return new Setting(name, Type.CYCLE, false, 0, 0, 0, 0, options, di);
        }

        public String cycleValue() {
            if (options == null || options.length == 0) return "";
            return options[Math.max(0, Math.min(options.length - 1, cycleIndex))];
        }
    }

    public static class Module {
        final String name;
        final Category category;
        final List<Setting> settings = new ArrayList<Setting>();
        boolean enabled = false;
        int bindKey = Keyboard.KEY_NONE;

        Module(String name, Category category) {
            this.name = name;
            this.category = category;
        }

        void toggle() {
            enabled = !enabled;
            if (enabled) onEnable(); else onDisable();
            saveConfig();
        }

        Setting findSetting(String n) {
            for (Setting s : settings) {
                if (s.name.equalsIgnoreCase(n)) return s;
            }
            return null;
        }

        float getNum(String n, float def) {
            Setting s = findSetting(n);
            return s == null ? def : s.numValue;
        }

        boolean getBool(String n, boolean def) {
            Setting s = findSetting(n);
            return s == null ? def : s.boolValue;
        }

        int getCycle(String n, int def) {
            Setting s = findSetting(n);
            return s == null ? def : s.cycleIndex;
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

    // ==================================================================
    // Модули (визуальные)
    // ==================================================================

    static final Module SPRINT = add(new Module("Auto Sprint", Category.MOVEMENT) {
        @Override void onTick() {
            if (mc.player.moveForward > 0 && !mc.player.isSneaking()
                    && !mc.player.collidedHorizontally
                    && mc.player.getFoodStats().getFoodLevel() > 6) {
                mc.player.setSprinting(true);
            }
        }
    });

    static final Module CHINA_HAT = add(new Module("China Hat", Category.MOVEMENT) {
        {
            settings.add(Setting.number("Radius", 0.2f, 1.0f, 0.05f, 0.45f));
            settings.add(Setting.number("Height", 0.3f, 2.0f, 0.05f, 0.65f));
        }
    });

    static final Module JUMP_CIRCLES = add(new Module("JumpCircles", Category.MOVEMENT) {
        {
            settings.add(Setting.number("Size", 0.5f, 4f, 0.1f, 1.6f));
            settings.add(Setting.number("Life", 200f, 2000f, 100f, 900f));
        }
    });

    static final Module PARTICLES = add(new Module("Particles", Category.MOVEMENT) {
        {
            settings.add(Setting.number("Rate", 0f, 20f, 1f, 6f));
            settings.add(Setting.number("Life", 200f, 5000f, 100f, 2000f));
        }
    });

    static final Module TRAIL = add(new Module("Trail", Category.MOVEMENT) {
        {
            settings.add(Setting.number("Life", 200f, 3000f, 100f, 1200f));
        }
    });

    static final Module VIEW_MODEL = add(new Module("ViewModel", Category.VISUALS) {
        {
            settings.add(Setting.number("Offset X", -1f, 1f, 0.01f, 0f));
            settings.add(Setting.number("Offset Y", -1f, 1f, 0.01f, 0f));
            settings.add(Setting.number("Offset Z", -1f, 1f, 0.01f, 0f));
            settings.add(Setting.number("Scale", 0.3f, 2f, 0.05f, 1f));
        }
    });

    static final Module AMBIENCE = add(new Module("Ambience", Category.VISUALS));

    static final Module NORENDER = add(new Module("NoRender", Category.VISUALS));

    static final Module NAMETAGS = add(new Module("NameTags", Category.VISUALS));

    static final Module HUD = add(new Module("Hud", Category.VISUALS));

    static int savedClouds = -1;

    static final Module CUSTOM_SKY = add(new Module("Custom Sky", Category.VISUALS) {
        {
            settings.add(Setting.cycle("Style", new String[]{"Nebula", "Gradient", "Stars", "Aurora"}, 0));
            settings.add(Setting.bool("Stars", true));
            settings.add(Setting.bool("Sun & Moon", true));
            settings.add(Setting.bool("Aurora", true));
        }

        @Override void onEnable() {
            if (mc.gameSettings != null) {
                if (savedClouds == -1) savedClouds = mc.gameSettings.clouds;
                mc.gameSettings.clouds = 0;
            }
        }

        @Override void onDisable() {
            if (mc.gameSettings != null && savedClouds != -1) {
                mc.gameSettings.clouds = savedClouds;
                savedClouds = -1;
            }
        }

        @Override void onTick() {
            if (mc.gameSettings != null && mc.gameSettings.clouds != 0) {
                if (savedClouds == -1) savedClouds = mc.gameSettings.clouds;
                mc.gameSettings.clouds = 0;
            }
        }
    });

    static final Module CUSTOM_WORLD = add(new Module("CustomWorld", Category.VISUALS) {
        {
            settings.add(Setting.bool("Time Control", true));
            settings.add(Setting.number("Time", 0f, 24000f, 100f, 6000f));
            settings.add(Setting.bool("No Weather", true));
        }

        @Override void onTick() {
            if (mc.world == null) return;
            if (getBool("Time Control", true)) {
                mc.world.setWorldTime((long) getNum("Time", 6000f));
            }
            if (getBool("No Weather", true)) {
                mc.world.setRainStrength(0f);
                mc.world.setThunderStrength(0f);
            }
        }
    });

    static final Module THEMES_MOD = add(new Module("Themes", Category.VISUALS) {
        {
            String[] names = new String[THEMES.length];
            for (int i = 0; i < THEMES.length; i++) names[i] = THEMES[i].name;
            settings.add(Setting.cycle("Theme", names, 0));
        }

        @Override void onTick() {
            Setting st = findSetting("Theme");
            if (st != null && st.cycleIndex != themeIndex) {
                int idx = st.cycleIndex;
                themeIndex = ((idx % THEMES.length) + THEMES.length) % THEMES.length;
            }
        }
    });

    static final KeyBinding GUI_KEY = new KeyBinding("Open menu", Keyboard.KEY_RSHIFT, "FuncorVisuals");

    @Mod.EventHandler
    public void init(FMLInitializationEvent e) {
        ClientRegistry.registerKeyBinding(GUI_KEY);
        MinecraftForge.EVENT_BUS.register(this);
        loadConfig();
        if (CUSTOM_SKY.enabled) CUSTOM_SKY.onEnable();
        Setting st = THEMES_MOD.findSetting("Theme");
        if (st != null) st.cycleIndex = themeIndex;
    }

    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent e) {
        try { setWindowIcon(); } catch (Throwable ignored) {}
    }

    static void setWindowIcon() {
        int size = 32;
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                float t = (x + y) / (float) (size * 2 - 2);
                int r = (int) (10 + (140 - 10) * t);
                int g = (int) (11 + (155 - 11) * t);
                int b = (int) (18 + (255 - 18) * t);
                img.setRGB(x, y, 0xFF000000 | (r << 16) | (g << 8) | b);
            }
        }
        Graphics2D g2 = img.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 18));
        g2.setColor(Color.WHITE);
        FontMetrics fm = g2.getFontMetrics();
        String txt = "FV";
        int tx = (size - fm.stringWidth(txt)) / 2;
        int ty = (size + fm.getAscent() - fm.getDescent()) / 2;
        g2.drawString(txt, tx, ty);
        g2.dispose();
        ByteBuffer big = toIconBuffer(img, size);
        BufferedImage small = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        Graphics2D gs = small.createGraphics();
        gs.drawImage(img, 0, 0, 16, 16, null);
        gs.dispose();
        ByteBuffer smallBuf = toIconBuffer(small, 16);
        try { Display.setIcon(new ByteBuffer[]{smallBuf, big}); } catch (Throwable ignored) {}
    }

    static ByteBuffer toIconBuffer(BufferedImage img, int size) {
        int[] pixels = img.getRGB(0, 0, size, size, null, 0, size);
        ByteBuffer buf = BufferUtils.createByteBuffer(size * size * 4);
        for (int px : pixels) {
            buf.put((byte) ((px >> 16) & 0xFF));
            buf.put((byte) ((px >> 8) & 0xFF));
            buf.put((byte) (px & 0xFF));
            buf.put((byte) ((px >> 24) & 0xFF));
        }
        buf.flip();
        return buf;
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
        if (!Keyboard.getEventKeyState()) return;
        if (GUI_KEY.isPressed() && mc.currentScreen == null) {
            mc.displayGuiScreen(new ClickGui());
            return;
        }
        if (mc.currentScreen == null && mc.player != null) {
            int key = Keyboard.getEventKey();
            if (key != Keyboard.KEY_NONE) {
                for (Module m : MODULES) {
                    if (m.bindKey == key) m.toggle();
                }
            }
        }
    }

    static boolean pendingHudEditor = false;

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        if (pendingHudEditor && mc.currentScreen == null) {
            pendingHudEditor = false;
            mc.displayGuiScreen(new HudEditor());
        }
        if (mc.player == null || mc.world == null) return;

        for (int i = 0, n = MODULES.size(); i < n; i++) {
            Module m = MODULES.get(i);
            if (m.enabled) m.onTick();
        }

        updateParticles();
        updateJumpCircles();
        updateTrail();
    }

    // ------------------------------------------------------------------
    // Чат-команды
    // ------------------------------------------------------------------

    @SubscribeEvent
    public void onChat(ClientChatEvent e) {
        String msg = e.getMessage();
        if (msg == null) return;
        String trimmed = msg.trim();
        if (trimmed.startsWith(".bind") || trimmed.startsWith(".kfg") || trimmed.startsWith(".hud")) {
            e.setCanceled(true);
            handleCommand(trimmed);
        }
    }

    static void chatMsg(String s) {
        if (mc.player != null) {
            mc.player.sendMessage(new TextComponentString(
                    TextFormatting.LIGHT_PURPLE + "[FV] " + TextFormatting.RESET + s));
        }
    }

    static int parseKey(String s) {
        if (s == null || s.isEmpty()) return Keyboard.KEY_NONE;
        String up = s.toUpperCase(Locale.ROOT);
        if (up.equals("RSHIFT")) return Keyboard.KEY_RSHIFT;
        if (up.equals("LSHIFT")) return Keyboard.KEY_LSHIFT;
        if (up.equals("RCTRL")) return Keyboard.KEY_RCONTROL;
        if (up.equals("LCTRL")) return Keyboard.KEY_LCONTROL;
        if (up.equals("ESC")) return Keyboard.KEY_ESCAPE;
        if (up.equals("SPACE")) return Keyboard.KEY_SPACE;
        if (up.equals("TAB")) return Keyboard.KEY_TAB;
        if (up.equals("ENTER")) return Keyboard.KEY_RETURN;
        if (up.equals("BACK")) return Keyboard.KEY_BACK;
        if (up.equals("UP")) return Keyboard.KEY_UP;
        if (up.equals("DOWN")) return Keyboard.KEY_DOWN;
        if (up.equals("LEFT")) return Keyboard.KEY_LEFT;
        if (up.equals("RIGHT")) return Keyboard.KEY_RIGHT;
        int idx = Keyboard.getKeyIndex(up);
        if (idx != Keyboard.KEY_NONE) return idx;
        return Keyboard.KEY_NONE;
    }

    static void handleCommand(String raw) {
        String[] parts = raw.split("\\s+");
        if (parts.length == 0) return;

        if (parts[0].equalsIgnoreCase(".hud")) {
            if (parts.length < 2) {
                HUD.toggle();
                chatMsg("Hud: " + (HUD.enabled ? "ON" : "OFF"));
                return;
            }
            String sub = parts[1].toLowerCase(Locale.ROOT);
            if (sub.equals("on")) { HUD.enabled = true; saveConfig(); chatMsg("Hud: ON"); }
            else if (sub.equals("off")) { HUD.enabled = false; saveConfig(); chatMsg("Hud: OFF"); }
            else if (sub.equals("edit")) { pendingHudEditor = true; chatMsg("Открываю редактор HUD..."); }
            else if (sub.equals("reset")) {
                resetHudPositions();
                saveConfig();
                chatMsg("Позиции HUD сброшены.");
            } else if (sub.equals("list")) {
                chatMsg("Hud=" + (HUD.enabled ? "ON" : "OFF")
                        + " | Watermark/Target/Armor/Inventory/Cooldowns/Potions/Modules");
            } else chatMsg(".hud [on/off/edit/reset/list]");
            return;
        }

        if (parts[0].equalsIgnoreCase(".bind")) {
            if (parts.length < 2) {
                chatMsg(".bind add <модуль> <клавиша> | .bind del <модуль> | .bind list | .bind clear");
                return;
            }
            String sub = parts[1].toLowerCase(Locale.ROOT);
            if (sub.equals("list")) {
                StringBuilder sb = new StringBuilder("Бинды: ");
                boolean any = false;
                for (int i = 0, n = MODULES.size(); i < n; i++) {
                    Module m = MODULES.get(i);
                    if (m.bindKey != Keyboard.KEY_NONE) {
                        if (any) sb.append(", ");
                        sb.append(m.name).append(" -> ").append(Keyboard.getKeyName(m.bindKey));
                        any = true;
                    }
                }
                if (!any) sb.append("нет");
                chatMsg(sb.toString());
                return;
            }
            if (sub.equals("clear")) {
                for (int i = 0, n = MODULES.size(); i < n; i++) MODULES.get(i).bindKey = Keyboard.KEY_NONE;
                saveConfig();
                chatMsg("Все бинды очищены.");
                return;
            }
            if (sub.equals("del") || sub.equals("remove")) {
                if (parts.length < 3) { chatMsg("Использование: .bind del <модуль>"); return; }
                StringBuilder modName = new StringBuilder();
                for (int i = 2; i < parts.length; i++) {
                    if (i > 2) modName.append(' ');
                    modName.append(parts[i]);
                }
                Module m = findModuleLoose(modName.toString());
                if (m == null) { chatMsg("Модуль не найден: " + modName); return; }
                m.bindKey = Keyboard.KEY_NONE;
                saveConfig();
                chatMsg("Бинд снят с " + m.name);
                return;
            }
            if (sub.equals("add") || sub.equals("set")) {
                if (parts.length < 4) { chatMsg("Использование: .bind add <модуль> <клавиша>"); return; }
                String keyStr = parts[parts.length - 1];
                StringBuilder modName = new StringBuilder();
                for (int i = 2; i < parts.length - 1; i++) {
                    if (i > 2) modName.append(' ');
                    modName.append(parts[i]);
                }
                Module m = findModuleLoose(modName.toString());
                if (m == null) { chatMsg("Модуль не найден: " + modName); return; }
                int key = parseKey(keyStr);
                if (key == Keyboard.KEY_NONE) { chatMsg("Клавиша не найдена: " + keyStr); return; }
                m.bindKey = key;
                saveConfig();
                chatMsg(m.name + " -> " + Keyboard.getKeyName(key));
                return;
            }
            if (parts.length >= 3) {
                String keyStr = parts[parts.length - 1];
                StringBuilder modName = new StringBuilder();
                for (int i = 1; i < parts.length - 1; i++) {
                    if (i > 1) modName.append(' ');
                    modName.append(parts[i]);
                }
                Module m = findModuleLoose(modName.toString());
                if (m != null) {
                    int key = parseKey(keyStr);
                    if (key != Keyboard.KEY_NONE) {
                        m.bindKey = key;
                        saveConfig();
                        chatMsg(m.name + " -> " + Keyboard.getKeyName(key));
                        return;
                    }
                }
            }
            chatMsg("Неизвестная подкоманда .bind");
            return;
        }

        if (parts[0].equalsIgnoreCase(".kfg")) {
            if (parts.length < 2) {
                chatMsg(".kfg save <имя> | .kfg load <имя> | .kfg del <имя> | .kfg list");
                return;
            }
            String sub = parts[1].toLowerCase(Locale.ROOT);
            File dir = getSlotsDir();

            if (sub.equals("list")) {
                File[] files = dir.listFiles();
                StringBuilder sb = new StringBuilder("Слоты: ");
                boolean any = false;
                if (files != null) {
                    for (File f : files) {
                        if (f.isFile() && f.getName().endsWith(".properties")) {
                            if (any) sb.append(", ");
                            sb.append(f.getName().substring(0, f.getName().length() - ".properties".length()));
                            any = true;
                        }
                    }
                }
                if (!any) sb.append("нет");
                chatMsg(sb.toString());
                return;
            }

            String slot = parts.length >= 3 ? parts[2] : "1";
            String safe = sanitizeSlot(slot);
            File file = new File(dir, safe + ".properties");

            if (sub.equals("save")) { saveToFile(file); chatMsg("Сохранено в слот: " + safe); return; }
            if (sub.equals("load")) {
                if (!file.exists()) { chatMsg("Слот не найден: " + safe); return; }
                loadFromFile(file, true);
                chatMsg("Загружен слот: " + safe);
                return;
            }
            if (sub.equals("del") || sub.equals("delete")) {
                if (file.exists() && file.delete()) chatMsg("Слот удалён: " + safe);
                else chatMsg("Не удалось удалить слот: " + safe);
                return;
            }
            chatMsg("Неизвестная подкоманда .kfg");
        }
    }

    static String sanitizeSlot(String s) {
        String out = s.replaceAll("[^a-zA-Z0-9_\\-]", "_");
        if (out.isEmpty()) out = "1";
        return out;
    }

    static File getSlotsDir() {
        File base = Loader.instance().getConfigDir();
        if (base == null) base = new File("config");
        File dir = new File(base, "funcorvisuals_cfgs");
        if (!dir.exists()) dir.mkdirs();
        return dir;
    }

    static List<File> listConfigs() {
        File dir = getSlotsDir();
        List<File> list = new ArrayList<File>();
        File[] files = dir.listFiles();
        if (files != null) {
            for (File f : files) {
                if (f.isFile() && f.getName().endsWith(".properties")) list.add(f);
            }
        }
        Collections.sort(list, new Comparator<File>() {
            @Override
            public int compare(File a, File b) {
                return a.getName().compareToIgnoreCase(b.getName());
            }
        });
        return list;
    }

    static File newAutoSaveFile() {
        File dir = getSlotsDir();
        for (int n = 1; n < 10000; n++) {
            File f = new File(dir, n + ".properties");
            if (!f.exists()) return f;
        }
        return new File(dir, "auto_" + System.currentTimeMillis() + ".properties");
    }

    // ------------------------------------------------------------------
    // Events
    // ------------------------------------------------------------------

    @SubscribeEvent
    public void onFogColors(EntityViewRenderEvent.FogColors e) {
        if (!AMBIENCE.enabled) return;
        int c = theme().fog;
        e.setRed(((c >> 16) & 255) / 255f);
        e.setGreen(((c >> 8) & 255) / 255f);
        e.setBlue((c & 255) / 255f);
    }

    @SubscribeEvent
    public void onFogDensity(EntityViewRenderEvent.FogDensity e) {
        if (!AMBIENCE.enabled) return;
        e.setDensity(0.015f);
        e.setCanceled(true);
    }

    @SubscribeEvent
    public void onBlockOverlay(RenderBlockOverlayEvent e) {
        if (NORENDER.enabled) e.setCanceled(true);
    }

    @SubscribeEvent
    public void onOverlayPre(RenderGameOverlayEvent.Pre e) {
        if (!NORENDER.enabled) return;
        RenderGameOverlayEvent.ElementType t = e.getType();
        if (t == RenderGameOverlayEvent.ElementType.PORTAL
                || t == RenderGameOverlayEvent.ElementType.VIGNETTE
                || t == RenderGameOverlayEvent.ElementType.BOSSINFO
                || t == RenderGameOverlayEvent.ElementType.BOSSHEALTH
                || t == RenderGameOverlayEvent.ElementType.HELMET) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onCameraSetup(EntityViewRenderEvent.CameraSetup e) {
        if (NORENDER.enabled) e.setRoll(0f);
    }

    @SubscribeEvent
    public void onSpecialPre(RenderLivingEvent.Specials.Pre e) {
        if (NAMETAGS.enabled) e.setCanceled(true);
    }

    // ViewModel — отдельный рендер руки с оффсетом/масштабом
    @SubscribeEvent
    public void onRenderHand(RenderSpecificHandEvent event) {
        if (!VIEW_MODEL.enabled) return;
        if (event.getHand() != EnumHand.MAIN_HAND) return;
        ItemStack stack = event.getItemStack();
        if (stack == null || stack.isEmpty()) return;

        event.setCanceled(true);

        float offX = VIEW_MODEL.getNum("Offset X", 0f);
        float offY = VIEW_MODEL.getNum("Offset Y", 0f);
        float offZ = VIEW_MODEL.getNum("Offset Z", 0f);
        float scale = VIEW_MODEL.getNum("Scale", 1f);

        GlStateManager.pushMatrix();
        GlStateManager.translate(0.56f + offX, -0.52f + offY, -0.72f + offZ);
        GlStateManager.scale(scale, scale, scale);
        mc.getItemRenderer().renderItem(mc.player, stack,
                net.minecraft.client.renderer.block.model.ItemCameraTransforms.TransformType.FIRST_PERSON_RIGHT_HAND);
        GlStateManager.popMatrix();
    }

    static void resetGlState() {
        GlStateManager.enableTexture2D();
        GlStateManager.enableLighting();
        GlStateManager.enableCull();
        GlStateManager.disableBlend();
        GlStateManager.enableDepth();
        GlStateManager.depthMask(true);
        GlStateManager.color(1f, 1f, 1f, 1f);
    }

    @SubscribeEvent
    public void onRenderWorldLast(RenderWorldLastEvent event) {
        if (mc.player == null || mc.world == null) return;
        if (!Display.isVisible()) return;

        boolean needSky = CUSTOM_SKY.enabled;
        boolean needPar = PARTICLES.enabled && !PARTICLES_LIST.isEmpty();
        boolean needCir = JUMP_CIRCLES.enabled && !CIRCLES.isEmpty();
        boolean needTrail = TRAIL.enabled && !TRAIL_POINTS.isEmpty();
        boolean needTags = NAMETAGS.enabled;
        boolean needHat = CHINA_HAT.enabled;
        if (!needSky && !needPar && !needCir && !needTrail && !needTags && !needHat) return;

        skyViewerX = mc.getRenderManager().viewerPosX;
        skyViewerY = mc.getRenderManager().viewerPosY;
        skyViewerZ = mc.getRenderManager().viewerPosZ;

        float pt = event.getPartialTicks();

        if (needSky) renderCustomSky(pt);
        if (needPar) renderParticles();
        if (needTrail) renderTrail(pt);
        if (needCir) renderJumpCircles();
        if (needHat) renderChinaHat(pt);
        if (needTags) renderNameTags(pt);
    }

    static double skyViewerX, skyViewerY, skyViewerZ;

    // ------------------------------------------------------------------
    // China Hat
    // ------------------------------------------------------------------

    private void renderChinaHat(float pt) {
        if (mc.player == null) return;

        double px = mc.player.lastTickPosX + (mc.player.posX - mc.player.lastTickPosX) * pt;
        double py = mc.player.lastTickPosY + (mc.player.posY - mc.player.lastTickPosY) * pt;
        double pz = mc.player.lastTickPosZ + (mc.player.posZ - mc.player.lastTickPosZ) * pt;

        double hx = px - skyViewerX;
        double hy = py - skyViewerY + mc.player.height + 0.02;
        double hz = pz - skyViewerZ;

        float radius = CHINA_HAT.getNum("Radius", 0.45f);
        float height = CHINA_HAT.getNum("Height", 0.65f);

        int acc = accent();
        float cr = ((acc >> 16) & 255) / 255f;
        float cg = ((acc >> 8) & 255) / 255f;
        float cb = (acc & 255) / 255f;

        double topY = hy + height;
        double baseY = hy;
        long time = System.currentTimeMillis();
        double rot = time * 0.0007;

        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
        GlStateManager.depthMask(false);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glDepthFunc(GL11.GL_LEQUAL);

        Tessellator ts = Tessellator.getInstance();
        BufferBuilder buf = ts.getBuffer();
        int seg = 16;

        buf.begin(GL11.GL_TRIANGLES, DefaultVertexFormats.POSITION_COLOR);
        for (int i = 0; i < seg; i++) {
            double a1 = (i / (double) seg) * Math.PI * 2.0 + rot;
            double a2 = ((i + 1) / (double) seg) * Math.PI * 2.0 + rot;
            double x1 = hx + Math.cos(a1) * radius;
            double z1 = hz + Math.sin(a1) * radius;
            double x2 = hx + Math.cos(a2) * radius;
            double z2 = hz + Math.sin(a2) * radius;

            buf.pos(hx, topY, hz).color(cr, cg, cb, 0.85f).endVertex();
            buf.pos(x1, baseY, z1).color(cr, cg, cb, 0.30f).endVertex();
            buf.pos(x2, baseY, z2).color(cr, cg, cb, 0.30f).endVertex();
        }
        ts.draw();

        buf.begin(GL11.GL_TRIANGLES, DefaultVertexFormats.POSITION_COLOR);
        for (int i = 0; i < seg; i++) {
            double a1 = (i / (double) seg) * Math.PI * 2.0 + rot;
            double a2 = ((i + 1) / (double) seg) * Math.PI * 2.0 + rot;
            double x1 = hx + Math.cos(a1) * radius;
            double z1 = hz + Math.sin(a1) * radius;
            double x2 = hx + Math.cos(a2) * radius;
            double z2 = hz + Math.sin(a2) * radius;

            buf.pos(hx, baseY, hz).color(cr, cg, cb, 0.10f).endVertex();
            buf.pos(x1, baseY, z1).color(cr, cg, cb, 0.35f).endVertex();
            buf.pos(x2, baseY, z2).color(cr, cg, cb, 0.35f).endVertex();
        }
        ts.draw();

        GL11.glLineWidth(1.5f);
        buf.begin(GL11.GL_LINES, DefaultVertexFormats.POSITION_COLOR);
        for (int i = 0; i < seg; i++) {
            double a1 = (i / (double) seg) * Math.PI * 2.0 + rot;
            double a2 = ((i + 1) / (double) seg) * Math.PI * 2.0 + rot;
            double x1 = hx + Math.cos(a1) * radius;
            double z1 = hz + Math.sin(a1) * radius;
            double x2 = hx + Math.cos(a2) * radius;
            double z2 = hz + Math.sin(a2) * radius;

            buf.pos(hx, topY, hz).color(1f, 1f, 1f, 0.9f).endVertex();
            buf.pos(x1, baseY, z1).color(cr, cg, cb, 1f).endVertex();

            buf.pos(x1, baseY, z1).color(cr, cg, cb, 0.8f).endVertex();
            buf.pos(x2, baseY, z2).color(cr, cg, cb, 0.8f).endVertex();
        }
        ts.draw();

        resetGlState();
    }

    // ------------------------------------------------------------------
    // Trail
    // ------------------------------------------------------------------

    static class TrailPoint {
        double x, y, z;
        long time;
    }

    static final List<TrailPoint> TRAIL_POINTS = new ArrayList<TrailPoint>();
    static long lastTrailAdd = 0;

    static void updateTrail() {
        if (!TRAIL.enabled && TRAIL_POINTS.isEmpty()) return;
        if (mc.player == null || mc.world == null) return;

        long now = System.currentTimeMillis();
        long life = Math.max(100L, (long) TRAIL.getNum("Life", 1200f));

        Iterator<TrailPoint> it = TRAIL_POINTS.iterator();
        while (it.hasNext()) {
            TrailPoint p = it.next();
            if (now - p.time > life) it.remove();
        }

        if (TRAIL.enabled && now - lastTrailAdd > 40) {
            lastTrailAdd = now;
            TrailPoint p = new TrailPoint();
            p.x = mc.player.posX;
            p.y = mc.player.posY + mc.player.height * 0.5;
            p.z = mc.player.posZ;
            p.time = now;
            TRAIL_POINTS.add(p);
        }
    }

    private void renderTrail(float pt) {
        if (TRAIL_POINTS.size() < 2) return;

        long now = System.currentTimeMillis();
        long life = Math.max(100L, (long) TRAIL.getNum("Life", 1200f));
        int acc = accent();
        float ar = ((acc >> 16) & 255) / 255f;
        float ag = ((acc >> 8) & 255) / 255f;
        float ab = (acc & 255) / 255f;

        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
        GlStateManager.depthMask(false);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glDepthFunc(GL11.GL_LEQUAL);

        Tessellator ts = Tessellator.getInstance();
        BufferBuilder buf = ts.getBuffer();
        buf.begin(GL11.GL_QUAD_STRIP, DefaultVertexFormats.POSITION_COLOR);

        for (int i = 0; i < TRAIL_POINTS.size(); i++) {
            TrailPoint p = TRAIL_POINTS.get(i);
            float age = (now - p.time) / (float) life;
            float alpha = (1f - age) * 0.8f;
            if (alpha <= 0.01f) continue;

            double x = p.x - skyViewerX;
            double y = p.y - skyViewerY;
            double z = p.z - skyViewerZ;

            float w = 0.08f * (1f - age);
            buf.pos(x - w, y, z).color(ar, ag, ab, alpha).endVertex();
            buf.pos(x + w, y, z).color(ar, ag, ab, alpha).endVertex();
        }
        ts.draw();

        resetGlState();
    }

    // ------------------------------------------------------------------
    // Custom Sky
    // ------------------------------------------------------------------

    static class Star {
        float x, y, z;
        float size;
        float sinPhase, cosPhase;
        boolean tinted;
    }

    static final Star[] STARS;

    static {
        Random rnd = new Random(1337);
        int n = 140;
        STARS = new Star[n];
        for (int i = 0; i < n; i++) {
            double theta = rnd.nextDouble() * Math.PI * 2.0;
            double phi = Math.acos(2.0 * rnd.nextDouble() - 1.0);
            Star s = new Star();
            s.x = (float) (Math.sin(phi) * Math.cos(theta));
            s.y = (float) Math.cos(phi);
            s.z = (float) (Math.sin(phi) * Math.sin(theta));
            s.size = 0.35f + rnd.nextFloat() * 0.55f;
            s.tinted = (i % 4 == 0);
            double ph = i * 1.7;
            s.sinPhase = (float) Math.sin(ph);
            s.cosPhase = (float) Math.cos(ph);
            STARS[i] = s;
        }
    }

    private void renderCustomSky(float pt) {
        int style = CUSTOM_SKY.getCycle("Style", 0);
        boolean showStars = CUSTOM_SKY.getBool("Stars", true);
        boolean showSunMoon = CUSTOM_SKY.getBool("Sun & Moon", true);
        boolean showAurora = CUSTOM_SKY.getBool("Aurora", true);

        Theme th = theme();
        float topR = ((th.skyTop >> 16) & 255) / 255f;
        float topG = ((th.skyTop >> 8) & 255) / 255f;
        float topB = (th.skyTop & 255) / 255f;
        float botR = ((th.skyBottom >> 16) & 255) / 255f;
        float botG = ((th.skyBottom >> 8) & 255) / 255f;
        float botB = (th.skyBottom & 255) / 255f;
        float accR = ((th.accent >> 16) & 255) / 255f;
        float accG = ((th.accent >> 8) & 255) / 255f;
        float accB = (th.accent & 255) / 255f;

        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
        GlStateManager.depthMask(false);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glDepthFunc(GL11.GL_LEQUAL);

        GL11.glDepthRange(1.0, 1.0);

        GL11.glMatrixMode(GL11.GL_PROJECTION);
        GL11.glPushMatrix();
        GL11.glLoadIdentity();

        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        GL11.glPushMatrix();
        GL11.glLoadIdentity();

        Tessellator ts = Tessellator.getInstance();
        BufferBuilder buf = ts.getBuffer();

        buf.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        buf.pos(-1f, -1f, 0f).color(botR, botG, botB, 1f).endVertex();
        buf.pos(1f, -1f, 0f).color(botR, botG, botB, 1f).endVertex();
        buf.pos(1f, 1f, 0f).color(topR, topG, topB, 1f).endVertex();
        buf.pos(-1f, 1f, 0f).color(topR, topG, topB, 1f).endVertex();
        ts.draw();

        GL11.glMatrixMode(GL11.GL_PROJECTION);
        GL11.glPopMatrix();
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        GL11.glPopMatrix();

        GL11.glDepthRange(0.0, 1.0);

        long worldTime = mc.world.getWorldTime();
        double celestialRad = Math.toRadians((worldTime % 24000L) / 24000.0 * 360.0);
        double R = 100.0;

        if (showStars) {
            float density = style == 2 ? 1.0f : (style == 0 ? 0.75f : 0.45f);
            drawStarsWorld(accR, accG, accB, density, celestialRad, R);
        }
        if (showSunMoon) {
            drawCelestialWorld(accR, accG, accB, celestialRad, R);
        }
        if (showAurora || style == 3) {
            drawAuroraWorld(accR, accG, accB, R);
        }

        resetGlState();
    }

    private void drawStarsWorld(float accR, float accG, float accB, float density,
                                double celestialRad, double R) {
        long time = System.currentTimeMillis();
        double t = time / 500.0;
        float sinT = (float) Math.sin(t);
        float cosT = (float) Math.cos(t);

        float cos = (float) Math.cos(celestialRad);
        float sin = (float) Math.sin(celestialRad);

        int count = (int) (STARS.length * density);

        Tessellator ts = Tessellator.getInstance();
        BufferBuilder buf = ts.getBuffer();
        buf.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);

        for (int i = 0; i < count; i++) {
            Star s = STARS[i];

            float dx = s.x * cos - s.y * sin;
            float dy = s.x * sin + s.y * cos;
            float dz = s.z;

            if (dy < -0.25f) continue;

            float cx = (float) (skyViewerX + dx * R);
            float cy = (float) (skyViewerY + dy * R);
            float cz = (float) (skyViewerZ + dz * R);

            float tw = 0.55f + 0.45f * (sinT * s.cosPhase + cosT * s.sinPhase);

            float r = s.tinted ? accR : 1f;
            float g = s.tinted ? accG : 1f;
            float b = s.tinted ? accB : 1f;
            float a = 0.35f + 0.65f * tw;

            addBillboard(buf, cx, cy, cz, s.size, r, g, b, a);
        }
        ts.draw();
    }

    private void drawCelestialWorld(float accR, float accG, float accB,
                                    double celestialRad, double R) {
        Tessellator ts = Tessellator.getInstance();
        BufferBuilder buf = ts.getBuffer();

        double sdx = Math.cos(celestialRad);
        double sdy = Math.sin(celestialRad);
        double sx = skyViewerX + sdx * R;
        double sy = skyViewerY + sdy * R;
        double sz = skyViewerZ;

        buf.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        addBillboard(buf, sx, sy, sz, 6.0f, 1f, 0.96f, 0.85f, 1f);
        ts.draw();

        buf.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        addBillboard(buf, sx, sy, sz, 14.0f, accR, accG, accB, 0.18f);
        ts.draw();

        double mx = skyViewerX - sdx * R;
        double my = skyViewerY - sdy * R;
        double mz = skyViewerZ;

        buf.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        addBillboard(buf, mx, my, mz, 4.5f, 0.92f, 0.95f, 1f, 0.95f);
        ts.draw();

        buf.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        addBillboard(buf, mx, my, mz, 11.0f, accR, accG, accB, 0.16f);
        ts.draw();
    }

    private void drawAuroraWorld(float accR, float accG, float accB, double R) {
        Tessellator ts = Tessellator.getInstance();
        BufferBuilder buf = ts.getBuffer();
        long t = System.currentTimeMillis();

        int bands = 4;
        int segs = 32;

        for (int band = 0; band < bands; band++) {
            double angOffset = (band / (double) bands) * Math.PI * 2.0;
            float baseY = 22f + band * 12f;

            buf.begin(GL11.GL_QUAD_STRIP, DefaultVertexFormats.POSITION_COLOR);
            for (int i = 0; i <= segs; i++) {
                double u = i / (double) segs;
                double ang = u * Math.PI * 1.6 + angOffset + t / 6000.0;
                double rad = R * 0.85;
                double x = skyViewerX + Math.cos(ang) * rad;
                double z = skyViewerZ + Math.sin(ang) * rad;

                double wave = Math.sin(u * 8.0 + t / 1600.0 + band) * 6.0;
                double y1 = skyViewerY + baseY + wave;
                double y2 = y1 + 28.0 + Math.cos(u * 5.0 - t / 1800.0) * 5.0;

                float edge = (float) (1.0 - Math.abs(u - 0.5) * 1.6);
                if (edge < 0f) edge = 0f;

                float r1 = 0.25f + accR * 0.25f;
                float g1 = 0.95f;
                float b1 = 0.65f + accB * 0.25f;

                buf.pos(x, y1, z).color(r1, g1, b1, 0.30f * edge).endVertex();
                buf.pos(x, y2, z).color(accR, accG, accB, 0f).endVertex();
            }
            ts.draw();
        }
    }

    private void addBillboard(BufferBuilder buf, double cx, double cy, double cz,
                              double size, float r, float g, float b, float a) {
        double nx = skyViewerX - cx;
        double ny = skyViewerY - cy;
        double nz = skyViewerZ - cz;
        double nlen = Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (nlen < 1e-4) return;
        nx /= nlen;
        ny /= nlen;
        nz /= nlen;

        double ux = 0.0, uy = 1.0, uz = 0.0;
        if (Math.abs(ny) > 0.99) {
            ux = 0.0;
            uy = 0.0;
            uz = 1.0;
        }

        double rx = ny * uz - nz * uy;
        double ry = nz * ux - nx * uz;
        double rz = nx * uy - ny * ux;
        double rlen = Math.sqrt(rx * rx + ry * ry + rz * rz);
        if (rlen < 1e-6) return;
        rx /= rlen;
        ry /= rlen;
        rz /= rlen;

        double u2x = ry * nz - rz * ny;
        double u2y = rz * nx - rx * nz;
        double u2z = rx * ny - ry * nx;

        double x1 = cx - rx * size - u2x * size;
        double y1 = cy - ry * size - u2y * size;
        double z1 = cz - rz * size - u2z * size;

        double x2 = cx + rx * size - u2x * size;
        double y2 = cy + ry * size - u2y * size;
        double z2 = cz + rz * size - u2z * size;

        double x3 = cx + rx * size + u2x * size;
        double y3 = cy + ry * size + u2y * size;
        double z3 = cz + rz * size + u2z * size;

        double x4 = cx - rx * size + u2x * size;
        double y4 = cy - ry * size + u2y * size;
        double z4 = cz - rz * size + u2z * size;

        buf.pos(x1, y1, z1).color(r, g, b, a).endVertex();
        buf.pos(x2, y2, z2).color(r, g, b, a).endVertex();
        buf.pos(x3, y3, z3).color(r, g, b, a).endVertex();
        buf.pos(x4, y4, z4).color(r, g, b, a).endVertex();
    }

    // ------------------------------------------------------------------
    // Particles
    // ------------------------------------------------------------------

    static class FvParticle {
        double x, y, z;
        double vx, vy, vz;
        long spawnTime;
        float size;
        float r, g, b, a;
    }

    static final List<FvParticle> PARTICLES_LIST = new ArrayList<FvParticle>();

    static void updateParticles() {
        if (!PARTICLES.enabled && PARTICLES_LIST.isEmpty()) return;
        if (mc.player == null || mc.world == null) return;

        long now = System.currentTimeMillis();
        long life = Math.max(100L, (long) PARTICLES.getNum("Life", 2000f));

        Iterator<FvParticle> it = PARTICLES_LIST.iterator();
        while (it.hasNext()) {
            FvParticle p = it.next();
            if (now - p.spawnTime > life) it.remove();
        }

        for (int i = 0, n = PARTICLES_LIST.size(); i < n; i++) {
            FvParticle p = PARTICLES_LIST.get(i);
            p.x += p.vx;
            p.y += p.vy;
            p.z += p.vz;
            p.vy *= 0.995;
        }

        if (PARTICLES.enabled) {
            int rate = Math.round(PARTICLES.getNum("Rate", 6f));
            if (rate > 0 && mc.world.rand.nextInt(4) == 0) {
                int acc = accent();
                float pr = ((acc >> 16) & 255) / 255f;
                float pg = ((acc >> 8) & 255) / 255f;
                float pb = (acc & 255) / 255f;

                int spawn = Math.max(1, rate / 2);
                for (int i = 0; i < spawn; i++) {
                    FvParticle p = new FvParticle();
                    double angle = mc.world.rand.nextDouble() * Math.PI * 2;
                    double dist = 0.5 + mc.world.rand.nextDouble() * 2.0;
                    p.x = mc.player.posX + Math.cos(angle) * dist;
                    p.y = mc.player.posY + mc.world.rand.nextDouble() * 1.5;
                    p.z = mc.player.posZ + Math.sin(angle) * dist;
                    p.vx = (mc.world.rand.nextDouble() - 0.5) * 0.02;
                    p.vy = 0.02 + mc.world.rand.nextDouble() * 0.02;
                    p.vz = (mc.world.rand.nextDouble() - 0.5) * 0.02;
                    p.spawnTime = now;
                    p.size = 0.04f + mc.world.rand.nextFloat() * 0.04f;
                    p.r = pr; p.g = pg; p.b = pb;
                    p.a = 0.85f;
                    PARTICLES_LIST.add(p);
                }
            }
        }
    }

    private void renderParticles() {
        if (PARTICLES_LIST.isEmpty()) return;

        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
        GlStateManager.depthMask(false);

        Tessellator ts = Tessellator.getInstance();
        BufferBuilder buf = ts.getBuffer();
        buf.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);

        long now = System.currentTimeMillis();
        long life = Math.max(100L, (long) PARTICLES.getNum("Life", 2000f));

        for (int i = 0, n = PARTICLES_LIST.size(); i < n; i++) {
            FvParticle p = PARTICLES_LIST.get(i);
            float age = (now - p.spawnTime) / (float) life;
            float alpha = p.a * (1f - age);
            if (alpha <= 0.01f) continue;
            addBillboard(buf, p.x, p.y, p.z, p.size, p.r, p.g, p.b, alpha);
        }
        ts.draw();

        resetGlState();
    }

    // ------------------------------------------------------------------
    // JumpCircles
    // ------------------------------------------------------------------

    static class JumpCircle {
        double x, y, z;
        long spawnTime;
    }

    static final List<JumpCircle> CIRCLES = new ArrayList<JumpCircle>();
    static boolean prevOnGround = true;

    static void updateJumpCircles() {
        if (!JUMP_CIRCLES.enabled && CIRCLES.isEmpty()) {
            if (mc.player != null) prevOnGround = mc.player.onGround;
            return;
        }
        if (mc.player == null || mc.world == null) return;

        boolean onGround = mc.player.onGround;
        if (JUMP_CIRCLES.enabled && prevOnGround != onGround) {
            JumpCircle c = new JumpCircle();
            c.x = mc.player.posX;
            c.y = mc.player.posY + 0.02;
            c.z = mc.player.posZ;
            c.spawnTime = System.currentTimeMillis();
            CIRCLES.add(c);
        }
        prevOnGround = onGround;

        long now = System.currentTimeMillis();
        long life = Math.max(100L, (long) JUMP_CIRCLES.getNum("Life", 900f));

        Iterator<JumpCircle> it = CIRCLES.iterator();
        while (it.hasNext()) {
            JumpCircle c = it.next();
            if (now - c.spawnTime > life) it.remove();
        }
    }

    private void renderJumpCircles() {
        if (CIRCLES.isEmpty()) return;

        long now = System.currentTimeMillis();
        long life = Math.max(100L, (long) JUMP_CIRCLES.getNum("Life", 900f));
        int acc = accent();
        float accR = ((acc >> 16) & 255) / 255f;
        float accG = ((acc >> 8) & 255) / 255f;
        float accB = (acc & 255) / 255f;

        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
        GlStateManager.depthMask(false);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glDepthFunc(GL11.GL_LEQUAL);

        Tessellator ts = Tessellator.getInstance();
        BufferBuilder buf = ts.getBuffer();

        double rx = mc.getRenderManager().viewerPosX;
        double ry = mc.getRenderManager().viewerPosY;
        double rz = mc.getRenderManager().viewerPosZ;

        float maxSize = JUMP_CIRCLES.getNum("Size", 1.6f);

        for (int ci = 0, cn = CIRCLES.size(); ci < cn; ci++) {
            JumpCircle c = CIRCLES.get(ci);
            float progress = (now - c.spawnTime) / (float) life;
            if (progress < 0f || progress > 1f) continue;

            float radius = maxSize * (0.2f + progress * 0.8f);
            float alpha = (1f - progress) * 0.85f;
            float thickness = 0.12f * (1f - progress * 0.5f);

            double cx = c.x - rx;
            double cy = c.y - ry;
            double cz = c.z - rz;

            int segs = 32;
            buf.begin(GL11.GL_TRIANGLE_STRIP, DefaultVertexFormats.POSITION_COLOR);
            for (int i = 0; i <= segs; i++) {
                double ang = (i / (double) segs) * Math.PI * 2.0;
                double cos = Math.cos(ang);
                double sin = Math.sin(ang);

                double innerR = radius - thickness;
                double outerR = radius;

                buf.pos(cx + cos * innerR, cy, cz + sin * innerR)
                        .color(accR, accG, accB, 0f).endVertex();
                buf.pos(cx + cos * outerR, cy, cz + sin * outerR)
                        .color(accR, accG, accB, alpha).endVertex();
            }
            ts.draw();
        }

        resetGlState();
    }

    // ------------------------------------------------------------------
    // NameTags
    // ------------------------------------------------------------------

    static class VisCache {
        long lastCheck;
        boolean visible;
    }

    static final WeakHashMap<Entity, VisCache> VIS_CACHE = new WeakHashMap<Entity, VisCache>();

    private static boolean rayBlockedBySolidWall(Vec3d from, Vec3d to) {
        RayTraceResult hit = mc.world.rayTraceBlocks(from, to, false, true, false);
        if (hit == null || hit.typeOfHit != RayTraceResult.Type.BLOCK) return false;
        IBlockState state = mc.world.getBlockState(hit.getBlockPos());
        if (state == null) return false;
        Block block = state.getBlock();
        if (block == null) return false;
        return state.isOpaqueCube() && block.isFullBlock(state) && state.getMaterial().blocksMovement();
    }

    private static boolean isVisibleThrottled(EntityLivingBase living, Vec3d eyes, float pt) {
        long now = System.currentTimeMillis();
        VisCache c = VIS_CACHE.get(living);
        if (c == null) {
            c = new VisCache();
            VIS_CACHE.put(living, c);
        }
        if (now - c.lastCheck < VIS_CACHE_MS) return c.visible;

        double ix = living.lastTickPosX + (living.posX - living.lastTickPosX) * pt;
        double iy = living.lastTickPosY + (living.posY - living.lastTickPosY) * pt;
        double iz = living.lastTickPosZ + (living.posZ - living.lastTickPosZ) * pt;

        double eyeH = Math.max(0.1, living.getEyeHeight());
        double topH = Math.max(living.height * 0.85, eyeH + 0.1);

        Vec3d targetEyes = new Vec3d(ix, iy + eyeH, iz);
        Vec3d targetTop = new Vec3d(ix, iy + topH, iz);

        boolean blockedEyes = rayBlockedBySolidWall(eyes, targetEyes);
        boolean blockedTop = rayBlockedBySolidWall(eyes, targetTop);

        c.visible = !(blockedEyes && blockedTop);
        c.lastCheck = now;
        return c.visible;
    }

    private void renderNameTags(float pt) {
        Entity viewEntity = mc.getRenderViewEntity() != null ? mc.getRenderViewEntity() : mc.player;
        if (viewEntity == null) return;

        double camX = mc.getRenderManager().viewerPosX;
        double camY = mc.getRenderManager().viewerPosY;
        double camZ = mc.getRenderManager().viewerPosZ;

        float yaw = viewEntity.prevRotationYaw + (viewEntity.rotationYaw - viewEntity.prevRotationYaw) * pt;
        float pitch = viewEntity.prevRotationPitch + (viewEntity.rotationPitch - viewEntity.prevRotationPitch) * pt;

        double yawRad = Math.toRadians(yaw + 180.0f);
        double pitchRad = Math.toRadians(pitch);
        float cosY = (float) Math.cos(yawRad);
        float sinY = (float) Math.sin(yawRad);
        float cosP = (float) Math.cos(pitchRad);
        float sinP = (float) Math.sin(pitchRad);

        float fov = mc.gameSettings.fovSetting;
        float f = (float) (1.0 / Math.tan(Math.toRadians(fov / 2.0)));
        float aspect = (float) mc.displayWidth / Math.max(1, mc.displayHeight);

        Vec3d eyes = viewEntity.getPositionEyes(pt);

        List<EntityLivingBase> targets = new ArrayList<EntityLivingBase>();
        List<float[]> screenCoords = new ArrayList<float[]>();

        List<Entity> entities = mc.world.loadedEntityList;
        for (int i = 0, n = entities.size(); i < n; i++) {
            Entity e = entities.get(i);
            if (!(e instanceof EntityLivingBase)) continue;
            if (e == viewEntity) continue;
            if (e.isInvisible()) continue;

            EntityLivingBase living = (EntityLivingBase) e;
            if (living.isDead || living.getHealth() <= 0f) continue;

            double distSq = viewEntity.getDistanceSq(living);
            if (distSq > 64.0 * 64.0) continue;

            if (!isVisibleThrottled(living, eyes, pt)) continue;

            double ix = living.lastTickPosX + (living.posX - living.lastTickPosX) * pt;
            double iy = living.lastTickPosY + (living.posY - living.lastTickPosY) * pt;
            double iz = living.lastTickPosZ + (living.posZ - living.lastTickPosZ) * pt;

            double headY = iy + living.height + 0.02;

            double dx = ix - camX;
            double dy = headY - camY;
            double dz = iz - camZ;

            float x1 = (float) (dx * cosY + dz * sinY);
            float z1 = (float) (-dx * sinY + dz * cosY);
            float y1 = (float) dy;

            float y2 = y1 * cosP - z1 * sinP;
            float z2 = y1 * sinP + z1 * cosP;
            float x2 = x1;

            if (z2 >= -0.1f) continue;

            float ndcX = (x2 * f / aspect) / (-z2);
            float ndcY = (y2 * f) / (-z2);

            float sx = (ndcX * 0.5f + 0.5f) * mc.displayWidth;
            float sy = (0.5f - ndcY * 0.5f) * mc.displayHeight;

            if (sx < -100 || sx > mc.displayWidth + 100 || sy < -100 || sy > mc.displayHeight + 100) continue;

            targets.add(living);
            screenCoords.add(new float[]{sx, sy});
        }

        if (targets.isEmpty()) return;

        updateScale();
        int S = sf;
        int uiPx = Math.round(9.5f * S);
        Theme th = theme();
        int acc = th.accent;
        int bg = th.bg;
        int sep = th.sep;

        GlStateManager.pushMatrix();
        GlStateManager.matrixMode(5889);
        GlStateManager.pushMatrix();
        GlStateManager.loadIdentity();
        GlStateManager.ortho(0.0D, mc.displayWidth, mc.displayHeight, 0.0D, -1.0D, 1.0D);
        GlStateManager.matrixMode(5888);
        GlStateManager.loadIdentity();
        GlStateManager.scale(1f / S, 1f / S, 1f);
        GlStateManager.disableDepth();
        GlStateManager.enableBlend();

        for (int i = 0, n = targets.size(); i < n; i++) {
            EntityLivingBase living = targets.get(i);
            float[] sc = screenCoords.get(i);
            float sx = sc[0];
            float sy = sc[1];

            String name = living.getName();
            if (name == null || name.isEmpty()) name = living.getClass().getSimpleName();
            if (living instanceof EntityPlayer) {
                double dist = viewEntity.getDistance(living);
                name = name + " " + String.format(Locale.US, "%.0fm", dist);
            }

            int tw = rtextW(uiPx, 0, name);
            float w = tw + 12f * S;
            float h = 16f * S;
            float x1 = sx - w / 2f;
            float y1 = sy - h - 1f * S;

            rrect(x1, y1, x1 + w, y1 + h, 5f * S, withAlpha(bg, 0.88f));
            rrect(x1 + 2f * S, y1 + 3f * S, x1 + 3.5f * S, y1 + h - 3f * S, 0.75f * S, acc);
            rtext(uiPx, 0, name, Math.round(x1 + 6f * S), Math.round(y1 + h / 2f), 0xFFFFFFFF);

            float maxHp = Math.max(1f, living.getMaxHealth());
            float hp = Math.max(0f, Math.min(maxHp, living.getHealth()));
            float barW = w - 8f * S;
            float barY = y1 + h - 2f * S;
            rrect(x1 + 4f * S, barY, x1 + 4f * S + barW, barY + 1.5f * S, 0.75f * S, sep);
            rrect(x1 + 4f * S, barY, x1 + 4f * S + barW * (hp / maxHp), barY + 1.5f * S, 0.75f * S, acc);
        }

        GlStateManager.enableDepth();
        GlStateManager.matrixMode(5889);
        GlStateManager.popMatrix();
        GlStateManager.matrixMode(5888);
        GlStateManager.popMatrix();

        resetGlState();
    }

    // ==================================================================
    // НОВЫЙ HUD (стеклянные панели в стиле скриншотов)
    // ==================================================================

    static final int HUD_FILL = 0xC80E121B;
    static final int HUD_BORDER = 0x38FFFFFF;

    static final Map<String, float[]> HUD_POS = new LinkedHashMap<String, float[]>();
    static final Map<String, HudBounds> HUD_BOUNDS = new LinkedHashMap<String, HudBounds>();

    static {
        HUD_POS.put("watermark", new float[]{0.012f, 0.012f});
        HUD_POS.put("target", new float[]{0.40f, 0.80f});
        HUD_POS.put("armor", new float[]{0.82f, 0.30f});
        HUD_POS.put("inventory", new float[]{0.82f, 0.48f});
        HUD_POS.put("cooldowns", new float[]{0.82f, 0.72f});
        HUD_POS.put("potions", new float[]{0.012f, 0.30f});
        HUD_POS.put("modules", new float[]{0.012f, 0.55f});
    }

    static void resetHudPositions() {
        setHudPos("watermark", 0.012f, 0.012f);
        setHudPos("target", 0.40f, 0.80f);
        setHudPos("armor", 0.82f, 0.30f);
        setHudPos("inventory", 0.82f, 0.48f);
        setHudPos("cooldowns", 0.82f, 0.72f);
        setHudPos("potions", 0.012f, 0.30f);
        setHudPos("modules", 0.012f, 0.55f);
    }

    static void setHudPos(String id, float x, float y) {
        float[] p = HUD_POS.get(id);
        if (p != null) { p[0] = x; p[1] = y; }
    }

    static class HudBounds {
        float x1, y1, x2, y2;

        HudBounds(float x1, float y1, float x2, float y2) {
            this.x1 = x1; this.y1 = y1; this.x2 = x2; this.y2 = y2;
        }

        boolean contains(float x, float y) {
            return x >= x1 && x <= x2 && y >= y1 && y <= y2;
        }
    }

    static EntityLivingBase cachedHudTarget;
    static long lastHudTargetCheck;

    static EntityLivingBase getHudTarget() {
        long now = System.currentTimeMillis();
        if (cachedHudTarget != null && now - lastHudTargetCheck < TARGET_CACHE_MS
                && !cachedHudTarget.isDead && cachedHudTarget.getHealth() > 0f) {
            return cachedHudTarget;
        }
        if (mc.player == null || mc.world == null) return null;

        EntityLivingBase best = null;
        double bestSq = 40.0 * 40.0;
        List<Entity> entities = mc.world.loadedEntityList;
        for (int i = 0, n = entities.size(); i < n; i++) {
            Entity e = entities.get(i);
            if (!(e instanceof EntityLivingBase)) continue;
            if (e == mc.player) continue;
            EntityLivingBase l = (EntityLivingBase) e;
            if (l.isDead || l.getHealth() <= 0f) continue;
            double d2 = mc.player.getDistanceSq(l);
            if (d2 < bestSq) {
                bestSq = d2;
                best = l;
            }
        }
        cachedHudTarget = best;
        lastHudTargetCheck = now;
        return best;
    }

    static int getPingSafe() {
        try {
            if (mc.getConnection() != null && mc.player != null) {
                NetworkPlayerInfo info = mc.getConnection().getPlayerInfo(mc.player.getUniqueID());
                if (info != null) {
                    int p = info.getResponseTime();
                    if (p >= 0) return p;
                }
            }
        } catch (Throwable ignored) {}
        return 0;
    }

    static void hudPanel(float x, float y, float w, float h, int S) {
        rrect(x, y, x + w, y + h, 7f * S, HUD_BORDER);
        rrect(x + 1f * S, y + 1f * S, x + w - 1f * S, y + h - 1f * S, 6f * S, HUD_FILL);
    }

    static void hudBadge(float x, float y, float size, int S, int acc) {
        rrect(x, y, x + size, y + size, 3.5f * S, withAlpha(acc, 0.32f));
    }

    static void poly(int color, float... pts) {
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
        bb.begin(GL11.GL_TRIANGLE_FAN, DefaultVertexFormats.POSITION_COLOR);
        for (int i = 0; i + 1 < pts.length; i += 2) {
            bb.pos(pts[i], pts[i + 1], 0).color(r, g, b, a).endVertex();
        }
        ts.draw();
        GlStateManager.color(1f, 1f, 1f, 1f);
        GlStateManager.enableTexture2D();
    }

    static void iconShield(float x, float y, float s, int c) {
        poly(c, x + s * 0.5f, y, x + s, y + s * 0.18f, x + s, y + s * 0.62f,
                x + s * 0.5f, y + s, x, y + s * 0.62f, x, y + s * 0.18f);
    }

    static void iconBolt(float x, float y, float s, int c) {
        poly(c, x + s * 0.62f, y, x + s * 0.10f, y + s * 0.58f, x + s * 0.42f, y + s * 0.58f,
                x + s * 0.30f, y + s, x + s * 0.90f, y + s * 0.42f, x + s * 0.56f, y + s * 0.42f,
                x + s * 0.78f, y);
    }

    static void iconDots(float x, float y, float s, int c) {
        float d = s * 0.32f;
        solid(x, y, x + d, y + d, c);
        solid(x + s - d, y, x + s, y + d, c);
        solid(x, y + s - d, x + d, y + s, c);
        solid(x + s - d, y + s - d, x + s, y + s, c);
    }

    static void iconClock(float x, float y, float s, int c) {
        hudRing(x + s * 0.5f, y + s * 0.5f, s * 0.46f, s * 0.16f, c, HUD_FILL);
        solid(x + s * 0.47f, y + s * 0.22f, x + s * 0.53f, y + s * 0.55f, c);
        solid(x + s * 0.47f, y + s * 0.5f, x + s * 0.72f, y + s * 0.58f, c);
    }

    static void iconFlask(float x, float y, float s, int c) {
        solid(x + s * 0.42f, y + s * 0.05f, x + s * 0.58f, y + s * 0.42f, c);
        poly(c, x + s * 0.25f, y + s * 0.4f, x + s * 0.75f, y + s * 0.4f,
                x + s * 0.92f, y + s * 0.95f, x + s * 0.08f, y + s * 0.95f);
    }

    static void iconEye(float x, float y, float s, int c) {
        hudRing(x + s * 0.5f, y + s * 0.5f, s * 0.46f, s * 0.18f, c, HUD_FILL);
        rrect(x + s * 0.36f, y + s * 0.36f, x + s * 0.64f, y + s * 0.64f, s * 0.14f, c);
    }

    static void hudRing(float cx, float cy, float r, float th, int color, int innerFill) {
        rrect(cx - r, cy - r, cx + r, cy + r, r, color);
        rrect(cx - r + th, cy - r + th, cx + r - th, cy + r - th, Math.max(0.5f, r - th), innerFill);
    }

    static void drawPlayerFace(float x, float y, float size, EntityPlayer p) {
        try {
            if (p instanceof AbstractClientPlayer) {
                AbstractClientPlayer acp = (AbstractClientPlayer) p;
                GlStateManager.enableTexture2D();
                GlStateManager.enableBlend();
                GlStateManager.color(1f, 1f, 1f, 1f);
                mc.getTextureManager().bindTexture(acp.getLocationSkin());
                Gui.drawScaledCustomSizeModalRect((int) x, (int) y, 8, 8, 8, 8,
                        (int) size, (int) size, 64, 64);
                return;
            }
        } catch (Throwable ignored) {}
        rrect(x, y, x + size, y + size, 2f * sf, withAlpha(accent(), 0.8f));
    }

    static void renderItemSmall(ItemStack st, float sx, float sy, float cell, int S) {
        try {
            float k = (cell * 0.8f) / 16f;
            GlStateManager.pushMatrix();
            GlStateManager.translate(sx + cell * 0.1f, sy + cell * 0.1f, 0);
            GlStateManager.scale(k, k, 1f);
            mc.getRenderItem().renderItemAndEffectIntoGUI(st, 0, 0);
            GlStateManager.popMatrix();
        } catch (Throwable ignored) {}
        resetGlState();
    }

    static void hudRowRing(float x, float w, float cy, float rowH, int S,
                           String name, String value, int iconType, int iconColor) {
        int px = Math.round(8.5f * S);
        float mid = cy + rowH / 2f;
        float isz = 7f * S;
        float ix = x + 9f * S, iy = mid - isz / 2f;
        if (iconType == 1) hudRing(ix + isz / 2f, mid, 2.6f * S, 1.2f * S, iconColor, HUD_FILL);
        else iconShield(ix, iy, isz, iconColor);

        rtext(px, 0, name, Math.round(x + 20f * S), Math.round(mid), 0xFFE8EEFF);

        float ringR = 3.2f * S;
        float ringCx = x + w - 9f * S - ringR;
        int vw = rtextW(px, 0, value);
        rtext(px, 0, value, Math.round(ringCx - ringR - 4f * S - vw), Math.round(mid), 0xFFC7D0E0);
        hudRing(ringCx, mid, ringR, 1.4f * S, 0xFFE3E9F5, HUD_FILL);
    }

    static void hudRowPlain(float x, float w, float cy, float rowH, int S,
                            String name, String value, int iconType, int iconColor) {
        int px = Math.round(8.5f * S);
        float mid = cy + rowH / 2f;
        float isz = 7f * S;
        float ix = x + 9f * S, iy = mid - isz / 2f;
        if (iconType == 0) iconFlask(ix, iy, isz, iconColor);
        else if (iconType == 3) iconClock(ix, iy, isz, iconColor);
        else iconEye(ix, iy, isz, iconColor);

        rtext(px, 0, name, Math.round(x + 20f * S), Math.round(mid), 0xFFE8EEFF);

        int vw = rtextW(px, 0, value);
        rtext(px, 0, value, Math.round(x + w - 10f * S - vw), Math.round(mid), 0xFFC7D0E0);
    }

    // --- Виджеты ---

    static void drawWatermarkWidget(int W, int H, int S) {
        float[] p = HUD_POS.get("watermark");
        float x = p[0] * W, y = p[1] * H;
        int acc = accent();
        int px = Math.round(9.5f * S);

        String name = mc.player != null ? mc.player.getName() : "Player";
        if (name.length() > 13) name = name.substring(0, 12) + "...";
        int fps = Minecraft.getDebugFPS();
        int ping = getPingSafe();

        String fpsStr = fps + " fps";
        String pingStr = ping + " ms";

        float h = 22f * S;
        float pad = 4f * S;
        float sq = 14f * S;
        float face = 12f * S;

        float nameW = rtextW(px, 0, name);
        float fpsW = rtextW(px, 0, fpsStr) + 11f * S;
        float pingW = rtextW(px, 0, pingStr) + 12f * S;

        float w = pad + sq + 4f * S + face + 5f * S + nameW + 7f * S + fpsW + 6f * S + pingW + pad;

        hudPanel(x, y, w, h, S);

        float sx = x + pad, sy = y + (h - sq) / 2f;
        rrect(sx, sy, sx + sq, sy + sq, 3.5f * S, withAlpha(acc, 0.85f));
        rtextC(Math.round(7.5f * S), 1, "FV", Math.round(sx + sq / 2f), Math.round(sy + sq / 2f), 0xFFFFFFFF);

        float fx = sx + sq + 4f * S, fy = y + (h - face) / 2f;
        rrect(fx, fy, fx + face, fy + face, 2.5f * S, 0xFF1B2030);
        drawPlayerFace(fx + 1f * S, fy + 1f * S, face - 2f * S, mc.player);

        float tx = fx + face + 5f * S;
        rtext(px, 0, name, Math.round(tx), Math.round(y + h / 2f), 0xFFFFFFFF);

        float bxp = tx + nameW + 7f * S;
        float bs = 8f * S;
        iconBolt(bxp, y + h / 2f - bs / 2f, bs, acc);
        rtext(px, 0, fpsStr, Math.round(bxp + bs + 3f * S), Math.round(y + h / 2f), 0xFFDDE3F5);

        float pxp = bxp + bs + 3f * S + rtextW(px, 0, fpsStr) + 7f * S;
        float py2 = y + h / 2f;
        float bw = 2f * S, bgap = 1.6f * S;
        for (int i = 0; i < 3; i++) {
            float bh = (3f + i * 2.5f) * S;
            rrect(pxp + i * (bw + bgap), py2 - bh / 2f,
                    pxp + i * (bw + bgap) + bw, py2 + bh / 2f,
                    0.8f * S, withAlpha(acc, 0.9f));
        }
        rtext(px, 0, pingStr, Math.round(pxp + 3 * (bw + bgap) + 2f * S), Math.round(py2), 0xFFDDE3F5);

        HUD_BOUNDS.put("watermark", new HudBounds(x, y, x + w, y + h));
    }

    static void drawTargetWidget(int W, int H, int S, boolean editor) {
        float[] p = HUD_POS.get("target");
        EntityLivingBase t = getHudTarget();
        if (t == null && editor) t = mc.player;
        if (t == null) return;

        float w = 132f * S, h = 40f * S;
        float x = p[0] * W, y = p[1] * H;

        hudPanel(x, y, w, h, S);

        float av = 28f * S;
        float ax = x + 6f * S, ay = y + (h - av) / 2f;
        rrect(ax - 2f * S, ay - 2f * S, ax + av + 2f * S, ay + av + 2f * S, 5f * S, withAlpha(accent(), 0.35f));
        rrect(ax, ay, ax + av, ay + av, 4f * S, 0xFF1B2030);

        if (t instanceof EntityPlayer) {
            drawPlayerFace(ax + 1f * S, ay + 1f * S, av - 2f * S, (EntityPlayer) t);
        } else {
            String init = t.getName().isEmpty() ? "?" : t.getName().substring(0, 1).toUpperCase();
            rtextC(Math.round(13f * S), 1, init, Math.round(ax + av / 2f), Math.round(ay + av / 2f), accent());
        }

        float ringR = 11f * S;
        float ringCx = x + w - 6f * S - ringR;
        float ringCy = y + h / 2f;

        float tx = ax + av + 8f * S;
        float maxNameW = (ringCx - ringR - 4f * S) - tx;
        String nm = t.getName();
        if (nm == null || nm.isEmpty()) nm = "Target";
        while (rtextW(Math.round(10f * S), 1, nm) > maxNameW && nm.length() > 3) {
            nm = nm.substring(0, nm.length() - 2) + ".";
        }

        rtext(Math.round(10f * S), 1, nm, Math.round(tx), Math.round(y + 13f * S), 0xFFFFFFFF);

        float hp = Math.max(0f, t.getHealth());
        float maxHp = Math.max(1f, t.getMaxHealth());
        float barW = (ringCx - ringR - 4f * S) - tx;
        float barY = y + 24f * S;
        float barH = 3.5f * S;
        rrect(tx, barY, tx + barW, barY + barH, barH / 2f, 0xFF20242E);
        float fill = barW * Math.max(0f, Math.min(1f, hp / maxHp));
        if (fill > 1f) rrect(tx, barY, tx + fill, barY + barH, barH / 2f, accent());

        hudRing(ringCx, ringCy, ringR, 2f * S, 0xFFFFFFFF, HUD_FILL);
        String hpStr = String.valueOf((int) Math.ceil(hp));
        rtextC(Math.round(9.5f * S), 1, hpStr, Math.round(ringCx), Math.round(ringCy), 0xFFFFFFFF);

        HUD_BOUNDS.put("target", new HudBounds(x, y, x + w, y + h));
    }

    static void drawArmorWidget(int W, int H, int S, boolean editor) {
        float[] p = HUD_POS.get("armor");
        float x = p[0] * W, y = p[1] * H;

        List<ItemStack> armors = new ArrayList<ItemStack>();
        if (mc.player != null) {
            for (int i = 3; i >= 0; i--) {
                ItemStack st = mc.player.inventory.armorInventory.get(i);
                if (st != null && !st.isEmpty()) armors.add(st);
            }
        }
        if (armors.isEmpty() && !editor) return;

        int rows = armors.isEmpty() ? 4 : armors.size();
        float w = 148f * S;
        float rowH = 15f * S;
        float h = 24f * S + rows * rowH + 6f * S;

        hudPanel(x, y, w, h, S);

        rtext(Math.round(10f * S), 1, "Armor", Math.round(x + 8f * S), Math.round(y + 10f * S), 0xFFFFFFFF);
        float bx = x + w - 8f * S - 13f * S, by = y + 4f * S;
        hudBadge(bx, by, 13f * S, S, accent());
        iconShield(bx + 2.7f * S, by + 2.7f * S, 7.6f * S, 0xFFE8EEFF);

        float cy = y + 22f * S;
        if (armors.isEmpty()) {
            String[] sample = {"Helmet", "Chest", "Legs", "Boots"};
            for (int i = 0; i < 4; i++) {
                hudRowRing(x, w, cy, rowH, S, sample[i], "90%", 0, accent());
                cy += rowH;
            }
        } else {
            for (int i = 0; i < armors.size(); i++) {
                ItemStack st = armors.get(i);
                String nm = armorName(st);
                int pct = 100;
                int maxD = st.getMaxDamage();
                if (maxD > 0) pct = (int) Math.round(100.0 * (maxD - st.getItemDamage()) / maxD);
                hudRowRing(x, w, cy, rowH, S, nm, pct + "%", 0, accent());
                cy += rowH;
            }
        }

        HUD_BOUNDS.put("armor", new HudBounds(x, y, x + w, y + h));
    }

    static void drawInventoryWidget(int W, int H, int S, boolean editor) {
        float[] p = HUD_POS.get("inventory");
        float x = p[0] * W, y = p[1] * H;

        float cell = 13f * S, gap = 1.6f * S;
        float gridW = 9 * cell + 8 * gap;
        float w = gridW + 16f * S;
        float gridH = 3 * cell + 2 * gap;
        float h = 24f * S + gridH + 8f * S;

        hudPanel(x, y, w, h, S);
        rtext(Math.round(10f * S), 1, "Inventory", Math.round(x + 8f * S), Math.round(y + 10f * S), 0xFFFFFFFF);
        float bx = x + w - 8f * S - 13f * S, by = y + 4f * S;
        hudBadge(bx, by, 13f * S, S, accent());
        iconDots(bx + 3.2f * S, by + 3.2f * S, 6.6f * S, 0xFFE8EEFF);

        float gx0 = x + 8f * S;
        float gy0 = y + 22f * S;

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                int idx = 9 + row * 9 + col;
                ItemStack st = ItemStack.EMPTY;
                if (mc.player != null && idx < mc.player.inventory.mainInventory.size()) {
                    st = mc.player.inventory.mainInventory.get(idx);
                }
                float sx = gx0 + col * (cell + gap);
                float sy = gy0 + row * (cell + gap);
                rrect(sx, sy, sx + cell, sy + cell, 3f * S, 0x80161A22);
                if (st != null && !st.isEmpty()) {
                    renderItemSmall(st, sx, sy, cell, S);
                    if (st.getCount() > 1) {
                        rtextC(Math.round(7f * S), 0, String.valueOf(st.getCount()),
                                Math.round(sx + cell - 4f * S), Math.round(sy + cell - 4f * S), 0xFFFFFFFF);
                    }
                } else {
                    rtextC(Math.round(7f * S), 0, "x",
                            Math.round(sx + cell / 2f), Math.round(sy + cell / 2f), 0xFF3A4152);
                }
            }
        }

        HUD_BOUNDS.put("inventory", new HudBounds(x, y, x + w, y + h));
    }

    static final Item[] COOLDOWN_ITEMS = { Items.GOLDEN_APPLE, Items.ENDER_PEARL, Items.CHORUS_FRUIT };
    static final String[] COOLDOWN_NAMES = { "Golden Apple", "Ender Pearl", "Chorus Fruit" };
    static final int[] COOLDOWN_MAX_TICKS = { 30, 20, 20 };

    static void drawCooldownsWidget(int W, int H, int S, boolean editor) {
        float[] p = HUD_POS.get("cooldowns");
        float x = p[0] * W, y = p[1] * H;

        List<String> names = new ArrayList<String>();
        List<String> times = new ArrayList<String>();

        ItemCooldownTracker tracker = mc.player != null ? mc.player.getCooldownTracker() : null;
        if (tracker != null) {
            for (int i = 0; i < COOLDOWN_ITEMS.length; i++) {
                Item it = COOLDOWN_ITEMS[i];
                if (it != null && tracker.hasCooldown(it)) {
                    float f = tracker.getCooldown(it, 1f);
                    int remTicks = Math.max(1, Math.round(f * COOLDOWN_MAX_TICKS[i]));
                    names.add(COOLDOWN_NAMES[i]);
                    times.add(fmtTime(remTicks));
                }
            }
        }
        if (names.isEmpty() && !editor) return;

        int rows = Math.max(1, names.size());
        float w = 148f * S;
        float rowH = 15f * S;
        float h = 24f * S + rows * rowH + 6f * S;

        hudPanel(x, y, w, h, S);
        rtext(Math.round(10f * S), 1, "Cooldowns", Math.round(x + 8f * S), Math.round(y + 10f * S), 0xFFFFFFFF);
        float bx = x + w - 8f * S - 13f * S, by = y + 4f * S;
        hudBadge(bx, by, 13f * S, S, accent());
        iconClock(bx + 2.4f * S, by + 2.4f * S, 8f * S, 0xFFE8EEFF);

        float cy = y + 22f * S;
        if (names.isEmpty()) {
            hudRowRing(x, w, cy, rowH, S, "Golden Apple", "0:01", 1, accent());
        } else {
            for (int i = 0; i < names.size(); i++) {
                hudRowRing(x, w, cy, rowH, S, names.get(i), times.get(i), 1, accent());
                cy += rowH;
            }
        }

        HUD_BOUNDS.put("cooldowns", new HudBounds(x, y, x + w, y + h));
    }

    static void drawPotionsWidget(int W, int H, int S, boolean editor) {
        float[] p = HUD_POS.get("potions");
        float x = p[0] * W, y = p[1] * H;

        List<String> names = new ArrayList<String>();
        List<String> times = new ArrayList<String>();

        if (mc.player != null) {
            for (PotionEffect pe : mc.player.getActivePotionEffects()) {
                names.add(potionName(pe));
                times.add(fmtTime(pe.getDuration()));
            }
        }
        if (names.isEmpty() && !editor) return;

        int rows = Math.max(1, names.size());
        float w = 148f * S;
        float rowH = 15f * S;
        float h = 24f * S + rows * rowH + 6f * S;

        hudPanel(x, y, w, h, S);
        rtext(Math.round(10f * S), 1, "Potions", Math.round(x + 8f * S), Math.round(y + 10f * S), 0xFFFFFFFF);
        float bx = x + w - 8f * S - 13f * S, by = y + 4f * S;
        hudBadge(bx, by, 13f * S, S, accent());
        iconFlask(bx + 2.7f * S, by + 2.4f * S, 7.6f * S, 0xFFE8EEFF);

        float cy = y + 22f * S;
        if (names.isEmpty()) {
            hudRowPlain(x, w, cy, rowH, S, "Fire Resistance", "0:33", 0, accent());
        } else {
            for (int i = 0; i < names.size(); i++) {
                hudRowPlain(x, w, cy, rowH, S, names.get(i), times.get(i), 0, accent());
                cy += rowH;
            }
        }

        HUD_BOUNDS.put("potions", new HudBounds(x, y, x + w, y + h));
    }

    static void drawModulesWidget(int W, int H, int S, boolean editor) {
        float[] p = HUD_POS.get("modules");
        float x = p[0] * W, y = p[1] * H;

        List<String> names = new ArrayList<String>();
        for (int i = 0, n = MODULES.size(); i < n; i++) {
            Module m = MODULES.get(i);
            if (m.enabled && m != HUD) names.add(m.name);
        }
        if (names.isEmpty() && !editor) return;

        int rows = Math.max(1, names.size());
        float w = 148f * S;
        float rowH = 15f * S;
        float h = 24f * S + rows * rowH + 6f * S;

        hudPanel(x, y, w, h, S);
        rtext(Math.round(10f * S), 1, "Active modules", Math.round(x + 8f * S), Math.round(y + 10f * S), 0xFFFFFFFF);
        float bx = x + w - 8f * S - 13f * S, by = y + 4f * S;
        hudBadge(bx, by, 13f * S, S, accent());
        iconBolt(bx + 2.6f * S, by + 2.2f * S, 8f * S, 0xFFE8EEFF);

        float cy = y + 22f * S;
        if (names.isEmpty()) {
            hudRowPlain(x, w, cy, rowH, S, "SwingAnimations", "On", 4, accent());
        } else {
            for (int i = 0; i < names.size(); i++) {
                hudRowPlain(x, w, cy, rowH, S, names.get(i), "On", 4, accent());
                cy += rowH;
            }
        }

        HUD_BOUNDS.put("modules", new HudBounds(x, y, x + w, y + h));
    }

    static String potionName(PotionEffect pe) {
        String nm;
        try {
            ResourceLocation rl = pe.getPotion().getRegistryName();
            nm = rl != null ? rl.getPath() : pe.getEffectName();
        } catch (Throwable t) {
            nm = "effect";
        }
        nm = nm.replace('_', ' ');
        if (!nm.isEmpty()) {
            StringBuilder sb = new StringBuilder();
            boolean cap = true;
            for (int i = 0; i < nm.length(); i++) {
                char ch = nm.charAt(i);
                if (cap && Character.isLetter(ch)) { ch = Character.toUpperCase(ch); cap = false; }
                else if (ch == ' ') cap = true;
                sb.append(ch);
            }
            nm = sb.toString();
        }
        int amp = pe.getAmplifier();
        if (amp > 0) nm = nm + " " + (amp + 1);
        return nm;
    }

    static String fmtTime(int ticks) {
        if (ticks <= 0) return "0:00";
        int sec = ticks / 20;
        if (sec >= 3600) {
            return String.format(Locale.US, "%d:%02d:%02d",
                    sec / 3600, (sec % 3600) / 60, sec % 60);
        }
        return String.format(Locale.US, "%d:%02d", sec / 60, sec % 60);
    }

    static void drawWidgets(boolean editor, int mx, int my) {
        if (mc.player == null || mc.world == null) return;
        updateScale();
        int S = sf;
        int W = mc.displayWidth, H = mc.displayHeight;

        rawBegin();
        HUD_BOUNDS.clear();

        drawWatermarkWidget(W, H, S);
        drawTargetWidget(W, H, S, editor);
        drawArmorWidget(W, H, S, editor);
        drawInventoryWidget(W, H, S, editor);
        drawCooldownsWidget(W, H, S, editor);
        drawPotionsWidget(W, H, S, editor);
        drawModulesWidget(W, H, S, editor);

        if (editor) {
            int acc = accent();
            for (Map.Entry<String, HudBounds> en : HUD_BOUNDS.entrySet()) {
                HudBounds b = en.getValue();
                int c = withAlpha(acc, 0.9f);
                int x1 = Math.round(b.x1) - 2, y1 = Math.round(b.y1) - 2;
                int x2 = Math.round(b.x2) + 2, y2 = Math.round(b.y2) + 2;
                solid(x1, y1, x2, y1 + 1, c);
                solid(x1, y2, x2, y2 + 1, c);
                solid(x1, y1, x1 + 1, y2 + 1, c);
                solid(x2 - 1, y1, x2, y2 + 1, c);
            }
        }

        rawEnd();
        resetGlState();
    }

    static String armorName(ItemStack st) {
        String s = null;
        try { s = st.getDisplayName(); } catch (Throwable ignored) {}
        if (s == null) s = "";
        s = s.toLowerCase(Locale.ROOT);
        if (s.contains("helmet")) return "Helmet";
        if (s.contains("chestplate")) return "Chest";
        if (s.contains("leggings")) return "Legs";
        if (s.contains("boots")) return "Boots";
        if (s.contains("chest")) return "Chest";
        if (s.contains("leg")) return "Legs";
        if (s.contains("boot")) return "Boots";
        if (s.contains("helm")) return "Helmet";
        if (s.contains("cap")) return "Chest";
        return "Armor";
    }

    @SubscribeEvent
    public void onRenderOverlay(RenderGameOverlayEvent.Post e) {
        if (e.getType() != RenderGameOverlayEvent.ElementType.TEXT) return;
        if (mc.player == null || mc.world == null) return;
        if (mc.currentScreen != null) return;
        if (mc.gameSettings.showDebugInfo) return;
        if (!HUD.enabled) return;
        if (!Display.isVisible()) return;

        drawWidgets(false, 0, 0);
    }

    public static class HudEditor extends GuiScreen {

        static String dragId = null;
        static float offX, offY;

        @Override
        public void drawScreen(int mx, int my, float pt) {
            updateScale();
            int S = sf;
            int mxR = mx * S, myR = my * S;

            rawBegin();
            Gui.drawRect(0, 0, mc.displayWidth, mc.displayHeight, 0x99000000);
            rawEnd();

            drawWidgets(true, mxR, myR);

            rawBegin();
            rtextC(Math.round(11f * S), 0,
                    "HUD Editor: тяни элементы мышью, ESC — сохранить",
                    mc.displayWidth / 2, Math.round(18 * S), 0xFFFFFFFF);
            rawEnd();
            resetGlState();
        }

        @Override
        protected void mouseClicked(int mx, int my, int btn) throws IOException {
            if (btn != 0) return;
            updateScale();
            int S = sf;
            int mxR = mx * S, myR = my * S;

            String hit = null;
            for (Map.Entry<String, HudBounds> en : HUD_BOUNDS.entrySet()) {
                if (en.getValue().contains(mxR, myR)) hit = en.getKey();
            }
            if (hit != null) {
                HudBounds b = HUD_BOUNDS.get(hit);
                dragId = hit;
                offX = mxR - b.x1;
                offY = myR - b.y1;
            }
        }

        @Override
        protected void mouseClickMove(int mx, int my, int btn, long time) {
            if (dragId == null) return;
            updateScale();
            int S = sf;
            int W = mc.displayWidth, H = mc.displayHeight;
            int mxR = mx * S, myR = my * S;
            float[] p = HUD_POS.get(dragId);
            if (p != null) {
                p[0] = Math.max(0f, Math.min(1f, (mxR - offX) / (float) W));
                p[1] = Math.max(0f, Math.min(1f, (myR - offY) / (float) H));
            }
        }

        @Override
        protected void mouseReleased(int mx, int my, int state) {
            if (dragId != null) {
                dragId = null;
                saveConfig();
            }
        }

        @Override
        protected void keyTyped(char c, int key) throws IOException {
            if (key == Keyboard.KEY_ESCAPE) {
                saveConfig();
                mc.displayGuiScreen(null);
            }
        }

        @Override
        public boolean doesGuiPauseGame() { return false; }
    }

    // ------------------------------------------------------------------
    // Конфиг
    // ------------------------------------------------------------------

    static File cfgFile;
    static boolean cfgLoaded;

    static void ensureCfgFile() {
        if (cfgFile == null) {
            File dir = Loader.instance().getConfigDir();
            if (dir == null) dir = new File("config");
            cfgFile = new File(dir, "funcorvisuals.properties");
        }
    }

    static void loadConfig() {
        if (cfgLoaded) return;
        cfgLoaded = true;
        ensureCfgFile();
        loadFromFile(cfgFile, false);
    }

    static void saveConfig() {
        ensureCfgFile();
        saveToFile(cfgFile);
    }

    static void saveToFile(File file) {
        Properties p = new Properties();
        p.setProperty("themeIndex", Integer.toString(themeIndex));
        p.setProperty("theme", theme().name);

        for (Map.Entry<String, float[]> en : HUD_POS.entrySet()) {
            p.setProperty("hud." + en.getKey() + ".x", Float.toString(en.getValue()[0]));
            p.setProperty("hud." + en.getKey() + ".y", Float.toString(en.getValue()[1]));
        }

        for (int i = 0, n = MODULES.size(); i < n; i++) {
            Module m = MODULES.get(i);
            p.setProperty("mod." + m.name + ".enabled", Boolean.toString(m.enabled));
            p.setProperty("mod." + m.name + ".bind", Integer.toString(m.bindKey));
            for (int j = 0, sn = m.settings.size(); j < sn; j++) {
                Setting s = m.settings.get(j);
                String key = "set." + m.name + "." + s.name;
                if (s.type == Setting.Type.BOOL) p.setProperty(key, Boolean.toString(s.boolValue));
                else if (s.type == Setting.Type.NUMBER) p.setProperty(key, Float.toString(s.numValue));
                else if (s.type == Setting.Type.CYCLE) p.setProperty(key, s.cycleValue());
            }
        }
        try {
            File dir = file.getParentFile();
            if (dir != null && !dir.exists()) dir.mkdirs();
            try (FileOutputStream out = new FileOutputStream(file)) {
                p.store(out, "FuncorVisuals config");
            }
        } catch (Throwable ignored) {}
    }

    static void loadFromFile(File file, boolean apply) {
        Properties p = new Properties();
        try {
            if (file.exists()) {
                try (FileInputStream in = new FileInputStream(file)) { p.load(in); }
            }
        } catch (Throwable ignored) {}

        String th = p.getProperty("theme");
        if (th != null) {
            for (int i = 0; i < THEMES.length; i++) {
                if (THEMES[i].name.equalsIgnoreCase(th)) { themeIndex = i; break; }
            }
        }
        String thi = p.getProperty("themeIndex");
        if (thi != null) {
            try {
                int idx = Integer.parseInt(thi);
                themeIndex = ((idx % THEMES.length) + THEMES.length) % THEMES.length;
            } catch (Throwable ignored) {}
        }

        for (Map.Entry<String, float[]> en : HUD_POS.entrySet()) {
            String id = en.getKey();
            String vx = p.getProperty("hud." + id + ".x");
            String vy = p.getProperty("hud." + id + ".y");
            if (vx != null) {
                try { en.getValue()[0] = Float.parseFloat(vx); } catch (Throwable ignored) {}
            }
            if (vy != null) {
                try { en.getValue()[1] = Float.parseFloat(vy); } catch (Throwable ignored) {}
            }
        }

        for (int i = 0, n = MODULES.size(); i < n; i++) {
            Module m = MODULES.get(i);
            String en = p.getProperty("mod." + m.name + ".enabled");
            if (en != null) m.enabled = Boolean.parseBoolean(en);
            String bnd = p.getProperty("mod." + m.name + ".bind");
            if (bnd != null) { try { m.bindKey = Integer.parseInt(bnd); } catch (Throwable ignored) {} }
            for (int j = 0, sn = m.settings.size(); j < sn; j++) {
                Setting s = m.settings.get(j);
                String key = "set." + m.name + "." + s.name;
                if (s.type == Setting.Type.BOOL) {
                    String v = p.getProperty(key);
                    if (v != null) s.boolValue = Boolean.parseBoolean(v);
                } else if (s.type == Setting.Type.NUMBER) {
                    String v = p.getProperty(key);
                    if (v != null) {
                        try {
                            s.numValue = Float.parseFloat(v);
                            if (s.numValue < s.min) s.numValue = s.min;
                            if (s.numValue > s.max) s.numValue = s.max;
                        } catch (Throwable ignored) {}
                    }
                } else if (s.type == Setting.Type.CYCLE) {
                    String v = p.getProperty(key);
                    if (v != null && s.options != null) {
                        for (int k = 0; k < s.options.length; k++) {
                            if (s.options[k].equalsIgnoreCase(v)) { s.cycleIndex = k; break; }
                        }
                    }
                }
            }
        }

        Setting thSet = THEMES_MOD.findSetting("Theme");
        if (thSet != null) thSet.cycleIndex = themeIndex;
        if (CUSTOM_SKY.enabled) CUSTOM_SKY.onEnable();
    }

    static float parseFloat(String s, float def) {
        if (s == null) return def;
        try { return Float.parseFloat(s); } catch (Throwable t) { return def; }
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
            for (int i = list.countServers() - 1; i > 0; i--) list.swapServers(i, i - 1);
            list.saveServerList();
        } catch (Throwable t) {}
    }

    // ------------------------------------------------------------------
    // Рисование
    // ------------------------------------------------------------------

    static int sf = 1;
    static int lastGuiScale = -1;
    static int lastDispW = -1;
    static int lastDispH = -1;

    static void updateScale() {
        int gs = mc.gameSettings.guiScale;
        int dw = mc.displayWidth;
        int dh = mc.displayHeight;
        if (gs == lastGuiScale && dw == lastDispW && dh == lastDispH) return;
        lastGuiScale = gs;
        lastDispW = dw;
        lastDispH = dh;
        int s = new ScaledResolution(mc).getScaleFactor();
        if (s < 1) s = 1;
        sf = s;
    }

    static void rawBegin() {
        GlStateManager.pushMatrix();
        GlStateManager.scale(1f / sf, 1f / sf, 1f);
    }

    static void rawEnd() { GlStateManager.popMatrix(); }

    static void rrect(float x1, float y1, float x2, float y2, float r, int color) {
        float minSide = Math.min(x2 - x1, y2 - y1);
        r = Math.min(r, minSide / 2f);
        if (r < 0.1f) { solid(x1, y1, x2, y2, color); return; }
        fan(x1, y1, x2, y2, r, color);
        int fa = ((color >>> 24) & 255) * 2 / 5;
        if (fa > 0) fan(x1 - 0.6f, y1 - 0.6f, x2 + 0.6f, y2 + 0.6f, r + 0.6f, (fa << 24) | (color & 0xFFFFFF));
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

        final int seg = 10;
        float segStep = 90f / seg;

        float cx1 = x2 - r, cy1 = y1 + r;
        for (int i = 0; i <= seg; i++) {
            double ang = Math.toRadians(-90.0 + segStep * i);
            b.pos(cx1 + r * (float) Math.cos(ang), cy1 + r * (float) Math.sin(ang), 0).endVertex();
        }
        float cx2 = x2 - r, cy2 = y2 - r;
        for (int i = 0; i <= seg; i++) {
            double ang = Math.toRadians(0.0 + segStep * i);
            b.pos(cx2 + r * (float) Math.cos(ang), cy2 + r * (float) Math.sin(ang), 0).endVertex();
        }
        float cx3 = x1 + r, cy3 = y2 - r;
        for (int i = 0; i <= seg; i++) {
            double ang = Math.toRadians(90.0 + segStep * i);
            b.pos(cx3 + r * (float) Math.cos(ang), cy3 + r * (float) Math.sin(ang), 0).endVertex();
        }
        float cx4 = x1 + r, cy4 = y1 + r;
        for (int i = 0; i <= seg; i++) {
            double ang = Math.toRadians(180.0 + segStep * i);
            b.pos(cx4 + r * (float) Math.cos(ang), cy4 + r * (float) Math.sin(ang), 0).endVertex();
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

        final Map<String, Tex> cache = new LinkedHashMap<String, Tex>(64, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<String, Tex> eldest) {
                return size() > FONT_CACHE_MAX;
            }
        };

        static class Tex {
            final ResourceLocation loc;
            final int w, h, asc, adv;
            Tex(ResourceLocation loc, int w, int h, int asc, int adv) {
                this.loc = loc; this.w = w; this.h = h; this.asc = asc; this.adv = adv;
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

        int width(String s) { Tex t = get(s); return t == null ? -1 : t.adv; }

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

    // ==================================================================
    // ClickGUI — Pulse Visuals стиль + вкладка Configs
    // ==================================================================

    public static class ClickGui extends GuiScreen {

        static final int C_TXT       = 0xFFFFFFFF;
        static final int C_TXT_DIM   = 0xFF9096AD;
        static final int C_KNOB_OFF  = 0xFF6E7488;
        static final int C_KNOB_ON   = 0xFFFFFFFF;

        static final float SIDE_W = 104, PAD = 10;
        static final float ROW = 24, SET_ROW = 22;

        static final Map<String, Float> ANIM = new HashMap<String, Float>();
        static long lastFrame;

        String query = "";
        Category active = Category.MOVEMENT;
        float scroll, maxScroll;

        final Map<String, Boolean> expanded = new HashMap<String, Boolean>();
        final Map<Setting, float[]> sliderBounds = new HashMap<Setting, float[]>();
        Setting draggingSlider;

        float s, px, py, pw, ph, sideW;
        int uiPx, tabPx;

        void layout() {
            float W = mc.displayWidth, H = mc.displayHeight;
            s = Math.min(W / 720f, H / 480f);
            if (s < 0.6f) s = 0.6f;
            pw = 460 * s;
            ph = 300 * s;
            px = (W - pw) / 2f;
            py = (H - ph) / 2f;
            sideW = SIDE_W * s;
            uiPx = Math.round(9.5f * s);
            tabPx = Math.round(9f * s);
        }

        float contentX() { return px + sideW + PAD * s; }
        float contentW() { return pw - sideW - PAD * 2 * s; }
        float searchY() { return py + PAD * s; }
        float searchH() { return 24 * s; }
        float listTop() { return searchY() + searchH() + 6 * s; }
        float listH() { return ph - (listTop() - py) - PAD * s; }

        boolean isCfgTab() { return active == Category.CFG; }

        List<Module> visible() {
            List<Module> list = new ArrayList<Module>();
            String q = query.trim().toLowerCase(Locale.ROOT);
            for (int i = 0, n = MODULES.size(); i < n; i++) {
                Module m = MODULES.get(i);
                if (!q.isEmpty()) {
                    if (m.name.toLowerCase(Locale.ROOT).contains(q)) list.add(m);
                } else if (m.category == active) {
                    list.add(m);
                }
            }
            return list;
        }

        List<File> filteredConfigs() {
            List<File> all = listConfigs();
            String q = query.trim().toLowerCase(Locale.ROOT);
            if (q.isEmpty()) return all;
            List<File> out = new ArrayList<File>();
            for (int i = 0, n = all.size(); i < n; i++) {
                File f = all.get(i);
                String nm = f.getName().substring(0, f.getName().length() - ".properties".length());
                if (nm.toLowerCase(Locale.ROOT).contains(q)) out.add(f);
            }
            return out;
        }

        boolean isExpanded(Module m) {
            Boolean b = expanded.get(m.name);
            return b != null && b;
        }

        float contentHeight(List<Module> rows) {
            float h = 0;
            for (int i = 0, n = rows.size(); i < n; i++) {
                Module m = rows.get(i);
                h += ROW * s;
                if (isExpanded(m)) h += m.settings.size() * SET_ROW * s;
            }
            return h;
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
        public void handleMouseInput() throws IOException {
            super.handleMouseInput();
            int dw = Mouse.getEventDWheel();
            if (dw != 0) {
                scroll -= (dw > 0 ? 1 : -1) * 24 * s;
                if (scroll < 0) scroll = 0;
                if (scroll > maxScroll) scroll = maxScroll;
            }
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

            Theme th = theme();
            boolean isCfg = isCfgTab();
            List<Module> rows = isCfg ? new ArrayList<Module>() : visible();
            List<File> cfgs = isCfg ? filteredConfigs() : null;

            if (isCfg) {
                maxScroll = Math.max(0, (cfgs.size() + 1) * ROW * s - listH());
            } else {
                maxScroll = Math.max(0, contentHeight(rows) - listH());
            }
            if (scroll > maxScroll) scroll = maxScroll;

            sliderBounds.clear();

            rawBegin();

            rrect(px, py, px + pw, py + ph, 10 * s, th.bg);
            rrect(px, py, px + sideW, py + ph, 10 * s, withAlpha(th.field, 0.85f));

            Category[] cats = Category.values();
            float cy = py + PAD * s + 6 * s;
            for (int i = 0; i < cats.length; i++) {
                Category c = cats[i];
                boolean act = c == active && query.trim().isEmpty();
                boolean hov = mx >= px && mx <= px + sideW && my >= cy && my <= cy + 26 * s;

                if (act) {
                    rrect(px + 4 * s, cy, px + sideW - 4 * s, cy + 26 * s, 6 * s, th.rowOn);
                    rrect(px + 4 * s, cy + 6 * s, px + 4 * s + 2 * s, cy + 20 * s, 1 * s, th.accent);
                } else if (hov) {
                    rrect(px + 4 * s, cy, px + sideW - 4 * s, cy + 26 * s, 6 * s, th.rowHov);
                }

                int col = act ? th.accent : (hov ? C_TXT : C_TXT_DIM);
                rtext(tabPx, 0, c.label, Math.round(px + 16 * s), Math.round(cy + 13 * s), col);
                cy += 30 * s;
            }

            float dotY = py + ph - 18 * s;
            float dotGap = 11 * s;
            float dotsW = (THEMES.length - 1) * dotGap;
            float dotsX = px + (sideW - dotsW) / 2f;
            for (int i = 0; i < THEMES.length; i++) {
                Theme t = THEMES[i];
                float dx = dotsX + i * dotGap;
                boolean sel = i == themeIndex;
                if (sel) {
                    rrect(dx - 4 * s, dotY - 4 * s, dx + 4 * s, dotY + 4 * s, 4 * s, 0xFFFFFFFF);
                }
                rrect(dx - 3 * s, dotY - 3 * s, dx + 3 * s, dotY + 3 * s, 3 * s, t.accent);
            }

            float cx = contentX();
            float cw = contentW();
            float sy = searchY();
            float sh = searchH();
            rrect(cx, sy, cx + cw, sy + sh, 6 * s, th.sep);
            float b = 1.5f * s;
            rrect(cx + b, sy + b, cx + cw - b, sy + sh - b, Math.max(1f, 6 * s - b), th.field);

            int tx = Math.round(cx + 10 * s);
            int tcy = Math.round(sy + sh / 2f);
            int qw = 0;
            if (query.isEmpty()) {
                rtext(uiPx, 0, "Поиск", tx, tcy, C_TXT_DIM);
            } else {
                rtextDyn(uiPx, 0, query, tx, tcy, C_TXT);
                qw = rtextDynW(uiPx, 0, query);
            }
            if ((System.currentTimeMillis() / 500) % 2 == 0) {
                float qx = tx + qw + 2 * s;
                solid(qx, tcy - 6 * s, qx + Math.max(1f, s * 0.8f), tcy + 6 * s, th.accent);
            }

            float listTop = listTop();
            float listH = listH();
            float rowX = cx;
            float rowW = cw;

            GL11.glEnable(GL11.GL_SCISSOR_TEST);
            int scX = (int) rowX;
            int scY = mc.displayHeight - (int) (listTop + listH);
            int scW = (int) rowW;
            int scH = (int) listH;
            if (scW > 0 && scH > 0) GL11.glScissor(scX, scY, scW, scH);

            if (isCfg) {
                float curY = listTop - scroll;

                float saveRy = curY + 2 * s;
                float saveRh = (ROW - 4) * s;
                boolean saveHov = mx >= rowX && mx <= rowX + rowW && my >= saveRy && my <= saveRy + saveRh;
                float saveHp = anim("h:cfg:save", saveHov, dt);
                rrect(rowX, saveRy, rowX + rowW, saveRy + saveRh, 6 * s, withAlpha(th.rowHov, saveHp));
                rtext(uiPx, 0, "+ Save current", Math.round(rowX + 12 * s), Math.round(saveRy + saveRh / 2f), th.accent);
                curY += ROW * s;

                if (cfgs.isEmpty()) {
                    rtextC(uiPx, 0, query.trim().isEmpty() ? "Нет сохранённых конфигов" : "Ничего не найдено",
                            Math.round(rowX + rowW / 2f), Math.round(curY + ROW * s / 2f), C_TXT_DIM);
                }

                for (int i = 0, n = cfgs.size(); i < n; i++) {
                    File f = cfgs.get(i);
                    String nm = f.getName().substring(0, f.getName().length() - ".properties".length());
                    float ry = curY + 2 * s;
                    float rh = (ROW - 4) * s;
                    boolean hov = mx >= rowX && mx <= rowX + rowW && my >= ry && my <= ry + rh;
                    float hp = anim("h:cfg:" + nm, hov, dt);
                    rrect(rowX, ry, rowX + rowW, ry + rh, 6 * s, withAlpha(th.rowHov, hp));
                    rtext(uiPx, 0, nm, Math.round(rowX + 12 * s), Math.round(ry + rh / 2f), 0xFFFFFFFF);
                    String btn = "Load";
                    int btnW = rtextW(uiPx, 0, btn);
                    rtext(uiPx, 0, btn,
                            Math.round(rowX + rowW - 12 * s - btnW),
                            Math.round(ry + rh / 2f), th.accent);
                    curY += ROW * s;
                }
            } else {
                if (rows.isEmpty()) {
                    rtextC(uiPx, 0, query.trim().isEmpty() ? "Нет модулей" : "Ничего не найдено",
                            Math.round(rowX + rowW / 2f), Math.round(listTop + listH / 2f), C_TXT_DIM);
                }

                float curY = listTop - scroll;
                for (int ri = 0, rn = rows.size(); ri < rn; ri++) {
                    Module m = rows.get(ri);
                    float ry = curY + 2 * s;
                    float rh = (ROW - 4) * s;
                    boolean hov = mx >= rowX && mx <= rowX + rowW && my >= ry && my <= ry + rh;

                    float hp = anim("h:" + m.name, hov, dt);
                    float ep = anim("e:" + m.name, m.enabled, dt);

                    int bg = lerpColor(withAlpha(th.rowHov, hp), th.rowOn, ep);
                    rrect(rowX, ry, rowX + rowW, ry + rh, 6 * s, bg);

                    int txtCol = lerpColor(C_TXT_DIM, C_TXT, ep);
                    String label = m.name;
                    if (m.bindKey != Keyboard.KEY_NONE) {
                        label = m.name + "  [" + Keyboard.getKeyName(m.bindKey) + "]";
                    }
                    rtext(uiPx, 0, label, Math.round(rowX + 12 * s), Math.round(ry + rh / 2f), txtCol);

                    float tw = 26 * s, thh = 14 * s;
                    float ttx = rowX + rowW - 12 * s - tw;
                    float tty = ry + (rh - thh) / 2f;
                    int track = lerpColor(th.sep, th.accent, ep);
                    rrect(ttx, tty, ttx + tw, tty + thh, thh / 2f, track);

                    float kr = 5 * s;
                    float kx = ttx + thh / 2f + (tw - thh) * ep;
                    float ky = tty + thh / 2f;
                    rrect(kx - kr, ky - kr, kx + kr, ky + kr, kr, lerpColor(C_KNOB_OFF, C_KNOB_ON, ep));

                    if (!m.settings.isEmpty()) {
                        float ax = ttx - 16 * s;
                        boolean exp = isExpanded(m);
                        rtextC(uiPx, 1, exp ? "-" : "+", Math.round(ax), Math.round(ry + rh / 2f), C_TXT_DIM);
                    }

                    curY += ROW * s;

                    if (isExpanded(m)) {
                        float setX = rowX + 14 * s;
                        float setW = rowW - 14 * s;
                        for (int si = 0, sn = m.settings.size(); si < sn; si++) {
                            Setting st = m.settings.get(si);
                            float sy1 = curY + 2 * s;
                            float shRow = (SET_ROW - 4) * s;
                            rrect(setX, sy1, setX + setW, sy1 + shRow, 5 * s, withAlpha(th.field, 0.72f));

                            int labelY = Math.round(sy1 + shRow * 0.38f);

                            if (st.type == Setting.Type.BOOL) {
                                rtext(uiPx, 0, st.name, Math.round(setX + 8 * s), labelY, C_TXT_DIM);
                                float btw = 20 * s, bth = 10 * s;
                                float btx = setX + setW - 8 * s - btw;
                                float bty = sy1 + (shRow - bth) / 2f;
                                rrect(btx, bty, btx + btw, bty + bth, bth / 2f, st.boolValue ? th.accent : th.sep);
                                float bkr = 4 * s;
                                float bkx = btx + bth / 2f + (btw - bth) * (st.boolValue ? 1f : 0f);
                                float bky = bty + bth / 2f;
                                rrect(bkx - bkr, bky - bkr, bkx + bkr, bky + bkr, bkr, st.boolValue ? C_KNOB_ON : C_KNOB_OFF);
                            } else if (st.type == Setting.Type.NUMBER) {
                                String valStr = st.step >= 1f
                                        ? String.format(Locale.US, "%.0f", st.numValue)
                                        : String.format(Locale.US, "%.1f", st.numValue);
                                rtext(uiPx, 0, st.name, Math.round(setX + 8 * s), labelY, C_TXT_DIM);
                                int vw = rtextW(uiPx, 0, valStr);
                                rtext(uiPx, 0, valStr, Math.round(setX + setW - 8 * s - vw), labelY, C_TXT);

                                float trackX1 = setX + 8 * s;
                                float trackX2 = setX + setW - 8 * s;
                                float trackY1 = sy1 + shRow - 6 * s;
                                float trackY2 = trackY1 + 2.5f * s;
                                rrect(trackX1, trackY1, trackX2, trackY2, 1.25f * s, th.sep);

                                float t = (st.numValue - st.min) / (st.max - st.min);
                                float fillX = trackX1 + (trackX2 - trackX1) * t;
                                rrect(trackX1, trackY1, fillX, trackY2, 1.25f * s, th.accent);

                                sliderBounds.put(st, new float[]{trackX1, sy1, trackX2, sy1 + shRow});
                            } else if (st.type == Setting.Type.CYCLE) {
                                rtext(uiPx, 0, st.name, Math.round(setX + 8 * s), labelY, C_TXT_DIM);
                                String valStr = st.cycleValue();
                                int vw = rtextW(uiPx, 0, valStr);
                                rtext(uiPx, 0, valStr, Math.round(setX + setW - 8 * s - vw), labelY, th.accent);
                            }

                            curY += SET_ROW * s;
                        }
                    }
                }
            }

            GL11.glDisable(GL11.GL_SCISSOR_TEST);

            rawEnd();
            resetGlState();
        }

        private void updateSlider(Setting st, int mx) {
            float[] b = sliderBounds.get(st);
            if (b == null) return;
            float t = (mx - b[0]) / Math.max(1f, b[2] - b[0]);
            t = Math.max(0f, Math.min(1f, t));
            float raw = st.min + (st.max - st.min) * t;
            if (st.step > 0f) raw = Math.round(raw / st.step) * st.step;
            raw = Math.max(st.min, Math.min(st.max, raw));
            st.numValue = raw;
        }

        @Override
        protected void mouseClicked(int mxGui, int myGui, int button) throws IOException {
            super.mouseClicked(mxGui, myGui, button);
            updateScale();
            layout();

            int mx = mxGui * sf;
            int my = myGui * sf;

            float dotY = py + ph - 18 * s;
            float dotGap = 11 * s;
            float dotsW = (THEMES.length - 1) * dotGap;
            float dotsX = px + (sideW - dotsW) / 2f;
            if (Math.abs(my - dotY) <= 8 * s) {
                for (int i = 0; i < THEMES.length; i++) {
                    float dx = dotsX + i * dotGap;
                    if (Math.abs(mx - dx) <= 6 * s) {
                        setTheme(i);
                        return;
                    }
                }
            }

            Category[] cats = Category.values();
            float cy = py + PAD * s + 6 * s;
            if (mx >= px && mx <= px + sideW) {
                for (int i = 0; i < cats.length; i++) {
                    if (my >= cy && my <= cy + 26 * s) {
                        active = cats[i];
                        query = "";
                        scroll = 0;
                        return;
                    }
                    cy += 30 * s;
                }
            }

            float listTop = listTop();
            float listH = listH();
            float rowX = contentX();
            float rowW = contentW();
            if (my < listTop || my > listTop + listH) return;

            boolean isCfg = isCfgTab();

            if (isCfg) {
                float curY = listTop - scroll;

                float saveRy = curY + 2 * s;
                float saveRh = (ROW - 4) * s;
                if (button == 0 && mx >= rowX && mx <= rowX + rowW && my >= saveRy && my <= saveRy + saveRh) {
                    File f = newAutoSaveFile();
                    saveToFile(f);
                    String nm = f.getName().substring(0, f.getName().length() - ".properties".length());
                    chatMsg("Сохранено: " + nm);
                    return;
                }
                curY += ROW * s;

                List<File> cfgs = filteredConfigs();
                for (int i = 0, n = cfgs.size(); i < n; i++) {
                    File f = cfgs.get(i);
                    float ry = curY + 2 * s;
                    float rh = (ROW - 4) * s;
                    if (mx >= rowX && mx <= rowX + rowW && my >= ry && my <= ry + rh) {
                        String nm = f.getName().substring(0, f.getName().length() - ".properties".length());
                        if (button == 0) {
                            loadFromFile(f, true);
                            chatMsg("Загружен слот: " + nm);
                        } else if (button == 1) {
                            if (f.delete()) chatMsg("Слот удалён: " + nm);
                            else chatMsg("Не удалось удалить: " + nm);
                        }
                        return;
                    }
                    curY += ROW * s;
                }
                return;
            }

            List<Module> rows = visible();
            float curY = listTop - scroll;
            for (int ri = 0, rn = rows.size(); ri < rn; ri++) {
                Module m = rows.get(ri);
                float ry = curY + 2 * s;
                float rh = (ROW - 4) * s;

                if (mx >= rowX && mx <= rowX + rowW && my >= ry && my <= ry + rh) {
                    float tw = 26 * s;
                    float ttx = rowX + rowW - 12 * s - tw;
                    float ax = ttx - 16 * s;

                    if (!m.settings.isEmpty() && Math.abs(mx - ax) <= 10 * s) {
                        boolean cur = isExpanded(m);
                        expanded.put(m.name, !cur);
                        return;
                    }

                    if (button == 0) m.toggle();
                    else if (button == 1 && !m.settings.isEmpty()) {
                        boolean cur = isExpanded(m);
                        expanded.put(m.name, !cur);
                    }
                    return;
                }

                curY += ROW * s;

                if (isExpanded(m)) {
                    float setX = rowX + 14 * s;
                    float setW = rowW - 14 * s;
                    for (int si = 0, sn = m.settings.size(); si < sn; si++) {
                        Setting st = m.settings.get(si);
                        float sy1 = curY + 2 * s;
                        float shRow = (SET_ROW - 4) * s;
                        if (mx >= setX && mx <= setX + setW && my >= sy1 && my <= sy1 + shRow) {
                            if (st.type == Setting.Type.BOOL) {
                                st.boolValue = !st.boolValue;
                                saveConfig();
                            } else if (st.type == Setting.Type.NUMBER) {
                                draggingSlider = st;
                                updateSlider(st, mx);
                            } else if (st.type == Setting.Type.CYCLE) {
                                if (st.options != null && st.options.length > 0) {
                                    st.cycleIndex = (st.cycleIndex + 1) % st.options.length;
                                }
                                if (m == THEMES_MOD && st.name.equalsIgnoreCase("Theme")) {
                                    themeIndex = st.cycleIndex % THEMES.length;
                                }
                                saveConfig();
                            }
                            return;
                        }
                        curY += SET_ROW * s;
                    }
                }
            }
        }

        @Override
        protected void mouseClickMove(int mxGui, int myGui, int button, long timeSinceLastClick) {
            if (draggingSlider != null) {
                int mx = mxGui * sf;
                updateSlider(draggingSlider, mx);
            }
        }

        @Override
        protected void mouseReleased(int mx, int my, int state) {
            if (draggingSlider != null) {
                draggingSlider = null;
                saveConfig();
            }
            super.mouseReleased(mx, my, state);
        }

        @Override
        protected void keyTyped(char c, int key) throws IOException {
            if (key == Keyboard.KEY_RSHIFT || key == Keyboard.KEY_ESCAPE) {
                saveConfig();
                mc.displayGuiScreen(null);
            } else if (key == Keyboard.KEY_BACK) {
                if (!query.isEmpty()) query = query.substring(0, query.length() - 1);
            } else if (ChatAllowedCharacters.isAllowedCharacter(c) && query.length() < 24) {
                query += c;
            }
        }

        @Override
        public void onGuiClosed() { saveConfig(); }

        @Override
        public boolean doesGuiPauseGame() { return false; }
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
        } catch (Throwable t) { nebulaLoc = null; }
    }

    static long introStart = -1;
    static boolean introDone;

    public static class MainMenu extends GuiScreen {

        @Override
        public void initGui() {
            buttonList.clear();
            int bx = width / 2 - 60;
            int by = height / 2 + 10;
            buttonList.add(new FlatButton(0, bx, by, 120, 22, "singleplayer"));
            buttonList.add(new FlatButton(1, bx, by + 27, 120, 22, "multiplayer"));
            buttonList.add(new FlatButton(2, bx, by + 54, 120, 22, "options"));
            buttonList.add(new FlatButton(3, bx, by + 81, 120, 22, "exit"));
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
        protected void mouseClicked(int mx, int my, int btn) throws IOException {
            super.mouseClicked(mx, my, btn);
            if (btn != 0) return;
            updateScale();
            int mxR = mx * sf, myR = my * sf;
            int W = mc.displayWidth, H = mc.displayHeight;
            float dotGap = 16 * sf;
            float startX = W / 2f - (THEMES.length - 1) * dotGap / 2f;
            int cy = H - Math.round(22 * sf);
            for (int i = 0; i < THEMES.length; i++) {
                float dx = startX + i * dotGap;
                if (Math.abs(mxR - dx) <= 8 * sf && Math.abs(myR - cy) <= 10 * sf) {
                    setTheme(i);
                    return;
                }
            }
        }

        @Override
        public void drawScreen(int mx, int my, float pt) {
            updateScale();
            int W = mc.displayWidth, H = mc.displayHeight;
            ensureNebula();
            Theme th = theme();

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

            drawGradientRect(0, 0, W, Math.round(H * 0.35f), 0xAA05060C, 0x0005060C);
            drawGradientRect(0, Math.round(H * 0.65f), W, H, 0x0005060C, 0xAA05060C);

            Random r = new Random(1337);
            long now = System.currentTimeMillis();
            int star = Math.max(2, sf);
            int acc = th.accent;
            int sr = (acc >> 16) & 255, sg = (acc >> 8) & 255, sb = acc & 255;

            for (int i = 0; i < 260; i++) {
                int sx = r.nextInt(Math.max(W, 1));
                int sy = r.nextInt(Math.max(H, 1));
                int base = 90 + r.nextInt(150);
                int tw = (int) (Math.sin(now / 600.0 + i) * 35);
                int v = Math.max(0, Math.min(255, base + tw));
                int col;
                if (i % 5 == 0) {
                    col = 0xFF000000 | (Math.min(255, (v * sr) / 255) << 16)
                            | (Math.min(255, (v * sg) / 255) << 8)
                            | Math.min(255, (v * sb) / 255);
                } else {
                    col = 0xFF000000 | (v << 16) | (v << 8) | v;
                }
                Gui.drawRect(sx, sy, sx + star, sy + star, col);
            }

            int titleY = Math.round(H / 2f - 70f * sf);
            rrect(W / 2f - 130 * sf, titleY - 16 * sf, W / 2f + 130 * sf, titleY + 22 * sf,
                    12 * sf, 0xB80A0C14);

            int titlePx = Math.round(24f * sf);
            String title = "FuncorVisuals";
            rtextC(titlePx, 1, title, W / 2 + Math.round(2 * sf), titleY + Math.round(2 * sf), 0xFF000000);
            rtextC(titlePx, 1, title, W / 2, titleY, 0xFFFFFFFF);

            int subPx = Math.round(8.5f * sf);
            rtextC(subPx, 0, "visual client for 1.12.2", W / 2 + Math.round(sf), titleY + Math.round(18 * sf), 0xFF000000);
            rtextC(subPx, 0, "visual client for 1.12.2", W / 2, titleY + Math.round(17 * sf), 0xFFD5DBEE);

            float lw = 140f * sf * (0.8f + 0.2f * (float) Math.sin(now / 700.0));
            rrect(W / 2f - lw / 2f, titleY + 27 * sf, W / 2f + lw / 2f, titleY + 29.2f * sf,
                    1.1f * sf, acc);

            float dotGap = 16 * sf;
            float startX = W / 2f - (THEMES.length - 1) * dotGap / 2f;
            int cy = H - Math.round(22 * sf);
            int mxR = mx * sf, myR = my * sf;
            for (int i = 0; i < THEMES.length; i++) {
                Theme t = THEMES[i];
                float dx = startX + i * dotGap;
                boolean sel = i == themeIndex;
                boolean hov = Math.abs(mxR - dx) <= 8 * sf && Math.abs(myR - cy) <= 10 * sf;
                if (sel || hov) {
                    rrect(dx - 7 * sf, cy - 7 * sf, dx + 7 * sf, cy + 7 * sf, 7 * sf, 0xFFFFFFFF);
                }
                rrect(dx - 5 * sf, cy - 5 * sf, dx + 5 * sf, cy + 5 * sf, 5 * sf, t.accent);
            }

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
                float lw2 = 170f * sf * Math.min(1f, p / 0.5f);
                int la = (int) (255 * ta);
                rrect(W / 2f - lw2 / 2f, H / 2f + 20f * sf, W / 2f + lw2 / 2f, H / 2f + 22.5f * sf, sf,
                        withAlpha(th.accent, la / 255f));
                rawEnd();
            }

            resetGlState();
        }

        @Override
        public boolean doesGuiPauseGame() { return false; }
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
            float thh = Math.max(1.5f, sf * 0.7f);
            Theme th = theme();
            int acc = th.accent;

            rawBegin();

            rrect(x1 + 1 * sf, y1 + 2 * sf, x2 + 1 * sf, y2 + 2 * sf, 6 * sf, 0xA0000000);

            int border = hovered ? acc : withAlpha(acc, 0.6f);
            rrect(x1, y1, x2, y2, 6 * sf, border);

            int fill = hovered ? 0xE62A3050 : 0xE61A1E2E;
            rrect(x1 + thh, y1 + thh, x2 - thh, y2 - thh, Math.max(1f, 6 * sf - thh), fill);

            int txtCol = hovered ? 0xFFFFFFFF : 0xFFDDE3F5;
            int cx = Math.round((x1 + x2) / 2f);
            int cy = Math.round((y1 + y2) / 2f);
            int px = Math.round(9f * sf);
            rtextC(px, 0, displayString, cx + Math.round(sf), cy + Math.round(sf), 0xFF000000);
            rtextC(px, 0, displayString, cx, cy, txtCol);

            rawEnd();
            resetGlState();
        }
    }
}
