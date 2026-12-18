package com.ridehailing.model.ride;

import java.math.BigDecimal;
import com.ridehailing.model.common.Money;
import com.ridehailing.model.vehicle.VehicleType;
public record FareEstimate(VehicleType vehicleType,double distanceKm,long tripMinutes,long pickupEtaMinutes,BigDecimal surge,Money total) {}
