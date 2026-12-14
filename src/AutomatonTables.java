import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import javax.swing.table.DefaultTableModel;

final class AutomatonTables {
    private AutomatonTables() {
    }

    static DefaultTableModel nfa(Nfa nfa) {
        Object[] columns = new Object[nfa.alphabet.size() + 2];
        columns[0] = "";
        for (int i = 0; i < nfa.alphabet.size(); i++) {
            columns[i + 1] = nfa.alphabet.get(i);
        }
        columns[nfa.alphabet.size() + 1] = "ε-closure";

        Object[][] rows = new Object[nfa.states.size()][columns.length];
        for (int row = 0; row < nfa.states.size(); row++) {
            String state = nfa.states.get(row);
            rows[row][0] = stateLabel(nfa, state);
            for (int column = 0; column < nfa.alphabet.size(); column++) {
                rows[row][column + 1] = targets(nfa, state, nfa.alphabet.get(column));
            }
            rows[row][nfa.alphabet.size() + 1] = SubsetConstruction.formatSubset(
                SubsetConstruction.epsilonClosure(nfa, Collections.singleton(state)));
        }
        return readOnly(rows, columns);
    }

    static DefaultTableModel dfa(Nfa nfa, Dfa dfa) {
        List<DfaState> visible = new ArrayList<DfaState>();
        for (DfaState state : dfa.states) {
            if (!state.subset.isEmpty()) {
                visible.add(state);
            }
        }

        Object[] columns = new Object[nfa.alphabet.size() + 1];
        columns[0] = "";
        for (int i = 0; i < nfa.alphabet.size(); i++) {
            columns[i + 1] = nfa.alphabet.get(i);
        }
        Object[][] rows = new Object[visible.size()][columns.length];
        for (int row = 0; row < visible.size(); row++) {
            DfaState state = visible.get(row);
            rows[row][0] = stateLabel(state, SubsetConstruction.formatSubset(state.subset));
            for (int column = 0; column < nfa.alphabet.size(); column++) {
                String symbol = nfa.alphabet.get(column);
                String targetSubset = "";
                for (Transition edge : dfa.transitions) {
                    if (edge.from.equals(state.id) && edge.symbol.equals(symbol)) {
                        DfaState target = SubsetConstruction.stateById(dfa.states, edge.to);
                        if (!target.subset.isEmpty()) {
                            targetSubset = SubsetConstruction.formatSubset(target.subset);
                        }
                        break;
                    }
                }
                rows[row][column + 1] = targetSubset;
            }
        }
        return readOnly(rows, columns);
    }

    private static String targets(Nfa nfa, String state, String symbol) {
        List<String> destinations = new ArrayList<String>();
        for (Transition edge : nfa.transitions) {
            if (edge.from.equals(state) && edge.symbol.equals(symbol) &&
                !destinations.contains(edge.to)) {
                destinations.add(edge.to);
            }
        }
        return destinations.isEmpty() ? "–" :
            SubsetConstruction.formatSubset(new java.util.LinkedHashSet<String>(destinations));
    }

    private static String stateLabel(Nfa nfa, String state) {
        return (state.equals(nfa.start) ? "→ " : "") +
            (nfa.accept.contains(state) ? "* " : "") + state;
    }

    private static String stateLabel(DfaState state, String subset) {
        return (state.start ? "→ " : "") + (state.accept ? "* " : "") + subset;
    }

    private static DefaultTableModel readOnly(Object[][] rows, Object[] columns) {
        return new DefaultTableModel(rows, columns) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }
}
