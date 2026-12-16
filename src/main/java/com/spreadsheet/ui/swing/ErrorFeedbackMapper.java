package com.spreadsheet.ui.swing;

import com.spreadsheet.exception.CircularDependencyException;
import com.spreadsheet.exception.EvaluationException;
import com.spreadsheet.exception.FormulaSyntaxException;
import com.spreadsheet.exception.InvalidCoordinateException;
import com.spreadsheet.exception.InvalidNumericValueException;

/**
 * Maps real domain exceptions and evaluation errors into friendly, presentation-layer Oops Bar feedback.
 */
public final class ErrorFeedbackMapper {

    public record ErrorFeedback(String playfulHeadline, String technicalDetail, String helpfulCorrection) {
    }

    private ErrorFeedbackMapper() {
    }

    public static ErrorFeedback fromException(Throwable error) {
        String message = (error == null || error.getMessage() == null || error.getMessage().isBlank())
                ? "Unknown spreadsheet error"
                : error.getMessage();

        if (error instanceof CircularDependencyException) {
            return new ErrorFeedback(
                    "Mare meva! Your cells are going in circles.",
                    message,
                    "Break the reference loop so formulas flow in one direction.");
        }
        if (error instanceof InvalidCoordinateException) {
            return new ErrorFeedback(
                    "Houston, we have a cell problem.",
                    message,
                    "Use coordinates like A1, AA10, or ranges like A1:B5 (rows start at 1).");
        }
        if (error instanceof InvalidNumericValueException) {
            return new ErrorFeedback(
                    "Not everything in life is a number.",
                    message,
                    "Make sure referenced cells contain numbers rather than text.");
        }
        if (error instanceof EvaluationException) {
            return fromErrorMessage(message);
        }
        if (error instanceof FormulaSyntaxException) {
            return fromSyntaxMessage(message);
        }
        return fromErrorMessage(message);
    }

    public static ErrorFeedback fromErrorMessage(String message) {
        String safe = (message == null || message.isBlank()) ? "Evaluation failed" : message;
        String lower = safe.toLowerCase();

        if (lower.contains("circular dependency")) {
            return new ErrorFeedback(
                    "Mare meva! Your cells are going in circles.",
                    safe,
                    "Break the reference loop so formulas flow in one direction.");
        }
        if (lower.contains("division by zero")) {
            return new ErrorFeedback(
                    "Even mathematicians have limits.",
                    safe,
                    "Make sure the divisor is not 0 or an empty cell.");
        }
        if (lower.contains("non-numeric") || lower.contains("numeric")) {
            return new ErrorFeedback(
                    "Not everything in life is a number.",
                    safe,
                    "Check that referenced cells contain numbers or numeric text.");
        }
        if (lower.contains("parenthes") || lower.contains("expected '('")) {
            return new ErrorFeedback(
                    "Ai, ai, ai... A parenthesis went missing!",
                    safe,
                    "Check that every '(' has a matching ')'.");
        }
        if (lower.contains("unknown function")) {
            return new ErrorFeedback(
                    "Bestie, that's not a function.",
                    safe,
                    "Supported functions are SUMA, MIN, MAX, and PROMEDIO.");
        }
        if (lower.contains("cell reference") || lower.contains("cell range")
                || lower.contains("cell coordinate") || lower.contains("unknown identifier")) {
            return new ErrorFeedback(
                    "Houston, we have a cell problem.",
                    safe,
                    "Use coordinates like A1, AA10, or ranges like A1:B5.");
        }
        return new ErrorFeedback(
                "Almost iconic. Check your syntax and try again.",
                safe,
                "Check operators (+, -, *, /) and use ';' between function arguments.");
    }

    private static ErrorFeedback fromSyntaxMessage(String message) {
        String lower = message.toLowerCase();
        if (lower.contains("parenthes") || lower.contains("expected '('")) {
            return new ErrorFeedback(
                    "Ai, ai, ai... A parenthesis went missing!",
                    message,
                    "Check that every '(' has a matching ')'.");
        }
        if (lower.contains("unknown function")) {
            return new ErrorFeedback(
                    "Bestie, that's not a function.",
                    message,
                    "Supported functions are SUMA, MIN, MAX, and PROMEDIO.");
        }
        if (lower.contains("cell reference") || lower.contains("cell range")
                || lower.contains("unknown identifier")) {
            return new ErrorFeedback(
                    "Houston, we have a cell problem.",
                    message,
                    "Use coordinates like A1, AA10, or ranges like A1:B5.");
        }
        return new ErrorFeedback(
                "Almost iconic. Check your syntax and try again.",
                message,
                "Check operators (+, -, *, /) and use ';' between function arguments.");
    }
}
