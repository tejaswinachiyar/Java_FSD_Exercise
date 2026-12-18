package com.ridehailing.model.ride;

import java.time.LocalDateTime;
import java.util.Objects;
import com.ridehailing.model.common.Location;
import com.ridehailing.model.user.Customer;
import com.ridehailing.model.vehicle.VehicleType;
import com.ridehailing.model.payment.PaymentMethod;
public record RideRequest(Customer customer,Location pickup,Location drop,VehicleType vehicleType,int passengers,
                          PaymentMethod paymentMethod,String coupon,LocalDateTime requestedTime) {
    public RideRequest {
        Objects.requireNonNull(customer);Objects.requireNonNull(pickup);Objects.requireNonNull(drop);
        Objects.requireNonNull(vehicleType);Objects.requireNonNull(paymentMethod);Objects.requireNonNull(requestedTime);
        coupon=coupon==null?"":coupon.trim().toUpperCase(java.util.Locale.ROOT);
    }
    public double distanceKm(){return pickup.distanceTo(drop);}
}
