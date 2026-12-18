package com.ridehailing.model.payment;

abstract class SingleUsePayment implements Payable {
    private PaymentStatus status=PaymentStatus.NOT_ATTEMPTED;
    private String message="Not attempted";
    protected final void begin(){if(status!=PaymentStatus.NOT_ATTEMPTED)throw new IllegalStateException("Payment object already used");}
    protected final PaymentStatus outcome(PaymentStatus state,String message){this.status=state;this.message=message;return state;}
    @Override public final PaymentStatus status(){return status;}
    @Override public final String resultMessage(){return message;}
}
