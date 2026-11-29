package com.basketwise.backend;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CatalogController {

    private final DemoCatalog catalog;

    public CatalogController(DemoCatalog catalog) {
        this.catalog = catalog;
    }

    @GetMapping("/api/products")
    public List<DemoCatalog.Product> products() {
        return catalog.products();
    }
}