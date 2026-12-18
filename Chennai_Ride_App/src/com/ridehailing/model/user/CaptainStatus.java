package com.ridehailing.model.user;

public enum CaptainStatus { KYC_PENDING("KYC pending"), OFFLINE("Offline"), AVAILABLE("Available"), ON_RIDE("On ride");
    private final String label; CaptainStatus(String label){this.label=label;}
    public String label(){return label;} public boolean canReceiveOffers(){return this==AVAILABLE;}
}
