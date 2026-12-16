package com.spreadsheet.formula.ast;

import com.spreadsheet.formula.EvaluationContext;
import com.spreadsheet.model.CellCoordinate;

import java.util.Objects;
import java.util.Set;

/**
 * Leaf node representing a reference to a single spreadsheet cell.
 */
public class CellReferenceNode implements ExpressionNode {

    private final CellCoordinate coordinate;

    public CellReferenceNode(CellCoordinate coordinate) {
        this.coordinate = Objects.requireNonNull(coordinate, "Coordinate cannot be null");
    }

    public CellCoordinate getCoordinate() {
        return coordinate;
    }

    @Override
    public double evaluate(EvaluationContext context) {
        return context.resolveCellValue(coordinate);
    }

    @Override
    public void collectDependencies(Set<CellCoordinate> dependencies) {
        dependencies.add(coordinate);
    }
}
