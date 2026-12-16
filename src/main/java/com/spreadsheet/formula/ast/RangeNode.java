package com.spreadsheet.formula.ast;

import com.spreadsheet.exception.EvaluationException;
import com.spreadsheet.formula.EvaluationContext;
import com.spreadsheet.model.CellCoordinate;
import com.spreadsheet.model.CellRange;

import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Leaf node representing a rectangular cell range passed as a function argument.
 */
public class RangeNode implements ExpressionNode {

    private final CellRange range;

    public RangeNode(CellRange range) {
        this.range = Objects.requireNonNull(range, "Range cannot be null");
    }

    public CellRange getRange() {
        return range;
    }

    @Override
    public double evaluate(EvaluationContext context) {
        throw new EvaluationException("Cell range " + range + " cannot be evaluated as a single scalar value");
    }

    @Override
    public List<Double> evaluateAsArguments(EvaluationContext context) {
        return context.resolveRangeValues(range);
    }

    @Override
    public boolean isScalar() {
        return false;
    }

    @Override
    public void collectDependencies(Set<CellCoordinate> dependencies) {
        dependencies.addAll(range.getCoordinates());
    }
}
