package com.spreadsheet.formula.function;

import com.spreadsheet.exception.FormulaSyntaxException;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * Registry mapping spreadsheet function names to their {@link FunctionOperation} implementations.
 */
public class FunctionRegistry {

    private final Map<String, FunctionOperation> operations = new HashMap<>();

    public FunctionRegistry() {
    }

    /**
     * Creates a registry pre-populated with the standard spreadsheet functions:
     * SUMA, MIN, MAX, and PROMEDIO.
     */
    public static FunctionRegistry createDefault() {
        FunctionRegistry registry = new FunctionRegistry();
        registry.register("SUMA", new SumFunction());
        registry.register("MIN", new MinFunction());
        registry.register("MAX", new MaxFunction());
        registry.register("PROMEDIO", new AverageFunction());
        return registry;
    }

    public void register(String name, FunctionOperation operation) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Function name cannot be blank");
        }
        if (operation == null) {
            throw new IllegalArgumentException("Function operation cannot be null");
        }
        operations.put(name.trim().toUpperCase(), operation);
    }

    public boolean supports(String name) {
        return name != null && operations.containsKey(name.trim().toUpperCase());
    }

    public FunctionOperation get(String name) {
        if (name == null) {
            throw new FormulaSyntaxException("Function name cannot be null");
        }
        FunctionOperation operation = operations.get(name.trim().toUpperCase());
        if (operation == null) {
            throw new FormulaSyntaxException("Unknown function: '" + name + "'");
        }
        return operation;
    }

    public Map<String, FunctionOperation> getRegisteredFunctions() {
        return Collections.unmodifiableMap(operations);
    }
}
