package com.basketwise.backend;

import org.springframework.stereotype.Service;
import java.util.List;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.*;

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


    public List<BasketResult> compareBasket(List<BasketItem> items) {
        List<BasketResult> results = new ArrayList<>();

        for (DemoCatalog.Store store : catalog.stores()) {
            List<List<BasketLine>> baskets = new ArrayList<>();
            baskets.add(List.of());
            List<String> unfulfilled = new ArrayList<>();

            for (BasketItem item : items) {
                List<List<BasketLine>> choices = basketPackChoices(store, item);

                if (choices.isEmpty()) {
                    unfulfilled.add(item.productId());
                    continue;
                }

                List<List<BasketLine>> expanded = new ArrayList<>();
                for (List<BasketLine> basket : baskets) {
                    for (List<BasketLine> choice : choices) {
                        List<BasketLine> lines = new ArrayList<>(basket);
                        lines.addAll(choice);
                        expanded.add(lines);
                    }
                }
                baskets = expanded;
            }

            if (!unfulfilled.isEmpty()) {
                results.add(new BasketResult(
                        store.name(), false, List.of(), unfulfilled,
                        null, null, null));
                continue;
            }

            BasketResult best = null;
            for (List<BasketLine> lines : baskets) {
                int subtotal = lines.stream().mapToInt(BasketLine::subtotalPaise).sum();
                int total = checkoutTotal(
                        subtotal, store.deliveryFeePaise(), store.freeDeliveryThresholdPaise());

                if (best == null || total < best.totalPaise()) {
                    best = new BasketResult(
                            store.name(), true, lines, List.of(),
                            subtotal, total - subtotal, total);
                }
            }
            results.add(best);
        }

        results.sort(Comparator.comparing(
                BasketResult::totalPaise,
                Comparator.nullsLast(Comparator.naturalOrder())));
        return results;
    }

    public record BasketItem(String productId, int quantity) {}

    public record BasketLine(
            String productId, int packSize, int packCount, int subtotalPaise) {}

    public record BasketResult(
            String storeName, boolean canFulfil, List<BasketLine> lines,
            List<String> unfulfilledProducts, Integer subtotalPaise,
            Integer deliveryPaise, Integer totalPaise) {}


    private List<List<BasketLine>> basketPackChoices(
            DemoCatalog.Store store, BasketItem item) {
        List<DemoCatalog.Offer> offers = store.offers().stream()
                .filter(offer -> offer.productId().equals(item.productId()))
                .toList();

        List<List<BasketLine>> choices = new ArrayList<>();
        collectPackChoices(offers, 0, item.quantity(), new ArrayList<>(), choices);
        return choices;
    }

    private void collectPackChoices(
            List<DemoCatalog.Offer> offers,
            int offerIndex,
            int remainingQuantity,
            List<BasketLine> selected,
            List<List<BasketLine>> choices) {
        if (remainingQuantity == 0) {
            choices.add(List.copyOf(selected));
            return;
        }

        if (offerIndex == offers.size()) {
            return;
        }

        DemoCatalog.Offer offer = offers.get(offerIndex);
        int maxPacks = Math.min(
                offer.stockPacks(), remainingQuantity / offer.packGrams());

        for (int count = 0; count <= maxPacks; count++) {
            if (count > 0) {
                selected.add(new BasketLine(
                        offer.productId(), offer.packGrams(),
                        count, count * offer.pricePaise()));
            }

            collectPackChoices(offers, offerIndex + 1,
                    remainingQuantity - count * offer.packGrams(), selected, choices);

            if (count > 0) {
                selected.removeLast();
            }
        }
    }

}