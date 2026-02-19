package com.eduardo.ecommerce;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.scheduling.annotation.EnableAsync;

@EnableAsync
@SpringBootApplication
@EnableCaching
public class PrimerapiApplication {

	public static void main(String[] args) {
		SpringApplication.run(PrimerapiApplication.class, args);
	}

}
