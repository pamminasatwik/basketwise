package com.basketwise.backend;

import org.springframework.stereotype.Service;
import java.util.List;
import java.util.ArrayList;
import java.util.Comparator;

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
        DemoCatalog.Store firstStore = catalog.stores().getFirst();
        return packOptions(firstStore, productId, quantityGrams);
    }

    public record PackOption(
            int packGrams, int packCount, int subtotalPaise,
            int deliveryPaise, int totalPaise) {}



    public List<StoreComparison> compareAcrossStores(String productId, int quantityGrams) {
        List<StoreComparison> results = new ArrayList<>();

        for (DemoCatalog.Store store : catalog.stores()) {
            List<PackOption> options = packOptions(store, productId, quantityGrams);
            PackOption bestOption = options.isEmpty() ? null : options.getFirst();

            results.add(new StoreComparison(
                    store.name(), bestOption != null, bestOption));
        }

        results.sort(Comparator.comparing(
                result -> result.bestOption() == null
                        ? null
                        : result.bestOption().totalPaise(),
                Comparator.nullsLast(Comparator.naturalOrder())));

        return results;
    }

    private List<PackOption> packOptions(
            DemoCatalog.Store store, String productId, int quantityGrams) {
        List<PackOption> options = new ArrayList<>();

        for (DemoCatalog.Offer offer : store.offers()) {
            if (!offer.productId().equals(productId)
                    || quantityGrams % offer.packGrams() != 0) {
                continue;
            }

            int packs = quantityGrams / offer.packGrams();
            if (packs > offer.stockPacks()) {
                continue;
            }

            int subtotal = packs * offer.pricePaise();
            int total = checkoutTotal(
                    subtotal, store.deliveryFeePaise(), store.freeDeliveryThresholdPaise());

            options.add(new PackOption(
                    offer.packGrams(), packs, subtotal, total - subtotal, total));
        }

        options.sort(Comparator.comparingInt(PackOption::totalPaise));
        return options;
    }

    public record StoreComparison(
            String storeName, boolean canFulfil, PackOption bestOption) {}


}