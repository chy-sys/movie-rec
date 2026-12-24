package com.example.movierec;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.example.movierec.mapper")
public class MovieRecApplication {

    public static void main(String[] args) {
        SpringApplication.run(MovieRecApplication.class, args);
    }
}
