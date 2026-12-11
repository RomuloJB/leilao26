package com.ifpr.leilao26;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class Leilao26Application {

	public static void main(String[] args) {
		SpringApplication.run(Leilao26Application.class, args);
	}

}
