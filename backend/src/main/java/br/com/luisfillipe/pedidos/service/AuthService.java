package br.com.luisfillipe.pedidos.service;
import br.com.luisfillipe.pedidos.dto.*;import br.com.luisfillipe.pedidos.exception.ConflictException;import br.com.luisfillipe.pedidos.model.*;import br.com.luisfillipe.pedidos.repository.UserRepository;import br.com.luisfillipe.pedidos.security.JwtService;
import org.springframework.beans.factory.annotation.Value;import org.springframework.security.authentication.BadCredentialsException;import org.springframework.security.crypto.password.PasswordEncoder;import org.springframework.stereotype.Service;import org.springframework.transaction.annotation.Transactional;
@Service public class AuthService {
 private final UserRepository users;private final PasswordEncoder encoder;private final JwtService jwt;private final long ttl;
 public AuthService(UserRepository users,PasswordEncoder encoder,JwtService jwt,@Value("${JWT_EXPIRATION_MINUTES:60}") long ttl){this.users=users;this.encoder=encoder;this.jwt=jwt;this.ttl=ttl;}
 @Transactional public AuthResponse register(RegisterRequest r){String email=r.email().trim().toLowerCase();if(users.existsByEmailIgnoreCase(email))throw new ConflictException("Já existe uma conta com este e-mail.");UserAccount u=users.save(new UserAccount(email,encoder.encode(r.password()),UserRole.OPERATOR));return response(u);}
 @Transactional(readOnly=true) public AuthResponse login(LoginRequest r){UserAccount u=users.findByEmailIgnoreCase(r.email().trim()).orElseThrow(()->new BadCredentialsException("E-mail ou senha inválidos."));if(!u.isEnabled()||!encoder.matches(r.password(),u.getPasswordHash()))throw new BadCredentialsException("E-mail ou senha inválidos.");return response(u);}
 private AuthResponse response(UserAccount u){return new AuthResponse(jwt.generate(u),"Bearer",ttl*60,u.getEmail(),u.getRole().name());}
}
