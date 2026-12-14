import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

final class NfaParser {
    static Nfa parse(String definition) {
        LinkedHashSet<String> states = new LinkedHashSet<String>();
        LinkedHashSet<String> accepting = new LinkedHashSet<String>();
        LinkedHashSet<String> alphabet = new LinkedHashSet<String>();
        List<Transition> transitions = new ArrayList<Transition>();
        String start = null;
        String[] lines = definition.split("\\R");
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].trim();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            String lower = line.toLowerCase();
            if (lower.startsWith("start:")) {
                String[] parts = line.substring(line.indexOf(':') + 1).trim().split("\\s+");
                if (parts.length == 0 || parts[0].isEmpty()) {
                    throw new IllegalArgumentException("Start state is missing on line " + (i + 1) + ".");
                }
                start = parts[0];
                states.add(start);
                continue;
            }
            if (lower.startsWith("states:")) {
                addStateList(states, line.substring(line.indexOf(':') + 1));
                continue;
            }
            if (lower.startsWith("accept:") || lower.startsWith("final:")) {
                addStateList(accepting, line.substring(line.indexOf(':') + 1));
                states.addAll(accepting);
                continue;
            }
            String[] parts = line.split("\\s+");
            if (parts.length < 3) {
                throw new IllegalArgumentException("Cannot read line " + (i + 1) + ": " + line);
            }
            String symbol = parts[1];
            if (symbol.equals("e") || symbol.equalsIgnoreCase("eps") || symbol.equals(AutomataConstants.EPSILON)) {
                symbol = AutomataConstants.EPSILON;
            }
            String from = parts[0];
            states.add(from);
            if (!symbol.equals(AutomataConstants.EPSILON)) {
                alphabet.add(symbol);
            }
            StringBuilder targets = new StringBuilder();
            for (int j = 2; j < parts.length; j++) {
                targets.append(parts[j]);
            }
            for (String target : targets.toString().split(",")) {
                if (target.isEmpty()) {
                    continue;
                }
                states.add(target);
                addTransition(transitions, from, symbol, target);
            }
        }
        if (start == null) {
            throw new IllegalArgumentException("Add a line like  start: q0");
        }
        if (!states.contains(start)) {
            throw new IllegalArgumentException("Start state " + start + " is not declared.");
        }
        for (String state : accepting) {
            if (!states.contains(state)) {
                throw new IllegalArgumentException("Accept/final state " + state + " is not declared.");
            }
        }
        List<String> sortedAlphabet = new ArrayList<String>(alphabet);
        Collections.sort(sortedAlphabet);
        return new Nfa(new ArrayList<String>(states), start, accepting, transitions, sortedAlphabet);
    }

    private static void addStateList(Set<String> states, String source) {
        for (String value : source.trim().split("[,\\s]+")) {
            if (!value.isEmpty()) {
                states.add(value);
            }
        }
    }

    private static void addTransition(List<Transition> transitions, String from, String symbol, String to) {
        for (Transition transition : transitions) {
            if (transition.from.equals(from) && transition.symbol.equals(symbol) && transition.to.equals(to)) {
                return;
            }
        }
        transitions.add(new Transition(from, symbol, to));
    }

}
