import java.util.Arrays;
import java.util.Collections;
import java.util.Set;
import javax.swing.table.TableModel;

public final class NfaDfaConverterTest {
    private NfaDfaConverterTest() {
    }

    public static void main(String[] args) {
        testStar();
        testPlus();
        testUnion();
        testZeroOrMoreInsideConcatenation();
        testNullableConcatenation();
        testCompactHandwrittenPattern();
        testEscapedOperator();
        testEmptyAndEpsilon();
        testEpsilonAsTestInput();
        testManualEpsilonNfa();
        testTableLayouts();
        System.out.println("All Java converter tests passed.");
    }

    private static void testStar() {
        Nfa nfa = RegexToNfaConverter.convert("a*");
        check(nfa.states.size() == 1, "a* should use one NFA state");
        check(nfa.accept.contains(nfa.start), "a* should accept empty input");
        check(nfa.transitions.size() == 1 &&
        nfa.transitions.get(0).from.equals(nfa.transitions.get(0).to),
        "a* should use one a-loop");
        check(accepts("a*", "") && accepts("a*", "aaaa") && !accepts("a*", "b"),
        "a* language");
    }

    private static void testPlus() {
        check(accepts("a+", "a") && accepts("a+", "aaaa") && !accepts("a+", ""),
        "a+ language");
    }

    private static void testUnion() {
        Nfa nfa = RegexToNfaConverter.convert("a | b");
        check(nfa.states.size() == 2, "a|b should merge equivalent accepting states");
        check(nfa.transitions.size() == 2, "a|b should have two symbol transitions");
        check(accepts("a | b", "a") && accepts("a | b", "b") &&
        !accepts("a | b", "") && !accepts("a | b", "ab"), "a|b language");
    }

    private static void testZeroOrMoreInsideConcatenation() {
        Nfa nfa = RegexToNfaConverter.convert("ab*c");
        check(nfa.states.size() == 3 && nfa.transitions.size() == 3,
        "ab*c should use three states and three transitions");
        check(nfa.transitions.stream().anyMatch(edge ->
        edge.from.equals(edge.to) && edge.symbol.equals("b")), "ab*c b-loop");
        check(nfa.transitions.stream().anyMatch(edge ->
        edge.symbol.equals("c") && !edge.from.equals(edge.to)), "ab*c direct c exit");
        check(accepts("ab*c", "ac") && accepts("ab*c", "abc") &&
        accepts("ab*c", "abbbc") && !accepts("ab*c", "ab") &&
        !accepts("ab*c", "c"), "ab*c language");
    }

    private static void testNullableConcatenation() {
        check(accepts("(ε|a)b", "b") && accepts("(ε|a)b", "ab") &&
        !accepts("(ε|a)b", "a"), "nullable concatenation");
    }

    private static void testCompactHandwrittenPattern() {
        String expression = "abc+ | ba*";
        Nfa nfa = RegexToNfaConverter.convert(expression);
        check(nfa.states.size() == 5 && nfa.transitions.size() == 6,
        "compact handwritten expression");
        check(accepts(expression, "abc") && accepts(expression, "abccc") &&
        accepts(expression, "b") && accepts(expression, "baaa") &&
        !accepts(expression, "ab") && !accepts(expression, "bb"),
        "compact handwritten expression language");
    }

    private static void testEscapedOperator() {
        check(accepts("\\+", "+") && !accepts("\\+", "a"), "escaped plus literal");
    }

    private static void testEmptyAndEpsilon() {
        check(accepts("ε", "") && !accepts("ε", "a"), "epsilon expression");
        check(!accepts("∅", "") && !accepts("∅", "a"), "empty-language expression");
    }

    private static void testEpsilonAsTestInput() {
        check(SubsetConstruction.normalizeInput("ε").isEmpty(),
            "epsilon input normalizes to the empty string");
        check(accepts("a*", "ε"), "epsilon input represents the empty string for a*");
        check(!accepts("a+", "ε"), "epsilon input remains empty for a+");
        check(!accepts("a*", "εa"), "epsilon marker is only valid by itself");
    }

    private static void testManualEpsilonNfa() {
        Nfa nfa = NfaParser.parse(
        "start: s\naccept: f\ns e p,q\np a p\np e f\nq b q\nq e f");
        Set<String> initial = SubsetConstruction.epsilonClosure(nfa,
        Collections.singleton("s"));
        check(initial.containsAll(Arrays.asList("s", "p", "q")),
        "manual epsilon closure");
        Dfa dfa = SubsetConstruction.convert(nfa);
        check(SubsetConstruction.accepts(dfa, "") &&
        SubsetConstruction.accepts(dfa, "aaa") &&
        SubsetConstruction.accepts(dfa, "bbb") &&
        !SubsetConstruction.accepts(dfa, "ab"), "manual epsilon NFA language");
    }

    private static void testTableLayouts() {
        Nfa nfa = RegexToNfaConverter.convert("abc+ | ba*");
        Dfa dfa = SubsetConstruction.convert(nfa);
        TableModel nfaTable = AutomatonTables.nfa(nfa);
        check(nfaTable.getColumnName(0).isEmpty(), "Table 1 state heading should be blank");
        check(nfaTable.getColumnCount() == nfa.alphabet.size() + 2 &&
        nfaTable.getColumnName(nfaTable.getColumnCount() - 1).equals("ε-closure"),
        "Table 1 should have symbol columns and keep epsilon closure without an epsilon column");
        check(nfaTable.getColumnName(1).equals("a") &&
        nfaTable.getColumnName(2).equals("b") &&
        nfaTable.getColumnName(3).equals("c"),
        "Table 1 should give each alphabet symbol its own column");
        check(nfaTable.getValueAt(0, 1).equals("{2}") &&
        nfaTable.getValueAt(0, 2).equals("{5}"),
        "Table 1 symbol columns should contain their NFA destinations");

        Nfa union = RegexToNfaConverter.convert("a | b");
        TableModel dfaTable = AutomatonTables.dfa(union, SubsetConstruction.convert(union));
        check(dfaTable.getColumnName(0).isEmpty(),
        "Table 2 subset heading should be blank");
        check(dfaTable.getColumnCount() == 3 &&
        dfaTable.getColumnName(1).equals("a") &&
        dfaTable.getColumnName(2).equals("b"),
        "Table 2 should omit a separate DFA state column");
        check(dfaTable.getValueAt(0, 0).toString().contains("{1}") &&
        dfaTable.getValueAt(0, 1).equals("{2}") &&
        dfaTable.getValueAt(0, 2).equals("{2}"),
        "Table 2 transitions should show destination NFA subsets");
    }

    private static boolean accepts(String expression, String word) {
        return SubsetConstruction.accepts(SubsetConstruction.convert(
        RegexToNfaConverter.convert(expression)), word);
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
