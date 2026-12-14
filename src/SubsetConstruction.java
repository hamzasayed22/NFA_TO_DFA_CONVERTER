import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class SubsetConstruction {
    static Dfa convert(Nfa nfa) {
        if (nfa == null || nfa.start == null) {
            throw new IllegalArgumentException("The NFA needs a start state.");
        }
        List<DfaState> states = new ArrayList<DfaState>();
        List<Transition> transitions = new ArrayList<Transition>();
        Map<String, Integer> index = new LinkedHashMap<String, Integer>();
        Set<String> initial = epsilonClosure(nfa, Collections.singleton(nfa.start));
        addDfaState(nfa, states, index, initial);
        for (int i = 0; i < states.size(); i++) {
            DfaState source = states.get(i);
            for (String symbol : nfa.alphabet) {
                Set<String> moved = move(nfa, source.subset, symbol);
                Set<String> targetSet = epsilonClosure(nfa, moved);
                int targetIndex = addDfaState(nfa, states, index, targetSet);
                transitions.add(new Transition(source.id, symbol, states.get(targetIndex).id));
            }
        }
        return new Dfa(states, transitions);
    }

    private static int addDfaState(Nfa nfa, List<DfaState> states, Map<String, Integer> index,
    Set<String> subset) {
        String key = subsetKey(subset);
        Integer existing = index.get(key);
        if (existing != null) {
            return existing;
        }
        boolean accepting = false;
        for (String state : subset) {
            if (nfa.accept.contains(state)) {
                accepting = true;
                break;
            }
        }
        int position = states.size();
        states.add(new DfaState("D" + (position + 1), subset, position == 0, accepting));
        index.put(key, position);
        return position;
    }

    private static String subsetKey(Set<String> subset) {
        List<String> sorted = new ArrayList<String>(subset);
        Collections.sort(sorted, STATE_ORDER);
        return String.join("\u0001", sorted);
    }

    private static final Comparator<String> STATE_ORDER = new Comparator<String>() {
        @Override
        public int compare(String a, String b) {
            try {
                return Integer.compare(Integer.parseInt(a), Integer.parseInt(b));
            } catch (NumberFormatException ignored) {
                return a.compareTo(b);
            }
        }
    };

    static Set<String> epsilonClosure(Nfa nfa, Set<String> source) {
        LinkedHashSet<String> result = new LinkedHashSet<String>(source);
        ArrayDeque<String> work = new ArrayDeque<String>(source);
        while (!work.isEmpty()) {
            String state = work.removeLast();
            for (Transition transition : nfa.transitions) {
                if (transition.from.equals(state) && transition.symbol.equals(AutomataConstants.EPSILON) &&
                result.add(transition.to)) {
                    work.addLast(transition.to);
                }
            }
        }
        return result;
    }

    static Set<String> move(Nfa nfa, Set<String> source, String symbol) {
        LinkedHashSet<String> result = new LinkedHashSet<String>();
        for (Transition transition : nfa.transitions) {
            if (source.contains(transition.from) && transition.symbol.equals(symbol)) {
                result.add(transition.to);
            }
        }
        return result;
    }

    static boolean accepts(Dfa dfa, String word) {
        word = normalizeInput(word);
        DfaState current = dfa.states.get(0);
        for (int offset = 0; offset < word.length();) {
            int codePoint = word.codePointAt(offset);
            String symbol = new String(Character.toChars(codePoint));
            offset += Character.charCount(codePoint);
            Transition found = null;
            for (Transition edge : dfa.transitions) {
                if (edge.from.equals(current.id) && edge.symbol.equals(symbol)) {
                    found = edge;
                    break;
                }
            }
            if (found == null) {
                return false;
            }
            current = stateById(dfa.states, found.to);
        }
        return current.accept;
    }

    static String normalizeInput(String word) {
        return word.equals(AutomataConstants.EPSILON) ? "" : word;
    }

    static DfaState stateById(List<DfaState> states, String id) {
        for (DfaState state : states) {
            if (state.id.equals(id)) {
                return state;
            }
        }
        throw new IllegalArgumentException("DFA transition points to unknown state " + id + ".");
    }

    static String formatSubset(Set<String> subset) {
        if (subset.isEmpty()) {
            return "∅";
        }
        List<String> sorted = new ArrayList<String>(subset);
        Collections.sort(sorted, STATE_ORDER);
        return "{" + String.join(", ", sorted) + "}";
    }

}
