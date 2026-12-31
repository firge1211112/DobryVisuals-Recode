
package dobry.visuals;

import net.minecraft.client.gui.GuiScreen;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class Menu extends GuiScreen {
    private final String[] tabs = {"HUD", "World", "Other", "Utility"};
    private int tab = 0, scroll = 0, bindTarget = -1;
    private final int width = 420, height = 250;
    private int left, top;
    private boolean dragging;
    private int dragY;

    @Override
    public void initGui() {
        left = (width - this.width) / 2;
        top = (height - this.height) / 2;
        Keyboard.enableRepeatEvents(true);
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
        DobryVisuals.save();
    }

    private List<DobryVisuals.Module> visible() {
        List<DobryVisuals.Module> out = new ArrayList<>();
        for (DobryVisuals.Module m : DobryVisuals.MODULES.values())
            if (m.category.equals(tabs[tab])) out.add(m);
        return out;
    }

    @Override
    public void drawScreen(int mx, int my, float partialTicks) {
        drawDefaultBackground();
        Gfx.panel(left, top, width, height);
        Gfx.text("DOBRYVISUALS", left + 14, top + 12, 0xFFFFFFFF);
        Gfx.text("1.0.4", left + width - 48, top + 12, Gfx.accent());

        int tx = left + 12;
        for (int i = 0; i < tabs.length; i++) {
            int tw = 72;
            int color = i == tab ? Gfx.accent() : 0xFF777777;
            Gfx.round(tx, top + 34, tw - 5, 20, 4, i == tab ? 0x50303030 : 0x30202020);
            Gfx.text(tabs[i], tx + 10, top + 40, color);
            tx += tw;
        }

        List<DobryVisuals.Module> mods = visible();
        int startY = top + 64;
        int rowH = 32;
        int maxRows = 5;
        int maxScroll = Math.max(0, mods.size() - maxRows);
        scroll = Math.max(0, Math.min(scroll, maxScroll));

        for (int i = scroll; i < mods.size() && i < scroll + maxRows; i++) {
            DobryVisuals.Module m = mods.get(i);
            int y = startY + (i - scroll) * rowH;
            Gfx.round(left + 12, y, width - 24, 27, 4, 0x50101018);
            Gfx.text(m.name, left + 22, y + 8, 0xFFFFFFFF);
            Gfx.round(left + width - 65, y + 6, 42, 15, 5,
                m.on ? Gfx.accent() : 0xFF555555);
            Gfx.text(m.on ? "ON" : "OFF", left + width - 57, y + 9, 0xFFFFFFFF);
            String bind = m.bind == 0 ? "NONE" : Keyboard.getKeyName(m.bind);
            Gfx.text(bind, left + width - 112, y + 9, 0xFFAAAAAA);
            if (m.settings.length > 0)
                Gfx.text("SET", left + width - 155, y + 9, 0xFFAAAAAA);
        }

        Gfx.text("RSHIFT: close   MMB: bind   F6: save   F7: load",
            left + 12, top + height - 18, 0xFF888888);
        super.drawScreen(mx, my, partialTicks);
    }

    @Override
    protected void mouseClicked(int mx, int my, int button) throws IOException {
        if (my >= top + 34 && my <= top + 54 && mx >= left + 12 && mx <= left + 12 + 72 * 4) {
            tab = Math.min(3, (mx - left - 12) / 72);
            scroll = 0;
            return;
        }

        List<DobryVisuals.Module> mods = visible();
        int startY = top + 64;
        int rowH = 32;
        for (int i = scroll; i < mods.size() && i < scroll + 5; i++) {
            int y = startY + (i - scroll) * rowH;
            if (my >= y && my <= y + 27 && mx >= left + 12 && mx <= left + width - 12) {
                DobryVisuals.Module m = mods.get(i);
                if (button == 2) {
                    bindTarget = i;
                    DobryVisuals.waitingForBind = true;
                    return;
                }
                if (button == 0) {
                    if (mx > left + width - 70) m.on = !m.on;
                    else if (mx > left + width - 160 && m.settings.length > 0) {
                        for (DobryVisuals.Setting s : m.settings)
                            s.value = s.value >= s.max ? s.min : Math.min(s.max, s.value + (s.max - s.min) / 10F);
                    } else m.on = !m.on;
                    DobryVisuals.save();
                    return;
                }
            }
        }
        super.mouseClicked(mx, my, button);
    }

    @Override
    protected void mouseClickMove(int mx, int my, int button, long time) {
        super.mouseClickMove(mx, my, button, time);
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) scroll = Math.max(0, scroll + (wheel < 0 ? 1 : -1));
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (bindTarget >= 0) {
            DobryVisuals.Module m = visible().get(bindTarget);
            m.bind = keyCode == Keyboard.KEY_ESCAPE ? 0 : keyCode;
            bindTarget = -1;
            DobryVisuals.waitingForBind = false;
            DobryVisuals.save();
            return;
        }
        if (keyCode == Keyboard.KEY_F6) {
            DobryVisuals.saveProfile(DobryVisuals.profile);
            return;
        }
        if (keyCode == Keyboard.KEY_F7) {
            DobryVisuals.loadProfile(DobryVisuals.profile);
            return;
        }
        super.keyTyped(typedChar, keyCode);
    }

    @Override
    public boolean doesGuiPauseGame() { return false; }
}
