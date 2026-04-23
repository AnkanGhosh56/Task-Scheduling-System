package com.infosys.schedularservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
@SpringBootApplication
public class SchedularServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(SchedularServiceApplication.class, args);
	}

}
