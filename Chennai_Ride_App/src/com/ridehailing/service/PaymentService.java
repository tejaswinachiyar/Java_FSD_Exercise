package com.ridehailing.service;

import java.time.LocalDateTime;
import java.util.*;
import com.ridehailing.model.ride.Ride;
import com.ridehailing.model.payment.*;
import com.ridehailing.model.user.Customer;
import com.ridehailing.exception.*;
public final class PaymentService {
    private record Outage(String bank,LocalDateTime start,LocalDateTime end){}
    private final List<Outage> outages=new ArrayList<>();
    private final Random random;
    public PaymentService(Random random){this.random=random;}
    public void addOutage(String bank,LocalDateTime start,LocalDateTime end){if(!start.isBefore(end))throw new IllegalArgumentException("Bad outage window");outages.add(new Outage(bank,start,end));}
    private boolean bankDown(Customer customer,LocalDateTime at){
        String bank=customer.getUpiId().substring(customer.getUpiId().lastIndexOf('@')+1);
        return outages.stream().anyMatch(o->o.bank.equalsIgnoreCase(bank)&&!at.isBefore(o.start)&&at.isBefore(o.end));
    }
    public Payable create(PaymentMethod method,Customer customer,LocalDateTime at){
        return switch(method){case CASH -> new CashPayment();case WALLET -> new WalletPayment(customer);case UPI -> new UpiPayment(bankDown(customer,at),random);};
    }
    public PaymentStatus collect(Ride ride,Payable payable,LocalDateTime at)throws RideHailingException{
        ride.payable(at);return payable.pay(ride.receipt().total());
    }
}
