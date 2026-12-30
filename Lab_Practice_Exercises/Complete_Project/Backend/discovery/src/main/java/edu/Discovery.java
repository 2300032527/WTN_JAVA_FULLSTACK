package edu;

import org.springframework.boot.*;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.netflix.eureka.server.EnableEurekaServer;

@SpringBootApplication
@EnableEurekaServer
public class Discovery {

  public static void main(String[] args) {
    SpringApplication.run(Discovery.class, args);
  }
}
