package com.classtrack;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.util.TimeZone;

@SpringBootApplication
public class ClassTrackApplication {

    static {
        // Timestamps are stored in UTC. School-local dates come from the Clock bean.
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
    }

    public static void main(String[] args) {
        SpringApplication.run(ClassTrackApplication.class, args);
    }
}
