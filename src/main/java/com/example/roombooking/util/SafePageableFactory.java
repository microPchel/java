package com.example.roombooking.util;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.LinkedHashSet;
import java.util.Set;

public final class SafePageableFactory {
    private SafePageableFactory() {
    }

    public static Pageable create(Pageable requested, Set<String> allowedFields, String defaultField) {
        int page = Math.max(0, requested.getPageNumber());
        int size = Math.min(Math.max(1, requested.getPageSize()), 100);
        Sort safeSort = toSafeSort(requested.getSort(), allowedFields, defaultField);
        return PageRequest.of(page, size, safeSort);
    }

    private static Sort toSafeSort(Sort requested, Set<String> allowedFields, String defaultField) {
        Set<Sort.Order> orders = new LinkedHashSet<>();
        for (Sort.Order order : requested) {
            if (allowedFields.contains(order.getProperty())) {
                orders.add(new Sort.Order(order.getDirection(), order.getProperty()));
            }
        }
        if (orders.isEmpty()) {
            orders.add(Sort.Order.asc(defaultField));
        }
        return Sort.by(orders.stream().toList());
    }
}
