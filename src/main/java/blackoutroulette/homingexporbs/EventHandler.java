package blackoutroulette.homingexporbs;

import blackoutroulette.homingexporbs.entitys.EntityHomingExpOrb;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Constants.MODID)
public class EventHandler {

	@SubscribeEvent(priority = EventPriority.LOWEST)
	public static void onEntityXpOrbSpawn(EntityJoinLevelEvent event) {
		final Entity e = event.getEntity();
		final Level w = event.getLevel();
		// orbs loaded from disk are left alone: Forge warns that adding entities during chunk load can deadlock
		if (w.isClientSide || event.loadedFromDisk() || e.getClass() != ExperienceOrb.class) {
			return;
		}

		// only drop the vanilla orb if the replacement actually joined, otherwise its XP would be lost
		if (w.addFreshEntity(new EntityHomingExpOrb((ExperienceOrb) e))) {
			e.discard();
			event.setCanceled(true);
		}
	}
}
