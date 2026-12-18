package com.ridehailing.notification;

import java.util.EnumSet;
import com.ridehailing.model.user.User;
public final class SmsNotifier implements Notifier {
    private final NotificationLog log;
    private static final EnumSet<RideEvent> IMPORTANT=EnumSet.of(RideEvent.CAPTAIN_ASSIGNED,RideEvent.RIDE_COMPLETED,RideEvent.PAYMENT_SUCCESS,RideEvent.PAYMENT_FAILED,RideEvent.RIDE_CANCELLED);
    public SmsNotifier(NotificationLog log){this.log=log;}
    @Override public boolean handles(RideEvent event){return IMPORTANT.contains(event);}
    @Override public void notify(User recipient,RideEvent event,String message){if(handles(event))log.add(recipient,"SMS",event,message);}
}
