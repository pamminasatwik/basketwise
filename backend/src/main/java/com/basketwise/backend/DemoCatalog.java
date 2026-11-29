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

    public List<Store> stores() {
        List<Offer> greenMarketOffers = new java.util.ArrayList<>(OFFERS);
        greenMarketOffers.add(new Offer("toned-milk", 1_000, 5_000, 4));

        return List.of(
                new Store("Green Market", 3_500, 25_000, greenMarketOffers),
                new Store("Daily Basket", 2_000, 25_000, List.of(
                        new Offer("toor-dal", 500, 9_300, 4),
                        new Offer("toned-milk", 1_000, 5_200, 4)
                )),
                new Store("Corner Store", 3_000, 30_000, List.of(
                        new Offer("toor-dal", 500, 8_000, 1)
                ))
        );
    }

    public record Store(
            String name,
            int deliveryFeePaise,
            int freeDeliveryThresholdPaise,
            List<Offer> offers) {}


    public List<Product> products() {
        return List.of(
                new Product("toor-dal", "Toor dal", "g"),
                new Product("toned-milk", "Toned milk", "mL")
        );
    }

    public record Product(String id, String name, String unit) {}


}