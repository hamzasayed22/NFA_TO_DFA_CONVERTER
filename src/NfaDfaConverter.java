import javax.swing.SwingUtilities;

public final class NfaDfaConverter {
    private NfaDfaConverter() { }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new ConverterFrame().setVisible(true));
    }
}
