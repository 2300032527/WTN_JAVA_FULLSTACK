package gather;
import java.util.*;
import java.time.*;
import java.security.Principal;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.*;
import org.springframework.web.server.ResponseStatusException;
import jakarta.validation.*;
import jakarta.validation.constraints.*;
import static gather.App.*;
import com.google.zxing.*;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import java.io.ByteArrayOutputStream;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
record Activity(Long user,String text){}
@Component class Publisher {
 @Autowired KafkaTemplate<String,String> kafka;
 @TransactionalEventListener public void publish(Activity a){
  kafka.send("activity",UUID.randomUUID().toString(),a.user()+"|"+a.text());
 }
}
@RestController @ConditionalOnProperty(name="unit",havingValue="tickets") @RequestMapping("/api/tickets")
class Tickets extends Store {
 @PostMapping("/{id}") @Transactional Pass hold(@PathVariable Long id,Principal p){
  var e=events.findLockedById(id).orElseThrow();
  require(e.status.equals("LIVE")&&e.starts.isAfter(Instant.now()),"Event closed");
  var list=passes.findByEventId(id).stream().filter(Store::active).toList();
  for(var t:list)if(t.attendee==uid(p)){require(!paid(t),"You already have a ticket");return t;}
  require(list.size()<e.capacity,"Sold out");
  var t=new Pass();t.attendee=uid(p);t.amount=e.price;t.eventId=id;t.created=Instant.now();t.status="HELD";return passes.save(t);
 }
 @GetMapping List<?> mine(Principal p){return passes.findByAttendeeOrderByIdDesc(uid(p)).stream().map(t->Map.of("ticket",t,"event",events.findById(t.eventId).orElseThrow(),"active",active(t))).toList();}
 @GetMapping(value="/{id}/qr",produces="image/png") byte[] qr(@PathVariable Long id,Principal p)throws Exception{
  var t=passes.findById(id).orElseThrow();allow(t.attendee==uid(p)&&paid(t));return png(t.code);
 }
 static byte[] png(String code)throws Exception{
  var out=new ByteArrayOutputStream();MatrixToImageWriter.writeToStream(new MultiFormatWriter().encode(code,BarcodeFormat.QR_CODE,340,340),"PNG",out);return out.toByteArray();
 }
}
@RestController @ConditionalOnProperty(name="unit",havingValue="checkin")
class Entry extends Store {
 @Autowired ApplicationEventPublisher publisher;
 @PostMapping("/api/checkin/{id}") @Transactional Map<String,String> check(@PathVariable Long id,@RequestParam String code,Principal p){
  owner(p,events.findById(id).orElseThrow());var t=passes.findByCode(code).orElseThrow();
  require(t.eventId.equals(id)&&paid(t),"Wrong event or invalid pass");require(t.checked==null,"Already checked in");
  t.checked=Instant.now();publisher.publishEvent(new Activity(t.attendee,"Entry confirmed for ticket #"+t.id));
  return Map.of("name",accounts.findById(t.attendee).orElseThrow().name);
 }
}
@RestController @ConditionalOnProperty(name="unit",havingValue="notifications")
class Inbox {
 @Autowired Notices notices;
 @KafkaListener(topics="activity") public void receive(org.apache.kafka.clients.consumer.ConsumerRecord<String,String> r){
  if(notices.existsByMessageId(r.key()))return;
  String[] fields=r.value().split("[|]",2);var n=new Notice();n.messageId=r.key();n.recipient=Long.valueOf(fields[0]);n.message=fields[1];n.created=Instant.now();notices.save(n);
 }
 @GetMapping("/api/notifications") List<Notice> list(Principal p){return notices.findTop50ByRecipientOrderByIdDesc(uid(p));}
}
