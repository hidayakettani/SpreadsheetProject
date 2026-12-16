package com.spreadsheet.formula.function;

import com.spreadsheet.exception.EvaluationException;

import java.util.List;

/**
 * Computes the minimum value among all numeric arguments (MIN).
 */
public class MinFunction implements FunctionOperation {

    @Override
    public double apply(List<Double> arguments) {
        if (arguments == null || arguments.isEmpty()) {
            throw new EvaluationException("MIN requires at least one numeric argument");
        }
        double min = arguments.get(0);
        for (int i = 1; i < arguments.size(); i++) {
            min = Math.min(min, arguments.get(i));
        }
        return min;
    }
}
