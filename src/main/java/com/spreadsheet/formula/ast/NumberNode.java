package com.spreadsheet.formula.ast;

import com.spreadsheet.formula.EvaluationContext;
import com.spreadsheet.model.CellCoordinate;
import com.spreadsheet.model.NumberFormatter;

import java.util.Set;

/**
 * Leaf node representing a literal numeric constant.
 */
public class NumberNode implements ExpressionNode {

    private final double value;

    public NumberNode(double value) {
        this.value = NumberFormatter.normalizeZero(value);
    }

    public double getValue() {
        return value;
    }

    @Override
    public double evaluate(EvaluationContext context) {
        return value;
    }

    @Override
    public void collectDependencies(Set<CellCoordinate> dependencies) {
        // Numeric literals have no cell dependencies.
    }
}
