package com.dan.fproductpanel;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Veränderbare Standard-Implementierung von {@link FProductModel} im
 * Builder-Stil (Fluent-API). Jede {@code addFeature}/{@code set}-Methode gibt
 * {@code this} zurück, sodass sich Karten kompakt aufbauen lassen:
 *
 * <pre>{@code
 * FProductModelImpl pro = new FProductModelImpl("PRO", 99.99)
 *         .setCurrencySymbol("€")
 *         .setPriceSuffix("/ Monat")
 *         .setButtonLabel("Jetzt upgraden")
 *         .addFeature(true,  "Unbegrenzte Projekte")
 *         .addFeature(true,  "Priorisierter Support")
 *         .addFeature(false, "On-Premise Hosting");
 * panel.setModel(pro);
 * }</pre>
 *
 * @author ReagenzglasBar / com.dan
 */
public class FProductModelImpl implements FProductModel {

    private String title = "PLAN";
    private double price = 0.0;
    private String currencySymbol = "€";
    private String priceSuffix = null;
    private String buttonLabel = "Auswählen";
    private final List<FProductFeature> features = new ArrayList<FProductFeature>();

    public FProductModelImpl() {
    }

    public FProductModelImpl(String title, double price) {
        this.title = title;
        this.price = price;
    }

    // --- FProductModel ---------------------------------------------------

    @Override
    public String getTitle() {
        return title;
    }

    @Override
    public double getPrice() {
        return price;
    }

    @Override
    public String getCurrencySymbol() {
        return currencySymbol;
    }

    @Override
    public String getPriceSuffix() {
        return priceSuffix;
    }

    @Override
    public String getButtonLabel() {
        return buttonLabel;
    }

    @Override
    public List<FProductFeature> getFeatures() {
        return Collections.unmodifiableList(features);
    }

    // --- Fluent setters --------------------------------------------------

    public FProductModelImpl setTitle(String title) {
        this.title = title;
        return this;
    }

    public FProductModelImpl setPrice(double price) {
        this.price = price;
        return this;
    }

    public FProductModelImpl setCurrencySymbol(String currencySymbol) {
        this.currencySymbol = currencySymbol;
        return this;
    }

    public FProductModelImpl setPriceSuffix(String priceSuffix) {
        this.priceSuffix = priceSuffix;
        return this;
    }

    public FProductModelImpl setButtonLabel(String buttonLabel) {
        this.buttonLabel = buttonLabel;
        return this;
    }

    public FProductModelImpl addFeature(boolean included, String text) {
        features.add(new FProductFeature(included, text));
        return this;
    }

    public FProductModelImpl addFeature(FProductFeature feature) {
        if (feature != null) {
            features.add(feature);
        }
        return this;
    }

    public FProductModelImpl clearFeatures() {
        features.clear();
        return this;
    }
}
