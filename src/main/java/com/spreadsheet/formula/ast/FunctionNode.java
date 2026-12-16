package com.spreadsheet.formula.ast;

import com.spreadsheet.formula.EvaluationContext;
import com.spreadsheet.formula.function.FunctionOperation;
import com.spreadsheet.model.CellCoordinate;
import com.spreadsheet.model.NumberFormatter;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Generic function call node delegating evaluation to a {@link FunctionOperation} strategy.
 */
public class FunctionNode implements ExpressionNode {

    private final String functionName;
    private final FunctionOperation operation;
    private final List<ExpressionNode> arguments;

    public FunctionNode(String functionName, FunctionOperation operation, List<ExpressionNode> arguments) {
        this.functionName = Objects.requireNonNull(functionName, "Function name cannot be null");
        this.operation = Objects.requireNonNull(operation, "Function operation cannot be null");
        this.arguments = List.copyOf(Objects.requireNonNull(arguments, "Arguments cannot be null"));
    }

    public String getFunctionName() {
        return functionName;
    }

    public List<ExpressionNode> getArguments() {
        return Collections.unmodifiableList(arguments);
    }

    @Override
    public double evaluate(EvaluationContext context) {
        List<Double> flattenedValues = new ArrayList<>();
        for (ExpressionNode argument : arguments) {
            flattenedValues.addAll(argument.evaluateAsArguments(context));
        }
        return NumberFormatter.normalizeZero(operation.apply(flattenedValues));
    }

    @Override
    public void collectDependencies(Set<CellCoordinate> dependencies) {
        for (ExpressionNode argument : arguments) {
            argument.collectDependencies(dependencies);
        }
    }
}
