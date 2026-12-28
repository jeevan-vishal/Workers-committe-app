package com.workerscommittee.committee_backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class CommitteeBackendApplication {

	public static void main(String[] args) {
		SpringApplication.run(CommitteeBackendApplication.class, args);
	}

}
