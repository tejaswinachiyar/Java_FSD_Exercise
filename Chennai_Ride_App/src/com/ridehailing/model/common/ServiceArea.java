package com.ridehailing.model.common;

import java.time.LocalDateTime;
import java.util.List;
import com.ridehailing.exception.OutOfServiceAreaException;
import static com.ridehailing.model.common.ChennaiPlaces.*;

public final class ServiceArea {
    private static final List<Location> HOT=List.of(CHENNAI_CENTRAL,KOYAMBEDU,CHENNAI_AIRPORT);
    private static final List<Location> CONGESTED=List.of(T_NAGAR,KOYAMBEDU,PERUNGUDI,SHOLINGANALLUR);
    public boolean contains(Location p){return p.latitude()>=12.80 && p.latitude()<=13.20 && p.longitude()>=80.00 && p.longitude()<=80.32;}
    public void validate(Location p) throws OutOfServiceAreaException {
        if(!contains(p)) throw new OutOfServiceAreaException(p+" is outside Chennai service area");
    }
    public boolean isHotspot(Location p){return HOT.stream().anyMatch(x->p.isWithinKm(x,1.5));}
    public boolean isCongested(Location p){return CONGESTED.stream().anyMatch(x->p.isWithinKm(x,3));}
    public boolean isPeakHour(LocalDateTime time){int h=time.getHour();return (h>=8&&h<11)||(h>=17&&h<21);}
    public boolean isNight(LocalDateTime time){int h=time.getHour();return h>=23||h<5;}
}
