package com.myweb.backend;

import com.myweb.backend.consumer.WebSocketServer;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class BackendApplication {
    public static void main(String[] args) {
        WebSocketServer.gamePool.start();
        SpringApplication.run(BackendApplication.class, args);
    }
}
