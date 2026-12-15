package de.mts.syscore.core.crafting;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Core logic of the extended 3x3 workbench.
 * <p>
 * The workbench owns a persistent crafting grid and plans ingredient pulls from the grid plus
 * all adjacent inventories. Everything is pure Java so the behaviour can be unit tested without
 * a running world.
 */
public class ExtendedWorkbenchLogic {

    /** Number of grid columns. */
    public static final int GRID_WIDTH = 3;

    /** Number of grid rows. */
    public static final int GRID_HEIGHT = 3;

    /** Total number of grid slots. */
    public static final int GRID_SIZE = GRID_WIDTH * GRID_HEIGHT;

    private final String[] grid = new String[GRID_SIZE];

    /**
     * @param slot slot index in range {@code [0, GRID_SIZE)}
     * @return the item id of the slot or {@code null} when empty
     */
    public String getItem(int slot) {
        validateSlot(slot);
        return grid[slot];
    }

    /**
     * Places an item into a slot. A {@code null} or blank id clears the slot.
     *
     * @param slot   slot index
     * @param itemId item id to place
     */
    public void setItem(int slot, String itemId) {
        validateSlot(slot);
        grid[slot] = (itemId == null || itemId.isBlank()) ? null : itemId.trim();
    }

    /**
     * @param slot slot index
     */
    public void clearSlot(int slot) {
        validateSlot(slot);
        grid[slot] = null;
    }

    /** Clears all grid slots. */
    public void clearGrid() {
        Arrays.fill(grid, null);
    }

    /**
     * @return a copy of the current grid contents
     */
    public String[] snapshotGrid() {
        return grid.clone();
    }

    /**
     * Alias for {@link #snapshotGrid()}.
     *
     * @return a copy of the current 3x3 grid contents
     */
    public String[] getGrid() {
        return grid.clone();
    }

    /**
     * @return item id to amount currently placed in the grid
     */
    public Map<String, Integer> gridCounts() {
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (String itemId : grid) {
            if (itemId != null) {
                counts.merge(itemId, 1, Integer::sum);
            }
        }
        return counts;
    }

    /**
     * @param itemId item id
     * @return how many times the item is currently placed in the grid
     */
    public int countInGrid(String itemId) {
        if (itemId == null) {
            return 0;
        }
        int count = 0;
        for (String current : grid) {
            if (current != null && current.equals(itemId.trim())) {
                count++;
            }
        }
        return count;
    }

    /**
     * Computes which ingredients have to be pulled from the adjacent inventories.
     * <p>
     * The plan is deterministic (sorted by item id) and never pulls more than the available
     * amount of an ingredient.
     *
     * @param recipeRequirements   required amount per ingredient
     * @param gridCounts           amounts already placed in the grid
     * @param adjacentInventories  neighbouring item inventories, may be {@code null}
     * @return item id to amount that should be pulled, never {@code null}
     */
    public Map<String, Integer> computePullPlan(Map<String, Integer> recipeRequirements,
                                                Map<String, Integer> gridCounts,
                                                List<Map<String, Integer>> adjacentInventories) {
        Map<String, Integer> plan = new TreeMap<>();
        if (recipeRequirements == null || recipeRequirements.isEmpty()) {
            return plan;
        }

        Map<String, Integer> available = new HashMap<>();
        if (adjacentInventories != null) {
            for (Map<String, Integer> inventory : adjacentInventories) {
                if (inventory == null) {
                    continue;
                }
                for (Map.Entry<String, Integer> entry : inventory.entrySet()) {
                    if (entry.getKey() == null || entry.getValue() == null || entry.getValue() <= 0) {
                        continue;
                    }
                    available.merge(entry.getKey(), entry.getValue(), Integer::sum);
                }
            }
        }

        Map<String, Integer> normalizedRequirements = new TreeMap<>();
        for (Map.Entry<String, Integer> entry : recipeRequirements.entrySet()) {
            String itemId = entry.getKey();
            Integer required = entry.getValue();
            if (itemId == null || itemId.isBlank() || required == null || required <= 0) {
                continue;
            }
            normalizedRequirements.merge(itemId.trim(), required, Integer::sum);
        }

        for (Map.Entry<String, Integer> entry : normalizedRequirements.entrySet()) {
            String itemId = entry.getKey();
            int required = entry.getValue();
            int present = gridCounts == null ? 0 : Math.max(0, nullToZero(gridCounts.get(itemId)));
            int deficit = required - present;
            if (deficit <= 0) {
                continue;
            }
            int pull = Math.min(deficit, available.getOrDefault(itemId, 0));
            if (pull > 0) {
                plan.put(itemId, pull);
            }
        }
        return plan;
    }

