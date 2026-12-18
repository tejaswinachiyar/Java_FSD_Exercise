package com.ridehailing.notification;

import com.ridehailing.model.user.User;

/** Optional channel added through the Notifier interface, without changing RideService. */
public final class WhatsAppNotifier implements Notifier {
    private final NotificationLog log;
    public WhatsAppNotifier(NotificationLog log){this.log=log;}
    @Override public boolean handles(RideEvent event){return event==RideEvent.RIDE_COMPLETED||event==RideEvent.PAYMENT_FAILED;}
    @Override public void notify(User recipient,RideEvent event,String message){if(handles(event))log.add(recipient,"WHATSAPP",event,message);}
}
