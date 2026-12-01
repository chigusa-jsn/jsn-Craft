package com.chigusa.jsncraft.house;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;

import java.util.List;

/** 家キット：どの家かはアイテムのデータ（jsn_house）に入っている */
public class HouseKitItem extends Item {
    public HouseKitItem(Properties p) {
        super(p);
    }

    private static CompoundTag tag(ItemStack s) {
        return s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getCompound("jsn_house");
    }

    public static String id(ItemStack s) {
        return tag(s).getString("id");
    }

    public static void set(ItemStack s, String id, String name) {
        CustomData.update(DataComponents.CUSTOM_DATA, s, root -> {
            CompoundTag t = new CompoundTag();
            t.putString("id", id);
            t.putString("name", name);
            root.put("jsn_house", t);
        });
    }

    @Override
    public Component getName(ItemStack s) {
        String n = tag(s).getString("name");
        return Component.literal(n.isEmpty() ? "家キット" : "家キット：" + n);
    }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.literal("§7建てたい場所の地面を右クリック → 完成予想の枠が出る"));
        tip.add(Component.literal("§7同じ場所をもう一度右クリックで、家が建つ"));
        tip.add(Component.literal("§8正面（ドア）は自分のほうを向くよ"));
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        if (ctx.getPlayer() instanceof ServerPlayer p) Houses.use(p, ctx.getItemInHand(), ctx.getClickedPos());
        return InteractionResult.sidedSuccess(ctx.getLevel().isClientSide);
    }
}
