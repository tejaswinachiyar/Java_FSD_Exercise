package com.ridehailing.model.user;

import java.time.LocalDateTime;
import java.util.Objects;
import com.ridehailing.model.common.*;
import com.ridehailing.model.vehicle.Vehicle;
import com.ridehailing.exception.*;
public final class Captain extends User {
    private static int counter=2000;
    private final Vehicle vehicle;
    private final double maxPreferredTripKm;
    private CaptainStatus status=CaptainStatus.KYC_PENDING;
    private Money duesOwed;
    private int offersAccepted,offersReceived;
    private LocalDateTime freeSince;
    private String assignedRideId;
    public Captain(String name,String phone,Location location,Vehicle vehicle){this(name,phone,location,vehicle,60);}
    public Captain(String name,String phone,Location location,Vehicle vehicle,double maxKm){this(name,phone,location,vehicle,maxKm,0,0,Money.ZERO);}
    public Captain(String name,String phone,Location location,Vehicle vehicle,double maxKm,int pastCount,int pastTotal,Money openingDues){
        super("CAP-"+(++counter),name,phone,location);
        this.vehicle=Objects.requireNonNull(vehicle);
        if(!Double.isFinite(maxKm)||maxKm<=0)throw new IllegalArgumentException("Invalid preferred distance");
        maxPreferredTripKm=maxKm;openingRatings(pastCount,pastTotal);duesOwed=Objects.requireNonNull(openingDues);
    }
    @Override public String getRole(){return "Captain";}
    public Vehicle getVehicle(){return vehicle;}
    public CaptainStatus getStatus(){return status;}
    public double getMaxPreferredTripKm(){return maxPreferredTripKm;}
    public Money getDuesOwed(){return duesOwed;}
    public LocalDateTime getFreeSince(){return freeSince;}
    public boolean isCashBlocked(){return duesOwed.isGreaterThan(Money.of(500));}
    public boolean isFlagged(){return getRatingCount()>=5&&getAverageRating()<4;}
    public double getAcceptanceRate(){return offersReceived==0?0:100.0*offersAccepted/offersReceived;}
    public void verifyKyc(){if(status!=CaptainStatus.KYC_PENDING)throw new IllegalStateException("KYC already processed");status=CaptainStatus.OFFLINE;}
    public void goOnline(Location location,LocalDateTime time)throws CaptainNotEligibleException{
        if(status!=CaptainStatus.OFFLINE)throw new CaptainNotEligibleException("Captain must be verified and offline");
        if(freeSince!=null&&time.isBefore(freeSince))throw new CaptainNotEligibleException("Cannot go online before prior drop");
        moveTo(location);freeSince=time;status=CaptainStatus.AVAILABLE;
    }
    public void goOffline()throws CaptainBusyException{
        if(status==CaptainStatus.ON_RIDE)throw new CaptainBusyException("Captain is on a ride");
        if(status==CaptainStatus.AVAILABLE)status=CaptainStatus.OFFLINE;
    }
    public void recordOffer(){offersReceived++;}
    public void acceptRide(String rideId,LocalDateTime time)throws CaptainBusyException{
        if(status!=CaptainStatus.AVAILABLE||freeSince==null||time.isBefore(freeSince))throw new CaptainBusyException("Captain unavailable");
        assignedRideId=Objects.requireNonNull(rideId);status=CaptainStatus.ON_RIDE;offersAccepted++;
    }
    public void reachPickup(Location location){if(status!=CaptainStatus.ON_RIDE)throw new IllegalStateException("Captain not on ride");moveTo(location);}
    public void finishRide(Location location,LocalDateTime time){
        if(status!=CaptainStatus.ON_RIDE)throw new IllegalStateException("Captain not on ride");
        moveTo(location);freeSince=time;assignedRideId=null;status=CaptainStatus.AVAILABLE;
    }
    public void addDues(Money amount){duesOwed=duesOwed.plus(amount);}
    public Money settleDues(){Money paid=duesOwed;duesOwed=Money.ZERO;return paid;}
    public String assignedRideId(){return assignedRideId;}
}
