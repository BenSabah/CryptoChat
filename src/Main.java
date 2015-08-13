import javax.swing.SwingUtilities;

/**
 * The class that runs the CryptoChat window.
 * <p>
 * Happy cow says: "Muuuuuuu.."
 *
 * @author Ben Sabah.
 */

public class Main {
    public static void main(String[] args) {
        String mode = (args.length != 0) ? args[0] : "";
        SwingUtilities.invokeLater(() -> new CryptoChat(mode));
    }
}
