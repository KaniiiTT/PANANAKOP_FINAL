package main;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import mapEditor.MapEditor;

/** Application entry point for launching the game or map editor. */
public class MainClass {
	
	// Performs the main operation.
	public static void main(String[] args) {
		// Use the first command-line argument to select the map editor instead of the game.
		if (args.length > 0 && "--editor".equalsIgnoreCase(args[0])) {
			MapEditor.main(args);
			return;
		}

		// Create the Swing game window on Swing's Event Dispatch Thread.
		SwingUtilities.invokeLater(() -> {
			try {
				// Constructing Game initializes the main game window and its systems.
				new Game();
			} catch (RuntimeException e) {
				// Show startup failures in both the console and a user-facing dialog.
				e.printStackTrace();
				JOptionPane.showMessageDialog(null, "The game could not start:\n" + e.getMessage(),
						"Pananakop startup error", JOptionPane.ERROR_MESSAGE);
			}
		});
	}
}																																																																																																																																																																																																																																																																																																																																																																																																																																																																																																					

