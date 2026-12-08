package blackoutroulette.homingexporbs;

import blackoutroulette.homingexporbs.entitys.EntityHomingExpOrb;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(Constants.MODID)
public class HomingExpOrbs {
	public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES,
			Constants.MODID);
	public static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister
			.create(ForgeRegistries.PARTICLE_TYPES, Constants.MODID);

	// tracking range 64 blocks (4 chunks), update every tick, velocity updates on
	public static final RegistryObject<EntityType<EntityHomingExpOrb>> HOMING_EXP_ORB = ENTITIES.register("homingexporb",
			() -> EntityType.Builder.<EntityHomingExpOrb>of(EntityHomingExpOrb::new, MobCategory.MISC)
					.sized(Constants.SIZE, Constants.SIZE).clientTrackingRange(Constants.HOMING_RANGE / 16)
					.updateInterval(1).setShouldReceiveVelocityUpdates(true)
					.build(Constants.MODID + ":homingexporb"));

	public static final RegistryObject<SimpleParticleType> RAINBOW = PARTICLES.register("rainbow",
			() -> new SimpleParticleType(false));

	public HomingExpOrbs() {
		final IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
		ENTITIES.register(bus);
		PARTICLES.register(bus);
	}
}
