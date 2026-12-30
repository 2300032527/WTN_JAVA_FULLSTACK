package edu;

import static edu.App.*;

import jakarta.validation.*;
import jakarta.validation.constraints.*;
import java.security.Principal;
import java.time.*;
import java.util.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.*;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@Component
class PublishEvents {

  @Autowired
  KafkaTemplate<String, String> kafka;

  @TransactionalEventListener
  public void publish(Activity a) {
    kafka.send("student-events", UUID.randomUUID().toString(), a.recipient() + "|" + a.message());
  }
}

@RestController
@ConditionalOnProperty(name = "unit", havingValue = "notifications")
class Inbox {

  @Autowired
  Notices notices;

  @Autowired
  Accounts users;

  @KafkaListener(topics = "student-events")
  public void receive(org.apache.kafka.clients.consumer.ConsumerRecord<String, String> r) {
    if (notices.existsByEventKey(r.key())) return;
    String[] fields = r.value().split("[|]", 2);
    var n = new Notice();
    n.eventKey = r.key();
    n.recipient = Long.valueOf(fields[0]);
    n.message = fields[1];
    n.created = Instant.now();
    if (users.existsById(n.recipient)) notices.save(n);
  }

  @GetMapping("/api/notifications")
  List<Notice> messages(Principal p) {
    return notices.findTop50ByRecipientOrderByIdDesc(uid(p));
  }
}
