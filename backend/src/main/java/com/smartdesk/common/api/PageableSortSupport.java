package com.smartdesk.common.api;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

public final class PageableSortSupport {

    private PageableSortSupport() {
    }

    /**
     * Mantém apenas critérios de ordenação permitidos e aplica um padrão quando nada sobra.
     * Evita que parâmetros arbitrários do cliente cheguem ao banco.
     */
    public static Pageable sanitize(Pageable pageable, String defaultProperty, String... allowedProperties) {
        Set<String> allowed = Arrays.stream(allowedProperties).collect(Collectors.toSet());
        Sort sort = Sort.by(pageable.getSort().stream()
                .filter(order -> allowed.contains(order.getProperty()))
                .toList());
        if (sort.isUnsorted()) {
            sort = Sort.by(Sort.Direction.DESC, defaultProperty);
        }
        return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), sort);
    }
}
