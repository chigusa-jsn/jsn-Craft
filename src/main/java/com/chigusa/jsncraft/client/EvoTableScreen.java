package com.chigusa.jsncraft.client;

import com.chigusa.jsncraft.JsnCraft;
import com.chigusa.jsncraft.combat.Affinity;
import com.chigusa.jsncraft.magic.MageSpells.Elem;
import com.chigusa.jsncraft.weapon.evo.EvoEffects;
import com.chigusa.jsncraft.weapon.evo.EvoTable;
import com.chigusa.jsncraft.weapon.evo.EvoTableMenu;
import com.chigusa.jsncraft.weapon.evo.EvoTree;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

import java.util.ArrayList;
import java.util.List;

/** 進化台の画面：左上に武器、下に鉱石と素材。右に進める先（作ったことのないものは「？？？」） */
public class EvoTableScreen extends AbstractContainerScreen<EvoTableMenu> {
    private static final int LX = 40, LY = 18, LW = 236, ROW = 22, ROWS = 3;
    private Button go;
    private EvoTree.Choices choices = new EvoTree.Choices(List.of(), false);
    private ItemStack last = ItemStack.EMPTY;
    private int scroll, selected = -1;

    public EvoTableScreen(EvoTableMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        imageWidth = 280;
        imageHeight = 222;
        inventoryLabelX = 59;
        inventoryLabelY = 129;
    }

    @Override
    protected void init() {
        super.init();
        go = addRenderableWidget(Button.builder(Component.literal("進化する"), b -> click())
                .bounds(leftPos + 168, topPos + 90, 100, 20).build());
    }

