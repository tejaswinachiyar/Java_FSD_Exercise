package com.ridehailing.app;

import java.time.LocalDateTime;
import java.util.Locale;
import com.ridehailing.exception.*;
import com.ridehailing.model.common.*;
import com.ridehailing.model.vehicle.*;
import com.ridehailing.model.ride.*;
import com.ridehailing.model.payment.*;
import com.ridehailing.model.user.Captain;
import static com.ridehailing.model.common.ChennaiPlaces.*;

public final class ChennaiRideApp {
    @FunctionalInterface private interface Step{void run()throws RideHailingException;}
    private static void scenario(int n,String label,Step task){
        System.out.println("\n=== "+n+". "+label+" ===");
        try{task.run();}catch(RideHailingException e){System.out.println("Business outcome: "+e.getMessage());}
    }
    private static void offers(ChennaiWorld w){w.matching().offerLog().forEach(System.out::println);}
    private static void printRide(Ride r){System.out.println(r);System.out.print(r.timelineAsText());if(r.receipt()!=null)System.out.println(r.receipt());}
    private static void wrongOtp(ChennaiWorld w,Ride r)throws RideHailingException{
        try{w.rides().start(r,"0000");}catch(InvalidOtpException e){System.out.println(e.getMessage());}
    }
    public static void main(String[] args){
        try{
            ChennaiWorld w=new ChennaiWorld();
            System.out.println("CHENNAI RIDE APP | Simulated working day "+w.clock().now().toLocalDate());
            System.out.println("Registered "+w.customers().all().size()+" customers, "+w.captains().all().size()+" captains");
            scenario(1,"Fare estimates at 09:10",()->{
                w.clock().advanceTo(w.clock().now().withHour(9).withMinute(10));
                for(VehicleType t:VehicleType.values()){
                    FareEstimate e=w.rides().estimate(w.arun(),EGMORE,TAMBARAM,t,PaymentMethod.WALLET);
                    System.out.printf(Locale.US,"%s | %.2f km | surge %sx | trip %d min | pickup ETA %s | %s%n",t.label(),e.distanceKm(),e.surge(),e.tripMinutes(),e.pickupEtaMinutes()==0?"unavailable":e.pickupEtaMinutes()+" min",e.total());
                }
            });
            scenario(2,"Cab Economy happy path, wallet",()->{
                Ride r=w.book(w.arun(),TAMBARAM,VehicleType.CAB_ECONOMY,PaymentMethod.WALLET);
                offers(w);w.complete(r);printRide(r);
            });
            scenario(3,"Nearest captain rejects a long trip",()->{
                w.stage(w.meera(),EGMORE,VehicleType.BIKE);
                Ride r=w.book(w.meera(),CHENNAI_AIRPORT,VehicleType.BIKE,PaymentMethod.WALLET);offers(w);w.complete(r);printRide(r);
            });
            scenario(4,"Late cancellation; fee paid on next ride",()->{
                w.stage(w.meera(),T_NAGAR,VehicleType.AUTO);Ride cancelled=w.book(w.meera(),GUINDY,VehicleType.AUTO,PaymentMethod.WALLET);
                w.clock().advanceMinutes(4);w.rides().cancelCustomer(cancelled);printRide(cancelled);
                Ride next=w.book(w.meera(),GUINDY,VehicleType.AUTO,PaymentMethod.WALLET);w.complete(next);printRide(next);
            });
            scenario(5,"No-show; carry fee forward",()->{
                w.stage(w.nila(),CHENNAI_CENTRAL,VehicleType.BIKE);Ride missing=w.book(w.nila(),EGMORE,VehicleType.BIKE,PaymentMethod.WALLET);
                w.arrive(missing);w.clock().advanceMinutes(5);w.rides().noShow(missing);printRide(missing);
                w.stage(w.nila(),CHENNAI_CENTRAL,VehicleType.CAB_ECONOMY);Ride next=w.book(w.nila(),T_NAGAR,VehicleType.CAB_ECONOMY,PaymentMethod.WALLET);w.complete(next);printRide(next);
            });
            scenario(6,"OTP recovery and automatic cancellation",()->{
                w.stage(w.karthik(),KOYAMBEDU,VehicleType.CAB_PREMIUM);Ride r=w.book(w.karthik(),T_NAGAR,VehicleType.CAB_PREMIUM,PaymentMethod.WALLET);
                w.arrive(r);wrongOtp(w,r);wrongOtp(w,r);w.start(r);w.finish(r);w.pay(r);printRide(r);
                Ride fail=w.book(w.karthik(),GUINDY,VehicleType.CAB_PREMIUM,PaymentMethod.WALLET);w.arrive(fail);wrongOtp(w,fail);wrongOtp(w,fail);wrongOtp(w,fail);printRide(fail);
            });
            scenario(7,"Destination change and early drop",()->{
                w.stage(w.arun(),EGMORE,VehicleType.CAB_ECONOMY);Ride change=w.book(w.arun(),T_NAGAR,VehicleType.CAB_ECONOMY,PaymentMethod.WALLET);
                w.arrive(change);w.start(change);w.clock().advanceMinutes(3);w.rides().changeDestination(change,KOYAMBEDU);w.finish(change);w.pay(change);printRide(change);
                w.stage(w.arun(),KOYAMBEDU,VehicleType.CAB_PREMIUM);Ride early=w.book(w.arun(),CHENNAI_AIRPORT,VehicleType.CAB_PREMIUM,PaymentMethod.WALLET);
                w.arrive(early);w.start(early);w.clock().advanceMinutes(4);w.rides().endEarly(early);w.pay(early);printRide(early);
            });
            scenario(8,"UPI outage, booking refused, cash retry",()->{
                w.stage(w.karthik(),T_NAGAR,VehicleType.CAB_ECONOMY);
                w.payments().addOutage("okdemo",w.clock().now(),w.clock().now().plusHours(2));
                Ride r=w.book(w.karthik(),GUINDY,VehicleType.CAB_ECONOMY,PaymentMethod.UPI);
                w.drive(r);System.out.println("UPI: "+w.pay(r)+" / "+r.status());
                try{w.book(w.karthik(),EGMORE,VehicleType.CAB_ECONOMY,PaymentMethod.CASH);}catch(PaymentPendingException e){System.out.println("New booking refused: "+e.getMessage());}
                System.out.println("Cash retry: "+w.rides().pay(r,PaymentMethod.CASH));printRide(r);
            });
            scenario(9,"Cash dues cross ₹500; blocked captain skipped",()->{
                w.stage(w.meera(),T_NAGAR,VehicleType.AUTO);
                Ride r=w.book(w.meera(),CHENNAI_AIRPORT,VehicleType.AUTO,PaymentMethod.CASH);offers(w);w.complete(r);
                System.out.println(r.captain().getName()+" now owes "+r.captain().getDuesOwed()+"; blocked="+r.captain().isCashBlocked());
                System.out.println("Second captain settles opening dues: "+w.auto2().settleDues());
                w.stage(w.meera(),T_NAGAR,VehicleType.AUTO);Ride next=w.book(w.meera(),GUINDY,VehicleType.AUTO,PaymentMethod.CASH);offers(w);w.complete(next);printRide(next);
            });
            scenario(10,"Night ride and FIRSTRIDE coupon",()->{
                w.stage(w.nila(),T_NAGAR,VehicleType.AUTO);
                LocalDateTime night=w.clock().now().toLocalDate().atTime(23,23);
                if(w.clock().now().isBefore(night))w.clock().advanceTo(night);
                Ride r=w.rides().bookRide(w.nila(),T_NAGAR,CHENNAI_AIRPORT,VehicleType.AUTO,1,PaymentMethod.UPI,"FIRSTRIDE");
                w.arrive(r);w.clock().advanceMinutes(6);w.start(r);w.finish(r);w.pay(r);printRide(r);
                w.notifications().forUser(w.nila()).stream().filter(m->m.text().startsWith("UPI reference")&&m.channel().equals("PUSH")).forEach(m->System.out.println(m.text()));
            });
            scenario(11,"Ratings, leaderboard and flagged captains",()->{
                for(Ride r:w.rides().all())if(r.status()==RideStatus.COMPLETED)w.ratings().rateBoth(r,5,4);
                for(Captain c:w.ratings().leaderboard())System.out.printf(Locale.US,"%s | %.2f (%d ratings) | accepted %.0f%%%n",c.getName(),c.getAverageRating(),c.getRatingCount(),c.getAcceptanceRate());
                System.out.println("Flagged: "+w.ratings().flaggedCaptains());
                System.out.println("Notification messages stored: "+w.notifications().all().size());
                System.out.println("Recent messages for "+w.nila().getName()+":");
                var messages=w.notifications().forUser(w.nila());
                messages.subList(Math.max(0,messages.size()-5),messages.size()).forEach(System.out::println);
            });
            scenario(12,"End-of-day accounting",()->{
                System.out.println(w.earnings().report());
                for(Captain c:w.captains().all())System.out.println(c.getName()+" | daily earnings "+w.earnings().forCaptain(c,w.clock().now().toLocalDate()).earnings()+" | dues "+c.getDuesOwed());
            });
        }catch(RideHailingException e){System.out.println("Could not initialize world: "+e.getMessage());}
    }
}
