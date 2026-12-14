import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

final class NfaSimplifier {
    static Nfa simplify(Nfa nfa) {
        Map<String, List<Transition>> outgoing = new LinkedHashMap<String, List<Transition>>();
        Map<String, List<String>> incoming = new LinkedHashMap<String, List<String>>();
        for (String state : nfa.states) {
            outgoing.put(state, new ArrayList<Transition>());
            incoming.put(state, new ArrayList<String>());
        }
        for (Transition transition : nfa.transitions) {
            outgoing.get(transition.from).add(transition);
            incoming.get(transition.to).add(transition.from);
        }
        Set<String> reachable = new LinkedHashSet<String>();
        ArrayDeque<String> work = new ArrayDeque<String>();
        reachable.add(nfa.start);
        work.add(nfa.start);
        while (!work.isEmpty()) {
            String state = work.removeFirst();
            for (Transition transition : outgoing.get(state)) {
                if (reachable.add(transition.to)) {
                    work.addLast(transition.to);
                }
            }
        }
        Set<String> productive = new LinkedHashSet<String>(nfa.accept);
        work.addAll(nfa.accept);
        while (!work.isEmpty()) {
            String state = work.removeFirst();
            for (String previous : incoming.get(state)) {
                if (productive.add(previous)) {
                    work.addLast(previous);
                }
            }
        }
        List<String> kept = new ArrayList<String>();
        for (String state : nfa.states) {
            if (reachable.contains(state) && productive.contains(state)) {
                kept.add(state);
            }
        }
        if (!kept.contains(nfa.start)) {
            kept.add(0, nfa.start);
        }
        Set<String> keptSet = new HashSet<String>(kept);
        Map<String, Integer> classes = new HashMap<String, Integer>();
        for (String state : kept) {
            classes.put(state, nfa.accept.contains(state) ? 1 : 0);
        }
        while (true) {
            Map<String, Integer> signatureIds = new LinkedHashMap<String, Integer>();
            Map<String, Integer> refined = new HashMap<String, Integer>();
            for (String state : kept) {
                StringBuilder signature = new StringBuilder();
                signature.append(classes.get(state)).append('|');
                for (String symbol : nfa.alphabet) {
                    Set<Integer> targets = new TreeSet<Integer>();
                    for (Transition edge : outgoing.get(state)) {
                        if (edge.symbol.equals(symbol) && keptSet.contains(edge.to)) {
                            targets.add(classes.get(edge.to));
                        }
                    }
                    signature.append(symbol).append(':').append(targets).append(';');
                }
                String key = signature.toString();
                if (!signatureIds.containsKey(key)) {
                    signatureIds.put(key, signatureIds.size());
                }
                refined.put(state, signatureIds.get(key));
            }
            boolean unchanged = true;
            for (String state : kept) {
                if (!refined.get(state).equals(classes.get(state))) {
                    unchanged = false;
                    break;
                }
            }
            classes = refined;
            if (unchanged) {
                break;
            }
        }
        LinkedHashMap<Integer, String> representatives = new LinkedHashMap<Integer, String>();
        for (String state : kept) {
            if (!representatives.containsKey(classes.get(state))) {
                representatives.put(classes.get(state), state);
            }
        }
        Map<String, String> stateMap = new HashMap<String, String>();
        List<String> states = new ArrayList<String>();
        int nextId = 1;
        for (Map.Entry<Integer, String> entry : representatives.entrySet()) {
            String id = String.valueOf(nextId++);
            states.add(id);
            for (String state : kept) {
                if (classes.get(state).equals(entry.getKey())) {
                    stateMap.put(state, id);
                }
            }
        }
        List<Transition> transitions = new ArrayList<Transition>();
        for (Transition edge : nfa.transitions) {
            if (!keptSet.contains(edge.from) || !keptSet.contains(edge.to)) {
                continue;
            }
            addTransition(transitions, stateMap.get(edge.from), edge.symbol, stateMap.get(edge.to));
        }
        Set<String> accepting = new LinkedHashSet<String>();
        for (String state : nfa.accept) {
            if (stateMap.containsKey(state)) {
                accepting.add(stateMap.get(state));
            }
        }
        return new Nfa(states, stateMap.get(nfa.start), accepting, transitions, nfa.alphabet);
    }

    private static void addTransition(List<Transition> transitions, String from, String symbol, String to) {
        for (Transition transition : transitions) {
            if (transition.from.equals(from) && transition.symbol.equals(symbol) && transition.to.equals(to)) return;
        }
        transitions.add(new Transition(from, symbol, to));
    }

}
