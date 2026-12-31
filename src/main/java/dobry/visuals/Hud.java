
package dobry.visuals;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiChat;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import org.lwjgl.input.Mouse;
import java.text.SimpleDateFormat;
import java.util.*;

@Mod.EventBusSubscriber(modid = "dobryvisuals", value = Side.CLIENT)
public class Hud {
    static final double[][] POS = {{.01, .02}, {.01, .14}, {.01, .45}, {.01, .85}, {.68, .68},
        {.28, .65}, {.99, .95}, {.99, .02}, {.99, .72}, {.5, .72}, {.8, .02}};
    static final int[][] BOX = new int[11][4];
    static final List<String> info = new ArrayList<>(), list = new ArrayList<>();
    static float shownHp = 1;
    static int drag = -1, dragX, dragY;
    static boolean wasDown;

    static void load() {
        for (int i = 0; i < POS.length; i++) {
            POS[i][0] = DobryVisuals.cfg.get("pos", "x" + i, POS[i][0]).getDouble();
            POS[i][1] = DobryVisuals.cfg.get("pos", "y" + i, POS[i][1]).getDouble();
        }
    }

    static void tick(Minecraft mc) {
        info.clear();
        NetworkPlayerInfo p = mc.getConnection() == null ? null
            : mc.getConnection().getPlayerInfo(mc.player.getUniqueID());
        double dx = mc.player.posX - mc.player.prevPosX, dz = mc.player.posZ - mc.player.prevPosZ;
        info.add("FPS §f" + Minecraft.getDebugFPS() + (p == null ? "" : " §rPing §f" + p.getResponseTime()));
        info.add("XYZ §f" + (int) Math.floor(mc.player.posX) + " " + (int) Math.floor(mc.player.posY)
            + " " + (int) Math.floor(mc.player.posZ));
        info.add("BPS §f" + String.format("%.1f", Math.sqrt(dx * dx + dz * dz) * 20));
        info.add("Time §f" + new SimpleDateFormat("HH:mm").format(new Date()));

        list.clear();
        for (DobryVisuals.Module m : DobryVisuals.MODULES.values())
            if (m.on && !m.category.equals("HUD") && !m.name.equals("Theme")) list.add(m.name);
        list.sort((a, b) -> Gfx.width(b) - Gfx.width(a));
    }

    static int[] place(int id, int w, int h, ScaledResolution r) {
        int[] b = BOX[id];
        b[0] = (int) (POS[id][0] * Math.max(0, r.getScaledWidth() - w));
        b[1] = (int) (POS[id][1] * Math.max(0, r.getScaledHeight() - h));
        b[2] = w;
        b[3] = h;
        return b;
    }

    static void lines(int id, List<String> text, ScaledResolution r) {
        if (text.isEmpty()) return;
        int w = 0;
        for (String s : text) w = Math.max(w, Gfx.width(s) + 10);
        int[] b = place(id, w, text.size() * 10 + 6, r);
        Gfx.panel(b[0], b[1], b[2], b[3]);
        for (int i = 0; i < text.size(); i++)
            Gfx.text(text.get(i), b[0] + 5, b[1] + 4 + i * 10, Gfx.accent());
    }

    static void item(Minecraft mc, ItemStack s, int x, int y) {
        RenderHelper.enableGUIStandardItemLighting();
        mc.getRenderItem().renderItemAndEffectIntoGUI(s, x, y);
        RenderHelper.disableStandardItemLighting();
    }

    static void key(String n, KeyBinding k, int x, int y, int w) {
        Gfx.round(x, y, w, 18, DobryVisuals.m("Theme").get(5),
            k.isKeyDown() ? Gfx.accent() : 0x90101018);
        Gfx.text(n, x + (w - Gfx.width(n)) / 2, y + 5, 0xFFFFFF);
    }

