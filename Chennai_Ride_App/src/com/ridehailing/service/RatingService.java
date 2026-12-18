package com.ridehailing.service;

import java.util.*;
import com.ridehailing.model.ride.Ride;
import com.ridehailing.model.user.Captain;
import com.ridehailing.exception.InvalidRideStatusException;
public final class RatingService {
    private final CaptainService captains;
    public RatingService(CaptainService captains){this.captains=captains;}
    public void rateBoth(Ride ride,int captainStars,int customerStars)throws InvalidRideStatusException{ride.rateCaptain(captainStars);ride.rateCustomer(customerStars);}
    public List<Captain> leaderboard(){
        return captains.all().stream().sorted(Comparator.comparingDouble(Captain::getAverageRating).reversed()
            .thenComparing(Comparator.comparingInt(Captain::getRatingCount).reversed()).thenComparing(Captain::getId)).toList();
    }
    public List<Captain> flaggedCaptains(){return leaderboard().stream().filter(Captain::isFlagged).toList();}
}
