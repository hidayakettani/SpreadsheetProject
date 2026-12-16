package com.spreadsheet.formula.function;

import com.spreadsheet.exception.EvaluationException;

import java.util.List;

/**
 * Computes the maximum value among all numeric arguments (MAX).
 */
public class MaxFunction implements FunctionOperation {

    @Override
    public double apply(List<Double> arguments) {
        if (arguments == null || arguments.isEmpty()) {
            throw new EvaluationException("MAX requires at least one numeric argument");
        }
        double max = arguments.get(0);
        for (int i = 1; i < arguments.size(); i++) {
            max = Math.max(max, arguments.get(i));
        }
        return max;
    }
}
