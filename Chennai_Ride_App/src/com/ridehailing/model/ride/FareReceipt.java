package com.ridehailing.model.ride;

import java.util.List;
import java.util.Locale;
import com.ridehailing.model.common.Money;
public final class FareReceipt {
    public static final int GST_PERCENT=5;
    private final double distanceKm;
    private final long minutes;
    private final Money base,distance,time,minimumTopUp,waiting,surge,night,coupon,previousFees,subtotal,gst,total,rideAmount;
    private final List<OutstandingFee> fees;
    public FareReceipt(double km,long minutes,Money base,Money distance,Money time,Money minimumTopUp,Money waiting,Money surge,Money night,Money coupon,List<OutstandingFee> fees){
        this.distanceKm=km;this.minutes=minutes;this.base=base;this.distance=distance;this.time=time;
        this.minimumTopUp=minimumTopUp;this.waiting=waiting;this.surge=surge;this.night=night;this.coupon=coupon;
        this.fees=List.copyOf(fees);
        previousFees=fees.stream().map(OutstandingFee::amount).reduce(Money.ZERO,Money::plus);
        rideAmount=base.plus(distance).plus(time).plus(minimumTopUp).plus(waiting).plus(surge).plus(night).minus(coupon);
        subtotal=rideAmount.plus(previousFees);gst=subtotal.percent(GST_PERCENT);total=subtotal.plus(gst);
    }
    public Money rideAmount(){return rideAmount;} public Money subtotal(){return subtotal;}
    public Money gst(){return gst;} public Money total(){return total;} public Money coupon(){return coupon;}
    public Money previousFees(){return previousFees;} public List<OutstandingFee> fees(){return fees;}
    @Override public String toString(){return String.format(Locale.US,"Distance %.2f km | %d min%nBase %s | distance %s | time %s | minimum top-up %s%nWaiting %s | surge %s | night %s | coupon -%s%nPrevious fees %s | subtotal %s | GST %s | TOTAL %s",distanceKm,minutes,base,distance,time,minimumTopUp,waiting,surge,night,coupon,previousFees,subtotal,gst,total);}
}
