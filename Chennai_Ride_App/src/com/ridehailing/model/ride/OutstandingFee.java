package com.ridehailing.model.ride;

import java.time.LocalDateTime;
import com.ridehailing.model.common.Money;
import com.ridehailing.model.user.Captain;
public record OutstandingFee(String rideId,Captain captain,Money amount,CancellationReason reason,LocalDateTime incurredAt) {
    public OutstandingFee { if(captain==null||amount==null||amount.isZero())throw new IllegalArgumentException("Fee must have owner and positive amount"); }
}
