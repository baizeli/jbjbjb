package miku.united_as_one.genesis.combat.meleeproj;

import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import miku.united_as_one.genesis.network.packet.ResetAttackTickerPacket;
import net.minecraft.core.IdMap;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.IEntityAdditionalSpawnData;
import net.minecraftforge.network.NetworkHooks;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class MeleeProjBase extends Entity implements IEntityAdditionalSpawnData {
    private int trailLength;
    private float[] rotationCache;
    private int segment;
    private float startAngleDeg;
    private float endAngleDeg;
    private int rotationDuration;
    private float planeRotXDeg;
    private float planeRotYDeg;
    private float planeRotZDeg;
    private float innerRadius;
    private float outerRadius;
    private float tiltAngle;
    private float headFadePortion;
    private float hitboxLength;
    private float hitboxExtendIn;
    private float hitboxExtendOut;
    private float hitboxWidth;
    private float hitboxHeight;
    private float damage;
    private int hitboxSamples;
    private float shakeIntensity;
    private int shakeTime;
    private int hitType;
    private int useType;
    private float brightness;
    private boolean firstPersonNoDepth = false;
    private ResourceLocation trailTexture;
    private ResourceLocation trailColorTexture;
    private ResourceLocation trailWarpTexture;
    private ResourceLocation trailTexture0;
    private ResourceLocation trailTexture1;
    private ResourceLocation trailTexture2;
    private ResourceLocation trailBloomTexture;
    private ResourceLocation spellDamageSource;
    private ResourceLocation displayTexture;
    private ItemStack displayStack = ItemStack.EMPTY;
    public boolean DEBUG_HITBOX = false;
    private boolean faceOwnerDirection = true;
    private ParticleOptions hitParticle = null;
    private int particleCount = 0;
    private float particleSpeed = 0.4f;
    private float particleSpeedRandom = 0.0f;
    private static final EntityDataAccessor<Float> DATA_FACE_YAW = SynchedEntityData.defineId(MeleeProjBase.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_FACE_PITCH = SynchedEntityData.defineId(MeleeProjBase.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Optional<UUID>> DATA_OWNER = SynchedEntityData.defineId(MeleeProjBase.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Boolean> DATA_HELD = SynchedEntityData.defineId(MeleeProjBase.class, EntityDataSerializers.BOOLEAN);
    private int timer;
    private int waitTimer;
    private int removeTimer;
    private float currentRotation;
    private float prevRotation;
    private LivingEntity cachedOwner;
    private IntOpenHashSet alreadyHit;
    private MeleeSweep sweep;
    private LivingEntity user = null;
    private SoundEvent onSound = null;
    private SoundEvent swingSound = null;
    private SoundEvent endSound = null;
    private SoundEvent hurtSound = null;
    private boolean swingStartCalled = false;
    private boolean swingHalfCalled = false;
    private boolean swingEndCalled = false;

    public boolean canCollideWith(Entity entity) {
        return false;
    }

    public boolean canBeCollidedWith() {
        return false;
    }

    public boolean isPushable() {
        return false;
    }

    public float[] getRotationCache() {
        return this.rotationCache;
    }

    public float getInnerRadius() {
        return this.innerRadius;
    }

    public float getOuterRadius() {
        return this.outerRadius;
    }

    public float getTiltAngle() {
        return this.tiltAngle;
    }

    public int getTrailSegments() {
        return this.trailLength;
    }

    public int getSegment() {
        return this.segment;
    }

    public float getCurrentRotation() {
        return this.currentRotation;
    }

    public float getPrevRotation() {
        return this.prevRotation;
    }

    public float getHeadFadePortion() {
        return this.headFadePortion;
    }

    public int getUseType() {
        return this.useType;
    }

    public int getHitType() {
        return this.hitType;
    }

    public float getBrightness() {
        return this.brightness;
    }

    public float getDamage() {
        return this.damage;
    }

    public boolean getDebugValue() {
        return this.DEBUG_HITBOX;
    }

    public LivingEntity getUser() {
        return this.user;
    }

    public ResourceLocation getTrailTexture() {
        return this.trailTexture;
    }

    public ResourceLocation getTrailColorTexture() {
        return this.trailColorTexture;
    }

    public ResourceLocation getTrailWarpTexture() {
        return this.trailWarpTexture;
    }

    public ResourceLocation getTrailTexture0() {
        return this.trailTexture0;
    }

    public ResourceLocation getTrailTexture1() {
        return this.trailTexture1;
    }

    public ResourceLocation getTrailTexture2() {
        return this.trailTexture2;
    }

    public ResourceLocation getTrailBloomTexture() {
        return this.trailBloomTexture;
    }

    public boolean isFirstPersonNoDepth() {
        return this.firstPersonNoDepth;
    }

    public ItemStack getDisplayStack() {
        return this.displayStack;
    }

    public ResourceLocation getDisplayTexture() {
        return this.displayTexture;
    }

    public void setDisplayStack(ItemStack stack) {
        this.displayStack = stack == null || stack.isEmpty() ? ItemStack.EMPTY : stack;
    }

    public void setDisplayTexture(ResourceLocation texture) {
        this.displayTexture = texture;
    }

    public boolean isFaceOwnerDirection() {
        return this.faceOwnerDirection;
    }

    public void setFaceOwnerDirection(boolean v) {
        this.faceOwnerDirection = v;
    }

    public UUID getOwnerUUID() {
        return this.entityData.get(DATA_OWNER).orElse(null);
    }

    public boolean isHeldByOwner() {
        return entityData.get(DATA_HELD) && this.getOwnerUUID() != null;
    }

    public void setHeldByOwner(boolean v) {
        this.entityData.set(DATA_HELD, v && this.getOwnerUUID() != null);
    }

    public void setUser(LivingEntity v) {
        this.user = v;
    }

    public Vec3 getTipDirWorld(float partialTicks) {
        float rot = Mth.lerp((float)partialTicks, (float)this.prevRotation, (float)this.currentRotation);
        Vector3f d = this.swingRotation().transform(new Vector3f((float)Math.cos(rot), (float)Math.sin(rot), 0.0f));
        if (d.lengthSquared() < 1.0E-8f) {
            return new Vec3(0.0, -1.0, 0.0);
        }
        d.normalize();
        return new Vec3((double)d.x, (double)d.y, (double)d.z);
    }

    public void setOwner(LivingEntity owner) {
        this.cachedOwner = owner;
        if (owner == null) {
            this.entityData.set(DATA_OWNER, Optional.empty());
            this.entityData.set(DATA_HELD, false);
        } else {
            this.entityData.set(DATA_OWNER, Optional.of(owner.getUUID()));
        }
    }

    public void setTrailLength(int v) {
        this.trailLength = Math.max(1, v);
        this.resetSwingState();
    }

    public void setSegment(int v) {
        this.segment = Math.max(1, v);
    }

    public void setStartAngleDeg(float v) {
        this.startAngleDeg = v;
        this.resetSwingState();
    }

    public void setEndAngleDeg(float v) {
        this.endAngleDeg = v;
    }

    public void setRotationDuration(int v) {
        this.rotationDuration = Math.max(1, v);
    }

    public void setPlaneRotXDeg(float v) {
        this.planeRotXDeg = v;
    }

    public void setPlaneRotYDeg(float v) {
        this.planeRotYDeg = v;
    }

    public void setPlaneRotZDeg(float v) {
        this.planeRotZDeg = v;
    }

    public void setInnerRadius(float v) {
        this.innerRadius = v;
    }

    public void setOuterRadius(float v) {
        this.outerRadius = v;
    }

    public void setTiltAngle(float v) {
        this.tiltAngle = v;
    }

    public void setHeadFadePortion(float v) {
        this.headFadePortion = v;
    }

    public void setHitboxLength(float v) {
        this.hitboxLength = v;
    }

    public void setHitboxExtendIn(float v) {
        this.hitboxExtendIn = v;
    }

    public void setHitboxExtendOut(float v) {
        this.hitboxExtendOut = v;
    }

    public void setHitboxWidth(float v) {
        this.hitboxWidth = v;
    }

    public void setHitboxHeight(float v) {
        this.hitboxHeight = v;
    }

    public void setDamage(float v) {
        this.damage = v;
    }

    public void setShakeIntensity(float v) {
        this.shakeIntensity = v;
    }

    public void setShakeTime(int v) {
        this.shakeTime = v;
    }

    public void setHitType(int v) {
        this.hitType = v;
    }

    public void setHitboxSamples(int v) {
        this.hitboxSamples = Math.max(1, v);
    }

    public void setUseType(int v) {
        this.useType = v;
    }

    public void setBrightness(float v) {
        this.brightness = v;
    }

    public void setTrailTexture(ResourceLocation v) {
        this.trailTexture = v;
    }

    public void setTrailColorTexture(ResourceLocation v) {
        this.trailColorTexture = v;
    }

    public void setTrailWarpTexture(ResourceLocation v) {
        this.trailWarpTexture = v;
    }

    public void setTrailTexture0(ResourceLocation v) {
        this.trailTexture0 = v;
    }

    public void setTrailTexture1(ResourceLocation v) {
        this.trailTexture1 = v;
    }

    public void setTrailTexture2(ResourceLocation v) {
        this.trailTexture2 = v;
    }

    public void setTrailTexture3(ResourceLocation v) {
        this.trailTexture2 = v;
    }

    public void setTrailBloomTexture(ResourceLocation v) {
        this.trailBloomTexture = v;
    }

    public void setSpellDamageSource(ResourceLocation v) {
        this.spellDamageSource = v;
    }

    public void setSwingSound(SoundEvent v) {
        this.swingSound = v;
    }

    public void setOnSound(SoundEvent v) {
        this.onSound = v;
    }

    public void setEndSound(SoundEvent v) {
        this.endSound = v;
    }

    public void setHurtSound(SoundEvent v) {
        this.hurtSound = v;
    }

    public void setDebugHitbox(boolean v) {
        this.DEBUG_HITBOX = v;
    }

    public void setRemoveTimer(int v) {
        this.removeTimer = v;
    }

    public void setFirstPersonNoDepth(boolean v) {
        this.firstPersonNoDepth = v;
    }

    public void setHitParticle(ParticleOptions v) {
        this.hitParticle = v;
    }

    public void setParticleCount(int v) {
        this.particleCount = Math.max(0, v);
    }

    public void setParticleSpeed(float v) {
        this.particleSpeed = v;
    }

    public void setParticleSpeedRandom(float v) {
        this.particleSpeedRandom = Math.max(0.0f, v);
    }

    public ParticleOptions getHitParticle() {
        return this.hitParticle;
    }

    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket((Entity)this);
    }

    public void initFacingFromOwner(LivingEntity owner) {
        if (owner != null) {
            this.entityData.set(DATA_FACE_YAW, owner.getYRot());
            this.entityData.set(DATA_FACE_PITCH, owner.getXRot());
        }
    }

    public MeleeProjBase(EntityType<?> entityType, Level level) {
        super(entityType, level);
        this.noCulling = true;
        this.trailLength = 7;
        this.segment = 5;
        this.startAngleDeg = 0.0f;
        this.endAngleDeg = 270.0f;
        this.rotationDuration = 6;
        this.planeRotXDeg = -45.0f;
        this.planeRotYDeg = 90.0f;
        this.planeRotZDeg = 90.0f;
        this.innerRadius = 1.3f;
        this.outerRadius = 4.0f;
        this.tiltAngle = 35.0f;
        this.headFadePortion = 0.05f;
        this.hitboxLength = 2.6f;
        this.hitboxExtendIn = 0.0f;
        this.hitboxExtendOut = 0.0f;
        this.hitboxWidth = 0.8f;
        this.hitboxHeight = 0.8f;
        this.damage = 10.0f;
        this.hitboxSamples = 6;
        this.shakeIntensity = 0.0f;
        this.shakeTime = 4;
        this.hitType = 0;
        this.hitParticle = null;
        this.particleCount = 6;
        this.particleSpeed = 0.4f;
        this.particleSpeedRandom = 0.05f;
        this.useType = 2;
        this.brightness = 0.8f;
        this.removeTimer = 0;
        this.trailTexture = MeleeProjResources.TRAIL_9;
        this.trailColorTexture = MeleeProjResources.COLOR_1;
        this.trailWarpTexture = MeleeProjResources.TRAIL_9;
        this.trailTexture0 = MeleeProjResources.WHITE;
        this.trailTexture1 = MeleeProjResources.COLOR_MAP4;
        this.trailTexture2 = MeleeProjResources.COLOR_MAP4;
        this.trailBloomTexture = MeleeProjResources.MAP_2;
        this.resetSwingState();
    }

    private void resetSwingState() {
        float start;
        this.currentRotation = start = (float)Math.toRadians(this.startAngleDeg);
        this.prevRotation = start;
        if (this.rotationCache == null || this.rotationCache.length != this.trailLength) {
            this.rotationCache = new float[Math.max(1, this.trailLength)];
        }
        Arrays.fill(this.rotationCache, start);
    }

    public void defineSynchedData() {
        this.entityData.define(DATA_FACE_YAW, 0.0f);
        this.entityData.define(DATA_FACE_PITCH, 0.0f);
        this.entityData.define(DATA_OWNER, Optional.empty());
        this.entityData.define(DATA_HELD, false);
    }

    protected Vec3 soundPos() {
        LivingEntity owner = this.resolveOwner();
        if (owner != null) {
            return owner.getEyePosition().add(owner.getLookAngle().scale(1.0));
        }
        return new Vec3(this.getX(), this.getY(), this.getZ());
    }

    protected void playSwingSound(SoundEvent sound, float volume, float pitch) {
        if (sound == null || this.level().isClientSide) {
            return;
        }
        Vec3 p = this.soundPos();
        this.level().playSound(null, p.x, p.y, p.z, sound, SoundSource.PLAYERS, volume, pitch);
    }

    protected void onSwingStart() {
        if (!level().isClientSide && displayStack.getItem() instanceof IMeleeProjListener listener
                && listener.onMeleeSwingStart(this, level(), user)) {
            return;
        }
        if (this.onSound != null) {
            this.playSwingSound(this.onSound, 1.25f, 0.85f + this.random.nextFloat() * 0.4f);
        }
    }

    protected void onSwingHalf() {
        if (!level().isClientSide && displayStack.getItem() instanceof IMeleeProjListener listener
                && listener.onMeleeSwingHalf(this, level(), user)) {
            return;
        }
        if (this.swingSound != null) {
            this.playSwingSound(this.swingSound, 1.25f, 0.85f + this.random.nextFloat() * 0.4f);
        }
    }

    protected void onSwingEnd() {
        if (!level().isClientSide && displayStack.getItem() instanceof IMeleeProjListener listener
                && listener.onMeleeSwingEnd(this, level(), user)) {
            return;
        }
        if (this.endSound != null) {
            this.playSwingSound(this.endSound, 1.25f, 0.85f + this.random.nextFloat() * 0.4f);
        }
    }

    private void hitTarget(LivingEntity target) {
        if (hurtSound != null) {
            playSwingSound(hurtSound, 1.0F, 0.85F + random.nextFloat() * 0.4F);
        }
        if (user instanceof Player player && shakeIntensity != 0.0F) {
            MeleeProjHooks.shakeInRadius(player.position(), 2.5, shakeIntensity, shakeTime);
        }
        if (displayStack.getItem() instanceof IMeleeProjListener listener
                && (listener.onHitTarget(this, level(), user, target)
                    || listener.onHitTarget(this, level(), user, target, hitType))) {
            return;
        }
        if (spellDamageSource == null && user instanceof Player player) {
            target.invulnerableTime = 0;
            target.hurt(player.damageSources().playerAttack(player), damage);
        } else {
            target.hurt(damageSource(), damage);
        }
    }

    public Quaternionf swingRotation() {
        Quaternionf q = new Quaternionf();
        if (this.faceOwnerDirection) {
            float yawRad = (float)Math.toRadians(entityData.get(DATA_FACE_YAW));
            float pitchRad = (float)Math.toRadians(entityData.get(DATA_FACE_PITCH));
            q.rotateY(-yawRad);
            q.rotateX(pitchRad);
            float t = Math.abs(pitchRad) / 1.5707964f;
            t = Mth.clamp((float)t, (float)0.0f, (float)1.0f);
            float xDeg = Mth.lerp((float)t, (float)-6.0f, (float)(-pitchRad * 2.0f));
            q.rotateX((float)Math.toRadians(xDeg));
            q.rotateZ((float)Math.toRadians(this.planeRotZDeg));
        }
        q.rotateX((float)Math.toRadians(this.planeRotXDeg));
        q.rotateY((float)Math.toRadians(this.planeRotYDeg));
        q.rotateZ((float)Math.toRadians(this.planeRotZDeg));
        return q;
    }

    @Override
    public void tick() {
        LivingEntity livingEntity;
        LivingEntity owner;
        super.tick();
        if (this.isHeldByOwner() && (owner = this.resolveOwner()) != null) {
            double cx = owner.getX();
            double cy = owner.getY() + (double)owner.getBbHeight() * 0.65;
            double cz = owner.getZ();
            this.xOld = this.getX();
            this.yOld = this.getY();
            this.zOld = this.getZ();
            this.setPos(cx, cy, cz);
        }
        if (this.user != null && (livingEntity = this.user) instanceof Player) {
            Player player = (Player)livingEntity;
            if (!this.level().isClientSide && player instanceof ServerPlayer) {
                ServerPlayer serverPlayer = (ServerPlayer)player;
                serverPlayer.resetAttackStrengthTicker();
                ResetAttackTickerPacket.send(serverPlayer);
            }
        }
        if (!this.swingStartCalled) {
            this.swingStartCalled = true;
            this.onSwingStart();
        }
        System.arraycopy(rotationCache, 0, rotationCache, 1, trailLength - 1);
        this.rotationCache[0] = this.currentRotation;
        this.prevRotation = this.currentRotation;
        float progress = 1.0F;
        if (timer < rotationDuration) {
            float start = (float) Math.toRadians(startAngleDeg);
            float end = (float) Math.toRadians(endAngleDeg);
            progress = (float) (timer + 1) / rotationDuration;
            currentRotation = start + (end - start) * progress;
        }
        if (!this.swingHalfCalled && progress >= 0.5f) {
            this.swingHalfCalled = true;
            this.onSwingHalf();
        }
        if (!this.level().isClientSide) {
            this.sweepDamage();
        } else {
            this.spawnHitboxParticles();
        }
        ++this.timer;
        if (!this.swingEndCalled && this.timer >= this.rotationDuration) {
            this.swingEndCalled = true;
            this.onSwingEnd();
        }
        if (this.timer > this.rotationDuration) {
            ++this.waitTimer;
        }
        int extraTicks = removeTimer;
        if (removeTimer == -100) {
            extraTicks = switch (rotationDuration) {
                case 1 -> 3;
                case 2 -> 2;
                case 3 -> 1;
                default -> 0;
            };
        }
        if (waitTimer >= rotationDuration * 2 + extraTicks) {
            discard();
        }
    }

    private LivingEntity resolveOwner() {
        ServerLevel sl;
        Entity entity;
        if (this.cachedOwner != null && this.cachedOwner.isAlive()) {
            return this.cachedOwner;
        }
        UUID id = this.getOwnerUUID();
        if (id == null) {
            return null;
        }
        Level lvl = this.level();
        Player p = lvl.getPlayerByUUID(id);
        if (p != null) {
            this.cachedOwner = p;
            return p;
        }
        if (lvl instanceof ServerLevel && (entity = (sl = (ServerLevel)lvl).getEntity(id)) instanceof LivingEntity) {
            LivingEntity le;
            this.cachedOwner = le = (LivingEntity)entity;
            return le;
        }
        return null;
    }

    public Vec3 getHeldRenderCenter(float partialTicks) {
        if (!this.isHeldByOwner()) {
            return null;
        }
        LivingEntity owner = this.resolveOwner();
        if (owner == null) {
            return null;
        }
        double ox = Mth.lerp((double)partialTicks, (double)owner.xOld, (double)owner.getX());
        double oy = Mth.lerp((double)partialTicks, (double)owner.yOld, (double)owner.getY()) + (double)owner.getBbHeight() * 0.65;
        double oz = Mth.lerp((double)partialTicks, (double)owner.zOld, (double)owner.getZ());
        return new Vec3(ox, oy, oz);
    }

    private MeleeSweep sampleSweep(boolean dust) {
        if (Math.abs(currentRotation - prevRotation) < 1.0E-5F) {
            return null;
        }
        if (sweep == null || sweep.samples.length != hitboxSamples + 1) {
            sweep = new MeleeSweep(hitboxSamples);
        }
        Vec3 held = getHeldRenderCenter(1.0F);
        float centerRadius = (innerRadius + outerRadius) * 0.5F + (hitboxExtendOut - hitboxExtendIn) * 0.5F;
        sweep.halfL = (hitboxLength + hitboxExtendIn + hitboxExtendOut) * 0.5F;
        sweep.halfW = hitboxWidth * 0.5F;
        sweep.halfH = hitboxHeight * (dust ? 0.05F : 0.5F);
        float end = prevRotation + (currentRotation - prevRotation);
        sweep.sample(held != null ? held : position(), swingRotation(), prevRotation, end, centerRadius);
        return sweep;
    }

    private void sweepDamage() {
        MeleeSweep arc = sampleSweep(false);
        if (arc == null) {
            return;
        }
        double padding = Math.max(hitboxLength, Math.max(hitboxWidth, hitboxHeight)) + 2.0;
        UUID ownerId = getOwnerUUID();
        List<Entity> candidates = level().getEntities(this, arc.bounds(padding),
                entity -> entity instanceof LivingEntity && !(entity instanceof Player)
                        && entity.isAlive() && !entity.getUUID().equals(ownerId));
        for (Entity entity : candidates) {
            if (!(entity instanceof LivingEntity target) || (alreadyHit != null && alreadyHit.contains(target.getId()))
                    || !arc.intersects(target.getBoundingBox())) {
                continue;
            }
            if (alreadyHit == null) {
                alreadyHit = new IntOpenHashSet(4);
            }
            alreadyHit.add(target.getId());
            float healthBefore = target.getHealth();
            float absorbBefore = target.getAbsorptionAmount();
            hitTarget(target);
            if (displayStack.getItem() instanceof IMeleeProjListener listener) {
                if (listener.onDisplayDamage(this, level(), target, healthBefore, absorbBefore)) {
                    return;
                }
                float actualDamage = healthBefore - target.getHealth() + (absorbBefore - target.getAbsorptionAmount());
                MeleeProjHooks.spawnDamageText(target, Math.max(0.0F, actualDamage));
            }
        }
    }

    private DamageSource damageSource() {
        LivingEntity owner = this.resolveOwner();
        if (this.spellDamageSource != null) {
            AbstractSpell spell = SpellRegistry.getSpell(this.spellDamageSource);
            Entity attacker = owner == null ? this : owner;
            return spell.getDamageSource(this, attacker);
        }
        if (owner != null) {
            return this.level().damageSources().mobAttack(owner);
        }
        return this.level().damageSources().generic();
    }

    private void spawnHitboxParticles() {
        if (hitParticle == null || particleCount <= 0) {
            return;
        }
        MeleeSweep arc = sampleSweep(true);
        if (arc == null) {
            return;
        }
        float sign = Math.signum(currentRotation - prevRotation);
        if (sign == 0.0F) {
            sign = 1.0F;
        }
        for (int i = 0; i < particleCount; i++) {
            MeleeSweep.Sample sample = arc.samples[random.nextInt(arc.samples.length)];
            float rl = (random.nextFloat() * 2.0F - 1.0F) * arc.halfL;
            float rw = (random.nextFloat() * 2.0F - 1.0F) * arc.halfW;
            float rh = (random.nextFloat() * 2.0F - 1.0F) * arc.halfH;
            double px = sample.x + sample.blade.x * rl + sample.tangent.x * rw + arc.normal.x * rh;
            double py = sample.y + sample.blade.y * rl + sample.tangent.y * rw + arc.normal.y * rh;
            double pz = sample.z + sample.blade.z * rl + sample.tangent.z * rw + arc.normal.z * rh;
            double vx = sample.tangent.x * sign * particleSpeed;
            double vy = sample.tangent.y * sign * particleSpeed;
            double vz = sample.tangent.z * sign * particleSpeed;
            if (particleSpeedRandom > 0.0F) {
                vx += (random.nextFloat() * 2.0F - 1.0F) * particleSpeedRandom;
                vy += (random.nextFloat() * 2.0F - 1.0F) * particleSpeedRandom;
                vz += (random.nextFloat() * 2.0F - 1.0F) * particleSpeedRandom;
            }
            level().addParticle(hitParticle, px, py, pz, vx, vy, vz);
        }
    }

    public void readAdditionalSaveData(CompoundTag c) {
        this.timer = c.getInt("Timer");
        this.currentRotation = c.getFloat("Rotation");
        this.prevRotation = c.getFloat("PrevRotation");
        this.waitTimer = c.getInt("WaitTimer");
        if (c.hasUUID("Owner")) {
            this.entityData.set(DATA_OWNER, Optional.of(c.getUUID("Owner")));
        }
        this.faceOwnerDirection = c.getBoolean("FaceDir");
        this.entityData.set(DATA_HELD, c.getBoolean("Held"));
        this.entityData.set(DATA_FACE_YAW, c.getFloat("FaceYaw"));
        this.entityData.set(DATA_FACE_PITCH, c.getFloat("FacePitch"));
        this.swingStartCalled = c.getBoolean("SwStart");
        this.swingHalfCalled = c.getBoolean("SwHalf");
        this.swingEndCalled = c.getBoolean("SwEnd");
        this.removeTimer = c.getInt("RemoveTimer");
        if (c.contains("SpellDamageSource")) {
            this.spellDamageSource = new ResourceLocation(c.getString("SpellDamageSource"));
        } else {
            this.spellDamageSource = null;
        }
        if (c.contains("DisplayTexture")) {
            this.displayTexture = new ResourceLocation(c.getString("DisplayTexture"));
        } else {
            this.displayTexture = null;
        }
    }

    public void addAdditionalSaveData(CompoundTag c) {
        c.putInt("Timer", this.timer);
        c.putFloat("Rotation", this.currentRotation);
        c.putFloat("PrevRotation", this.prevRotation);
        c.putInt("WaitTimer", this.waitTimer);
        UUID ownerId = this.getOwnerUUID();
        if (ownerId != null) {
            c.putUUID("Owner", ownerId);
        }
        c.putBoolean("FaceDir", this.faceOwnerDirection);
        c.putBoolean("Held", entityData.get(DATA_HELD));
        c.putFloat("FaceYaw", entityData.get(DATA_FACE_YAW));
        c.putFloat("FacePitch", entityData.get(DATA_FACE_PITCH));
        c.putBoolean("SwStart", this.swingStartCalled);
        c.putBoolean("SwHalf", this.swingHalfCalled);
        c.putBoolean("SwEnd", this.swingEndCalled);
        c.putInt("RemoveTimer", this.removeTimer);
        if (this.spellDamageSource != null) {
            c.putString("SpellDamageSource", this.spellDamageSource.toString());
        }
        if (this.displayTexture != null) {
            c.putString("DisplayTexture", this.displayTexture.toString());
        }
    }

    public void writeSpawnData(FriendlyByteBuf buf) {
        buf.writeVarInt(this.trailLength);
        buf.writeVarInt(this.segment);
        buf.writeFloat(this.startAngleDeg);
        buf.writeFloat(this.endAngleDeg);
        buf.writeVarInt(this.rotationDuration);
        buf.writeFloat(this.planeRotXDeg);
        buf.writeFloat(this.planeRotYDeg);
        buf.writeFloat(this.planeRotZDeg);
        buf.writeFloat(this.innerRadius);
        buf.writeFloat(this.outerRadius);
        buf.writeFloat(this.tiltAngle);
        buf.writeFloat(this.headFadePortion);
        buf.writeFloat(this.hitboxLength);
        buf.writeFloat(this.hitboxExtendIn);
        buf.writeFloat(this.hitboxExtendOut);
        buf.writeInt(this.removeTimer);
        buf.writeFloat(this.hitboxWidth);
        buf.writeFloat(this.hitboxHeight);
        buf.writeFloat(this.damage);
        buf.writeFloat(this.shakeIntensity);
        buf.writeInt(this.shakeTime);
        buf.writeInt(this.hitType);
        buf.writeVarInt(this.hitboxSamples);
        buf.writeVarInt(this.useType);
        buf.writeFloat(this.brightness);
        buf.writeBoolean(this.faceOwnerDirection);
        buf.writeResourceLocation(this.trailTexture);
        buf.writeResourceLocation(this.trailColorTexture);
        buf.writeResourceLocation(this.trailWarpTexture);
        buf.writeResourceLocation(this.trailTexture0);
        buf.writeResourceLocation(this.trailTexture1);
        buf.writeResourceLocation(this.trailTexture2);
        buf.writeResourceLocation(this.trailBloomTexture);
        buf.writeBoolean(this.spellDamageSource != null);
        if (this.spellDamageSource != null) {
            buf.writeResourceLocation(this.spellDamageSource);
        }
        buf.writeBoolean(this.displayTexture != null);
        if (this.displayTexture != null) {
            buf.writeResourceLocation(this.displayTexture);
        }
        buf.writeBoolean(this.firstPersonNoDepth);
        buf.writeItem(this.getDisplayStack());
        buf.writeInt(this.particleCount);
        buf.writeFloat(this.particleSpeed);
        buf.writeFloat(this.particleSpeedRandom);
        boolean hasParticle = this.hitParticle != null;
        buf.writeBoolean(hasParticle);
        if (hasParticle) {
            buf.writeId((IdMap)BuiltInRegistries.PARTICLE_TYPE, (Object)this.hitParticle.getType());
            this.hitParticle.writeToNetwork(buf);
        }
    }

    public void readSpawnData(FriendlyByteBuf buf) {
        ParticleType type;
        this.trailLength = buf.readVarInt();
        this.segment = buf.readVarInt();
        this.startAngleDeg = buf.readFloat();
        this.endAngleDeg = buf.readFloat();
        this.rotationDuration = buf.readVarInt();
        this.planeRotXDeg = buf.readFloat();
        this.planeRotYDeg = buf.readFloat();
        this.planeRotZDeg = buf.readFloat();
        this.innerRadius = buf.readFloat();
        this.outerRadius = buf.readFloat();
        this.tiltAngle = buf.readFloat();
        this.headFadePortion = buf.readFloat();
        this.hitboxLength = buf.readFloat();
        this.hitboxExtendIn = buf.readFloat();
        this.hitboxExtendOut = buf.readFloat();
        this.removeTimer = buf.readInt();
        this.hitboxWidth = buf.readFloat();
        this.hitboxHeight = buf.readFloat();
        this.damage = buf.readFloat();
        this.shakeIntensity = buf.readFloat();
        this.shakeTime = buf.readInt();
        this.hitType = buf.readInt();
        this.hitboxSamples = buf.readVarInt();
        this.useType = buf.readVarInt();
        this.brightness = buf.readFloat();
        this.faceOwnerDirection = buf.readBoolean();
        this.trailTexture = buf.readResourceLocation();
        this.trailColorTexture = buf.readResourceLocation();
        this.trailWarpTexture = buf.readResourceLocation();
        this.trailTexture0 = buf.readResourceLocation();
        this.trailTexture1 = buf.readResourceLocation();
        this.trailTexture2 = buf.readResourceLocation();
        this.trailBloomTexture = buf.readResourceLocation();
        this.spellDamageSource = buf.readBoolean() ? buf.readResourceLocation() : null;
        this.displayTexture = buf.readBoolean() ? buf.readResourceLocation() : null;
        this.firstPersonNoDepth = buf.readBoolean();
        this.setDisplayStack(buf.readItem());
        this.particleCount = buf.readInt();
        this.particleSpeed = buf.readFloat();
        this.particleSpeedRandom = buf.readFloat();
        this.hitParticle = buf.readBoolean() ? ((type = (ParticleType)buf.readById((IdMap)BuiltInRegistries.PARTICLE_TYPE)) != null ? MeleeProjBase.readParticleOptions(buf, type) : null) : null;
        this.resetSwingState();
    }

    private static <T extends ParticleOptions> T readParticleOptions(FriendlyByteBuf buf, ParticleType<T> type) {
        return (T)type.getDeserializer().fromNetwork(type, buf);
    }
}
