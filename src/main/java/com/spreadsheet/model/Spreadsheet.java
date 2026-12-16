package com.spreadsheet.model;

import com.spreadsheet.dependency.DependencyGraphAnalyzer;
import com.spreadsheet.dependency.InvalidationCollector;
import com.spreadsheet.formula.EvaluationContext;
import com.spreadsheet.formula.FormulaParser;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Central spreadsheet aggregate managing cells, dependency propagation, cycle detection, and evaluation.
 */
public class Spreadsheet implements EvaluationContext {

    private final Map<CellCoordinate, Cell> cells = new HashMap<>();
    private final ContentFactory contentFactory;
    private final DependencyGraphAnalyzer dependencyAnalyzer;
    private final List<SpreadsheetChangeListener> changeListeners = new ArrayList<>();

    public Spreadsheet() {
        this(new FormulaParser(), new DependencyGraphAnalyzer());
    }

    public Spreadsheet(FormulaParser formulaParser, DependencyGraphAnalyzer dependencyAnalyzer) {
        this.contentFactory = new ContentFactory(Objects.requireNonNull(formulaParser));
        this.dependencyAnalyzer = Objects.requireNonNull(dependencyAnalyzer);
    }

    public void setCellContent(String coordinateReference, String rawInput) {
        setCellContent(CellCoordinate.parse(coordinateReference), rawInput);
    }

    public void setCellContent(CellCoordinate coordinate, String rawInput) {
        Objects.requireNonNull(coordinate, "Coordinate cannot be null");
        Content newContent = contentFactory.createFromInput(rawInput);
        setCellContent(coordinate, newContent);
    }

    /**
     * Updates a cell's content atomically with respect to circular dependencies.
     * If the new content introduces a cycle, the previous spreadsheet state is preserved unchanged.
     */
    public void setCellContent(CellCoordinate coordinate, Content newContent) {
        Objects.requireNonNull(coordinate, "Coordinate cannot be null");
        Objects.requireNonNull(newContent, "Content cannot be null");

        dependencyAnalyzer.validateNoCycles(
                coordinate,
                newContent.getDependencies(),
                this::dependenciesOf);

        Cell target = getOrCreateCell(coordinate);
        target.getContent().detach();
        target.setContent(newContent);
        newContent.attach(target, this);
        newContent.invalidate();

        InvalidationCollector collector = new InvalidationCollector();
        target.notifyObservers(collector);

        newContent.evaluate();
        List<Cell> recalculated = recalculateInOrder(collector.getAffectedCells());

        pruneIfUnused(target);

        List<CellCoordinate> invalidatedCoords = collector.getAffectedCells().stream()
                .map(Cell::getCoordinate)
                .toList();
        List<CellCoordinate> recalculatedCoords = new ArrayList<>();
        if (newContent.isFormula()) {
            recalculatedCoords.add(coordinate);
        }
        for (Cell cell : recalculated) {
            recalculatedCoords.add(cell.getCoordinate());
        }
        notifyChangeListeners(new RecalculationEvent(coordinate, invalidatedCoords, recalculatedCoords, false));
    }

    public void clearCell(CellCoordinate coordinate) {
        setCellContent(coordinate, TextContent.EMPTY);
    }

    /**
     * Atomically replaces all cells in this spreadsheet after validating formula dependencies are acyclic.
     */
    public void replaceAll(Map<CellCoordinate, String> rawInputs) {
        Objects.requireNonNull(rawInputs, "Input map cannot be null");
        Map<CellCoordinate, Content> parsedContents = new HashMap<>();
        for (Map.Entry<CellCoordinate, String> entry : rawInputs.entrySet()) {
            Content content = contentFactory.createFromInput(entry.getValue());
            if (!content.isEmpty()) {
                parsedContents.put(entry.getKey(), content);
            }
        }

        dependencyAnalyzer.validateAllAcyclic(
                parsedContents.keySet(),
                coord -> {
                    Content content = parsedContents.get(coord);
                    return content == null ? Collections.emptySet() : content.getDependencies();
                });

        for (Cell existing : cells.values()) {
            existing.getContent().detach();
        }
        cells.clear();

        Set<Cell> loadedCells = new LinkedHashSet<>();
        for (Map.Entry<CellCoordinate, Content> entry : parsedContents.entrySet()) {
            Cell cell = getOrCreateCell(entry.getKey());
            cell.setContent(entry.getValue());
            loadedCells.add(cell);
        }

        for (Cell cell : new ArrayList<>(cells.values())) {
            cell.getContent().attach(cell, this);
        }

        List<Cell> recalculated = recalculateInOrder(loadedCells);
        List<CellCoordinate> recalculatedCoords = recalculated.stream()
                .filter(c -> c.getContent().isFormula())
                .map(Cell::getCoordinate)
                .toList();
        notifyChangeListeners(new RecalculationEvent(null, Collections.emptyList(), recalculatedCoords, true));
    }

