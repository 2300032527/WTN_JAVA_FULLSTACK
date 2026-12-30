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
import io.jsonwebtoken.Jwts;
import org.springframework.boot.CommandLineRunner;
@RestController @ConditionalOnProperty(name="unit",havingValue="auth")
@RequestMapping("/api/auth")
class Identity implements CommandLineRunner {
 @Autowired Accounts users;
 @Autowired Categories categories;
 @Autowired Events events;
 record Login(@NotBlank @Email @Size(max=160) String email,@Size(min=8,max=64) @NotNull String password){}
 record Signup(@NotBlank @Size(max=80) String name,@Valid @NotNull Login login,@NotNull @Pattern(regexp="USER|ORGANIZER") String role){}
 @PostMapping("/register") Account register(@Valid @RequestBody Signup s){
  Account a=new Account();a.email=s.login.email.toLowerCase(Locale.ROOT);a.name=s.name.trim();a.password=hash.encode(s.login.password);a.role=s.role;return users.save(a);
 }
 @PostMapping("/login") Map<String,Object> login(@Valid @RequestBody Login l){
  var a=users.findByEmail(l.email.toLowerCase(Locale.ROOT)).orElse(null);
  require(a!=null&&hash.matches(l.password,a.password)&&!"BLOCKED".equals(a.role),"Invalid credentials or account disabled");
  return Map.of("user",a,"token",Jwts.builder().subject(a.id.toString()).claim("role",a.role).expiration(Date.from(Instant.now().plusSeconds(28800))).signWith(key()).compact());
 }
 @Transactional public void run(String...args){
  if(users.count()>0)return;
  for(String role:List.of("ADMIN","ORGANIZER","USER"))register(new Signup(switch(role){case "ADMIN"->"Admin";case "USER"->"Ananya Rao";default->"Studio North";},new Login(role.toLowerCase()+"@gather.test",System.getenv("DEMO_PASS")),role));
  long owner=users.findByRole("ORGANIZER").getFirst().id;
  int i=0;
  for(String item:List.of("Technology|Future Stack Conference|HITEX, Hyderabad|Hands-on labs in Java, cloud infrastructure and AI, followed by a student project showcase.","Music|After Hours Live|Indiranagar, Bengaluru|An intimate live session with independent artists and an acoustic closing set.","Design|Type & Form|Kala Ghoda, Mumbai|Explore lettering, grids and poster design in a guided studio workshop.","Business|Founders Forum|T-Hub, Hyderabad|Meet early-stage founders and pitch your idea to mentors.","Arts|Clay Club|Adyar, Chennai|Make and glaze a small ceramic bowl. Materials are included.","Sports|Sunrise 5K|Cubbon Park, Bengaluru|A community run for all levels with a guided warm-up.")){
   String[] f=item.split("[|]"); Category c=new Category();c.name=f[0];ShowEvent e=new ShowEvent();e.category=categories.save(c).id;e.title=f[1];e.venue=f[2];e.description=f[3];e.status="LIVE";e.owner=owner;e.price=new int[]{499,799,350,0,600,200}[i];e.capacity=120;e.starts=LocalDate.now().plusDays(8+5*i++).atTime(10,0).atZone(ZoneId.systemDefault()).toInstant();events.save(e);
  }
 }
}
@RestController @ConditionalOnProperty(name="unit",havingValue="users")
@RequestMapping("/api/users")
class Profiles {
 @Autowired Accounts users;
 @GetMapping("/me") Account me(Principal p){return users.findById(uid(p)).orElseThrow();}
 @PutMapping("/me") Account edit(Principal p,@RequestParam String name){require(!name.isBlank()&&name.length()<81,"Enter a name");var u=me(p);u.name=name;return users.save(u);}
 @GetMapping("/all") List<Account> all(){return users.findAll();}
 @PutMapping("/{id}/role") Account role(Principal p,@PathVariable Long id,@RequestParam String role){
  allow(id!=uid(p)&&Set.of("USER","ORGANIZER","BLOCKED").contains(role));var u=users.findById(id).orElseThrow();allow(!u.role.equals("ADMIN"));u.role=role;return users.save(u);
 }
}
