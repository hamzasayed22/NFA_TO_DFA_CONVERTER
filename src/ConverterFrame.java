import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;

@SuppressWarnings("serial")
final class ConverterFrame extends JFrame {
    private final JTextField regexInput = new JTextField("((a | b a*(a | b)a)*)", 32);
    private final JLabel status = new JLabel("Enter a regular expression and choose Convert.");
    private final GraphPanel nfaGraph = new GraphPanel();
    private final GraphPanel dfaGraph = new GraphPanel();
    private final JTable nfaTable = new JTable();
    private final JTable dfaTable = new JTable();
    private final JTextField wordInput = new JTextField(22);
    private Nfa currentNfa;
    private Dfa currentDfa;

    ConverterFrame() {
        super("NFA to DFA Converter — Java");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(900, 680));
        setSize(1120, 850);
        setLocationRelativeTo(null);
        setExtendedState(JFrame.MAXIMIZED_BOTH);
        getContentPane().setBackground(AppTheme.BACKGROUND);
        setLayout(new BorderLayout(10, 10));
        add(buildInputPanel(), BorderLayout.NORTH);
        add(buildTabs(), BorderLayout.CENTER);
        add(buildFooter(), BorderLayout.SOUTH);
        applyTableStyle(nfaTable);
        applyTableStyle(dfaTable);
        convertExpression();
    }

    private JPanel buildInputPanel() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBackground(AppTheme.PANEL);
        panel.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        JLabel title = new JLabel("Regular expression");
        title.setForeground(AppTheme.FOREGROUND);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 13f));
        panel.add(title, BorderLayout.NORTH);
        JPanel row = new JPanel(new BorderLayout(8, 0));
        row.setOpaque(false);
        regexInput.setToolTipText("Use | for union, + for one-or-more, and * for zero-or-more.");
        JButton convertButton = new JButton("Convert to DFA");
        convertButton.addActionListener((ActionEvent event) -> convertExpression());
        regexInput.addActionListener((ActionEvent event) -> convertExpression());
        row.add(regexInput, BorderLayout.CENTER);
        row.add(convertButton, BorderLayout.EAST);
        JComboBox<String> examples = new JComboBox<String>(new String[] {
            "Choose example…", "a*", "a+", "a | b", "ab*c | ba+b", "abc+ | ba*",
            "((a | b a*(a | b)a)*)"
        });
        examples.addActionListener((ActionEvent event) -> {
            String selected = (String) examples.getSelectedItem();
            if (selected != null && !selected.startsWith("Choose")) {
                regexInput.setText(selected);
                convertExpression();
                examples.setSelectedIndex(0);
            }
        });
        JPanel controls = new JPanel(new BorderLayout(8, 0));
        controls.setOpaque(false);
        controls.add(row, BorderLayout.CENTER);
        JPanel right = new JPanel(new BorderLayout(6, 0));
        right.setOpaque(false);
        right.add(examples, BorderLayout.CENTER);
        JButton manual = new JButton("Load manual NFA");
        manual.addActionListener((ActionEvent event) -> loadManualNfa());
        right.add(manual, BorderLayout.EAST);
        controls.add(right, BorderLayout.EAST);
        panel.add(controls, BorderLayout.CENTER);
        return panel;
    }

    private JTabbedPane buildTabs() {
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Generated NFA", new JScrollPane(nfaGraph));
        tabs.addTab("Table 1", new JScrollPane(nfaTable));
        tabs.addTab("Table 2", new JScrollPane(dfaTable));
        tabs.addTab("Resulting DFA", new JScrollPane(dfaGraph));
        return tabs;
    }

    private JPanel buildFooter() {
        JPanel footer = new JPanel(new BorderLayout(8, 8));
        footer.setBackground(AppTheme.PANEL);
        footer.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
        status.setForeground(AppTheme.MUTED);
        footer.add(status, BorderLayout.NORTH);
        JPanel simulation = new JPanel(new BorderLayout(8, 0));
        simulation.setOpaque(false);
        JLabel label = new JLabel("Test a string (ε = empty):");
        label.setForeground(AppTheme.FOREGROUND);
        JButton run = new JButton("Run on DFA");
        run.addActionListener((ActionEvent event) -> testWord());
        simulation.add(label, BorderLayout.WEST);
        simulation.add(wordInput, BorderLayout.CENTER);
        JPanel actions = new JPanel();
        actions.setOpaque(false);
        actions.add(run);
        simulation.add(actions, BorderLayout.EAST);
        footer.add(simulation, BorderLayout.CENTER);
        wordInput.addActionListener((ActionEvent event) -> testWord());
        return footer;
    }

    private void convertExpression() {
        try {
            Nfa nfa = RegexToNfaConverter.convert(regexInput.getText());
            display(nfa);
        } catch (RuntimeException error) {
            showError(error.getMessage());
        }
    }

    private void loadManualNfa() {
        JTextArea editor = new JTextArea(
        "start: q0\naccept: q2\nq0 a q0,q1\nq1 b q2\n", 12, 38);
        editor.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        int result = JOptionPane.showConfirmDialog(this, new JScrollPane(editor),
        "Enter NFA definition", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            Nfa nfa = NfaParser.parse(editor.getText());
            display(nfa);
        } catch (RuntimeException error) {
            showError(error.getMessage());
        }
    }

    private void display(Nfa nfa) {
        currentNfa = nfa;
        currentDfa = SubsetConstruction.convert(nfa);
        nfaGraph.setModel(AutomatonGraph.forNfa(nfa));
        dfaGraph.setModel(AutomatonGraph.forDfa(nfa, currentDfa));
        fillNfaTable(nfa);
        fillDfaTable(nfa, currentDfa);
        status.setText("");
    }

    private void fillNfaTable(Nfa nfa) {
        nfaTable.setModel(AutomatonTables.nfa(nfa));
        applyTableStyle(nfaTable);
    }

    private void fillDfaTable(Nfa nfa, Dfa dfa) {
        dfaTable.setModel(AutomatonTables.dfa(nfa, dfa));
        applyTableStyle(dfaTable);
    }

    private void testWord() {
        if (currentDfa == null) {
            return;
        }
        String word = SubsetConstruction.normalizeInput(wordInput.getText());
        DfaState state = currentDfa.states.get(0);
        List<String> path = new ArrayList<String>();
        path.add(state.id);
        for (int offset = 0; offset < word.length();) {
            int codePoint = word.codePointAt(offset);
            String symbol = new String(Character.toChars(codePoint));
            offset += Character.charCount(codePoint);
            if (!currentNfa.alphabet.contains(symbol)) {
                showError("Rejected: '" + symbol + "' is not in the alphabet.");
                return;
            }
            Transition found = null;
            for (Transition edge : currentDfa.transitions) {
                if (edge.from.equals(state.id) && edge.symbol.equals(symbol)) {
                    found = edge;
                    break;
                }
            }
            if (found == null) {
                showError("Rejected: no transition from state " + state.id + " on '" + symbol + "'.");
                return;
            }
            state = SubsetConstruction.stateById(currentDfa.states, found.to);
            path.add(state.id);
        }
        status.setForeground(state.accept ? new Color(114, 215, 164) : new Color(255, 145, 145));
        status.setText((state.accept ? "Accepted" : "Rejected") + " · DFA path: " +
        String.join(" → ", path));
    }

    private void showError(String message) {
        status.setForeground(new Color(255, 145, 145));
        status.setText(message == null ? "Conversion failed." : message);
    }

    private void applyTableStyle(JTable table) {
        table.setBackground(AppTheme.BACKGROUND);
        table.setForeground(AppTheme.FOREGROUND);
        table.setGridColor(new Color(54, 68, 91));
        table.setSelectionBackground(new Color(62, 82, 119));
        table.setSelectionForeground(AppTheme.FOREGROUND);
        table.setRowHeight(26);
        table.getTableHeader().setBackground(AppTheme.PANEL);
        table.getTableHeader().setForeground(AppTheme.FOREGROUND);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        table.setFillsViewportHeight(true);
    }
}
