package com.spreadsheet.formula;

import com.spreadsheet.model.CellCoordinate;
import com.spreadsheet.model.CellRange;

import java.util.List;

/**
 * Abstraction decoupling formula expression evaluation from spreadsheet storage and cycle management.
 */
public interface EvaluationContext {

    double resolveCellValue(CellCoordinate coordinate);

    List<Double> resolveRangeValues(CellRange range);
}
