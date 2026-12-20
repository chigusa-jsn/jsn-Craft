package com.chigusa.jsncraft.compat.jei;

import com.chigusa.jsncraft.JsnCraft;
import com.chigusa.jsncraft.combat.Affinity;
import com.chigusa.jsncraft.weapon.evo.EvoTable;
import com.chigusa.jsncraft.weapon.evo.EvoTree;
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

/** JEI の「進化台」：左に元の武器、まん中に素材（3列×2段）、右に進化先。まだ作ったことのない武器は「？？？」 */
public class EvoCategory implements IRecipeCategory<EvoRecipe> {
    public static final RecipeType<EvoRecipe> TYPE = RecipeType.create(JsnCraft.MODID, "evolution", EvoRecipe.class);
    private static final int W = 190, H = 60;
    private final IDrawable icon, slot, arrow, blank;

    public EvoCategory(IGuiHelper gui) {
        this.icon = gui.createDrawableIngredient(VanillaTypes.ITEM_STACK, new ItemStack(EvoTable.TABLE_ITEM.get()));
        this.slot = gui.getSlotDrawable();
        this.arrow = gui.getRecipeArrow();
        this.blank = gui.createBlankDrawable(W, H);
    }

    @Override
    public RecipeType<EvoRecipe> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.literal("進化台");
    }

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
        return H;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder b, EvoRecipe r, IFocusGroup focuses) {
        if (!r.from().isEmpty())
            b.addSlot(RecipeIngredientRole.INPUT, 2, 10).setBackground(slot, -1, -1).addItemStack(r.from());
        for (int i = 0; i < Math.min(8, r.materials().size()); i++)
            b.addSlot(RecipeIngredientRole.INPUT, 26 + (i % 4) * 18, 1 + (i / 4) * 18).setBackground(slot, -1, -1).addItemStacks(r.materials().get(i));
        if (!r.to().isEmpty())
            b.addSlot(RecipeIngredientRole.OUTPUT, 132, 10).setBackground(slot, -1, -1).addItemStack(r.to());
    }

    private static void unknownBox(GuiGraphics g, int x, int y) {
        g.fill(x - 1, y - 1, x + 17, y + 17, 0xFF8B8B8B);
        g.fill(x, y, x + 16, y + 16, 0xFF373737);
        Font f = Minecraft.getInstance().font;
        g.drawString(f, "？", x + 4, y + 4, 0xFFFFD040, false);
    }

    @Override
    public void draw(EvoRecipe r, IRecipeSlotsView view, GuiGraphics g, double mx, double my) {
        Font font = Minecraft.getInstance().font;
        if (r.from().isEmpty()) unknownBox(g, 2, 10);
        if (r.to().isEmpty()) unknownBox(g, 132, 10);
        arrow.draw(g, 102, 10);
        EvoTree.Node n = r.node();
        String kind = switch (n.kind()) {
            case MU -> "無";
            case KIWAMI -> n.w().magic() ? "極・星" : "極";
            case ELEM -> Affinity.name(n.elem());
            default -> "";
        };
        String head = n.w().label + "・" + n.tier() + "段目" + (n.style().isEmpty() ? "" : "・" + n.style()) + (kind.isEmpty() ? "" : "・" + kind);
        g.drawString(font, head, 1, 39, 0xFF404040, false);
        String name = r.to().isEmpty() ? "→ ？？？（まだ作ったことがない）" : "→ " + n.name();
        if (r.from().isEmpty()) name = "？？？ " + name;
        g.drawString(font, name, 1, 50, r.to().isEmpty() ? 0xFF7A5A20 : 0xFF2A6A2A, false);
    }
}
