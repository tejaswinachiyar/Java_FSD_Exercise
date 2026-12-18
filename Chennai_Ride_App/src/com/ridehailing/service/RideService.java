package com.ridehailing.service;

import java.time.*;
import java.util.*;
import com.ridehailing.model.common.*;
import com.ridehailing.model.user.*;
import com.ridehailing.model.vehicle.*;
import com.ridehailing.model.ride.*;
import com.ridehailing.model.payment.*;
import com.ridehailing.notification.*;
import com.ridehailing.exception.*;
import com.ridehailing.time.SimulatedClock;
public final class RideService {
    private final SimulatedClock clock;private final ServiceArea area;private final FareService fares;
    private final MatchingService matching;private final PaymentService payments;private final EarningsService earnings;
    private final Random random;private final List<Notifier> notifiers;private final List<Ride> rides=new ArrayList<>();
    public RideService(SimulatedClock clock,ServiceArea area,FareService fares,MatchingService matching,PaymentService payments,EarningsService earnings,Random random,List<Notifier> notifiers){
        this.clock=clock;this.area=area;this.fares=fares;this.matching=matching;this.payments=payments;this.earnings=earnings;this.random=random;this.notifiers=List.copyOf(notifiers);
    }
    public List<Ride> all(){return List.copyOf(rides);}
    private void notify(Ride ride,RideEvent event,String text){
        for(Notifier n:notifiers)if(n.handles(event)){n.notify(ride.request().customer(),event,text);if(ride.captain()!=null)n.notify(ride.captain(),event,text);}
    }
    public FareEstimate estimate(Customer c,Location pickup,Location drop,VehicleType type,PaymentMethod method){
        RideRequest r=new RideRequest(c,pickup,drop,type,1,method,"",clock.now());return quote(r);
    }
    private FareEstimate quote(RideRequest r){
        int open=(int)rides.stream().filter(x->x.status()==RideStatus.REQUESTED&&x.request().vehicleType()==r.vehicleType()&&x.request().pickup().isWithinKm(r.pickup(),7.5)).count();
        return fares.estimate(r,open,matching.supply(r),matching.pickupEta(r));
    }
    public Ride requestRide(Customer c,Location pickup,Location drop,VehicleType type,int passengers,PaymentMethod method,String coupon)throws RideHailingException{
        area.validate(pickup);area.validate(drop);
        RideRequest r=new RideRequest(c,pickup,drop,type,passengers,method,coupon,clock.now());
        double km=r.distanceKm();if(km<0.5||km>60)throw new InvalidBookingException("Trip must be 0.5–60 km");
        if(c.getRideHistory().stream().anyMatch(x->x.status().isActive()))throw new ActiveRideExistsException("Finish the active ride first");
        if(c.getRideHistory().stream().anyMatch(x->x.status()==RideStatus.PAYMENT_PENDING))throw new PaymentPendingException("Pay outstanding ride first");
        if(!type.canCarry(passengers))throw new InvalidBookingException("Too many passengers");
        if(!pickup.isWithinKm(c.getLocation(),1))throw new InvalidBookingException("Pickup more than 1 km from customer");
        if(!r.coupon().isEmpty()&&(!r.coupon().equals("FIRSTRIDE")||c.hasUsedCoupon(r.coupon())))throw new InvalidBookingException("Unknown or already used coupon");
        Ride ride=new Ride(r,quote(r),random);rides.add(ride);c.recordRide(ride);return ride;
    }
    public Ride bookRide(Customer c,Location pickup,Location drop,VehicleType type,int passengers)throws RideHailingException{
        return bookRide(c,pickup,drop,type,passengers,PaymentMethod.CASH);
    }
    public Ride bookRide(Customer c,Location pickup,Location drop,VehicleType type,int passengers,PaymentMethod method)throws RideHailingException{
        return bookRide(c,pickup,drop,type,passengers,method,"");
    }
    public Ride bookRide(Customer c,Location pickup,Location drop,VehicleType type,int passengers,PaymentMethod method,String coupon)throws RideHailingException{
        Ride ride=requestRide(c,pickup,drop,type,passengers,method,coupon);dispatch(ride);return ride;
    }
    public void dispatch(Ride ride)throws RideHailingException{
        try{matching.dispatch(ride);notify(ride,RideEvent.CAPTAIN_ASSIGNED,"Captain "+ride.captain().getName()+" assigned");}
        catch(NoCaptainAvailableException e){notify(ride,RideEvent.RIDE_CANCELLED,e.getMessage());throw e;}
    }
    public void arrive(Ride ride)throws InvalidRideStatusException{
        if(ride.status()!=RideStatus.CAPTAIN_ASSIGNED||clock.now().isBefore(ride.pickupEta()))throw new InvalidRideStatusException("Cannot arrive before pickup ETA");
        ride.captain().reachPickup(ride.request().pickup());ride.markArrived(clock.now());notify(ride,RideEvent.CAPTAIN_ARRIVED,"Captain arrived");
    }
    public void start(Ride ride,String otp)throws RideHailingException{
        if(ride.status()!=RideStatus.CAPTAIN_ARRIVED)throw new InvalidRideStatusException("Ride must be at pickup");
        long minutes=fares.travelMinutes(ride.captain().getVehicle(),ride.request().pickup(),ride.drop(),clock.now());
        try{ride.start(otp,clock.now(),minutes);notify(ride,RideEvent.RIDE_STARTED,"Ride started");}
        catch(InvalidOtpException e){if(ride.status()==RideStatus.CANCELLED){release(ride);notify(ride,RideEvent.RIDE_CANCELLED,"OTP failed three times");}throw e;}
    }
    public void changeDestination(Ride ride,Location next)throws RideHailingException{
        area.validate(next);Location current=ride.currentPosition(clock.now());
        if(current.distanceTo(next)>60)throw new InvalidBookingException("New destination too far");
        ride.changeDestination(next,clock.now(),fares.travelMinutes(ride.captain().getVehicle(),current,next,clock.now()));
        notify(ride,RideEvent.DESTINATION_CHANGED,"New drop "+next);
    }
    public void endEarly(Ride ride)throws InvalidRideStatusException{ride.endEarly(clock.now());preparePayment(ride);}
    public void reachDestination(Ride ride)throws InvalidRideStatusException{ride.reachDestination(clock.now());preparePayment(ride);}
    private void preparePayment(Ride ride)throws InvalidRideStatusException{
        ride.attachReceipt(fares.finalReceipt(ride));ride.captain().finishRide(ride.drop(),clock.now());ride.request().customer().updateLocation(ride.drop());
    }
    public PaymentStatus pay(Ride ride,PaymentMethod method)throws RideHailingException{
        ride.payable(clock.now());Payable payable=payments.create(method,ride.request().customer(),clock.now());
        PaymentStatus status;
        try{status=payments.collect(ride,payable,clock.now());}
        catch(InsufficientWalletBalanceException e){status=PaymentStatus.FAILED;}
        if(status==PaymentStatus.FAILED){ride.markPaymentPending(payable.resultMessage(),clock.now());notify(ride,RideEvent.PAYMENT_FAILED,payable.resultMessage());return status;}
        ride.complete(method,clock.now());earnings.record(ride,clock.now().toLocalDate());
        Customer c=ride.request().customer();c.clearPaidFees(ride.receipt().fees());
        if(!ride.receipt().coupon().isZero())c.markCouponUsed(ride.request().coupon());
        notify(ride,RideEvent.PAYMENT_SUCCESS,payable.resultMessage());notify(ride,RideEvent.RIDE_COMPLETED,"Ride completed");return status;
    }
    private void release(Ride ride){if(ride.captain()!=null&&ride.captain().getStatus()==CaptainStatus.ON_RIDE)ride.captain().finishRide(ride.captain().getLocation(),clock.now());}
    public void cancelCustomer(Ride ride)throws InvalidRideStatusException{
        if(!ride.status().canBeCancelled())throw new InvalidRideStatusException("Cannot cancel "+ride.status());
        Money fee=Money.ZERO;
        if(ride.status()==RideStatus.CAPTAIN_ARRIVED||(ride.status()==RideStatus.CAPTAIN_ASSIGNED&&Duration.between(ride.assignedAt(),clock.now()).compareTo(Duration.ofMinutes(2))>0))fee=ride.request().vehicleType().lateCancelFee();
        cancel(ride,CancellationReason.CUSTOMER_CHANGED_PLANS,fee);
    }
    public void noShow(Ride ride)throws InvalidRideStatusException{
        if(ride.status()!=RideStatus.CAPTAIN_ARRIVED||Duration.between(ride.arrivedAt(),clock.now()).compareTo(Duration.ofMinutes(5))<0)throw new InvalidRideStatusException("Wait at least five minutes at pickup");
        cancel(ride,CancellationReason.CUSTOMER_NO_SHOW,ride.request().vehicleType().noShowFee());
    }
    public void captainWithdraws(Ride ride)throws RideHailingException{ride.releaseForRematch(clock.now());dispatch(ride);}
    private void cancel(Ride ride,CancellationReason reason,Money fee)throws InvalidRideStatusException{
        ride.cancel(reason,reason.party(),fee,clock.now());
        if(!fee.isZero())ride.request().customer().addFee(new OutstandingFee(ride.id(),ride.captain(),fee,reason,clock.now()));
        release(ride);notify(ride,RideEvent.RIDE_CANCELLED,reason+"; fee "+fee);
    }
}
