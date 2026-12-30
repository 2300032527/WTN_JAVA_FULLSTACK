package gather;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import com.fasterxml.jackson.annotation.JsonIgnore;

@MappedSuperclass
abstract class Row {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
}
@Entity class Account extends Row {
 public String name,role;
 @Column(unique=true) public String email;
 @JsonIgnore public String password;
}
@Entity class Category extends Row {
 @Column(unique=true) public String name;
}
@Entity class ShowEvent extends Row {
 public String title,venue,status;
 @Column(length=3000) public String description;
 public Long owner,category;
 public Instant starts;
 public int capacity,price;
 @JsonIgnore @Lob @Column(columnDefinition="longblob") public byte[] banner;
 public boolean uploaded;
}
@Entity class Pass extends Row {
 public Long attendee,eventId;
 public int amount;
 public String status,orderRef;
 @Column(unique=true) public String paymentRef;
 @Column(unique=true) public String code;
 public Instant created,checked;
}
@Entity class Notice extends Row {
 public Long recipient;
 public String message;
 @Column(unique=true) public String messageId;
 public Instant created;
}
interface Accounts extends JpaRepository<Account,Long> { Optional<Account> findByEmail(String email); List<Account> findByRole(String role); }
interface Categories extends JpaRepository<Category,Long> {Optional<Category> findByName(String name);}
interface Events extends JpaRepository<ShowEvent,Long> {
 @Lock(LockModeType.PESSIMISTIC_WRITE) Optional<ShowEvent> findLockedById(Long id);
 boolean existsByCategory(Long category);
}
interface Passes extends JpaRepository<Pass,Long> {
 @Lock(LockModeType.PESSIMISTIC_WRITE) Optional<Pass> findLockedById(Long id);
 @Lock(LockModeType.PESSIMISTIC_WRITE) Optional<Pass> findByCode(String code);
 List<Pass> findByEventId(Long id);
 List<Pass> findByAttendeeOrderByIdDesc(Long id);
}
interface Notices extends JpaRepository<Notice,Long>{ List<Notice> findTop50ByRecipientOrderByIdDesc(Long recipient); boolean existsByMessageId(String id); }
