package com.spreadsheet.formula.ast;

import com.spreadsheet.formula.EvaluationContext;
import com.spreadsheet.model.CellCoordinate;

import java.util.List;
import java.util.Set;

/**
 * Node in a parsed formula expression tree.
 */
public interface ExpressionNode {

    /**
     * Evaluates this node as a single scalar value.
     */
    double evaluate(EvaluationContext context);

    /**
     * Evaluates this node as one or more function argument values.
     * Scalar expressions return a single-element list; ranges expand to multiple values.
     */
    default List<Double> evaluateAsArguments(EvaluationContext context) {
        return List.of(evaluate(context));
    }

    /**
     * Returns whether this node produces a single scalar value (false for cell ranges).
     */
    default boolean isScalar() {
        return true;
    }

    /**
     * Collects all cell coordinates referenced directly or indirectly within this subtree.
     */
    void collectDependencies(Set<CellCoordinate> dependencies);
}
