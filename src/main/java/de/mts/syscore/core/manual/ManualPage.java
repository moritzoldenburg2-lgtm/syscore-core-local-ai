package de.mts.syscore.core.manual;

import java.util.Optional;

/**
 * A single page of the in game manual.
 *
 * @param title      page title, never {@code null}
 * @param body       page body text, never {@code null}
 * @param iconItemId optional icon shown next to the title
 * @param recipeId   optional recipe the page links to
 */
public record ManualPage(String title, String body, Optional<String> iconItemId, Optional<String> recipeId) {

    public ManualPage {
        title = title == null ? "" : title;
        body = body == null ? "" : body;
        iconItemId = iconItemId == null ? Optional.empty() : iconItemId;
        recipeId = recipeId == null ? Optional.empty() : recipeId;
    }

    /**
     * @param title page title
     * @param body  page body
     * @return a page without icon and recipe
     */
    public static ManualPage of(String title, String body) {
        return new ManualPage(title, body, Optional.empty(), Optional.empty());
    }

    /**
     * @param title    page title
     * @param body     page body
     * @param iconItem optional icon item id
     * @return a page with icon
     */
    public static ManualPage of(String title, String body, String iconItem) {
        return new ManualPage(title, body, Optional.ofNullable(iconItem), Optional.empty());
    }

    /**
     * @return {@code true} if this page links to a recipe
     */
    public boolean hasRecipe() {
        return recipeId.isPresent();
    }

    /**
     * @return {@code true} if this page defines an icon
     */
    public boolean hasIcon() {
        return iconItemId.isPresent();
    }
}
