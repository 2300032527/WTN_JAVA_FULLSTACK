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
import org.springframework.web.multipart.MultipartFile;
abstract class Store {
 @Autowired Events events;
 @Autowired Passes passes;
 @Autowired Categories categories;
 @Autowired Accounts accounts;
 static boolean paid(Pass t){return "PAID".equals(t.status);}
 static boolean active(Pass t){return paid(t)||("HELD".equals(t.status)&&t.created.plusSeconds(900).isAfter(Instant.now()));}
 static void owner(Principal p,ShowEvent e){allow(admin()||e.owner==uid(p));}
 Map<String,Object> summary(ShowEvent e){
  var list=passes.findByEventId(e.id);
  return Map.of("event",e,"left",e.capacity-list.stream().filter(Store::active).count(),"sold",list.stream().filter(Store::paid).count(),"checked",list.stream().filter(t->t.checked!=null).count());
 }
}
@RestController @RequestMapping("/api/events") @ConditionalOnProperty(name="unit",havingValue="events")
class Catalog extends Store {
 @GetMapping List<?> live(){return events.findAll().stream().filter(e->e.status.equals("LIVE")&&e.starts.isAfter(Instant.now())).sorted(Comparator.comparing(e->e.starts)).map(this::summary).toList();}
 @GetMapping("/categories") List<Category> cats(){return categories.findAll();}
 @PostMapping("/categories") Category category(@RequestParam String name,@RequestParam(required=false) Long id){
  require(!name.isBlank()&&name.length()<40,"Invalid category");var c=id==null?new Category():categories.findById(id).orElseThrow();c.name=name.strip();return categories.save(c);
 }
 @DeleteMapping("/categories/{id}") void remove(@PathVariable Long id){require(!events.existsByCategory(id),"Category in use");categories.deleteById(id);}
 record Form(Long id,@NotBlank @Size(max=100) String title,@NotBlank @Size(max=150) String venue,@NotBlank @Size(max=3000) String description,@NotNull Long category,@NotNull @Future Instant starts,@Min(1) @Max(100000) int capacity,@Min(0) @Max(100000) int price){}
 @PostMapping @Transactional ShowEvent save(@Valid @RequestBody Form f,Principal p){
  var e=f.id==null?new ShowEvent():events.findLockedById(f.id).orElseThrow();
  if(e.id==null)e.owner=uid(p);else{owner(p,e);require(passes.findByEventId(e.id).stream().noneMatch(Store::active),"Bookings have started. Event details are locked.");}
  require(categories.existsById(f.category),"Unknown category");
  e.title=f.title;e.venue=f.venue;e.category=f.category;e.description=f.description;e.starts=f.starts;e.capacity=f.capacity;e.price=f.price;e.status="PENDING";return events.save(e);
 }
 @PostMapping("/{id}/banner") @Transactional void upload(@PathVariable Long id,Principal p,@RequestParam MultipartFile file)throws Exception{
  var e=events.findLockedById(id).orElseThrow();owner(p,e);require(e.status.equals("PENDING"),"Edit before uploading");
  byte[] b=file.getBytes();require(b.length>8&&jpeg(b),"Use a JPEG or PNG image");e.banner=b;e.uploaded=true;
 }
 boolean jpeg(byte[] b){return (b[0]==-1&&b[1]==-40)||(b[0]==-119&&b[1]==80&&b[2]==78&&b[3]==71);}
 @GetMapping("/{id}/banner") ResponseEntity<byte[]> banner(@PathVariable Long id){
  var b=events.findById(id).orElseThrow().banner;require(b!=null,"No image");return ResponseEntity.ok().contentType(b[0]==-1?MediaType.IMAGE_JPEG:MediaType.IMAGE_PNG).body(b);
 }
 @PutMapping("/{id}/review") @Transactional void review(@PathVariable Long id,@RequestParam String status){
  var e=events.findLockedById(id).orElseThrow();require(e.status.equals("PENDING")&&Set.of("LIVE","REJECTED").contains(status),"Invalid review");e.status=status;
 }
 @DeleteMapping("/{id}") @Transactional void delete(@PathVariable Long id,Principal p){
  var e=events.findLockedById(id).orElseThrow();owner(p,e);require(passes.findByEventId(id).isEmpty(),"Booking history exists");events.delete(e);
 }
}
@RestController @RequestMapping("/api/organizers") @ConditionalOnProperty(name="unit",havingValue="organizers")
class Reports extends Store {
 @GetMapping List<?> dashboard(Principal p){return events.findAll().stream().filter(e->admin()||e.owner==uid(p)).map(this::summary).toList();}
 @GetMapping("/{id}") List<?> report(@PathVariable Long id,Principal p){
  owner(p,events.findById(id).orElseThrow());
  return passes.findByEventId(id).stream().filter(Store::paid).map(t->{var a=accounts.findById(t.attendee).orElseThrow();return Map.of("ticket",t.id,"name",a.name,"email",a.email,"amount",t.amount,"booked",t.created,"attendance",t.checked==null?"Absent":t.checked.toString());}).toList();
 }
}
