package com.chigusa.jsncraft.network;

import com.chigusa.jsncraft.JsnCraft;
import com.chigusa.jsncraft.cooking.CookingManager;
import com.chigusa.jsncraft.cooking.CookingRecipe;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** サーバー → クライアント：調理台のレシピ一覧（画面に「何ができるか」を出すため）。番号はサーバーと同じ順。 */
public record CookingRecipesPayload(boolean brewing, List<Entry> recipes) implements CustomPacketPayload {

    public record Entry(ItemStack result, int level, List<String> ingredients) {
        public static final StreamCodec<RegistryFriendlyByteBuf, Entry> STREAM_CODEC = StreamCodec.composite(
                ItemStack.OPTIONAL_STREAM_CODEC, Entry::result,
                ByteBufCodecs.VAR_INT, Entry::level,
                ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), Entry::ingredients,
                Entry::new);
    }

    public static final Type<CookingRecipesPayload> TYPE = new Type<>(JsnCraft.id("cooking_recipes"));
    public static final StreamCodec<RegistryFriendlyByteBuf, CookingRecipesPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, CookingRecipesPayload::brewing,
            Entry.STREAM_CODEC.apply(ByteBufCodecs.list()), CookingRecipesPayload::recipes,
            CookingRecipesPayload::new);

    public static CookingRecipesPayload client = new CookingRecipesPayload(false, List.of());

    public static CookingRecipesPayload create() {
        return create(false);
    }

    public static CookingRecipesPayload create(boolean brewing) {
        List<Entry> list = new ArrayList<>();
        for (var e : (brewing ? CookingManager.BREWING : CookingManager.RECIPES).entries()) {
            CookingRecipe r = e.getValue();
            ItemStack shown = new ItemStack(BuiltInRegistries.ITEM.get(r.result()), r.count());
            // 効果（バフ）も見られるように、見本に書きこんでおく
            if (!r.buffs().isEmpty() || r.alcohol() > 0) com.chigusa.jsncraft.cooking.DishItem.write(shown, 0, r.buffs(), r.alcohol());
            list.add(new Entry(shown, r.level(), r.ingredients()));
        }
        return new CookingRecipesPayload(brewing, list);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
