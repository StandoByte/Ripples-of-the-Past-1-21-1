package com.github.standobyte.jojo.init;

import java.util.Optional;
import java.util.function.IntFunction;
import java.util.function.Supplier;

import com.github.standobyte.jojo.core.JojoMod;
import com.github.standobyte.jojo.entityattachment.syncheddata.DataParameter;
import com.github.standobyte.jojo.subsystems.target.ActionTarget;
import com.github.standobyte.jojo.subsystems.target.TargetHitPart;
import com.github.standobyte.jojoimpl.stands._entitybase.StandEntityBarrageAbility;
import com.github.standobyte.jojoimpl.stands.crazydiamond.CrazyDHealAbility;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.syncher.EntityDataSerializer;
import net.minecraft.util.ByIdMap;
import net.minecraft.world.item.component.ResolvableProfile;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public class ModEntityDataSerializers {
	public static final DeferredRegister<EntityDataSerializer<?>> SERIALIZERS = DeferredRegister.create(NeoForgeRegistries.ENTITY_DATA_SERIALIZERS, JojoMod.MOD_ID);
	

	public static final Supplier<EntityDataSerializer<ActionTarget>> ACTION_TARGET = SERIALIZERS.register("action_target", 
			() -> new EntityDataSerializer<ActionTarget>() {
				@Override public StreamCodec<? super RegistryFriendlyByteBuf, ActionTarget> codec() { return ActionTarget.STREAM_CODEC_UNRESOLVED_ENTITY_ID; }
				@Override public ActionTarget copy(ActionTarget value) { return value.copy(); }
			});

	public static final Supplier<EntityDataSerializer<StandEntityBarrageAbility.BarrageVisuals>> BARRAGE_VISUALS = SERIALIZERS.register("barrage_visuals", 
			() -> new EntityDataSerializer<StandEntityBarrageAbility.BarrageVisuals>() {
				@Override public StreamCodec<? super RegistryFriendlyByteBuf, StandEntityBarrageAbility.BarrageVisuals> codec() { return StandEntityBarrageAbility.BarrageVisuals.STREAM_CODEC; }
				@Override public StandEntityBarrageAbility.BarrageVisuals copy(StandEntityBarrageAbility.BarrageVisuals value) { return value; }
			});

	public static final Supplier<EntityDataSerializer<CrazyDHealAbility.HealingAction.HealResult.Synched>> CD_HEAL_RESULT = SERIALIZERS.register("cd_heal_result", 
			() -> new EntityDataSerializer<CrazyDHealAbility.HealingAction.HealResult.Synched>() {
				@Override public StreamCodec<? super RegistryFriendlyByteBuf, CrazyDHealAbility.HealingAction.HealResult.Synched> codec() { return CrazyDHealAbility.HealingAction.HealResult.Synched.STREAM_CODEC; }
				@Override public CrazyDHealAbility.HealingAction.HealResult.Synched copy(CrazyDHealAbility.HealingAction.HealResult.Synched value) { return value.copy(); }
			});

	public static final Supplier<EntityDataSerializer<TargetHitPart>> HIT_BODY_PART = SERIALIZERS.register("enum_target_hit_part", 
			() -> enumSerializer(TargetHitPart.class));
	
	public static final Supplier<EntityDataSerializer<Optional<ResolvableProfile>>> RESOLVABLE_PROFILE_OPTIONAL = SERIALIZERS.register("player_profile", 
			() -> EntityDataSerializer.forValueType(ResolvableProfile.STREAM_CODEC.apply(ByteBufCodecs::optional)));

	public static final Supplier<EntityDataSerializer<Object>> SIGNAL = SERIALIZERS.register("signal", 
			() -> new EntityDataSerializer<Object>() {
				@Override public StreamCodec<? super RegistryFriendlyByteBuf, Object> codec() { return StreamCodec.unit(DataParameter._SIGNAL_DUMMY); }
				@Override public Object copy(Object value) { return value; }
			});
	
	
	// ffs
	public static <T extends Enum<T>> EntityDataSerializer<T> enumSerializer(Class<T> enumClass) {
		return enumSerializer(ByIdMap.OutOfBoundsStrategy.ZERO, enumClass);
	}

	public static <T extends Enum<T>> EntityDataSerializer<T> enumSerializer(ByIdMap.OutOfBoundsStrategy outOfBounds, Class<T> enumClass) {
		IntFunction<T> BY_ID = ByIdMap.continuous(Enum::ordinal, enumClass.getEnumConstants(), ByIdMap.OutOfBoundsStrategy.ZERO);
		StreamCodec<ByteBuf, T> STREAM_CODEC = ByteBufCodecs.idMapper(BY_ID, Enum::ordinal);
		EntityDataSerializer<T> SERIALIZER = EntityDataSerializer.forValueType(STREAM_CODEC);
		return SERIALIZER;
	}

}
