package com.ecommerce.product.services;

import com.ecommerce.product.exceptions.InvalidQueryException;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

/** Builds a safe Pageable from raw query parameters: bounded size and a whitelist of sortable fields. */
public final class PageRequests {

    public static final int MAX_PAGE_SIZE = 100;
    public static final List<String> SORTABLE_FIELDS = List.of("id", "title", "price");

    private PageRequests() {
    }

    /** @param sort "field" or "field,asc|desc", may be null */
    public static Pageable of(int page, int size, String sort) {
        if (page < 0) {
            throw new InvalidQueryException("page must be 0 or greater");
        }
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new InvalidQueryException("size must be between 1 and " + MAX_PAGE_SIZE);
        }
        if (sort == null || sort.isBlank()) {
            return PageRequest.of(page, size);
        }
        String[] parts = sort.split(",");
        String field = parts[0].trim();
        if (!SORTABLE_FIELDS.contains(field)) {
            throw new InvalidQueryException("Cannot sort by '" + field + "'. Allowed: " + SORTABLE_FIELDS);
        }
        Sort.Direction direction = Sort.Direction.ASC;
        if (parts.length > 1) {
            direction = Sort.Direction.fromOptionalString(parts[1].trim())
                    .orElseThrow(() -> new InvalidQueryException("sort direction must be asc or desc"));
        }
        return PageRequest.of(page, size, Sort.by(direction, field));
    }
}
