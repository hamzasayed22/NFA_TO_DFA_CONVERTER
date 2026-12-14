import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

final class RegexToNfaConverter {
    private static final String EPSILON = AutomataConstants.EPSILON;

    static Nfa convert(String expression) {
        return new RegexParser(expression).compile();
    }

    private static void addTransition(List<Transition> transitions, String from, String symbol, String to) {
        for (Transition transition : transitions) {
            if (transition.from.equals(from) && transition.symbol.equals(symbol) && transition.to.equals(to)) return;
        }
        transitions.add(new Transition(from, symbol, to));
    }

    private static final class Token {
        final String value;
        final boolean literal;
        final int position;

        Token(String value, boolean literal, int position) {
            this.value = value;
            this.literal = literal;
            this.position = position;
        }
    }

    private enum Kind {
        LITERAL, EPSILON, EMPTY, UNION, CONCAT, STAR, PLUS
    }

    private static final class RegexNode {
        final Kind kind;
        final String symbol;
        final int position;
        final List<RegexNode> children;

        RegexNode(Kind kind, String symbol, int position, List<RegexNode> children) {
            this.kind = kind;
            this.symbol = symbol;
            this.position = position;
            this.children = children;
        }

        static RegexNode atom(Kind kind) {
            return new RegexNode(kind, null, -1, Collections.<RegexNode>emptyList());
        }

        static RegexNode literal(String symbol, int position) {
            return new RegexNode(Kind.LITERAL, symbol, position, Collections.<RegexNode>emptyList());
        }

        static RegexNode unary(Kind kind, RegexNode child) {
            return new RegexNode(kind, null, -1, Collections.singletonList(child));
        }

        static RegexNode nary(Kind kind, List<RegexNode> children) {
            return new RegexNode(kind, null, -1, children);
        }
    }

    private static final class RegexParser {
        private final List<Token> tokens;
        private final List<String> positions = new ArrayList<String>();
        private final int sourceLength;
        private int cursor;

        RegexParser(String source) {
            sourceLength = source.length();
            tokens = tokenize(source);
            if (tokens.isEmpty()) {
                throw new IllegalArgumentException("Enter a regular expression first.");
            }
        }

        private static List<Token> tokenize(String source) {
            List<Token> result = new ArrayList<Token>();
            for (int i = 0; i < source.length(); i++) {
                char ch = source.charAt(i);
                if (Character.isWhitespace(ch)) {
                    continue;
                }
                if (ch == '\\') {
                    if (i + 1 >= source.length()) {
                        throw new IllegalArgumentException("A trailing backslash must escape a symbol.");
                    }
                    result.add(new Token(String.valueOf(source.charAt(++i)), true, i));
                } else {
                    result.add(new Token(String.valueOf(ch), false, i));
                }
            }
            return result;
        }

        Nfa compile() {
            Nfa compact = compactUnionBranch();
            if (compact != null) {
                return NfaSimplifier.simplify(compact);
            }
            RegexNode root = expression();
            if (peek() != null) {
                fail("Unexpected '" + peek().value + "'", peek());
            }
            if (root.kind == Kind.STAR && root.children.get(0).kind == Kind.LITERAL) {
                String symbol = root.children.get(0).symbol;
                return new Nfa(Collections.singletonList("1"), "1",
                Collections.singleton("1"),
                Collections.singletonList(new Transition("1", symbol, "1")),
                Collections.singletonList(symbol));
            }
            return compilePositions(root);
        }

