# CellFlow — Java 21 Spreadsheet

CellFlow is a Swing desktop spreadsheet application built on an object-oriented spreadsheet engine in **Java 21** and **Maven** with **JUnit 5**, designed with high cohesion, low coupling, polymorphism, and clear separation between domain logic, formula parsing, dependency tracking, persistence, and user interfaces.

---

**Try one change.** Load [the sample spreadsheet](examples/sample.s2v), then set `C2` to `10`. `A1` recalculates from `3` to `11`, and `C3` from `7` to `15`. [See the walkthrough](DEMO.md#demo-2-automatic-dependency-propagation--recalculation).

## Desktop Quickstart

**Requirements:** JDK 21 and Maven. Open a terminal in the repository root (the folder containing `pom.xml`), then run:

```bash
mvn clean package
java -cp target/classes com.spreadsheet.ui.swing.SwingApplication
```

These commands build and launch CellFlow's desktop interface. The packaged JAR instead starts the console application.

### Try Magic: live dependency propagation

Start with a fresh sheet or save your current work first: **Try Magic** replaces the sheet with a built-in example.

1. Click **Try Magic** in the desktop app.
2. Change `B2` from `18` to `24` and confirm the edit.
3. Observe the expected recalculation:

| Cell | Formula | Before | After |
|---|---|---:|---:|
| E2 | `=SUMA(B2:D2)` | 60 | 66 |
| F2 | `=PROMEDIO(B2:D2)` | 20 | 22 |
| F6 | `=SUMA(E2:E4)` | 204 | 210 |

The dependency chain `B2 → E2 → F6` illustrates how the Observer pattern propagates a single edit through multiple formulas. These expected values follow from the [built-in demo source](src/main/java/com/spreadsheet/ui/swing/SwingSpreadsheetFrame.java); the interactive GUI was not rerun for this walkthrough.

## Project Structure

```text
CellFlow/
├── pom.xml
├── README.md
├── DEMO.md
├── examples/
│   └── sample.s2v
├── docs/
│   └── uml/
│       ├── 01-core-domain-model.puml
│       ├── 02-formula-parser-ast.puml
│       ├── 03-observer-dependencies.puml
│       ├── 04-functions-and-ranges.puml
│       └── 05-storage-and-ui.puml
└── src/
    ├── main/java/com/spreadsheet/
    │   ├── exception/
    │   │   ├── CircularDependencyException.java
    │   │   ├── EvaluationException.java
    │   │   ├── FormulaSyntaxException.java
    │   │   ├── InvalidCoordinateException.java
    │   │   ├── InvalidNumericValueException.java
    │   │   ├── SpreadsheetException.java
    │   │   └── StorageException.java
    │   ├── model/
    │   │   ├── Cell.java
    │   │   ├── CellCoordinate.java
    │   │   ├── CellRange.java
    │   │   ├── Content.java
    │   │   ├── ContentFactory.java
    │   │   ├── FormulaContent.java
    │   │   ├── NumberFormatter.java
    │   │   ├── NumericContent.java
    │   │   ├── Spreadsheet.java
    │   │   └── TextContent.java
    │   ├── formula/
    │   │   ├── EvaluationContext.java
    │   │   ├── ExpressionTreeBuilder.java
    │   │   ├── FormulaParser.java
    │   │   ├── FormulaTokenizer.java
    │   │   ├── RpnToken.java
    │   │   ├── ShuntingYardConverter.java
    │   │   ├── Token.java
    │   │   ├── TokenType.java
    │   │   ├── ast/
    │   │   │   ├── BinaryOperator.java
    │   │   │   ├── BinaryOperatorNode.java
    │   │   │   ├── CellReferenceNode.java
    │   │   │   ├── ExpressionNode.java
    │   │   │   ├── FunctionNode.java
    │   │   │   ├── NumberNode.java
    │   │   │   ├── RangeNode.java
    │   │   │   └── UnaryMinusNode.java
    │   │   └── function/
    │   │       ├── AverageFunction.java
    │   │       ├── FunctionOperation.java
    │   │       ├── FunctionRegistry.java
    │   │       ├── MaxFunction.java
    │   │       ├── MinFunction.java
    │   │       └── SumFunction.java
    │   ├── dependency/
    │   │   ├── CellObserver.java
    │   │   ├── CellSubject.java
    │   │   ├── DependencyGraphAnalyzer.java
    │   │   └── InvalidationCollector.java
    │   ├── storage/
    │   │   ├── S2VSpreadsheetStorage.java
    │   │   └── SpreadsheetStorage.java
    │   └── ui/
    │       ├── console/
    │       │   ├── ConsoleApplication.java
    │       │   ├── ConsoleUI.java
    │       │   └── SpreadsheetTableFormatter.java
    │       └── swing/
    │           ├── SpreadsheetTableModel.java
    │           ├── SwingApplication.java
    │           └── SwingSpreadsheetFrame.java
    └── test/java/com/spreadsheet/
        ├── model/
        │   ├── CellCoordinateTest.java
        │   ├── ContentTest.java
        │   ├── DependencyAndCachingTest.java
        │   ├── FormulaEvaluationTest.java
        │   └── FunctionsAndRangesTest.java
        ├── storage/
        │   └── S2VStorageTest.java
        └── ui/
            ├── console/ConsoleUITest.java
            └── swing/SpreadsheetTableModelTest.java
```

---

## Build, Run, and Test Instructions

### Compile and Package

If `java` and `mvn` are on your `PATH`:

```bash
mvn clean package
```

On Windows with Microsoft JDK 21 and IntelliJ's bundled Maven (used during verification in this environment):

```powershell
$env:JAVA_HOME = "C:\Program Files\Microsoft\jdk-21.0.13.103-hotspot"
& "C:\Program Files\JetBrains\IntelliJ IDEA 2026.3\plugins\maven-plugin\lib\maven3\bin\mvn.cmd" clean package
```

### Run Tests

```bash
mvn test
```

(Or `mvn -o test` once dependencies are cached.)

### Run the Console Application

```bash
java -jar target/spreadsheet-app-1.0.0.jar
```

### Run the Optional Swing GUI

```bash
java -cp target/classes com.spreadsheet.ui.swing.SwingApplication
```

---

## Class Responsibilities

### `com.spreadsheet.model`
- **`Spreadsheet`**: Aggregate root storing `Map<CellCoordinate, Cell>`, implementing `EvaluationContext`, validating edits against circular dependencies, propagating invalidation, and recalculating affected cells in topological order.
- **`Cell`**: Holds a `CellCoordinate` and a polymorphic `Content` instance; implements `CellSubject` to manage subscribed `CellObserver`s.
- **`CellCoordinate`**: Immutable 1-based coordinate supporting arbitrary alphabetic columns (`A`..`Z`, `AA`, `AB`, ...) and rows starting at `1`.
- **`CellRange`**: Immutable normalized rectangular range (`start`..`end`) expanding to constituent `CellCoordinate`s.
- **`Content`**: Polymorphic interface defining raw content, evaluated numeric value, display value, dependencies, and lifecycle hooks (`attach`, `detach`, `invalidate`, `evaluate`).
- **`TextContent`**: Handles string content (`""` evaluates numerically to `0.0`, numeric text parses to `double`, non-numeric text raises `InvalidNumericValueException`).
- **`NumericContent`**: Stores finite numeric constants and formats them cleanly (`4.0` displays as `"4"`).
- **`FormulaContent`**: Wraps a parsed `ExpressionNode` tree, caches the evaluated result (`cacheValid`), implements `CellObserver` to subscribe/unsubscribe dynamically to referenced cells, and propagates invalidations.
- **`ContentFactory`**: Translates raw input strings into `TextContent`, `NumericContent`, or `FormulaContent`.
- **`NumberFormatter`**: Strict finite number parser and formatter (rejects `NaN`, `Infinity`, and Java type suffixes like `10d`).

### `com.spreadsheet.formula` & `ast` & `function`
- **`FormulaParser`**: Facade running the four-stage formula pipeline: tokenize -> Shunting Yard -> RPN -> expression tree.
- **`FormulaTokenizer`**: Lexical analyzer distinguishing binary minus from unary minus, validating token transitions, and producing `Token`s (`NUMBER`, `CELL_REF`, `RANGE`, `FUNCTION`, `BINARY_OP`, `UNARY_MINUS`, parentheses, `;`).
- **`ShuntingYardConverter`**: Converts infix tokens to `RpnToken`s with operator precedence, associativity, parentheses, and variable-arity function argument counting.
- **`RpnToken`**: Represents an RPN item together with argument count for functions.
- **`ExpressionTreeBuilder`**: Reconstructs a recursive `ExpressionNode` tree from RPN and looks up functions in `FunctionRegistry`.
- **`EvaluationContext`**: Interface separating expression evaluation from `Spreadsheet` internals.
- **`ExpressionNode`** & subclasses (`NumberNode`, `CellReferenceNode`, `RangeNode`, `UnaryMinusNode`, `BinaryOperatorNode`, `FunctionNode`): Recursive AST evaluation and dependency extraction; `RangeNode` expands via `evaluateAsArguments`.
- **`BinaryOperator`**: Enum defining `+`, `-`, `*`, `/`, precedence, and division-by-zero checks.
- **`FunctionOperation`** & **`FunctionRegistry`**: `Map<String, FunctionOperation>` strategy registry supporting `SUMA`, `MIN`, `MAX`, and `PROMEDIO` (`SumFunction`, `MinFunction`, `MaxFunction`, `AverageFunction`).

### `com.spreadsheet.dependency`
- **`CellSubject` / `CellObserver`**: Observer pattern contracts decoupling `Cell` from `FormulaContent`.
- **`InvalidationCollector`**: Tracks unique affected cells during notification propagation (preventing redundant traversal in diamond dependency graphs).
- **`DependencyGraphAnalyzer`**: Performs pre-commit cycle detection (`validateNoCycles`), full-graph cycle verification (`validateAllAcyclic`), and topological sorting of affected cells (`topologicalSortAffected`).

### `com.spreadsheet.storage`
- **`SpreadsheetStorage`**: Persistence abstraction (`save`, `load`, `loadInto`).
- **`S2VSpreadsheetStorage`**: Reads/writes S2V files storing original cell contents, preserving empty cells, translating formula `;` <-> `,`, and validating/evaluating loaded spreadsheets atomically.

### `com.spreadsheet.ui.console` & `com.spreadsheet.ui.swing`
- **`ConsoleUI` / `ConsoleApplication` / `SpreadsheetTableFormatter`**: Menu-driven console interface with aligned table formatting, completely independent of Swing.
- **`SwingSpreadsheetFrame` / `SpreadsheetTableModel` / `SwingApplication`**: Optional Swing grid UI with formula bar, row/column headers, load/save dialogs, and error reporting using the same `Spreadsheet` and `SpreadsheetStorage`.

---

## Architectural Decisions

### Polymorphism Over `instanceof`
`Content` exposes uniform operations (`getRawContent`, `getNumericValue`, `getDisplayValue`, `attach`, `detach`, `invalidate`, `evaluate`, `getDependencies`) so `Cell` and `Spreadsheet` work polymorphically without `instanceof` chains across `TextContent`, `NumericContent`, and `FormulaContent`. Similarly, `ExpressionNode` provides `evaluateAsArguments` and `isScalar()` so `FunctionNode` handles scalar expressions and `RangeNode` arguments uniformly.

### Separation of Formula Evaluation, Reference Resolution, and Cycle Detection
- **`com.spreadsheet.formula`** knows nothing about `Spreadsheet`, `Cell`, `Observer`, or cycles; AST nodes only talk to `EvaluationContext`.
- **`com.spreadsheet.dependency`** operates purely on `CellCoordinate` and `DependencyLookup` abstractions.
- **`Spreadsheet`** coordinates these subsystems without mixing lexical parsing or graph algorithms into cell storage.

### Observer Pattern, Caching, and Two-Phase Recalculation
1. **Subscription**: When a `FormulaContent` is attached to its owning `Cell`, it subscribes to `spreadsheet.getOrCreateCell(dep)` for every referenced coordinate (including expanded `CellRange` coordinates). When a formula is edited or cleared, `detach()` unsubscribes it from all previous subjects.
2. **Invalidation Propagation (Phase 1)**: When a cell changes, `notifyObservers(collector)` invalidates dependent `FormulaContent` caches (`cacheValid = false`) and recursively notifies downstream observers. `InvalidationCollector` ensures each affected cell is visited once even in diamond graphs.
3. **Topological Recalculation (Phase 2)**: `DependencyGraphAnalyzer.topologicalSortAffected` orders only the invalidated cells so dependencies are evaluated before dependents. Unrelated cells remain cached (`cacheValid == true`) and are never recomputed.
4. **Atomic Cycle Rejection**: Before modifying any `Cell` or observer link, `validateNoCycles` searches for a path back to the edited coordinate. If a cycle exists, `CircularDependencyException` is thrown immediately and the prior spreadsheet state remains intact.

### Function Registry (`Map<String, FunctionOperation>`)
Functions are registered in `FunctionRegistry` using a `Map<String, FunctionOperation>` instead of a `switch`/`if-else` chain. Adding a new function only requires implementing `FunctionOperation` and calling `registry.register(...)`.

---

## UML Class Diagrams

PlantUML sources are provided in `docs/uml/`:
1. [01-core-domain-model.puml](docs/uml/01-core-domain-model.puml) — Core domain model
2. [02-formula-parser-ast.puml](docs/uml/02-formula-parser-ast.puml) — Formula parser and expression tree
3. [03-observer-dependencies.puml](docs/uml/03-observer-dependencies.puml) — Observer pattern and dependency management
4. [04-functions-and-ranges.puml](docs/uml/04-functions-and-ranges.puml) — Functions and ranges
5. [05-storage-and-ui.puml](docs/uml/05-storage-and-ui.puml) — File storage and user interface

---

## Requirement-by-Requirement Checklist

| Requirement | Status | Verification |
|---|---|---|
| Core data model (`Spreadsheet`, `Cell`, `CellCoordinate`, `Content`, `TextContent`, `NumericContent`, `FormulaContent`, `CellRange`) | Implemented & Tested | `CellCoordinateTest`, `ContentTest`, `FormulaEvaluationTest` |
| `Map<CellCoordinate, Cell>` storage & multi-letter columns (`A`..`Z`, `AA`, `AB`, ...) & rows >= 1 | Implemented & Tested | `CellCoordinateTest` |
| Original content vs evaluated value & numeric/text conversions | Implemented & Tested | `ContentTest`, `FormulaEvaluationTest` |
| Custom parser: Tokenizer, Shunting Yard, RPN, Expression Tree, recursive evaluation | Implemented & Tested | `FormulaEvaluationTest` |
| Arithmetic operators, precedence, parentheses, unary minus, cell references | Implemented & Tested | `FormulaEvaluationTest` |
| Separated expression evaluation, cell-reference resolution, and cycle detection | Implemented & Tested | `EvaluationContext`, `DependencyGraphAnalyzer` |
| Observer pattern (`CellSubject`, `CellObserver`), dynamic subscribe/unsubscribe, caching, topological selective recalculation | Implemented & Tested | `DependencyAndCachingTest` |
| Direct and indirect circular dependency rejection preserving previous valid state | Implemented & Tested | `DependencyAndCachingTest`, `S2VStorageTest` |
| Functions `SUMA`, `MIN`, `MAX`, `PROMEDIO` via `FunctionNode` & `Map<String, FunctionOperation>` | Implemented & Tested | `FunctionsAndRangesTest` |
| Ranges, nested functions, semicolon arguments, and complex formula | Implemented & Tested | `FunctionsAndRangesTest`, `S2VStorageTest` |
| S2V load/save preserving original contents & empty cells, `;` <-> `,` translation, load validation | Implemented & Tested | `S2VStorageTest` |
| Standalone Console UI (load, save, set/edit, original, evaluated, aligned table, exit) | Implemented & Verified | `ConsoleUITest` + CLI run with `sample.s2v` |
| Optional Java Swing GUI sharing core `Spreadsheet` and `SpreadsheetStorage` | Implemented & Partially Verified | `SpreadsheetTableModelTest` (adapter tested headlessly; interactive Swing window launch not tested in headless environment) |
| README, 5 PlantUML diagrams, DEMO.md | Implemented | `README.md`, `docs/uml/*.puml`, `DEMO.md` |

---

## Known Limitations

- **S2V text cells containing semicolons**: Because S2V uses `;` as the column delimiter without CSV-style quoting, plain text cells containing literal `;` characters would split across columns on reload.
- **Interactive Swing window**: `SpreadsheetTableModel` is verified by unit tests, and the Swing classes compile cleanly under Java 21, while live interactive mouse/keyboard rendering of `SwingSpreadsheetFrame` was not visually exercised in this headless CLI session.
- **Formula decimal separator**: Numeric literals and numeric text use `.` as the decimal separator (consistent with converting `,` <-> `;` for function argument lists in S2V).
