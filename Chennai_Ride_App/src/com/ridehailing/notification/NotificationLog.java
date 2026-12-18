package com.ridehailing.notification;

import java.util.*;
import com.ridehailing.model.user.User;
public final class NotificationLog {
    public record Message(String userId,String channel,RideEvent event,String text){}
    private final List<Message> messages=new ArrayList<>();
    public void add(User user,String channel,RideEvent event,String text){messages.add(new Message(user.getId(),channel,event,text));}
    public List<Message> forUser(User user){return messages.stream().filter(m->m.userId().equals(user.getId())).toList();}
    public List<Message> all(){return List.copyOf(messages);}
}
