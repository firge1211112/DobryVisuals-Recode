
package dobry.visuals;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.client.event.*;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;
import java.util.*;

@Mod(modid = "dobryvisuals", name = "DobryVisuals", version = "1.0.4", clientSideOnly = true)
public class DobryVisuals {
    static class Setting {
        final String name;
        final float min, max;
        float value;
        Setting(String name, float value, float min, float max) {
            this.name = name; this.value = value; this.min = min; this.max = max;
        }
    }

    static class Module {
        final String name, category;
        boolean on;
        int bind = 0;
        final Setting[] settings;
        Module(String category, String name, boolean on, Setting... settings) {
            this.category = category; this.name = name; this.on = on; this.settings = settings;
        }
        float get(int i) { return settings[i].value; }
    }

    static final Map<String, Module> MODULES = new LinkedHashMap<>();
    static Configuration cfg;

    static void add(String cat, String name, boolean on, Setting... s) {
        MODULES.put(name, new Module(cat, name, on, s));
    }

    static Setting s(String name, float value, float min, float max) {
        return new Setting(name, value, min, max);
    }

    static Module m(String name) { return MODULES.get(name); }
    static boolean on(String name) { return m(name).on; }

    static {
        add("HUD", "Watermark", true);
        add("HUD", "Info", true);
        add("HUD", "Armor", true);
        add("HUD", "TargetHUD", true, s("Seconds", 5, 1, 15));
        add("HUD", "Cooldowns", true, s("Charka", 60, 1, 300), s("Gapple", 30, 1, 120), s("Pearl", 15, 1, 60));
        add("HUD", "Keys", true);
        add("HUD", "CPS", true);
        add("HUD", "Potions", true);
        add("HUD", "ModuleList", true);
        add("HUD", "Inventory", false);
        add("HUD", "Radar", true, s("Range", 32, 8, 64), s("Size", 60, 40, 100));
        add("World", "ChinaHat", true, s("Radius", .55F, .3F, 1F), s("Height", .3F, .1F, .8F));
        add("World", "TargetRing", true, s("Speed", 1, .3F, 3));
        add("World", "JumpCircle", true, s("Radius", 1.5F, .5F, 4));
        add("World", "Trail", true, s("Length", 25, 5, 60));
        add("World", "BlockOutline", true, s("Width", 3, 1, 6));
        add("World", "HitParticles", true, s("Count", 10, 2, 40));
        add("Other", "Fullbright", false);
        add("Other", "AutoSprint", true);
        add("Utility", "ChestStealer", false, s("Delay", 120, 50, 500));
        add("Other", "Zoom", true, s("Power", 4, 2, 10));
        add("Other", "Crosshair", true, s("Size", 4, 2, 10), s("Gap", 2, 0, 6));
        add("Other", "LowHP", true, s("Health", 6, 2, 14));
        add("Other", "Theme", true, s("Red", 170, 0, 255), s("Green", 85, 0, 255), s("Blue", 255, 0, 255),
            s("Rainbow", 0, 0, 1), s("Opacity", 150, 40, 230), s("Rounding", 4, 0, 8));
    }

