package com.ridehailing.model.vehicle;

import com.ridehailing.model.common.Money;
public enum VehicleType {
    BIKE("Bike",1,20,25), AUTO("Auto",3,30,30), CAB_ECONOMY("Cab Economy",4,30,40), CAB_PREMIUM("Cab Premium",6,30,50);
    private final String label; private final int seats; private final Money lateCancelFee,noShowFee;
    VehicleType(String label,int seats,long late,long noShow){this.label=label;this.seats=seats;lateCancelFee=Money.of(late);noShowFee=Money.of(noShow);}
    public String label(){return label;} public int seats(){return seats;}
    public Money lateCancelFee(){return lateCancelFee;} public Money noShowFee(){return noShowFee;}
    public boolean canCarry(int passengers){return passengers>0&&passengers<=seats;}
}
