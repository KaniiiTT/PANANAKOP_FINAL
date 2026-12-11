package levels;

import java.awt.Point;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

import entities.Alimango;
import entities.MagellanImproved;
import entities.Boar;
import entities.Conquistador;
import entities.Espinosa;
import entities.Monkey;
import entities.Gorilla;
import main.Game;
import objects.Cannon;
import objects.GameContainer;
import objects.Potion;
import objects.Spike;
import objects.Trap;
import utilz.HelpMethods;

import static utilz.HelpMethods.GetLevelData;
import static utilz.HelpMethods.GetCrabs;
import static utilz.HelpMethods.GetPlayerSpawn;

public class Level {

	private BufferedImage img;
	private BufferedImage[][] modernTiles;
	private List<LevelDecoration> decorations;
	private int[][] lvlData;
	private ArrayList<Alimango> crabs;
	private ArrayList<MagellanImproved> magellanImproveds;
	private ArrayList<Boar> boars;
	private ArrayList<Conquistador> conquistadors;
	private ArrayList<Espinosa> espinosas;          // with the other enemy lists
	private ArrayList<Monkey> monkeys;
	private ArrayList<Gorilla> gorillas;
	private ArrayList<Potion> potions;
	private ArrayList<Spike> spikes;
	private ArrayList<Trap> traps;
	private ArrayList<GameContainer> containers;
	private ArrayList<Cannon> cannons;
	private int lvlTilesWide;
	private int maxTilesOffset;
	private int maxLvlOffsetX;
	private Point playerSpawn;

	// Initializes this object.
	public Level(BufferedImage img, int levelNumber) {
		this(img, utilz.LoadSave.GetModernLevelTiles(levelNumber, img.getWidth(), img.getHeight()),
				utilz.LoadSave.GetLevelDecorations(levelNumber));
	}

	// Initializes this object.
	public Level(BufferedImage img, BufferedImage[][] modernTiles) {
		this(img, modernTiles, List.of());
	}

	// Initializes this object.
	public Level(BufferedImage img, BufferedImage[][] modernTiles, List<LevelDecoration> decorations) {
		this.img = img;
		if (modernTiles.length != img.getHeight())
			throw new IllegalArgumentException("Modern tile height must match the level image.");
		for (BufferedImage[] row : modernTiles)
			if (row.length != img.getWidth())
				throw new IllegalArgumentException("Modern tile width must match the level image.");
		this.modernTiles = modernTiles;
		this.decorations = new ArrayList<>(decorations);
		createLevelData();
		createEnemies();
		createPotions();
		createContainers();
		createSpikes();
		createTraps();
		createCannons();
		calcLvlOffsets();
		calcPlayerSpawn();
	}

	// Handles the createCannons operation.
	private void createCannons() {
		cannons = HelpMethods.GetCannons(img);
	}

	// Handles the createSpikes operation.
	private void createSpikes() {
		spikes = HelpMethods.GetSpikes(img);
	}

	// Handles the createTraps operation.
	private void createTraps() {
		traps = HelpMethods.GetTraps(img);
	}

	// Handles the createContainers operation.
	private void createContainers() {
		containers = HelpMethods.GetContainers(img);
	}

	// Handles the createPotions operation.
	private void createPotions() {
		potions = HelpMethods.GetPotions(img);
	}

	// Performs the calcPlayerSpawn operation.
	private void calcPlayerSpawn() {
		playerSpawn = GetPlayerSpawn(img);
	}

	// Performs the calcLvlOffsets operation.
	private void calcLvlOffsets() {
		lvlTilesWide = img.getWidth();
		maxTilesOffset = lvlTilesWide - Game.TILES_IN_WIDTH;
		maxLvlOffsetX = Game.TILES_SIZE * maxTilesOffset;
	}

	// Handles the createEnemies operation.
	private void createEnemies() {
		crabs = GetCrabs(img);
		magellanImproveds = HelpMethods.GetMagellanImproveds(img);
		boars = HelpMethods.GetBoars(img);
		conquistadors = HelpMethods.GetConquistadors(img);
		espinosas = HelpMethods.GetEspinosas(img);
		monkeys = HelpMethods.GetMonkeys(img);
		gorillas = HelpMethods.GetGorillas(img);
	}

	// Handles the createLevelData operation.
	private void createLevelData() {
		lvlData = GetLevelData(img);
		// Modern block tiles are stored in the sidecar file, so they must also
		// become solid collision cells just like classic ground tiles.
		for (int y = 0; y < modernTiles.length; y++)
			for (int x = 0; x < modernTiles[y].length; x++)
				if (modernTiles[y][x] != null)
					lvlData[y][x] = 0;
	}

	// Returns or checks getSpriteIndex.
	public int getSpriteIndex(int x, int y) {
		// A custom tile has its own sprite; keep the classic cell underneath empty.
		if (modernTiles[y][x] != null)
			return 11;
		return lvlData[y][x];
	}

	// Returns or checks getModernTile.
	public BufferedImage getModernTile(int x, int y) {
		return modernTiles[y][x];
	}

	// Returns or checks getDecorations.
	public List<LevelDecoration> getDecorations() {
		return decorations;
	}

	// Returns or checks getLevelData.
	public int[][] getLevelData() {
		return lvlData;
	}

	/** Opens or closes a tutorial gate column in the collision and draw data. */
	public void setTutorialGateOpen(int tileX, boolean open) {
		if (tileX < 0 || tileX >= lvlData[0].length)
			return;
		// Keep the three floor rows solid; only the gate's vertical column opens.
		for (int y = 0; y < Math.min(Game.TILES_IN_HEIGHT - 3, lvlData.length); y++)
			lvlData[y][tileX] = open ? 11 : 0;
	}

	// Returns or checks getLvlOffset.
	public int getLvlOffset() {
		return maxLvlOffsetX;
	}

	// Returns or checks getCrabs.
	public ArrayList<Alimango> getCrabs() {
		return crabs;
	}

	// Returns or checks getMagellanImproveds.
	public ArrayList<MagellanImproved> getMagellanImproveds() { return magellanImproveds; }

	// Returns or checks getBoars.
	public ArrayList<Boar> getBoars() {
		return boars;
	}

	// Returns or checks getConquistadors.
	public ArrayList<Conquistador> getConquistadors() {
		return conquistadors;
	}
	// Returns or checks getEspinosas.
	public ArrayList<Espinosa> getEspinosas() {
		return espinosas;
	}

	// Returns or checks getMonkeys.
	public ArrayList<Monkey> getMonkeys() {
		return monkeys;
	}

	// Returns or checks getGorillas.
	public ArrayList<Gorilla> getGorillas() {
		return gorillas;
	}

	// Returns or checks getPlayerSpawn.
	public Point getPlayerSpawn() {
		return playerSpawn;
	}

	// Returns or checks getPotions.
	public ArrayList<Potion> getPotions() {
		return potions;
	}

	// Returns or checks getContainers.
	public ArrayList<GameContainer> getContainers() {
		return containers;
	}

	// Returns or checks getSpikes.
	public ArrayList<Spike> getSpikes() {
		return spikes;
	}

	// Returns or checks getTraps.
	public ArrayList<Trap> getTraps() {
		return traps;
	}
	
	// Returns or checks getCannons.
	public ArrayList<Cannon> getCannons(){
		return cannons;
	}

}
