package com.ridehailing.model.vehicle;

import com.ridehailing.model.common.Money;
public final class Auto extends Vehicle {
    public Auto(String reg,String model){super(reg,model);}
    public Auto(String reg,String model,String colour){super(reg,model,colour);}
    @Override public VehicleType getType(){return VehicleType.AUTO;}
    @Override public Money baseFare(){return Money.of(25);}
    @Override public Money perKmRate(){return Money.of(11);}
    @Override public Money perMinuteRate(){return Money.of("1.00");}
    @Override public Money minimumFare(){return Money.of(35);}
    @Override public int seatCapacity(){return 3;}
    @Override public int averageSpeedKmph(){return 30;}
    @Override public int peakSpeedKmph(){return 22;}
}
