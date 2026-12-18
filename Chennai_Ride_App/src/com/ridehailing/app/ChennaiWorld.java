package com.ridehailing.app;

import java.time.LocalDateTime;
import java.util.*;
import com.ridehailing.model.common.*;
import com.ridehailing.model.user.*;
import com.ridehailing.model.vehicle.*;
import com.ridehailing.model.ride.*;
import com.ridehailing.model.payment.*;
import com.ridehailing.notification.*;
import com.ridehailing.service.*;
import com.ridehailing.time.SimulatedClock;
import com.ridehailing.exception.*;
import static com.ridehailing.model.common.ChennaiPlaces.*;

public final class ChennaiWorld {
    private final SimulatedClock clock=new SimulatedClock(LocalDateTime.of(2026,12,18,8,30));
    private final ServiceArea area=new ServiceArea();
    private final CaptainService captains=new CaptainService();
    private final CustomerService customers=new CustomerService();
    private final FareService fares=new FareService(area);
    private final MatchingService matching=new MatchingService(captains,fares,clock);
    private final EarningsService earnings=new EarningsService();
    private final PaymentService payments=new PaymentService(new Random(2026));
    private final RatingService ratings=new RatingService(captains);
    private final NotificationLog notifications=new NotificationLog();
    private final RideService rides=new RideService(clock,area,fares,matching,payments,earnings,new Random(1701),
        List.of(new PushNotifier(notifications),new SmsNotifier(notifications),new WhatsAppNotifier(notifications)));
    private final Customer arun=new Customer("Arun","+91 98401 10001",EGMORE,"arun@okdemo");
    private final Customer meera=new Customer("Meera","+91 98401 10002",T_NAGAR,"meera@okdemo");
    private final Customer nila=new Customer("Nila","+91 98401 10003",CHENNAI_CENTRAL,"nila@okdemo");
    private final Customer karthik=new Customer("Karthik","+91 98401 10004",KOYAMBEDU,"karthik@okdemo");
    private final Captain shortBike=new Captain("Prakash","+91 98402 20001",EGMORE,new Bike("TN-09-AX-1001","Splendor"),3);
    private final Captain longBike=new Captain("Dev","+91 98402 20002",CHENNAI_CENTRAL,new Bike("TN-09-AX-1002","Activa"));
    private final Captain auto1=new Captain("Selvam","+91 98402 20003",T_NAGAR,new Auto("TN-09-AX-1003","RE"),60,5,14,Money.of(490));
    private final Captain auto2=new Captain("Bala","+91 98402 20004",GUINDY,new Auto("TN-09-AX-1004","Ape"),60,5,23,Money.of(540));
    private final Captain economy1=new Captain("Priya","+91 98402 20005",EGMORE,new CabEconomy("TN-09-AX-1005","Dzire"));
    private final Captain economy2=new Captain("Suresh","+91 98402 20006",CHENNAI_CENTRAL,new CabEconomy("TN-09-AX-1006","Aura"));
    private final Captain premium1=new Captain("Farah","+91 98402 20007",KOYAMBEDU,new CabPremium("TN-09-AX-1007","Innova"));
    private final Captain premium2=new Captain("Mani","+91 98402 20008",PERUNGUDI,new CabPremium("TN-09-AX-1008","Ertiga"));
    public SimulatedClock clock(){return clock;}
    public ServiceArea area(){return area;}
    public CaptainService captains(){return captains;}
    public CustomerService customers(){return customers;}
    public FareService fares(){return fares;}
    public MatchingService matching(){return matching;}
    public EarningsService earnings(){return earnings;}
    public PaymentService payments(){return payments;}
    public RatingService ratings(){return ratings;}
    public NotificationLog notifications(){return notifications;}
    public RideService rides(){return rides;}
    public Customer arun(){return arun;}
    public Customer meera(){return meera;}
    public Customer nila(){return nila;}
    public Customer karthik(){return karthik;}
    public Captain shortBike(){return shortBike;}
    public Captain longBike(){return longBike;}
    public Captain auto1(){return auto1;}
    public Captain auto2(){return auto2;}
    public Captain economy1(){return economy1;}
    public Captain economy2(){return economy2;}
    public Captain premium1(){return premium1;}
    public Captain premium2(){return premium2;}
    public ChennaiWorld()throws RideHailingException{
        for(Customer c:List.of(arun,meera,nila,karthik)){customers.register(c);c.topUpWallet(Money.of(5000));}
        for(Captain c:List.of(shortBike,longBike,auto1,auto2,economy1,economy2,premium1,premium2)){
            captains.register(c);if(c!=premium2){c.verifyKyc();c.goOnline(c.getLocation(),clock.now());}
        }
    }
    /** Between scenarios, simulate idle repositioning and customer travel; never alters a live ride. */
    public void stage(Customer c,Location pickup,VehicleType type)throws RideHailingException{
        clock.advanceMinutes(25);customers.relocate(c,pickup);
        int index=0;
        for(Captain cap:captains.all()){
            if(cap.getVehicle().getType()!=type||cap.getStatus()==CaptainStatus.KYC_PENDING)continue;
            if(cap.getStatus()==CaptainStatus.ON_RIDE)throw new IllegalStateException("Cannot stage busy captain");
            cap.goOffline();Location position=index++==0?pickup:pickup.pointTowards(GUINDY,0.04,"Nearby stand");cap.goOnline(position,clock.now());
        }
    }
    public Ride book(Customer c,Location drop,VehicleType type,PaymentMethod method)throws RideHailingException{
        return rides.bookRide(c,c.getLocation(),drop,type,1,method);
    }
    public void arrive(Ride r)throws RideHailingException{clock.advanceTo(r.pickupEta());rides.arrive(r);}
    public void start(Ride r)throws RideHailingException{rides.start(r,r.revealOtpTo(r.request().customer()));}
    public void finish(Ride r)throws RideHailingException{clock.advanceTo(r.expectedDrop());rides.reachDestination(r);}
    public void drive(Ride r)throws RideHailingException{arrive(r);start(r);finish(r);}
    public PaymentStatus pay(Ride r)throws RideHailingException{return rides.pay(r,r.request().paymentMethod());}
    public void complete(Ride r)throws RideHailingException{drive(r);pay(r);}
}
