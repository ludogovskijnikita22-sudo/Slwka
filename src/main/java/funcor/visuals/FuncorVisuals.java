package funcor.visuals;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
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
import net.minecraft.client.renderer.ItemCameraTransforms;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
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
import org.lwjgl.util.glu.GLU;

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
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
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
    // Темы
    // ------------------------------------------------------------------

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
        int i = Math.max(0, Math.min(THEMES.length - 1, themeIndex));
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

    // ------------------------------------------------------------------
    // Категории / Настройки / Модули
    // ------------------------------------------------------------------

    public enum Category {
        COMBAT("Combat"), MOVEMENT("Movement"), VISUALS("Visuals"),
        PLAYER("Player"), MISC("Misc");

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
        boolean enabled;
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

    // ------------------------------------------------------------------
    // Модули
    // ------------------------------------------------------------------

    static final Module SPRINT = add(new Module("Auto Sprint", Category.MOVEMENT) {
        {
            enabled = true;
        }

        @Override void onTick() {
            if (mc.player.moveForward > 0 && !mc.player.isSneaking()
                    && !mc.player.collidedHorizontally
                    && mc.player.getFoodStats().getFoodLevel() > 6) {
                mc.player.setSprinting(true);
            }
        }
    });

    static final Module AMBIENCE = add(new Module("Ambience", Category.VISUALS) {
        {
            enabled = true;
        }
    });

    static final Module NORENDER = add(new Module("NoRender", Category.VISUALS) {
        {
            enabled = true;
        }
    });

    static final Module NAMETAGS = add(new Module("NameTags", Category.VISUALS) {
        {
            enabled = true;
        }
    });

    static int savedClouds = -1;

    static final Module CUSTOM_SKY = add(new Module("Custom Sky", Category.VISUALS) {
        {
            enabled = true;
            settings.add(Setting.cycle("Style", new String[]{"Nebula", "Gradient", "Stars"}, 0));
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
            enabled = true;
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

    static final Module SWING_ANIM = add(new Module("SwingAnimation", Category.VISUALS) {
        {
            enabled = true;
            settings.add(Setting.number("Angle", 0f, 180f, 5f, 60f));
            settings.add(Setting.number("Offset X", -1f, 1f, 0.01f, 0f));
            settings.add(Setting.number("Offset Y", -1f, 1f, 0.01f, 0f));
            settings.add(Setting.number("Offset Z", -1f, 1f, 0.01f, 0f));
        }
    });

    static final Module VIEW_MODEL = add(new Module("ViewModel", Category.VISUALS) {
        {
            enabled = true;
            settings.add(Setting.number("Offset X", -1f, 1f, 0.01f, 0f));
            settings.add(Setting.number("Offset Y", -1f, 1f, 0.01f, 0f));
            settings.add(Setting.number("Offset Z", -1f, 1f, 0.01f, 0f));
            settings.add(Setting.number("Scale", 0.3f, 2.0f, 0.05f, 1f));
        }
    });

    static final Module PARTICLES = add(new Module("Particles", Category.VISUALS) {
        {
            enabled = true;
            settings.add(Setting.number("Rate", 0f, 20f, 1f, 6f));
            settings.add(Setting.number("Life", 200f, 5000f, 100f, 2000f));
        }
    });

    static final Module JUMP_CIRCLES = add(new Module("JumpCircles", Category.VISUALS) {
        {
            enabled = true;
            settings.add(Setting.number("Size", 0.5f, 4f, 0.1f, 1.6f));
            settings.add(Setting.number("Life", 200f, 2000f, 100f, 900f));
        }
    });

    static final Module THEMES_MOD = add(new Module("Themes", Category.MISC) {
        {
            enabled = true;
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
        try {
            setWindowIcon();
        } catch (Throwable ignored) {}
    }

    // ------------------------------------------------------------------
    // Иконка окна
    // ------------------------------------------------------------------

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

        try {
            Display.setIcon(new ByteBuffer[]{smallBuf, big});
        } catch (Throwable ignored) {}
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
                    if (m.bindKey == key) {
                        m.toggle();
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        if (mc.player == null || mc.world == null) return;
        for (Module m : MODULES) {
            if (m.enabled) m.onTick();
        }
        updateParticles();
        updateJumpCircles();
    }

    // ------------------------------------------------------------------
    // Чат-команды: .bind / .kfg
    // ------------------------------------------------------------------

    @SubscribeEvent
    public void onChat(ClientChatEvent e) {
        String msg = e.getMessage();
        if (msg == null) return;
        String trimmed = msg.trim();
        if (trimmed.startsWith(".bind") || trimmed.startsWith(".kfg")) {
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

        if (parts[0].equalsIgnoreCase(".bind")) {
            if (parts.length < 2) {
                chatMsg(".bind add <модуль> <клавиша> | .bind del <модуль> | .bind list | .bind clear");
                return;
            }
            String sub = parts[1].toLowerCase(Locale.ROOT);
            if (sub.equals("list")) {
                StringBuilder sb = new StringBuilder("Бинды: ");
                boolean any = false;
                for (Module m : MODULES) {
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
                for (Module m : MODULES) m.bindKey = Keyboard.KEY_NONE;
                saveConfig();
                chatMsg("Все бинды очищены.");
                return;
            }
            if (sub.equals("del") || sub.equals("remove")) {
                if (parts.length < 3) {
                    chatMsg("Использование: .bind del <модуль>");
                    return;
                }
                StringBuilder modName = new StringBuilder();
                for (int i = 2; i < parts.length; i++) {
                    if (i > 2) modName.append(' ');
                    modName.append(parts[i]);
                }
                Module m = findModuleLoose(modName.toString());
                if (m == null) {
                    chatMsg("Модуль не найден: " + modName);
                    return;
                }
                m.bindKey = Keyboard.KEY_NONE;
                saveConfig();
                chatMsg("Бинд снят с " + m.name);
                return;
            }
            if (sub.equals("add") || sub.equals("set")) {
                if (parts.length < 4) {
                    chatMsg("Использование: .bind add <модуль> <клавиша>");
                    return;
                }
                String keyStr = parts[parts.length - 1];
                StringBuilder modName = new StringBuilder();
                for (int i = 2; i < parts.length - 1; i++) {
                    if (i > 2) modName.append(' ');
                    modName.append(parts[i]);
                }
                Module m = findModuleLoose(modName.toString());
                if (m == null) {
                    chatMsg("Модуль не найден: " + modName);
                    return;
                }
                int key = parseKey(keyStr);
                if (key == Keyboard.KEY_NONE) {
                    chatMsg("Клавиша не найдена: " + keyStr);
                    return;
                }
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

            if (sub.equals("save")) {
                saveToFile(file);
                chatMsg("Сохранено в слот: " + safe);
                return;
            }
            if (sub.equals("load")) {
                if (!file.exists()) {
                    chatMsg("Слот не найден: " + safe);
                    return;
                }
                loadFromFile(file, true);
                chatMsg("Загружен слот: " + safe);
                return;
            }
            if (sub.equals("del") || sub.equals("delete")) {
                if (file.exists() && file.delete()) {
                    chatMsg("Слот удалён: " + safe);
                } else {
                    chatMsg("Не удалось удалить слот: " + safe);
                }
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

    // ------------------------------------------------------------------
    // Ambience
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

    // ------------------------------------------------------------------
    // NoRender
    // ------------------------------------------------------------------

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

    // ------------------------------------------------------------------
    // NameTags
    // ------------------------------------------------------------------

    @SubscribeEvent
    public void onSpecialPre(RenderLivingEvent.Specials.Pre e) {
        if (NAMETAGS.enabled) e.setCanceled(true);
    }

    // ------------------------------------------------------------------
    // Hand render: SwingAnimation + ViewModel
    // ------------------------------------------------------------------

    @SubscribeEvent
    public void onRenderSpecificHand(RenderSpecificHandEvent event) {
        if (event.getHand() != EnumHand.MAIN_HAND) return;
        if (!SWING_ANIM.enabled && !VIEW_MODEL.enabled) return;

        ItemStack stack = event.getItemStack();
        if (stack == null || stack.isEmpty()) return;

        event.setCanceled(true);

        float pt = event.getPartialTicks();
        float swing = mc.player.getSwingProgress(pt);

        float offX = 0f, offY = 0f, offZ = 0f, scale = 1f, swingAngle = 0f;

        if (VIEW_MODEL.enabled) {
            offX = VIEW_MODEL.getNum("Offset X", 0f);
            offY = VIEW_MODEL.getNum("Offset Y", 0f);
            offZ = VIEW_MODEL.getNum("Offset Z", 0f);
            scale = VIEW_MODEL.getNum("Scale", 1f);
        }
        if (SWING_ANIM.enabled) {
            swingAngle = SWING_ANIM.getNum("Angle", 60f);
            offX += SWING_ANIM.getNum("Offset X", 0f);
            offY += SWING_ANIM.getNum("Offset Y", 0f);
            offZ += SWING_ANIM.getNum("Offset Z", 0f);
        }

        GlStateManager.pushMatrix();
        GlStateManager.translate(0.56f + offX, -0.52f + offY, -0.72f + offZ);

        if (swing > 0f && swingAngle != 0f) {
            GlStateManager.rotate(-swing * swingAngle, 0f, 1f, 0f);
            GlStateManager.rotate(-swing * swingAngle * 0.3f, 1f, 0f, 0f);
        }

        GlStateManager.scale(scale, scale, scale);

        mc.getItemRenderer().renderItem(mc.player, stack,
                ItemCameraTransforms.TransformType.FIRST_PERSON_RIGHT_HAND);

        GlStateManager.popMatrix();
    }

    // ------------------------------------------------------------------
    // World render: Custom Sky + NameTags + Particles + JumpCircles
    // ------------------------------------------------------------------

    @SubscribeEvent
    public void onRenderWorldLast(RenderWorldLastEvent event) {
        if (mc.player == null || mc.world == null) return;

        skyViewerX = mc.getRenderManager().viewerPosX;
        skyViewerY = mc.getRenderManager().viewerPosY;
        skyViewerZ = mc.getRenderManager().viewerPosZ;

        if (CUSTOM_SKY.enabled) {
            renderCustomSky(event.getPartialTicks());
        }
        if (NAMETAGS.enabled) {
            renderNameTags(event.getPartialTicks());
        }
        if (PARTICLES.enabled) {
            renderParticles();
        }
        if (JUMP_CIRCLES.enabled) {
            renderJumpCircles();
        }
    }

    static double skyViewerX, skyViewerY, skyViewerZ;

    private void renderCustomSky(float pt) {
        int style = CUSTOM_SKY.getCycle("Style", 0);
        boolean showStars = CUSTOM_SKY.getBool("Stars", true);
        boolean showSunMoon = CUSTOM_SKY.getBool("Sun & Moon", true);
        boolean showAurora = CUSTOM_SKY.getBool("Aurora", true);

        Theme th = theme();
        float topR = ((th.skyTop >> 16) & 255) / 255f;
        float topG = ((th.skyTop >> 8) & 255) / 255f;
        float topB = (th.skyTop & 255) / 255f;
        float midR = ((th.skyMid >> 16) & 255) / 255f;
        float midG = ((th.skyMid >> 8) & 255) / 255f;
        float midB = (th.skyMid & 255) / 255f;
        float botR = ((th.skyBottom >> 16) & 255) / 255f;
        float botG = ((th.skyBottom >> 8) & 255) / 255f;
        float botB = (th.skyBottom & 255) / 255f;
        float accR = ((th.accent >> 16) & 255) / 255f;
        float accG = ((th.accent >> 8) & 255) / 255f;
        float accB = (th.accent & 255) / 255f;

        GlStateManager.pushAttrib();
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

        buf.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        buf.pos(-1f, -0.25f, 0f).color(midR, midG, midB, 0f).endVertex();
        buf.pos(1f, -0.25f, 0f).color(midR, midG, midB, 0f).endVertex();
        buf.pos(1f, 0.35f, 0f).color(midR, midG, midB, 0.5f).endVertex();
        buf.pos(-1f, 0.35f, 0f).color(midR, midG, midB, 0.5f).endVertex();
        ts.draw();

        GL11.glMatrixMode(GL11.GL_PROJECTION);
        GL11.glPopMatrix();
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        GL11.glPopMatrix();

        GL11.glDepthRange(0.0, 1.0);

        long worldTime = mc.world.getWorldTime();
        double celestialRad = Math.toRadians((worldTime % 24000L) / 24000.0 * 360.0);
        double R = 200.0;

        if (showStars) {
            float density = style == 2 ? 1.0f : (style == 0 ? 0.75f : 0.45f);
            drawStarsWorld(accR, accG, accB, density, celestialRad, R);
        }
        if (showSunMoon) {
            drawCelestialWorld(accR, accG, accB, celestialRad, R);
        }
        if (showAurora) {
            if (style == 0) {
                drawHorizonGlowWorld(accR, accG, accB, R, 28f, true);
            } else if (style == 1) {
                drawHorizonGlowWorld(accR, accG, accB, R, 18f, false);
            }
        }

        GL11.glDepthFunc(GL11.GL_LEQUAL);
        GlStateManager.depthMask(true);
        GlStateManager.disableBlend();
        GlStateManager.enableCull();
        GlStateManager.enableLighting();
        GlStateManager.enableTexture2D();
        GlStateManager.color(1f, 1f, 1f, 1f);

        GlStateManager.popAttrib();
    }

    private void drawStarsWorld(float accR, float accG, float accB, float density,
                                double celestialRad, double R) {
        Random rnd = new Random(1337);
        int count = (int) (140 * density);
        long time = System.currentTimeMillis();
        double cos = Math.cos(celestialRad);
        double sin = Math.sin(celestialRad);

        Tessellator ts = Tessellator.getInstance();
        BufferBuilder buf = ts.getBuffer();
        buf.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);

        for (int i = 0; i < count; i++) {
            double theta = rnd.nextDouble() * Math.PI * 2.0;
            double phi = Math.acos(2.0 * rnd.nextDouble() - 1.0);
            double dx = Math.sin(phi) * Math.cos(theta);
            double dy = Math.cos(phi);
            double dz = Math.sin(phi) * Math.sin(theta);

            double dx2 = dx * cos - dy * sin;
            double dy2 = dx * sin + dy * cos;
            double dz2 = dz;

            if (dy2 < -0.25) continue;

            double cx = skyViewerX + dx2 * R;
            double cy = skyViewerY + dy2 * R;
            double cz = skyViewerZ + dz2 * R;

            float tw = 0.55f + 0.45f * (float) Math.sin(time / 500.0 + i * 1.7);
            float size = 0.55f + rnd.nextFloat() * 0.9f;
            boolean tinted = (i % 4 == 0);
            float r = tinted ? accR : 1f;
            float g = tinted ? accG : 1f;
            float b = tinted ? accB : 1f;
            float a = 0.35f + 0.65f * tw;

            addBillboard(buf, cx, cy, cz, size, r, g, b, a);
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
        addBillboard(buf, sx, sy, sz, 8.0f, 1f, 0.96f, 0.85f, 1f);
        ts.draw();

        buf.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        addBillboard(buf, sx, sy, sz, 18.0f, accR, accG, accB, 0.18f);
        ts.draw();

        double mx = skyViewerX - sdx * R;
        double my = skyViewerY - sdy * R;
        double mz = skyViewerZ;

        buf.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        addBillboard(buf, mx, my, mz, 6.0f, 0.92f, 0.95f, 1f, 0.95f);
        ts.draw();

        buf.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        addBillboard(buf, mx, my, mz, 14.0f, accR, accG, accB, 0.16f);
        ts.draw();
    }

    private void drawHorizonGlowWorld(float accR, float accG, float accB,
                                      double R, float height, boolean wave) {
        Tessellator ts = Tessellator.getInstance();
        BufferBuilder buf = ts.getBuffer();
        int segs = 36;
        long t = System.currentTimeMillis();

        buf.begin(GL11.GL_QUAD_STRIP, DefaultVertexFormats.POSITION_COLOR);
        for (int i = 0; i <= segs; i++) {
            double ang = (i / (double) segs) * Math.PI * 2.0;
            double x = Math.cos(ang) * R;
            double z = Math.sin(ang) * R;
            double w = wave ? Math.sin(ang * 3.0 + t / 2000.0) * 6.0 : 0.0;

            double y1 = skyViewerY;
            double y2 = skyViewerY + height + w;

            float edge = 0.35f + 0.35f * (float) Math.sin(ang * 2.0 + t / 3000.0);

            buf.pos(skyViewerX + x, y1, skyViewerZ + z).color(accR, accG, accB, 0.28f * edge).endVertex();
            buf.pos(skyViewerX + x, y2, skyViewerZ + z).color(accR, accG, accB, 0f).endVertex();
        }
        ts.draw();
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
        if (mc.player == null || mc.world == null) return;

        long now = System.currentTimeMillis();
        long life = Math.max(100L, (long) PARTICLES.getNum("Life", 2000f));

        Iterator<FvParticle> it = PARTICLES_LIST.iterator();
        while (it.hasNext()) {
            FvParticle p = it.next();
            if (now - p.spawnTime > life) {
                it.remove();
            }
        }

        for (FvParticle p : PARTICLES_LIST) {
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

                for (int i = 0; i < Math.max(1, rate / 2); i++) {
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
                    p.r = pr;
                    p.g = pg;
                    p.b = pb;
                    p.a = 0.85f;
                    PARTICLES_LIST.add(p);
                }
            }
        }
    }

    private void renderParticles() {
        if (PARTICLES_LIST.isEmpty()) return;

        GlStateManager.pushAttrib();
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

        for (FvParticle p : PARTICLES_LIST) {
            float age = (now - p.spawnTime) / (float) life;
            float alpha = p.a * (1f - age);
            if (alpha <= 0.01f) continue;
            addBillboard(buf, p.x, p.y, p.z, p.size, p.r, p.g, p.b, alpha);
        }
        ts.draw();

        GlStateManager.depthMask(true);
        GlStateManager.disableBlend();
        GlStateManager.enableCull();
        GlStateManager.enableLighting();
        GlStateManager.enableTexture2D();
        GlStateManager.color(1f, 1f, 1f, 1f);
        GlStateManager.popAttrib();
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
            if (now - c.spawnTime > life) {
                it.remove();
            }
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

        GlStateManager.pushAttrib();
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

        for (JumpCircle c : CIRCLES) {
            float progress = (now - c.spawnTime) / (float) life;
            if (progress < 0f || progress > 1f) continue;

            float radius = maxSize * (0.2f + progress * 0.8f);
            float alpha = (1f - progress) * 0.85f;
            float thickness = 0.12f * (1f - progress * 0.5f);

            double cx = c.x - rx;
            double cy = c.y - ry;
            double cz = c.z - rz;

            int segs = 48;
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

        GlStateManager.depthMask(true);
        GlStateManager.disableBlend();
        GlStateManager.enableCull();
        GlStateManager.enableLighting();
        GlStateManager.enableTexture2D();
        GlStateManager.color(1f, 1f, 1f, 1f);
        GlStateManager.popAttrib();
    }

    // ------------------------------------------------------------------
    // NameTags
    // ------------------------------------------------------------------

    private static boolean rayBlockedBySolidWall(Vec3d from, Vec3d to) {
        RayTraceResult hit = mc.world.rayTraceBlocks(from, to, false, true, false);
        if (hit == null || hit.typeOfHit != RayTraceResult.Type.BLOCK) return false;
        IBlockState state = mc.world.getBlockState(hit.getBlockPos());
        if (state == null) return false;
        Block block = state.getBlock();
        if (block == null) return false;
        return state.isOpaqueCube() && block.isFullBlock(state) && state.getMaterial().blocksMovement();
    }

    private void renderNameTags(float pt) {
        Entity viewEntity = mc.getRenderViewEntity() != null ? mc.getRenderViewEntity() : mc.player;

        FloatBuffer model = BufferUtils.createFloatBuffer(16);
        FloatBuffer proj = BufferUtils.createFloatBuffer(16);
        IntBuffer viewport = BufferUtils.createIntBuffer(16);
        FloatBuffer win = BufferUtils.createFloatBuffer(3);

        GL11.glGetFloat(GL11.GL_MODELVIEW_MATRIX, model);
        GL11.glGetFloat(GL11.GL_PROJECTION_MATRIX, proj);
        GL11.glGetInteger(GL11.GL_VIEWPORT, viewport);

        Vec3d eyes = viewEntity.getPositionEyes(pt);

        List<EntityLivingBase> targets = new ArrayList<EntityLivingBase>();
        List<float[]> screenCoords = new ArrayList<float[]>();

        for (Entity e : mc.world.loadedEntityList) {
            if (!(e instanceof EntityLivingBase)) continue;
            if (e == viewEntity) continue;
            if (e.isInvisible()) continue;

            EntityLivingBase living = (EntityLivingBase) e;
            if (living.isDead || living.getHealth() <= 0f) continue;

            double distSq = viewEntity.getDistanceSq(living);
            if (distSq > 64.0 * 64.0) continue;

            double ix = living.lastTickPosX + (living.posX - living.lastTickPosX) * pt;
            double iy = living.lastTickPosY + (living.posY - living.lastTickPosY) * pt;
            double iz = living.lastTickPosZ + (living.posZ - living.lastTickPosZ) * pt;

            double headY = iy + living.height + 0.35;

            double eyeH = Math.max(0.1, living.getEyeHeight());
            double topH = Math.max(living.height * 0.85, eyeH + 0.1);

            Vec3d targetEyes = new Vec3d(ix, iy + eyeH, iz);
            Vec3d targetTop = new Vec3d(ix, iy + topH, iz);

            boolean blockedEyes = rayBlockedBySolidWall(eyes, targetEyes);
            boolean blockedTop = rayBlockedBySolidWall(eyes, targetTop);

            if (blockedEyes && blockedTop) continue;

            boolean ok = GLU.gluProject((float) ix, (float) headY, (float) iz,
                    model, proj, viewport, win);
            if (!ok || win.get(2) < 0f || win.get(2) > 1f) continue;

            float sx = win.get(0);
            float sy = mc.displayHeight - win.get(1);
            if (sx < -100 || sx > mc.displayWidth + 100 || sy < -100 || sy > mc.displayHeight + 100) continue;

            targets.add(living);
            screenCoords.add(new float[]{sx, sy});
        }

        if (targets.isEmpty()) return;

        updateScale();
        int S = sf;
        int uiPx = Math.round(9.5f * S);
        int acc = accent();

        GlStateManager.pushAttrib();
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

        for (int i = 0; i < targets.size(); i++) {
            EntityLivingBase living = targets.get(i);
            float[] sc = screenCoords.get(i);
            float sx = sc[0];
            float sy = sc[1];

            String name = living.getName();
            if (name == null || name.isEmpty()) {
                name = living.getClass().getSimpleName();
            }
            if (living instanceof EntityPlayer) {
                double dist = viewEntity.getDistance(living);
                name = name + " " + String.format(Locale.US, "%.0fm", dist);
            }

            int tw = rtextW(uiPx, 0, name);
            float w = tw + 12f * S;
            float h = 16f * S;
            float x1 = sx - w / 2f;
            float y1 = sy - h;

            rrect(x1, y1, x1 + w, y1 + h, 5f * S, withAlpha(theme().bg, 0.88f));
            rrect(x1 + 2f * S, y1 + 3f * S, x1 + 3.5f * S, y1 + h - 3f * S, 0.75f * S, acc);
            rtext(uiPx, 0, name, Math.round(x1 + 6f * S), Math.round(y1 + h / 2f), 0xFFFFFFFF);

            float maxHp = Math.max(1f, living.getMaxHealth());
            float hp = Math.max(0f, Math.min(maxHp, living.getHealth()));
            float barW = w - 8f * S;
            float barY = y1 + h - 2f * S;
            rrect(x1 + 4f * S, barY, x1 + 4f * S + barW, barY + 1.5f * S, 0.75f * S, theme().sep);
            rrect(x1 + 4f * S, barY, x1 + 4f * S + barW * (hp / maxHp), barY + 1.5f * S, 0.75f * S, acc);
        }

        GlStateManager.enableDepth();
        GlStateManager.matrixMode(5889);
        GlStateManager.popMatrix();
        GlStateManager.matrixMode(5888);
        GlStateManager.popMatrix();
        GlStateManager.popAttrib();
    }

    // ------------------------------------------------------------------
    // Watermark HUD
    // ------------------------------------------------------------------

    @SubscribeEvent
    public void onRenderOverlay(RenderGameOverlayEvent.Post e) {
        if (e.getType() != RenderGameOverlayEvent.ElementType.TEXT) return;
        if (mc.player == null || mc.world == null) return;
        if (mc.currentScreen != null) return;
        if (mc.gameSettings.showDebugInfo) return;

        updateScale();
        rawBegin();

        int pad = Math.round(8 * sf);
        int px = Math.round(11 * sf);
        String name = "FuncorVisuals";

        int tw = rtextW(px, 1, name);
        int boxW = tw + Math.round(22 * sf);
        int boxH = Math.round(22 * sf);

        rrect(pad, pad, pad + boxW, pad + boxH, Math.round(5 * sf), withAlpha(theme().bg, 0.85f));

        int dotSize = Math.round(4 * sf);
        rrect(pad + Math.round(6 * sf), pad + (boxH - dotSize) / 2,
                pad + Math.round(6 * sf) + dotSize, pad + (boxH - dotSize) / 2 + dotSize,
                Math.round(2 * sf), accent());

        rtext(px, 1, name, pad + Math.round(13 * sf), pad + boxH / 2, 0xFFFFFFFF);

        rawEnd();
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
        for (Module m : MODULES) {
            p.setProperty("mod." + m.name + ".enabled", Boolean.toString(m.enabled));
            p.setProperty("mod." + m.name + ".bind", Integer.toString(m.bindKey));
            for (Setting s : m.settings) {
                String key = "set." + m.name + "." + s.name;
                if (s.type == Setting.Type.BOOL) {
                    p.setProperty(key, Boolean.toString(s.boolValue));
                } else if (s.type == Setting.Type.NUMBER) {
                    p.setProperty(key, Float.toString(s.numValue));
                } else if (s.type == Setting.Type.CYCLE) {
                    p.setProperty(key, s.cycleValue());
                }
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
                try (FileInputStream in = new FileInputStream(file)) {
                    p.load(in);
                }
            }
        } catch (Throwable ignored) {}

        String th = p.getProperty("theme");
        if (th != null) {
            for (int i = 0; i < THEMES.length; i++) {
                if (THEMES[i].name.equalsIgnoreCase(th)) {
                    themeIndex = i;
                    break;
                }
            }
        }
        String thi = p.getProperty("themeIndex");
        if (thi != null) {
            try {
                int idx = Integer.parseInt(thi);
                themeIndex = ((idx % THEMES.length) + THEMES.length) % THEMES.length;
            } catch (Throwable ignored) {}
        }

        for (Module m : MODULES) {
            String en = p.getProperty("mod." + m.name + ".enabled");
            if (en != null) m.enabled = Boolean.parseBoolean(en);
            String bnd = p.getProperty("mod." + m.name + ".bind");
            if (bnd != null) {
                try { m.bindKey = Integer.parseInt(bnd); } catch (Throwable ignored) {}
            }
            for (Setting s : m.settings) {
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
                        for (int i = 0; i < s.options.length; i++) {
                            if (s.options[i].equalsIgnoreCase(v)) {
                                s.cycleIndex = i;
                                break;
                            }
                        }
                    }
                }
            }
        }

        Setting thSet = THEMES_MOD.findSetting("Theme");
        if (thSet != null) thSet.cycleIndex = themeIndex;
        if (CUSTOM_SKY.enabled) CUSTOM_SKY.onEnable();
    }

    // ------------------------------------------------------------------
    // Сервер
    // ------------------------------------------------------------------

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
    // Рисование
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
    // Шрифт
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

        static final int C_TXT       = 0xFFFFFFFF;
        static final int C_TXT_DIM   = 0xFF9096AD;
        static final int C_KNOB_OFF  = 0xFF6E7488;
        static final int C_KNOB_ON   = 0xFFFFFFFF;

        static final float PAD_TOP = 10, TAB_H = 30, GAP_TAB = 8;
        static final float SEARCH_H = 26, GAP_SEARCH = 10;
        static final float ROW = 26, SET_ROW = 22;
        static final float FOOTER_H = 26;
        static final int VIEW_ROWS = 6;

        static final Map<String, Float> ANIM = new HashMap<String, Float>();
        static long lastFrame;

        String query = "";
        Category active = Category.VISUALS;
        float scroll, maxScroll;

        final Map<String, Boolean> expanded = new HashMap<String, Boolean>();
        final Map<Setting, float[]> sliderBounds = new HashMap<Setting, float[]>();
        Setting draggingSlider;

        float s, px, py, pw, ph;
        int uiPx, tabPx;

        void layout() {
            float W = mc.displayWidth, H = mc.displayHeight;
            s = Math.min(W / 720f, H / 480f);
            if (s < 0.6f) s = 0.6f;
            pw = 430 * s;
            float listH = VIEW_ROWS * ROW * s;
            ph = (PAD_TOP + TAB_H + GAP_TAB + SEARCH_H + GAP_SEARCH) * s + listH + (FOOTER_H + 6) * s;
            px = (W - pw) / 2f;
            py = (H - ph) / 2f;
            uiPx = Math.round(9.5f * s);
            tabPx = Math.round(9f * s);
        }

        float tabTop()    { return py + PAD_TOP * s; }
        float tabBottom() { return py + (PAD_TOP + TAB_H) * s; }
        float searchTop() { return tabBottom() + GAP_TAB * s; }
        float listTop()   { return searchTop() + SEARCH_H * s + GAP_SEARCH * s; }
        float listViewH() { return VIEW_ROWS * ROW * s; }
        float footerTop() { return listTop() + listViewH() + 4 * s; }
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

        boolean isExpanded(Module m) {
            Boolean b = expanded.get(m.name);
            return b != null && b;
        }

        float contentHeight(List<Module> rows) {
            float h = 0;
            for (Module m : rows) {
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
                scroll -= (dw > 0 ? 1 : -1) * 28 * s;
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
            List<Module> rows = visible();
            float padX = padX();
            maxScroll = Math.max(0, contentHeight(rows) - listViewH());
            if (scroll > maxScroll) scroll = maxScroll;

            sliderBounds.clear();

            rawBegin();

            rrect(px, py, px + pw, py + ph, 10 * s, th.bg);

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
                int col = act ? th.accent : (hov ? C_TXT : C_TXT_DIM);
                rtext(tabPx, 0, c.label, Math.round(sx + (slot - tw) / 2f), Math.round(tCy), col);

                if (act) {
                    float uw = tw + 10 * s;
                    float ux = sx + (slot - uw) / 2f;
                    float uy = tBot - 3.5f * s;
                    rrect(ux, uy, ux + uw, uy + 2.5f * s, 1.25f * s, th.accent);
                }
            }
            solid(px + padX, tBot, px + pw - padX, tBot + Math.max(1f, s * 0.5f), th.sep);

            float sy = searchTop();
            float sh = SEARCH_H * s;
            float sx1 = px + padX, sx2 = px + pw - padX;
            rrect(sx1, sy, sx2, sy + sh, 6 * s, th.sep);
            float b = 1.5f * s;
            rrect(sx1 + b, sy + b, sx2 - b, sy + sh - b, Math.max(1f, 6 * s - b), th.field);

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
                solid(cx, tcy - 6 * s, cx + Math.max(1f, s * 0.8f), tcy + 6 * s, th.accent);
            }

            float listTop = listTop();
            float listH = listViewH();
            float rowX = px + padX;
            float rowW = pw - padX * 2;

            GL11.glEnable(GL11.GL_SCISSOR_TEST);
            int scX = (int) rowX;
            int scY = mc.displayHeight - (int) (listTop + listH);
            int scW = (int) rowW;
            int scH = (int) listH;
            if (scW > 0 && scH > 0) {
                GL11.glScissor(scX, scY, scW, scH);
            }

            if (rows.isEmpty()) {
                rtextC(uiPx, 0, searching ? "Ничего не найдено" : "Нет модулей",
                        Math.round(px + pw / 2f), Math.round(listTop + ROW * s / 2f), C_TXT_DIM);
            }

            float curY = listTop - scroll;
            for (Module m : rows) {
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
                    for (Setting st : m.settings) {
                        float sy1 = curY + 2 * s;
                        float shRow = (SET_ROW - 4) * s;
                        rrect(setX, sy1, setX + setW, sy1 + shRow, 5 * s, withAlpha(th.field, 0.72f));

                        int labelY = Math.round(sy1 + shRow * 0.38f);

                        if (st.type == Setting.Type.BOOL) {
                            rtext(uiPx, 0, st.name, Math.round(setX + 8 * s), labelY, C_TXT_DIM);

                            float btw = 20 * s, bth = 10 * s;
                            float btx = setX + setW - 8 * s - btw;
                            float bty = sy1 + (shRow - bth) / 2f;
                            rrect(btx, bty, btx + btw, bty + bth, bth / 2f,
                                    st.boolValue ? th.accent : th.sep);
                            float bkr = 4 * s;
                            float bkx = btx + bth / 2f + (btw - bth) * (st.boolValue ? 1f : 0f);
                            float bky = bty + bth / 2f;
                            rrect(bkx - bkr, bky - bkr, bkx + bkr, bky + bkr, bkr,
                                    st.boolValue ? C_KNOB_ON : C_KNOB_OFF);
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

            GL11.glDisable(GL11.GL_SCISSOR_TEST);

            float fTop = footerTop();
            solid(px + padX, fTop, px + pw - padX, fTop + Math.max(1f, s * 0.5f), th.sep);
            int fCy = Math.round(fTop + (FOOTER_H * s) / 2f);
            rtext(uiPx, 0, "Theme: " + th.name, Math.round(px + padX), fCy, C_TXT_DIM);

            float dotR = 5 * s;
            float dotGap = 14 * s;
            float dotsStartX = px + pw - padX - THEMES.length * dotGap;
            for (int i = 0; i < THEMES.length; i++) {
                Theme t = THEMES[i];
                float dx = dotsStartX + i * dotGap;
                boolean sel = i == themeIndex;
                if (sel) {
                    rrect(dx - dotR - 2.5f * s, fCy - dotR - 2.5f * s,
                            dx + dotR + 2.5f * s, fCy + dotR + 2.5f * s,
                            dotR + 2.5f * s, 0xFFFFFFFF);
                }
                rrect(dx - dotR, fCy - dotR, dx + dotR, fCy + dotR, dotR, t.accent);
            }

            rawEnd();
        }

        private void updateSlider(Setting st, int mx) {
            float[] b = sliderBounds.get(st);
            if (b == null) return;
            float t = (mx - b[0]) / Math.max(1f, b[2] - b[0]);
            t = Math.max(0f, Math.min(1f, t));
            float raw = st.min + (st.max - st.min) * t;
            if (st.step > 0f) {
                raw = Math.round(raw / st.step) * st.step;
            }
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
            float padX = padX();

            float fTop = footerTop();
            if (my >= fTop && my <= fTop + FOOTER_H * s) {
                int fCy = Math.round(fTop + (FOOTER_H * s) / 2f);
                float dotGap = 14 * s;
                float dotsStartX = px + pw - padX - THEMES.length * dotGap;
                for (int i = 0; i < THEMES.length; i++) {
                    float dx = dotsStartX + i * dotGap;
                    if (Math.abs(mx - dx) <= 8 * s && Math.abs(my - fCy) <= 10 * s) {
                        setTheme(i);
                        return;
                    }
                }
            }

            Category[] cats = Category.values();
            float slot = (pw - padX * 2) / cats.length;
            float tTop = tabTop(), tBot = tabBottom();
            if (my >= tTop && my < tBot && mx >= px + padX && mx < px + pw - padX) {
                int idx = (int) ((mx - (px + padX)) / slot);
                if (idx >= 0 && idx < cats.length) {
                    active = cats[idx];
                    query = "";
                    scroll = 0;
                    return;
                }
            }

            List<Module> rows = visible();
            float listTop = listTop();
            float listH = listViewH();
            float rowX = px + padX;
            float rowW = pw - padX * 2;

            if (my < listTop || my > listTop + listH) return;

            float curY = listTop - scroll;
            for (Module m : rows) {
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

                    if (button == 0) {
                        m.toggle();
                    } else if (button == 1 && !m.settings.isEmpty()) {
                        boolean cur = isExpanded(m);
                        expanded.put(m.name, !cur);
                    }
                    return;
                }

                curY += ROW * s;

                if (isExpanded(m)) {
                    float setX = rowX + 14 * s;
                    float setW = rowW - 14 * s;
                    for (Setting st : m.settings) {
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
                                    saveConfig();
                                } else {
                                    saveConfig();
                                }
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
        public void onGuiClosed() {
            saveConfig();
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
                        withAlpha(th.accent, la / 255f));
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
            float thh = Math.max(1.5f, sf * 0.5f);
            int border = hovered ? accent() : 0xFF8A8F9C;

            rawBegin();
            rrect(x1, y1, x2, y2, 4 * sf, border);
            rrect(x1 + thh, y1 + thh, x2 - thh, y2 - thh, 4 * sf - thh,
                    hovered ? withAlpha(theme().rowOn, 0.9f) : withAlpha(theme().bg, 0.9f));
            rtextC(Math.round(8.5f * sf), 0, displayString,
                    Math.round((x1 + x2) / 2f), Math.round((y1 + y2) / 2f), border);
            rawEnd();
        }
    }
}