    public Cell getCell(CellCoordinate coordinate) {
        Objects.requireNonNull(coordinate, "Coordinate cannot be null");
        Cell cell = cells.get(coordinate);
        return cell != null ? cell : new Cell(coordinate, TextContent.EMPTY);
    }

    public Cell getCell(String coordinateReference) {
        return getCell(CellCoordinate.parse(coordinateReference));
    }

    Cell getOrCreateCell(CellCoordinate coordinate) {
        return cells.computeIfAbsent(coordinate, Cell::new);
    }

    public String getOriginalContent(CellCoordinate coordinate) {
        return getCell(coordinate).getRawContent();
    }

    public String getOriginalContent(String coordinateReference) {
        return getOriginalContent(CellCoordinate.parse(coordinateReference));
    }

    public String getDisplayValue(CellCoordinate coordinate) {
        return getCell(coordinate).getDisplayValue();
    }

    public String getDisplayValue(String coordinateReference) {
        return getDisplayValue(CellCoordinate.parse(coordinateReference));
    }

    public double getNumericValue(CellCoordinate coordinate) {
        return getCell(coordinate).getNumericValue();
    }

    public double getNumericValue(String coordinateReference) {
        return getNumericValue(CellCoordinate.parse(coordinateReference));
    }

    public Optional<String> getEvaluationError(CellCoordinate coordinate) {
        return getCell(coordinate).getEvaluationError();
    }

    public Set<CellCoordinate> getDependents(CellCoordinate coordinate) {
        return getCell(coordinate).getDependentCoordinates();
    }

    public void addChangeListener(SpreadsheetChangeListener listener) {
        if (listener != null && !changeListeners.contains(listener)) {
            changeListeners.add(listener);
        }
    }

    public void removeChangeListener(SpreadsheetChangeListener listener) {
        changeListeners.remove(listener);
    }

    public Map<CellCoordinate, Cell> getPopulatedCells() {
        Map<CellCoordinate, Cell> populated = new HashMap<>();
        for (Map.Entry<CellCoordinate, Cell> entry : cells.entrySet()) {
            if (!entry.getValue().isEmpty()) {
                populated.put(entry.getKey(), entry.getValue());
            }
        }
        return Collections.unmodifiableMap(populated);
    }

    public int getMaxRow() {
        int max = 0;
        for (Cell cell : cells.values()) {
            if (!cell.isEmpty()) {
                max = Math.max(max, cell.getCoordinate().getRow());
            }
        }
        return max;
    }

    public int getMaxColumn() {
        int max = 0;
        for (Cell cell : cells.values()) {
            if (!cell.isEmpty()) {
                max = Math.max(max, cell.getCoordinate().getColumn());
            }
        }
        return max;
    }

    @Override
    public double resolveCellValue(CellCoordinate coordinate) {
        return getNumericValue(coordinate);
    }

    @Override
    public List<Double> resolveRangeValues(CellRange range) {
        List<CellCoordinate> coords = range.getCoordinates();
        List<Double> values = new ArrayList<>(coords.size());
        for (CellCoordinate coord : coords) {
            values.add(getNumericValue(coord));
        }
        return values;
    }

    private Set<CellCoordinate> dependenciesOf(CellCoordinate coordinate) {
        Cell cell = cells.get(coordinate);
        return cell == null ? Collections.emptySet() : cell.getDependencies();
    }

    private List<Cell> recalculateInOrder(Set<Cell> affectedCells) {
        if (affectedCells.isEmpty()) {
            return Collections.emptyList();
        }
        List<Cell> ordered = dependencyAnalyzer.topologicalSortAffected(affectedCells, this::dependenciesOf);
        for (Cell cell : ordered) {
            cell.getContent().evaluate();
        }
        return ordered;
    }

    private void notifyChangeListeners(RecalculationEvent event) {
        for (SpreadsheetChangeListener listener : new ArrayList<>(changeListeners)) {
            listener.onSpreadsheetChanged(event);
        }
    }

    private void pruneIfUnused(Cell cell) {
        if (cell.isEmpty() && cell.getObserverCount() == 0) {
            cells.remove(cell.getCoordinate());
        }
    }
}
