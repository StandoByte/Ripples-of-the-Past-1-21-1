package com.github.standobyte.jojoimpl.stands.theworld.timestop;

import java.util.Optional;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import javax.annotation.Nullable;

import com.github.standobyte.jojo.JojoModEntityVariables;
import com.github.standobyte.jojo.core.JojoMod;
import com.github.standobyte.jojo.entityattachment.custom_effect.EntityCustomEffectType;
import com.github.standobyte.jojo.entityattachment.syncheddata.SynchedDataExtended;
import com.github.standobyte.jojo.init.ModDataAttachmentTypes;
import com.github.standobyte.jojo.init.power.ModStandAbilities;
import com.github.standobyte.jojo.init.power.ModStands;
import com.github.standobyte.jojo.network.s2c.EntityDirectPosNoLerpPacket;
import com.github.standobyte.jojo.powersystem.ability.AbilityId;
import com.github.standobyte.jojo.powersystem.ability.cooldown.AbilityCooldownTracker;
import com.github.standobyte.jojo.powersystem.standpower.StandInstance;
import com.github.standobyte.jojo.powersystem.standpower.StandPower;
import com.github.standobyte.jojo.powersystem.standpower.StandUtil;
import com.github.standobyte.jojo.powersystem.standpower.effect.StandEffectInstance;
import com.github.standobyte.jojo.util.functions.NBTUtil;
import com.github.standobyte.jojo.util.functions_network.PacketDistributor2;
import com.github.standobyte.jojo.util.objects_java.ReuseableStream;
import com.github.standobyte.jojoimpl.stands.theworld.timestop.TimeStopVFXPacket.TimeStopVFXState;
import com.github.standobyte.jojoimpl.stands.theworld.timestop.level.TimeStopLevelTracker;
import com.mojang.serialization.Codec;

import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

public class TimeStopEffect extends StandEffectInstance implements TimeStopInstance {
    @Nullable public AbilityId timeStopAbility;
    public boolean playedFX = false;
    public boolean playedResumeFX = false;
    public int duration = 100;
    public float cooldownMultiplier = 3;
    public ChunkPos initialPos;
    public int tsTicks = 0;
    public int windupTicks = 0;

    public TimeStopEffect(EntityCustomEffectType<?> effectType) {
        super(effectType);
    }

    @Override
    public void setEntity(Entity entity) {
        super.setEntity(entity);
        this.initialPos = entity.chunkPosition();
    }

    @Override public ChunkPos center() { return initialPos; }
    public static final int CHUNK_RANGE = 12;
    @Override public int chunkRange() { return CHUNK_RANGE; }

    public static final int TIME_RESUME_SOUND_TICKS = 10;
    public static final int TIME_RESUME_VOICELINE_TICKS = 30;

    public int getWindupTicks() {
        return 23;
    }

    public boolean isInWindupPhase() {
        return windupTicks < getWindupTicks();
    }

    @Override
    protected void start() {
        if (this.level != null && !level.isClientSide()) {
            TimeStopLevelTracker levelTracker = level.getData(ModDataAttachmentTypes.TIME_STOP_LEVEL_TRACKER);
            ReuseableStream<TimeStopEffect> otherEffects = new ReuseableStream<>(
                    levelTracker.getEffects().stream());
            levelTracker.add(this);

            TimeStopVFXPacket vfxPacket = shaderPacket(!playedFX ? TimeStopVFXState.STARTUP : TimeStopVFXState.ACTIVE);
            Stream<ServerPlayer> sendTo = ((ServerLevel) level).players().stream()
                    .filter(player -> {
                        BlockPos pos = player.blockPosition();
                        return isInRange(pos) && getCanSeeInTimeStopVar(player)
                                && !otherEffects.getStream().anyMatch(effect -> effect.isInRange(pos));
                    });
            PacketDistributor2.sendToPlayers(level, sendTo, vfxPacket);

            if (!playedFX) {
                playedFX = true;
            }
        }
    }

