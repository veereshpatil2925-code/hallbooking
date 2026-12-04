package com.college.hallbooking;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling   // lets the server run jobs on its own (reminders, auto-cancel)
public class HallbookingApplication {

	public static void main(String[] args) {
		SpringApplication.run(HallbookingApplication.class, args);
	}

}
