import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class AutomatonGraph {
    static final class GraphNode {
        final String id;
        final String label;
        final boolean start;
        final boolean accept;

        GraphNode(String id, String label, boolean start, boolean accept) {
            this.id = id;
            this.label = label;
            this.start = start;
            this.accept = accept;
        }
    }

    static final class GraphEdge {
        final String from;
        final String to;
        final String symbol;

        GraphEdge(String from, String to, String symbol) {
            this.from = from;
            this.to = to;
            this.symbol = symbol;
        }
    }

    static final class GraphModel {
        final List<GraphNode> nodes;
        final List<GraphEdge> edges;

        GraphModel(List<GraphNode> nodes, List<GraphEdge> edges) {
            this.nodes = nodes;
            this.edges = edges;
        }
    }

    static GraphModel forNfa(Nfa nfa) {
        Map<String, List<Transition>> incoming = new LinkedHashMap<String, List<Transition>>();
        Map<String, List<Transition>> outgoing = new LinkedHashMap<String, List<Transition>>();
        for (String state : nfa.states) {
            incoming.put(state, new ArrayList<Transition>());
            outgoing.put(state, new ArrayList<Transition>());
        }
        for (Transition edge : nfa.transitions) {
            incoming.get(edge.to).add(edge);
            outgoing.get(edge.from).add(edge);
        }
        Set<String> hidden = new HashSet<String>();
        for (String source : nfa.states) {
            if (compressible(nfa, source, incoming, outgoing)) {
                continue;
            }
            for (Transition first : outgoing.get(source)) {
                String current = first.to;
                Set<String> seen = new HashSet<String>();
                while (compressible(nfa, current, incoming, outgoing) && seen.add(current)) {
                    hidden.add(current);
                    current = outgoing.get(current).get(0).to;
                }
            }
        }
        List<String> visible = new ArrayList<String>();
        for (String state : nfa.states) {
            if (!hidden.contains(state)) {
                visible.add(state);
            }
        }
        Map<String, String> displayedId = new HashMap<String, String>();
        for (int i = 0; i < visible.size(); i++) {
            displayedId.put(visible.get(i), hidden.isEmpty() ? visible.get(i) : String.valueOf(i + 1));
        }
        List<GraphNode> nodes = new ArrayList<GraphNode>();
        for (String state : visible) {
            nodes.add(new GraphNode(displayedId.get(state), displayedId.get(state),
            state.equals(nfa.start), nfa.accept.contains(state)));
        }
        List<GraphEdge> edges = new ArrayList<GraphEdge>();
        for (String source : visible) {
            for (Transition first : outgoing.get(source)) {
                String current = first.to;
                StringBuilder label = new StringBuilder(first.symbol);
                Set<String> seen = new HashSet<String>();
                while (compressible(nfa, current, incoming, outgoing) && seen.add(current)) {
                    Transition next = outgoing.get(current).get(0);
                    label.append(next.symbol);
                    current = next.to;
                }
                edges.add(new GraphEdge(displayedId.get(source), displayedId.get(current), label.toString()));
            }
        }
        return new GraphModel(nodes, edges);
    }

    private static boolean compressible(Nfa nfa, String state,
    Map<String, List<Transition>> incoming,
    Map<String, List<Transition>> outgoing) {
        if (state.equals(nfa.start) || nfa.accept.contains(state) ||
        incoming.get(state).size() != 1 || outgoing.get(state).size() != 1) {
            return false;
        }
        return !incoming.get(state).get(0).symbol.equals(AutomataConstants.EPSILON) &&
        !outgoing.get(state).get(0).symbol.equals(AutomataConstants.EPSILON);
    }

    static GraphModel forDfa(Nfa nfa, Dfa dfa) {
        List<DfaState> visible = new ArrayList<DfaState>();
        for (DfaState state : dfa.states) {
            if (!state.subset.isEmpty()) {
                visible.add(state);
            }
        }
        Map<String, String> ids = new HashMap<String, String>();
        List<GraphNode> nodes = new ArrayList<GraphNode>();
        for (int i = 0; i < visible.size(); i++) {
            DfaState state = visible.get(i);
            String id = String.valueOf(i + 1);
            ids.put(state.id, id);
            nodes.add(new GraphNode(id, SubsetConstruction.formatSubset(state.subset), state.start, state.accept));
        }
        List<GraphEdge> edges = new ArrayList<GraphEdge>();
        for (Transition transition : dfa.transitions) {
            if (ids.containsKey(transition.from) && ids.containsKey(transition.to)) {
                edges.add(new GraphEdge(ids.get(transition.from), ids.get(transition.to), transition.symbol));
            }
        }
        return new GraphModel(nodes, edges);
    }

}
