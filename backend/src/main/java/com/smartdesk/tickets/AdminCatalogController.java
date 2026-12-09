package com.smartdesk.tickets;

import com.smartdesk.common.api.ApiException;
import com.smartdesk.tickets.TicketDtos.CategoryDto;
import com.smartdesk.tickets.TicketDtos.CategoryRequest;
import com.smartdesk.tickets.TicketDtos.SlaPolicyDto;
import com.smartdesk.tickets.TicketDtos.SlaUpdateRequest;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminCatalogController {

    private final CategoryRepository categories;
    private final SlaPolicyRepository slaPolicies;

    public AdminCatalogController(CategoryRepository categories, SlaPolicyRepository slaPolicies) {
        this.categories = categories;
        this.slaPolicies = slaPolicies;
    }

    @GetMapping("/categories")
    public List<CategoryDto> listCategories() {
        return categories.findAll().stream()
                .sorted(java.util.Comparator.comparing(Category::getName))
                .map(CategoryDto::from)
                .toList();
    }

    @PostMapping("/categories")
    @Transactional
    public CategoryDto createCategory(@Valid @RequestBody CategoryRequest request) {
        String name = request.name().trim();
        if (categories.findByNameIgnoreCase(name).isPresent()) {
            throw ApiException.conflict("Já existe uma categoria com este nome");
        }
        Category category = new Category();
        category.setName(name);
        category.setDescription(request.description());
        category.setActive(request.active() == null || request.active());
        return CategoryDto.from(categories.save(category));
    }

    @PatchMapping("/categories/{id}")
    @Transactional
    public CategoryDto updateCategory(@PathVariable UUID id, @Valid @RequestBody CategoryRequest request) {
        Category category = categories.findById(id)
                .orElseThrow(() -> ApiException.notFound("Categoria não encontrada"));
        String name = request.name().trim();
        categories.findByNameIgnoreCase(name)
                .filter(other -> !other.getId().equals(id))
                .ifPresent(other -> {
                    throw ApiException.conflict("Já existe uma categoria com este nome");
                });
        category.setName(name);
        category.setDescription(request.description());
        if (request.active() != null) {
            category.setActive(request.active());
        }
        return CategoryDto.from(category);
    }

    @GetMapping("/sla")
    public List<SlaPolicyDto> listSla() {
        return slaPolicies.findAll().stream()
                .sorted(java.util.Comparator.comparing(SlaPolicy::getPriority))
                .map(SlaPolicyDto::from)
                .toList();
    }

    @PatchMapping("/sla/{priority}")
    @Transactional
    public SlaPolicyDto updateSla(@PathVariable TicketPriority priority,
                                  @Valid @RequestBody SlaUpdateRequest request) {
        SlaPolicy policy = slaPolicies.findByPriorityAndActiveTrue(priority)
                .orElseThrow(() -> ApiException.notFound("Política de SLA não encontrada"));
        policy.setResolutionHours(request.resolutionHours());
        policy.setUpdatedAt(java.time.Instant.now());
        return SlaPolicyDto.from(policy);
    }
}
