package com.ridehailing.check;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import com.ridehailing.app.ChennaiWorld;
import com.ridehailing.exception.*;
import com.ridehailing.model.common.*;
import com.ridehailing.model.vehicle.*;
import com.ridehailing.model.ride.*;
import com.ridehailing.model.user.*;
import com.ridehailing.model.payment.*;
import com.ridehailing.notification.*;
import com.ridehailing.service.*;
import static com.ridehailing.model.common.ChennaiPlaces.*;

public final class SelfCheck {
    private static int passed,failed;
    @FunctionalInterface private interface Action{void run()throws Exception;}
    @FunctionalInterface private interface Test{boolean run()throws Exception;}
    private static void check(String name,boolean condition){if(condition)passed++;else failed++;System.out.println((condition?"PASS ":"FAIL ")+name);}
    private static void test(String name,Test condition){try{check(name,condition.run());}catch(Exception e){check(name+" ("+e.getClass().getSimpleName()+": "+e.getMessage()+")",false);}}
    private static boolean throwsType(Class<? extends Throwable> type,Action action){try{action.run();return false;}catch(Exception e){return type.isInstance(e);}}
    private static ChennaiWorld world()throws RideHailingException{return new ChennaiWorld();}
    private static Ride economy(ChennaiWorld w)throws RideHailingException{return w.book(w.arun(),T_NAGAR,VehicleType.CAB_ECONOMY,PaymentMethod.WALLET);}
    private static FareReceipt example2(ChennaiWorld w){
        OutstandingFee fee=new OutstandingFee("old",w.shortBike(),Money.of(25),CancellationReason.CUSTOMER_NO_SHOW,w.clock().now());
        return w.fares().receipt(w.auto1().getVehicle(),8,20,6,new BigDecimal("1.2"),w.clock().now().withHour(23),"FIRSTRIDE",List.of(fee));
    }
    public static void main(String[] args){
        test("1 Money HALF_UP",()->Money.of("10.005").equals(Money.of("10.01")));
        test("2 negative result forbidden",()->throwsType(IllegalArgumentException.class,()->Money.of(10).minus(Money.of(20))));
        test("3 rejects non-TN registration",()->throwsType(IllegalArgumentException.class,()->new Bike("KA-01-AB-1234","Splendor")));
        test("4 Bike minimum fare",()->new Bike("TN-09-A-1234","Test").calculateBaseFare(1,3).equals(Money.of(25)));
        test("5 worked example 1 ₹238.88",()->{ChennaiWorld w=world();return w.fares().receipt(w.economy1().getVehicle(),10,25,0,BigDecimal.ONE,w.clock().now().withHour(14),"",List.of()).total().equals(Money.of("238.88"));});
        test("6 worked example 2 ₹178.00",()->example2(world()).total().equals(Money.of(178)));
        test("7 peak hotspot surge 1.8",()->{ChennaiWorld w=world();return w.fares().surge(CHENNAI_CENTRAL,w.clock().now(),4,2).equals(new BigDecimal("1.8"));});
        test("8 zero supply surge 1.5",()->{ChennaiWorld w=world();return w.fares().surge(EGMORE,w.clock().now().withHour(15),0,0).equals(new BigDecimal("1.5"));});
        test("9 active ride blocked",()->{ChennaiWorld w=world();economy(w);return throwsType(ActiveRideExistsException.class,()->economy(w));});
        test("10 four passengers on Auto rejected",()->{ChennaiWorld w=world();return throwsType(InvalidBookingException.class,()->w.rides().bookRide(w.arun(),EGMORE,T_NAGAR,VehicleType.AUTO,4));});
        test("11 start while assigned rejected",()->{ChennaiWorld w=world();Ride r=economy(w);return throwsType(InvalidRideStatusException.class,()->w.start(r));});
        test("12 cancel moving ride rejected",()->{ChennaiWorld w=world();Ride r=economy(w);w.arrive(r);w.start(r);return throwsType(InvalidRideStatusException.class,()->w.rides().cancelCustomer(r));});
        test("13 three wrong OTPs cancel with zero fee",()->{ChennaiWorld w=world();Ride r=economy(w);w.arrive(r);for(int i=0;i<3;i++)if(!throwsType(InvalidOtpException.class,()->w.rides().start(r,"0000")))return false;return r.status()==RideStatus.CANCELLED&&r.cancellationReason()==CancellationReason.OTP_FAILED&&r.cancellationFee().isZero()&&r.captain().getStatus()==CaptainStatus.AVAILABLE;});
        test("14 destination change only once",()->{ChennaiWorld w=world();Ride r=economy(w);w.arrive(r);w.start(r);w.clock().advanceMinutes(1);w.rides().changeDestination(r,KOYAMBEDU);return throwsType(InvalidRideStatusException.class,()->w.rides().changeDestination(r,GUINDY));});
        test("15 free cancellation within two minutes",()->{ChennaiWorld w=world();Ride r=economy(w);w.clock().advanceMinutes(2);w.rides().cancelCustomer(r);return r.cancellationFee().isZero();});
        test("16 insufficient wallet balance remains intact",()->{Customer c=new Customer("Test","+91 98765 12345",EGMORE,"test@bank");c.topUpWallet(Money.of(50));return throwsType(InsufficientWalletBalanceException.class,()->c.debitWallet(Money.of("238.88")))&&c.getWalletBalance().equals(Money.of(50));});
        test("17 duplicate payment rejected",()->{ChennaiWorld w=world();Ride r=economy(w);w.complete(r);return throwsType(InvalidRideStatusException.class,()->w.pay(r));});
        test("18 ₹540 dues blocks cash match",()->{ChennaiWorld w=world();RideRequest r=new RideRequest(w.meera(),GUINDY,T_NAGAR,VehicleType.AUTO,1,PaymentMethod.CASH,"",w.clock().now());return w.matching().ineligibilityReason(w.auto2(),r,Set.of(),w.clock().now()).contains("blocked");});
        test("19 busy captain cannot go offline",()->{ChennaiWorld w=world();Ride r=economy(w);return throwsType(CaptainBusyException.class,()->r.captain().goOffline());});
        test("20 cancelled ride cannot be rated",()->{ChennaiWorld w=world();Ride r=economy(w);w.rides().cancelCustomer(r);return throwsType(InvalidRideStatusException.class,()->r.rateCaptain(5));});
        test("21 SMS excludes ride started",()->!new SmsNotifier(new NotificationLog()).handles(RideEvent.RIDE_STARTED));
        test("22 OTP privacy",()->{ChennaiWorld w=world();Ride r=economy(w);return throwsType(IllegalArgumentException.class,()->r.revealOtpTo(w.meera()));});
        test("23 immutable ride history",()->{ChennaiWorld w=world();Ride r=economy(w);return throwsType(UnsupportedOperationException.class,()->w.arun().getRideHistory().add(r));});
        test("24 Money equality by value",()->Money.of(20).equals(Money.of("20.00")));
        test("25 balanced accounting after paid trip",()->{ChennaiWorld w=world();Ride r=economy(w);w.complete(r);return w.earnings().isBalanced()&&!w.earnings().paid().isZero();});
        test("26 Haversine distance and labels",()->EGMORE.distanceTo(TAMBARAM)>20&&EGMORE.distanceTo(TAMBARAM)<30&&EGMORE.equals(new Location("Same",EGMORE.latitude(),EGMORE.longitude())));
        test("27 outside service area rejected",()->{ChennaiWorld w=world();return throwsType(OutOfServiceAreaException.class,()->w.rides().bookRide(w.arun(),EGMORE,new Location("Outside",14,80),VehicleType.AUTO,1));});
        test("28 no teleporting to pickup",()->{ChennaiWorld w=world();Ride r=economy(w);return throwsType(InvalidRideStatusException.class,()->w.rides().arrive(r));});
        test("29 no teleporting to drop",()->{ChennaiWorld w=world();Ride r=economy(w);w.arrive(r);w.start(r);return throwsType(InvalidRideStatusException.class,()->w.rides().reachDestination(r));});
        test("30 single-use payment object",()->{CashPayment p=new CashPayment();p.pay(Money.of(10));return throwsType(IllegalStateException.class,()->p.pay(Money.of(10)));});
        test("31 UPI outage and retry",()->{ChennaiWorld w=world();w.payments().addOutage("okdemo",w.clock().now(),w.clock().now().plusHours(3));Ride r=w.book(w.arun(),T_NAGAR,VehicleType.CAB_ECONOMY,PaymentMethod.UPI);w.drive(r);boolean pending=w.pay(r)==PaymentStatus.FAILED&&r.status()==RideStatus.PAYMENT_PENDING;boolean refused=throwsType(PaymentPendingException.class,()->w.book(w.arun(),EGMORE,VehicleType.CAB_ECONOMY,PaymentMethod.CASH));return pending&&refused&&w.rides().pay(r,PaymentMethod.CASH)==PaymentStatus.SUCCESS&&w.earnings().isBalanced();});
        test("32 late cancellation fee carried and cleared",()->{ChennaiWorld w=world();Ride r=economy(w);w.clock().advanceMinutes(4);w.rides().cancelCustomer(r);Ride next=economy(w);w.complete(next);return next.receipt().previousFees().equals(Money.of(30))&&w.arun().getOutstandingFees().isEmpty()&&w.earnings().isBalanced();});
        test("33 worked example 3 accounting and cash dues",()->{
            ChennaiWorld w=world();w.meera().updateLocation(T_NAGAR);w.auto1().settleDues();
            Ride r=w.book(w.meera(),GUINDY,VehicleType.AUTO,PaymentMethod.CASH);w.arrive(r);w.start(r);w.clock().advanceTo(r.expectedDrop());
            r.reachDestination(w.clock().now());r.attachReceipt(example2(w));r.complete(PaymentMethod.CASH,w.clock().now());w.earnings().record(r,w.clock().now().toLocalDate());
            return w.earnings().captainEarnings().equals(Money.of("135.62"))&&w.earnings().commission().equals(Money.of("33.90"))&&w.earnings().gst().equals(Money.of("8.48"))&&r.captain().getDuesOwed().equals(Money.of("62.38"))&&w.earnings().isBalanced();
        });
        test("34 no-show requires five minutes",()->{ChennaiWorld w=world();Ride r=economy(w);w.arrive(r);w.clock().advanceMinutes(4);if(!throwsType(InvalidRideStatusException.class,()->w.rides().noShow(r)))return false;w.clock().advanceMinutes(1);w.rides().noShow(r);return r.cancellationFee().equals(Money.of(40));});
        test("35 rating once per side",()->{ChennaiWorld w=world();Ride r=economy(w);w.complete(r);w.ratings().rateBoth(r,5,4);return throwsType(InvalidRideStatusException.class,()->r.rateCaptain(5));});
        test("36 coupon is single-use",()->{ChennaiWorld w=world();Ride r=w.rides().bookRide(w.arun(),EGMORE,TAMBARAM,VehicleType.CAB_ECONOMY,1,PaymentMethod.WALLET,"FIRSTRIDE");w.complete(r);return w.arun().hasUsedCoupon("FIRSTRIDE")&&throwsType(InvalidBookingException.class,()->w.rides().bookRide(w.arun(),TAMBARAM,EGMORE,VehicleType.CAB_ECONOMY,1,PaymentMethod.WALLET,"FIRSTRIDE"));});
        
        test("37 rematch excludes withdrawing captain",()->{ChennaiWorld w=world();Ride r=economy(w);Captain first=r.captain();w.rides().captainWithdraws(r);return r.status()==RideStatus.CAPTAIN_ASSIGNED&&!r.captain().equals(first)&&r.excludedCaptains().contains(first.getId())&&first.getStatus()==CaptainStatus.AVAILABLE;});
        test("38 rejected offers stop at three",()->{
            ChennaiWorld w=world();for(int i=0;i<3;i++){Captain c=new Captain("Short "+i,"+91 98402 23456",EGMORE,new Bike("TN-12-A-100"+i,"Test"),1);w.captains().register(c);c.verifyKyc();c.goOnline(EGMORE,w.clock().now());}
            Ride r=w.rides().requestRide(w.arun(),EGMORE,TAMBARAM,VehicleType.BIKE,1,PaymentMethod.WALLET,"");
            return throwsType(NoCaptainAvailableException.class,()->w.rides().dispatch(r))&&r.rejectionCount()==3&&r.status()==RideStatus.CANCELLED&&r.cancellationReason()==CancellationReason.NO_CAPTAIN_AVAILABLE;
        });
        test("39 flagged captain has five or more ratings below four",()->{ChennaiWorld w=world();return w.ratings().flaggedCaptains().contains(w.auto1())&&!w.ratings().flaggedCaptains().contains(w.auto2());});
        test("40 UPI success includes twelve-digit reference",()->{UpiPayment p=new UpiPayment(false,new Random(7));return p.pay(Money.of(200))==PaymentStatus.SUCCESS&&p.resultMessage().matches("UPI reference [0-9]{12}");});
        test("41 early drop bills only actual route",()->{ChennaiWorld w=world();Ride r=economy(w);double full=r.request().distanceKm();w.arrive(r);w.start(r);w.clock().advanceMinutes(2);w.rides().endEarly(r);return r.actualDistanceKm()>0&&r.actualDistanceKm()<full&&r.actualMinutes()==2;});
        test("42 cancellation before dispatch is free",()->{ChennaiWorld w=world();Ride r=w.rides().requestRide(w.arun(),EGMORE,TAMBARAM,VehicleType.AUTO,1,PaymentMethod.CASH,"");w.rides().cancelCustomer(r);return r.status()==RideStatus.CANCELLED&&r.cancellationFee().isZero();});
        test("43 optional notifier works via the same interface",()->{ChennaiWorld w=world();Ride r=economy(w);w.complete(r);return w.notifications().forUser(w.arun()).stream().anyMatch(m->m.channel().equals("WHATSAPP")&&m.event()==RideEvent.RIDE_COMPLETED);});
        System.out.println("SelfCheck: "+passed+" PASS, "+failed+" FAIL");
        if(failed>0)System.exit(1);
    }
}
