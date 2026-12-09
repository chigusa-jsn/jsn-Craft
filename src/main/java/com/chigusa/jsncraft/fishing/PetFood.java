package com.chigusa.jsncraft.fishing;

import com.chigusa.jsncraft.JsnCraft;
import com.chigusa.jsncraft.beast.PetCommon;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.animal.Ocelot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * 相棒のごはん：自分の相棒（ビーストテイマーの相棒・しつけた動物）に魚や切り身をあげると、
 * 体力が回復して、しばらく強く・速くなる。魚のランクが高いほど長く効く。
 */
@EventBusSubscriber(modid = JsnCraft.MODID)
public final class PetFood {
    @SubscribeEvent
    public static void onInteract(PlayerInteractEvent.EntityInteract e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !(e.getTarget() instanceof LivingEntity pet)) return;
        ItemStack food = e.getItemStack();
        boolean jsnFish = food.getItem() instanceof FishItems.FishItem;
        boolean fillet = false;
        for (var f : FishParts.FILLETS) if (food.is(f.get())) fillet = true;
        boolean vanillaFish = KitchenKnifeItem.isFish(food) && !jsnFish;
        if (!jsnFish && !fillet && !vanillaFish) return;
        boolean mine = p.getUUID().equals(PetCommon.ownerId(pet)) || (pet instanceof TamableAnimal t && t.isOwnedBy(p));
        if (!mine) return;
        if (vanillaFish && (pet instanceof Cat || pet instanceof Ocelot)) return;   // 猫にタラ・サケはいつもどおり（繁殖など）
        int rank = jsnFish ? ((FishItems.FishItem) food.getItem()).rank().ordinal() : 0;
        int sec = fillet ? 30 : 45 + rank * 30;
        pet.heal(fillet ? 3 : 4 + rank * 3);
        pet.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, sec * 20, rank >= 3 ? 1 : 0));
        pet.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, sec * 20, 0));
        pet.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 0));
        if (!p.getAbilities().instabuild) food.shrink(1);
        ServerLevel sl = p.serverLevel();
        sl.sendParticles(ParticleTypes.HEART, pet.getX(), pet.getY() + pet.getBbHeight() + 0.3, pet.getZ(), 4, 0.3, 0.2, 0.3, 0.05);
        sl.playSound(null, pet.blockPosition(), SoundEvents.GENERIC_EAT, SoundSource.NEUTRAL, 0.8F, 1.2F);
        e.setCancellationResult(InteractionResult.SUCCESS);
        e.setCanceled(true);
    }

    private PetFood() {}
}
