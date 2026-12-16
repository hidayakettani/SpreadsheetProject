package com.spreadsheet.model;

import com.spreadsheet.formula.FormulaParser;
import com.spreadsheet.formula.ast.ExpressionNode;

import java.util.Objects;
import java.util.OptionalDouble;

/**
 * Factory converting raw user/file input strings into the appropriate {@link Content} subtype.
 */
public class ContentFactory {

    private final FormulaParser formulaParser;

    public ContentFactory(FormulaParser formulaParser) {
        this.formulaParser = Objects.requireNonNull(formulaParser, "Formula parser cannot be null");
    }

    public Content createFromInput(String rawInput) {
        if (rawInput == null || rawInput.isEmpty()) {
            return TextContent.EMPTY;
        }
        if (rawInput.startsWith("=")) {
            ExpressionNode expressionTree = formulaParser.parse(rawInput);
            return new FormulaContent(rawInput, expressionTree);
        }
        OptionalDouble number = NumberFormatter.tryParse(rawInput);
        if (number.isPresent()) {
            return new NumericContent(number.getAsDouble());
        }
        return new TextContent(rawInput);
    }
}