    private void click() {
        if (selected < 0 || minecraft == null || minecraft.gameMode == null) return;
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, selected);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        ItemStack w = menu.weapon();
        if (!ItemStack.isSameItem(w, last)) {
            last = w.copy();
            choices = EvoTree.choices(w, net.minecraft.client.Minecraft.getInstance().player);
            selected = choices.list().size() == 1 ? 0 : -1;
            scroll = 0;
        }
        EvoTree.Node n = sel();
        go.active = n != null && EvoTable.enough(menu.materials(), n, choices.migrate());
        go.setMessage(Component.literal(choices.migrate() ? "乗り換える" : "進化する"));
    }

    private EvoTree.Node sel() {
        return selected >= 0 && selected < choices.list().size() ? choices.list().get(selected) : null;
    }

    /** 名前が見えるか：作ったことがある、または必要な属性の素材が欄にそろっている */
    private boolean visible(int i) {
        if (menu.known(i)) return true;
        EvoTree.Node n = choices.list().get(i);
        return !choices.migrate() && EvoTable.enough(menu.materials(), n, false);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        double x = mx - leftPos - LX, y = my - topPos - LY;
        if (x >= 0 && x < LW && y >= 0 && y < ROW * ROWS) {
            int i = scroll + (int) (y / ROW);
            if (i < choices.list().size()) {
                selected = i;
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        int n = choices.list().size();
        if (n > ROWS) {
            scroll = Math.max(0, Math.min(n - ROWS, scroll - (int) Math.signum(sy)));
            return true;
        }
        return super.mouseScrolled(mx, my, sx, sy);
    }

    private static int elemColor(Elem e) {
        return switch (e) {
            case FIRE -> 0xFFFF7040;
            case LIGHT -> 0xFFFFF0A0;
            case EARTH -> 0xFFD0A060;
            case DARK -> 0xFFB080F0;
            case WATER -> 0xFF60B0FF;
            case ICE -> 0xFFC0F0FF;
            case WIND -> 0xFF70E0B0;
            case THUNDER -> 0xFFFFE040;
            default -> 0xFFC0C0C8;
        };
    }

    private static String tag(EvoTree.Node n) {
        String k = switch (n.kind()) {
            case MU -> "無";
            case KIWAMI -> "極";
            case ELEM -> Affinity.name(n.elem());
            default -> "";
        };
        return n.style() + (k.isEmpty() ? "" : "・" + k);
    }

    private static Item item(EvoTree.Node n) {
        return BuiltInRegistries.ITEM.get(JsnCraft.id(n.id()));
    }

    @Override
    protected void renderBg(GuiGraphics g, float pt, int mx, int my) {
        int x = leftPos, y = topPos;
        g.fill(x, y, x + imageWidth, y + imageHeight, 0xFF20160E);
        g.fill(x + 2, y + 2, x + imageWidth - 2, y + imageHeight - 2, 0xFF8A6A48);
        g.fill(x + 4, y + 4, x + imageWidth - 4, y + 124, 0xFF2E2218);
        g.fill(x + LX - 1, y + LY - 1, x + LX + LW + 1, y + LY + ROW * ROWS + 1, 0xFF140E08);
        List<EvoTree.Node> list = choices.list();
        for (int r = 0; r < ROWS; r++) {
            int i = scroll + r;
            if (i >= list.size()) break;
            int ry = y + LY + r * ROW;
            boolean hover = mx >= x + LX && mx < x + LX + LW && my >= ry && my < ry + ROW;
            int c = i == selected ? 0xFF6A4A28 : hover ? 0xFF3E2E1C : (r % 2 == 0 ? 0xFF261C12 : 0xFF20180F);
            g.fill(x + LX, ry, x + LX + LW, ry + ROW, c);
            g.fill(x + LX, ry, x + LX + 2, ry + ROW, elemColor(list.get(i).elem()));
            if (visible(i)) g.renderItem(new ItemStack(item(list.get(i))), x + LX + 4, ry + 3);
            else {
                g.fill(x + LX + 4, ry + 3, x + LX + 20, ry + 19, 0xFF3A3A3A);
                g.drawCenteredString(font, "?", x + LX + 12, ry + 7, 0xFFAAAAAA);
            }
            if (!choices.migrate()) {   // 必要なものを絵で（そろっていれば緑の枠、足りなければ赤の枠）
                List<EvoTree.Need> needs = list.get(i).needs();
                for (int k = 0; k < needs.size(); k++) {
                    EvoTree.Need nd = needs.get(k);
                    Item it = nd.resolve();
                    int have = EvoTable.count(menu.materials(), it);
                    int ix = x + LX + LW - 6 - 19 * (needs.size() - k), iy = ry + 2;
                    g.fill(ix - 1, iy - 1, ix + 17, iy + 17, have >= nd.count() ? 0xFF40A040 : 0xFFB03030);
                    g.fill(ix, iy, ix + 16, iy + 16, 0xFF1A140C);
                    if (it != Items.AIR) {
                        ItemStack show = new ItemStack(it);
                        g.renderItem(show, ix, iy);
                        g.renderItemDecorations(font, show, ix, iy, (have >= nd.count() ? "§a" : "§c") + nd.count());
                    }
                }
            }
        }
        if (list.size() > ROWS) {
            int h = ROW * ROWS, bar = Math.max(8, h * ROWS / list.size());
            int by = (h - bar) * scroll / Math.max(1, list.size() - ROWS);
            g.fill(x + LX + LW - 2, y + LY + by, x + LX + LW, y + LY + by + bar, 0xFFE0C090);
        }
        for (Slot s : menu.slots) {
            int c = s.index == 0 ? 0xFFE0B060 : s.index <= 8 ? 0xFF806040 : 0xFF3A3A42;
            g.fill(x + s.x - 1, y + s.y - 1, x + s.x + 17, y + s.y + 17, c);
            g.fill(x + s.x, y + s.y, x + s.x + 16, y + s.y + 16, 0xFF8B8B8B);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        g.drawString(font, title, 8, 6, 0xFFF0E0C8, false);
        g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0xFF2A2A2A, false);
        g.drawString(font, "§7武器", 12, 16, 0xFFFFFF, false);
        g.drawString(font, "§7鉱石と素材（どの欄でもOK）", 12, 81, 0xFFFFFF, false);
        List<EvoTree.Node> list = choices.list();
        if (list.isEmpty()) {
            String s = menu.weapon().isEmpty() ? "§7左上に武器を置いてね" : "§7この武器はここでは進化できない";
            g.drawString(font, s, LX + 4, LY + 6, 0xFFFFFF, false);
        }
        for (int r = 0; r < ROWS; r++) {
            int i = scroll + r;
            if (i >= list.size()) break;
            EvoTree.Node n = list.get(i);
            int ry = LY + r * ROW;
            boolean vis = visible(i);
            String name = vis ? n.name() : "？？？";
            g.drawString(font, name, LX + 24, ry + 3, vis ? 0xFFFFF0D8 : 0xFF9A9A9A, false);
            g.drawString(font, tag(n), LX + 24, ry + 12, elemColor(n.elem()), false);
            if (choices.migrate()) {
                String f = "§a無料で乗り換え";
                g.drawString(font, f, LX + LW - 6 - font.width(f), ry + 7, 0xFFFFFF, false);
            }
        }
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        renderTooltip(g, mx, my);
        // 行にマウスをのせると、くわしく
        double x = mx - leftPos - LX, y = my - topPos - LY;
        if (x >= 0 && x < LW && y >= 0 && y < ROW * ROWS) {
            int i = scroll + (int) (y / ROW);
            if (i < choices.list().size()) {
                EvoTree.Node n = choices.list().get(i);
                List<Component> lines = new ArrayList<>();
                boolean vis = visible(i);
                lines.add(Component.literal(vis ? n.name() : "？？？"));
                lines.add(Component.literal("§7" + n.tier() + "段目・" + tag(n)));
                if (vis) {
                    lines.add(Component.literal("§9" + com.chigusa.jsncraft.weapon.evo.EvoItem.stats(n)));
                    if (n.crit() > 0) lines.add(Component.literal("§9会心率 +" + Math.round(n.crit() * 100) + "%"));
                    String eff = EvoEffects.describe(n);
                    if (eff != null) lines.add(Component.literal("§6" + (n.w() == EvoTree.W.SHIELD ? "防いだとき→" : "") + eff));
                } else {
                    lines.add(Component.literal("§8まだ作ったことがない" + n.w().label));
                    lines.add(Component.literal("§8素材をそろえて置くと、名前が見える"));
                }
                if (!choices.migrate()) for (EvoTree.Need nd : n.needs()) {
                    Item it = nd.resolve();
                    int have = EvoTable.count(menu.materials(), it);
                    lines.add(Component.literal((have >= nd.count() ? "§a" : "§c") + (it == Items.AIR ? "（なし）" : it.getDescription().getString())
                            + " " + have + "/" + nd.count()));
                }
                g.renderComponentTooltip(font, lines, mx, my);
            }
        }
    }

    @EventBusSubscriber(modid = JsnCraft.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Setup {
        @SubscribeEvent
        public static void onScreens(RegisterMenuScreensEvent event) {
            event.register(EvoTable.MENU.get(), EvoTableScreen::new);
        }
    }
}
