package com.spreadsheet.formula;

/**
 * Lexical token types produced by {@link FormulaTokenizer}.
 */
public enum TokenType {
    NUMBER,
    CELL_REF,
    RANGE,
    FUNCTION,
    BINARY_OP,
    UNARY_MINUS,
    LEFT_PAREN,
    RIGHT_PAREN,
    ARG_SEPARATOR
}
