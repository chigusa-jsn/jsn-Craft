package com.chigusa.jsncraft.weapon.evo;

import com.chigusa.jsncraft.combat.Affinity;
import com.chigusa.jsncraft.magic.MageSpells.Elem;
import com.chigusa.jsncraft.stat.ModAttributes;
import com.chigusa.jsncraft.weapon.GauntletItem;
import com.google.common.collect.Multimap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import top.theillusivec4.curios.api.SlotContext;

import java.util.List;

/** 分岐ツリーの籠手（拳闘士）。剛は重い鉄拳（パンチと守り）、迅は軽い手甲（会心）。素手で殴ると属性の効果が出る */
public class EvoGauntletItem extends GauntletItem implements Affinity.Elemental, EvoItem {
    private final EvoTree.Node node;

    public EvoGauntletItem(EvoTree.Node n) {
        super(spec(n));
        this.node = n;
    }

    public static Spec spec(EvoTree.Node n) {
        int t = n.tier();
        float punch = new float[]{0, 2F, 3F, 4.5F, 6F, 7F, 8F, 10.5F}[t];
        double armor = new int[]{0, 0, 1, 2, 3, 3, 3, 4}[t];
        if (n.gou()) { punch += 1F; armor += 1; } else punch -= 0.5F;
        if (n.kind() == EvoTree.Kind.MU && t >= 5) punch -= 0.75F;
        if (n.kind() == EvoTree.Kind.KIWAMI) punch += 1F;
        int uses = new int[]{0, 300, 600, 1600, 2100, 2400, 2600, 3200}[t];
        return new Spec(t, n.id(), n.name(), uses, punch, n.skill(), armor, n.rarity(), t >= 4);
    }

    @Override
    public EvoTree.Node node() {
        return node;
    }

    @Override
    public Elem element(ItemStack stack) {
        return node.elem();
    }

    @Override
    public Multimap<Holder<Attribute>, AttributeModifier> getAttributeModifiers(SlotContext slotContext, ResourceLocation id, ItemStack stack) {
        Multimap<Holder<Attribute>, AttributeModifier> map = super.getAttributeModifiers(slotContext, id, stack);
        if (node.crit() > 0)
            map.put(ModAttributes.CRIT_CHANCE, new AttributeModifier(ResourceLocation.fromNamespaceAndPath(id.getNamespace(), id.getPath() + "/crit"),
                    node.crit(), AttributeModifier.Operation.ADD_VALUE));
        return map;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
        Spec sp = spec();
        lines.add(EvoItem.head("拳闘士の籠手", node));
        lines.add(Component.literal("キュリオスの「籠手」の枠につける").withStyle(ChatFormatting.GRAY));
        lines.add(Component.literal("素手のパンチ +" + sp.punch() + "・スキルのダメージ +" + Math.round(sp.skill() * 100) + "%"
                + (sp.armor() > 0 ? "・防御力 +" + (int) sp.armor() : "")).withStyle(ChatFormatting.BLUE));
        if (node.crit() > 0) lines.add(Component.literal("会心率 +" + Math.round(node.crit() * 100) + "%").withStyle(ChatFormatting.BLUE));
        String eff = EvoEffects.describe(node);
        EvoItem.tail(node, lines, eff == null ? null : eff + "（素手で殴ったとき）");
    }
}
