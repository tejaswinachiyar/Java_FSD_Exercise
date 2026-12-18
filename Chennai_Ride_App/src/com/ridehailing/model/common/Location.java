package com.ridehailing.model.common;

import java.util.Objects;

public final class Location {
    private final String name;
    private final double latitude, longitude;
    public Location(String name, double latitude, double longitude) {
        if (name==null || name.isBlank() || !Double.isFinite(latitude) || !Double.isFinite(longitude)
                || Math.abs(latitude)>90 || Math.abs(longitude)>180)
            throw new IllegalArgumentException("Invalid location");
        this.name=name; this.latitude=latitude; this.longitude=longitude;
    }
    public String name(){ return name; }
    public double latitude(){ return latitude; }
    public double longitude(){ return longitude; }
    public double distanceTo(Location other) {
        double lat1=Math.toRadians(latitude), lat2=Math.toRadians(other.latitude);
        double dlat=lat2-lat1, dlon=Math.toRadians(other.longitude-longitude);
        double a=Math.sin(dlat/2)*Math.sin(dlat/2)+Math.cos(lat1)*Math.cos(lat2)*Math.sin(dlon/2)*Math.sin(dlon/2);
        return 6371.0*2*Math.asin(Math.sqrt(Math.min(1,a)));
    }
    public boolean isWithinKm(Location other,double km){return distanceTo(other)<=km;}
    public boolean isWithinMeters(Location other,double meters){return isWithinKm(other,meters/1000);}
    public Location pointTowards(Location dest,double fraction,String label){
        if (!(fraction>=0 && fraction<=1)) throw new IllegalArgumentException("Fraction must be 0–1");
        return new Location(label,latitude+(dest.latitude-latitude)*fraction,longitude+(dest.longitude-longitude)*fraction);
    }
    @Override public boolean equals(Object o){return o instanceof Location p && Double.compare(latitude,p.latitude)==0 && Double.compare(longitude,p.longitude)==0;}
    @Override public int hashCode(){return Objects.hash(latitude,longitude);}
    @Override public String toString(){return name;}
}
