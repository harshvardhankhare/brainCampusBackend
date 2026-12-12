package com.braincampus;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;

@SpringBootApplication
@EnableCaching
public class BraincampusBackendApplication {
    // mvnw.cmd spring-boot:run
	public static void main(String[] args) {
		SpringApplication.run(BraincampusBackendApplication.class, args);
	}

}
