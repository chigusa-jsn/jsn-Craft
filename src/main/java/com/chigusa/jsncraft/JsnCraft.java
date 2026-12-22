package com.chigusa.jsncraft;

import com.chigusa.jsncraft.data.ModAttachments;
import com.chigusa.jsncraft.network.ModNetwork;
import com.chigusa.jsncraft.npc.ModEntities;
import com.chigusa.jsncraft.stat.ModAttributes;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;

@Mod(JsnCraft.MODID)
public class JsnCraft {
    public static final String MODID = "jsn_craft";
    public static final Logger LOGGER = LogUtils.getLogger();

    public JsnCraft(IEventBus modEventBus, ModContainer modContainer) {
        // プレイヤーに職業データをくっつける仕組みを登録
        ModAttachments.ATTACHMENT_TYPES.register(modEventBus);
        // マナ・スタミナなど、jsn-Craft の能力値を登録
        ModAttributes.ATTRIBUTES.register(modEventBus);
        // 受付嬢NPCとスポーンエッグ
        ModEntities.ENTITY_TYPES.register(modEventBus);
        com.chigusa.jsncraft.fishing.FishItems.init(); // 魚アイテム
        com.chigusa.jsncraft.fishing.FishParts.init(); // 包丁・鱗・ヒレ・切り身・魚粉
        com.chigusa.jsncraft.fishing.FishShopReg.init(); // 魚屋
        com.chigusa.jsncraft.fishing.deco.FishDeco.init(); // 水槽・魚拓
        com.chigusa.jsncraft.smithing.ModSmithing.init(); // 鍛冶台と強化石（登録先は調理台と共通なので先に読み込む）
        com.chigusa.jsncraft.enchanting.ModEnchanting.init(); // 魔紋の祭壇と魔紋の書
        com.chigusa.jsncraft.alchemy.ModAlchemy.init(); // 調合台と薬
        com.chigusa.jsncraft.jewelry.ModJewelry.init(); // 細工台と宝石・装飾品
        com.chigusa.jsncraft.ranch.ModRanch.init(); // エサ箱と畜産物
        com.chigusa.jsncraft.weapon.ModWeapons.init(); // 職業武器と鍛冶型
        com.chigusa.jsncraft.endworld.ModEnd.init(); // エンドの新しい素材（虚銀・虚晶）
        com.chigusa.jsncraft.weapon.evo.EvoTable.init(); // 進化台と刀の分岐ツリー
        com.chigusa.jsncraft.beast.ModBeasts.init(); // 獣使いの相棒
        com.chigusa.jsncraft.necro.ModNecro.init(); // ネクロマンサー（死霊の書・しもべ）
        com.chigusa.jsncraft.armor.ModArmor.init(); // 戦闘職の服
        com.chigusa.jsncraft.casino.ModCasino.init(); // カジノ
        com.chigusa.jsncraft.gacha.ModGacha.init(); // ガチャガチャ
        com.chigusa.jsncraft.card.ModCards.init(); // カード
        com.chigusa.jsncraft.wheel.ModWheel.init(); // ビッグホイール
        com.chigusa.jsncraft.race.ModRace.init(); // 競馬
        com.chigusa.jsncraft.stall.ModStall.init(); // 露店
        com.chigusa.jsncraft.npc.FestivalFoods.init(); // 屋台の食べ物
        com.chigusa.jsncraft.festival.ModFestival.init(); // 縁日の遊び屋台
        com.chigusa.jsncraft.chinchiro.ModChinchiro.init(); // チンチロ対戦
        com.chigusa.jsncraft.chohan.ModChohan.init(); // 丁半博打
        com.chigusa.jsncraft.armor.ModArmor.MATERIALS.register(modEventBus);
        com.chigusa.jsncraft.down.ModGraves.init(); // 墓
        com.chigusa.jsncraft.affix.ModAffix.init(); // ハクスラ装備（かけら・工房の親方）
        com.chigusa.jsncraft.rare.ModRare.init(); // レアなクリーパー
        com.chigusa.jsncraft.affix.AffixDrops.register(modEventBus); // 宝箱に未鑑定の装備
        com.chigusa.jsncraft.tower.ModTowers.register(modEventBus); // 試練の塔
        com.chigusa.jsncraft.endworld.ModEndStructures.register(modEventBus); // エンドの島の建物
        com.chigusa.jsncraft.buff.BuffEffects.register(modEventBus); // スキルの強化を見せるエフェクト
        com.chigusa.jsncraft.cooking.ModCooking.register(modEventBus); // 調理台と料理
        com.chigusa.jsncraft.farming.ModCrops.register(modEventBus); // 新しい作物と食材
        com.chigusa.jsncraft.moon.ModMoon.register(modEventBus); // 月（新ディメンション）
        ModTabs.init(); // クリエイティブのタブ（突然変異のスポーンエッグもここ）
        ModEntities.ITEMS.register(modEventBus);
        ModTabs.TABS.register(modEventBus);
        // スキル用の専用エフェクト
        com.chigusa.jsncraft.vfx.ModParticles.PARTICLE_TYPES.register(modEventBus);
        com.chigusa.jsncraft.sound.ModSounds.SOUNDS.register(modEventBus);
        // サーバー→クライアントへ職業情報を送る通信を登録
        modEventBus.addListener(ModNetwork::register);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }
}
