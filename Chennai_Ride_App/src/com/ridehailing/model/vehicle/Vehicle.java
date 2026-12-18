package com.ridehailing.model.vehicle;

import com.ridehailing.model.common.Money;
import java.util.Objects;

public abstract class Vehicle {
    private final String registrationNumber,model,colour;
    protected Vehicle(String reg,String model){this(reg,model,"White");}
    protected Vehicle(String reg,String model,String colour){
        if(reg==null||!reg.matches("TN-\\d{2}-[A-Z]{1,2}-\\d{4}")||model==null||model.isBlank()||colour==null||colour.isBlank())
            throw new IllegalArgumentException("Invalid TN vehicle details");
        this.registrationNumber=reg;this.model=model;this.colour=colour;
    }
    public String registrationNumber(){return registrationNumber;}
    public abstract VehicleType getType();
    public abstract Money baseFare();
    public abstract Money perKmRate();
    public abstract Money perMinuteRate();
    public abstract Money minimumFare();
    public abstract int seatCapacity();
    public abstract int averageSpeedKmph();
    public abstract int peakSpeedKmph();
    public final Money calculateBaseFare(double distanceKm,long minutes){
        if(!Double.isFinite(distanceKm)||distanceKm<0||minutes<0)throw new IllegalArgumentException("Negative trip metric");
        return baseFare().plus(perKmRate().times(distanceKm)).plus(perMinuteRate().times(java.math.BigDecimal.valueOf(minutes))).max(minimumFare());
    }
    public final long travelMinutes(double km,boolean peakHour,boolean congestedZone){
        if(!Double.isFinite(km)||km<0)throw new IllegalArgumentException("Invalid distance");
        double speed=peakHour?peakSpeedKmph():averageSpeedKmph();
        if(peakHour&&congestedZone)speed*=0.6;
        return Math.max(1,(long)Math.ceil(60*km/speed));
    }
    @Override public final boolean equals(Object o){return o instanceof Vehicle v&&registrationNumber.equals(v.registrationNumber);}
    @Override public final int hashCode(){return Objects.hash(registrationNumber);}
    @Override public String toString(){return getType().label()+" "+model+" ("+colour+", "+registrationNumber+")";}
}
