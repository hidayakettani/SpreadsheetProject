package com.spreadsheet.model;

import com.spreadsheet.dependency.CellObserver;
import com.spreadsheet.dependency.CellSubject;
import com.spreadsheet.dependency.InvalidationCollector;
import com.spreadsheet.exception.EvaluationException;
import com.spreadsheet.exception.SpreadsheetException;
import com.spreadsheet.formula.EvaluationContext;
import com.spreadsheet.formula.ast.ExpressionNode;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Formula cell content acting as an observer of its referenced cells and caching its evaluated result.
 */
public class FormulaContent implements Content, CellObserver {

    public static final String ERROR_DISPLAY = "#ERROR";

    private final String rawFormula;
    private final ExpressionNode expressionTree;
    private final Set<CellCoordinate> dependencies;
    private final List<CellSubject> observedSubjects = new ArrayList<>();

    private Cell owner;
    private EvaluationContext evaluationContext;
    private double cachedValue;
    private SpreadsheetException cachedError;
    private boolean cacheValid;
    private int evaluationCount;

    public FormulaContent(String rawFormula, ExpressionNode expressionTree) {
        this.rawFormula = Objects.requireNonNull(rawFormula, "Raw formula cannot be null");
        this.expressionTree = Objects.requireNonNull(expressionTree, "Expression tree cannot be null");
        Set<CellCoordinate> deps = new LinkedHashSet<>();
        expressionTree.collectDependencies(deps);
        this.dependencies = Collections.unmodifiableSet(deps);
        this.cacheValid = false;
    }

    @Override
    public String getRawContent() {
        return rawFormula;
    }

    @Override
    public Set<CellCoordinate> getDependencies() {
        return dependencies;
    }

    @Override
    public void attach(Cell owner, Spreadsheet spreadsheet) {
        detach();
        this.owner = Objects.requireNonNull(owner, "Owner cell cannot be null");
        this.evaluationContext = Objects.requireNonNull(spreadsheet, "Spreadsheet cannot be null");
        for (CellCoordinate dependency : dependencies) {
            CellSubject subject = spreadsheet.getOrCreateCell(dependency);
            subject.addObserver(this);
            observedSubjects.add(subject);
        }
    }

    @Override
    public void detach() {
        for (CellSubject subject : observedSubjects) {
            subject.removeObserver(this);
        }
        observedSubjects.clear();
        this.owner = null;
        this.evaluationContext = null;
    }

    @Override
    public void invalidate() {
        this.cacheValid = false;
    }

    @Override
    public void evaluate() {
        if (evaluationContext == null) {
            throw new EvaluationException("Formula is not attached to a spreadsheet context");
        }
        evaluationCount++;
        try {
            double result = expressionTree.evaluate(evaluationContext);
            this.cachedValue = NumberFormatter.normalizeZero(result);
            this.cachedError = null;
        } catch (SpreadsheetException e) {
            this.cachedError = e;
        }
        this.cacheValid = true;
    }

    @Override
    public double getNumericValue() {
        if (!cacheValid) {
            evaluate();
        }
        if (cachedError != null) {
            throw cachedError;
        }
        return cachedValue;
    }

    @Override
    public String getDisplayValue() {
        if (!cacheValid) {
            evaluate();
        }
        if (cachedError != null) {
            return ERROR_DISPLAY;
        }
        return NumberFormatter.format(cachedValue);
    }

    @Override
    public Optional<String> getEvaluationError() {
        if (!cacheValid) {
            evaluate();
        }
        return cachedError == null ? Optional.empty() : Optional.ofNullable(cachedError.getMessage());
    }

    @Override
    public void onDependencyInvalidated(CellSubject subject, InvalidationCollector collector) {
        invalidate();
        if (owner != null && collector.markAffected(owner)) {
            owner.notifyObservers(collector);
        }
    }

    @Override
    public boolean isFormula() {
        return true;
    }

    @Override
    public Optional<CellCoordinate> getObserverCoordinate() {
        return owner == null ? Optional.empty() : Optional.of(owner.getCoordinate());
    }

    @Override
    public boolean isCacheValid() {
        return cacheValid;
    }

    @Override
    public int getEvaluationCount() {
        return evaluationCount;
    }
}
