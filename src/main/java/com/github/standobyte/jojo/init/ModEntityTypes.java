package com.github.standobyte.jojo.init;

import com.github.standobyte.jojo.adventure.npc.PowerUserMobEntity;
import com.github.standobyte.jojo.core.JojoMod;
import com.github.standobyte.jojo.customobjects.entity_projectile.BlockShardEntity;
import com.github.standobyte.jojo.customobjects.entity_projectile.ThrownBlockEntity;
import com.github.standobyte.jojo.customobjects.entity_projectile.ThrownNuggetBearingEntity;
import com.github.standobyte.jojo.mechanics.clothes.mannequin.MannequinEntity;
import com.github.standobyte.jojo.mechanics.standarrow.StandArrowEntity;
import com.github.standobyte.jojo.powersystem.standpower.entity.StandEntity;
import com.github.standobyte.jojo.sidecontent.item.tommygun.BulletEntity;
import com.github.standobyte.jojoimpl.stands.crazydiamond.CrazyDAngeloRockEntity;
import com.github.standobyte.jojoimpl.stands.crazydiamond.CrazyDBlockBulletEntity;
import com.github.standobyte.jojoimpl.stands.crazydiamond.CrazyDBloodCutterEntity;
import com.github.standobyte.jojoimpl.stands.crazydiamond.CrazyDBrokenFixableEntity;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

@EventBusSubscriber(modid = JojoMod.MOD_ID)
public final class ModEntityTypes {
	public static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, JojoMod.MOD_ID);
	
	@SubscribeEvent
	public static void registerAttributes(EntityAttributeCreationEvent event) {
		event.put(CHARACTER.get(), PowerUserMobEntity.createAttributes().build());
		event.put(HUMANOID_STAND.get(), StandEntity.createAttributes().build());
		event.put(MANNEQUIN.get(), ArmorStand.createAttributes().build());
	}

	
	public static final DeferredHolder<EntityType<?>, EntityType<PowerUserMobEntity>> CHARACTER = ENTITY_TYPES.register("character", key -> 
			EntityType.Builder.<PowerUserMobEntity>of(PowerUserMobEntity::new, MobCategory.MISC)
			.sized(0.6F, 1.8F)
			.eyeHeight(1.62F)
			.vehicleAttachment(Player.DEFAULT_VEHICLE_ATTACHMENT)
			.clientTrackingRange(32)
			.updateInterval(2)
			.build(createIDFor(key)));
	
	public static final DeferredHolder<EntityType<?>, EntityType<StandEntity>> HUMANOID_STAND = ENTITY_TYPES.register("humanoid_stand", key -> 
			EntityType.Builder.of(StandEntity::new, MobCategory.MISC)
			.noSave()
			.noSummon()
			.sized(0.6F, 1.8F)
			.eyeHeight(1.62F)
			.vehicleAttachment(Player.DEFAULT_VEHICLE_ATTACHMENT)
			.clientTrackingRange(32)
			.updateInterval(2)
			.build(createIDFor(key)));
	
	public static final DeferredHolder<EntityType<?>, EntityType<MannequinEntity>> MANNEQUIN = ENTITY_TYPES.register("mannequin", key -> 
			EntityType.Builder.<MannequinEntity>of(MannequinEntity::new, MobCategory.MISC)
			.sized(0.5F, 1.975F)
			.eyeHeight(1.7775F)
			.clientTrackingRange(10)
			.build(createIDFor(key)));

	public static final DeferredHolder<EntityType<?>, EntityType<BlockShardEntity>> BLOCK_SHARD = ENTITY_TYPES.register("block_shard", key ->
			EntityType.Builder.<BlockShardEntity>of(BlockShardEntity::new, MobCategory.MISC)
			.sized(0.5F, 0.5F)
			.build(createIDFor(key)));

	public static final DeferredHolder<EntityType<?>, EntityType<ThrownBlockEntity>> THROWN_BLOCK = ENTITY_TYPES.register("thrown_block", key ->
			EntityType.Builder.<ThrownBlockEntity>of(ThrownBlockEntity::new, MobCategory.MISC)
			.sized(1.0f, 1.0f)
			.build(createIDFor(key)));

