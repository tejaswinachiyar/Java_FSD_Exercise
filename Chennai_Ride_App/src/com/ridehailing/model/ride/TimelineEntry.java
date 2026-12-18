package com.ridehailing.model.ride;

import java.time.LocalDateTime;
public record TimelineEntry(LocalDateTime at,RideStatus status,String note) {}
