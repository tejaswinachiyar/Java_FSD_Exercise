package com.ridehailing.service;

import java.time.LocalDateTime;
import java.util.*;
import com.ridehailing.model.user.*;
import com.ridehailing.model.ride.*;
import com.ridehailing.model.common.*;
import com.ridehailing.model.payment.PaymentMethod;
import com.ridehailing.exception.*;
import com.ridehailing.time.SimulatedClock;
public final class MatchingService {
    private final CaptainService captains;
    private final FareService fares;
    private final SimulatedClock clock;
    private final List<String> offerLog=new ArrayList<>();
    public MatchingService(CaptainService captains,FareService fares,SimulatedClock clock){this.captains=captains;this.fares=fares;this.clock=clock;}
    public String ineligibilityReason(Captain c,RideRequest r,Set<String> excluded,LocalDateTime now){
        if(!c.getStatus().canReceiveOffers())return c.getStatus().label();
        if(c.getFreeSince()==null||c.getFreeSince().isAfter(now))return "not yet free";
        if(c.getVehicle().getType()!=r.vehicleType())return "wrong vehicle";
        double distance=c.getLocation().distanceTo(r.pickup());
        if(distance>7.5)return String.format(Locale.US,"too far (%.1f km at %s)",distance,c.getLocation());
        if(r.paymentMethod()==PaymentMethod.CASH&&c.isCashBlocked())return "blocked for cash rides (owes "+c.getDuesOwed()+")";
        if(excluded.contains(c.getId()))return "excluded from this ride";
        return null;
    }
    public String ineligibilityReason(Captain c,Ride ride){return ineligibilityReason(c,ride.request(),ride.excludedCaptains(),clock.now());}
    private List<Captain> eligible(RideRequest request,Set<String> excluded){
        return captains.all().stream().filter(c->ineligibilityReason(c,request,excluded,clock.now())==null)
                .sorted(Comparator.comparingDouble((Captain c)->c.getLocation().distanceTo(request.pickup())).thenComparing(Captain::getId)).toList();
    }
    public int supply(RideRequest request){return eligible(request,Set.of()).size();}
    public long pickupEta(RideRequest request){
        return eligible(request,Set.of()).stream().findFirst().map(c->fares.travelMinutes(c.getVehicle(),c.getLocation(),request.pickup(),clock.now())).orElse(0L);
    }
    public List<String> offerLog(){return List.copyOf(offerLog);}
    public void dispatch(Ride ride)throws RideHailingException{
        offerLog.clear();
        if(ride.status()!=RideStatus.REQUESTED)throw new InvalidRideStatusException("Only requested rides can be dispatched");
        for(Captain c:captains.all()){String why=ineligibilityReason(c,ride);if(why!=null&&c.getVehicle().getType()==ride.request().vehicleType())offerLog.add(c.getName()+" skipped: "+why);}
        for(Captain c:eligible(ride.request(),ride.excludedCaptains())){
            c.recordOffer();
            if(ride.request().distanceKm()>c.getMaxPreferredTripKm()){
                ride.recordRejection(c);offerLog.add(c.getName()+" rejected: exceeds preferred distance");if(ride.rejectionCount()>=3)break;
            }else{
                long eta=fares.travelMinutes(c.getVehicle(),c.getLocation(),ride.request().pickup(),clock.now());
                ride.assignCaptain(c,clock.now(),eta);offerLog.add(c.getName()+" accepted; ETA "+eta+" min");return;
            }
        }
        ride.cancel(CancellationReason.NO_CAPTAIN_AVAILABLE,CancellationReason.Party.SYSTEM,Money.ZERO,clock.now());
        throw new NoCaptainAvailableException("No captain available for "+ride.id());
    }
}
