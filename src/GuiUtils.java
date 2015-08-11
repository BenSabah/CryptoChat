import javax.swing.*;
import java.io.File;

/**
 * This class handles all the GUI of the program that we want to display to the
 * user while running the CryptoChat program.
 * <p>
 * Happy cow says: "Muuuuuuu.."
 *
 * @author Ben Sabah.
 */

class GuiUtils {

    /**
     * Calling this method opens the file selector window, and returns the
     * selected path of the selected folder as a File object.
     *
     * @return The File object of the selected folder.
     */
    static File folderSelector() {
        JFileChooser fc = new JFileChooser();
        fc.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        fc.setDialogTitle("Please select a folder");

        if (fc.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) {
            return fc.getSelectedFile();
        }
        return null;
    }

    /**
     * Calling this method tries to change the style of the JFrame that invoked
     * it to a Win7 style.
     */
    static void setWinSevenStyle() throws GuiException {
        try {
            UIManager.setLookAndFeel("com.sun.java.swing.plaf.windows.WindowsLookAndFeel");
        } catch (Exception e) {
            throw new GuiException();
        }
    }

    /**
     * This method returns the working screen width.
     *
     * @return The width of the working screen.
     */
    static int getScreenWidth() {
        return java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds().width;
    }

    /**
     * This method returns the working screen height.
     *
     * @return The height of the working screen.
     */
    static int getsScreenHeight() {
        return java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds().height;
    }

    /**
     * Handle all pop-up messages.
     */
    static class PopUpMessages {
        static final int SUCCESS = 1;
        static final int ERROR = 2;

        public static void rawMsg(String msg, String title, int type) {
            java.awt.Toolkit.getDefaultToolkit().beep();
            JOptionPane.showMessageDialog(null, msg, title, type);
        }

        static void errorMsg(String msg) {
            rawMsg(msg, "Error !", ERROR);
        }
    }

    /**
     * Throwable custom Exception if GUI related exceptions present themselves.
     */
    static class GuiException extends Exception {
        public GuiException() {
            super("Error while trying to display GUI");
        }
    }
}