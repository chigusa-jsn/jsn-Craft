package com.chigusa.jsncraft.compat.jei;

import com.chigusa.jsncraft.weapon.evo.EvoTree;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * JEI に出す進化台のレシピ。from / to は、自分が作ったことがあるとき（またははじまりの武器）だけ入る。
 * 作ったことがなければ空で、画面には「？？？」と出す。
 */
public record EvoRecipe(EvoTree.Node node, ItemStack from, String fromName, List<List<ItemStack>> materials, ItemStack to) {}
