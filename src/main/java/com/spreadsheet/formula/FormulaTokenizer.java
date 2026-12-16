package com.spreadsheet.formula;

import com.spreadsheet.exception.FormulaSyntaxException;
import com.spreadsheet.exception.InvalidCoordinateException;
import com.spreadsheet.model.CellCoordinate;
import com.spreadsheet.model.CellRange;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Converts a formula expression string (without leading '=') into a validated sequence of {@link Token}s.
 */
public class FormulaTokenizer {

    public List<Token> tokenize(String expression) {
        if (expression == null || expression.isBlank()) {
            throw new FormulaSyntaxException("Formula expression cannot be empty");
        }

        List<Token> tokens = new ArrayList<>();
        int length = expression.length();
        int i = 0;

        while (i < length) {
            char ch = expression.charAt(i);
            if (Character.isWhitespace(ch)) {
                i++;
                continue;
            }

            if (Character.isDigit(ch) || ch == '.') {
                int start = i;
                i = readNumber(expression, i);
                String numLexeme = expression.substring(start, i);
                addTokenValidated(tokens, new Token(TokenType.NUMBER, numLexeme, start));
            } else if (Character.isLetter(ch)) {
                int start = i;
                i = readWordOrReference(expression, i, tokens);
                // Token added inside readWordOrReference after lookahead.
                if (i <= start) {
                    throw new FormulaSyntaxException("Failed to advance tokenizer at position " + start);
                }
            } else if (ch == '+' || ch == '*' || ch == '/') {
                addTokenValidated(tokens, new Token(TokenType.BINARY_OP, String.valueOf(ch), i));
                i++;
            } else if (ch == '-') {
                TokenType minusType = isUnaryContext(tokens) ? TokenType.UNARY_MINUS : TokenType.BINARY_OP;
                addTokenValidated(tokens, new Token(minusType, "-", i));
                i++;
            } else if (ch == '(') {
                addTokenValidated(tokens, new Token(TokenType.LEFT_PAREN, "(", i));
                i++;
            } else if (ch == ')') {
                addTokenValidated(tokens, new Token(TokenType.RIGHT_PAREN, ")", i));
                i++;
            } else if (ch == ';') {
                addTokenValidated(tokens, new Token(TokenType.ARG_SEPARATOR, ";", i));
                i++;
            } else {
                throw new FormulaSyntaxException("Unexpected character '" + ch + "' at position " + i);
            }
        }

        if (tokens.isEmpty()) {
            throw new FormulaSyntaxException("Formula expression cannot be empty");
        }
        Token last = tokens.get(tokens.size() - 1);
        if (!isValueEndingToken(last.getType())) {
            throw new FormulaSyntaxException("Formula cannot end with '" + last.getLexeme() + "'");
        }

        return Collections.unmodifiableList(tokens);
    }

    private int readNumber(String expression, int start) {
        int i = start;
        boolean hasDot = false;
        boolean hasDigit = false;
        while (i < expression.length()) {
            char ch = expression.charAt(i);
            if (Character.isDigit(ch)) {
                hasDigit = true;
                i++;
            } else if (ch == '.') {
                if (hasDot) {
                    throw new FormulaSyntaxException("Malformed number with multiple decimal points at position " + i);
                }
                hasDot = true;
                i++;
            } else {
                break;
            }
        }
        if (!hasDigit) {
            throw new FormulaSyntaxException("Invalid standalone '.' at position " + start);
        }
        if (i < expression.length() && Character.isLetter(expression.charAt(i))) {
            throw new FormulaSyntaxException("Invalid number literal followed by letters at position " + start);
        }
        return i;
    }

