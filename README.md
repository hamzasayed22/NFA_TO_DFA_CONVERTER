# NFA to DFA Converter (Java)

Standalone desktop converter written in Java with Swing and the standard JDK only. It has no third-party dependencies or framework.

The app converts regular expressions to ε-free NFAs, performs subset construction, displays the NFA and DFA diagrams and transition tables, tests input strings, and loads manually defined NFAs (including ε-moves).

Regular expressions support union (`|`), one-or-more (`+`), Kleene star (`*`), implicit concatenation, parentheses, `ε`, and `∅`. Use a backslash to escape an operator when it is a literal. Regex-generated NFAs merge equivalent states and discard unreachable/non-accepting paths where possible.

In the string tester, enter `ε` by itself to test the empty string. Epsilon represents no input; it is not consumed as an alphabet symbol.

## Run on Windows

Install a JDK (Java 8 or newer), then from the project root run:

```powershell
New-Item -ItemType Directory -Force out | Out-Null
$sourceFiles = Get-ChildItem src -Filter *.java | ForEach-Object { $_.FullName }
javac -d out $sourceFiles
java -cp out NfaDfaConverter
```

## Test

```powershell
$sourceFiles = Get-ChildItem src -Filter *.java | ForEach-Object { $_.FullName }
javac -d out $sourceFiles
java -cp out NfaDfaConverterTest
```

## Code layout

```text
src\
  NfaDfaConverter.java       application entry point
  ConverterFrame.java        Swing window and user interactions
  GraphPanel.java            Swing automaton renderer
  AutomatonGraph.java        graph data and display transformations
  AutomatonTables.java       NFA and DFA transition table models
  RegexToNfaConverter.java   regex parser and ε-free NFA construction
  NfaParser.java             manual NFA text parser
  NfaSimplifier.java         unreachable-state removal and state merging
  SubsetConstruction.java    ε-closure, NFA-to-DFA conversion, simulation
  Nfa.java, Dfa.java, ...    automaton model classes
  NfaDfaConverterTest.java   dependency-free tests
```

## Manual NFA format

Choose **Load manual NFA** and enter `start:`, `accept:` (or `final:`), and transition lines. Use `e` or `ε` for epsilon:

```text
start: q0
final: q2
q0 a q0,q1
q1 b q2
q2 e q0
```

