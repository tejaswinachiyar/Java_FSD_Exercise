package com.ridehailing.model.common;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;
import java.util.Objects;

/** Immutable rupee value, normalized to paisa. */
public final class Money implements Comparable<Money> {
    public static final Money ZERO = of(0);
    private final BigDecimal amount;
    private Money(BigDecimal value) {
        Objects.requireNonNull(value);
        if (value.signum() < 0) throw new IllegalArgumentException("Money cannot be negative");
        amount = value.setScale(2, RoundingMode.HALF_UP);
    }
    public static Money of(long value) { return of(BigDecimal.valueOf(value)); }
    public static Money of(String value) { return of(new BigDecimal(value)); }
    public static Money of(BigDecimal value) { return new Money(value); }
    public BigDecimal asDecimal() { return amount; }
    public Money plus(Money other) { return of(amount.add(other.amount)); }
    public Money minus(Money other) { return of(amount.subtract(other.amount)); }
    public Money times(double factor) { return times(BigDecimal.valueOf(factor)); }
    public Money times(BigDecimal factor) {
        if (factor.signum() < 0) throw new IllegalArgumentException("Negative multiplier");
        return of(amount.multiply(factor));
    }
    public Money percent(int percent) { return times(BigDecimal.valueOf(percent, 2)); }
    public boolean isGreaterThan(Money other) { return compareTo(other)>0; }
    public boolean isLessThan(Money other) { return compareTo(other)<0; }
    public Money max(Money other) { return isGreaterThan(other) ? this : other; }
    public Money min(Money other) { return isLessThan(other) ? this : other; }
    public boolean isZero() { return amount.signum()==0; }
    @Override public int compareTo(Money other) { return amount.compareTo(other.amount); }
    @Override public boolean equals(Object other) { return other instanceof Money m && amount.equals(m.amount); }
    @Override public int hashCode() { return amount.hashCode(); }
    @Override public String toString() { return String.format(Locale.US, "₹%,.2f", amount); }
}
