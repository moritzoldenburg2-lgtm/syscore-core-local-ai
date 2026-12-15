package de.mts.syscore.core.api;

import java.util.Optional;

/**
 * Combined telemetry and control surface of a configurable machine.
 */
public interface MachineControlEndpoint extends ControlEndpoint, TelemetryNode {

    /**
     * Returns the recipe currently assigned to this machine.
     *
     * @return the recipe id, or empty if no recipe is assigned
     */
    Optional<String> getAssignedRecipeId();

    /**
     * Assigns a recipe to this machine.
     *
     * @param recipeId recipe to assign, must not be {@code null}
     * @return {@code true} if the recipe is known and the assignment succeeded
     */
    boolean assignRecipe(String recipeId);

    /**
     * Replaces the active process modifier.
     *
     * @param modifier new modifier, must not be {@code null}
     */
    void setProcessModifier(ProcessModifier modifier);

    /**
     * Returns the active process modifier, never {@code null}.
     *
     * @return active modifier
     */
    ProcessModifier getProcessModifier();
}
