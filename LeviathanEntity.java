package com.abyssaltech.entity;

import com.abyssaltech.config.ModConfig;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.SmoothSwimmingLookControl;
import net.minecraft.world.entity.ai.control.SmoothSwimmingMoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WaterBoundPathNavigation;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.EnumSet;
import java.util.UUID;

/**
 * The Leviathan. Normally it only visits: it circles around the player in the dark and leaves.
 * Very rarely (config: aggressiveChance) the visit is hostile and it uses a tail swipe and a pressure spit.
 */
public class LeviathanEntity extends WaterAnimal implements GeoEntity {

    private static final RawAnimation SWIM_ANIM = RawAnimation.begin().thenLoop("swim");
    private static final RawAnimation TAIL_ANIM = RawAnimation.begin().thenPlay("tail_swipe");
    private static final RawAnimation SPIT_ANIM = RawAnimation.begin().thenPlay("pressure_spit");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    // event state (saved)
    private boolean hostileEvent = false;
    private boolean leaving = false;
    @Nullable
    private UUID eventPlayer = null;
    private int lifeTicks = 0;

    // runtime-only
    private boolean circleInit = false;
    private double circleAngle = 0.0;
    private int tailCooldown = 0;
    private int spitCooldown = 0;
    private int pendingTail = 0;
    private int pendingSpit = 0;
    @Nullable
    private UUID spitTarget = null;

    public LeviathanEntity(EntityType<? extends LeviathanEntity> type, Level level) {
        super(type, level);
        this.moveControl = new SmoothSwimmingMoveControl(this, 85, 10, 0.02F, 0.1F, true);
        this.lookControl = new SmoothSwimmingLookControl(this, 10);
        this.xpReward = 500;
    }

