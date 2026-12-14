# NFA to DFA Converter

A desktop application developed in Java as part of a **Compiler Design** course project. The system demonstrates fundamental concepts of automata theory by converting regular expressions into ε-free NFAs, transforming NFAs into equivalent DFAs using subset construction, visualizing automata structures, and testing input strings against generated machines.

The project was implemented entirely using **Java Swing** and the **standard JDK**, with no third-party frameworks or external dependencies.

---

## Team Members

- Hamza Sayed
- Marwan Ahmed Maadawy
- Abdel Rahman Mohamed Abdel Kader

Computer Science Students at **Modern Academy**

Developed as part of the **Compiler Design** course.

---

## Project Overview

The application provides an interactive environment for studying and experimenting with finite automata concepts commonly covered in compiler construction and formal language theory.

Users can:

- Convert regular expressions into ε-free NFAs
- Convert NFAs into DFAs using subset construction
- Visualize automata as directed graphs
- View NFA and DFA transition tables
- Test strings against generated automata
- Create and load custom NFAs manually
- Explore state transitions and acceptance behavior interactively

---

## Features

### Regular Expression to NFA Conversion

Supports the following regular expression operators:

| Operator | Description |
|----------|-------------|
| `\|` | Union |
| `*` | Kleene Star (zero or more) |
| `+` | One or more |
| Concatenation | Implicit |
| `()` | Grouping |
| `ε` | Epsilon (empty string) |
| `∅` | Empty language |

To use an operator as a literal character, escape it using a backslash:

```text
a\|b
```

### NFA to DFA Conversion

The application performs:

- ε-closure computation
- Subset construction algorithm
- DFA state generation
- Transition-table generation
- State acceptance determination

### Automata Visualization

Displays:

- NFA graph diagrams
- DFA graph diagrams
- State labels
- Accepting states
- Transition connections

### String Testing

Users can test whether a string is accepted by the generated automaton.

To test the empty string, enter:

```text
ε
```

Epsilon represents no input symbols and is not consumed as part of the automaton alphabet.

### Manual NFA Creation

Users may define a custom NFA and load it into the application for visualization, simulation, and DFA conversion.

### NFA Optimization

The generated automata are simplified through:

- Removal of unreachable states
- Merging of equivalent states where possible
- Elimination of unnecessary paths

---

## Technologies Used

- Java
- Java Swing
- Java Collections Framework
- Object-Oriented Programming (OOP)
- Graph-Based Visualization
- Finite Automata Theory
- Compiler Design Concepts

---

## Running the Project

### Prerequisites

Make sure you have:

- Java JDK 8 or newer installed
- PowerShell (Windows)

Verify Java installation:

```powershell
java -version
javac -version
```

### Build and Run

Open PowerShell in the project root directory and execute:

```powershell
New-Item -ItemType Directory -Force out | Out-Null

$sourceFiles = Get-ChildItem src -Filter *.java | ForEach-Object { $_.FullNa*e }

javac -d out $sourceFiles

ja*a -cp out NfaDfaConverter
```

The*application will compile all Java *ource files into the `out` directo*y and launch the **NFA to DFA Conv*rter** desktop application.

---

*# Running Tests

```powershell
$so*rceFiles = Get-ChildItem src -Filt*r *.java | ForEach-Object { $_.Ful*Name }

javac -d out $sourceFiles
*java -cp out NfaDfaConverterTest
`*`

The test suite validates:

- Re*ular expression parsing
- NFA gene*ation
- DFA conversion
- State tra*sitions
- Acceptance testing

---
*## Project Structure

```text
src/*│
├── NfaDfaConverter.java
│   App*ication entry point
│
├── Converte*Frame.java
│   Swing user interfac* and interactions
│
├── GraphPanel*java
│   Graphical automaton rende*er
│
├── AutomatonGraph.java
│   G*aph model and display transformati*ns
│
├── AutomatonTables.java
│   *FA and DFA transition table models*│
├── RegexToNfaConverter.java
│  *Regex parsing and ε-free NFA gener*tion
│
├── NfaParser.java
│   Manu*l NFA input parser
│
├── NfaSimpli*ier.java
│   State simplification *nd optimization
│
├── SubsetConstr*ction.java
│   NFA-to-DFA conversi*n algorithms
│
├── Nfa.java
├── Df*.java
│   Automata model classes
│*└── NfaDfaConverterTest.java
    A*tomated tests
```

---

## Manual *FA Format

Choose **Load Manual NF*** and provide:

- Starting state *sing `start:`
- Accepting state(s) using `final:` or `accept:`
- Transition definitions

Example:

```text
start: q0
final: q2

q0 a q0,q1
q1 b q2
q2 e q0
```

Where:

- `e` or `ε` represents an epsilon transition
- Multiple destination states are separated by commas

---

## Learning Objectives

This project demonstrates practical applications of:

- Finite Automata
- Regular Languages
- Formal Language Theory
- Thompson-Style NFA Construction
- NFA Simplification
- Subset Construction Algorithm
- Lexical Analysis Foundations
- Compiler Design Principles