    @Override
    protected void tick() {
        int windup = getWindupTicks();
        if (windupTicks < windup) {
            windupTicks++;
            return;
        }

        tsTicks++;
        if (!level.isClientSide()) {
            if (tsTicks >= duration) {
                this.remove();
                return;
            }
            if (tsTicks == duration - TIME_RESUME_SOUND_TICKS) {
                doTimeResumeFX();
            }
        }
    }

    public void doTimeResumeFX() {
        if (!playedResumeFX) {
            ReuseableStream<TimeStopEffect> otherEffects = new ReuseableStream<>(
                    TimeStopLevelTracker.get(level).getEffects().stream()
                    .filter(effect -> effect != this));

            TimeStopVFXPacket vfxPacket = shaderPacket(TimeStopVFXState.FADE_OUT);
            Stream<ServerPlayer> sendTo = ((ServerLevel) level).players().stream()
                    .filter(player -> {
                        BlockPos pos = player.blockPosition();
                        return isInRange(pos) && getCanSeeInTimeStopVar(player)
                                && !otherEffects.getStream().anyMatch(effect -> effect.isInRange(pos));
                    });
            PacketDistributor2.sendToPlayers(level, sendTo, vfxPacket);
            playedResumeFX = true;
        }
    }

    public TimeStopVFXPacket shaderPacket(TimeStopVFXState state) {
        LivingEntity user = getStandUser();
        StandPower userPower = getUserPower();
        Optional<StandInstance> stand = userPower != null ? userPower.getStandInstance() : Optional.empty();

        ResourceLocation standId = stand.map(StandInstance::getStandId).orElseGet(() -> JojoMod.resLoc("the_world"));
        Optional<ResourceLocation> selectedSkin = stand.flatMap(StandInstance::getSelectedSkin);
        Optional<Vec3> pos = user != null ? Optional.of(user.position()) : Optional.empty();
        int userId = user != null ? user.getId() : -1;

        return new TimeStopVFXPacket(standId, selectedSkin, pos, userId, duration, state);
    }

    @Override
    protected void stop() {
        if (this.level != null && !level.isClientSide()) {
            TimeStopLevelTracker levelTracker = level.getData(ModDataAttachmentTypes.TIME_STOP_LEVEL_TRACKER);
            levelTracker.remove(this);

            if (timeStopAbility != null) {
                int effectiveTicks = Math.max(1, tsTicks);
                int cooldown = (int) (effectiveTicks * cooldownMultiplier);
                AbilityCooldownTracker.setCooldown(getStandUser(), timeStopAbility, cooldown);
            }
        }
    }

    public static boolean canEntityTickInStoppedTime(Entity entity) {
        if (entity instanceof LivingEntity living) {
            LivingEntity standUser = StandUtil.getStandUser(living);
            if (standUser.isSpectator() || standUser instanceof Player player && player.isCreative()) {
                return true;
            }

            StandPower standPower = StandPower.get(standUser);
            if (standPower != null) {
                TimeStopEffect entityCurTimeStop = standPower.userStandEffects.getEffectOfType(ModStandAbilities.EFFECT_TIME_STOP.get())
                        .orElse(null);
                if (entityCurTimeStop != null && !entityCurTimeStop.isStopped()) {
                    return true;
                }
            }
        }

        return false;
    }

    public static boolean canEntitySeeInStoppedTime(LivingEntity entity) {
        if (canEntityTickInStoppedTime(entity)) {
            return true;
        }

        LivingEntity standUser = StandUtil.getStandUser(entity);
        StandPower standPower = StandPower.get(standUser);
        if (standPower != null) {
            ResourceLocation standId = standPower.getStandInstance()
                    .map(StandInstance::getStandId)
                    .orElse(null);
            if (standId != null && (standId.equals(ModStands.THE_WORLD.getId())
                    || standId.equals(ModStands.STAR_PLATINUM.getId()))) {
                return true;
            }
        }

        return false;
    }

    public static final Codec<ChunkPos> FUCK_MY_LIFE = Codec.INT_STREAM.<ChunkPos>comapFlatMap(
            intStream -> Util.fixedSize(intStream, 2).map(arr -> new ChunkPos(arr[0], arr[1])),
            chunkPos -> IntStream.of(chunkPos.x, chunkPos.z))
            .stable();

