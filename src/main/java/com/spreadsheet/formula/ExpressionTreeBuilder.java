package com.spreadsheet.formula;

import com.spreadsheet.exception.FormulaSyntaxException;
import com.spreadsheet.formula.ast.BinaryOperator;
import com.spreadsheet.formula.ast.BinaryOperatorNode;
import com.spreadsheet.formula.ast.CellReferenceNode;
import com.spreadsheet.formula.ast.ExpressionNode;
import com.spreadsheet.formula.ast.FunctionNode;
import com.spreadsheet.formula.ast.NumberNode;
import com.spreadsheet.formula.ast.RangeNode;
import com.spreadsheet.formula.ast.UnaryMinusNode;
import com.spreadsheet.formula.function.FunctionOperation;
import com.spreadsheet.formula.function.FunctionRegistry;
import com.spreadsheet.model.CellCoordinate;
import com.spreadsheet.model.CellRange;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Objects;

/**
 * Builds an {@link ExpressionNode} abstract syntax tree from a Reverse Polish Notation token stream.
 */
public class ExpressionTreeBuilder {

    private final FunctionRegistry functionRegistry;

    public ExpressionTreeBuilder(FunctionRegistry functionRegistry) {
        this.functionRegistry = Objects.requireNonNull(functionRegistry, "Function registry cannot be null");
    }

    public ExpressionNode build(List<RpnToken> rpnTokens) {
        if (rpnTokens == null || rpnTokens.isEmpty()) {
            throw new FormulaSyntaxException("Cannot build expression tree from empty RPN");
        }

        Deque<ExpressionNode> stack = new ArrayDeque<>();

        for (RpnToken item : rpnTokens) {
            switch (item.getType()) {
                case NUMBER -> stack.push(new NumberNode(parseNumber(item.getLexeme())));
                case CELL_REF -> stack.push(new CellReferenceNode(CellCoordinate.parse(item.getLexeme())));
                case RANGE -> stack.push(new RangeNode(CellRange.parse(item.getLexeme())));
                case UNARY_MINUS -> {
                    ensureOperands(stack, 1, "unary '-'");
                    ExpressionNode operand = stack.pop();
                    requireScalar(operand, "unary '-'");
                    stack.push(new UnaryMinusNode(operand));
                }
                case BINARY_OP -> {
                    ensureOperands(stack, 2, "operator '" + item.getLexeme() + "'");
                    ExpressionNode right = stack.pop();
                    ExpressionNode left = stack.pop();
                    requireScalar(left, "operator '" + item.getLexeme() + "'");
                    requireScalar(right, "operator '" + item.getLexeme() + "'");
                    BinaryOperator operator = BinaryOperator.fromSymbol(item.getLexeme());
                    stack.push(new BinaryOperatorNode(operator, left, right));
                }
                case FUNCTION -> {
                    int argCount = item.getArgumentCount();
                    ensureOperands(stack, argCount, "function '" + item.getLexeme() + "'");
                    List<ExpressionNode> args = new ArrayList<>(argCount);
                    for (int i = 0; i < argCount; i++) {
                        args.add(stack.pop());
                    }
                    Collections.reverse(args);
                    FunctionOperation operation = functionRegistry.get(item.getLexeme());
                    stack.push(new FunctionNode(item.getLexeme(), operation, args));
                }
                default -> throw new FormulaSyntaxException("Unexpected RPN token: " + item);
            }
        }

        if (stack.size() != 1) {
            throw new FormulaSyntaxException("Malformed formula expression");
        }
        ExpressionNode root = stack.pop();
        requireScalar(root, "top-level formula");
        return root;
    }

    private void requireScalar(ExpressionNode node, String context) {
        if (!node.isScalar()) {
            throw new FormulaSyntaxException("Cell range cannot be used directly in " + context);
        }
    }

    private double parseNumber(String lexeme) {
        try {
            double value = Double.parseDouble(lexeme);
            if (!Double.isFinite(value)) {
                throw new FormulaSyntaxException("Non-finite numeric literal: " + lexeme);
            }
            return value;
        } catch (NumberFormatException e) {
            throw new FormulaSyntaxException("Invalid numeric literal: " + lexeme);
        }
    }

    private void ensureOperands(Deque<ExpressionNode> stack, int required, String context) {
        if (stack.size() < required) {
            throw new FormulaSyntaxException("Insufficient operands for " + context);
        }
    }
}