//	public static final DeferredHolder<EntityType<?>, EntityType<KnifeEntity>> KNIFE;
//	
//	public static final DeferredHolder<EntityType<?>, EntityType<FirebombEntity>> FIREBOMB;
//	
//	public static final DeferredHolder<EntityType<?>, EntityType<ClackersEntity>> CLACKERS;
	
	public static final DeferredHolder<EntityType<?>, EntityType<BulletEntity>> BULLET = ENTITY_TYPES.register("bullet", key ->
			EntityType.Builder.<BulletEntity>of(BulletEntity::new, MobCategory.MISC)
			.sized(0.0625F, 0.0625F)
			.clientTrackingRange(16)
			.setUpdateInterval(1)
			.fireImmune()
			.build(createIDFor(key)));
	
//	public static final DeferredHolder<EntityType<?>, EntityType<CrossbowMetalBallEntity>> CROSSBOW_METAL_BALL;
//	
//	public static final DeferredHolder<EntityType<?>, EntityType<RoadRollerEntity>> ROAD_ROLLER;
//	
//	public static final DeferredHolder<EntityType<?>, EntityType<OilTankerEntity>> OIL_TANKER;
	
	public static final DeferredHolder<EntityType<?>, EntityType<ThrownNuggetBearingEntity>> NUGGET_BEARING = ENTITY_TYPES.register("nugget_bearing", key -> 
			EntityType.Builder.<ThrownNuggetBearingEntity>of(ThrownNuggetBearingEntity::new, MobCategory.MISC)
//			.noLootTable()
			.sized(0.125F, 0.125F)
			.clientTrackingRange(4)
			.updateInterval(10)
			.build(createIDFor(key)));
	
//	public static final DeferredHolder<EntityType<?>, EntityType<HarpoonEntity>> HARPOON;
//	
//	public static final DeferredHolder<EntityType<?>, EntityType<RockInsectAbsestosEntity>> ROCK_INSECT_DODODODEDADADA;
//	
//	public static final DeferredHolder<EntityType<?>, EntityType<RockInsectReplicatingEntity>> ROCK_INSECT_OBLADI_OBLADA;

	public static final DeferredHolder<EntityType<?>, EntityType<CrazyDBlockBulletEntity>> CD_BLOCK_BULLET = ENTITY_TYPES.register("cd_block_bullet", key -> 
			EntityType.Builder.<CrazyDBlockBulletEntity>of(CrazyDBlockBulletEntity::new, MobCategory.MISC)
			.sized(0.5F, 0.5F)
//			.noSummon()
			.setUpdateInterval(10)
			.build(createIDFor(key)));

	public static final DeferredHolder<EntityType<?>, EntityType<CrazyDBloodCutterEntity>> CD_BLOOD_CUTTER = ENTITY_TYPES.register("cd_blood_cutter", key -> 
			EntityType.Builder.<CrazyDBloodCutterEntity>of(CrazyDBloodCutterEntity::new, MobCategory.MISC)
			.sized(0.5F, 0.5F)
//			.noSummon()
			.setUpdateInterval(10)
			.build(createIDFor(key)));

	public static final DeferredHolder<EntityType<?>, EntityType<CrazyDAngeloRockEntity>> CD_ANGELO_ROCK = ENTITY_TYPES.register("cd_angelo_rock", key ->
			EntityType.Builder.<CrazyDAngeloRockEntity>of(CrazyDAngeloRockEntity::new, MobCategory.MISC)
			.sized(1F, 1.75F)
			.clientTrackingRange(10)
			.updateInterval(Integer.MAX_VALUE)
			.build(createIDFor(key)));
	
	public static final DeferredHolder<EntityType<?>, EntityType<CrazyDBrokenFixableEntity>> CD_BROKEN_FIXABLE_ENTITY = ENTITY_TYPES.register("cd_broken_entity", key -> 
			EntityType.Builder.<CrazyDBrokenFixableEntity>of(CrazyDBrokenFixableEntity::new, MobCategory.MISC)
			.sized(0.25F, 0.25F)
			.noSummon()
			.clientTrackingRange(4)
			.setUpdateInterval(10)
			.build(createIDFor(key)));

	public static final DeferredHolder<EntityType<?>, EntityType<StandArrowEntity>> STAND_ARROW = ENTITY_TYPES.register("stand_arrow", key ->
			EntityType.Builder.<StandArrowEntity>of(StandArrowEntity::new, MobCategory.MISC)
			.sized(0.5F, 0.5F).eyeHeight(0.13F)
			.clientTrackingRange(4)
			.updateInterval(20)
			.build(createIDFor(key)));



//	public static ResourceKey<EntityType<?>> createIDFor(ResourceLocation key) {
//		return ResourceKey.create(Registries.ENTITY_TYPE, key);
//	}
	
	public static String createIDFor(ResourceLocation key) {
		return key.toString();
	}
	
}
