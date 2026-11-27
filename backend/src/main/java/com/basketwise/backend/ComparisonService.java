package com.basketwise.backend;

import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class ComparisonService {

    public int checkoutTotal(int subtotalPaise, int deliveryFeePaise,
                             int freeDeliveryThresholdPaise) {
        if (subtotalPaise >= freeDeliveryThresholdPaise) {
            return subtotalPaise;
        }

        return subtotalPaise + deliveryFeePaise;
    }

    public PackRecommendation compareDemoDal() {
        int deliveryFeePaise = 3_500;
        int freeDeliveryThresholdPaise = 20_000;

        int smallPacksTotal = checkoutTotal(
                2 * 9_500, deliveryFeePaise, freeDeliveryThresholdPaise);
        int largePackTotal = checkoutTotal(
                20_500, deliveryFeePaise, freeDeliveryThresholdPaise);

        String recommendedPack = largePackTotal <= smallPacksTotal
                ? "One 1 kg pack"
                : "Two 500 g packs";

        return new PackRecommendation(
                recommendedPack,
                smallPacksTotal,
                largePackTotal,
                Math.abs(smallPacksTotal - largePackTotal));
    }

    public record PackRecommendation(
            String recommendedPack,
            int twoSmallPacksTotalPaise,
            int oneLargePackTotalPaise,
            int savingsPaise) {}


    private final DemoCatalog catalog;

    public ComparisonService(DemoCatalog catalog) {
        this.catalog = catalog;
    }

    public List<PackOption> compareProduct(String productId, int quantityGrams) {
        List<PackOption> options = new java.util.ArrayList<>();

        for (DemoCatalog.Offer offer : catalog.offersFor(productId)) {
            if (quantityGrams % offer.packGrams() != 0) {
                continue;
            }

            int packs = quantityGrams / offer.packGrams();
            if (packs > offer.stockPacks()) {
                continue;
            }

            int subtotal = packs * offer.pricePaise();
            int total = checkoutTotal(subtotal, 3_500, 20_000);
            options.add(new PackOption(offer.packGrams(), packs, subtotal,
                    total - subtotal, total));
        }

        options.sort(java.util.Comparator.comparingInt(PackOption::totalPaise));
        return options;
    }

    public record PackOption(
            int packGrams, int packCount, int subtotalPaise,
            int deliveryPaise, int totalPaise) {}
}