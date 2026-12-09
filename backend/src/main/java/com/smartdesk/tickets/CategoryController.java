package com.smartdesk.tickets;

import com.smartdesk.tickets.TicketDtos.CategoryDto;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/categories")
public class CategoryController {

    private final CategoryRepository categories;

    public CategoryController(CategoryRepository categories) {
        this.categories = categories;
    }

    @GetMapping
    public List<CategoryDto> listActive() {
        return categories.findByActiveTrueOrderByNameAsc().stream().map(CategoryDto::from).toList();
    }
}