    static final KeyBinding KEY = new KeyBinding("DobryVisuals Remaster menu", Keyboard.KEY_RSHIFT, "DobryVisuals");
    static final List<Long> clicks = new ArrayList<>();
    static final LinkedList<Vec3d> trail = new LinkedList<>();
    static final List<double[]> jumps = new ArrayList<>();
    static EntityLivingBase target;
    static long targetTime, charkaEnd, gappleEnd, pearlEnd;
    static long nextStealAt;
    static float oldGamma = 1F;
    static boolean gammaCaptured;
    static String profile = "default";
    static boolean waitingForBind;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent e) {
        cfg = new Configuration(e.getSuggestedConfigurationFile());
        for (Module m : MODULES.values()) {
            m.on = cfg.get(m.name, "on", m.on).getBoolean();
            m.bind = cfg.get(m.name, "bind", 0).getInt();
            for (Setting s : m.settings)
                s.value = (float) cfg.get(m.name, s.name, (double) s.value).getDouble();
        }
        Hud.load();
        cfg.save();
    }

    static void save() {
        for (Module m : MODULES.values()) {
            cfg.get(m.name, "on", true).set(m.on);
            cfg.get(m.name, "bind", 0).set(m.bind);
            for (Setting s : m.settings) cfg.get(m.name, s.name, 0D).set((double) s.value);
        }
        cfg.save();
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent e) {
        ClientRegistry.registerKeyBinding(KEY);
        MinecraftForge.EVENT_BUS.register(this);
    }

    @SubscribeEvent
    public void onKey(InputEvent.KeyInputEvent e) {
        if (KEY.isPressed()) Minecraft.getMinecraft().displayGuiScreen(new Menu());
        if (Keyboard.getEventKeyState() && Keyboard.getEventKey() != Keyboard.KEY_NONE
                && Minecraft.getMinecraft().currentScreen == null) {
            int pressed = Keyboard.getEventKey();
            for (Module module : MODULES.values())
                if (module.bind == pressed) module.on = !module.on;
            save();
        }
    }

    @SubscribeEvent
    public void onClick(MouseEvent e) {
        if (e.getButton() == 0 && e.isButtonstate()) clicks.add(System.currentTimeMillis());
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (e.phase != TickEvent.Phase.END || mc.player == null || mc.world == null) return;
        if (on("Fullbright")) {
            if (!gammaCaptured) { oldGamma = mc.gameSettings.gammaSetting; gammaCaptured = true; }
            mc.gameSettings.gammaSetting = 100F;
        } else if (gammaCaptured) {
            mc.gameSettings.gammaSetting = oldGamma;
            gammaCaptured = false;
        }
        if (on("AutoSprint") && mc.player.movementInput.moveForward >= .8F && !mc.player.isSneaking()
                && !mc.player.collidedHorizontally && !mc.player.isHandActive()
                && mc.player.getFoodStats().getFoodLevel() > 6)
            mc.player.setSprinting(true);

        double dx = mc.player.posX - mc.player.prevPosX, dz = mc.player.posZ - mc.player.prevPosZ;
        if (on("Trail") && dx * dx + dz * dz > .001)
            trail.add(new Vec3d(mc.player.posX, mc.player.posY, mc.player.posZ));
        else if (!trail.isEmpty()) trail.removeFirst();
        while (trail.size() > (int) m("Trail").get(0)) trail.removeFirst();

        if (on("ChestStealer") && mc.currentScreen instanceof net.minecraft.client.gui.inventory.GuiChest
                && mc.player.openContainer instanceof net.minecraft.inventory.ContainerChest
                && System.currentTimeMillis() >= nextStealAt) {
            net.minecraft.inventory.ContainerChest chest =
                (net.minecraft.inventory.ContainerChest) mc.player.openContainer;
            int chestSlots = chest.getLowerChestInventory().getSizeInventory();
            for (int i = 0; i < chestSlots; i++) {
                net.minecraft.inventory.Slot slot = chest.getSlot(i);
                if (slot != null && slot.getHasStack()) {
                    mc.playerController.windowClick(chest.windowId, slot.slotNumber, 0,
                        net.minecraft.inventory.ClickType.QUICK_MOVE, mc.player);
                    break;
                }
            }
            nextStealAt = System.currentTimeMillis() + (long) m("ChestStealer").get(0);
        }
        Hud.tick(mc);
    }

    @SubscribeEvent
    public void onFov(EntityViewRenderEvent.FOVModifier e) {
        if (on("Zoom") && Minecraft.getMinecraft().currentScreen == null && Keyboard.isKeyDown(Keyboard.KEY_V))
            e.setFOV(e.getFOV() / m("Zoom").get(0));
    }

    @SubscribeEvent
    public void onCrosshair(RenderGameOverlayEvent.Pre e) {
        if (!on("Crosshair") || e.getType() != RenderGameOverlayEvent.ElementType.CROSSHAIRS) return;
        e.setCanceled(true);
        int x = e.getResolution().getScaledWidth() / 2, y = e.getResolution().getScaledHeight() / 2;
        int l = (int) m("Crosshair").get(0), g = (int) m("Crosshair").get(1), c = Gfx.accent();
        Gui.drawRect(x - g - l, y, x - g, y + 1, c);
        Gui.drawRect(x + g + 1, y, x + g + l + 1, y + 1, c);
        Gui.drawRect(x, y - g - l, x + 1, y - g, c);
        Gui.drawRect(x, y + g + 1, x + 1, y + g + l + 1, c);
    }

    @SubscribeEvent
    public void onAttack(AttackEntityEvent e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (e.getEntityPlayer() != mc.player || !(e.getTarget() instanceof EntityLivingBase)) return;
        target = (EntityLivingBase) e.getTarget();
        targetTime = System.currentTimeMillis();
        if (on("HitParticles")) for (int i = 0; i < (int) m("HitParticles").get(0); i++)
            mc.world.spawnParticle(EnumParticleTypes.CRIT_MAGIC, target.posX + Math.random() - .5,
                target.posY + Math.random() * 1.8, target.posZ + Math.random() - .5, 0, .1, 0);
    }

    @SubscribeEvent
    public void onJump(LivingEvent.LivingJumpEvent e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (on("JumpCircle") && e.getEntity() == mc.player)
            jumps.add(new double[]{mc.player.posX, mc.player.posY, mc.player.posZ, System.currentTimeMillis()});
    }

    @SubscribeEvent
    public void onEat(LivingEntityUseItemEvent.Finish e) {
        if (e.getEntity() != Minecraft.getMinecraft().player) return;
        ItemStack item = e.getItem();
        if (item.getItem() != Items.GOLDEN_APPLE) return;
        long now = System.currentTimeMillis();
        if (item.getMetadata() == 1) charkaEnd = now + (long) (m("Cooldowns").get(0) * 1000);
        else gappleEnd = now + (long) (m("Cooldowns").get(1) * 1000);
    }

    @SubscribeEvent
    public void onUse(PlayerInteractEvent.RightClickItem e) {
        long now = System.currentTimeMillis();
        if (e.getEntityPlayer() == Minecraft.getMinecraft().player
                && e.getItemStack().getItem() == Items.ENDER_PEARL && now > pearlEnd)
            pearlEnd = now + (long) (m("Cooldowns").get(2) * 1000);
    }

    static java.io.File profileFile(String name) {
        String safe = name.replaceAll("[^a-zA-Z0-9_-]", "_");
        java.io.File dir = new java.io.File(Minecraft.getMinecraft().gameDir, "config/dobryvisuals/profiles");
        if (!dir.exists()) dir.mkdirs();
        return new java.io.File(dir, safe + ".properties");
    }

    static void saveProfile(String name) {
        java.util.Properties p = new java.util.Properties();
        for (Module m : MODULES.values()) {
            p.setProperty(m.name + ".enabled", Boolean.toString(m.on));
            p.setProperty(m.name + ".bind", Integer.toString(m.bind));
            for (Setting s : m.settings) p.setProperty(m.name + "." + s.name, Float.toString(s.value));
        }
        try (java.io.FileOutputStream out = new java.io.FileOutputStream(profileFile(name))) {
            p.store(out, "DobryVisuals 1.0.4 profile");
            profile = name;
        } catch (java.io.IOException ex) { ex.printStackTrace(); }
        save();
    }

    static void loadProfile(String name) {
        java.util.Properties p = new java.util.Properties();
        java.io.File f = profileFile(name);
        if (!f.isFile()) { saveProfile(name); return; }
        try (java.io.FileInputStream in = new java.io.FileInputStream(f)) {
            p.load(in);
            for (Module m : MODULES.values()) {
                m.on = Boolean.parseBoolean(p.getProperty(m.name + ".enabled", Boolean.toString(m.on)));
                m.bind = Integer.parseInt(p.getProperty(m.name + ".bind", Integer.toString(m.bind)));
                for (Setting s : m.settings) {
                    try {
                        s.value = Math.max(s.min, Math.min(s.max,
                            Float.parseFloat(p.getProperty(m.name + "." + s.name, Float.toString(s.value)))));
                    } catch (NumberFormatException ignored) { }
                }
            }
            profile = name;
            save();
        } catch (java.io.IOException ex) { ex.printStackTrace(); }
    }
}
