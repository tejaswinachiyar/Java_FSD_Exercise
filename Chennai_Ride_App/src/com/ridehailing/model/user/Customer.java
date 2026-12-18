package com.ridehailing.model.user;

import java.util.*;
import com.ridehailing.model.common.*;
import com.ridehailing.model.ride.*;
import com.ridehailing.exception.*;
public final class Customer extends User {
    private static int counter=1000;
    private final String upiId;
    private Money walletBalance=Money.ZERO;
    private final List<Ride> rideHistory=new ArrayList<>();
    private final List<OutstandingFee> outstandingFees=new ArrayList<>();
    private final Set<String> usedCoupons=new HashSet<>();
    public Customer(String name,String phone,Location location,String upiId){
        super("CUS-"+(++counter),name,phone,location);
        if(upiId==null||!upiId.contains("@"))throw new IllegalArgumentException("Invalid UPI ID");
        this.upiId=upiId;
    }
    @Override public String getRole(){return "Customer";}
    public String getUpiId(){return upiId;}
    public Money getWalletBalance(){return walletBalance;}
    public void topUpWallet(Money amount){if(amount.isZero()||amount.isGreaterThan(Money.of(10000)))throw new IllegalArgumentException("Top-up must be ₹0.01–10,000");walletBalance=walletBalance.plus(amount);}
    public void debitWallet(Money amount)throws InsufficientWalletBalanceException{
        if(walletBalance.isLessThan(amount))throw new InsufficientWalletBalanceException(walletBalance,amount);walletBalance=walletBalance.minus(amount);
    }
    public List<Ride> getRideHistory(){return Collections.unmodifiableList(rideHistory);}
    public void recordRide(Ride ride){if(!ride.request().customer().equals(this))throw new IllegalArgumentException("Ride belongs to another customer");if(!rideHistory.contains(ride))rideHistory.add(ride);}
    public List<OutstandingFee> getOutstandingFees(){return List.copyOf(outstandingFees);}
    public void addFee(OutstandingFee fee){outstandingFees.add(fee);}
    public void clearPaidFees(List<OutstandingFee> paid){outstandingFees.removeAll(paid);}
    public boolean hasUsedCoupon(String coupon){return usedCoupons.contains(coupon);}
    public void markCouponUsed(String coupon){usedCoupons.add(coupon);}
    public void updateLocation(Location next){moveTo(next);}
}
