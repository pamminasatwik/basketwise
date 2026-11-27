package com.basketwise.backend;

import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class DemoCatalog {

    private static final List<Offer> OFFERS = List.of(
            new Offer("toor-dal", 500, 9_500, 4),
            new Offer("toor-dal", 1_000, 20_500, 2)
    );

    public List<Offer> offersFor(String productId) {
        return OFFERS.stream()
                .filter(offer -> offer.productId().equals(productId))
                .toList();
    }

    public record Offer(
            String productId, int packGrams, int pricePaise, int stockPacks) {}
}