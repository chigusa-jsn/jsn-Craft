package com.chigusa.jsncraft.data;

import com.chigusa.jsncraft.JsnCraft;
import com.chigusa.jsncraft.quest.PlayerQuestData;
import com.chigusa.jsncraft.stat.PlayerResources;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Supplier;

public final class ModAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, JsnCraft.MODID);

    /** プレイヤーの職業データ。セーブされ、死んでも消えない。 */
    public static final Supplier<AttachmentType<PlayerJobData>> JOB_DATA = ATTACHMENT_TYPES.register(
            "job_data",
            () -> AttachmentType.builder(() -> new PlayerJobData())
                    .serialize(PlayerJobData.CODEC)
                    .copyOnDeath()
                    .build());

    /** 今のマナとスタミナ。セーブされる。死んだら満タンからやり直し。 */
    public static final Supplier<AttachmentType<PlayerResources>> RESOURCES = ATTACHMENT_TYPES.register(
            "resources",
            () -> AttachmentType.builder(() -> new PlayerResources())
                    .serialize(PlayerResources.CODEC)
                    .build());

    /** 依頼の受注・達成状況と、もらった肩書。死んでも消えない。 */
    public static final Supplier<AttachmentType<PlayerQuestData>> QUESTS = ATTACHMENT_TYPES.register(
            "quests",
            () -> AttachmentType.builder(() -> new PlayerQuestData())
                    .serialize(PlayerQuestData.CODEC)
                    .copyOnDeath()
                    .build());

    /** スキルバーにセットしたスキル。死んでも消えない。 */
    public static final Supplier<AttachmentType<com.chigusa.jsncraft.skill.PlayerSkillData>> SKILLS = ATTACHMENT_TYPES.register(
            "skills",
            () -> AttachmentType.builder(() -> new com.chigusa.jsncraft.skill.PlayerSkillData())
                    .serialize(com.chigusa.jsncraft.skill.PlayerSkillData.CODEC)
                    .copyOnDeath()
                    .build());

    /** 魚図鑑（釣った数と最大サイズ）。死んでも消えない。 */
    public static final Supplier<AttachmentType<com.chigusa.jsncraft.fishing.FishDexData>> FISH_DEX = ATTACHMENT_TYPES.register(
            "fish_dex",
            () -> AttachmentType.builder(() -> new com.chigusa.jsncraft.fishing.FishDexData())
                    .serialize(com.chigusa.jsncraft.fishing.FishDexData.CODEC)
                    .copyOnDeath()
                    .build());

    /** ログインボーナス。死んでも消えない。 */
    public static final Supplier<AttachmentType<com.chigusa.jsncraft.loginbonus.LoginBonusData>> LOGIN_BONUS = ATTACHMENT_TYPES.register(
            "login_bonus",
            () -> AttachmentType.builder(() -> new com.chigusa.jsncraft.loginbonus.LoginBonusData())
                    .serialize(com.chigusa.jsncraft.loginbonus.LoginBonusData.CODEC)
                    .copyOnDeath()
                    .build());

    /** モンスター図鑑とフィギュア図鑑。死んでも消えない。 */
    public static final Supplier<AttachmentType<com.chigusa.jsncraft.dex.MonsterDexData>> MONSTER_DEX = ATTACHMENT_TYPES.register(
            "monster_dex",
            () -> AttachmentType.builder(() -> new com.chigusa.jsncraft.dex.MonsterDexData())
                    .serialize(com.chigusa.jsncraft.dex.MonsterDexData.CODEC)
                    .copyOnDeath()
                    .build());

    /** 料理図鑑（作った数と最高の★）。中身は魚図鑑と同じ形。死んでも消えない。 */
    public static final Supplier<AttachmentType<com.chigusa.jsncraft.fishing.FishDexData>> DISH_DEX = ATTACHMENT_TYPES.register(
            "dish_dex",
            () -> AttachmentType.builder(() -> new com.chigusa.jsncraft.fishing.FishDexData())
                    .serialize(com.chigusa.jsncraft.fishing.FishDexData.CODEC)
                    .copyOnDeath()
                    .build());

    /** かくし職業（解放した職業・条件の数・墓標・魂）。死んでも消えない。 */
    public static final Supplier<AttachmentType<com.chigusa.jsncraft.secret.SecretData>> SECRETS = ATTACHMENT_TYPES.register(
            "secrets",
            () -> AttachmentType.builder(() -> new com.chigusa.jsncraft.secret.SecretData())
                    .serialize(com.chigusa.jsncraft.secret.SecretData.CODEC)
                    .copyOnDeath()
                    .build());

    private ModAttachments() {}
}
