package com.ecommerce.product.controllers;

import com.ecommerce.product.dtos.PageResponseDto;
import com.ecommerce.product.dtos.ProductResponseDto;
import com.ecommerce.product.exceptions.InvalidQueryException;
import com.ecommerce.product.search.ProductSearchCriteria;
import com.ecommerce.product.search.ProductReindexService;
import com.ecommerce.product.search.ProductSearchService;
import com.ecommerce.product.services.PageRequests;
import org.springframework.http.ResponseEntity;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/products/search")
public class ProductSearchController {

    private final ProductSearchService searchService;
    private final ProductReindexService reindexService;

    public ProductSearchController(ProductSearchService searchService, ProductReindexService reindexService) {
        this.searchService = searchService;
        this.reindexService = reindexService;
    }

    /** GET /products/search?q=bag&category=bags&minPrice=10&maxPrice=200&page=0&size=20&sort=price,asc */
    @GetMapping
    public ResponseEntity<PageResponseDto<ProductResponseDto>> search(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) Double minPrice,
            @RequestParam(required = false) Double maxPrice,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String sort) {
        if (minPrice != null && maxPrice != null && minPrice > maxPrice) {
            throw new InvalidQueryException("minPrice must not be greater than maxPrice");
        }
        var results = searchService.search(new ProductSearchCriteria(q, category, minPrice, maxPrice),
                PageRequests.of(page, size, sort));
        return ResponseEntity.ok(PageResponseDto.from(results, ProductResponseDto::from));
    }

    /** Rebuilds the Elasticsearch index from MySQL. Needs the ADMIN or SERVICE role (it is a write under /products). */
    @PostMapping("/reindex")
    public ResponseEntity<Map<String, Integer>> reindex() {
        return ResponseEntity.ok(Map.of("processed", reindexService.reindexAll()));
    }
}
