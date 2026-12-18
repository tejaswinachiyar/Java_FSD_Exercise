package com.ridehailing.model.payment;

import com.ridehailing.model.common.Money;
public final class CashPayment extends SingleUsePayment {
    @Override public PaymentStatus pay(Money amount){begin();return outcome(PaymentStatus.SUCCESS,"Cash collected: "+amount);}
    @Override public PaymentMethod method(){return PaymentMethod.CASH;}
}
