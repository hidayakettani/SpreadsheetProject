package com.spreadsheet.model;

import com.spreadsheet.dependency.CellObserver;
import com.spreadsheet.dependency.CellSubject;
import com.spreadsheet.dependency.InvalidationCollector;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Represents a spreadsheet cell at a fixed {@link CellCoordinate}, acting as an observable subject
 * for cells that reference it.
 */
public class Cell implements CellSubject {

    private final CellCoordinate coordinate;
    private final Set<CellObserver> observers = new LinkedHashSet<>();
    private Content content;

    public Cell(CellCoordinate coordinate) {
        this(coordinate, TextContent.EMPTY);
    }

    public Cell(CellCoordinate coordinate, Content content) {
        this.coordinate = Objects.requireNonNull(coordinate, "Coordinate cannot be null");
        this.content = Objects.requireNonNull(content, "Content cannot be null");
    }

    @Override
    public CellCoordinate getCoordinate() {
        return coordinate;
    }

    public Content getContent() {
        return content;
    }

    void setContent(Content content) {
        this.content = Objects.requireNonNull(content, "Content cannot be null");
    }

    public String getRawContent() {
        return content.getRawContent();
    }

    public double getNumericValue() {
        return content.getNumericValue();
    }

    public String getDisplayValue() {
        return content.getDisplayValue();
    }

    public Set<CellCoordinate> getDependencies() {
        return content.getDependencies();
    }

    public Optional<String> getEvaluationError() {
        return content.getEvaluationError();
    }

    public boolean isEmpty() {
        return content.isEmpty();
    }

    @Override
    public void addObserver(CellObserver observer) {
        if (observer != null) {
            observers.add(observer);
        }
    }

    @Override
    public void removeObserver(CellObserver observer) {
        observers.remove(observer);
    }

    @Override
    public void notifyObservers(InvalidationCollector collector) {
        List<CellObserver> snapshot = new ArrayList<>(observers);
        for (CellObserver observer : snapshot) {
            observer.onDependencyInvalidated(this, collector);
        }
    }

    public int getObserverCount() {
        return observers.size();
    }

    /**
     * Returns the coordinates of formula cells currently observing this cell.
     */
    public Set<CellCoordinate> getDependentCoordinates() {
        Set<CellCoordinate> dependents = new LinkedHashSet<>();
        for (CellObserver observer : observers) {
            observer.getObserverCoordinate().ifPresent(dependents::add);
        }
        return Collections.unmodifiableSet(dependents);
    }
}
