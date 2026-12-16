package com.spreadsheet.ui.swing;

import com.spreadsheet.exception.CircularDependencyException;
import com.spreadsheet.exception.EvaluationException;
import com.spreadsheet.exception.FormulaSyntaxException;
import com.spreadsheet.exception.InvalidCoordinateException;
import com.spreadsheet.exception.InvalidNumericValueException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ErrorFeedbackMapperTest {

    @Test
    void mapsAllRequiredExceptionsToPlayfulAndTechnicalFeedback() {
        var missingParen = ErrorFeedbackMapper.fromException(
                new FormulaSyntaxException("Mismatched parentheses: missing ')'"));
        assertEquals("Ai, ai, ai... A parenthesis went missing!", missingParen.playfulHeadline());
        assertTrue(missingParen.technicalDetail().contains("missing ')'"));

        var cycle = ErrorFeedbackMapper.fromException(
                new CircularDependencyException("Circular dependency detected: A1 -> B1 -> A1"));
        assertEquals("Mare meva! Your cells are going in circles.", cycle.playfulHeadline());
        assertTrue(cycle.technicalDetail().contains("A1 -> B1 -> A1"));

        var divZero = ErrorFeedbackMapper.fromException(
                new EvaluationException("Division by zero"));
        assertEquals("Even mathematicians have limits.", divZero.playfulHeadline());

        var unknownFunc = ErrorFeedbackMapper.fromException(
                new FormulaSyntaxException("Unknown function: 'FOO'"));
        assertEquals("Bestie, that's not a function.", unknownFunc.playfulHeadline());

        var badCoord = ErrorFeedbackMapper.fromException(
                new InvalidCoordinateException("Invalid cell coordinate: 'A0'"));
        assertEquals("Houston, we have a cell problem.", badCoord.playfulHeadline());

        var badNum = ErrorFeedbackMapper.fromException(
                new InvalidNumericValueException("Cannot convert non-numeric text 'HELLO' to a number"));
        assertEquals("Not everything in life is a number.", badNum.playfulHeadline());

        var syntax = ErrorFeedbackMapper.fromException(
                new FormulaSyntaxException("Formula cannot end with '+'"));
        assertEquals("Almost iconic. Check your syntax and try again.", syntax.playfulHeadline());
    }
}
