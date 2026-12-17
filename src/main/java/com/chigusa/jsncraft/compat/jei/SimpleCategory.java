package com.chigusa.jsncraft.compat.jei;

import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * どの作業台でも使う、JEI の表示の形：左に材料（4列まで）、矢印、右にできる物。下に説明の文。
 */
public class SimpleCategory implements IRecipeCategory<SimpleRecipe> {
    public static final int W = 170;
    private static final int COLS = 4, LINE = 10;

    private final RecipeType<SimpleRecipe> type;
    private final Component title;
    private final IDrawable icon, slot, arrow, blank;
    private final int rows, lines, height;

    /** rows：材料の段の数（最大）、lines：説明の行の数（最大） */
    public SimpleCategory(IGuiHelper gui, RecipeType<SimpleRecipe> type, String title, ItemStack icon, int rows, int lines) {
        this.type = type;
        this.title = Component.literal(title);
        this.icon = gui.createDrawableIngredient(VanillaTypes.ITEM_STACK, icon);
        this.slot = gui.getSlotDrawable();
        this.arrow = gui.getRecipeArrow();
        this.rows = Math.max(1, rows);
        this.lines = lines;
        this.height = this.rows * 18 + 2 + (lines > 0 ? 3 + lines * LINE : 0);
        this.blank = gui.createBlankDrawable(W, height);
    }

    @Override
    public RecipeType<SimpleRecipe> getRecipeType() {
        return type;
    }

    @Override
    public Component getTitle() {
        return title;
    }

    /** 古い JEI はこれを呼ぶので、空の背景を返しておく（新しい JEI では使われない） */
    @SuppressWarnings({"deprecation", "removal"})
    public IDrawable getBackground() {
        return blank;
    }

    @Override
    public int getWidth() {
        return W;
    }

    @Override
    public int getHeight() {
        return height;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    private int top(int n) {
        int used = Math.max(1, (n + COLS - 1) / COLS);
        return 1 + (rows - Math.min(used, rows)) * 9;   // 段が少ないときは真ん中に
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder b, SimpleRecipe r, IFocusGroup focuses) {
        int n = Math.min(r.inputs().size(), rows * COLS);
        int y0 = top(n);
        for (int i = 0; i < n; i++) {
            b.addSlot(RecipeIngredientRole.INPUT, 1 + (i % COLS) * 18, y0 + (i / COLS) * 18)
                    .setBackground(slot, -1, -1)
                    .addItemStacks(r.inputs().get(i));
        }
        int m = Math.min(r.outputs().size(), 3);
        int oy = top(1);
        for (int i = 0; i < m; i++) {
            b.addSlot(RecipeIngredientRole.OUTPUT, 107 + i * 20, oy)
                    .setBackground(slot, -1, -1)
                    .addItemStack(r.outputs().get(i));
        }
    }

    @Override
    public void draw(SimpleRecipe r, IRecipeSlotsView view, GuiGraphics g, double mx, double my) {
        arrow.draw(g, 77, top(1));
        Font font = Minecraft.getInstance().font;
        List<Component> notes = r.notes();
        int y = rows * 18 + 5;
        for (int i = 0; i < Math.min(notes.size(), lines); i++) {
            g.drawString(font, notes.get(i), 1, y + i * LINE, 0xFF404040, false);
        }
    }
}
