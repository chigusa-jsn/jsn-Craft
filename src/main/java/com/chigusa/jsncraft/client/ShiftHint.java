package com.chigusa.jsncraft.client;

import com.chigusa.jsncraft.JsnCraft;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.GatherSkippedAttributeTooltipsEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/**
 * 装備のツールチップを短くする：
 * ・レア度の能力や職業武器の「持つと〜」は上に書いてあるので、下の「利き手に持ったとき」の同じ数字は出さない（Shift で全部）
 * ・魔紋の説明は Shift のときだけ（ふだんは名前だけ）
 */
@EventBusSubscriber(modid = JsnCraft.MODID, value = Dist.CLIENT)
public final class ShiftHint {
    /** このツールチップで Shift の案内が要るか（魔紋などが付けたとき true） */
    static boolean need;

    private static final String[] JOB_IDS = {"cards/luck","cards/skill","dagger/skill","job_axe/skill","job_bow/skill","job_sword/skill","katana/skill","rod_tier/luck","spear/skill","whip/skill"};

    @SubscribeEvent
    public static void onSkip(GatherSkippedAttributeTooltipsEvent e) {
        if (Screen.hasShiftDown()) return;
        boolean any = false;
        // 職業武器の「持つと〜」（説明文に書いてある分）
        if (e.getStack().getItem() instanceof com.chigusa.jsncraft.affix.UnidentifiedItem == false
                && com.chigusa.jsncraft.affix.Affixes.gearOf(e.getStack().getItem()) != null) {
            for (String p : JOB_IDS) e.skipId(JsnCraft.id(p));
            any = true;
        }
        // 能力は ItemAttributeModifierEvent で足しているので、上の一覧に無いぶんも名前で外す
        var d = com.chigusa.jsncraft.affix.Affixes.read(e.getStack());
        if (d != null && !d.unidentified()) {
            for (var group : net.minecraft.world.entity.EquipmentSlotGroup.values())
                for (int i = 0; i < d.affixes().size(); i++)
                    e.skipId(JsnCraft.id("affix/" + group.getSerializedName() + "_" + (i + 1) + "_" + d.affixes().get(i).id()));
            any = true;
        }
        if (any) need = true;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onTooltip(ItemTooltipEvent e) {
        if (need && !Screen.hasShiftDown()) e.getToolTip().add(Component.literal("Shift：くわしく").withStyle(ChatFormatting.DARK_GRAY));
        need = false;
    }

    private ShiftHint() {}
}
