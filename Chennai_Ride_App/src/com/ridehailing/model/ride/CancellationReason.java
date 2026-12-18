package com.ridehailing.model.ride;

public enum CancellationReason {
    CUSTOMER_CHANGED_PLANS(Party.CUSTOMER), CUSTOMER_NO_SHOW(Party.CAPTAIN), OTP_FAILED(Party.SYSTEM), NO_CAPTAIN_AVAILABLE(Party.SYSTEM);
    public enum Party { CUSTOMER,CAPTAIN,SYSTEM }
    private final Party party; CancellationReason(Party party){this.party=party;}
    public Party party(){return party;}
}
