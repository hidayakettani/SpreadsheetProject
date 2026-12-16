# Step-by-Step Feature Demonstration (`DEMO.md`)

This guide walks through every required feature of the Java 21 Spreadsheet Application using the Console UI, `examples/sample.s2v`, and the optional Swing GUI.

---

## Prerequisites

Build the project first:

```powershell
$env:JAVA_HOME = "C:\Program Files\Microsoft\jdk-21.0.13.103-hotspot"
& "C:\Program Files\JetBrains\IntelliJ IDEA 2026.3\plugins\maven-plugin\lib\maven3\bin\mvn.cmd" clean package
```

Launch the Console UI:

```powershell
& "C:\Program Files\Microsoft\jdk-21.0.13.103-hotspot\bin\java.exe" -jar target\spreadsheet-app-1.0.0.jar
```

---

## Demo 1: Loading an S2V File & Inspecting Original vs Evaluated Content

`examples/sample.s2v` contains:

```text
=C1+C2;4;1
;;2
;TOTAL;=A1+B1
```

In the Console UI:
1. Choose `1` (Load spreadsheet) and enter `examples/sample.s2v`.
2. Choose `6` (Display spreadsheet table):

```text
+----+--------+--------+--------+--------+--------+
|    |   A    |   B    |   C    |   D    |   E    |
+----+--------+--------+--------+--------+--------+
|  1 | 3      | 4      | 1      |        |        |
|  2 |        |        | 2      |        |        |
|  3 |        | TOTAL  | 7      |        |        |
|  4 |        |        |        |        |        |
|  5 |        |        |        |        |        |
+----+--------+--------+--------+--------+--------+
```

3. Choose `4` (Get original cell content) -> `A1`:
   - Output: `A1 original content: =C1+C2`
4. Choose `5` (Get evaluated cell value) -> `A1`:
   - Output: `A1 evaluated value: 3 [numeric: 3.0]`
5. Choose `5` (Get evaluated cell value) -> `B3`:
   - Output: `B3 evaluated value: TOTAL [text]`
6. Choose `5` (Get evaluated cell value) -> `A2` (empty cell):
   - Output: `A2 evaluated value: (empty) [numeric: 0]`

---

## Demo 2: Automatic Dependency Propagation & Recalculation

With `examples/sample.s2v` loaded (`A1 = =C1+C2`, `C3 = =A1+B1`):
1. Choose `3` (Set or edit cell content) -> `C2` -> `10`.
2. Choose `6` (Display spreadsheet table):
   - `C2` is now `10`.
   - `A1` automatically recalculates from `3` to `11`.
   - `C3` automatically recalculates from `7` to `15`.
   - Unrelated cells (`B1`, `C1`, `B3`) remain untouched.

---

## Demo 3: Circular Dependency Detection & State Preservation

Continuing from Demo 2 (`A1 = =C1+C2`, `C3 = =A1+B1`):
1. Choose `3` -> `C1` -> `=A1+1`:
   - Output: `Error: Circular dependency detected: C1 -> A1 -> C1`
2. Choose `3` -> `C1` -> `=C3+1`:
   - Output: `Error: Circular dependency detected: C1 -> C3 -> A1 -> C1`
3. Choose `5` -> `C1`:
   - Output: `C1 evaluated value: 1 [numeric: 1.0]` (previous valid state preserved).

---

## Demo 4: Arithmetic Precedence, Unary Minus, and Multi-Letter Coordinates

1. Choose `3` -> `AA1` -> `=12*4+5` -> evaluates to `53`.
2. Choose `3` -> `AB1` -> `=12*(4+5)` -> evaluates to `108`.
3. Choose `3` -> `AC1` -> `=-AA1+3*-2` -> evaluates to `-59`.
4. Choose `3` -> `AD1` -> `=-(2+3)` -> evaluates to `-5`.
5. Choose `6` (Display spreadsheet table):
   - Table automatically expands columns from `A` through `AD` with aligned labels.