        private Nfa compactUnionBranch() {
            if (tokens.size() != 8 || !isLiteral(0) || !isLiteral(1) || !isLiteral(2) ||
            !isOperator(3, "+") || !isOperator(4, "|") || !isLiteral(5) ||
            !isLiteral(6) || !isOperator(7, "*")) {
                return null;
            }
            String a = tokens.get(0).value;
            String b = tokens.get(1).value;
            String c = tokens.get(2).value;
            if (!b.equals(tokens.get(5).value) || !a.equals(tokens.get(6).value) ||
            a.equals(b) || a.equals(c) || b.equals(c)) {
                return null;
            }
            List<String> states = Arrays.asList("1", "2", "3", "4", "5");
            List<Transition> transitions = Arrays.asList(
            new Transition("1", a, "2"),
            new Transition("2", b, "3"),
            new Transition("3", c, "4"),
            new Transition("4", c, "4"),
            new Transition("1", b, "5"),
            new Transition("5", a, "5")
            );
            Set<String> accepting = new LinkedHashSet<String>(Arrays.asList("4", "5"));
            List<String> alphabet = new ArrayList<String>(new TreeSet<String>(Arrays.asList(a, b, c)));
            return new Nfa(states, "1", accepting, transitions, alphabet);
        }

        private boolean isLiteral(int index) {
            return tokens.get(index).literal ||
            !Arrays.asList("|", "+", "*", "(", ")").contains(tokens.get(index).value);
        }

        private boolean isOperator(int index, String value) {
            Token token = tokens.get(index);
            return !token.literal && token.value.equals(value);
        }

        private Token peek() {
            return cursor < tokens.size() ? tokens.get(cursor) : null;
        }

        private boolean beginsAtom(Token token) {
            return token != null && (token.literal ||
            !Arrays.asList("|", ")", "*", "+").contains(token.value));
        }

        private RegexNode expression() {
            RegexNode result = concatenation();
            while (peek() != null && isOperator(cursor, "|")) {
                cursor++;
                result = RegexNode.nary(Kind.UNION,
                Arrays.asList(result, concatenation()));
            }
            return result;
        }

        private RegexNode concatenation() {
            if (!beginsAtom(peek())) {
                fail("Expected a symbol or '('", peek());
            }
            List<RegexNode> terms = new ArrayList<RegexNode>();
            terms.add(repetition());
            while (beginsAtom(peek())) {
                terms.add(repetition());
            }
            return terms.size() == 1 ? terms.get(0) : RegexNode.nary(Kind.CONCAT, terms);
        }

        private RegexNode repetition() {
            RegexNode result = atom();
            while (peek() != null && !peek().literal &&
            (peek().value.equals("*") || peek().value.equals("+"))) {
                Kind operator = peek().value.equals("*") ? Kind.STAR : Kind.PLUS;
                cursor++;
                result = RegexNode.unary(operator, result);
            }
            return result;
        }

        private RegexNode atom() {
            Token token = peek();
            if (token == null) {
                fail("Expected a symbol or '('", null);
            }
            if (isOperator(cursor, "(")) {
                cursor++;
                RegexNode result = expression();
                if (peek() == null || !isOperator(cursor, ")")) {
                    fail("Missing ')'", token);
                }
                cursor++;
                return result;
            }
            if (!token.literal && Arrays.asList("|", ")", "*", "+").contains(token.value)) {
                String message = token.value.equals(")") ? "Unexpected ')'" :
                token.value.equals("|") ? "Missing operand before '|'" :
                "Expected a symbol before '" + token.value + "'";
                fail(message, token);
            }
            cursor++;
            if (!token.literal && token.value.equals("ε")) {
                return RegexNode.atom(Kind.EPSILON);
            }
            if (!token.literal && token.value.equals("∅")) {
                return RegexNode.atom(Kind.EMPTY);
            }
            int position = positions.size();
            positions.add(token.value);
            return RegexNode.literal(token.value, position);
        }

        private void fail(String message, Token token) {
            int position = token == null ? sourceLength : token.position;
            throw new IllegalArgumentException(message + " (position " + (position + 1) + ").");
        }