    @SubscribeEvent
    public static void draw(RenderGameOverlayEvent.Post e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (e.getType() != RenderGameOverlayEvent.ElementType.ALL || mc.player == null
                || mc.gameSettings.showDebugInfo || mc.currentScreen instanceof Menu) return;
        ScaledResolution r = e.getResolution();
        boolean edit = mc.currentScreen instanceof GuiChat;
        long now = System.currentTimeMillis();
        for (int[] b : BOX) b[2] = 0;

        if (DobryVisuals.on("Watermark"))
            lines(0, Collections.singletonList("DobryVisuals §7Remaster §f" + mc.getSession().getUsername()), r);
        if (DobryVisuals.on("Info")) lines(1, info, r);

        if (DobryVisuals.on("Potions")) {
            List<String> text = new ArrayList<>();
            for (PotionEffect p : mc.player.getActivePotionEffects())
                text.add(I18n.format(p.getEffectName()) + " " + (p.getAmplifier() + 1)
                    + " §7" + Potion.getPotionDurationString(p, 1F));
            if (edit && text.isEmpty()) text.add("Potions");
            lines(2, text, r);
        }

        if (DobryVisuals.on("Armor")) {
            List<ItemStack> items = new ArrayList<>();
            for (int i = 3; i >= 0; i--) items.add(mc.player.inventory.armorInventory.get(i));
            items.add(mc.player.getHeldItemMainhand());
            items.removeIf(ItemStack::isEmpty);
            if (!items.isEmpty() || edit) {
                int[] b = place(3, Math.max(1, items.size()) * 26 + 4, 30, r);
                Gfx.panel(b[0], b[1], b[2], b[3]);
                int x = b[0] + 7;
                for (ItemStack s : items) {
                    item(mc, s, x, b[1] + 3);
                    if (s.isItemStackDamageable()) {
                        int left = s.getMaxDamage() - s.getItemDamage();
                        float part = (float) left / s.getMaxDamage();
                        String n = String.valueOf(left);
                        Gfx.text(n, x + 8 - Gfx.width(n) / 2, b[1] + 20,
                            part > .5F ? 0x55FF55 : part > .2F ? 0xFFFF55 : 0xFF5555);
                    }
                    x += 26;
                }
            }
        }

        if (DobryVisuals.on("TargetHUD")) {
            long life = (long) (DobryVisuals.m("TargetHUD").get(0) * 1000);
            EntityLivingBase t = DobryVisuals.target != null && now - DobryVisuals.targetTime < life
                && DobryVisuals.target.world == mc.world ? DobryVisuals.target : edit ? mc.player : null;
            if (t != null) {
                int[] b = place(4, 124, 38, r);
                int x = b[0], y = b[1];
                Gfx.panel(x, y, 124, 38);
                if (t instanceof AbstractClientPlayer) {
                    mc.getTextureManager().bindTexture(((AbstractClientPlayer) t).getLocationSkin());
                    GlStateManager.color(1, 1, 1, 1);
                    Gui.drawScaledCustomSizeModalRect(x + 5, y + 5, 8, 8, 8, 8, 28, 28, 64, 64);
                    Gui.drawScaledCustomSizeModalRect(x + 5, y + 5, 40, 8, 8, 8, 28, 28, 64, 64);
                }
                float part = Math.min(1, Math.max(0, t.getHealth() / t.getMaxHealth()));
                shownHp += (part - shownHp) * .08F;
                Gfx.text(mc.fontRenderer.trimStringToWidth(t.getName(), 80), x + 38, y + 6, 0xFFFFFF);
                Gfx.text(String.format("%.1f HP", t.getHealth() + t.getAbsorptionAmount()),
                    x + 38, y + 17, Gfx.accent());
                Gfx.round(x + 38, y + 29, 80, 4, 2, 0x60FFFFFF);
                if (shownHp > .03F) Gfx.round(x + 38, y + 29, 80 * shownHp, 4, 2, Gfx.accent());
            }
        }

        if (DobryVisuals.on("Cooldowns")) {
            long[] ends = {DobryVisuals.charkaEnd, DobryVisuals.gappleEnd, DobryVisuals.pearlEnd};
            String[] names = {"Charka", "Gapple", "Pearl"};
            List<String> text = new ArrayList<>();
            for (int i = 0; i < 3; i++)
                if (ends[i] > now) text.add(names[i] + " §f" + ((ends[i] - now + 999) / 1000) + "s");
            if (edit && text.isEmpty()) text.add("Cooldowns");
            lines(5, text, r);
        }

        if (DobryVisuals.on("Keys")) {
            int[] b = place(6, 58, 58, r);
            key("W", mc.gameSettings.keyBindForward, b[0] + 20, b[1], 18);
            key("A", mc.gameSettings.keyBindLeft, b[0], b[1] + 20, 18);
            key("S", mc.gameSettings.keyBindBack, b[0] + 20, b[1] + 20, 18);
            key("D", mc.gameSettings.keyBindRight, b[0] + 40, b[1] + 20, 18);
            key("SPACE", mc.gameSettings.keyBindJump, b[0], b[1] + 40, 58);
        }

        if (DobryVisuals.on("ModuleList") && !list.isEmpty()) {
            int w = Gfx.width(list.get(0)) + 8;
            int[] b = place(7, w, list.size() * 11, r);
            boolean right = POS[7][0] > .5;
            for (int i = 0; i < list.size(); i++) {
                String s = list.get(i);
                int x = right ? b[0] + w - Gfx.width(s) - 8 : b[0], y = b[1] + i * 11;
                Gfx.round(x, y, Gfx.width(s) + 8, 10, 3, 0x90101018);
                Gfx.text(s, x + 4, y + 1, Gfx.accent());
            }
        }

        if (DobryVisuals.on("CPS")) {
            DobryVisuals.clicks.removeIf(c -> now - c > 1000);
            lines(8, Collections.singletonList("CPS §f" + DobryVisuals.clicks.size()), r);
        }

        if (DobryVisuals.on("Inventory")) {
            int[] b = place(9, 168, 60, r);
            Gfx.panel(b[0], b[1], b[2], b[3]);
            for (int i = 9; i < 36; i++) {
                ItemStack s = mc.player.inventory.mainInventory.get(i);
                if (s.isEmpty()) continue;
                int x = b[0] + 4 + (i - 9) % 9 * 18, y = b[1] + 4 + (i - 9) / 9 * 18;
                item(mc, s, x, y);
                RenderHelper.enableGUIStandardItemLighting();
                mc.getRenderItem().renderItemOverlays(mc.fontRenderer, s, x, y);
                RenderHelper.disableStandardItemLighting();
            }
        }

        if (DobryVisuals.on("Radar")) {
            float range = DobryVisuals.m("Radar").get(0);
            int size = (int) DobryVisuals.m("Radar").get(1);
            int[] b = place(10, size, size, r);
            double cx = b[0] + size / 2.0, cy = b[1] + size / 2.0, yaw = Math.toRadians(mc.player.rotationYaw);
            Gfx.round(b[0], b[1], size, size, size / 2.0, 0x90101018);
            Gfx.round(cx - 2, cy - 2, 4, 4, 2, 0xFFFFFFFF);
            for (Entity en : mc.world.loadedEntityList) {
                if (en == mc.player || !(en instanceof EntityLivingBase) || en.isInvisible()) continue;
                double dx = en.posX - mc.player.posX, dz = en.posZ - mc.player.posZ;
                if (dx * dx + dz * dz > range * range) continue;
                double right = -dx * Math.cos(yaw) - dz * Math.sin(yaw);
                double front = -dx * Math.sin(yaw) + dz * Math.cos(yaw);
                double k = (size / 2.0 - 3) / range;
                Gfx.round(cx + right * k - 1.5, cy - front * k - 1.5, 3, 3, 1.5,
                    en instanceof EntityPlayer ? Gfx.accent() : 0xFFAAAAAA);
            }
        }

        if (DobryVisuals.on("LowHP") && mc.player.getHealth() <= DobryVisuals.m("LowHP").get(0)) {
            String s = "LOW HP";
            Gfx.text(s, (r.getScaledWidth() - Gfx.width(s)) / 2, r.getScaledHeight() / 2 - 24, 0xFF4444);
        }
    }