    /**
     * @param recipeRequirements  required amount per ingredient
     * @param adjacentInventories neighbouring item inventories
     * @return {@code true} if grid plus adjacent inventories can satisfy the recipe
     */
    public boolean canCraft(Map<String, Integer> recipeRequirements, List<Map<String, Integer>> adjacentInventories) {
        if (recipeRequirements == null || recipeRequirements.isEmpty()) {
            return false;
        }
        Map<String, Integer> plan = computePullPlan(recipeRequirements, gridCounts(), adjacentInventories);
        for (Map.Entry<String, Integer> entry : recipeRequirements.entrySet()) {
            String itemId = entry.getKey();
            Integer required = entry.getValue();
            if (itemId == null || required == null || required <= 0) {
                continue;
            }
            int present = countInGrid(itemId);
            int planned = plan.getOrDefault(itemId, 0);
            if (present + planned < required) {
                return false;
            }
        }
        return true;
    }

    /**
     * Executes a pull plan: moves items from the adjacent inventories into free grid slots.
     * <p>
     * The adjacent inventories are mutated in place.
     *
     * @param pullPlan            plan produced by {@link #computePullPlan}
     * @param adjacentInventories neighbouring item inventories
     * @return number of items that were moved into the grid
     */
    public int applyPullPlan(Map<String, Integer> pullPlan, List<Map<String, Integer>> adjacentInventories) {
        if (pullPlan == null || pullPlan.isEmpty() || adjacentInventories == null) {
            return 0;
        }
        Map<String, Integer> orderedPlan = new TreeMap<>();
        for (Map.Entry<String, Integer> entry : pullPlan.entrySet()) {
            if (entry.getKey() != null && !entry.getKey().isBlank() && nullToZero(entry.getValue()) > 0) {
                orderedPlan.merge(entry.getKey().trim(), entry.getValue(), Integer::sum);
            }
        }
        int moved = 0;
        for (Map.Entry<String, Integer> entry : orderedPlan.entrySet()) {
            String itemId = entry.getKey();
            int wanted = nullToZero(entry.getValue());
            if (itemId == null || wanted <= 0) {
                continue;
            }
            for (Map<String, Integer> inventory : adjacentInventories) {
                if (wanted <= 0) {
                    break;
                }
                if (inventory == null) {
                    continue;
                }
                while (wanted > 0) {
                    int available = nullToZero(inventory.get(itemId));
                    if (available <= 0) {
                        break;
                    }
                    int slot = firstFreeSlot();
                    if (slot < 0) {
                        return moved;
                    }
                    inventory.put(itemId, available - 1);
                    grid[slot] = itemId;
                    wanted--;
                    moved++;
                }
            }
        }
        return moved;
    }

    /**
     * @return index of the first empty slot or {@code -1} when the grid is full
     */
    public int firstFreeSlot() {
        for (int slot = 0; slot < GRID_SIZE; slot++) {
            if (grid[slot] == null) {
                return slot;
            }
        }
        return -1;
    }

    /**
     * @return number of currently occupied grid slots
     */
    public int occupiedSlots() {
        int occupied = 0;
        for (String itemId : grid) {
            if (itemId != null) {
                occupied++;
            }
        }
        return occupied;
    }

    /**
     * @return {@code true} if no grid slot is occupied
     */
    public boolean isGridEmpty() {
        return occupiedSlots() == 0;
    }

    /**
     * @return {@code true} if all 9 grid slots are occupied
     */
    public boolean isGridFull() {
        return firstFreeSlot() == -1;
    }

    /**
     * @return all inventories that currently hold at least one item
     */
    public static List<Map<String, Integer>> nonEmpty(Collection<Map<String, Integer>> inventories) {
        List<Map<String, Integer>> result = new ArrayList<>();
        if (inventories == null) {
            return result;
        }
        for (Map<String, Integer> inventory : inventories) {
            if (inventory != null && !inventory.isEmpty()) {
                result.add(inventory);
            }
        }
        return Collections.unmodifiableList(result);
    }

    private static void validateSlot(int slot) {
        if (slot < 0 || slot >= GRID_SIZE) {
            throw new IndexOutOfBoundsException("Slot " + slot + " is outside the 3x3 grid");
        }
    }

    private static int nullToZero(Integer value) {
        return value == null ? 0 : value;
    }
}
