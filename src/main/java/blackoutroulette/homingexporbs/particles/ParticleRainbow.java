package blackoutroulette.homingexporbs.particles;

import blackoutroulette.homingexporbs.Constants;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;

// SpellParticle's constructor is package-private in 1.20, so extend its parent and keep the bits 1.12 relied on
public class ParticleRainbow extends TextureSheetParticle {

	private final SpriteSet sprites;

	protected ParticleRainbow(ClientLevel level, double xCoordIn, double yCoordIn, double zCoordIn, SpriteSet sprites) {
		super(level, xCoordIn, yCoordIn, zCoordIn);
		this.sprites = sprites;
		this.quadSize *= 0.75F; // as SpellParticle
		this.lifetime = Constants.PARTICLE_LIFETIME;
		updateSprite();
		setColor();
	}

	protected void setColor() {
		final float hue = ((float)Math.sin(level.getDayTime() * Constants.COLOR_STEP) + 1F) / 2F;
		// wrap 1.0 to 0.0 like java.awt.Color.getHSBColor (hsvToRgb(1.0) would give yellow)
		final int c = Mth.hsvToRgb(hue % 1.0F, 1.0F, 1.0F);
		setColor((c >> 16 & 255) / 255F, (c >> 8 & 255) / 255F, (c & 255) / 255F);
		setAlpha(Constants.COLOR_ALPHA);
	}

	/**
	 * rainbow.json lists spell_7..spell_0 (old indices 151..144); age N picks entry N, as 1.12's 151 - age.
	 */
	protected void updateSprite() {
		setSprite(sprites.get(this.age, this.lifetime - 1));
	}

	@Override
	public void tick() {
		this.xo = this.x;
		this.yo = this.y;
		this.zo = this.z;

		updateSprite();

		this.age++;
		if (this.age >= this.lifetime) {
			this.remove();
		}
	}

	@Override
	public ParticleRenderType getRenderType() {
		return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
	}

	public static class Factory implements ParticleProvider<SimpleParticleType> {
		private final SpriteSet sprites;

		public Factory(SpriteSet sprites) {
			this.sprites = sprites;
		}

		@Override
		public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
				double xSpeed, double ySpeed, double zSpeed) {
			return new ParticleRainbow(level, x, y, z, sprites);
		}
	}
}
