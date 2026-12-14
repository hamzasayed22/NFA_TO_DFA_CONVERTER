import java.util.List;

final class Dfa {
    final List<DfaState> states;
    final List<Transition> transitions;

    Dfa(List<DfaState> states, List<Transition> transitions) {
        this.states = states;
        this.transitions = transitions;
    }
}
