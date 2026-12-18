package com.ridehailing.service;

import java.time.LocalDate;
import java.util.*;
import com.ridehailing.model.common.Money;
import com.ridehailing.model.user.Captain;
import com.ridehailing.model.ride.*;
import com.ridehailing.model.payment.PaymentMethod;
public final class EarningsService {
    public static final int COMMISSION_PERCENT=20;
    public static final class DayEarnings {
        private Money earnings=Money.ZERO,commission=Money.ZERO;
        public Money earnings(){return earnings;} public Money commission(){return commission;}
        private void credit(Money amount,Money share){earnings=earnings.plus(amount);commission=commission.plus(share);}
    }
    private final Map<LocalDate,Map<String,DayEarnings>> byDay=new TreeMap<>();
    private final Set<String> recordedRides=new HashSet<>();
    private Money paid=Money.ZERO,commission=Money.ZERO,gst=Money.ZERO,cash=Money.ZERO,digital=Money.ZERO,totalCaptain=Money.ZERO;
    private Money distribute(Captain c,Money amount,LocalDate day){
        Money platform=amount.percent(COMMISSION_PERCENT),driver=amount.minus(platform);
        byDay.computeIfAbsent(day,k->new TreeMap<>()).computeIfAbsent(c.getId()+" "+c.getName(),k->new DayEarnings()).credit(driver,platform);
        commission=commission.plus(platform);totalCaptain=totalCaptain.plus(driver);return driver;
    }
    public void record(Ride ride,LocalDate day){
        if(ride.status()!=RideStatus.COMPLETED||recordedRides.contains(ride.id()))throw new IllegalStateException("Only unrecorded completed rides");
        FareReceipt r=ride.receipt();Captain captain=ride.captain();Money kept=distribute(captain,r.rideAmount(),day);
        for(OutstandingFee fee:r.fees()){Money share=distribute(fee.captain(),fee.amount(),day);if(captain.equals(fee.captain()))kept=kept.plus(share);}
        gst=gst.plus(r.gst());paid=paid.plus(r.total());
        if(ride.paidBy()==PaymentMethod.CASH){cash=cash.plus(r.total());captain.addDues(r.total().minus(kept));}
        else digital=digital.plus(r.total());
        recordedRides.add(ride.id());
    }
    public DayEarnings forCaptain(Captain captain,LocalDate day){
        return byDay.getOrDefault(day,Map.of()).getOrDefault(captain.getId()+" "+captain.getName(),new DayEarnings());
    }
    public Money captainEarnings(){return totalCaptain;}public Money commission(){return commission;}
    public Money gst(){return gst;}public Money paid(){return paid;}
    public boolean isBalanced(){return paid.equals(totalCaptain.plus(commission).plus(gst))&&paid.equals(cash.plus(digital));}
    public String report(){
        StringBuilder b=new StringBuilder();
        byDay.forEach((day,entries)->{b.append(day).append(System.lineSeparator());entries.forEach((id,e)->b.append(id).append(": captain ").append(e.earnings()).append(" | platform ").append(e.commission()).append(System.lineSeparator()));});
        return b.append("Paid ").append(paid).append(" | captain earnings ").append(totalCaptain).append(" | commission ").append(commission)
        .append(" | GST ").append(gst).append(System.lineSeparator()).append("Cash ").append(cash).append(" | digital ").append(digital)
        .append(System.lineSeparator()).append("Books balanced: ").append(isBalanced()?"YES":"NO").toString();
    }
}
