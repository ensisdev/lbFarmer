package com.lbfarmer.hook.price;

/** Price source hook ported from uxmFarmer's PriceHook. */
public interface PriceHook {
    String providerName();
    boolean isAvailable();
    double price(String key);
    boolean sellable(String key);
}
