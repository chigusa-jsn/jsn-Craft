package com.chigusa.jsncraft.airship;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import org.jetbrains.annotations.Nullable;

/**
 * 飛空艇・潜水艦の画面：燃料の枠・アタッチメントの枠・荷物・仕舞うボタン・自動操縦。
 * data: 0 燃料（秒） / 1 持ち主か / 2 燃料の上限（秒）。ボタン：0 仕舞う / 1 前の地点 / 2 次の地点 / 3 出発・止める
 */
public class AirshipMenu extends AbstractContainerMenu {
    public static final int ATT_Y = 52;
    @Nullable private final Airship ship;
    private final Container container;
    private final ContainerData data;
    private final int tier, rows, entityId;
    private final boolean sub;
    /** 0 飛空艇 / 1 潜水艦 / 2 船 */
    private final int kind;

    public AirshipMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        this(id, inv, null, buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt());
    }

    public AirshipMenu(int id, Inventory inv, Airship ship) {
        this(id, inv, ship, ship.getId(), ship.tier(), ship.kind(), ship.cargoRows());
    }

    private AirshipMenu(int id, Inventory inv, @Nullable Airship ship, int entityId, int tier, int kind, int rows) {
        super(ModAirships.MENU.get(), id);
        this.ship = ship;
        this.entityId = entityId;
        this.tier = Math.max(1, Math.min(3, tier));
        this.kind = kind;
        this.sub = kind == 1;
        this.rows = Math.max(1, Math.min(4, rows));
        this.container = ship != null ? ship.items() : new SimpleContainer(Airship.SIZE_ALL);
        Player player = inv.player;
        this.data = ship == null ? new SimpleContainerData(3) : new ContainerData() {
            @Override
            public int get(int i) {
                return switch (i) {
                    case 0 -> ship.fuel() / 20;
                    case 1 -> ship.isOwner(player) ? 1 : 0;
                    case 2 -> ship.maxFuel() / 20;
                    default -> 0;
                };
            }

            @Override
            public void set(int i, int v) {
            }

            @Override
            public int getCount() {
                return 3;
            }
        };
        addSlot(new Slot(container, 0, 8, 20) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.getBurnTime(RecipeType.SMELTING) > 0;
            }
        });
        for (int i = 0; i < this.tier; i++) {
            final int me = Airship.ATTACH_START + i;
            addSlot(new Slot(container, me, 8 + i * 18, ATT_Y) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    if (!(stack.getItem() instanceof AttachmentItem ai) || !ai.kind().fits(AirshipMenu.this.kind, AirshipMenu.this.tier)) return false;
                    for (int j = 0; j < 3; j++) {
                        int idx = Airship.ATTACH_START + j;
                        if (idx == me) continue;
                        if (container.getItem(idx).getItem() instanceof AttachmentItem o && o.kind().group.equals(ai.kind().group)) return false;
                    }
                    return true;
                }

                @Override
                public int getMaxStackSize() {
                    return 1;
                }
            });
        }
        int cy = cargoY();
        for (int r = 0; r < this.rows; r++) for (int c = 0; c < 9; c++) addSlot(new Slot(container, 1 + c + r * 9, 8 + c * 18, cy + r * 18));
        int py = cy + this.rows * 18 + 14;
        for (int r = 0; r < 3; r++) for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c + r * 9 + 9, 8 + c * 18, py + r * 18));
        for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c, 8 + c * 18, py + 58));
        addDataSlots(data);
    }

    public int rows() { return rows; }
    /** 荷物の枠の上の端（飛空艇は自動操縦の行があるので下げる） */
    public int cargoY() { return kind != 0 ? 84 : 104; }
    public int tier() { return tier; }
    public boolean submarine() { return sub; }
    public boolean ship() { return kind == 2; }
    public int kind() { return kind; }
    public int entityId() { return entityId; }
    /** 燃料（秒） */
    public int fuelSeconds() { return data.get(0) & 0xFFFF; }
    public int maxFuelSeconds() { return Math.max(1, data.get(2) & 0xFFFF); }
    public boolean owner() { return data.get(1) != 0; }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (ship == null || !(player instanceof ServerPlayer sp) || !ship.isAlive()) return false;
        if (id == 0) {
            sp.closeContainer();
            return ship.packUp(sp);
        }
        if (id == 1) ship.autopilot(sp, -1);
        else if (id == 2) ship.autopilot(sp, 1);
        else if (id == 3) ship.autopilot(sp, 0);
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        int attEnd = 1 + tier;
        int mine = attEnd + rows * 9;
        if (index < mine) {
            if (!moveItemStackTo(stack, mine, slots.size(), true)) return ItemStack.EMPTY;
        } else {
            boolean fuel = stack.getBurnTime(RecipeType.SMELTING) > 0;
            boolean moved = false;
            if (stack.getItem() instanceof AttachmentItem) {
                for (int i = 1; i < attEnd && !moved; i++) {
                    Slot s = slots.get(i);
                    if (!s.hasItem() && s.mayPlace(stack)) {
                        s.set(stack.split(1));
                        moved = true;
                    }
                }
            }
            if (!moved && !(fuel && moveItemStackTo(stack, 0, 1, false)) && !moveItemStackTo(stack, attEnd, mine, false)) return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return ship == null || (ship.isAlive() && player.distanceToSqr(ship) < 100);
    }
}
