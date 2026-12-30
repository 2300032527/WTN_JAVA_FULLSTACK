package edu;

import java.nio.file.*;
import org.springframework.kafka.test.EmbeddedKafkaKraftBroker;

public class Broker {

  public static void main(String[] args) throws Exception {
    var kafka = new EmbeddedKafkaKraftBroker(1, 1, "student-events");
    kafka.brokerProperty("offsets.topic.num.partitions", "1");
    kafka.afterPropertiesSet();
    Runtime.getRuntime().addShutdownHook(new Thread(kafka::destroy));
    Files.writeString(Path.of("runtime/broker.txt"), kafka.getBrokersAsString());
    Thread.currentThread().join();
  }
}
