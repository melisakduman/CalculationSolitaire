package calcsol;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

import calcsol.gui.MainFrame;

/**
 * Program entry point. The window is created on the event-dispatch thread.
 */
public class CalculationSolitaireApp {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                try {
                    UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
                } catch (Exception e) {
                    // The default look and feel is fine; report why the system one failed.
                    System.err.println("System look and feel not available: " + e.getMessage());
                }
                MainFrame frame = new MainFrame();
                frame.setVisible(true);
            }
        });
    }
}
