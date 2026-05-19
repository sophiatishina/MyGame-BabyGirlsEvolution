package ee.taltech.examplegame.server.game.pathfinding;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;

public class AStarPathfinder {
    private final int cellSize;
    private final Walkability walkability;
    private final int columns;
    private final int rows;

    public AStarPathfinder(int arenaWidth, int arenaHeight, int cellSize, Walkability walkability) {
        this.cellSize = cellSize;
        this.walkability = walkability;
        this.columns = Math.max(1, (int) Math.ceil((double) arenaWidth / cellSize));
        this.rows = Math.max(1, (int) Math.ceil((double) arenaHeight / cellSize));
    }

    public List<GridPoint> findPath(float startX, float startY, float targetX, float targetY) {
        GridPoint start = nearestWalkable(toGridPoint(startX, startY));
        GridPoint target = nearestWalkable(toGridPoint(targetX, targetY));

        if (start == null || target == null) {
            return List.of();
        }

        PriorityQueue<Node> openSet = new PriorityQueue<>();
        Map<GridPoint, Node> nodes = new HashMap<>();
        Set<GridPoint> closedSet = new HashSet<>();

        Node startNode = new Node(start, null, 0, heuristic(start, target));
        openSet.add(startNode);
        nodes.put(start, startNode);

        while (!openSet.isEmpty()) {
            Node current = openSet.poll();

            if (closedSet.contains(current.point)) {
                continue;
            }

            if (current.point.equals(target)) {
                return reconstructPath(current);
            }

            closedSet.add(current.point);

            for (GridPoint neighbor : neighbors(current.point)) {
                if (closedSet.contains(neighbor) || !isWalkable(neighbor)) {
                    continue;
                }

                float tentativeG = current.gCost + 1;
                Node knownNeighbor = nodes.get(neighbor);

                if (knownNeighbor == null || tentativeG < knownNeighbor.gCost) {
                    Node next = new Node(neighbor, current, tentativeG, heuristic(neighbor, target));
                    nodes.put(neighbor, next);
                    openSet.add(next);
                }
            }
        }

        return List.of();
    }

    private List<GridPoint> reconstructPath(Node targetNode) {
        List<GridPoint> path = new ArrayList<>();
        Node current = targetNode;

        while (current != null) {
            path.add(current.point);
            current = current.parent;
        }

        Collections.reverse(path);
        return path;
    }

    private GridPoint nearestWalkable(GridPoint point) {
        if (isWalkable(point)) {
            return point;
        }

        int maxRadius = Math.max(columns, rows);
        for (int radius = 1; radius <= maxRadius; radius++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dy = -radius; dy <= radius; dy++) {
                    if (Math.abs(dx) != radius && Math.abs(dy) != radius) {
                        continue;
                    }

                    GridPoint candidate = new GridPoint(point.column + dx, point.row + dy);
                    if (isInsideGrid(candidate) && isWalkable(candidate)) {
                        return candidate;
                    }
                }
            }
        }

        return null;
    }

    private List<GridPoint> neighbors(GridPoint point) {
        return List.of(
                new GridPoint(point.column + 1, point.row),
                new GridPoint(point.column - 1, point.row),
                new GridPoint(point.column, point.row + 1),
                new GridPoint(point.column, point.row - 1)
        );
    }

    private GridPoint toGridPoint(float x, float y) {
        int column = Math.max(0, Math.min((int) (x / cellSize), columns - 1));
        int row = Math.max(0, Math.min((int) (y / cellSize), rows - 1));
        return new GridPoint(column, row);
    }

    private boolean isWalkable(GridPoint point) {
        return isInsideGrid(point) && walkability.isWalkable(point.worldX(cellSize), point.worldY(cellSize));
    }

    private boolean isInsideGrid(GridPoint point) {
        return point.column >= 0 && point.column < columns && point.row >= 0 && point.row < rows;
    }

    private float heuristic(GridPoint current, GridPoint target) {
        return Math.abs(current.column - target.column) + Math.abs(current.row - target.row);
    }

    public interface Walkability {
        boolean isWalkable(float x, float y);
    }

    public record GridPoint(int column, int row) {
        public float worldX(int cellSize) {
            return column * cellSize + cellSize * 0.5f;
        }

        public float worldY(int cellSize) {
            return row * cellSize + cellSize * 0.5f;
        }
    }

    private static class Node implements Comparable<Node> {
        private final GridPoint point;
        private final Node parent;
        private final float gCost;
        private final float hCost;

        private Node(GridPoint point, Node parent, float gCost, float hCost) {
            this.point = point;
            this.parent = parent;
            this.gCost = gCost;
            this.hCost = hCost;
        }

        private float fCost() {
            return gCost + hCost;
        }

        @Override
        public int compareTo(Node other) {
            int fCostComparison = Float.compare(fCost(), other.fCost());
            if (fCostComparison != 0) {
                return fCostComparison;
            }
            return Float.compare(hCost, other.hCost);
        }
    }
}
