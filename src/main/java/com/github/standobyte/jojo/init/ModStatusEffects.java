package com.github.standobyte.jojo.init;

import java.util.HashSet;
import java.util.Set;

import org.jetbrains.annotations.ApiStatus;

import com.github.standobyte.jojo.core.JojoMod;
import com.github.standobyte.jojo.customobjects.StatusEffectModified;
import com.github.standobyte.jojo.mechanics.BleedingEffect;
import com.github.standobyte.jojo.mechanics.resolve.ResolveModeEffect;
import com.github.standobyte.jojo.mechanics.standmeteorite.StandVirusEffect;
import com.github.standobyte.jojo.mechanics.sunburn.HamonSpreadStatusEffect;
import com.github.standobyte.jojo.mechanics.sunburn.SunBurnStatusEffect;
import com.github.standobyte.jojo.util.functions.AttributeUtil.BooleanAttributeUtil;
import com.github.standobyte.jojoimpl.stands.crazydiamond.CrazyDMishealingPunchInput;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ClientboundRemoveMobEffectPacket;
import net.minecraft.network.protocol.game.ClientboundUpdateMobEffectPacket;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

@EventBusSubscriber(modid = JojoMod.MOD_ID)
public class ModStatusEffects {
	public static final DeferredRegister<MobEffect> STATUS_EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, JojoMod.MOD_ID);


	/* For addon devs - if you want your custom potion effect to also be synched to other players, 
	 * you don't have to copypaste THE ENTIRE system, just add your effect holder to this set (like in the `afterRegister` method below)
	 */
	public static final Set<Holder<? extends MobEffect>> TRACKED_EFFECTS = new HashSet<>();

	public static final DeferredHolder<MobEffect, ResolveModeEffect> RESOLVE = STATUS_EFFECTS.register("resolve", 
			id -> new ResolveModeEffect(MobEffectCategory.BENEFICIAL, 0xC6151F));

	public static final DeferredHolder<MobEffect, BleedingEffect> BLEEDING = STATUS_EFFECTS.register("bleeding", 
			id -> new BleedingEffect(MobEffectCategory.HARMFUL, 0x990000));

	public static final DeferredHolder<MobEffect, SunBurnStatusEffect> VAMPIRE_SUN_BURN = STATUS_EFFECTS.register("sun_burn", 
			id -> new SunBurnStatusEffect(MobEffectCategory.HARMFUL, 0x484D48));

	public static final DeferredHolder<MobEffect, HamonSpreadStatusEffect> HAMON_SPREAD = STATUS_EFFECTS.register("hamon_spread", 
			id -> new HamonSpreadStatusEffect(MobEffectCategory.HARMFUL, 0xFFC10A));

	public static final DeferredHolder<MobEffect, StandVirusEffect> STAND_VIRUS = STATUS_EFFECTS.register("stand_virus",
			id -> new StandVirusEffect(MobEffectCategory.HARMFUL, 0xC10019));

	public static final DeferredHolder<MobEffect, MobEffect> SPIRIT_VISION = STATUS_EFFECTS.register("spirit_vision", 
			id -> new StatusEffectModified(MobEffectCategory.BENEFICIAL, 0x8E45FF)
					.setUncurable().setDisableCreeperLinger()
					.addAttributeModifier(ModEntityAttributes.CAN_SEE_STANDS, JojoMod.resLoc("effect.spirit_vision"), 
							BooleanAttributeUtil.TRUE_MODIFIER_VAL, BooleanAttributeUtil.TRUE_MODIFIER_OP));

	public static final DeferredHolder<MobEffect, MobEffect> MISHEALED_FACE = STATUS_EFFECTS.register("mishealed_face",
			id -> new StatusEffectModified(MobEffectCategory.HARMFUL).setUncurable().setDisableCreeperLinger());

	public static final DeferredHolder<MobEffect, MobEffect> MISHEALED_ARMS = STATUS_EFFECTS.register("mishealed_arms",
			id -> CrazyDMishealingPunchInput.addMishealedArmsModifier(
					new StatusEffectModified(MobEffectCategory.HARMFUL).setUncurable().setDisableCreeperLinger()));

	public static final DeferredHolder<MobEffect, MobEffect> MISHEALED_LEGS = STATUS_EFFECTS.register("mishealed_legs",
			id -> CrazyDMishealingPunchInput.addMishealedLegsModifier(
					new StatusEffectModified(MobEffectCategory.HARMFUL).setUncurable().setDisableCreeperLinger()));
	

	@SubscribeEvent
	public static void afterRegister(FMLCommonSetupEvent event) {
		event.enqueueWork(() -> {
			TRACKED_EFFECTS.add(RESOLVE);
			TRACKED_EFFECTS.add(BLEEDING);
			TRACKED_EFFECTS.add(STAND_VIRUS);
			TRACKED_EFFECTS.add(MISHEALED_FACE);
			TRACKED_EFFECTS.add(MISHEALED_ARMS);
			TRACKED_EFFECTS.add(MISHEALED_LEGS);
		});
	}
	
	
	@ApiStatus.Internal
	public static void trackAddEffect(MobEffectInstance effectInstance, LivingEntity entity) {
		if (!entity.level().isClientSide() && TRACKED_EFFECTS.contains(effectInstance.getEffect())) {
			((ServerChunkCache) entity.getCommandSenderWorld().getChunkSource()).broadcast(entity, 
					new ClientboundUpdateMobEffectPacket(entity.getId(), effectInstance, false));
		}
	}

	@ApiStatus.Internal
	public static void trackRemoveEffect(Holder<MobEffect> effect, LivingEntity entity) {
		if (!entity.level().isClientSide() && TRACKED_EFFECTS.contains(effect)) {
			((ServerChunkCache) entity.getCommandSenderWorld().getChunkSource()).broadcast(entity, 
					new ClientboundRemoveMobEffectPacket(entity.getId(), effect));
		}
	}

	@SubscribeEvent
	public static void syncTrackedEffects(PlayerEvent.StartTracking event) {
		if (event.getTarget() instanceof LivingEntity tracked) {
			ServerPlayer player = (ServerPlayer) event.getEntity();
			for (MobEffectInstance effectInstance : tracked.getActiveEffectsMap().values()) {
				if (TRACKED_EFFECTS.contains(effectInstance.getEffect())) {
					player.connection.send(new ClientboundUpdateMobEffectPacket(tracked.getId(), effectInstance, false));
				}
			}
		}
	}


