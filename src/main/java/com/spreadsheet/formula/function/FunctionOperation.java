package com.spreadsheet.formula.function;

import java.util.List;

/**
 * Strategy interface for spreadsheet functions evaluated over a flattened list of numeric arguments.
 */
@FunctionalInterface
public interface FunctionOperation {

    double apply(List<Double> arguments);
}
