package com.ridehailing.model.user;

import com.ridehailing.model.common.Location;
import java.util.Objects;
public abstract class User {
    private final String id,name,phone;
    private Location location;
    private int ratingCount,ratingTotal;
    protected User(String id,String name,String phone,Location location){
        if(name==null||name.isBlank()||phone==null||!phone.matches("\\+91 \\d{5} \\d{5}")||location==null)
            throw new IllegalArgumentException("Name, Indian phone (+91 98401 23456) and location required");
        this.id=id;this.name=name;this.phone=phone;this.location=location;
    }
    public abstract String getRole();
    public final String getId(){return id;}
    public final String getName(){return name;}
    public final String getPhone(){return phone;}
    public final Location getLocation(){return location;}
    protected final void moveTo(Location next){location=Objects.requireNonNull(next);}
    public final void receiveRating(int stars){if(stars<1||stars>5)throw new IllegalArgumentException("Rating must be 1–5"); ratingTotal+=stars;ratingCount++;}
    protected final void openingRatings(int count,int total){if(count<0||total<count||total>5*count)throw new IllegalArgumentException("Invalid opening ratings");ratingCount=count;ratingTotal=total;}
    public final int getRatingCount(){return ratingCount;}
    public final double getAverageRating(){return ratingCount==0?0:(double)ratingTotal/ratingCount;}
    @Override public final boolean equals(Object o){return o instanceof User u&&id.equals(u.id);}
    @Override public final int hashCode(){return id.hashCode();}
    @Override public String toString(){return id+" "+name+" ("+getRole()+")";}
}
