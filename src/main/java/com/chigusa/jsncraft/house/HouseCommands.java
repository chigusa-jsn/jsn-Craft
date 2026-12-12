package com.chigusa.jsncraft.house;

import java.util.HashMap;
import java.util.Map;
import com.chigusa.jsncraft.JsnCraft;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * /house list                         … 家の一覧
 * /house give プレイヤー ID            … 家キットを渡す
 * /house save ID 角1 角2 "名前"        … 建てた建物を家キットにする（自分が向いている向き＝家が広がる向き。手前の面が正面）
 * /house remove ID / reload
 */
@EventBusSubscriber(modid = JsnCraft.MODID)
public final class HouseCommands {
    private static final SuggestionProvider<CommandSourceStack> IDS = (c, b) -> SharedSuggestionProvider.suggest(Houses.all(c.getSource().getServer()).keySet(), b);

    @SubscribeEvent
    static void register(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("house").requires(s -> s.hasPermission(2))
                .then(Commands.literal("list").executes(HouseCommands::list))
                .then(Commands.literal("reload").executes(c -> {
                    Houses.reload(c.getSource().getServer());
                    c.getSource().sendSuccess(() -> Component.literal("§a家の設計図を読み直しました（" + Houses.all(c.getSource().getServer()).size() + "件）"), true);
                    return 1;
                }))
                .then(Commands.literal("give").then(Commands.argument("targets", EntityArgument.players())
                        .then(Commands.argument("id", StringArgumentType.word()).suggests(IDS).executes(HouseCommands::give))))
                .then(Commands.literal("remove").then(Commands.argument("id", StringArgumentType.word()).suggests(IDS).executes(HouseCommands::remove)))
                .then(Commands.literal("save").then(Commands.argument("id", StringArgumentType.word())
                        .then(Commands.argument("from", BlockPosArgument.blockPos()).then(Commands.argument("to", BlockPosArgument.blockPos())
                                .then(Commands.argument("name", StringArgumentType.string()).executes(HouseCommands::save)))))));
    }

    private static int list(CommandContext<CommandSourceStack> c) {
        var all = Houses.all(c.getSource().getServer());
        c.getSource().sendSuccess(() -> Component.literal("§b🏠 家の設計図（" + all.size() + "）"), false);
        for (Blueprint b : all.values()) {
            c.getSource().sendSuccess(() -> Component.literal(" §f" + b.id + " §7「" + b.name + "」 " + b.sx + "×" + b.sz + " 高さ" + b.sy + "・" + b.blocks() + "ブロック"
                    + (b.builtin ? "" : " §e(登録)")), false);
        }
        return all.size();
    }

    private static int give(CommandContext<CommandSourceStack> c) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        String id = StringArgumentType.getString(c, "id");
        Blueprint b = Houses.get(c.getSource().getServer(), id);
        if (b == null) {
            c.getSource().sendFailure(Component.literal("その家はありません（/house list）"));
            return 0;
        }
        var ps = EntityArgument.getPlayers(c, "targets");
        for (ServerPlayer p : ps) {
            var kit = Houses.kit(b.id, b.name);
            if (!p.getInventory().add(kit)) p.drop(kit, false);
        }
        c.getSource().sendSuccess(() -> Component.literal("§a家キット「" + b.name + "」を渡しました（" + ps.size() + "人）"), true);
        return ps.size();
    }

    private static int remove(CommandContext<CommandSourceStack> c) {
        String id = StringArgumentType.getString(c, "id");
        try {
            if (Houses.delete(c.getSource().getServer(), id)) {
                c.getSource().sendSuccess(() -> Component.literal("§e登録した家「" + id + "」を消しました"), true);
                return 1;
            }
        } catch (Exception ignored) {
        }
        c.getSource().sendFailure(Component.literal("登録した家だけ消せます（MODに入っている家は消せません）"));
        return 0;
    }

    private static int save(CommandContext<CommandSourceStack> c) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        String id = StringArgumentType.getString(c, "id");
        if (!id.matches("[a-z0-9_]{1,32}")) {
            c.getSource().sendFailure(Component.literal("ID は小文字の英数字と _ だけにしてね"));
            return 0;
        }
        BlockPos a = BlockPosArgument.getLoadedBlockPos(c, "from"), b = BlockPosArgument.getLoadedBlockPos(c, "to");
        int sx = Math.abs(a.getX() - b.getX()) + 1, sy = Math.abs(a.getY() - b.getY()) + 1, sz = Math.abs(a.getZ() - b.getZ()) + 1;
        if (sx > Blueprint.MAX || sy > Blueprint.MAX || sz > Blueprint.MAX) {
            c.getSource().sendFailure(Component.literal("大きすぎるよ（たて・よこ・高さ " + Blueprint.MAX + " まで）"));
            return 0;
        }
        ServerPlayer p = c.getSource().getPlayerOrException();
        ServerLevel lv = c.getSource().getLevel();
        Direction fwd = p.getDirection();
        Rotation r = Blueprint.rotation(fwd);
        Rotation back = switch (r) {
            case CLOCKWISE_90 -> Rotation.COUNTERCLOCKWISE_90;
            case COUNTERCLOCKWISE_90 -> Rotation.CLOCKWISE_90;
            default -> r;
        };
        BlockPos lo = new BlockPos(Math.min(a.getX(), b.getX()), Math.min(a.getY(), b.getY()), Math.min(a.getZ(), b.getZ()));
        // 向きを戻した位置の最小を求める
        int minX = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
        for (int x = 0; x < sx; x++) for (int z = 0; z < sz; z++) {
            BlockPos q = new BlockPos(x, 0, z).rotate(back);
            minX = Math.min(minX, q.getX());
            minZ = Math.min(minZ, q.getZ());
        }
        boolean swap = r == Rotation.CLOCKWISE_90 || r == Rotation.COUNTERCLOCKWISE_90;
        int lx = swap ? sz : sx, lz = swap ? sx : sz;
        BlockState[] states = new BlockState[lx * sy * lz];
        Map<Integer, net.minecraft.nbt.CompoundTag> tiles = new HashMap<>();
        for (int x = 0; x < sx; x++) for (int y = 0; y < sy; y++) for (int z = 0; z < sz; z++) {
            BlockPos w = lo.offset(x, y, z);
            BlockPos q = new BlockPos(x, 0, z).rotate(back);
            int bx = q.getX() - minX, bz = q.getZ() - minZ;
            states[(y * lz + bz) * lx + bx] = lv.getBlockState(w).rotate(lv, w, back);
            var be = lv.getBlockEntity(w);       // チェストの中身・看板の文字・旗の模様なども写す
            if (be != null) {
                try {
                    tiles.put((y * lz + bz) * lx + bx, be.saveWithoutMetadata(lv.registryAccess()));
                } catch (Exception ignored) {
                }
            }
        }
        String name = StringArgumentType.getString(c, "name");
        Blueprint bp = new Blueprint(id, name, "", lx, sy, lz, states, false);
        bp.tiles.putAll(tiles);
        try {
            Houses.save(c.getSource().getServer(), bp);
        } catch (Exception ex) {
            c.getSource().sendFailure(Component.literal("保存できませんでした: " + ex.getMessage()));
            return 0;
        }
        c.getSource().sendSuccess(() -> Component.literal("§a家「" + name + "」（" + id + "）を登録しました。" + lx + "×" + lz + " 高さ" + sy + "・" + bp.blocks()
                + "ブロック §7/house give で配れます。いちばん下の段が床（地面と同じ高さ）、手前の面が正面になります"), true);
        return 1;
    }

    private HouseCommands() {}
}
