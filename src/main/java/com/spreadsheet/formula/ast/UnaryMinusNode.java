package com.spreadsheet.formula.ast;

import com.spreadsheet.formula.EvaluationContext;
import com.spreadsheet.model.CellCoordinate;
import com.spreadsheet.model.NumberFormatter;

import java.util.Objects;
import java.util.Set;

/**
 * Unary arithmetic negation node (-operand).
 */
public class UnaryMinusNode implements ExpressionNode {

    private final ExpressionNode operand;

    public UnaryMinusNode(ExpressionNode operand) {
        this.operand = Objects.requireNonNull(operand, "Operand cannot be null");
    }

    public ExpressionNode getOperand() {
        return operand;
    }

    @Override
    public double evaluate(EvaluationContext context) {
        return NumberFormatter.normalizeZero(-operand.evaluate(context));
    }

    @Override
    public void collectDependencies(Set<CellCoordinate> dependencies) {
        operand.collectDependencies(dependencies);
    }
}
