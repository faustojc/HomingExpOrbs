package blackoutroulette.homingexporbs.entitys;

import java.util.HashMap;
import java.util.Random;
import javax.annotation.Nonnull;
import org.apache.commons.lang3.tuple.MutablePair;
import blackoutroulette.homingexporbs.Constants;
import blackoutroulette.homingexporbs.HomingExpOrbs;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.IEntityAdditionalSpawnData;
import net.minecraftforge.network.NetworkHooks;

public class EntityHomingExpOrb extends ExperienceOrb implements IEntityAdditionalSpawnData {

	// server-only values
	protected static final HashMap<String, MutablePair<Long, Integer>> PLAYER_DELAY_MAP = new HashMap<String, MutablePair<Long, Integer>>();
	public static final Random RNG = new Random();


	public Vec3 lastParticlePos = null;
	protected Player closestPlayer;
	protected Vec3 target;
	protected Vec3 velocity = Vec3.ZERO;
	protected boolean targetIsPlayer = false;
	protected Delay delay = new Delay();
	public int updateStep = 0;
	// ExperienceOrb#age is private in 1.20; own counter, persisted under the same "Age" key
	protected int age = 0;
	// last seen ExperienceOrb#count (private); MAX_VALUE = not read yet
	protected int lastCount = Integer.MAX_VALUE;

	// synchronized values
	protected static final EntityDataAccessor<Boolean> ACTIVE = SynchedEntityData.defineId(EntityHomingExpOrb.class,
			EntityDataSerializers.BOOLEAN);

	public EntityHomingExpOrb(ExperienceOrb orb) {
		this(HomingExpOrbs.HOMING_EXP_ORB.get(), orb.level());
		setPos(orb.getX(), orb.getY(), orb.getZ());
		// copy value, count (merged orbs), age and health
		final CompoundTag tag = new CompoundTag();
		orb.addAdditionalSaveData(tag);
		super.readAdditionalSaveData(tag);
		age = tag.getShort("Age");
	}

	public EntityHomingExpOrb(EntityType<? extends EntityHomingExpOrb> type, Level level) {
		super(type, level);
		this.setNoGravity(true);
		this.noPhysics = true;
	}

	@Override
	protected void defineSynchedData() {
		entityData.define(ACTIVE, false);
	}

	@Override
	public Packet<ClientGamePacketListener> getAddEntityPacket() {
		// vanilla sends ClientboundAddExperienceOrbPacket, which would spawn a plain ExperienceOrb on the client
		return NetworkHooks.getEntitySpawningPacket(this);
	}

	@Override
	public void tick() {
		// super.tick() deliberately not called: no gravity, vanilla follow, merging or orb-age despawn
		if (level().isClientSide) {
			return;
		}

		if (!preconditions()) {
			return;
		}

		calculateTrajectory();
	}

	/**
	 * Checks if the orb should be updated
	 *
	 * @return true if a player in range exists and no delay is set.
	 */
	protected boolean preconditions() {
		// ExperienceOrb#award may merge XP into this orb (count++, vanilla age = 0); count is private,
		// so read it through the vanilla save data and restart our lifetime like vanilla does.
		// ponytail: one small CompoundTag per orb per tick; switch to an access transformer if it ever shows in profiles
		final CompoundTag tag = new CompoundTag();
		super.addAdditionalSaveData(tag);
		final int count = tag.getInt("Count");
		if (count > lastCount) {
			age = 0;
		}
		lastCount = count;

		++age;
		if (age >= Constants.MAX_LIFETIME) {
			discard();
			return false;
		}

		if (closestPlayer != null && (!closestPlayer.isAlive() || closestPlayer.isSpectator()
				|| closestPlayer.level() != level())) {
			// drop stale target; re-acquire like a fresh orb
			closestPlayer = null;
			targetIsPlayer = false;
			velocity = Vec3.ZERO;
			setActive(false);
		}

		delay.decrease();
		if (closestPlayer == null && !delay.hasDelay()) {
			if (playerInRange()) {
				createDummyTarget();
			} else {
				// check again in 20 ticks (1 second)
				delay.add(20);
				return false;
			}
		}

		setActive(!delay.hasDelay() && closestPlayer != null);
		return isActive();
	}

	protected void calculateTrajectory() {
		Vec3 v = getTarget().subtract(position());

		final double lenSq = v.lengthSqr();
		if (!targetIsPlayer && lenSq <= 0.25D) {
			targetIsPlayer = true;
		}

		if (lenSq >= 1e-8D) {
			v = v.normalize().scale(Constants.MAX_VELOCITY);
		}

		// steering
		velocity = velocity.add(v.subtract(velocity).scale(1.0F / Constants.MASS));
		if(velocity.lengthSqr() > Constants.MAX_VELOCITY * Constants.MAX_VELOCITY) {
			velocity = velocity.normalize().scale(Constants.MAX_VELOCITY);
		}
		// xo/yo/zo were already set to the old position by the level before tick()
		setPos(position().add(velocity));
		updatePitchAndYaw();
		++this.updateStep;
	}

