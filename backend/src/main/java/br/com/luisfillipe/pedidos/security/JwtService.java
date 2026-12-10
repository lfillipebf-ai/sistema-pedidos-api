package br.com.luisfillipe.pedidos.security;
import br.com.luisfillipe.pedidos.model.UserAccount;
import io.jsonwebtoken.Jwts;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
@Service
public class JwtService {
 private final SecretKey key; private final long expirationMinutes;
 public JwtService(@Value("${JWT_SECRET:}") String secret,@Value("${JWT_EXPIRATION_MINUTES:60}") long expirationMinutes){
  if(secret==null||secret.getBytes(StandardCharsets.UTF_8).length<32) throw new IllegalStateException("JWT_SECRET deve conter pelo menos 32 bytes.");
  this.key=new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8),"HmacSHA256"); this.expirationMinutes=expirationMinutes;
 }
 public String generate(UserAccount user){Instant now=Instant.now();return Jwts.builder().subject(user.getEmail()).claim("role",user.getRole().name()).issuedAt(Date.from(now)).expiration(Date.from(now.plusSeconds(expirationMinutes*60))).signWith(key,Jwts.SIG.HS256).compact();}
 public String secretForDecoder(){return java.util.Base64.getEncoder().encodeToString(key.getEncoded());}
}