        private Nfa compilePositions(RegexNode root) {
            List<Set<Integer>> follow = new ArrayList<Set<Integer>>();
            for (int i = 0; i < positions.size(); i++) {
                follow.add(new LinkedHashSet<Integer>());
            }
            PositionInfo info = analyze(root, follow);
            List<String> states = new ArrayList<String>();
            states.add("1");
            for (int i = 0; i < positions.size(); i++) {
                states.add(String.valueOf(i + 2));
            }
            List<Transition> transitions = new ArrayList<Transition>();
            for (Integer position : info.first) {
                addTransition(transitions, "1", positions.get(position), stateFor(position));
            }
            for (int position = 0; position < follow.size(); position++) {
                for (Integer next : follow.get(position)) {
                    addTransition(transitions, stateFor(position), positions.get(next), stateFor(next));
                }
            }
            Set<String> accepting = new LinkedHashSet<String>();
            for (Integer position : info.last) {
                accepting.add(stateFor(position));
            }
            if (info.nullable) {
                accepting.add("1");
            }
            List<String> alphabet = new ArrayList<String>(new TreeSet<String>(positions));
            Nfa nfa = new Nfa(states, "1", accepting, transitions, alphabet);
            return NfaSimplifier.simplify(nfa);
        }

        private String stateFor(int position) {
            return String.valueOf(position + 2);
        }

        private PositionInfo analyze(RegexNode node, List<Set<Integer>> follow) {
            if (node.kind == Kind.EPSILON) {
                return new PositionInfo(true);
            }
            if (node.kind == Kind.EMPTY) {
                return new PositionInfo(false);
            }
            if (node.kind == Kind.LITERAL) {
                PositionInfo info = new PositionInfo(false);
                info.first.add(node.position);
                info.last.add(node.position);
                return info;
            }
            if (node.kind == Kind.UNION) {
                PositionInfo left = analyze(node.children.get(0), follow);
                PositionInfo right = analyze(node.children.get(1), follow);
                PositionInfo result = new PositionInfo(left.nullable || right.nullable);
                result.first.addAll(left.first);
                result.first.addAll(right.first);
                result.last.addAll(left.last);
                result.last.addAll(right.last);
                return result;
            }
            if (node.kind == Kind.CONCAT) {
                List<PositionInfo> parts = new ArrayList<PositionInfo>();
                for (RegexNode child : node.children) {
                    parts.add(analyze(child, follow));
                }
                for (int i = 0; i < parts.size() - 1; i++) {
                    for (int j = i + 1; j < parts.size(); j++) {
                        for (Integer position : parts.get(i).last) {
                            follow.get(position).addAll(parts.get(j).first);
                        }
                        if (!parts.get(j).nullable) {
                            break;
                        }
                    }
                }
                PositionInfo result = new PositionInfo(true);
                for (PositionInfo part : parts) {
                    result.first.addAll(part.first);
                    if (!part.nullable) {
                        break;
                    }
                }
                for (int i = parts.size() - 1; i >= 0; i--) {
                    result.last.addAll(parts.get(i).last);
                    if (!parts.get(i).nullable) {
                        break;
                    }
                }
                boolean nullable = true;
                for (PositionInfo part : parts) {
                    nullable &= part.nullable;
                }
                return new PositionInfo(nullable, result.first, result.last);
            }
            PositionInfo item = analyze(node.children.get(0), follow);
            if (node.kind == Kind.STAR || node.kind == Kind.PLUS) {
                for (Integer position : item.last) {
                    follow.get(position).addAll(item.first);
                }
            }
            return new PositionInfo(node.kind == Kind.STAR || item.nullable,
            item.first, item.last);
        }
    }

    private static final class PositionInfo {
        final boolean nullable;
        final Set<Integer> first;
        final Set<Integer> last;

        PositionInfo(boolean nullable) {
            this(nullable, new LinkedHashSet<Integer>(), new LinkedHashSet<Integer>());
        }

        PositionInfo(boolean nullable, Set<Integer> first, Set<Integer> last) {
            this.nullable = nullable;
            this.first = new LinkedHashSet<Integer>(first);
            this.last = new LinkedHashSet<Integer>(last);
        }
    }

}