	protected Vec3 getTarget() {
		if(targetIsPlayer) {
			return new Vec3(closestPlayer.getX(), closestPlayer.getY() + this.closestPlayer.getEyeHeight() / 2.0D, closestPlayer.getZ());
		}
		return target;
	}

	protected void updatePitchAndYaw() {
		Vec3 direction = new Vec3(getX() - xo, getY() - yo, getZ() - zo);
		if (direction.lengthSqr() < 1e-8D) {
			return;
		}
		direction = direction.normalize();

		this.setXRot((float) Math.toDegrees(-Math.asin(direction.y)));
		this.setYRot(-((float) Mth.atan2(direction.x, direction.z)) * (180F / (float) Math.PI));
	}

	@Override
	public void playerTouch(Player entityIn) {
		entityIn.takeXpDelay = 0;
		// vanilla handles PickupXp event, Mending, and orbs merged via ExperienceOrb#award (count)
		super.playerTouch(entityIn);
	}

	@Override
	public void writeSpawnData(FriendlyByteBuf buffer) {
		buffer.writeInt(value);
	}

	@Override
	public void readSpawnData(FriendlyByteBuf additionalData) {
		value = additionalData.readInt();
	}

	@Override
	public void addAdditionalSaveData(@Nonnull CompoundTag cmp) {
		super.addAdditionalSaveData(cmp);
		cmp.putShort("Age", (short) age);
	}

	@Override
	public void readAdditionalSaveData(@Nonnull CompoundTag cmp) {
		super.readAdditionalSaveData(cmp);
		age = cmp.getShort("Age");
		targetIsPlayer = true;
		delay.add(10);
	}

	protected boolean playerInRange() {
		if (closestPlayer == null || closestPlayer.isSpectator()
				|| closestPlayer.distanceTo(this) > Constants.HOMING_RANGE) {
			closestPlayer = level().getNearestPlayer(this, Constants.HOMING_RANGE);
			if (closestPlayer == null || closestPlayer.isSpectator() || !closestPlayer.isAlive()) {
				closestPlayer = null;
				return false;
			}
			setSpawnDelay();
		}
		return true;
	}

	/**
	 * Creates a dummy target to manipulate the orb trajectory. For esthetics only.
	 */
	protected void createDummyTarget() {
		// horizontal direction player -> orb (Vec3.normalize yields zero instead of NaN when directly above)
		final Vec3 v = new Vec3(getX() - closestPlayer.getX(), 0.0D, getZ() - closestPlayer.getZ()).normalize();

		final double angle = Math
				.toRadians(RNG.nextInt(Constants.MAX_ANGLE - Constants.MIN_ANGLE) + Constants.MIN_ANGLE);
		final double rotXZ = Math.cos(angle);
		final double rotY = Math.sin(angle);

		final double scale = Math.max(0.5D, closestPlayer.distanceTo(this) / (Constants.HOMING_RANGE / 2));
		target = new Vec3(v.z * rotXZ, rotY, -v.x * rotXZ).scale(scale).add(position());
	}

	@Override
	public boolean hurt(DamageSource source, float amount) {
		return false;
	}

	public boolean isActive() {
		return entityData.get(ACTIVE);
	}

	protected void setActive(boolean b) {
		entityData.set(ACTIVE, b);
	}

	/**
	 * Lets orbs fly with a slight delay to each other based on player. For
	 * esthetics only.
	 */
	protected void setSpawnDelay() {
		final String username = closestPlayer.getName().getString();
		final long worldTime = level().getGameTime();

		MutablePair<Long, Integer> pair = PLAYER_DELAY_MAP.get(username);
		if (pair == null) {
			pair = new MutablePair<>(worldTime, 0);
			PLAYER_DELAY_MAP.put(username, pair);
		}

		final int i = Constants.MAX_SPAWN_DELAY / 2;
		final int rand = EntityHomingExpOrb.RNG.nextInt(Constants.MAX_SPAWN_DELAY - i) + i;
		pair.setRight(Math.min(Constants.MAX_QUEUED_SPAWN_DELAY,
				Math.max(0, pair.getRight() + rand - (int) (worldTime - pair.getLeft()))));
		pair.setLeft(worldTime);

		delay.add(pair.getRight());
	}

	/**
	 * Safety class to avoid logic errors.
	 */
	class Delay {
		private int delay = 0;

		public boolean hasDelay() {
			return this.delay > 0;
		}

		public void add(int delay) {
			this.delay += Math.abs(delay);
		}

		public void decrease() {
			if (this.delay > 0) {
				--this.delay;
			}
		}
	}

}
