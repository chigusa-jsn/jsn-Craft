package com.chigusa.jsncraft.compat.jei;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * JEI に出す、jsn-Craft の作業台のレシピ（どの作業台でも同じ形）。
 * inputs：材料の枠ごとの候補（タグなら複数）、outputs：できる物、notes：下に書く説明（必要なレベルなど）
 */
public record SimpleRecipe(List<List<ItemStack>> inputs, List<ItemStack> outputs, List<Component> notes) {

    public static Builder of() {
        return new Builder();
    }

    public static final class Builder {
        private final List<List<ItemStack>> in = new ArrayList<>();
        private final List<ItemStack> out = new ArrayList<>();
        private final List<Component> notes = new ArrayList<>();

        public Builder in(List<ItemStack> choices) {
            if (!choices.isEmpty()) in.add(choices);
            return this;
        }

        public Builder in(ItemStack s) {
            if (!s.isEmpty()) in.add(List.of(s));
            return this;
        }

        public Builder out(ItemStack s) {
            if (!s.isEmpty()) out.add(s);
            return this;
        }

        public Builder note(String text) {
            if (text != null && !text.isEmpty()) notes.add(Component.literal(text));
            return this;
        }

        /** 材料もできる物もそろっているときだけ（Modが無いなどで空なら null） */
        public SimpleRecipe build() {
            if (in.isEmpty() || out.isEmpty()) return null;
            return new SimpleRecipe(List.copyOf(in), List.copyOf(out), List.copyOf(notes));
        }
    }
}
