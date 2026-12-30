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
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.web.client.RestClient;
import com.fasterxml.jackson.databind.JsonNode;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.security.MessageDigest;
import static java.nio.charset.StandardCharsets.UTF_8;

@RestController @ConditionalOnProperty(name="unit",havingValue="payments")
@RequestMapping("/api/payments")
class Payments extends Store {
 @Autowired ApplicationEventPublisher publisher;
 final String key=System.getenv("RAZORPAY_KEY_ID"),secret=System.getenv("RAZORPAY_KEY_SECRET");
 RestClient provider(){
  require(key!=null&&key.startsWith("rzp_test_")&&secret!=null,"Configure test keys");
  return RestClient.builder().baseUrl("https://api.razorpay.com/v1").defaultHeaders(h->h.setBasicAuth(key,secret)).build();
 }
 Pass pending(Long id,Principal p){
  var t=passes.findLockedById(id).orElseThrow();allow(t.attendee==uid(p));
  require(!paid(t)&&active(t)&&events.findById(t.eventId).orElseThrow().starts.isAfter(Instant.now()),"Reservation expired or completed");return t;
 }
 boolean demo(Pass t){return t.amount==0||key==null||key.isBlank();}
 @Transactional @PostMapping("/{id}/order") Map<String,Object> order(@PathVariable Long id,Principal p){
  var t=pending(id,p);
  if(demo(t))return Map.of("mode",t.amount==0?"Free":"Simulation");
  if(t.orderRef==null)t.orderRef=provider().post().uri("/orders").body(Map.of("amount",t.amount*100,"currency","INR","receipt","ticket_"+id)).retrieve().body(JsonNode.class).get("id").asText();
  return Map.of("mode","Razorpay test","order_id",t.orderRef,"key",key,"amount",t.amount*100);
 }
 record Proof(String razorpay_payment_id,String razorpay_signature){}
 @Transactional @PostMapping("/{id}/confirm") Pass confirm(@PathVariable Long id,Principal p,@RequestBody Proof proof)throws Exception{
  var t=pending(id,p);
  if(demo(t))t.paymentRef=(t.amount==0?"FREE-":"DEMO-")+id;
  else{
   String ref=proof.razorpay_payment_id;
   require(t.orderRef!=null&&ref!=null&&ref.matches("pay_[a-zA-Z0-9]+")&&proof.razorpay_signature!=null,"Missing payment details");
   var mac=Mac.getInstance("HmacSHA256");mac.init(new SecretKeySpec(secret.getBytes(UTF_8),"HmacSHA256"));
   var signature=HexFormat.of().formatHex(mac.doFinal((t.orderRef+"|"+ref).getBytes(UTF_8)));
   require(MessageDigest.isEqual(signature.getBytes(UTF_8),proof.razorpay_signature.getBytes(UTF_8)),"Invalid payment signature");
   var payment=provider().get().uri("/payments/{id}",ref).retrieve().body(JsonNode.class);
   require(payment.path("status").asText().equals("captured")&&payment.path("order_id").asText().equals(t.orderRef)&&payment.path("amount").asInt()==t.amount*100&&payment.path("currency").asText().equals("INR"),"Payment capture pending or mismatched");
   t.paymentRef=ref;
  }
  require(active(t),"Hold expired");t.status="PAID";t.code=UUID.randomUUID().toString();
  publisher.publishEvent(new Activity(t.attendee,"Booking confirmed. Your QR pass #"+id+" is ready."));return t;
 }
}