    @SubscribeEvent
    public static void chat(GuiScreenEvent.DrawScreenEvent.Post e) {
        if (!(e.getGui() instanceof GuiChat)) return;
        int mx = e.getMouseX(), my = e.getMouseY();
        boolean down = Mouse.isButtonDown(0);
        if (down && !wasDown)
            for (int i = 0; i < BOX.length; i++) {
                int[] b = BOX[i];
                if (b[2] > 0 && mx >= b[0] && mx <= b[0] + b[2] && my >= b[1] && my <= b[1] + b[3]) {
                    drag = i;
                    dragX = mx - b[0];
                    dragY = my - b[1];
                }
            }
        if (drag >= 0) {
            if (down) {
                POS[drag][0] = clamp((mx - dragX) / (double) Math.max(1, e.getGui().width - BOX[drag][2]));
                POS[drag][1] = clamp((my - dragY) / (double) Math.max(1, e.getGui().height - BOX[drag][3]));
            } else {
                DobryVisuals.cfg.get("pos", "x" + drag, 0D).set(POS[drag][0]);
                DobryVisuals.cfg.get("pos", "y" + drag, 0D).set(POS[drag][1]);
                DobryVisuals.cfg.save();
                drag = -1;
            }
        }
        wasDown = down;
    }

    static double clamp(double v) { return Math.max(0, Math.min(1, v)); }
}
