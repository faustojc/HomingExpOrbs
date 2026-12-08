package blackoutroulette.homingexporbs.render;

import com.mojang.blaze3d.vertex.PoseStack;

import blackoutroulette.homingexporbs.Constants;
import blackoutroulette.homingexporbs.HomingExpOrbs;
import blackoutroulette.homingexporbs.entitys.EntityHomingExpOrb;
import blackoutroulette.homingexporbs.particles.ParticleRainbow;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ExperienceOrbRenderer;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Constants.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class RenderHomingExpOrb extends ExperienceOrbRenderer {

	protected RenderHomingExpOrb(EntityRendererProvider.Context context) {
		super(context);
	}

	@SubscribeEvent
	public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
		event.registerEntityRenderer(HomingExpOrbs.HOMING_EXP_ORB.get(), RenderHomingExpOrb::new);
	}

	@SubscribeEvent
	public static void registerParticleProviders(RegisterParticleProvidersEvent event) {
		event.registerSpriteSet(HomingExpOrbs.RAINBOW.get(), ParticleRainbow.Factory::new);
	}

	@Override
	public void render(ExperienceOrb en, float entityYaw, float partialTicks, PoseStack poseStack,
			MultiBufferSource buffer, int packedLight) {
		poseStack.pushPose();
		poseStack.translate(0.0F, -0.2F, 0.0F);
		super.render(en, entityYaw, partialTicks, poseStack, buffer, packedLight);
		poseStack.popPose();
		final EntityHomingExpOrb e = (EntityHomingExpOrb) en;

		final Minecraft mc = Minecraft.getInstance();
		final int ps = mc.options.particles().get().getId();
		if(ps > 1){
			return; // minimal particles case
		}
		if (entityRenderDispatcher.distanceToSqr(e) > 1024.0D) {
			e.lastParticlePos = null; // restart trail when back in range
			return;
		}
		final int particleDistance = Constants.PARTICLE_DISTANCE[ps];

		if(e.lastParticlePos == null) {
			e.lastParticlePos = new Vec3(e.xo, e.yo, e.zo);
		}
		final Vec3 lastPos = e.lastParticlePos;

		Vec3 lastPosDiff = e.position().subtract(lastPos).scale(partialTicks);
		final double positionDist = lastPosDiff.length();
		final int newParticles = (int)(positionDist / particleDistance);
		lastPosDiff = lastPosDiff.scale(particleDistance / positionDist);

		for (int i = 0; i < newParticles; ++i) {
			final Vec3 v = lastPosDiff.scale(i + 1).add(lastPos);
			e.lastParticlePos = v;
			// direct to the engine (like 1.12 effectRenderer.addEffect), bypassing LevelRenderer's extra thinning
			mc.particleEngine.createParticle(HomingExpOrbs.RAINBOW.get(), v.x, v.y, v.z, 0, 0, 0);
		}
	}

	@Override
	public boolean shouldRender(ExperienceOrb e, Frustum frustum, double camX, double camY, double camZ) {
		return ((EntityHomingExpOrb) e).isActive() && frustum.isVisible(e.getBoundingBoxForCulling().inflate(0.5D))
				&& e.distanceToSqr(camX, camY, camZ) <= Constants.HOMING_RANGE * Constants.HOMING_RANGE;
	}

}
