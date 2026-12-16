package com.spreadsheet.dependency;

import com.spreadsheet.exception.CircularDependencyException;
import com.spreadsheet.model.Cell;
import com.spreadsheet.model.CellCoordinate;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Pure graph algorithms for cycle detection and topological recalculation ordering.
 */
public class DependencyGraphAnalyzer {

    @FunctionalInterface
    public interface DependencyLookup {
        Set<CellCoordinate> dependenciesOf(CellCoordinate coordinate);
    }

    /**
     * Verifies that assigning {@code candidateDependencies} to {@code target} will not create a cycle.
     */
    public void validateNoCycles(
            CellCoordinate target,
            Set<CellCoordinate> candidateDependencies,
            DependencyLookup lookup) {
        if (candidateDependencies == null || candidateDependencies.isEmpty()) {
            return;
        }
        if (candidateDependencies.contains(target)) {
            throw new CircularDependencyException(
                    "Circular dependency detected: " + target + " -> " + target);
        }

        Set<CellCoordinate> visited = new HashSet<>();
        List<CellCoordinate> trail = new ArrayList<>();
        trail.add(target);

        for (CellCoordinate dep : candidateDependencies) {
            if (findPathToTarget(dep, target, lookup, visited, trail)) {
                throw new CircularDependencyException(
                        "Circular dependency detected: " + formatCycle(trail));
            }
        }
    }

    /**
     * Verifies that the entire dependency graph over {@code coordinates} is acyclic.
     */
    public void validateAllAcyclic(Collection<CellCoordinate> coordinates, DependencyLookup lookup) {
        Set<CellCoordinate> permanentlyVisited = new HashSet<>();
        Set<CellCoordinate> activeStack = new HashSet<>();
        List<CellCoordinate> path = new ArrayList<>();

        for (CellCoordinate coord : coordinates) {
            if (!permanentlyVisited.contains(coord)) {
                detectCycleDfs(coord, lookup, permanentlyVisited, activeStack, path);
            }
        }
    }

    /**
     * Orders {@code affectedCells} so every dependency within the set precedes cells that depend on it.
     */
    public List<Cell> topologicalSortAffected(Set<Cell> affectedCells, DependencyLookup lookup) {
        if (affectedCells == null || affectedCells.isEmpty()) {
            return Collections.emptyList();
        }

        Set<CellCoordinate> affectedCoords = new HashSet<>();
        java.util.Map<CellCoordinate, Cell> byCoord = new java.util.HashMap<>();
        for (Cell cell : affectedCells) {
            affectedCoords.add(cell.getCoordinate());
            byCoord.put(cell.getCoordinate(), cell);
        }

        Set<CellCoordinate> visited = new HashSet<>();
        List<Cell> ordered = new ArrayList<>(affectedCells.size());

        for (Cell cell : affectedCells) {
            if (!visited.contains(cell.getCoordinate())) {
                topoVisit(cell.getCoordinate(), affectedCoords, byCoord, lookup, visited, ordered);
            }
        }
        return ordered;
    }

    private boolean findPathToTarget(
            CellCoordinate current,
            CellCoordinate target,
            DependencyLookup lookup,
            Set<CellCoordinate> visited,
            List<CellCoordinate> trail) {
        if (current.equals(target)) {
            trail.add(current);
            return true;
        }
        if (!visited.add(current)) {
            return false;
        }

        trail.add(current);
        for (CellCoordinate next : lookup.dependenciesOf(current)) {
            if (findPathToTarget(next, target, lookup, visited, trail)) {
                return true;
            }
        }
        trail.remove(trail.size() - 1);
        return false;
    }

    private void detectCycleDfs(
            CellCoordinate current,
            DependencyLookup lookup,
            Set<CellCoordinate> permanentlyVisited,
            Set<CellCoordinate> activeStack,
            List<CellCoordinate> path) {
        activeStack.add(current);
        path.add(current);

        for (CellCoordinate next : lookup.dependenciesOf(current)) {
            if (activeStack.contains(next)) {
                int cycleStart = path.indexOf(next);
                List<CellCoordinate> cycle = new ArrayList<>(path.subList(cycleStart, path.size()));
                cycle.add(next);
                throw new CircularDependencyException(
                        "Circular dependency detected: " + formatCycle(cycle));
            }
            if (!permanentlyVisited.contains(next)) {
                detectCycleDfs(next, lookup, permanentlyVisited, activeStack, path);
            }
        }

        path.remove(path.size() - 1);
        activeStack.remove(current);
        permanentlyVisited.add(current);
    }

    private void topoVisit(
            CellCoordinate current,
            Set<CellCoordinate> affectedCoords,
            java.util.Map<CellCoordinate, Cell> byCoord,
            DependencyLookup lookup,
            Set<CellCoordinate> visited,
            List<Cell> ordered) {
        visited.add(current);
        for (CellCoordinate dep : lookup.dependenciesOf(current)) {
            if (affectedCoords.contains(dep) && !visited.contains(dep)) {
                topoVisit(dep, affectedCoords, byCoord, lookup, visited, ordered);
            }
        }
        ordered.add(byCoord.get(current));
    }

    private String formatCycle(List<CellCoordinate> trail) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < trail.size(); i++) {
            if (i > 0) {
                sb.append(" -> ");
            }
            sb.append(trail.get(i));
        }
        return sb.toString();
    }
}