    private int readWordOrReference(String expression, int start, List<Token> tokens) {
        int i = start;
        while (i < expression.length() && Character.isLetter(expression.charAt(i))) {
            i++;
        }
        String letters = expression.substring(start, i);

        int digitStart = i;
        while (i < expression.length() && Character.isDigit(expression.charAt(i))) {
            i++;
        }
        boolean hasDigits = i > digitStart;

        if (!hasDigits) {
            int lookahead = skipWhitespace(expression, i);
            if (lookahead < expression.length() && expression.charAt(lookahead) == '(') {
                addTokenValidated(tokens, new Token(TokenType.FUNCTION, letters.toUpperCase(), start));
                return i;
            }
            throw new FormulaSyntaxException("Unknown identifier '" + letters + "' at position " + start);
        }

        String firstCoordText = expression.substring(start, i);
        validateCoordinate(firstCoordText, start);

        if (i < expression.length() && expression.charAt(i) == ':') {
            int colonPos = i;
            i++;
            int secondStart = i;
            while (i < expression.length() && Character.isLetter(expression.charAt(i))) {
                i++;
            }
            int secondDigitStart = i;
            while (i < expression.length() && Character.isDigit(expression.charAt(i))) {
                i++;
            }
            if (secondDigitStart == secondStart || i == secondDigitStart) {
                throw new FormulaSyntaxException("Invalid cell range after ':' at position " + colonPos);
            }
            String rangeText = expression.substring(start, i).toUpperCase();
            validateRange(rangeText, start);
            addTokenValidated(tokens, new Token(TokenType.RANGE, rangeText, start));
            return i;
        }

        addTokenValidated(tokens, new Token(TokenType.CELL_REF, firstCoordText.toUpperCase(), start));
        return i;
    }

    private void validateCoordinate(String text, int position) {
        try {
            CellCoordinate.parse(text);
        } catch (InvalidCoordinateException e) {
            throw new FormulaSyntaxException("Invalid cell reference '" + text + "' at position " + position);
        }
    }

    private void validateRange(String text, int position) {
        try {
            CellRange.parse(text);
        } catch (InvalidCoordinateException e) {
            throw new FormulaSyntaxException("Invalid cell range '" + text + "' at position " + position);
        }
    }

    private int skipWhitespace(String expression, int index) {
        int i = index;
        while (i < expression.length() && Character.isWhitespace(expression.charAt(i))) {
            i++;
        }
        return i;
    }

    private boolean isUnaryContext(List<Token> tokens) {
        if (tokens.isEmpty()) {
            return true;
        }
        TokenType prev = tokens.get(tokens.size() - 1).getType();
        return prev == TokenType.BINARY_OP
                || prev == TokenType.UNARY_MINUS
                || prev == TokenType.LEFT_PAREN
                || prev == TokenType.ARG_SEPARATOR;
    }

    private boolean isValueEndingToken(TokenType type) {
        return type == TokenType.NUMBER
                || type == TokenType.CELL_REF
                || type == TokenType.RANGE
                || type == TokenType.RIGHT_PAREN;
    }

    private void addTokenValidated(List<Token> tokens, Token next) {
        if (tokens.isEmpty()) {
            TokenType type = next.getType();
            if (type == TokenType.BINARY_OP || type == TokenType.RIGHT_PAREN || type == TokenType.ARG_SEPARATOR) {
                throw new FormulaSyntaxException(
                        "Formula cannot start with '" + next.getLexeme() + "' at position " + next.getPosition());
            }
            tokens.add(next);
            return;
        }

        Token prev = tokens.get(tokens.size() - 1);
        TokenType prevType = prev.getType();
        TokenType nextType = next.getType();

        if (prevType == TokenType.FUNCTION && nextType != TokenType.LEFT_PAREN) {
            throw new FormulaSyntaxException(
                    "Expected '(' after function '" + prev.getLexeme() + "' at position " + next.getPosition());
        }

        if (isValueEndingToken(prevType)) {
            if (nextType != TokenType.BINARY_OP
                    && nextType != TokenType.RIGHT_PAREN
                    && nextType != TokenType.ARG_SEPARATOR) {
                throw new FormulaSyntaxException(
                        "Expected operator or delimiter after '" + prev.getLexeme()
                                + "' at position " + next.getPosition());
            }
        } else if (prevType != TokenType.FUNCTION) {
            if (nextType == TokenType.BINARY_OP
                    || nextType == TokenType.RIGHT_PAREN
                    || nextType == TokenType.ARG_SEPARATOR) {
                throw new FormulaSyntaxException(
                        "Unexpected '" + next.getLexeme() + "' after '" + prev.getLexeme()
                                + "' at position " + next.getPosition());
            }
        }

        tokens.add(next);
    }
}