    public static AttributeSupplier.Builder createAttributes() {
        ModConfig cfg = ModConfig.get();
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, cfg.leviathanHealth)
                .add(Attributes.MOVEMENT_SPEED, cfg.leviathanSpeed)
                .add(Attributes.ATTACK_DAMAGE, cfg.tailSwipeDamage)
                .add(Attributes.FOLLOW_RANGE, 128.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.ARMOR, 20.0);
    }

    // ------------------------------------------------------------------ event setup

    public void setEvent(boolean hostile, @Nullable UUID playerId) {
        this.hostileEvent = hostile;
        this.eventPlayer = playerId;
    }

    @Nullable
    private Player focusPlayer() {
        if (eventPlayer != null) {
            Player p = level().getPlayerByUUID(eventPlayer);
            if (p != null && p.isAlive()) return p;
        }
        return level().getNearestPlayer(this, 160.0);
    }

    // ------------------------------------------------------------------ AI / movement

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new VisitGoal(this));
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new WaterBoundPathNavigation(this, level);
    }

    @Override
    public void travel(Vec3 travelVector) {
        if (this.isControlledByLocalInstance() && this.isInWater()) {
            this.moveRelative(this.getSpeed(), travelVector);
            this.move(MoverType.SELF, this.getDeltaMovement());
            this.setDeltaMovement(this.getDeltaMovement().scale(0.9));
            if (this.getTarget() == null) {
                this.setDeltaMovement(this.getDeltaMovement().add(0.0, -0.005, 0.0));
            }
        } else {
            super.travel(travelVector);
        }
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return true;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        lifeTicks++;

        ModConfig cfg = ModConfig.get();
        int limit = hostileEvent ? cfg.attackDurationTicks : cfg.visitDurationTicks;
        if (!leaving && lifeTicks > limit) {
            leaving = true;
            setTarget(null);
        }

        if (leaving) {
            Player p = focusPlayer();
            if (p == null || distanceTo(p) > 110.0) {
                discard();
                return;
            }
        }
        tickAttacks();
    }

    /** Peaceful: circle the player at ~30 blocks. Hostile: close in on the player. Leaving: swim away and down. */
    private static class VisitGoal extends Goal {
        private final LeviathanEntity mob;

        VisitGoal(LeviathanEntity mob) {
            this.mob = mob;
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return mob.focusPlayer() != null;
        }

        @Override
        public boolean canContinueToUse() {
            return canUse();
        }

        @Override
        public void tick() {
            Player p = mob.focusPlayer();
            if (p == null) return;

            if (mob.leaving) {
                double dx = mob.getX() - p.getX();
                double dz = mob.getZ() - p.getZ();
                double len = Math.max(1.0, Math.sqrt(dx * dx + dz * dz));
                mob.getMoveControl().setWantedPosition(
                        mob.getX() + dx / len * 20.0, mob.getY() - 4.0, mob.getZ() + dz / len * 20.0, 0.8);
                return;
            }

            if (mob.hostileEvent) {
                mob.setTarget(p);
                mob.getMoveControl().setWantedPosition(p.getX(), p.getY(), p.getZ(), 0.9);
                return;
            }

            if (!mob.circleInit) {
                mob.circleAngle = Math.atan2(mob.getZ() - p.getZ(), mob.getX() - p.getX());
                mob.circleInit = true;
            }
            mob.circleAngle += 0.012;
            double radius = 30.0;
            double tx = p.getX() + Math.cos(mob.circleAngle) * radius;
            double tz = p.getZ() + Math.sin(mob.circleAngle) * radius;
            double ty = p.getY() + Math.sin(mob.circleAngle * 0.5) * 5.0;
            mob.getMoveControl().setWantedPosition(tx, ty, tz, 0.7);
        }
    }

    // ------------------------------------------------------------------ attacks (server side)

    private void tickAttacks() {
        if (tailCooldown > 0) tailCooldown--;
        if (spitCooldown > 0) spitCooldown--;
        if (pendingTail > 0 && --pendingTail == 0) doTailSwipe();
        if (pendingSpit > 0 && --pendingSpit == 0) doPressureSpit();

        if (!hostileEvent || leaving) return;
        LivingEntity target = getTarget();
        if (target == null || !target.isAlive() || pendingTail > 0 || pendingSpit > 0) return;

        ModConfig cfg = ModConfig.get();
        double dist = distanceTo(target);
        if (dist <= cfg.tailSwipeRange && tailCooldown == 0) {
            triggerAnim("attack", "tail_swipe");
            pendingTail = 20; // matches the wind-up of the animation
            tailCooldown = cfg.tailSwipeCooldownTicks;
        } else if (dist > 10.0 && dist <= cfg.pressureSpitRange && spitCooldown == 0 && hasLineOfSight(target)) {
            triggerAnim("attack", "pressure_spit");
            spitTarget = target.getUUID();
            pendingSpit = 25;
            spitCooldown = cfg.pressureSpitCooldownTicks;
        }
    }

    private void doTailSwipe() {
        ModConfig cfg = ModConfig.get();
        var victims = level().getEntitiesOfClass(LivingEntity.class,
                getBoundingBox().inflate(cfg.tailSwipeRange),
                e -> e != this && e.isAlive() && !(e instanceof LeviathanEntity));
        for (LivingEntity victim : victims) {
            victim.hurt(damageSources().mobAttack(this), (float) cfg.tailSwipeDamage);
            Vec3 push = victim.position().subtract(position()).normalize().scale(1.6).add(0.0, 0.5, 0.0);
            victim.setDeltaMovement(victim.getDeltaMovement().add(push));
            victim.hurtMarked = true;
        }
        playSound(SoundEvents.ELDER_GUARDIAN_DEATH, 3.0F, 0.5F);
    }

    private void doPressureSpit() {
        if (!(level() instanceof ServerLevel serverLevel) || spitTarget == null) return;
        var entity = serverLevel.getEntity(spitTarget);
        if (!(entity instanceof LivingEntity target) || !target.isAlive()) return;

        ModConfig cfg = ModConfig.get();
        if (distanceTo(target) > cfg.pressureSpitRange + 12.0) return;

        Vec3 from = getEyePosition();
        Vec3 to = target.getEyePosition();
        Vec3 dir = to.subtract(from);
        int steps = Math.max(1, (int) (dir.length() / 1.5));
        for (int i = 0; i <= steps; i++) {
            Vec3 pos = from.add(dir.scale(i / (double) steps));
            serverLevel.sendParticles(ParticleTypes.BUBBLE, pos.x, pos.y, pos.z, 6, 0.4, 0.4, 0.4, 0.05);
        }

        target.hurt(damageSources().mobAttack(this), (float) cfg.pressureSpitDamage);
        Vec3 push = dir.normalize().scale(2.2).add(0.0, 0.3, 0.0);
        target.setDeltaMovement(target.getDeltaMovement().add(push));
        target.hurtMarked = true;
        playSound(SoundEvents.ELDER_GUARDIAN_HURT, 3.0F, 0.4F);
    }

    // ------------------------------------------------------------------ save / load

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("HostileEvent", hostileEvent);
        tag.putBoolean("Leaving", leaving);
        tag.putInt("LifeTicks", lifeTicks);
        if (eventPlayer != null) tag.putUUID("EventPlayer", eventPlayer);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        hostileEvent = tag.getBoolean("HostileEvent");
        leaving = tag.getBoolean("Leaving");
        lifeTicks = tag.getInt("LifeTicks");
        eventPlayer = tag.hasUUID("EventPlayer") ? tag.getUUID("EventPlayer") : null;
    }

    // ------------------------------------------------------------------ sounds (placeholders)

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ELDER_GUARDIAN_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ELDER_GUARDIAN_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ELDER_GUARDIAN_DEATH;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 400;
    }

    @Override
    protected float getSoundVolume() {
        return 4.0F;
    }

    @Override
    public float getVoicePitch() {
        return 0.5F;
    }

    // ------------------------------------------------------------------ GeckoLib

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "move", 5, state -> state.setAndContinue(SWIM_ANIM)));
        controllers.add(new AnimationController<>(this, "attack", 0, state -> PlayState.STOP)
                .triggerableAnim("tail_swipe", TAIL_ANIM)
                .triggerableAnim("pressure_spit", SPIT_ANIM));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
