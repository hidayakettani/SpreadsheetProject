package com.spreadsheet.formula;

import java.util.Objects;

/**
 * Element in Reverse Polish Notation (RPN), recording function arity when applicable.
 */
public final class RpnToken {

    private final Token token;
    private final int argumentCount;

    public RpnToken(Token token) {
        this(token, 0);
    }

    public RpnToken(Token token, int argumentCount) {
        this.token = Objects.requireNonNull(token, "Token cannot be null");
        this.argumentCount = argumentCount;
    }

    public Token getToken() {
        return token;
    }

    public TokenType getType() {
        return token.getType();
    }

    public String getLexeme() {
        return token.getLexeme();
    }

    public int getArgumentCount() {
        return argumentCount;
    }

    @Override
    public String toString() {
        if (token.getType() == TokenType.FUNCTION) {
            return token.getLexeme() + "/" + argumentCount;
        }
        return token.getLexeme();
    }
}
