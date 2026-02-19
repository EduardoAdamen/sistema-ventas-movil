package com.eduardo.ecommerce.controller;

import com.eduardo.ecommerce.model.dto.GlobalSearchResultDto;
import com.eduardo.ecommerce.service.ISearchService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/search")
@PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ORDER_MANAGER', 'PRODUCT_MANAGER')")
public class SearchController {

    private final ISearchService searchService;

    public SearchController(ISearchService searchService) {
        this.searchService = searchService;
    }

    @GetMapping
    public ResponseEntity<List<GlobalSearchResultDto>> globalSearch(@RequestParam("query") String query) {
        List<GlobalSearchResultDto> results = searchService.search(query);
        return ResponseEntity.ok(results);
    }
}
