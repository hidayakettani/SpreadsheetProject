package com.spreadsheet.dependency;

import com.spreadsheet.model.CellCoordinate;

/**
 * Subject contract implemented by spreadsheet cells so dependent formulas can observe changes.
 */
public interface CellSubject {

    CellCoordinate getCoordinate();

    void addObserver(CellObserver observer);

    void removeObserver(CellObserver observer);

    void notifyObservers(InvalidationCollector collector);
}
