package com.ekyc.contracts.api;

/**
 * Pagination metadata for a list endpoint.
 *
 * <p>Accompanies a list payload inside {@link ApiResponse}. It carries the page the client
 * asked for, the page size that was applied, and the total number of matching records so the
 * client can compute the page count without walking every page.
 *
 * @param page  the zero-based page index that was served
 * @param size  the page size that was applied
 * @param total the total number of records matching the query, across all pages
 */
public record PageMeta(int page, int size, long total) {

    /**
     * The number of pages the query spans.
     *
     * <p>Rounds up, because a query with 1 record and a page size of 20 still occupies one
     * page. Returns 0 for an empty result — an empty list has no pages, but it does have one
     * page if you count the one you asked for.
     */
    public int totalPages() {
        if (total <= 0) {
            return 0;
        }
        return (int) ((total + size - 1) / size);
    }

    /** Whether a further page exists after this one. */
    public boolean hasNext() {
        return page + 1 < totalPages();
    }
}
