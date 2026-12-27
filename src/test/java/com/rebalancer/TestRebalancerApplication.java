package com.rebalancer;

import org.springframework.boot.SpringApplication;

public class TestRebalancerApplication {

	public static void main(String[] args) {
		SpringApplication.from(RebalancerApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
