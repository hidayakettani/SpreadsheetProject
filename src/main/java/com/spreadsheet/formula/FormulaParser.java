package com.spreadsheet.formula;

import com.spreadsheet.exception.FormulaSyntaxException;
import com.spreadsheet.formula.ast.ExpressionNode;
import com.spreadsheet.formula.function.FunctionRegistry;

import java.util.List;
import java.util.Objects;

/**
 * Facade for parsing formula strings ("=...") into executable {@link ExpressionNode} trees.
 */
public class FormulaParser {

    private final FormulaTokenizer tokenizer;
    private final ShuntingYardConverter shuntingYard;
    private final ExpressionTreeBuilder treeBuilder;

    public FormulaParser() {
        this(FunctionRegistry.createDefault());
    }

    public FormulaParser(FunctionRegistry functionRegistry) {
        Objects.requireNonNull(functionRegistry, "Function registry cannot be null");
        this.tokenizer = new FormulaTokenizer();
        this.shuntingYard = new ShuntingYardConverter();
        this.treeBuilder = new ExpressionTreeBuilder(functionRegistry);
    }

    public ExpressionNode parse(String formula) {
        if (formula == null || !formula.startsWith("=")) {
            throw new FormulaSyntaxException("Formula must start with '='");
        }
        String expression = formula.substring(1);
        List<Token> tokens = tokenizer.tokenize(expression);
        List<RpnToken> rpn = shuntingYard.toRpn(tokens);
        return treeBuilder.build(rpn);
    }
}
