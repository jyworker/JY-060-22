package com.myweb.backend.config.health;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.actuate.health.AbstractHealthIndicator;
import org.springframework.boot.actuate.health.Health;
import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

@Component
public class RedisHealthIndicator extends AbstractHealthIndicator {

    @Autowired
    private RedisTemplate<String, String> redisTemplate;

    @Override
    protected void doHealthCheck(Health.Builder builder) throws Exception {
        try {
            RedisConnection connection = redisTemplate.getConnectionFactory().getConnection();
            String result = connection.ping();
            builder.up()
                    .withDetail("ping", result)
                    .withDetail("version", connection.info("server").getProperty("redis_version"));
            connection.close();
        } catch (Exception e) {
            builder.down()
                    .withDetail("error", e.getMessage());
        }
    }
}
