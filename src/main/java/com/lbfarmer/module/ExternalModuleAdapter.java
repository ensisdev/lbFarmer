package com.lbfarmer.module;

import com.lbfarmer.api.module.LbFarmerModule;
import com.lbfarmer.farmer.Farmer;

import java.util.Locale;
import java.util.Objects;

/** Adapts a third-party {@link LbFarmerModule} to the internal tick driver. */
public final class ExternalModuleAdapter implements FarmerModule {
    private final LbFarmerModule delegate;

    public ExternalModuleAdapter(LbFarmerModule delegate) {
        this.delegate = Objects.requireNonNull(delegate);
    }

    public LbFarmerModule delegate() { return delegate; }

    @Override public String getId() { return delegate.getId().toLowerCase(Locale.ROOT); }
    @Override public String getDisplayName() { return delegate.getDisplayName(); }
    @Override public boolean isEnabledByDefault() { return delegate.isEnabledByDefault(); }
    @Override public void enable(Farmer farmer) { delegate.enable(farmer); }
    @Override public void disable(Farmer farmer) { delegate.disable(farmer); }
    @Override public void tick(Farmer farmer, ModuleService service) { delegate.tick(farmer); }
}
