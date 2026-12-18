package com.ridehailing.time;

import java.time.LocalDateTime;
import java.util.Objects;
public final class SimulatedClock {
    private LocalDateTime now;
    public SimulatedClock(LocalDateTime start){now=Objects.requireNonNull(start);}
    public LocalDateTime now(){return now;}
    public void advanceMinutes(long minutes){if(minutes<0)throw new IllegalArgumentException("Clock cannot reverse");now=now.plusMinutes(minutes);}
    public void advanceTo(LocalDateTime target){if(target.isBefore(now))throw new IllegalArgumentException("Clock cannot reverse");now=target;}
}
