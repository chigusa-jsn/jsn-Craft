package com.chigusa.jsncraft.airship;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/**
 * 飛空艇と潜水艦（同じ仕組み。EntityType で見分ける）。小型（2人・荷物9）→ 中型（4人・荷物18）→ 大型（8人・荷物27）。
 * アタッチメントの枠は小1・中2・大3。潜水艦は水の中を進み、乗っている人は息が続く。
 * 燃料（かまどの燃料と同じ物）を入れて飛ぶ。燃料が切れるとゆっくり降りる。誰も操縦していなければ、その場に浮いて止まる。
 * 右クリックで乗る（最初に乗った人が操縦）、しゃがんで右クリックで荷物と燃料の画面（ここから仕舞える）。
 * 染料で気球の色、木材で船体の色を変えられる。
 */
public class Airship extends Entity implements net.minecraft.world.entity.HasCustomInventoryScreen {
    private static final EntityDataAccessor<Integer> TIER = SynchedEntityData.defineId(Airship.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> FUEL = SynchedEntityData.defineId(Airship.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> BALLOON = SynchedEntityData.defineId(Airship.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> HULL = SynchedEntityData.defineId(Airship.class, EntityDataSerializers.INT);
    /** 船体のキラキラ塗装（金ブロック・ダイヤブロック） */
    private static final EntityDataAccessor<Boolean> GLINT = SynchedEntityData.defineId(Airship.class, EntityDataSerializers.BOOLEAN);
    /** 純金（金ブロック）：キラキラに加えて、ときどき光の粒が舞う */
    /** 進む先の土地がまだ用意できていない（サーバーが判定）：減速する */
    private static final EntityDataAccessor<Boolean> BRAKE = SynchedEntityData.defineId(Airship.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> SPARKLE = SynchedEntityData.defineId(Airship.class, EntityDataSerializers.BOOLEAN);
    /** 付いているアタッチメント（VehicleAttachment.bit の合計） */
    private static final EntityDataAccessor<Integer> ATTACH = SynchedEntityData.defineId(Airship.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> BOOSTING = SynchedEntityData.defineId(Airship.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> AUTO = SynchedEntityData.defineId(Airship.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<net.minecraft.core.BlockPos> AUTO_POS = SynchedEntityData.defineId(Airship.class, EntityDataSerializers.BLOCK_POS);
    private static final EntityDataAccessor<String> AUTO_NAME = SynchedEntityData.defineId(Airship.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> FISH = SynchedEntityData.defineId(Airship.class, EntityDataSerializers.INT);
    /** 座標の自動操縦（高さがわからないので、近づいたら地面まで降りる） */
    private static final EntityDataAccessor<Boolean> AUTO_GROUND = SynchedEntityData.defineId(Airship.class, EntityDataSerializers.BOOLEAN);
    /** 席ごとに座っている人のエンティティID（-1 は空き）。席0が操縦席 */
    private static final EntityDataAccessor<String> SEAT_MAP = SynchedEntityData.defineId(Airship.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Boolean> SCHOOL = SynchedEntityData.defineId(Airship.class, EntityDataSerializers.BOOLEAN);

    public static final int MAX_FUEL = 20 * 60 * 20;   // 20分ぶん
    public static final int DEFAULT_HULL = 0xB8945F;    // オーク
    public static final int DEFAULT_SUB_HULL = 0xA8B4C0; // 鉄の色

    /** 席（ブロック単位、y は上、z は前） */
    private static final Vec3[][] SEATS = {
            {new Vec3(0, 0.15, 0.3), new Vec3(0, 0.15, -0.4)},
            {new Vec3(0.3, 0.2, 0.7), new Vec3(-0.3, 0.2, 0.7), new Vec3(0.3, 0.2, -0.2), new Vec3(-0.3, 0.2, -0.2)},
            {new Vec3(0.4, 0.25, 1.1), new Vec3(-0.4, 0.25, 1.1), new Vec3(0.4, 0.25, 0.4), new Vec3(-0.4, 0.25, 0.4),
                    new Vec3(0.4, 0.25, -0.3), new Vec3(-0.4, 0.25, -0.3), new Vec3(0.4, 0.25, -1.0), new Vec3(-0.4, 0.25, -1.0)}};
    private static final float[][] SIZE = {{1.5F, 0.6F}, {2.2F, 0.8F}, {2.9F, 1.0F}};
    private static final float[][] SUB_SIZE = {{1.5F, 1.0F}, {2.2F, 1.2F}, {2.9F, 1.4F}};
    private static final float[][] SHIP_SIZE = {{1.5F, 0.8F}, {2.2F, 1.0F}, {2.9F, 1.2F}};
    private static final double[] SHIP_SPEED = {0.40, 0.48, 0.56};
    /** 船の速度レバー：後進・停止・微速・半速・全速 */
    private static final double[] THROTTLE = {-0.35, 0, 0.35, 0.7, 1.0};
    public static final String[] THROTTLE_NAME = {"後進", "停止", "微速", "半速", "全速"};
    /** 船の沈む深さ（ブロック） */
    private static final double DRAFT = 0.25;
    private static final double[] SPEED = {0.42, 0.52, 0.62};
    private static final double[] SUB_SPEED = {0.30, 0.38, 0.46};
    private static final double[] BOOST = {1, 1.5, 1.8, 2.2};
    public static final int CARGO_MAX = 36, ATTACH_START = 1 + CARGO_MAX, SIZE_ALL = ATTACH_START + 3;
    /** 大砲1発で使う燃料（5秒ぶん） */
    public static final int SHOT_FUEL = 100;

    /** 燃料の枠（0）・荷物（1〜36）・アタッチメント（37〜39） */
    private final SimpleContainer items = new SimpleContainer(SIZE_ALL);
    private int autoIndex;
    private long lastShot;
    /** 自動操縦の行き先に登録した場所（名前・世界・座標） */
    private final java.util.List<CompoundTag> saved = new java.util.ArrayList<>();
    public static final int SAVED_MAX = 8;
    private int schoolTicks, schoolCooldown;
    @Nullable private UUID owner;
    private float yawDelta;
    private int lerpSteps;
    private double lerpX, lerpY, lerpZ, lerpYRot;
    /** プロペラの回り具合（見た目だけ） */
    public float propAngle, propAnglePrev;

    /** 気球・帆をクリックできるようにする部品 */
    private final BalloonPart balloonPart;
    private final net.neoforged.neoforge.entity.PartEntity<?>[] parts;

    public Airship(EntityType<? extends Airship> type, Level level) {
        super(type, level);
        this.blocksBuilding = true;
        this.balloonPart = new BalloonPart(this);
        this.parts = new net.neoforged.neoforge.entity.PartEntity<?>[]{balloonPart};
        setId(getId());   // 部品の番号を本体の次にそろえる
    }

    @Override
    public boolean isMultipartEntity() { return true; }

    @Override
    public net.neoforged.neoforge.entity.PartEntity<?>[] getParts() { return parts; }

    @Override
    public void setId(int id) {
        super.setId(id);
        for (int i = 0; i < parts.length; i++) parts[i].setId(id + i + 1);
    }

    // ================= データ =================

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(TIER, 1);
        b.define(FUEL, 0);
        boolean sub = getType() == ModAirships.SUBMARINE.get();
        b.define(BALLOON, sub ? 0xFFF0C030 : 0xFFF0F0F0);   // 潜水艦は黄色、飛空艇の気球と船の帆は白
        b.define(HULL, sub ? DEFAULT_SUB_HULL : DEFAULT_HULL);
        b.define(GLINT, false);
        b.define(SPARKLE, false);
        b.define(BRAKE, false);
        b.define(ATTACH, 0);
        b.define(BOOSTING, false);
        b.define(AUTO, false);
        b.define(AUTO_POS, net.minecraft.core.BlockPos.ZERO);
        b.define(AUTO_NAME, "");
        b.define(FISH, 0);
        b.define(AUTO_GROUND, false);
        b.define(SEAT_MAP, "");
        b.define(SCHOOL, false);
    }

    public int tier() { return Mth.clamp(entityData.get(TIER), 1, 3); }
    public int fuel() { return entityData.get(FUEL); }
    public int balloonColor() { return entityData.get(BALLOON); }
    public int hullColor() { return entityData.get(HULL); }
    public boolean hullGlint() { return entityData.get(GLINT); }
    public int seats() { return SEATS[tier() - 1].length; }
    public int cargoRows() { return Math.min(4, tier() + (has(VehicleAttachment.CARGO) ? 1 : 0)); }
    public int cargoSlots() { return 9 * cargoRows(); }
    public boolean submarine() { return getType() == ModAirships.SUBMARINE.get(); }
    public boolean ship() { return getType() == ModAirships.SHIP.get(); }
    /** 0 飛空艇 / 1 潜水艦 / 2 船 */
    public int kind() { return submarine() ? 1 : ship() ? 2 : 0; }
    /** 水に浮く乗り物（潜水艦・船）：釣りのボーナスや魚群がある */
    public boolean watercraft() { return kind() != 0; }
    public boolean has(VehicleAttachment a) { return (entityData.get(ATTACH) & a.bit()) != 0; }
    public int boosterLevel() {
        return has(VehicleAttachment.BOOSTER_3) ? 3 : has(VehicleAttachment.BOOSTER_2) ? 2 : has(VehicleAttachment.BOOSTER_1) ? 1 : 0;
    }
    public int maxFuel() { return MAX_FUEL * (has(VehicleAttachment.TANK) ? 2 : 1); }
    public boolean boosting() { return entityData.get(BOOSTING); }
    public boolean autoOn() { return entityData.get(AUTO); }
    public String autoName() { return entityData.get(AUTO_NAME); }
    public int fishNearby() { return entityData.get(FISH); }
    public SimpleContainer items() { return items; }
    @Nullable public UUID owner() { return owner; }

    /** 仕舞う・塗るのは、だれでもできる（持ち主は記録として残すだけ） */
    public boolean isOwner(Player p) {
        return true;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (TIER.equals(key)) refreshDimensions();
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        float[] s = (submarine() ? SUB_SIZE : ship() ? SHIP_SIZE : SIZE)[tier() - 1];
        return EntityDimensions.scalable(s[0], s[1]);
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(3 + tier() * 2, 4 + tier() * 2, 3 + tier() * 2);
    }

    // ================= アイテムとの行き来 =================

    /** アイテム（仕舞った飛空艇）から中身を読む */
    public void loadFrom(ItemStack stack, @Nullable Player placer) {
        entityData.set(TIER, stack.getItem() instanceof AirshipItem ai ? ai.tier() : 1);
        CompoundTag t = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getCompound("jsn_airship");
        if (t.contains("balloon")) entityData.set(BALLOON, t.getInt("balloon"));
        if (t.contains("hull")) entityData.set(HULL, t.getInt("hull"));
        entityData.set(GLINT, t.getBoolean("glint"));
        entityData.set(SPARKLE, t.getBoolean("sparkle"));
        entityData.set(FUEL, t.getInt("fuel"));
        items.clearContent();
        ContainerHelper.loadAllItems(t, items.getItems(), registryAccess());
        if (placer != null) owner = placer.getUUID();             // 置いた人が今の持ち主
        else if (t.hasUUID("owner")) owner = t.getUUID("owner");
        loadSaved(t);
        if (stack.has(DataComponents.CUSTOM_NAME)) setCustomName(stack.getHoverName());
        refreshDimensions();
    }

    /** 仕舞う：飛空艇のアイテムにする */
    public ItemStack toItem() {
        ItemStack stack = new ItemStack(ModAirships.item(tier(), kind()));
        CompoundTag t = new CompoundTag();
        t.putInt("balloon", balloonColor());
        t.putInt("hull", hullColor());
        if (hullGlint()) t.putBoolean("glint", true);
        if (entityData.get(SPARKLE)) t.putBoolean("sparkle", true);
        t.putInt("fuel", fuel());
        if (owner != null) t.putUUID("owner", owner);
        ContainerHelper.saveAllItems(t, items.getItems(), registryAccess());
        if (!saved.isEmpty()) t.put("saved", savedTag());
        CustomData.update(DataComponents.CUSTOM_DATA, stack, root -> root.put("jsn_airship", t));
        if (hasCustomName()) stack.set(DataComponents.CUSTOM_NAME, getCustomName());
        return stack;
    }

    public boolean packUp(ServerPlayer p) {
        if (!isOwner(p)) {
            p.displayClientMessage(Component.literal("仕舞えるのは持ち主だけです").withStyle(ChatFormatting.RED), true);
            return false;
        }
        ejectPassengers();
        ItemStack stack = toItem();
        if (!p.getInventory().add(stack)) p.drop(stack, false);
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.BUNDLE_INSERT, SoundSource.NEUTRAL, 1.0F, 0.8F);
        ((ServerLevel) level()).sendParticles(submarine() ? ParticleTypes.BUBBLE_COLUMN_UP : ship() ? ParticleTypes.SPLASH : ParticleTypes.CLOUD, getX(), getY() + 1, getZ(), 30, 1.0, 0.8, 1.0, 0.05);
        discard();
        return true;
    }

    // ================= 乗る・さわる =================

    /** 乗っている間にインベントリキー（E）を押すと、荷室の画面が開く（チェスト付きボートと同じ） */
    @Override
    public void openCustomInventoryScreen(Player player) {
        if (!level().isClientSide && player instanceof ServerPlayer sp) openCargo(sp);
    }

    private void openCargo(ServerPlayer sp) {
        sp.openMenu(new SimpleMenuProvider((id, inv, pl) -> new AirshipMenu(id, inv, this), getDisplayName()), buf -> {
            buf.writeVarInt(getId());
            buf.writeVarInt(tier());
            buf.writeVarInt(kind());
            buf.writeVarInt(cargoRows());
        });
    }

    /** 気球・帆をクリックしたとき：染料ならその色に。ほかは本体をクリックしたのと同じ */
    public InteractionResult interactBalloon(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (held.getItem() instanceof DyeItem dye) {
            if (!level().isClientSide) {
                if (!isOwner(player)) return InteractionResult.FAIL;
                entityData.set(BALLOON, 0xFF000000 | dye.getDyeColor().getTextureDiffuseColor());
                if (!player.getAbilities().instabuild) held.shrink(1);
                level().playSound(null, blockPosition(), SoundEvents.DYE_USE, SoundSource.PLAYERS, 1.0F, 1.0F);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return interact(player, hand);
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        // 染料：気球・帆をクリック→気球・帆、船体をクリック→船体（潜水艦は しゃがみ＋染料 で船体）
        if (held.getItem() instanceof DyeItem dye) {
            if (!level().isClientSide) {
                if (!isOwner(player)) return InteractionResult.FAIL;
                int c = 0xFF000000 | dye.getDyeColor().getTextureDiffuseColor();
                if (!submarine() || player.isSecondaryUseActive()) paintHull(c & 0xFFFFFF, false);
                else entityData.set(BALLOON, c);
                if (!player.getAbilities().instabuild) held.shrink(1);
                level().playSound(null, blockPosition(), SoundEvents.DYE_USE, SoundSource.PLAYERS, 1.0F, 1.0F);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (player.isSecondaryUseActive()) {
            if (!level().isClientSide && player instanceof ServerPlayer sp) openCargo(sp);
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        // 特別な塗装（素材を1個使う）
        int[] special = specialPaint(held);
        if (special != null) {
            if (!level().isClientSide) {
                if (!isOwner(player)) return InteractionResult.FAIL;
                paintHull(special[0], special[1] != 0);
                entityData.set(SPARKLE, special.length > 2);
                if (!player.getAbilities().instabuild) held.shrink(1);
                level().playSound(null, blockPosition(), special[1] != 0 ? SoundEvents.AMETHYST_BLOCK_CHIME : SoundEvents.ANVIL_USE,
                        SoundSource.PLAYERS, special[1] != 0 ? 1.2F : 0.5F, special[1] != 0 ? 1.0F : 1.4F);
                if (special[1] != 0) ((ServerLevel) level()).sendParticles(ParticleTypes.WAX_ON, getX(), getY() + 0.6, getZ(), 30, getBbWidth() / 2, 0.4, getBbWidth() / 2, 0.5);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (held.is(ItemTags.PLANKS)) {
            if (!level().isClientSide) {
                if (!isOwner(player)) return InteractionResult.FAIL;
                paintHull(woodColor(held), false);
                if (!player.getAbilities().instabuild) held.shrink(1);
                level().playSound(null, blockPosition(), SoundEvents.WOOD_PLACE, SoundSource.PLAYERS, 1.0F, 1.0F);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (getPassengers().size() >= seats()) return InteractionResult.PASS;
        if (!level().isClientSide) {
            if (player.startRiding(this) && !submarine() && player instanceof net.minecraft.server.level.ServerPlayer sp0) com.chigusa.jsncraft.bingo.Bingo.event(sp0, "airship");
            if (player.getVehicle() == this && seatOf(player) != 0)
                player.displayClientMessage(Component.literal(submarine() ? "釣り席：竿を使うと真下に糸を垂らせる・" : ship() ? "甲板からみんなで釣れる・" : "").append(Component.keybind("key.jsn_craft.vehicle_seat"))
                        .append(" で席を移る（操縦席へも）").withStyle(ChatFormatting.AQUA), true);
            if (player.getVehicle() == this && seatOf(player) == 0) {
                net.minecraft.network.chat.MutableComponent m = Component.literal(ship()
                        ? "操縦：W/S 速度レバー（押すたびに1段・手を離しても進む）・A/D 旋回・しゃがみで降りる"
                        : "操縦：W/S 前後・A/D 旋回・スペース 上昇・ダッシュキー " + (submarine() ? "潜る" : "下降") + "・しゃがみで降りる");
                if (boosterLevel() > 0) m.append("・").append(Component.keybind("key.jsn_craft.vehicle_boost")).append(" ブースト入／切");
                if (has(VehicleAttachment.CANNON)) m.append("・").append(Component.keybind("key.jsn_craft.vehicle_fire")).append(submarine() ? " 魚雷" : ship() ? " 大砲（全方向）" : " 大砲");
                player.displayClientMessage(m.withStyle(ChatFormatting.AQUA), true);
            }
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    private void paintHull(int rgb, boolean glint) {
        entityData.set(HULL, rgb & 0xFFFFFF);
        entityData.set(GLINT, glint);
        entityData.set(SPARKLE, false);
    }

    /** 特別な塗装：{色, キラキラ(1/0)}。当てはまらなければ null */
    @Nullable
    private int[] specialPaint(ItemStack held) {
        // 金インゴット：金色（黄色の染料と見分けがつくように、深い金色＋キラキラ）。金ブロック：明るい純金＋キラキラ＋光の粒
        if (held.is(net.minecraft.world.item.Items.GOLD_INGOT)) return new int[]{0xE6B422, 1};
        if (held.is(net.minecraft.world.item.Items.GOLD_BLOCK)) return new int[]{0xFFE27A, 1, 1};
        if (held.is(net.minecraft.world.item.Items.DIAMOND_BLOCK)) return new int[]{0x7FE8E0, 1};
        if (held.is(net.minecraft.world.item.Items.NETHERITE_INGOT)) return new int[]{0x4A4448, 0};
        if (held.is(net.minecraft.world.item.Items.IRON_INGOT)) return new int[]{DEFAULT_SUB_HULL, 0};   // 鉄の色に戻す
        return null;
    }

    private static int woodColor(ItemStack planks) {
        String id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(planks.getItem()).getPath();
        if (id.startsWith("spruce")) return 0x7A5A34;
        if (id.startsWith("birch")) return 0xD7C185;
        if (id.startsWith("jungle")) return 0xB88764;
        if (id.startsWith("acacia")) return 0xBA6337;
        if (id.startsWith("dark_oak")) return 0x4F3218;
        if (id.startsWith("mangrove")) return 0x7F4234;
        if (id.startsWith("cherry")) return 0xE2B3AC;
        if (id.startsWith("bamboo")) return 0xD4C060;
        if (id.startsWith("crimson")) return 0x7E3A56;
        if (id.startsWith("warped")) return 0x398382;
        return 0xB8945F;
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return getPassengers().size() < seats();
    }

    // ================= 席 =================

    private String seatCacheKey = null;
    private int[] seatCache = new int[0];

    /** 席ごとのエンティティID */
    private int[] seatIds() {
        String raw = entityData.get(SEAT_MAP);
        if (!raw.equals(seatCacheKey)) {
            int[] ids = new int[seats()];
            java.util.Arrays.fill(ids, -1);
            if (!raw.isEmpty()) {
                String[] parts = raw.split(",");
                for (int i = 0; i < Math.min(parts.length, ids.length); i++) {
                    try { ids[i] = Integer.parseInt(parts[i]); } catch (NumberFormatException ignored) {}
                }
            }
            seatCache = ids;
            seatCacheKey = raw;
        }
        return seatCache;
    }

    private void setSeatIds(int[] ids) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < ids.length; i++) b.append(i > 0 ? "," : "").append(ids[i]);
        entityData.set(SEAT_MAP, b.toString());
    }

    /** その人の席（無ければ、乗った順） */
    public int seatOf(Entity e) {
        int[] ids = seatIds();
        for (int i = 0; i < ids.length; i++) if (ids[i] == e.getId()) return i;
        return Math.max(0, getPassengers().indexOf(e));
    }

    private boolean seatTaken(int[] ids, int i) {
        if (ids[i] < 0) return false;
        for (Entity e : getPassengers()) if (e.getId() == ids[i]) return true;
        return false;
    }

    @Override
    protected void addPassenger(Entity passenger) {
        super.addPassenger(passenger);
        if (level().isClientSide) return;
        int[] ids = seatIds().clone();
        for (int i = 0; i < ids.length; i++) if (ids[i] == passenger.getId()) return;
        for (int i = 0; i < ids.length; i++) {
            if (!seatTaken(ids, i)) {
                ids[i] = passenger.getId();
                setSeatIds(ids);
                return;
            }
        }
    }

    /** 席を移る：次の空いている席へ（席0は操縦席） */
    public void moveSeat(ServerPlayer p) {
        if (!hasPassenger(p)) return;
        int[] ids = seatIds().clone();
        int cur = -1;
        for (int i = 0; i < ids.length; i++) if (ids[i] == p.getId()) cur = i;
        int n = ids.length;
        for (int k = 1; k < n; k++) {
            int to = Math.floorMod(cur + k, n);
            if (seatTaken(ids, to)) continue;
            if (cur >= 0) ids[cur] = -1;
            ids[to] = p.getId();
            setSeatIds(ids);
            if (cur == 0) entityData.set(BOOSTING, false);
            String name = to == 0 ? "操縦席" : submarine() ? "釣り席" + to : "席" + (to + 1);
            p.displayClientMessage(Component.literal("「" + name + "」に移った").withStyle(ChatFormatting.AQUA), true);
            level().playSound(null, p.blockPosition(), SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.PLAYERS, 0.6F, 1.2F);
            return;
        }
        p.displayClientMessage(Component.literal("空いている席がない").withStyle(ChatFormatting.GRAY), true);
    }

    @Nullable
    @Override
    public LivingEntity getControllingPassenger() {
        int[] ids = seatIds();
        if (ids.length == 0 || ids[0] < 0) return null;
        for (Entity e : getPassengers()) if (e.getId() == ids[0]) return e instanceof Player p ? p : null;
        return null;
    }

    /** 席の場所（ワールド座標） */
    public Vec3 seatPos(Entity e) {
        Vec3[] seats = SEATS[tier() - 1];
        Vec3 s = seats[Math.min(seatOf(e), seats.length - 1)].yRot(-getYRot() * Mth.DEG_TO_RAD);
        return position().add(s);
    }

    @Override
    protected void positionRider(Entity passenger, MoveFunction callback) {
        if (!hasPassenger(passenger)) return;
        int i = seatOf(passenger);
        Vec3[] seats = SEATS[tier() - 1];
        Vec3 s = seats[Math.min(i, seats.length - 1)].yRot(-getYRot() * Mth.DEG_TO_RAD);
        Vec3 attach = passenger.getVehicleAttachmentPoint(this);
        callback.accept(passenger, getX() + s.x, getY() + s.y - attach.y + 0.35, getZ() + s.z);
        passenger.setYRot(passenger.getYRot() + yawDelta);
        passenger.setYHeadRot(passenger.getYHeadRot() + yawDelta);
    }

    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        if (level().isClientSide) return;
        int[] ids = seatIds().clone();
        for (int i = 0; i < ids.length; i++) if (ids[i] == passenger.getId()) ids[i] = -1;
        setSeatIds(ids);
        if (getPassengers().isEmpty() || getControllingPassenger() == null) entityData.set(BOOSTING, false);
        // 落下傘：空の上で降りたらゆっくり落ちる
        if (!submarine() && has(VehicleAttachment.PARACHUTE) && !onGround() && passenger instanceof LivingEntity le)
            le.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.SLOW_FALLING, 20 * 15, 0, false, false, true));
    }

    @Override
    public boolean isPushedByFluid() { return kind() == 0; }

        @Override
    public boolean canBeCollidedWith() { return true; }

    @Override
    public boolean isPickable() { return !isRemoved(); }

    @Override
    public boolean isPushable() { return false; }

    @Override
    public boolean hurt(DamageSource source, float amount) { return false; }   // 壊れない（仕舞うのは画面から）

    @Override
    public boolean causeFallDamage(float dist, float mul, DamageSource source) { return false; }

    // ================= 動き =================

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        lerpX = x; lerpY = y; lerpZ = z; lerpYRot = yRot;
        lerpSteps = 10;
    }

    private void tickLerp() {
        if (isControlledByLocalInstance()) {
            lerpSteps = 0;
            syncPacketPositionCodec(getX(), getY(), getZ());
        }
        if (lerpSteps > 0) {
            lerpPositionAndRotationStep(lerpSteps, lerpX, lerpY, lerpZ, lerpYRot, getXRot());
            lerpSteps--;
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide && entityData.get(SPARKLE) && random.nextInt(4) == 0) {
            double w = getBbWidth() / 2 + 0.3;
            level().addParticle(ParticleTypes.WAX_ON, getX() + (random.nextDouble() * 2 - 1) * w, getY() + random.nextDouble() * 0.8, getZ() + (random.nextDouble() * 2 - 1) * w, 0, 0.02, 0);
        }
        float before = getYRot();
        tickLerp();
        balloonPart.follow();   // 位置を合わせたあとで（気球の判定が1つ前の位置に残らないように）
        if (isControlledByLocalInstance()) {
            control();
            move(MoverType.SELF, getDeltaMovement());
        } else {
            setDeltaMovement(Vec3.ZERO);
        }
        yawDelta = Mth.wrapDegrees(getYRot() - before);
        propAnglePrev = propAngle;
        boolean powered = getControllingPassenger() != null && fuel() > 0;
        propAngle += powered ? 55F : 6F;
        if (!level().isClientSide) serverTick();
        else {
            Vec3 back = new Vec3(0, 0.5, -1.2 * tier()).yRot(-getYRot() * Mth.DEG_TO_RAD);
            boolean wet = isUnderWater();
            if (powered && random.nextInt(4) == 0)
                level().addParticle(wet ? ParticleTypes.BUBBLE : ParticleTypes.SMOKE, getX() + back.x, getY() + back.y, getZ() + back.z, 0, 0.02, 0);
            if (powered && boosting())
                for (int i = 0; i < 2; i++)
                    level().addParticle(wet ? ParticleTypes.BUBBLE_COLUMN_UP : ParticleTypes.FLAME, getX() + back.x + (random.nextDouble() - 0.5) * 0.4,
                            getY() + back.y + (random.nextDouble() - 0.5) * 0.4, getZ() + back.z + (random.nextDouble() - 0.5) * 0.4, 0, 0, 0);
            if (has(VehicleAttachment.SEARCHLIGHT) && powered && random.nextInt(3) == 0) {
                Vec3 f = new Vec3(0, 0.3, 1.5 + tier()).yRot(-getYRot() * Mth.DEG_TO_RAD);
                level().addParticle(ParticleTypes.END_ROD, getX() + f.x, getY() + f.y, getZ() + f.z, f.x * 0.05, -0.01, f.z * 0.05);
            }
        }
    }

    /** 操縦（操縦する人のパソコン、または誰も乗っていないときはサーバー） */
    private void control() {
        if (ship()) { controlShip(); return; }
        Vec3 v = getDeltaMovement();
        boolean hasFuel = fuel() > 0;
        boolean sub = submarine();
        boolean wet = sub && isInWater();
        if (!(getControllingPassenger() instanceof Player pilot)) {
            if (sub) {
                // 潜水艦：水の中なら止まって浮く（燃料が無ければゆっくり浮かぶ）。水の外では落ちる
                if (wet) setDeltaMovement(v.x * 0.8, Mth.lerp(0.2, v.y, hasFuel ? 0 : 0.04), v.z * 0.8);
                else setDeltaMovement(v.x * 0.6, onGround() ? 0 : Math.max(-0.8, v.y - 0.08), v.z * 0.6);
                return;
            }
            // 誰も操縦していない：止まって浮く（燃料がなければゆっくり降りる）
            double vy = !hasFuel && !onGround() ? -0.06 : 0;
            setDeltaMovement(v.x * 0.8, onGround() ? 0 : Mth.lerp(0.2, v.y, vy), v.z * 0.8);
            return;
        }
        int t = tier() - 1;
        float turn = pilot.xxa, fwd = pilot.zza;
        boolean client = level().isClientSide;
        boolean up = client && AirshipInputBridge.up();
        boolean down = client && AirshipInputBridge.down();
        boolean boost = client && hasFuel && boosterLevel() > 0 && AirshipInputBridge.boost();
        Double autoVy = null;
        Vec3 autoSlide = null;   // 着陸のとき：向きを変えずに横すべりで近づく
        if (!sub && autoOn() && hasFuel && turn == 0 && fwd == 0 && !up && !down) {
            // 自動操縦：まず安全な高さまで上がってから、行き先へまっすぐ飛ぶ。着いたら回らずにまっすぐ降りる
            net.minecraft.core.BlockPos goal = entityData.get(AUTO_POS);
            double dx = goal.getX() + 0.5 - getX(), dz = goal.getZ() + 0.5 - getZ();
            double dist = Math.sqrt(dx * dx + dz * dz);
            boolean ground = entityData.get(AUTO_GROUND);
            if (dist > 12) {
                // 巡航の高さ：この先の地形（読み込み済みの所だけ）より上。ワープ地点行きなら地点より上も
                double cruise = terrainAhead(dx / dist, dz / dist, Math.min(64, dist)) + 10;
                if (!ground) cruise = Math.max(cruise, goal.getY() + 12);
                float want = (float) (Mth.atan2(-dx, dz) * Mth.RAD_TO_DEG);
                float diff = Mth.wrapDegrees(want - getYRot());
                setYRot(getYRot() + Mth.clamp(diff, -3F, 3F));
                if (getY() < cruise - 3 || horizontalCollision) {
                    // 低すぎる／ぶつかった：止まって上がる
                    fwd = 0;
                    autoVy = 0.25;
                } else {
                    fwd = Math.abs(diff) < 30 ? (dist > 40 ? 1F : 0.6F) : 0.15F;
                    autoVy = getY() < cruise ? 0.12 : getY() > cruise + 12 && dist > 40 ? -0.08 : 0.0;
                }
            } else {
                // 到着：向きはそのまま、横すべりで真上へ → まっすぐ降りる
                fwd = 0;
                autoSlide = dist < 0.4 ? Vec3.ZERO : new Vec3(dx, 0, dz).scale(Math.min(0.25, dist * 0.05) / dist);
                if (dist > 2.5) autoVy = 0.0;
                else if (ground) autoVy = onGround() ? 0.0 : -0.15;
                else autoVy = Mth.clamp((goal.getY() + 1 - getY()) * 0.1, -0.15, 0.15);
            }
            turn = 0;
        }
        setYRot(getYRot() - turn * (3.2F - t * 0.5F));
        double max = (sub ? SUB_SPEED : SPEED)[t] * (hasFuel ? 1 : 0.25) * (boost ? BOOST[boosterLevel()] : 1);
        if (entityData.get(BRAKE)) max *= 0.4;   // この先の土地をまだ作っている
        if (sub && !wet) max *= onGround() ? 0.1 : 0.3;   // 陸や空ではほとんど進めない
        double speed = fwd > 0 ? fwd * max : fwd * max * 0.4;
        float yaw = getYRot() * Mth.DEG_TO_RAD;
        Vec3 dir = new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw)).scale(speed);
        double vy;
        if (sub) {
            if (wet) vy = !hasFuel ? 0.04 : up ? 0.15 : down ? -0.15 : 0;
            else vy = onGround() ? 0 : Math.max(-0.8, v.y - 0.08);
            setDeltaMovement(Mth.lerp(boost ? 0.15 : 0.08, v.x, dir.x), wet ? Mth.lerp(0.25, v.y, vy) : vy, Mth.lerp(boost ? 0.15 : 0.08, v.z, dir.z));
            return;
        }
        double climb = has(VehicleAttachment.SPACE_ENGINE) ? 0.8 : 0.2;   // 宇宙エンジン：上昇・下降が4倍速い
        if (hasFuel) vy = autoVy != null ? autoVy : up ? climb : down ? -climb : 0;
        else vy = onGround() ? 0 : -0.07;
        if (autoSlide != null) dir = autoSlide;
        setDeltaMovement(Mth.lerp(boost ? 0.15 : 0.08, v.x, dir.x), Mth.lerp(climb > 0.2 ? 0.12 : 0.25, v.y, vy), Mth.lerp(boost ? 0.15 : 0.08, v.z, dir.z));
    }

    /** 進む方向の地形のいちばん高い所（読み込み済みのチャンクだけ見る。読み込みを起こさない） */
    private double terrainAhead(double ux, double uz, double len) {
        int best = level().getMinBuildHeight();
        for (double d = 0; d <= len; d += 6) {
            for (int side = -1; side <= 1; side++) {
                int x = Mth.floor(getX() + ux * d - uz * side * 3), z = Mth.floor(getZ() + uz * d + ux * side * 3);
                if (!level().hasChunk(x >> 4, z >> 4)) continue;
                best = Math.max(best, level().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, x, z));
            }
        }
        return best;
    }

    // ================= 船 =================

    /** 速度レバー（-1 後進 〜 3 全速）。操縦する人のパソコンが持つ */
    private int throttle;
    private boolean lastFwd, lastBack;
    private int throttlePilot = -1;
    /** サーバーが知っている速度レバー（表示用） */
    private int shownThrottle;

    /** 水面の高さ（近くに水が無ければ NaN） */
    private double waterSurface() {
        net.minecraft.core.BlockPos.MutableBlockPos p = new net.minecraft.core.BlockPos.MutableBlockPos();
        for (int dy = 1; dy >= -1; dy--) {
            p.set(getX(), getY() + dy, getZ());
            if (!level().getFluidState(p).is(net.minecraft.tags.FluidTags.WATER)) continue;
            while (level().getFluidState(p.above()).is(net.minecraft.tags.FluidTags.WATER) && p.getY() < getY() + 4) p.move(0, 1, 0);
            return p.getY() + level().getFluidState(p).getHeight(level(), p);
        }
        return Double.NaN;
    }

    private void controlShip() {
        Vec3 v = getDeltaMovement();
        boolean hasFuel = fuel() > 0;
        double surf = waterSurface();
        boolean afloat = !Double.isNaN(surf);
        // 浮かぶ：水面から少し沈んだ高さに合わせる。水が無ければ落ちる
        double vy = afloat ? Mth.clamp((surf - DRAFT - getY()) * 0.25, -0.15, 0.2) : onGround() ? 0 : Math.max(-0.8, v.y - 0.08);
        if (!(getControllingPassenger() instanceof Player pilot)) {
            throttle = 0;
            throttlePilot = -1;
            setDeltaMovement(v.x * 0.9, vy, v.z * 0.9);
            return;
        }
        int t = tier() - 1;
        boolean client = level().isClientSide;
        if (client) {
            if (pilot.getId() != throttlePilot) {   // 操縦する人が替わったら停止から
                throttlePilot = pilot.getId();
                throttle = 0;
                AirshipInputBridge.sendThrottle(0);
            }
            // 速度レバー：W/S を押すたびに1段ずつ
            boolean f = pilot.zza > 0, b = pilot.zza < 0;
            int before = throttle;
            if (f && !lastFwd) throttle = Math.min(3, throttle + 1);
            if (b && !lastBack) throttle = Math.max(-1, throttle - 1);
            lastFwd = f;
            lastBack = b;
            if (throttle != before) AirshipInputBridge.sendThrottle(throttle);
        }
        boolean boost = client && hasFuel && boosterLevel() > 0 && throttle > 0 && AirshipInputBridge.boost();
        setYRot(getYRot() - pilot.xxa * (2.6F - t * 0.5F));
        double max = SHIP_SPEED[t] * (hasFuel ? 1 : 0.25) * (boost ? BOOST[boosterLevel()] : 1);
        if (!afloat) max *= onGround() ? 0.1 : 0.5;
        double speed = THROTTLE[throttle + 1] * max;
        float yaw = getYRot() * Mth.DEG_TO_RAD;
        Vec3 dir = new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw)).scale(speed);
        double k = boost ? 0.1 : 0.05;   // 船はゆっくり加速する
        setDeltaMovement(Mth.lerp(k, v.x, dir.x), vy, Mth.lerp(k, v.z, dir.z));
    }

    /** 操縦する人の速度レバー（表示用） */
    public void setThrottle(ServerPlayer p, int value) {
        if (getControllingPassenger() == p) shownThrottle = Mth.clamp(value, -1, 3);
    }

    // ================= ブースト・大砲・自動操縦（サーバー） =================

    /** 操縦する人のブーストキーの状態（燃料の減り方とほかの人に見える炎のため） */
    public void setBoost(ServerPlayer p, boolean on) {
        if (getControllingPassenger() != p) return;
        entityData.set(BOOSTING, on && boosterLevel() > 0 && fuel() > 0);
    }

    /** 大砲を撃つ（操縦する人だけ） */
    public void fire(ServerPlayer p) {
        if (getControllingPassenger() != p || !has(VehicleAttachment.CANNON)) return;
        long now = level().getGameTime();
        if (now - lastShot < 15) return;
        if (fuel() < SHOT_FUEL) {
            p.displayClientMessage(Component.literal("燃料が足りなくて撃てない").withStyle(ChatFormatting.RED), true);
            return;
        }
        lastShot = now;
        entityData.set(FUEL, fuel() - SHOT_FUEL);
        // 砲口は全方向：見ている方向へ撃つ。撃ち出し位置は船体の外側
        float yaw = getYRot() * Mth.DEG_TO_RAD;
        Vec3 fwd = new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw));
        Vec3 side = new Vec3(fwd.z, 0, -fwd.x);
        Vec3 dir = p.getLookAngle().normalize();
        Vec3 flat = new Vec3(dir.x, 0, dir.z);
        double h = flat.length();
        Vec3 flatN = h > 1e-4 ? flat.scale(1 / h) : fwd;
        double len = ship() ? getBbWidth() / 2 + 1.0 + tier() * 0.6 : 1.2 + tier() * 0.9;   // 前後の半径
        double wid = getBbWidth() / 2 + 0.6;                                                 // 左右の半径
        double a = flatN.dot(fwd), b = flatN.dot(side);
        double r = Math.sqrt(a * a * len * len + b * b * wid * wid);
        double baseY = ship() ? 0.5 : submarine() ? 0.5 : 0.4;
        Vec3 center = position().add(0, baseY, 0);
        Vec3 out = flatN.scale(r * h).add(0, dir.y * (getBbHeight() / 2 + 0.9), 0);
        if (ship()) {
            // 船：見ている方向へ（大型は2門並べて撃つ）
            Vec3 perp = new Vec3(flatN.z, 0, -flatN.x);
            double[] offs = tier() >= 3 ? new double[]{-0.6, 0.6} : new double[]{0};
            for (double o : offs)
                ShipShell.fire(level(), p, this, center.add(out).add(perp.scale(o)), dir.add(0, 0.05, 0), false);
            level().playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.NEUTRAL, 0.8F, 1.4F);
            return;
        }
        Vec3 from = center.add(out);
        ShipShell.fire(level(), p, this, from, dir, submarine());
        level().playSound(null, from.x, from.y, from.z, submarine() ? SoundEvents.TRIDENT_RIPTIDE_1.value() : SoundEvents.FIRECHARGE_USE,
                SoundSource.NEUTRAL, 1.0F, submarine() ? 0.8F : 1.0F);
    }

    /** 自動操縦の行き先（ワープ地点と、登録した場所） */
    private record Dest(String name, int x, int y, int z) {}

    /** 自動操縦の画面ボタン：-1 前の地点 / +1 次の地点 / 0 出発・止める */
    public void autopilot(ServerPlayer p, int action) {
        if (submarine() || !has(VehicleAttachment.AUTOPILOT)) return;
        if (action == 0 && autoOn()) {
            entityData.set(AUTO, false);
            p.displayClientMessage(Component.literal("自動操縦を止めた").withStyle(ChatFormatting.YELLOW), true);
            return;
        }
        java.util.List<Dest> pts = autoPoints();
        if (pts.isEmpty()) {
            entityData.set(AUTO_NAME, "");
            p.displayClientMessage(Component.literal("行き先がない（座標を入れるか「登録」しよう）").withStyle(ChatFormatting.RED), true);
            return;
        }
        if (action != 0) {
            autoIndex = Math.floorMod(autoIndex + action, pts.size());
            entityData.set(AUTO, false);
        } else {
            Dest d = pts.get(Math.floorMod(autoIndex, pts.size()));
            startAuto(p, d.name, d.x, d.y, d.z, false);
        }
        entityData.set(AUTO_NAME, pts.get(Math.floorMod(autoIndex, pts.size())).name);
    }

    private void startAuto(ServerPlayer p, String name, int x, int y, int z, boolean ground) {
        entityData.set(AUTO_POS, new net.minecraft.core.BlockPos(x, y, z));
        entityData.set(AUTO_GROUND, ground);
        entityData.set(AUTO_NAME, name);
        entityData.set(AUTO, true);
        p.displayClientMessage(Component.literal("自動操縦：「" + name + "」へ出発（操縦すると一時的に手動になる）").withStyle(ChatFormatting.AQUA), true);
    }

    /** 座標を指定して出発 */
    public void autopilotTo(ServerPlayer p, int x, int z) {
        if (submarine() || !has(VehicleAttachment.AUTOPILOT)) return;
        if (Math.abs(x) > 30_000_000 || Math.abs(z) > 30_000_000) return;
        startAuto(p, "X " + x + " / Z " + z, x, (int) getY(), z, true);
    }

    /** 今いる場所を行き先に登録 */
    public void autopilotSave(ServerPlayer p) {
        if (submarine() || !has(VehicleAttachment.AUTOPILOT)) return;
        if (saved.size() >= SAVED_MAX) saved.remove(0);
        CompoundTag t = new CompoundTag();
        t.putString("name", "登録" + (saved.isEmpty() ? 1 : saved.get(saved.size() - 1).getInt("no") + 1));
        t.putInt("no", saved.isEmpty() ? 1 : saved.get(saved.size() - 1).getInt("no") + 1);
        t.putString("dim", level().dimension().location().toString());
        t.putInt("x", getBlockX());
        t.putInt("y", getBlockY());
        t.putInt("z", getBlockZ());
        saved.add(t);
        var pts = autoPoints();
        autoIndex = pts.size() - 1;
        entityData.set(AUTO_NAME, pts.get(autoIndex).name);
        p.displayClientMessage(Component.literal("「" + t.getString("name") + "」として登録した（X " + getBlockX() + " / Z " + getBlockZ() + "）").withStyle(ChatFormatting.GREEN), true);
    }

    private java.util.List<Dest> autoPoints() {
        if (!(level() instanceof ServerLevel sl)) return java.util.List.of();
        String dim = sl.dimension().location().toString();
        java.util.List<Dest> out = new java.util.ArrayList<>();
        for (var pt : com.chigusa.jsncraft.warp.WarpData.get(sl.getServer()).points)
            if (dim.equals(pt.dim)) out.add(new Dest(pt.name, (int) Math.floor(pt.x), (int) Math.floor(pt.y), (int) Math.floor(pt.z)));
        for (CompoundTag t : saved)
            if (dim.equals(t.getString("dim"))) out.add(new Dest(t.getString("name"), t.getInt("x"), t.getInt("y"), t.getInt("z")));
        return out;
    }

    private ListTag savedTag() {
        ListTag l = new ListTag();
        for (CompoundTag t : saved) l.add(t.copy());
        return l;
    }

    private void loadSaved(CompoundTag tag) {
        saved.clear();
        for (var e : tag.getList("saved", 10)) saved.add((CompoundTag) e);
    }

    // ================= みんなで釣り（潜水艦） =================

    /** 今釣りをしている乗客の数（操縦席は除く） */
    public int anglers() {
        int n = 0;
        for (Entity e : getPassengers()) if (e instanceof Player p && p.fishing != null && seatOf(p) != 0) n++;
        return n;
    }

    public boolean school() {
        return entityData.get(SCHOOL);
    }

    /** かかりやすさの上乗せ（魚群探知機・にぎわい・魚群） */
    public double fishBite() {
        if (!watercraft()) return 0;
        double b = has(VehicleAttachment.FISH_FINDER) ? 0.3 : 0;
        b += Math.min(0.4, 0.1 * Math.max(0, anglers() - 1));
        if (school()) b += 0.5;
        return b;
    }

    /** 良い魚の出やすさの上乗せ */
    public double fishZone() {
        if (!watercraft()) return 0;
        return (has(VehicleAttachment.FISH_FINDER) ? 0.15 : 0) + (school() ? 0.2 : 0);
    }

    private void tickSchool() {
        if (schoolTicks > 0) {
            if (--schoolTicks == 0) {
                entityData.set(SCHOOL, false);
                schoolCooldown = 20 * 180;
                for (Entity e : getPassengers()) if (e instanceof Player pl)
                    pl.displayClientMessage(Component.literal("魚群が去っていった…").withStyle(ChatFormatting.GRAY), true);
            } else if (tickCount % 5 == 0 && level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.BUBBLE_COLUMN_UP, getX(), getY() - 1.5, getZ(), 12, 1.5 + tier(), 0.5, 1.5 + tier(), 0.1);
            }
            return;
        }
        if (schoolCooldown > 0) { schoolCooldown--; return; }
        if (tickCount % 20 != 0 || !isInWater() || anglers() < 3) return;
        int chance = has(VehicleAttachment.FISH_FINDER) ? 60 : 120;   // 1秒ごとに 1/60（探知機あり）か 1/120
        if (random.nextInt(chance) != 0) return;
        schoolTicks = 20 * 30;
        entityData.set(SCHOOL, true);
        level().playSound(null, blockPosition(), SoundEvents.DOLPHIN_PLAY, SoundSource.NEUTRAL, 1.0F, 1.0F);
        for (Entity e : getPassengers()) if (e instanceof Player pl)
            pl.displayClientMessage(Component.literal("🐟 魚群が来た！ 30秒間入れ食い！").withStyle(ChatFormatting.GOLD), false);
    }

    private int hudTick;

    // ---- 先の土地のチェック（生成が追いつかないと重くなるので、まだなら減速） ----
    private void checkAhead() {
        Vec3 v = getDeltaMovement();
        double h = Math.sqrt(v.x * v.x + v.z * v.z);
        boolean brake = false;
        if (h > 0.2 && level() instanceof ServerLevel sl) {
            for (int d = 32; d <= 64 && !brake; d += 16) {
                int x = Mth.floor(getX() + v.x / h * d), z = Mth.floor(getZ() + v.z / h * d);
                if (!sl.hasChunk(x >> 4, z >> 4)) brake = true;
            }
        }
        if (brake != entityData.get(BRAKE)) {
            entityData.set(BRAKE, brake);
            if (brake && getControllingPassenger() instanceof ServerPlayer p)
                p.displayClientMessage(Component.literal("§7🌫 この先の土地を作っています…（少しゆっくり進みます）"), true);
        }
    }

    // ---- 宇宙エンジン：上の果てを越えると大気圏を抜けて、月と地上を行き来する ----
    private int spaceCooldown;
    private boolean spaceAsked;

    private int spaceLine() {
        return level().getMaxBuildHeight() + 8;
    }

    private void spaceTick(ServerPlayer pilot) {
        if (spaceCooldown > 0) spaceCooldown--;
        if (kind() != 0 || !has(VehicleAttachment.SPACE_ENGINE)) return;
        boolean fromMoon = com.chigusa.jsncraft.moon.ModMoon.isMoon(level());
        if (!fromMoon && !level().dimension().equals(Level.OVERWORLD)) return;
        if (getY() < spaceLine()) {
            spaceAsked = false;
            return;
        }
        if (spaceAsked || spaceCooldown > 0) return;
        spaceAsked = true;
        int need = maxFuel() / 2;
        if (fuel() < need) {
            pilot.displayClientMessage(Component.literal("§c燃料が足りない！大気圏を抜けるには、満タンの半分（" + need + "）必要"), false);
            setDeltaMovement(getDeltaMovement().x, -0.6, getDeltaMovement().z);
            spaceCooldown = 100;
            return;
        }
        if (fromMoon) {
            spaceGo(pilot.server.overworld());
            return;
        }
        List<String> dims = new java.util.ArrayList<>(), names = new java.util.ArrayList<>();
        for (ServerLevel l : pilot.server.getAllLevels()) {
            if (!com.chigusa.jsncraft.moon.ModMoon.isMoon(l)) continue;
            boolean main = l.dimension().equals(com.chigusa.jsncraft.moon.ModMoon.MOON);
            dims.add(main ? 0 : dims.size(), l.dimension().location().toString());
            names.add(main ? 0 : names.size(), main ? "🌕 月（ずっと残る月）" : "🌑 資源の月（" + l.dimension().location().getPath() + "）");
        }
        if (dims.isEmpty()) {
            pilot.displayClientMessage(Component.literal("§7月が見つからない…（月のディメンションがまだ無いみたい）"), true);
            return;
        }
        if (dims.size() == 1) {
            spaceChosen(pilot, dims.get(0));
            return;
        }
        net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(pilot, new SpacePayloads.Choose(getId(), dims, names));
    }

    /** 行き先が決まった（画面で選んだ／1つしかない） */
    public void spaceChosen(ServerPlayer pilot, String dim) {
        if (!has(VehicleAttachment.SPACE_ENGINE) || getY() < spaceLine() - 16) return;
        net.minecraft.resources.ResourceLocation id = net.minecraft.resources.ResourceLocation.tryParse(dim);
        if (id == null) return;
        ServerLevel dest = pilot.server.getLevel(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, id));
        if (dest == null || !com.chigusa.jsncraft.moon.ModMoon.isMoon(dest)) return;
        spaceGo(dest);
    }

    private void spaceGo(ServerLevel dest) {
        int need = maxFuel() / 2;
        if (fuel() < need) return;
        entityData.set(FUEL, fuel() - need);
        boolean toMoon = com.chigusa.jsncraft.moon.ModMoon.isMoon(dest);
        List<ServerPlayer> riders = new java.util.ArrayList<>();
        for (Entity e : getPassengers()) if (e instanceof ServerPlayer sp) riders.add(sp);
        double y = dest.getMaxBuildHeight() - 24;
        net.minecraft.world.level.portal.DimensionTransition t = new net.minecraft.world.level.portal.DimensionTransition(dest,
                new Vec3(getX(), y, getZ()), Vec3.ZERO, getYRot(), getXRot(), net.minecraft.world.level.portal.DimensionTransition.DO_NOTHING);
        Entity moved = changeDimension(t);
        if (moved instanceof Airship a) {
            a.spaceCooldown = 200;
            a.spaceAsked = true;
        }
        for (ServerPlayer p : riders) {
            p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket(10, 50, 20));
            p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket(Component.literal(toMoon ? "§b大気圏を抜けた！" : "§a地球に帰ってきた！")));
            p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket(Component.literal(toMoon ? "§7月の上空に着いた。ゆっくり降りよう" : "§7地上の上空に着いた")));
            p.playNotifySound(SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1F, toMoon ? 0.7F : 1.2F);
        }
    }
    private Vec3 lastPos = Vec3.ZERO;

    private void serverTick() {
        if (tickCount % 10 == 0 || tickCount < 3) refreshAttachments();
        if (watercraft()) tickSchool();
        if (ship()) shipTick();
        // 燃料の枠から燃料を補給
        ItemStack f = items.getItem(0);
        int fuel = fuel();
        int max = maxFuel();
        if (!f.isEmpty()) {
            int burn = f.getBurnTime(RecipeType.SMELTING);
            if (burn > 0 && fuel + burn <= max) {
                ItemStack rem = f.getCraftingRemainingItem();
                f.shrink(1);
                if (f.isEmpty() && !rem.isEmpty()) items.setItem(0, rem);
                fuel += burn;
                entityData.set(FUEL, fuel);
            }
        }
        boolean sub = submarine();
        // ソーラー帆：晴れた昼、空の下で少しずつ回復
        if (!sub && has(VehicleAttachment.SOLAR) && tickCount % 2 == 0 && fuel < max && level().isDay() && !level().isRaining()
                && level().canSeeSky(blockPosition().above(3))) entityData.set(FUEL, ++fuel);
        // 潜水艦：乗っている人は息が続く
        if (sub) for (Entity e : getPassengers()) if (e instanceof LivingEntity le) le.setAirSupply(le.getMaxAirSupply());
        // 探照灯：乗っている人に暗視
        if (has(VehicleAttachment.SEARCHLIGHT) && tickCount % 40 == 0)
            for (Entity e : getPassengers()) if (e instanceof LivingEntity le)
                le.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.NIGHT_VISION, 20 * 13, 0, true, false, true));
        // 回収ネット
        if (has(VehicleAttachment.NET) && tickCount % 10 == 0) collectItems();
        // 荷物入れが小さくなったら、はみ出た荷物を空いている所へ（無ければ落とす）
        if (tickCount % 40 == 0) tidyCargo();
        // 魚群探知機
        if (watercraft() && has(VehicleAttachment.FISH_FINDER) && tickCount % 40 == 0)
            entityData.set(FISH, level().getEntitiesOfClass(net.minecraft.world.entity.animal.AbstractFish.class, getBoundingBox().inflate(24)).size());

        // 操縦して動いていれば燃料を使う
        boolean moving = position().distanceToSqr(lastPos) > 0.0004;
        lastPos = position();
        if (getControllingPassenger() instanceof ServerPlayer pilot) {
            boolean floating = ship() ? false : sub ? isInWater() : !onGround();   // 船は浮いているだけなら燃料を使わない
            if (fuel > 0) {
                int use = 0;
                if (moving) use = entityData.get(BRAKE) && tickCount % 2 == 0 ? 0 : 1 + (boosting() ? boosterLevel() + 1 : 0);   // 減速中は燃料もゆっくり
                else if (floating && !has(VehicleAttachment.ANCHOR) && tickCount % 2 == 0) use = 1;   // ホバリングは半分（錨があれば使わない）
                if (use > 0) entityData.set(FUEL, fuel = Math.max(0, fuel - use));
            }
            if (fuel <= 0 && boosting()) entityData.set(BOOSTING, false);
            if (tickCount % 10 == 0) checkAhead();
            spaceTick(pilot);
            // 自動操縦：着いたら止める
            if (autoOn()) {
                net.minecraft.core.BlockPos g = entityData.get(AUTO_POS);
                double dx = g.getX() + 0.5 - getX(), dz = g.getZ() + 0.5 - getZ();
                boolean ground = entityData.get(AUTO_GROUND);
                boolean landed = ground ? !level().getBlockState(blockPosition().below()).getCollisionShape(level(), blockPosition().below()).isEmpty() || onGround()
                        : Math.abs(g.getY() + 1 - getY()) < 3;
                if (dx * dx + dz * dz < 9 && landed) {
                    entityData.set(AUTO, false);
                    for (Entity e : getPassengers()) if (e instanceof Player pl)
                        pl.displayClientMessage(Component.literal("自動操縦：「" + autoName() + "」に着いた").withStyle(ChatFormatting.GREEN), false);
                    level().playSound(null, blockPosition(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.NEUTRAL, 1.0F, 1.2F);
                }
            }
            if (++hudTick % 10 == 0) pilot.displayClientMessage(hud(fuel, max), true);
            if (moving && tickCount % 16 == 0 && fuel > 0)
                level().playSound(null, getX(), getY(), getZ(), SoundEvents.MINECART_RIDING, SoundSource.NEUTRAL, 0.15F, 0.6F + tier() * 0.1F);
        } else if (boosting()) entityData.set(BOOSTING, false);
        // 操縦していない人にも魚の数を見せる
        if (watercraft() && has(VehicleAttachment.FISH_FINDER) && tickCount % 20 == 0)
            for (Entity e : getPassengers()) if (e instanceof ServerPlayer sp && e != getControllingPassenger())
                if (sp.fishing == null) sp.displayClientMessage(Component.literal("🐟 近くの魚 " + fishNearby() + " 匹" + (school() ? "  魚群！" : "")).withStyle(ChatFormatting.AQUA), true);
    }

    private Component hud(int fuel, int max) {
        if (fuel <= 0)
            return Component.literal(submarine() ? "⛽ 燃料切れ…ゆっくり浮かんでいく（しゃがんで右クリックで燃料を入れよう）"
                    : ship() ? "⛽ 燃料切れ…とてもゆっくりしか進めない（しゃがんで右クリックで燃料を入れよう）"
                    : "⛽ 燃料切れ…ゆっくり降りていく（しゃがんで右クリックで燃料を入れよう）").withStyle(ChatFormatting.RED);
        int bars = Math.max(0, Math.min(10, (int) Math.ceil(10.0 * fuel / Math.max(1, max))));   // 予備タンクを外して上限を超えていても10まで
        int sec = fuel / 20;
        net.minecraft.network.chat.MutableComponent c = Component.literal("⛽ 燃料 ").withStyle(ChatFormatting.GOLD).append(Component.literal("■".repeat(bars)).withStyle(ChatFormatting.YELLOW))
                .append(Component.literal("■".repeat(10 - bars)).withStyle(ChatFormatting.DARK_GRAY)).append(Component.literal(String.format(" %d:%02d", sec / 60, sec % 60)).withStyle(ChatFormatting.WHITE));
        if (ship()) c.append(Component.literal("  ⚙" + THROTTLE_NAME[shownThrottle + 1]).withStyle(shownThrottle == 0 ? ChatFormatting.GRAY : ChatFormatting.GREEN));
        if (boosting()) c.append(Component.literal("  🔥ブースト").withStyle(ChatFormatting.RED));
        if (autoOn()) {
            net.minecraft.core.BlockPos g = entityData.get(AUTO_POS);
            int d = (int) Math.sqrt(Math.pow(g.getX() + 0.5 - getX(), 2) + Math.pow(g.getZ() + 0.5 - getZ(), 2));
            c.append(Component.literal("  🧭" + autoName() + " " + d + "m").withStyle(ChatFormatting.AQUA));
        }
        if (watercraft() && has(VehicleAttachment.FISH_FINDER)) c.append(Component.literal("  🐟" + fishNearby()).withStyle(ChatFormatting.AQUA));
        if (school()) c.append(Component.literal("  魚群！").withStyle(ChatFormatting.GOLD));
        return c;
    }

    // ---- 船のアタッチメント ----
    @Nullable private net.minecraft.core.BlockPos lightPos;

    private void shipTick() {
        if (!(level() instanceof ServerLevel sl)) return;
        boolean moving = getDeltaMovement().horizontalDistanceSqr() > 0.002;
        // 漁網：進んでいる間、20秒ごとに 60% で魚が入る
        if (has(VehicleAttachment.FISH_NET) && moving && isInWater() && tickCount % 400 == 0 && random.nextFloat() < 0.6F) {
            var table = sl.getServer().reloadableRegistries().getLootTable(net.minecraft.world.level.storage.loot.BuiltInLootTables.FISHING_FISH);
            var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(sl)
                    .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, position())
                    .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.TOOL, new ItemStack(net.minecraft.world.item.Items.FISHING_ROD))
                    .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.FISHING);
            for (ItemStack st : table.getRandomItems(params)) {
                insertCargo(st);
                if (!st.isEmpty()) spawnAtLocation(st);
            }
            sl.playSound(null, blockPosition(), SoundEvents.FISHING_BOBBER_SPLASH, SoundSource.NEUTRAL, 0.6F, 1.0F);
        }
        // 砕氷装置：前の氷を割る
        if (has(VehicleAttachment.ICEBREAKER) && tickCount % 2 == 0) {
            float yaw = getYRot() * Mth.DEG_TO_RAD;
            Vec3 fwd = new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw));
            Vec3 side = new Vec3(fwd.z, 0, -fwd.x);
            double reach = getBbWidth() / 2 + 1.2;
            int half = (int) Math.ceil(getBbWidth() / 2);
            for (int w = -half; w <= half; w++)
                for (int dy = -1; dy <= 1; dy++) {
                    Vec3 at = position().add(fwd.scale(reach)).add(side.scale(w)).add(0, dy + 0.2, 0);
                    net.minecraft.core.BlockPos bp = net.minecraft.core.BlockPos.containing(at);
                    net.minecraft.world.level.block.state.BlockState st = sl.getBlockState(bp);
                    if (st.is(net.minecraft.tags.BlockTags.ICE)) {
                        sl.levelEvent(2001, bp, net.minecraft.world.level.block.Block.getId(st));
                        sl.setBlock(bp, net.minecraft.world.level.block.Blocks.WATER.defaultBlockState(), 3);
                    }
                }
        }
        // 船灯：船の上に見えない光を置く
        if (tickCount % 5 == 0) {
            net.minecraft.core.BlockPos want = has(VehicleAttachment.SHIP_LAMP) ? net.minecraft.core.BlockPos.containing(getX(), getY() + 1.5, getZ()) : null;
            if (want != null && want.equals(lightPos)) return;
            clearLight();
            if (want != null && sl.getBlockState(want).isAir()) {
                sl.setBlock(want, net.minecraft.world.level.block.Blocks.LIGHT.defaultBlockState().setValue(net.minecraft.world.level.block.LightBlock.LEVEL, 15), 3);
                lightPos = want;
            }
        }
    }

    private void clearLight() {
        if (lightPos != null && !level().isClientSide && level().getBlockState(lightPos).is(net.minecraft.world.level.block.Blocks.LIGHT))
            level().setBlock(lightPos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
        lightPos = null;
    }

    @Override
    public void remove(RemovalReason reason) {
        if (reason != RemovalReason.UNLOADED_TO_CHUNK && reason != RemovalReason.UNLOADED_WITH_PLAYER) clearLight();
        super.remove(reason);
    }

    /** アタッチメントの枠を読み直す */
    private void refreshAttachments() {
        int mask = 0;
        for (int i = 0; i < tier(); i++) {
            ItemStack st = items.getItem(ATTACH_START + i);
            if (st.getItem() instanceof AttachmentItem ai && ai.kind().fits(kind(), tier())) mask |= ai.kind().bit();
        }
        // 枠より後ろ（段階が下がった等）に入っている物は荷物へ
        for (int i = tier(); i < 3; i++) {
            ItemStack st = items.getItem(ATTACH_START + i);
            if (!st.isEmpty()) {
                items.setItem(ATTACH_START + i, ItemStack.EMPTY);
                spawnAtLocation(st);
            }
        }
        if (entityData.get(ATTACH) != mask) {
            entityData.set(ATTACH, mask);
            if ((mask & VehicleAttachment.AUTOPILOT.bit()) == 0) entityData.set(AUTO, false);
            else if (autoName().isEmpty()) {
                var pts = autoPoints();
                if (!pts.isEmpty()) entityData.set(AUTO_NAME, pts.get(Math.floorMod(autoIndex, pts.size())).name);
            }
        }
    }

    private void collectItems() {
        for (net.minecraft.world.entity.item.ItemEntity ie : level().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, getBoundingBox().inflate(4, 3, 4))) {
            if (ie.hasPickUpDelay() || !ie.isAlive()) continue;
            ItemStack st = ie.getItem().copy();
            int before = st.getCount();
            insertCargo(st);
            if (st.getCount() != before) {
                if (st.isEmpty()) ie.discard();
                else ie.setItem(st);
                level().playSound(null, ie.getX(), ie.getY(), ie.getZ(), SoundEvents.ITEM_PICKUP, SoundSource.NEUTRAL, 0.2F, 1.4F);
            }
        }
    }

    /** 荷物入れ（見えている枠）に入れる。入らなかった分は stack に残る */
    private void insertCargo(ItemStack st) {
        int n = cargoSlots();
        for (int i = 1; i <= n && !st.isEmpty(); i++) {
            ItemStack in = items.getItem(i);
            if (!in.isEmpty() && ItemStack.isSameItemSameComponents(in, st) && in.getCount() < in.getMaxStackSize()) {
                int move = Math.min(st.getCount(), in.getMaxStackSize() - in.getCount());
                in.grow(move);
                st.shrink(move);
            }
        }
        for (int i = 1; i <= n && !st.isEmpty(); i++) {
            if (items.getItem(i).isEmpty()) {
                items.setItem(i, st.copy());
                st.setCount(0);
            }
        }
        items.setChanged();
    }

    private void tidyCargo() {
        for (int i = cargoSlots() + 1; i <= CARGO_MAX; i++) {
            ItemStack st = items.getItem(i);
            if (st.isEmpty()) continue;
            items.setItem(i, ItemStack.EMPTY);
            ItemStack rest = st.copy();
            insertCargo(rest);
            if (!rest.isEmpty()) spawnAtLocation(rest);
        }
    }

    // ================= 保存 =================

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("tier", tier());
        tag.putInt("fuel", fuel());
        tag.putInt("balloon", balloonColor());
        tag.putInt("hull", hullColor());
        tag.putBoolean("glint", hullGlint());
        tag.putBoolean("sparkle", entityData.get(SPARKLE));
        if (owner != null) tag.putUUID("owner", owner);
        ContainerHelper.saveAllItems(tag, items.getItems(), registryAccess());
        tag.putInt("auto_index", autoIndex);
        tag.putBoolean("auto", autoOn());
        tag.putLong("auto_pos", entityData.get(AUTO_POS).asLong());
        tag.putString("auto_name", autoName());
        tag.putBoolean("auto_ground", entityData.get(AUTO_GROUND));
        tag.put("saved", savedTag());
        if (lightPos != null) tag.putLong("light", lightPos.asLong());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        entityData.set(TIER, Math.max(1, tag.getInt("tier")));
        entityData.set(FUEL, tag.getInt("fuel"));
        if (tag.contains("balloon")) entityData.set(BALLOON, tag.getInt("balloon"));
        if (tag.contains("hull")) entityData.set(HULL, tag.getInt("hull"));
        entityData.set(GLINT, tag.getBoolean("glint"));
        entityData.set(SPARKLE, tag.getBoolean("sparkle"));
        owner = tag.hasUUID("owner") ? tag.getUUID("owner") : null;
        items.clearContent();
        ContainerHelper.loadAllItems(tag, items.getItems(), registryAccess());
        autoIndex = tag.getInt("auto_index");
        entityData.set(AUTO, tag.getBoolean("auto"));
        entityData.set(AUTO_POS, net.minecraft.core.BlockPos.of(tag.getLong("auto_pos")));
        entityData.set(AUTO_NAME, tag.getString("auto_name"));
        entityData.set(AUTO_GROUND, tag.getBoolean("auto_ground"));
        loadSaved(tag);
        if (tag.contains("light")) lightPos = net.minecraft.core.BlockPos.of(tag.getLong("light"));
        refreshDimensions();
    }

    public static List<Vec3> seatsOf(int tier) {
        return List.of(SEATS[Math.max(1, Math.min(3, tier)) - 1]);
    }
}
