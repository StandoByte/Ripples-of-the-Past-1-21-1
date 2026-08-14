package com.github.standobyte.jojo.util.reflection;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;

import net.minecraft.resources.RegistryDataLoader;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.util.ObfuscationReflectionHelper;
import net.neoforged.neoforge.common.util.InsertableLinkedOpenCustomHashSet;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DataPackRegistriesHooks;

public final class CommonReflection {

	private static final Field NEO_DataPackRegistriesHooks_NETWORKABLE_REGISTRIES = ObfuscationReflectionHelper.findField(DataPackRegistriesHooks.class, "NETWORKABLE_REGISTRIES");
	public static List<RegistryDataLoader.RegistryData<?>> getDataPackNetworkableRegistries() {
		return ReflectionUtil.getFieldValue(NEO_DataPackRegistriesHooks_NETWORKABLE_REGISTRIES, null);
	}


	private static final Field NEO_BuildCreativeModeTabContentsEvent_parentEntries = ObfuscationReflectionHelper.findField(BuildCreativeModeTabContentsEvent.class, "parentEntries");
	public static InsertableLinkedOpenCustomHashSet<ItemStack> getParentEntries(BuildCreativeModeTabContentsEvent event) {
		return ReflectionUtil.getFieldValue(NEO_BuildCreativeModeTabContentsEvent_parentEntries, event);
	}


	private static final Method MOB_ENTITY_GET_AMBIENT_SOUND = ObfuscationReflectionHelper.findMethod(Mob.class, "getAmbientSound");
	public static SoundEvent getAmbientSound(Mob entity) {
		return ReflectionUtil.invokeMethod(MOB_ENTITY_GET_AMBIENT_SOUND, entity);
	}

	private static final Method LIVING_ENTITY_PLAY_HURT_SOUND = ObfuscationReflectionHelper.findMethod(LivingEntity.class, "playHurtSound", DamageSource.class);
	public static void playHurtSound(LivingEntity entity, DamageSource damageSource) {
		ReflectionUtil.invokeMethod(LIVING_ENTITY_PLAY_HURT_SOUND, entity, damageSource);
	}


	private static final Method LIVING_ENTITY_DROP_ALL_DEATH_LOOT = ObfuscationReflectionHelper.findMethod(LivingEntity.class, "dropAllDeathLoot", ServerLevel.class, DamageSource.class);
	public static void dropAllDeathLoot(LivingEntity entity, ServerLevel level, DamageSource damageSource) {
		ReflectionUtil.invokeMethod(LIVING_ENTITY_DROP_ALL_DEATH_LOOT, entity, level, damageSource);
	}
}
