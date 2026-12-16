package com.spreadsheet.formula.ast;

import com.spreadsheet.formula.EvaluationContext;
import com.spreadsheet.model.CellCoordinate;

import java.util.Objects;
import java.util.Set;

/**
 * Internal node applying a binary arithmetic operator to left and right subtrees.
 */
public class BinaryOperatorNode implements ExpressionNode {

    private final BinaryOperator operator;
    private final ExpressionNode left;
    private final ExpressionNode right;

    public BinaryOperatorNode(BinaryOperator operator, ExpressionNode left, ExpressionNode right) {
        this.operator = Objects.requireNonNull(operator, "Operator cannot be null");
        this.left = Objects.requireNonNull(left, "Left operand cannot be null");
        this.right = Objects.requireNonNull(right, "Right operand cannot be null");
    }

    public BinaryOperator getOperator() {
        return operator;
    }

    public ExpressionNode getLeft() {
        return left;
    }

    public ExpressionNode getRight() {
        return right;
    }

    @Override
    public double evaluate(EvaluationContext context) {
        double leftValue = left.evaluate(context);
        double rightValue = right.evaluate(context);
        return operator.apply(leftValue, rightValue);
    }

    @Override
    public void collectDependencies(Set<CellCoordinate> dependencies) {
        left.collectDependencies(dependencies);
        right.collectDependencies(dependencies);
    }
}
