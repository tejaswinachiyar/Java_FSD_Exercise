package com.ridehailing.model.ride;

import java.time.LocalDateTime;
import java.time.Duration;
import java.util.*;
import com.ridehailing.exception.*;
import com.ridehailing.model.common.*;
import com.ridehailing.model.user.*;
import com.ridehailing.model.payment.*;

public final class Ride {
    private static int counter=5000;
    private final String id;
    private final RideRequest request;
    private final String otp;
    private final FareEstimate estimate;
    private final List<TimelineEntry> timeline=new ArrayList<>();
    private final Set<String> excludedCaptains=new HashSet<>();
    private RideStatus status=RideStatus.REQUESTED;
    private Captain captain;
    private LocalDateTime assignedAt,pickupEta,arrivedAt,startedAt,segmentStart,expectedDrop,dropAt;
    private Location segmentOrigin,drop;
    private double completedKm;
    private long actualMinutes;
    private int attempts=3,rejections;
    private boolean changed, reached, customerRated, captainRated;
    private FareReceipt receipt;
    private CancellationReason cancellationReason;
    private Money cancellationFee=Money.ZERO;
    private PaymentMethod paidBy;
    public Ride(RideRequest request,FareEstimate estimate,Random random){
        this.id="RIDE-"+(++counter);this.request=Objects.requireNonNull(request);this.estimate=Objects.requireNonNull(estimate);
        otp=String.valueOf(1000+random.nextInt(9000));drop=request.drop();note(request.requestedTime(),"Ride requested");
    }
    public String id(){return id;} public RideRequest request(){return request;} public RideStatus status(){return status;}
    public FareEstimate estimate(){return estimate;} public Captain captain(){return captain;}
    public LocalDateTime assignedAt(){return assignedAt;} public LocalDateTime pickupEta(){return pickupEta;}
    public LocalDateTime arrivedAt(){return arrivedAt;} public LocalDateTime startedAt(){return startedAt;}
    public LocalDateTime expectedDrop(){return expectedDrop;} public Location drop(){return drop;}
    public LocalDateTime dropAt(){return dropAt;} public boolean hasReachedDestination(){return reached;}
    public FareReceipt receipt(){return receipt;} public CancellationReason cancellationReason(){return cancellationReason;}
    public Money cancellationFee(){return cancellationFee;} public PaymentMethod paidBy(){return paidBy;}
    public double actualDistanceKm(){return completedKm;} public long actualMinutes(){return actualMinutes;}
    public long waitingMinutes(){return arrivedAt==null||startedAt==null?0:Duration.between(arrivedAt,startedAt).toMinutes();}
    public List<TimelineEntry> timeline(){return List.copyOf(timeline);}
    public Set<String> excludedCaptains(){return Set.copyOf(excludedCaptains);}
    public void exclude(Captain c){excludedCaptains.add(c.getId());}
    public void recordRejection(Captain c){if(excludedCaptains.add(c.getId()))rejections++;}
    public int rejectionCount(){return rejections;}
    private void note(LocalDateTime at,String message){timeline.add(new TimelineEntry(at,status,message));}
    private void require(RideStatus expected)throws InvalidRideStatusException {if(status!=expected)throw new InvalidRideStatusException(id+" is "+status+"; expected "+expected);}
    private void chronological(LocalDateTime at)throws InvalidRideStatusException{
        if(at.isBefore(timeline.get(timeline.size()-1).at()))throw new InvalidRideStatusException("Time cannot move backwards");
    }
    private void inTrip(LocalDateTime at)throws InvalidRideStatusException{
        require(RideStatus.IN_PROGRESS);chronological(at);
        if(reached)throw new InvalidRideStatusException("Trip has already reached drop");
    }
    public void assignCaptain(Captain candidate,LocalDateTime at,long eta)throws RideHailingException{
        require(RideStatus.REQUESTED);chronological(at);
        if(candidate.getVehicle().getType()!=request.vehicleType()||excludedCaptains.contains(candidate.getId()))
            throw new CaptainNotEligibleException("Vehicle mismatch or captain excluded");
        if(eta<1)throw new IllegalArgumentException("ETA must be positive");
        candidate.acceptRide(id,at);captain=candidate;assignedAt=at;pickupEta=at.plusMinutes(eta);
        status=RideStatus.CAPTAIN_ASSIGNED;note(at,"Assigned "+captain.getName()+"; ETA "+eta+" min");
    }
    public void markArrived(LocalDateTime at)throws InvalidRideStatusException{
        require(RideStatus.CAPTAIN_ASSIGNED);chronological(at);
        if(at.isBefore(pickupEta)||!captain.getLocation().isWithinMeters(request.pickup(),100))
            throw new InvalidRideStatusException("Captain cannot arrive before ETA or away from pickup");
        arrivedAt=at;status=RideStatus.CAPTAIN_ARRIVED;note(at,"Captain at pickup");
    }
    public String revealOtpTo(Customer customer){if(!request.customer().equals(customer))throw new IllegalArgumentException("Only booking customer may reveal OTP");return otp;}
    public void start(String entered,LocalDateTime at,long minutes)throws RideHailingException{
        require(RideStatus.CAPTAIN_ARRIVED);chronological(at);
        if(minutes<1)throw new IllegalArgumentException("Travel time must be positive");
        if(!otp.equals(entered)){
            attempts--;note(at,"Wrong OTP; "+attempts+" attempts left");
            if(attempts==0)cancel(CancellationReason.OTP_FAILED,CancellationReason.Party.SYSTEM,Money.ZERO,at);
            throw new InvalidOtpException(attempts);
        }
        segmentOrigin=request.pickup();startedAt=at;segmentStart=at;expectedDrop=at.plusMinutes(minutes);
        status=RideStatus.IN_PROGRESS;note(at,"OTP verified; expected drop "+expectedDrop.toLocalTime());
    }
    public Location currentPosition(LocalDateTime at)throws InvalidRideStatusException{
        inTrip(at);
        long total=Duration.between(segmentStart,expectedDrop).toMillis();
        double fraction=Math.min(1.0,Math.max(0.0,(double)Duration.between(segmentStart,at).toMillis()/total));
        return segmentOrigin.pointTowards(drop,fraction,"Current ride position");
    }
    public void changeDestination(Location next,LocalDateTime at,long minutes)throws InvalidRideStatusException{
        inTrip(at);if(changed)throw new InvalidRideStatusException("Destination can change only once");
        if(!at.isBefore(expectedDrop))throw new InvalidRideStatusException("Original destination already reached");
        if(minutes<1)throw new IllegalArgumentException("Travel time must be positive");
        Location current=currentPosition(at);completedKm+=segmentOrigin.distanceTo(current);segmentOrigin=current;
        segmentStart=at;drop=Objects.requireNonNull(next);expectedDrop=at.plusMinutes(minutes);changed=true;note(at,"Destination changed to "+next);
    }
    public void endEarly(LocalDateTime at)throws InvalidRideStatusException{
        inTrip(at);Location current=currentPosition(at);drop=current;recordDrop(at,"Trip ended early");
    }
    public void reachDestination(LocalDateTime at)throws InvalidRideStatusException{
        inTrip(at);if(at.isBefore(expectedDrop))throw new InvalidRideStatusException("Cannot reach destination before ETA");
        recordDrop(at,"Destination reached: "+drop);
    }
    private void recordDrop(LocalDateTime at,String message){
        completedKm+=segmentOrigin.distanceTo(drop);dropAt=at;actualMinutes=Duration.between(startedAt,at).toMinutes();
        reached=true;note(at,message);
    }
    public void attachReceipt(FareReceipt value)throws InvalidRideStatusException{
        require(RideStatus.IN_PROGRESS);
        if(!reached||receipt!=null)throw new InvalidRideStatusException("Receipt requires reached destination and may be attached once");
        receipt=Objects.requireNonNull(value);
    }
    public void markPaymentPending(String message,LocalDateTime at)throws InvalidRideStatusException{
        payable(at);status=RideStatus.PAYMENT_PENDING;note(at,"Payment failed: "+message);
    }
    public void complete(PaymentMethod method,LocalDateTime at)throws InvalidRideStatusException{
        payable(at);paidBy=Objects.requireNonNull(method);status=RideStatus.COMPLETED;note(at,"Paid by "+method.label());
    }
    public void payable(LocalDateTime at)throws InvalidRideStatusException{
        chronological(at);
        if((status!=RideStatus.IN_PROGRESS&&status!=RideStatus.PAYMENT_PENDING)||!reached||receipt==null)
            throw new InvalidRideStatusException("Ride cannot be paid in status "+status);
    }
    public void cancel(CancellationReason reason,CancellationReason.Party party,Money fee,LocalDateTime at)throws InvalidRideStatusException{
        chronological(at);
        if(!status.canBeCancelled()||reason.party()!=party)throw new InvalidRideStatusException("Cancellation not allowed in "+status);
        cancellationReason=reason;cancellationFee=Objects.requireNonNull(fee);status=RideStatus.CANCELLED;note(at,reason+"; fee "+fee);
    }
    public void releaseForRematch(LocalDateTime at)throws InvalidRideStatusException{
        if(status!=RideStatus.CAPTAIN_ASSIGNED&&status!=RideStatus.CAPTAIN_ARRIVED)throw new InvalidRideStatusException("Captain may withdraw only before trip starts");
        chronological(at);Captain old=captain;exclude(old);old.finishRide(old.getLocation(),at);captain=null;assignedAt=null;pickupEta=null;arrivedAt=null;
        status=RideStatus.REQUESTED;note(at,"Captain withdrew; matching again");
    }
    public void rateCaptain(int stars)throws InvalidRideStatusException{
        require(RideStatus.COMPLETED);if(captainRated)throw new InvalidRideStatusException("Captain already rated");captain.receiveRating(stars);captainRated=true;
    }
    public void rateCustomer(int stars)throws InvalidRideStatusException{
        require(RideStatus.COMPLETED);if(customerRated)throw new InvalidRideStatusException("Customer already rated");request.customer().receiveRating(stars);customerRated=true;
    }
    public String timelineAsText(){StringBuilder b=new StringBuilder();for(TimelineEntry e:timeline)b.append(e.at().toLocalTime()).append(" | ").append(e.status()).append(" | ").append(e.note()).append(System.lineSeparator());return b.toString();}
    @Override public boolean equals(Object o){return o instanceof Ride r&&id.equals(r.id);}
    @Override public int hashCode(){return id.hashCode();}
    @Override public String toString(){return id+" "+request.pickup()+" → "+drop+" ["+status+"]";}
}
