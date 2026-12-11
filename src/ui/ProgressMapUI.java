package ui;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.awt.geom.RoundRectangle2D;

import main.Game;
import utilz.LoadSave;

/** Shared progression map for the inter-stage screen and gameplay minimap. */
public final class ProgressMapUI {
	private static final int STATE_COUNT = 6;
	private static final int ROUTE_COUNT = 4;
	private static final int FOG_FRAME_COUNT = 6;
	private static final float MAP_ASPECT = 1568f / 1186f;
	private static final BufferedImage[] PROGRESS_MAPS = loadMaps();
	private static final BufferedImage[][] ROUTE_FLOWS = loadRouteFlows();
	private static final BufferedImage[] FOG_FRAMES = loadFogFrames();
	private static final float FOG_REVEAL_SECONDS = 1.35f;
	private static final float ROUTE_TRAVEL_SECONDS = 3.6f;
	// Route 1 connects Barangay Mactan back toward Forest of Mactan; routes 2-4
	// continue from west to east across the island.
	private static final float[] ROUTE_START_X = { 0.51f, 0.32f, 0.60f, 0.77f };
	private static final float[] ROUTE_END_X = { 0.32f, 0.61f, 0.78f, 0.94f };
	private int transitioningStage;
	private float fogRevealElapsed;
	private float routeTravelElapsed;

    // Handles the loadRouteFlows operation.
    private static BufferedImage[][] loadRouteFlows() {
		BufferedImage[][] routes = new BufferedImage[ROUTE_COUNT][4];
		for (int route = 0; route < ROUTE_COUNT; route++)
			for (int frame = 0; frame < routes[route].length; frame++)
				routes[route][frame] = LoadSave.GetSpriteAtlas(
						"mapUI/routes/route_" + (route + 1) + "_flow_" + frame + ".png");
		return routes;
	}

	// Handles the loadMaps operation.
	private static BufferedImage[] loadMaps() {
		BufferedImage[] maps = new BufferedImage[STATE_COUNT];
		for (int i = 0; i < maps.length; i++)
			maps[i] = LoadSave.GetSpriteAtlas("mapUI/progress_states/map_progress_" + i + "@2x.png");
		return maps;
	}

	// Handles the loadFogFrames operation.
	private static BufferedImage[] loadFogFrames() {
		BufferedImage[] frames = new BufferedImage[FOG_FRAME_COUNT];
		for (int i = 0; i < frames.length; i++)
			frames[i] = LoadSave.GetSpriteAtlas("mapUI/fog/fog_" + i + ".png");
		return frames;
	}

	// Performs the stateFor operation.
	private int stateFor(int completedStages) {
		return Math.max(0, Math.min(STATE_COUNT - 1, completedStages));
	}

	// Performs the beginRouteTransition operation.
	public void beginRouteTransition(int completedStage) {
		transitioningStage = completedStage >= 1 && completedStage < STATE_COUNT ? completedStage : 0;
		fogRevealElapsed = 0f;
		routeTravelElapsed = 0f;
	}

	// Handles the update operation.
	public void update(float dt) {
		if (transitioningStage <= 0)
			return;
		float remainingDt = Math.max(0f, dt);
		if (fogRevealElapsed < FOG_REVEAL_SECONDS) {
			float fogTimeRemaining = FOG_REVEAL_SECONDS - fogRevealElapsed;
			float fogTimeUsed = Math.min(fogTimeRemaining, remainingDt);
			fogRevealElapsed += fogTimeUsed;
			remainingDt -= fogTimeUsed;
		}
		if (transitioningStage <= ROUTE_COUNT && routeTravelElapsed < ROUTE_TRAVEL_SECONDS)
			routeTravelElapsed = Math.min(ROUTE_TRAVEL_SECONDS, routeTravelElapsed + remainingDt);
	}

	// Returns or checks isRouteTransitionComplete.
	public boolean isRouteTransitionComplete() {
		return transitioningStage == 0 || (fogRevealElapsed >= FOG_REVEAL_SECONDS
				&& (transitioningStage > ROUTE_COUNT || routeTravelElapsed >= ROUTE_TRAVEL_SECONDS));
	}

	// Handles the drawMiniMap operation.
	public void drawMiniMap(Graphics graphics, int completedStages) {
		Graphics2D g = (Graphics2D) graphics.create();
		BufferedImage map = PROGRESS_MAPS[stateFor(completedStages)];
		int width = Math.min(Math.round(Game.GAME_WIDTH * 0.22f), Math.round(252 * Game.SCALE));
		int height = Math.round(width / MAP_ASPECT);
		int margin = Math.max(8, Math.round(10 * Game.SCALE));
		int x = Game.GAME_WIDTH - width - margin;
		int y = margin;
		g.setColor(new Color(12, 18, 30, 110));
		g.fillRoundRect(x - 3, y - 3, width + 6, height + 6, 10, 10);
		g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
		g.drawImage(map, x, y, width, height, null);
		g.dispose();
	}

