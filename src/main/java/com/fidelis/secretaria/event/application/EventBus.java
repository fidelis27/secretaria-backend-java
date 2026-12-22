package com.fidelis.secretaria.event.application;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.concurrent.LinkedBlockingQueue;

import org.springframework.stereotype.Component;

import com.fidelis.secretaria.event.domain.DomainEvent;

@Component
public class EventBus {
    private final Set<Subscription> subscriptions = new CopyOnWriteArraySet<>();

    public Subscription subscribe() {
        Subscription subscription = new Subscription();
        subscriptions.add(subscription);
        return subscription;
    }

    public void unsubscribe(Subscription subscription) {
        subscriptions.remove(subscription);
    }

    public void publish(DomainEvent event) {
        for (Subscription subscription : subscriptions) {
            subscription.offer(event);
        }
    }

    public static class Subscription {
        private final LinkedBlockingQueue<DomainEvent> queue =
                new LinkedBlockingQueue<>(16);

        public boolean offer(DomainEvent event) {
            return queue.offer(event);
        }

        public DomainEvent poll() {
            return queue.poll();
        }

        public DomainEvent take() throws InterruptedException {
            return queue.take();
        }
    }
}
