package ui;

import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.Graphics;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import main.Game;
import utilz.LoadSave;

/** Floating damage numbers rendered from the shared digit strips. */
public final class DamageUI {
	private static final float LIFETIME_SECONDS = 0.9f;
	private static final int SOURCE_DIGIT_WIDTH = 22;
	private static final int SOURCE_DIGIT_HEIGHT = 32;
	private final BufferedImage normalDigits = LoadSave.GetSpriteAtlas("damage ui/dmg_digits_normal.png");
	private final BufferedImage criticalDigits = LoadSave.GetSpriteAtlas("damage ui/dmg_digits_crit.png");
	private final BufferedImage blockedDigits = LoadSave.GetSpriteAtlas("damage ui/dmg_digits_blocked.png");
	private final List<DamageNumber> numbers = new ArrayList<>();

	public void addDamage(int amount, float worldX, float worldY, boolean critical, boolean blocked) {
		BufferedImage strip = blocked ? blockedDigits : critical ? criticalDigits : normalDigits;
		numbers.add(new DamageNumber(Math.max(0, amount), worldX, worldY, strip, critical));
	}

	public void update(float dt) {
		float elapsed = Math.max(0f, dt);
		Iterator<DamageNumber> iterator = numbers.iterator();
		while (iterator.hasNext()) {
			DamageNumber number = iterator.next();
			number.age += elapsed;
			if (number.age >= LIFETIME_SECONDS)
				iterator.remove();
		}
	}

	public void draw(Graphics graphics, int cameraX) {
		Graphics2D g = (Graphics2D) graphics.create();
		for (DamageNumber number : numbers) {
			float progress = number.age / LIFETIME_SECONDS;
			float alpha = progress < 0.68f ? 1f : (1f - progress) / 0.32f;
			float scale = Game.SCALE * (number.critical ? 0.62f : 0.54f);
			int digitWidth = Math.max(7, Math.round(SOURCE_DIGIT_WIDTH * scale));
			int digitHeight = Math.max(10, Math.round(SOURCE_DIGIT_HEIGHT * scale));
			String text = Integer.toString(number.amount);
			int gap = Math.max(0, Math.round(1f * scale));
			int totalWidth = text.length() * digitWidth + (text.length() - 1) * gap;
			int x = Math.round(number.worldX - cameraX - totalWidth / 2f);
			int y = Math.round(number.worldY - 18f * Game.SCALE - progress * 30f * Game.SCALE);
			g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.max(0f, Math.min(1f, alpha))));
			for (int i = 0; i < text.length(); i++) {
				int digit = text.charAt(i) - '0';
				int dx = x + i * (digitWidth + gap);
				g.drawImage(number.digitStrip, dx, y, dx + digitWidth, y + digitHeight,
						digit * SOURCE_DIGIT_WIDTH, 0, (digit + 1) * SOURCE_DIGIT_WIDTH, SOURCE_DIGIT_HEIGHT, null);
			}
		}
		g.dispose();
	}

	public void clear() {
		numbers.clear();
	}

	private static final class DamageNumber {
		private final int amount;
		private final float worldX;
		private final float worldY;
		private final BufferedImage digitStrip;
		private final boolean critical;
		private float age;

		private DamageNumber(int amount, float worldX, float worldY, BufferedImage digitStrip, boolean critical) {
			this.amount = amount;
			this.worldX = worldX;
			this.worldY = worldY;
			this.digitStrip = digitStrip;
			this.critical = critical;
		}
	}
}
