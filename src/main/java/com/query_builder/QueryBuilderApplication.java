package com.query_builder;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.util.TimeZone;

@SpringBootApplication
public class QueryBuilderApplication {



    public static void main(String[] args) {
        java.lang.System.setProperty("user.timezone", "UTC");

        java.util.TimeZone.setDefault(
                java.util.TimeZone.getTimeZone("UTC"));

        System.out.println("JVM Timezone: "
                + java.util.TimeZone.getDefault().getID());

        System.setProperty("user.timezone", "UTC");
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"));

        System.out.println("JVM Timezone: "
                + TimeZone.getDefault().getID());

        SpringApplication.run(QueryBuilderApplication.class, args);
    }

}