---

## Demo 5: Functions, Ranges, Nested Functions, and the Complex Formula

Start a fresh console session (`7` Exit, then relaunch):
1. Populate test cells with option `3`:
   - `A1 = 2`, `C1 = 5`
   - `A2 = 1`, `B2 = 2`, `A3 = 3`, `B3 = 4`, `A4 = 5`, `B4 = 6`, `A5 = 7`, `B5 = 8`
   - `B6 = 2`, `B7 = 4`, `B8 = 6`, `C6 = 4`, `C7 = 4`, `C8 = 4`, `D6 = 8`, `D7 = 2`, `D8 = 2`
2. Enter individual function examples:
   - `F1 = =SUMA(1;2;3)` -> `6`
   - `F2 = =MAX(A1;C1;100)` -> `100`
   - `F3 = =MIN(A2:B5)` -> `1`
   - `F4 = =SUMA(A2:B3;PROMEDIO(C6:C8);27)` -> `(1+2+3+4) + 4 + 27 = 41`
3. Enter the required complex nested formula in `E1`:
   - `E1 = =1+A1*((SUMA(A2:B5;PROMEDIO(B6:D8);C1;27)/4)+(D6-D8))`
   - Calculation: `SUMA(A2:B5)=36`, `PROMEDIO(B6:D8)=4`, `C1=5`, `27` -> `72 / 4 = 18`; `D6 - D8 = 6`; `1 + 2 * (18 + 6) = 49`.
   - Output: `Cell E1 updated. Evaluated value: 49`.

---

## Demo 6: Saving to S2V (Formula Separator Translation)

Continuing from Demo 5:
1. Choose `2` (Save spreadsheet) -> `target/demo-out.s2v`.
2. Inspect `target/demo-out.s2v`:
   - Notice `E1` is saved as its original formula with commas inside functions:
     `=1+A1*((SUMA(A2:B5,PROMEDIO(B6:D8),C1,27)/4)+(D6-D8))`
   - Notice `F1` is saved as `=SUMA(1,2,3)`.
3. Reload `target/demo-out.s2v` with option `1`:
   - Choose `4` -> `E1`: `E1 original content: =1+A1*((SUMA(A2:B5;PROMEDIO(B6:D8);C1;27)/4)+(D6-D8))`
   - Choose `5` -> `E1`: `E1 evaluated value: 49 [numeric: 49.0]`

---

## Demo 7: Error Handling

1. Invalid formula syntax:
   - Enter `A1 = =1+` -> `Error: Formula cannot end with '+'`
   - Enter `A1 = =SUMA()` -> `Error: Unexpected ')' after '(' at position 5`
   - Enter `A1 = =FOO(1)` -> `Error: Unknown function: 'FOO'`
2. Non-numeric text used in arithmetic:
   - Set `A1 = HELLO`, `B1 = =A1+1` -> `B1` displays `#ERROR` in the table without crashing, and option `5` on `B1` displays: `B1 evaluation error: Cannot convert non-numeric text 'HELLO' to a number`.
3. Division by zero:
   - Set `C1 = =10/0` -> `C1` displays `#ERROR` in the table, and option `5` reports: `C1 evaluation error: Division by zero`.

---

## Demo 8: Optional Swing Graphical Interface

Launch the Swing GUI using the exact same core model and S2V storage service:

```powershell
& "C:\Program Files\Microsoft\jdk-21.0.13.103-hotspot\bin\java.exe" -cp target\classes com.spreadsheet.ui.swing.SwingApplication
```

In the Swing window:
- Click **Load S2V** and select `examples/sample.s2v`.
- Select any cell to view its original formula or text in the top formula bar while seeing the evaluated value in the grid.
- Edit a cell either by double-clicking in the grid or using the formula bar and pressing **Enter** / **Apply**.
- Try entering a cyclic formula like `=A1+1` in `A1` to see the error dialog and verify the previous valid cell state is preserved.
