package com.lbfarmer.util;

import java.text.NumberFormat;
import java.util.Locale;

/** Economy amount validation and locale-stable formatting. */
public final class EconomyUtil {
    private EconomyUtil(){}
    public static boolean valid(double value){return Double.isFinite(value)&&value>=0;}
    public static String format(double value){if(!valid(value))throw new IllegalArgumentException("invalid economy amount");NumberFormat f=NumberFormat.getNumberInstance(Locale.US);f.setMinimumFractionDigits(2);f.setMaximumFractionDigits(2);return f.format(value);}
    public static double afterTax(double value,double rate){if(!valid(value)||!Double.isFinite(rate)||rate<0||rate>1)throw new IllegalArgumentException("invalid amount or rate");return value*(1-rate);}
}
