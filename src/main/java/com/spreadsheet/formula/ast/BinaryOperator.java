package com.spreadsheet.formula.ast;

import com.spreadsheet.exception.EvaluationException;
import com.spreadsheet.model.NumberFormatter;

/**
 * Supported binary arithmetic operators with precedence and evaluation semantics.
 */
public enum BinaryOperator {
    ADD("+", 1) {
        @Override
        public double apply(double left, double right) {
            return checkFinite(left + right);
        }
    },
    SUBTRACT("-", 1) {
        @Override
        public double apply(double left, double right) {
            return checkFinite(left - right);
        }
    },
    MULTIPLY("*", 2) {
        @Override
        public double apply(double left, double right) {
            return checkFinite(left * right);
        }
    },
    DIVIDE("/", 2) {
        @Override
        public double apply(double left, double right) {
            if (right == 0.0) {
                throw new EvaluationException("Division by zero");
            }
            return checkFinite(left / right);
        }
    };

    private final String symbol;
    private final int precedence;

    BinaryOperator(String symbol, int precedence) {
        this.symbol = symbol;
        this.precedence = precedence;
    }

    public String getSymbol() {
        return symbol;
    }

    public int getPrecedence() {
        return precedence;
    }

    public abstract double apply(double left, double right);

    public static BinaryOperator fromSymbol(String symbol) {
        for (BinaryOperator op : values()) {
            if (op.symbol.equals(symbol)) {
                return op;
            }
        }
        throw new IllegalArgumentException("Unknown binary operator: " + symbol);
    }

    private static double checkFinite(double result) {
        if (!Double.isFinite(result)) {
            throw new EvaluationException("Arithmetic overflow or undefined result");
        }
        return NumberFormatter.normalizeZero(result);
    }
}
