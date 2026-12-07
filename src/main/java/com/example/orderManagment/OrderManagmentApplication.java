package com.example.orderManagment;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

@SpringBootApplication
@EnableJpaAuditing
public class OrderManagmentApplication {

	public static void main(String[] args) {
		SpringApplication.run(OrderManagmentApplication.class, args);
	}

}
