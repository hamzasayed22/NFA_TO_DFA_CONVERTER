import java.util.LinkedHashSet;
import java.util.Set;

final class DfaState {
    final String id;
    final Set<String> subset;
    final boolean start;
    final boolean accept;

    DfaState(String id, Set<String> subset, boolean start, boolean accept) {
        this.id = id;
        this.subset = new LinkedHashSet<String>(subset);
        this.start = start;
        this.accept = accept;
    }
}
