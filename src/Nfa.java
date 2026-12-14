import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

final class Nfa {
    final List<String> states;
    final String start;
    final Set<String> accept;
    final List<Transition> transitions;
    final List<String> alphabet;

    Nfa(List<String> states, String start, Set<String> accept,
    List<Transition> transitions, List<String> alphabet) {
        this.states = new ArrayList<String>(states);
        this.start = start;
        this.accept = new LinkedHashSet<String>(accept);
        this.transitions = new ArrayList<Transition>(transitions);
        this.alphabet = new ArrayList<String>(alphabet);
    }
}