    @Override
    public void writeAdditionalPacketData(FriendlyByteBuf buf, boolean sendingToUser) {
        super.writeAdditionalPacketData(buf, sendingToUser);
        buf.writeVarInt(tsTicks);
        buf.writeVarInt(windupTicks);
    }

    @Override
    public void readAdditionalPacketData(FriendlyByteBuf buf, boolean clientIsUser) {
        super.readAdditionalPacketData(buf, clientIsUser);
        tsTicks = buf.readVarInt();
        windupTicks = buf.readVarInt();
    }

    @Override
    protected void writeAdditionalSaveData(CompoundTag nbt) {
        super.writeAdditionalSaveData(nbt);
        nbt.putInt("TSTicks", tsTicks);
        nbt.putInt("WindupTicks", windupTicks);
        nbt.putInt("Duration", duration);
        nbt.putFloat("CooldownMult", cooldownMultiplier);
        nbt.putBoolean("PlayedFX", playedFX);
        nbt.putBoolean("PlayedResumeFX", playedResumeFX);
        NBTUtil.put(nbt, "Pos", initialPos, FUCK_MY_LIFE);
        if (timeStopAbility != null) {
            nbt.putString("Ability", timeStopAbility.toString());
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag nbt) {
        super.readAdditionalSaveData(nbt);
        tsTicks = nbt.getInt("TSTicks");
        windupTicks = nbt.getInt("WindupTicks");
        duration = nbt.getInt("Duration");
        cooldownMultiplier = nbt.getFloat("CooldownMult");
        playedFX = nbt.getBoolean("PlayedFX");
        playedResumeFX = nbt.getBoolean("PlayedResumeFX");
        initialPos = NBTUtil.getOptional(nbt, "Pos", FUCK_MY_LIFE).orElseThrow();
        timeStopAbility = NBTUtil.getElementOptional(nbt, "Ability", StringTag.class)
                .map(strTag -> AbilityId.parse(strTag.toString())).orElse(null);
    }

    public static void setTimeStopState(Entity entity, boolean isInTimeStop, boolean isFrozen, boolean canSee) {
        JojoModEntityVariables<?> variables;
        if (isInTimeStop) {
            variables = JojoModEntityVariables.get(entity);
            variables.synchedData.set(JojoModEntityVariables.INSIDE_TIME_STOP_ZONE.param, true);
            variables.synchedData.set(JojoModEntityVariables.STOPPED_IN_TIME.param, isFrozen);
            variables.synchedData.set(JojoModEntityVariables.CAN_SEE_IN_STOPPED_TIME.param, canSee);
            if (isFrozen) {
                PacketDistributor.sendToPlayersTrackingEntityAndSelf(entity, new EntityDirectPosNoLerpPacket(entity.getId(), entity.position()));
            }
        }
        else {
            variables = JojoModEntityVariables.getIfPresent(entity);
            if (variables != null) {
                variables.synchedData.set(JojoModEntityVariables.INSIDE_TIME_STOP_ZONE.param, false);
                variables.synchedData.set(JojoModEntityVariables.STOPPED_IN_TIME.param, false);
                variables.synchedData.set(JojoModEntityVariables.CAN_SEE_IN_STOPPED_TIME.param, true);
            }
        }

        if (variables != null && entity.isAddedToLevel()) {
            SynchedDataExtended.tickSyncDirtyData(variables.synchedData.getDataSyncher(), entity);
        }

        if (!isInTimeStop || !isFrozen) {
            TimeStopEventSubscriber.releasePendingDamage(entity);
        }
    }

    public static boolean getIsInsideTimeStop(Entity entity) {
        return JojoModEntityVariables.INSIDE_TIME_STOP_ZONE.get(JojoModEntityVariables.getSynchedIfPresent(entity));
    }

    public static boolean getIsFrozenInTime(Entity entity) {
        return JojoModEntityVariables.STOPPED_IN_TIME.get(JojoModEntityVariables.getSynchedIfPresent(entity));
    }

    public static boolean getCanSeeInTimeStopVar(Entity entity) {
        return JojoModEntityVariables.CAN_SEE_IN_STOPPED_TIME.get(JojoModEntityVariables.getSynchedIfPresent(entity));
    }
}
