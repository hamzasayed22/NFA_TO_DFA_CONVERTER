# Subset construction

Input: NFA N = (Q, Σ, δ, q0, F). Output: DFA D whose states are sets of NFA states.

- **ε-closure(S)**: S plus every state reachable from S using only ε-moves (depth-first search).
- **move(S, a)**: all states reachable from any state in S by one transition on symbol a.

Algorithm:
1. Start state of D = ε-closure({q0}).
2. For each unprocessed DFA state S and each symbol a in Σ: T = ε-closure(move(S, a)). If T is new, add it as a DFA state. Add the transition S --a--> T.
3. A DFA state is accepting if it contains any state of F.
4. The empty set ∅ becomes a dead (trap) state when it appears.

Worst case the DFA has 2^|Q| states (see the "third symbol from the end" example: 8 states from 4).

## Converting a regular expression to an ε-free NFA

The regex parser builds an expression tree and computes `nullable`, `first`, `last`, and `follow` position sets. The NFA start state transitions directly to each position in `first`; each position transitions to its `follow` positions using the destination symbol. Accepting positions come from `last`, and the start state is accepting when the expression is nullable. This construction creates no ε-transitions.

The compiler removes unreachable and non-accepting paths and merges states with the same acceptance and equivalent symbol-to-state-class transitions. A simple expression such as `a*` is represented by one accepting state with an `a` self-loop.

Manually entered NFAs may still contain ε-moves; the subset construction handles them using ε-closure. `accept:` and `final:` both mark accepting states.
