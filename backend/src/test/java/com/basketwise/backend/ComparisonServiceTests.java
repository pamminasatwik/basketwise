package com.basketwise.backend;

import java.util.List;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ComparisonServiceTests {

    private final ComparisonService service =
            new ComparisonService(new DemoCatalog());

    @Test
    void ranksCompleteBasketsByFinalCostIncludingDelivery() {
        var results = service.compareBasket(List.of(
                new ComparisonService.BasketItem("toor-dal", 1_000),
                new ComparisonService.BasketItem("toned-milk", 1_000)
        ));

        assertEquals(3, results.size());

        var winner = results.getFirst();
        assertEquals("Green Market", winner.storeName());
        assertTrue(winner.canFulfil());
        assertEquals(25_500, winner.totalPaise().intValue());
        assertEquals(0, winner.deliveryPaise().intValue());

        var dal = winner.lines().stream()
                .filter(line -> line.productId().equals("toor-dal"))
                .findFirst()
                .orElseThrow();

        assertEquals(1_000, dal.packSize());
        assertEquals(1, dal.packCount());

        var runnerUp = results.get(1);
        assertEquals("Daily Basket", runnerUp.storeName());
        assertEquals(25_800, runnerUp.totalPaise().intValue());

        var incomplete = results.getLast();
        assertEquals("Corner Store", incomplete.storeName());
        assertFalse(incomplete.canFulfil());
        assertEquals(List.of("toor-dal", "toned-milk"),
                incomplete.unfulfilledProducts());
    }

    @Test
    void combinesDifferentPackSizesWhenStockIsLimited() {
        DemoCatalog limitedCatalog = new DemoCatalog() {
            @Override
            public List<Store> stores() {
                return List.of(new Store("Green Market", 3_500, 25_000, List.of(
                        new Offer("toor-dal", 500, 9_500, 2),
                        new Offer("toor-dal", 1_000, 20_500, 1)
                )));
            }
        };

        var result = new ComparisonService(limitedCatalog)
                .compareBasket(List.of(
                        new ComparisonService.BasketItem("toor-dal", 1_500)))
                .getFirst();

        assertTrue(result.canFulfil());
        assertEquals(List.of(
                new ComparisonService.BasketLine("toor-dal", 500, 1, 9_500),
                new ComparisonService.BasketLine("toor-dal", 1_000, 1, 20_500)
        ), result.lines());
        assertEquals(30_000, result.totalPaise().intValue());
    }
}