	// Handles the drawFullMap operation.
	public void drawFullMap(Graphics graphics, int completedStages) {
		Graphics2D g = (Graphics2D) graphics.create();
		boolean transitionInProgress = transitioningStage > 0 && !isRouteTransitionComplete();
		boolean routeInMotion = transitioningStage > 0 && transitioningStage <= ROUTE_COUNT
				&& fogRevealElapsed >= FOG_REVEAL_SECONDS && routeTravelElapsed < ROUTE_TRAVEL_SECONDS;
		int mapState = transitionInProgress ? transitioningStage - 1 : completedStages;
		BufferedImage map = PROGRESS_MAPS[stateFor(mapState)];
		int height = Math.round(Game.GAME_HEIGHT * 0.84f);
		int width = Math.round(height * MAP_ASPECT);
		int x = (Game.GAME_WIDTH - width) / 2;
		int y = Math.round(Game.GAME_HEIGHT * 0.025f);
		g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
		g.drawImage(map, x, y, width, height, null);
		if (transitioningStage > 0 && fogRevealElapsed < FOG_REVEAL_SECONDS) {
			float framePosition = fogRevealElapsed / FOG_REVEAL_SECONDS * (FOG_FRAME_COUNT - 1);
			int frame = Math.min(FOG_FRAME_COUNT - 1, (int) framePosition);
			int nextFrame = Math.min(FOG_FRAME_COUNT - 1, frame + 1);
			float blend = framePosition - frame;
			drawWeightedFrame(g, FOG_FRAMES[frame], x, y, width, height, nextFrame == frame ? 1f : 1f - blend);
			if (nextFrame != frame && blend > 0f)
				drawWeightedFrame(g, FOG_FRAMES[nextFrame], x, y, width, height, blend);
		}
		if (routeInMotion) {
			float rawProgress = routeTravelElapsed / ROUTE_TRAVEL_SECONDS;
			float progress = rawProgress * rawProgress * (3f - 2f * rawProgress);
			float flowPosition = routeTravelElapsed * 2.5f;
			int frame = ((int) flowPosition) % ROUTE_FLOWS[transitioningStage - 1].length;
			int nextFrame = (frame + 1) % ROUTE_FLOWS[transitioningStage - 1].length;
			float frameBlend = flowPosition - (int) flowPosition;
			float startX = ROUTE_START_X[transitioningStage - 1];
			float endX = ROUTE_END_X[transitioningStage - 1];
			int revealX = x + Math.round(width * (startX + (endX - startX) * progress));
			if (endX >= startX)
				g.clipRect(x, y, Math.max(1, revealX - x), height);
			else
				g.clipRect(revealX, y, Math.max(1, x + width - revealX), height);
			float routeAlpha = Math.min(1f, rawProgress * 3f);
			drawWeightedFrame(g, ROUTE_FLOWS[transitioningStage - 1][frame], x, y, width, height,
					routeAlpha * (1f - frameBlend));
			if (frameBlend > 0f)
				drawWeightedFrame(g, ROUTE_FLOWS[transitioningStage - 1][nextFrame], x, y, width, height,
						routeAlpha * frameBlend);
		}
		g.setComposite(AlphaComposite.SrcOver);
		drawMapBorder(g, x, y, width, height);
		g.dispose();
	}

	// Handles the drawWeightedFrame operation.
	private void drawWeightedFrame(Graphics2D g, BufferedImage image, int x, int y, int width, int height,
			float alpha) {
		if (alpha <= 0f)
			return;
		g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.min(1f, alpha)));
		g.drawImage(image, x, y, width, height, null);
	}

	// Handles the drawMapBorder operation.
	private void drawMapBorder(Graphics2D g, int x, int y, int width, int height) {
		Graphics2D border = (Graphics2D) g.create();
		float unit = Math.max(1f, Game.SCALE);
		float inset = 5f * unit;
		float bx = x - inset;
		float by = y - inset;
		float bw = width + inset * 2f;
		float bh = height + inset * 2f;
		float arc = 24f * unit;
		border.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		border.setColor(new Color(10, 25, 48, 155));
		border.setStroke(new BasicStroke(4f * unit));
		border.draw(new RoundRectangle2D.Float(bx, by, bw, bh, arc, arc));
		border.setColor(new Color(238, 244, 247, 220));
		border.setStroke(new BasicStroke(1.5f * unit));
		border.draw(new RoundRectangle2D.Float(bx, by, bw, bh, arc, arc));

		border.setColor(new Color(255, 194, 62, 245));
		border.setStroke(new BasicStroke(3f * unit, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		float accent = 23f * unit;
		float edge = 19f * unit;
		border.drawLine(Math.round(bx + edge), Math.round(by), Math.round(bx + edge + accent), Math.round(by));
		border.drawLine(Math.round(bx), Math.round(by + edge), Math.round(bx), Math.round(by + edge + accent));
		border.drawLine(Math.round(bx + bw - edge - accent), Math.round(by), Math.round(bx + bw - edge), Math.round(by));
		border.drawLine(Math.round(bx + bw), Math.round(by + edge), Math.round(bx + bw), Math.round(by + edge + accent));
		border.drawLine(Math.round(bx + edge), Math.round(by + bh), Math.round(bx + edge + accent), Math.round(by + bh));
		border.drawLine(Math.round(bx), Math.round(by + bh - edge - accent), Math.round(bx), Math.round(by + bh - edge));
		border.drawLine(Math.round(bx + bw - edge - accent), Math.round(by + bh), Math.round(bx + bw - edge), Math.round(by + bh));
		border.drawLine(Math.round(bx + bw), Math.round(by + bh - edge - accent), Math.round(bx + bw), Math.round(by + bh - edge));
		border.dispose();
	}
}
