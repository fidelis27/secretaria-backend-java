package com.fidelis.secretaria.event.adapter;

import java.io.IOException;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.PingMessage;
import org.springframework.web.socket.PongMessage;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fidelis.secretaria.event.application.EventBus;
import com.fidelis.secretaria.event.domain.DomainEvent;

@Component
public class EventWebSocketHandler extends TextWebSocketHandler {
    private final EventBus eventBus;
    private final ObjectMapper objectMapper;
    private final Set<String> activeSessionIds = ConcurrentHashMap.newKeySet();

    public EventWebSocketHandler(EventBus eventBus, ObjectMapper objectMapper) {
        this.eventBus = eventBus;
        this.objectMapper = objectMapper;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        activeSessionIds.add(session.getId());
        EventBus.Subscription subscription = eventBus.subscribe();
        session.getAttributes().put("subscription", subscription);
        Thread listener = new Thread(() -> listen(session, subscription),
                "events-websocket-" + session.getId());
        listener.setDaemon(true);
        listener.start();
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message)
            throws Exception {
        if (message.asBytes().length > 1024) {
            session.close(CloseStatus.POLICY_VIOLATION);
        }
    }

    @Override
    protected void handlePongMessage(WebSocketSession session, PongMessage message)
            throws Exception {
        session.getAttributes().put("lastPong", System.currentTimeMillis());
    }

    @Override
    public void afterConnectionClosed(
            WebSocketSession session,
            CloseStatus status) throws Exception {
        activeSessionIds.remove(session.getId());
        Object subscriptionValue = session.getAttributes().remove("subscription");
        if (subscriptionValue instanceof EventBus.Subscription subscription) {
            eventBus.unsubscribe(subscription);
        }
    }

    private void listen(WebSocketSession session, EventBus.Subscription subscription) {
        long lastPong = System.currentTimeMillis();
        long lastPing = 0;
        session.getAttributes().put("lastPong", lastPong);

        while (session.isOpen() && activeSessionIds.contains(session.getId())) {
            try {
                long now = System.currentTimeMillis();
                Object lastPongValue = session.getAttributes().get("lastPong");
                if (lastPongValue instanceof Long currentPong) {
                    lastPong = currentPong;
                }
                if (now - lastPing >= 30_000) {
                    session.sendMessage(new PingMessage());
                    lastPing = now;
                }
                if (now - lastPong > 90_000) {
                    session.close(CloseStatus.SESSION_NOT_RELIABLE);
                    break;
                }

                DomainEvent event = subscription.poll();
                if (event == null) {
                    Thread.sleep(100);
                    continue;
                }
                if (!isVisible(session, event)) {
                    continue;
                }
                session.sendMessage(new TextMessage(objectMapper.writeValueAsBytes(event)));
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                break;
            } catch (IOException exception) {
                break;
            }
        }
        session.getAttributes().remove("subscription");
        // The subscription is removed by bus identity on connection close only
    }

    private boolean isVisible(WebSocketSession session, DomainEvent event) {
        Boolean superAdmin = (Boolean) session.getAttributes().get("superAdmin");
        if (Boolean.TRUE.equals(superAdmin)) {
            return true;
        }
        if (event.institutionIds().isEmpty()) {
            return false;
        }
        Object visibleValue = session.getAttributes().get("visibleInstitutionIds");
        if (!(visibleValue instanceof Set<?> visibleRaw)) {
            return false;
        }
        for (String institutionId : event.institutionIds()) {
            if (visibleRaw.contains(institutionId)) {
                return true;
            }
        }
        return false;
    }
}
