package com.neighbourlink.orders;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
@SpringBootApplication(scanBasePackages = "com.neighbourlink")
public class OrderServiceApplication {
  public static void main(String[] args) { SpringApplication.run(OrderServiceApplication.class, args); }
}
