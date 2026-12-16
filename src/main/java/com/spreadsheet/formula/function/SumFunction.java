package com.spreadsheet.formula.function;

import com.spreadsheet.exception.EvaluationException;

import java.util.List;

/**
 * Computes the arithmetic sum of all numeric arguments (SUMA).
 */
public class SumFunction implements FunctionOperation {

    @Override
    public double apply(List<Double> arguments) {
        if (arguments == null || arguments.isEmpty()) {
            throw new EvaluationException("SUMA requires at least one numeric argument");
        }
        double sum = 0.0;
        for (double value : arguments) {
            sum += value;
        }
        return sum;
    }
}
