package com.ridehailing.service;

import java.math.*;
import java.time.LocalDateTime;
import java.util.List;
import com.ridehailing.model.common.*;
import com.ridehailing.model.vehicle.*;
import com.ridehailing.model.ride.*;
public final class FareService {
    private final ServiceArea area;
    public FareService(ServiceArea area){this.area=area;}
    public BigDecimal surge(Location pickup,LocalDateTime time,int openRequests,int freeCaptains){
        if(openRequests<0||freeCaptains<0)throw new IllegalArgumentException("Negative demand/supply");
        BigDecimal value=BigDecimal.ONE;
        if(area.isPeakHour(time)){value=value.add(new BigDecimal("0.1"));if(area.isHotspot(pickup))value=value.add(new BigDecimal("0.3"));}
        int demand=openRequests+1;
        if(freeCaptains==0)value=value.add(new BigDecimal("0.5"));
        else if(demand>freeCaptains)value=value.add(new BigDecimal("0.25").multiply(BigDecimal.valueOf(demand-freeCaptains)).divide(BigDecimal.valueOf(freeCaptains),12,RoundingMode.HALF_UP));
        return value.min(new BigDecimal("2.0")).setScale(1,RoundingMode.HALF_UP);
    }
    public long travelMinutes(Vehicle vehicle,Location from,Location to,LocalDateTime at){
        return vehicle.travelMinutes(from.distanceTo(to),area.isPeakHour(at),area.isCongested(from)||area.isCongested(to));
    }
    public FareReceipt receipt(Vehicle v,double km,long minutes,long waited,BigDecimal surge,LocalDateTime started,String coupon,List<OutstandingFee> fees){
        if(km<0||minutes<0||waited<0||surge.compareTo(BigDecimal.ONE)<0)throw new IllegalArgumentException("Invalid ride metrics");
        Money base=v.baseFare(),distance=v.perKmRate().times(km),time=v.perMinuteRate().times(BigDecimal.valueOf(minutes));
        Money raw=base.plus(distance).plus(time),before=raw.max(v.minimumFare()),topUp=before.minus(raw);
        Money waiting=Money.of(Math.max(0,waited-3));
        Money surgeCharge=before.times(surge.subtract(BigDecimal.ONE));
        Money night=area.isNight(started)?before.plus(surgeCharge).percent(20):Money.ZERO;
        Money trip=before.plus(waiting).plus(surgeCharge).plus(night);
        Money reduction="FIRSTRIDE".equals(coupon)&&!trip.isLessThan(Money.of(100))?Money.of(50).min(trip.minus(v.minimumFare())):Money.ZERO;
        return new FareReceipt(km,minutes,base,distance,time,topUp,waiting,surgeCharge,night,reduction,fees);
    }
    public FareReceipt finalReceipt(Ride ride){
        return receipt(ride.captain().getVehicle(),ride.actualDistanceKm(),ride.actualMinutes(),ride.waitingMinutes(),
                ride.estimate().surge(),ride.startedAt(),ride.request().coupon(),ride.request().customer().getOutstandingFees());
    }
    public FareEstimate estimate(RideRequest r,int open,int supply,long eta){
        Vehicle sample=sample(r.vehicleType());long minutes=travelMinutes(sample,r.pickup(),r.drop(),r.requestedTime());
        BigDecimal locked=surge(r.pickup(),r.requestedTime(),open,supply);
        Money total=receipt(sample,r.distanceKm(),minutes,0,locked,r.requestedTime(),r.coupon(),r.customer().getOutstandingFees()).total();
        return new FareEstimate(r.vehicleType(),r.distanceKm(),minutes,eta,locked,total);
    }
    public static Vehicle sample(VehicleType type){
        return switch(type){
            case BIKE -> new Bike("TN-01-A-0001","Estimate");
            case AUTO -> new Auto("TN-01-A-0002","Estimate");
            case CAB_ECONOMY -> new CabEconomy("TN-01-A-0003","Estimate");
            case CAB_PREMIUM -> new CabPremium("TN-01-A-0004","Estimate");
        };
    }
}
