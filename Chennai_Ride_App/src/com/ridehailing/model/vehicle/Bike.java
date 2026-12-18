package com.ridehailing.model.vehicle;

import com.ridehailing.model.common.Money;
public final class Bike extends Vehicle {
    public Bike(String reg,String model){super(reg,model);}
    public Bike(String reg,String model,String colour){super(reg,model,colour);}
    @Override public VehicleType getType(){return VehicleType.BIKE;}
    @Override public Money baseFare(){return Money.of(15);}
    @Override public Money perKmRate(){return Money.of(5);}
    @Override public Money perMinuteRate(){return Money.of("0.50");}
    @Override public Money minimumFare(){return Money.of(25);}
    @Override public int seatCapacity(){return 1;}
    @Override public int averageSpeedKmph(){return 35;}
    @Override public int peakSpeedKmph(){return 28;}
}
