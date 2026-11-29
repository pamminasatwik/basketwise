package com.basketwise.backend;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.annotation.GetMapping;
import java.util.List;
import java.util.HashSet;

@RestController
public class ComparisonController {

    private final ComparisonService comparisonService;

    public ComparisonController(ComparisonService comparisonService) {
        this.comparisonService = comparisonService;
    }

    @PostMapping("/api/comparisons")
    public ComparisonResult compare(@RequestBody ComparisonRequest request) {
        if (request.twoSmallPacksPaise() <= 0 || request.oneLargePackPaise() <= 0
                || request.deliveryFeePaise() < 0 || request.freeDeliveryThresholdPaise() < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Pack subtotals must be positive and delivery settings cannot be negative.");
        }

        int smallTotal = comparisonService.checkoutTotal(
                request.twoSmallPacksPaise(), request.deliveryFeePaise(),
                request.freeDeliveryThresholdPaise());

        int largeTotal = comparisonService.checkoutTotal(
                request.oneLargePackPaise(), request.deliveryFeePaise(),
                request.freeDeliveryThresholdPaise());

        return new ComparisonResult(smallTotal, largeTotal);
    }

    public record ComparisonRequest(
            int twoSmallPacksPaise,
            int oneLargePackPaise,
            int deliveryFeePaise,
            int freeDeliveryThresholdPaise) {}

    public record ComparisonResult(int twoSmallPacksTotalPaise, int oneLargePackTotalPaise) {}


    @PostMapping("/api/comparisons/product")
    public List<ComparisonService.PackOption> compareProduct(
            @RequestBody ProductRequest request) {
        if (request.productId() == null || request.productId().isBlank()
                || request.quantityGrams() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Provide a product ID and a positive quantity in grams.");
        }

        return comparisonService.compareProduct(
                request.productId(), request.quantityGrams());
    }

    @PostMapping("/api/comparisons/stores")
    public List<ComparisonService.StoreComparison> compareStores(
            @RequestBody ProductRequest request) {
        if (request.productId() == null || request.productId().isBlank()
                || request.quantityGrams() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Provide a product ID and a positive quantity in grams.");
        }

        return comparisonService.compareAcrossStores(
                request.productId(), request.quantityGrams());
    }

    public record ProductRequest(String productId, int quantityGrams) {}

    @GetMapping("/api/comparisons/demo")
    public ComparisonService.PackRecommendation compareDemo() {
        return comparisonService.compareDemoDal();
    }


    @PostMapping("/api/comparisons/basket")
    public List<ComparisonService.BasketResult> compareBasket(
            @RequestBody BasketRequest request) {

        if (request.items() == null || request.items().isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Add at least one basket item.");
        }

        var productIds = new HashSet<String>();
        for (ComparisonService.BasketItem item : request.items()) {
            if (item == null || item.productId() == null || item.productId().isBlank()
                    || item.quantity() <= 0 || !productIds.add(item.productId())) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Provide a product ID and positive quantity. List each product once.");
            }
        }

        return comparisonService.compareBasket(request.items());
    }

    public record BasketRequest(List<ComparisonService.BasketItem> items) {}

}