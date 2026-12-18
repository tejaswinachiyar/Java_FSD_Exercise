package com.ridehailing.model.vehicle;

import com.ridehailing.model.common.Money;
public final class CabPremium extends Cab {
    public CabPremium(String reg,String model){super(reg,model);}
    public CabPremium(String reg,String model,String colour){super(reg,model,colour);}
    @Override public VehicleType getType(){return VehicleType.CAB_PREMIUM;}
    @Override public Money baseFare(){return Money.of(80);}
    @Override public Money perKmRate(){return Money.of(20);}
    @Override public Money perMinuteRate(){return Money.of("2.00");}
    @Override public Money minimumFare(){return Money.of(150);}
    @Override public int seatCapacity(){return 6;}
    @Override public int averageSpeedKmph(){return 42;}
    @Override public int luggageCapacity(){return 4;}
}
