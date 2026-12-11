package main;

import java.awt.event.WindowEvent;
import java.awt.event.WindowFocusListener;
import java.awt.event.WindowAdapter;
import java.awt.GraphicsEnvironment;
import java.awt.Image;
import java.awt.Rectangle;
import java.awt.Taskbar;

import java.awt.image.BufferedImage;
import java.util.List;

import javax.swing.JFrame;

import utilz.LoadSave;

/** Creates and configures the game's top-level Swing window. */
public class GameWindow {
	private JFrame jframe;

	// Initializes this object.
	public GameWindow(GamePanel gamePanel) {
		this(gamePanel, false, null);
	}

	// Initializes this object.
	public GameWindow(GamePanel gamePanel, boolean testMode, Runnable onTestClosed) {

		jframe = new JFrame(testMode ? "Pananakop - Map Test" : "Pananakop");

		try {
			BufferedImage icon = LoadSave.GetSpriteAtlas("Pananakop_Icon.png");
			List<Image> icons = List.of(
					icon.getScaledInstance(16, 16, Image.SCALE_SMOOTH),
					icon.getScaledInstance(32, 32, Image.SCALE_SMOOTH),
					icon.getScaledInstance(48, 48, Image.SCALE_SMOOTH),
					icon.getScaledInstance(64, 64, Image.SCALE_SMOOTH));
			jframe.setIconImages(icons);
			if (Taskbar.isTaskbarSupported())
				Taskbar.getTaskbar().setIconImage(icon);
		} catch (RuntimeException ignored) {
			// Keep the default icon if the custom icon cannot be loaded.
		}

		jframe.setDefaultCloseOperation(testMode ? JFrame.DISPOSE_ON_CLOSE : JFrame.EXIT_ON_CLOSE);
		jframe.add(gamePanel);
		
		jframe.setResizable(false);
		jframe.pack();

		// Keep the title bar on-screen even when the fixed game area is larger
		// than the monitor (for example, on a 1366x768 laptop display).
		Rectangle usableScreen = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
		int x = usableScreen.x + Math.max(0, (usableScreen.width - jframe.getWidth()) / 2);
		int y = usableScreen.y + Math.max(0, (usableScreen.height - jframe.getHeight()) / 2);
		jframe.setLocation(x, y);
		jframe.setVisible(true);
		jframe.toFront();
		jframe.requestFocus();
		javax.swing.SwingUtilities.invokeLater(gamePanel::requestFocusInWindow);
		jframe.addWindowFocusListener(new WindowFocusListener() {

			@Override
			// Performs the windowLostFocus operation.
			public void windowLostFocus(WindowEvent e) {
				gamePanel.getGame().windowFocusLost();
			}

			@Override
			// Performs the windowGainedFocus operation.
			public void windowGainedFocus(WindowEvent e) {
				gamePanel.getGame().windowFocusGained();

			}
		});
		if (testMode)
			jframe.addWindowListener(new WindowAdapter() {
				@Override
				// Performs the windowClosed operation.
				public void windowClosed(WindowEvent event) {
					gamePanel.getGame().stopGameLoop();
					utilz.SoundManager.shutdown();
					if (onTestClosed != null)
						onTestClosed.run();
				}
			});

	}

	// Handles the close operation.
	public void close() {
		jframe.dispose();
	}

}
