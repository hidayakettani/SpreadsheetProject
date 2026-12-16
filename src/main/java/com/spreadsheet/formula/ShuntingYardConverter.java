package com.spreadsheet.formula;

import com.spreadsheet.exception.FormulaSyntaxException;
import com.spreadsheet.formula.ast.BinaryOperator;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;

/**
 * Converts infix formula tokens into Reverse Polish Notation (RPN) using Dijkstra's Shunting Yard algorithm.
 */
public class ShuntingYardConverter {

    private static final int UNARY_MINUS_PRECEDENCE = 3;

    public List<RpnToken> toRpn(List<Token> tokens) {
        if (tokens == null || tokens.isEmpty()) {
            throw new FormulaSyntaxException("Cannot convert empty token list to RPN");
        }

        List<RpnToken> output = new ArrayList<>();
        Deque<Token> operatorStack = new ArrayDeque<>();
        Deque<Integer> functionArgCounts = new ArrayDeque<>();

        for (Token token : tokens) {
            switch (token.getType()) {
                case NUMBER, CELL_REF, RANGE -> output.add(new RpnToken(token));
                case FUNCTION -> operatorStack.push(token);
                case LEFT_PAREN -> {
                    if (!operatorStack.isEmpty() && operatorStack.peek().getType() == TokenType.FUNCTION) {
                        functionArgCounts.push(1);
                    }
                    operatorStack.push(token);
                }
                case ARG_SEPARATOR -> handleArgSeparator(token, operatorStack, functionArgCounts, output);
                case RIGHT_PAREN -> handleRightParen(token, operatorStack, functionArgCounts, output);
                case UNARY_MINUS, BINARY_OP -> handleOperator(token, operatorStack, output);
            }
        }

        while (!operatorStack.isEmpty()) {
            Token remaining = operatorStack.pop();
            if (remaining.getType() == TokenType.LEFT_PAREN || remaining.getType() == TokenType.FUNCTION) {
                throw new FormulaSyntaxException("Mismatched parentheses: missing ')'");
            }
            output.add(new RpnToken(remaining));
        }

        return Collections.unmodifiableList(output);
    }

    private void handleArgSeparator(
            Token separator,
            Deque<Token> operatorStack,
            Deque<Integer> functionArgCounts,
            List<RpnToken> output) {
        while (!operatorStack.isEmpty() && operatorStack.peek().getType() != TokenType.LEFT_PAREN) {
            output.add(new RpnToken(operatorStack.pop()));
        }
        if (operatorStack.isEmpty()) {
            throw new FormulaSyntaxException(
                    "Misplaced ';' outside function call at position " + separator.getPosition());
        }

        Token leftParen = operatorStack.pop();
        boolean insideFunction = !operatorStack.isEmpty() && operatorStack.peek().getType() == TokenType.FUNCTION;
        operatorStack.push(leftParen);

        if (!insideFunction || functionArgCounts.isEmpty()) {
            throw new FormulaSyntaxException(
                    "Unexpected ';' inside parenthesized expression at position " + separator.getPosition());
        }
        functionArgCounts.push(functionArgCounts.pop() + 1);
    }

    private void handleRightParen(
            Token rightParen,
            Deque<Token> operatorStack,
            Deque<Integer> functionArgCounts,
            List<RpnToken> output) {
        while (!operatorStack.isEmpty() && operatorStack.peek().getType() != TokenType.LEFT_PAREN) {
            output.add(new RpnToken(operatorStack.pop()));
        }
        if (operatorStack.isEmpty()) {
            throw new FormulaSyntaxException(
                    "Mismatched parentheses: unexpected ')' at position " + rightParen.getPosition());
        }
        operatorStack.pop(); // Pop LEFT_PAREN

        if (!operatorStack.isEmpty() && operatorStack.peek().getType() == TokenType.FUNCTION) {
            Token functionToken = operatorStack.pop();
            int argCount = functionArgCounts.pop();
            output.add(new RpnToken(functionToken, argCount));
        }
    }

    private void handleOperator(Token current, Deque<Token> operatorStack, List<RpnToken> output) {
        int currentPrecedence = precedenceOf(current);
        boolean currentRightAssociative = current.getType() == TokenType.UNARY_MINUS;

        while (!operatorStack.isEmpty()) {
            Token top = operatorStack.peek();
            if (top.getType() != TokenType.BINARY_OP && top.getType() != TokenType.UNARY_MINUS) {
                break;
            }
            int topPrecedence = precedenceOf(top);
            boolean shouldPop = currentRightAssociative
                    ? currentPrecedence < topPrecedence
                    : currentPrecedence <= topPrecedence;
            if (!shouldPop) {
                break;
            }
            output.add(new RpnToken(operatorStack.pop()));
        }
        operatorStack.push(current);
    }

    private int precedenceOf(Token token) {
        if (token.getType() == TokenType.UNARY_MINUS) {
            return UNARY_MINUS_PRECEDENCE;
        }
        return BinaryOperator.fromSymbol(token.getLexeme()).getPrecedence();
    }
}
