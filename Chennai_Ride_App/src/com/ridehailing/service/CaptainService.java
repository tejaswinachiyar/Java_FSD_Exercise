package com.ridehailing.service;

import java.util.*;
import com.ridehailing.model.user.Captain;
public final class CaptainService {
    private final List<Captain> captains=new ArrayList<>();
    public void register(Captain captain){
        if(captains.stream().anyMatch(c->c.getVehicle().equals(captain.getVehicle())))throw new IllegalArgumentException("Vehicle already registered");
        captains.add(captain);
    }
    public List<Captain> all(){return List.copyOf(captains);}
}
