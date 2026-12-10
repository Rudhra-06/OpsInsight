package com.example.opsinsight;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class OpsinsightApplication {

	public static void main(String[] args) {
		SpringApplication.run(OpsinsightApplication.class, args);
	}

}