//	@SubscribeEvent(priority = EventPriority.LOWEST)
//	public static void onPotionAdded(MobEffectEvent.Added event) {
//		LivingEntity entity = event.getEntity();
//		MobEffectInstance effectInstance = event.getEffectInstance();
////		EntityStandType.giveEffectSharedWithStand(entity, effectInstance);
//
//		if (!entity.level().isClientSide()) {
//			trackAddEffect(effectInstance, entity);
////			if (entity instanceof ServerPlayer) {
////				Holder<MobEffect> effect = effectInstance.getEffect();
////				if (effect == ModStatusEffects.RESOLVE.get()) {
////					PacketManager.sendToClient(new ResolveEffectStartPacket(effectInstance.getAmplifier()), (ServerPlayerEntity) entity);
////				}
////			}
////			if (effectInstance.getEffect() == ModStatusEffects.BLEEDING.get()) {
////				int effectLvl = effectInstance.getAmplifier();
////				MobEffectInstance prevEffect = entity.getEffect(effectInstance.getEffect());
////				if (prevEffect == null || prevEffect.getAmplifier() < effectLvl) {
////					BleedingEffect.onAddedBleeding(entity, effectLvl);
////				}
////			}
//		}
//	}
//
//	@SubscribeEvent(priority = EventPriority.LOWEST)
//	public static void trackedPotionRemoved(MobEffectEvent.Remove event) {
////		EntityStandType.removeEffectSharedWithStand(event.getEntityLiving(), event.getPotion());
//
//		LivingEntity entity = event.getEntity();
//		MobEffectInstance effect = event.getEffectInstance();
//		if (effect != null) {
//			trackRemoveEffect(effect.getEffect(), entity);
//		}
//	}
//
//    @SubscribeEvent(priority = EventPriority.LOWEST)
//    public static void trackedPotionExpired(MobEffectEvent.Expired event) {
////        EntityStandType.removeEffectSharedWithStand(event.getEntityLiving(), event.getPotionEffect().getEffect());
//        
//        LivingEntity entity = event.getEntity();
//		MobEffectInstance effect = event.getEffectInstance();
//		trackRemoveEffect(effect.getEffect(), entity);
//    }
}
