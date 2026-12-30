package edu.sst.campusequipmentlending.service;

import edu.sst.campusequipmentlending.exception.InvalidRequestException;
import java.util.List;
import java.util.function.Function;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

final class ServiceChecks {

    private ServiceChecks() {
    }

    static void requirePositive(Long id) {
        if (id == null || id <= 0) {
            throw new InvalidRequestException("ID must be a positive integer");
        }
    }

    static String requireTag(String tag) {
        String trimmed = tag == null ? "" : tag.strip();
        if (trimmed.isEmpty() || trimmed.length() > 40) {
            throw new InvalidRequestException("Tag must be 1 to 40 characters");
        }
        return trimmed;
    }

    /** Runs a paged query sorted by ID. */
    static <T> Page<T> fetchPage(int page, int size, Function<Pageable, Page<T>> query) {
        if (page < 0 || size < 1 || size > 100) {
            throw new InvalidRequestException("Page must be 0 or more and size must be 1 to 100");
        }
        Sort byId = Sort.by("id").ascending();
        Pageable pageable = PageRequest.of(page, size, byId);
        // JPA cannot skip more than Integer.MAX_VALUE rows; such a page is simply empty.
        if (pageable.getOffset() > Integer.MAX_VALUE) {
            long total = query.apply(PageRequest.of(0, 1, byId)).getTotalElements();
            return new PageImpl<>(List.of(), pageable, total);
        }
        return query.apply(pageable);
    }
}
