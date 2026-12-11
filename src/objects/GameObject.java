package objects;

import static utilz.Constants.ANI_SPEED;
import static utilz.Constants.ObjectConstants.*;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.geom.Rectangle2D;

import main.Game;

/** Base position, animation, collision, and rendering data for map objects. */
public class GameObject {

	protected int x, y, objType;
	protected Rectangle2D.Float hitbox;
	protected boolean doAnimation, active = true;
	protected int aniTick, aniIndex;
	protected int xDrawOffset, yDrawOffset;

	// Initializes this object.
	public GameObject(int x, int y, int objType) {
		this.x = x;
		this.y = y;
		this.objType = objType;
	}

	// Handles the updateAnimationTick operation.
	protected void updateAnimationTick() {
		aniTick++;
		if (aniTick >= ANI_SPEED) {
			aniTick = 0;
			aniIndex++;
			if (aniIndex >= GetSpriteAmount(objType)) {
				aniIndex = 0;
				if (objType == BARREL || objType == BOX) {
					doAnimation = false;
					active = false;
				} else if (objType == CANNON_LEFT || objType == CANNON_RIGHT)
					doAnimation = false;
			}
		}
	}

	// Handles the reset operation.
	public void reset() {
		aniIndex = 0;
		aniTick = 0;
		active = true;

		if (objType == BARREL || objType == BOX || objType == CANNON_LEFT || objType == CANNON_RIGHT)
			doAnimation = false;
		else
			doAnimation = true;
	}

	// Handles the initHitbox operation.
	protected void initHitbox(int width, int height) {
		hitbox = new Rectangle2D.Float(x, y, (int) (width * Game.SCALE), (int) (height * Game.SCALE));
	}

	// Handles the drawHitbox operation.
	public void drawHitbox(Graphics g, int xLvlOffset) {
		g.setColor(Color.PINK);
		g.drawRect((int) hitbox.x - xLvlOffset, (int) hitbox.y, (int) hitbox.width, (int) hitbox.height);
	}

	// Returns or checks getObjType.
	public int getObjType() {
		return objType;
	}

	// Returns or checks getHitbox.
	public Rectangle2D.Float getHitbox() {
		return hitbox;
	}

	// Returns or checks isActive.
	public boolean isActive() {
		return active;
	}

	// Handles the setActive operation.
	public void setActive(boolean active) {
		this.active = active;
	}

	// Handles the setAnimation operation.
	public void setAnimation(boolean doAnimation) {
		this.doAnimation = doAnimation;
	}

	// Returns or checks getxDrawOffset.
	public int getxDrawOffset() {
		return xDrawOffset;
	}

	// Returns or checks getyDrawOffset.
	public int getyDrawOffset() {
		return yDrawOffset;
	}

	// Returns or checks getAniIndex.
	public int getAniIndex() {
		return aniIndex;
	}

	// Returns or checks getAniTick.
	public int getAniTick() {
		return aniTick;
	}

}
