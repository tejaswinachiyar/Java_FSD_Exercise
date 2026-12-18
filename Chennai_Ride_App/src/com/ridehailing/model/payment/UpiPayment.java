package com.ridehailing.model.payment;

import java.util.Random;
import com.ridehailing.model.common.Money;
public final class UpiPayment extends SingleUsePayment {
    private final boolean bankDown;private final Random random;
    public UpiPayment(boolean bankDown,Random random){this.bankDown=bankDown;this.random=random;}
    @Override public PaymentStatus pay(Money amount){
        begin();if(bankDown)return outcome(PaymentStatus.FAILED,"UPI bank outage");
        long number=random.nextLong(900_000_000_000L)+100_000_000_000L;
        return outcome(PaymentStatus.SUCCESS,"UPI reference "+number);
    }
    @Override public PaymentMethod method(){return PaymentMethod.UPI;}
}
