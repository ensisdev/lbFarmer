package com.lbfarmer.hook.price;

import com.lbfarmer.config.ItemConfig;
import com.lbfarmer.config.ProductConfig;

import java.util.Objects;

/** Default price source: collected-materials.yml with items.yml fallback. */
public final class DefaultPriceHook implements PriceHook {
    private final ItemConfig items;
    private final ProductConfig products;

    public DefaultPriceHook(ItemConfig items, ProductConfig products) {
        this.items = Objects.requireNonNull(items);
        this.products = products;
    }

    @Override public String providerName() { return "default"; }
    @Override public boolean isAvailable() { return true; }
    @Override public double price(String key) {
        if (products != null && products.product(key) != null)
            return products.unitPrice(key, 0, items.price(key));
        return items.price(key);
    }
    @Override public boolean sellable(String key) {
        if (products != null && products.product(key) != null) return products.sellable(key);
        return items.sellable(key);
    }
}
