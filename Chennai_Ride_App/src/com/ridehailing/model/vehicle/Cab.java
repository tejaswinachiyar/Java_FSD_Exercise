package com.ridehailing.model.vehicle;

public abstract class Cab extends Vehicle {
    protected Cab(String reg,String model){super(reg,model);}
    protected Cab(String reg,String model,String colour){super(reg,model,colour);}
    @Override public int averageSpeedKmph(){return 40;}
    @Override public int peakSpeedKmph(){return 32;}
    public abstract int luggageCapacity();
    public final boolean hasAirConditioning(){return true;}
    @Override public String toString(){return super.toString()+"; AC, luggage="+luggageCapacity();}
}
