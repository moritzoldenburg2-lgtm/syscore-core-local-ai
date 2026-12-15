package de.mts.syscore.core.manual;

import java.util.List;
import java.util.Objects;

/**
 * A manual chapter contributed by the core mod or an add-on.
 *
 * @param chapterId chapter identifier inside its namespace
 * @param namespace contributing namespace, e.g. {@code syscore} or an add-on id
 * @param sortOrder sorting weight, smaller values come first
 * @param title     localized chapter title
 * @param category  localized category grouping
 * @param pages     pages of this chapter
 */
public record ManualChapter(String chapterId,
                            String namespace,
                            int sortOrder,
                            String title,
                            String category,
                            List<ManualPage> pages) {

    /** Fallback namespace used when a JSON chapter omits it. */
    public static final String DEFAULT_NAMESPACE = "syscore";

    /** Fallback category used when a JSON chapter omits it. */
    public static final String DEFAULT_CATEGORY = "general";

    public ManualChapter {
        if (chapterId == null || chapterId.isBlank()) {
            throw new IllegalArgumentException("chapterId must not be blank");
        }
        chapterId = chapterId.trim();
        namespace = (namespace == null || namespace.isBlank()) ? DEFAULT_NAMESPACE : namespace.trim();
        title = title == null ? "" : title;
        category = (category == null || category.isBlank()) ? DEFAULT_CATEGORY : category.trim();
        pages = pages == null ? List.of() : List.copyOf(pages);
    }

    /**
     * @return the namespace qualified chapter id, e.g. {@code syscore:intro}
     */
    public String qualifiedId() {
        return namespace + ":" + chapterId;
    }

    /**
     * @return number of pages in this chapter
     */
    public int pageCount() {
        return pages.size();
    }

    /**
     * @return {@code true} if this chapter has no pages
     */
    public boolean isEmpty() {
        return pages.isEmpty();
    }

    @Override
    public List<ManualPage> pages() {
        return pages;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof ManualChapter)) {
            return false;
        }
        ManualChapter that = (ManualChapter) other;
        return sortOrder == that.sortOrder
                && chapterId.equals(that.chapterId)
                && namespace.equals(that.namespace)
                && title.equals(that.title)
                && category.equals(that.category)
                && pages.equals(that.pages);
    }

    @Override
    public int hashCode() {
        return Objects.hash(chapterId, namespace, sortOrder, title, category, pages);
    }
}
