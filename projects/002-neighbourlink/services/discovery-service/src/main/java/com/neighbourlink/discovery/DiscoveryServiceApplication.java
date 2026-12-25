package com.neighbourlink.discovery;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
@SpringBootApplication(scanBasePackages = "com.neighbourlink")
public class DiscoveryServiceApplication {
  public static void main(String[] args) { SpringApplication.run(DiscoveryServiceApplication.class, args); }
}
