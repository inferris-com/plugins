package com.inferris.common.redis;

import com.google.gson.Gson;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPooled;
import redis.clients.jedis.JedisPubSub;

import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class RedisEventBus implements AutoCloseable {
    private final RedisPubSubConfig config;
    private final Gson gson;
    private final JedisPooled publisher;
    private final ExecutorService subscriberExecutor;

    public RedisEventBus(RedisPubSubConfig config) {
        this(config, new Gson());
    }

    public RedisEventBus(RedisPubSubConfig config, Gson gson) {
        this.config = Objects.requireNonNull(config, "config");
        this.gson = Objects.requireNonNull(gson, "gson");
        this.publisher = new JedisPooled(config.uri());
        this.subscriberExecutor = Executors.newCachedThreadPool(Thread.ofVirtual().name("inferris-redis-sub-", 0).factory());
    }

    public void publish(String channel, Object event) {
        Objects.requireNonNull(channel, "channel");
        Objects.requireNonNull(event, "event");
        publisher.publish(channel, gson.toJson(event));
    }

    public void publishRaw(String channel, String payload) {
        Objects.requireNonNull(channel, "channel");
        Objects.requireNonNull(payload, "payload");
        publisher.publish(channel, payload);
    }

    public <T> RedisSubscription subscribe(String channel, Class<T> eventType, RedisEventHandler<T> handler) {
        Objects.requireNonNull(channel, "channel");
        Objects.requireNonNull(eventType, "eventType");
        Objects.requireNonNull(handler, "handler");

        Jedis subscriber = new Jedis(config.uri());
        JedisPubSub pubSub = new JedisPubSub() {
            @Override
            public void onMessage(String channel, String message) {
                handler.handle(gson.fromJson(message, eventType));
            }
        };

        subscriberExecutor.submit(() -> {
            try (subscriber) {
                subscriber.subscribe(pubSub, channel);
            }
        });

        return new RedisSubscription() {
            @Override
            public String channel() {
                return channel;
            }

            @Override
            public void close() {
                pubSub.unsubscribe(channel);
            }
        };
    }

    public RedisSubscription subscribeRaw(String channel, RedisEventHandler<String> handler) {
        Objects.requireNonNull(channel, "channel");
        Objects.requireNonNull(handler, "handler");

        Jedis subscriber = new Jedis(config.uri());
        JedisPubSub pubSub = new JedisPubSub() {
            @Override
            public void onMessage(String channel, String message) {
                handler.handle(message);
            }
        };

        subscriberExecutor.submit(() -> {
            try (subscriber) {
                subscriber.subscribe(pubSub, channel);
            }
        });

        return new RedisSubscription() {
            @Override
            public String channel() {
                return channel;
            }

            @Override
            public void close() {
                pubSub.unsubscribe(channel);
            }
        };
    }

    @Override
    public void close() {
        publisher.close();
        subscriberExecutor.shutdownNow();
    }
}
