package gather;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.time.Instant;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
class BookingTest {
 @Test void expiry(){Pass p=new Pass();p.created=Instant.now().minusSeconds(901);p.status="HELD";assertFalse(Store.active(p));p.status="PAID";assertTrue(Store.active(p));}
 @Test void soldOut(){
  Tickets t=new Tickets();t.events=mock(Events.class);t.passes=mock(Passes.class);
  var e=new ShowEvent();e.capacity=1;e.status="LIVE";e.starts=Instant.now().plusSeconds(3600);
  when(t.events.findLockedById(1L)).thenReturn(Optional.of(e));
  var first=new Pass();first.status="PAID";first.attendee=2L;
  when(t.passes.findByEventId(1L)).thenReturn(List.of(first));
  assertThrows(ResponseStatusException.class,()->t.hold(1L,()->"3"));verify(t.passes,never()).save(any());
 }
 @Test void qrRoundTrip()throws Exception{
  var code=UUID.randomUUID().toString();
  var source=new com.google.zxing.client.j2se.BufferedImageLuminanceSource(javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(Tickets.png(code))));
  assertEquals(code,new com.google.zxing.qrcode.QRCodeReader().decode(new com.google.zxing.BinaryBitmap(new com.google.zxing.common.HybridBinarizer(source))).getText());
 }
}
