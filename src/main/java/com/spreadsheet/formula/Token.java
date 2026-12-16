package com.spreadsheet.formula;

import java.util.Objects;

/**
 * Immutable lexical token representing a unit of a formula expression.
 */
public final class Token {

    private final TokenType type;
    private final String lexeme;
    private final int position;

    public Token(TokenType type, String lexeme, int position) {
        this.type = Objects.requireNonNull(type, "Token type cannot be null");
        this.lexeme = Objects.requireNonNull(lexeme, "Token lexeme cannot be null");
        this.position = position;
    }

    public TokenType getType() {
        return type;
    }

    public String getLexeme() {
        return lexeme;
    }

    public int getPosition() {
        return position;
    }

    @Override
    public String toString() {
        return type + "(" + lexeme + ")";
    }
}
