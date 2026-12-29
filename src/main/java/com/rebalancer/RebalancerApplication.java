package com.rebalancer;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
@SpringBootApplication
public class RebalancerApplication {

	public static void main(String[] args) {
		SpringApplication.run(RebalancerApplication.class, args);
	}

}
