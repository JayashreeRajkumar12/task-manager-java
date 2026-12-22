package com.example.tasks;

import java.io.File;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class TaskApplication {
    public static void main(String[] args) {
        new File("database").mkdirs();
        SpringApplication.run(TaskApplication.class, args);
    }
}
