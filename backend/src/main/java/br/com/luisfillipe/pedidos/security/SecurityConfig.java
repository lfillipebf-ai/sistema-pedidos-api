package br.com.luisfillipe.pedidos.security;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.util.Base64;
@Configuration @EnableMethodSecurity
public class SecurityConfig {
 @Bean PasswordEncoder passwordEncoder(){return new BCryptPasswordEncoder(12);}
 @Bean JwtDecoder jwtDecoder(@Value("${JWT_SECRET}") String secret){
  byte[] key=secret.getBytes(java.nio.charset.StandardCharsets.UTF_8);
  if(key.length<32) throw new IllegalStateException("JWT_SECRET deve conter pelo menos 32 bytes.");
  SecretKey secretKey=new SecretKeySpec(key,"HmacSHA256");
  return NimbusJwtDecoder.withSecretKey(secretKey).macAlgorithm(MacAlgorithm.HS256).build();
 }
 @Bean JwtAuthenticationConverter jwtAuthenticationConverter(){JwtGrantedAuthoritiesConverter authorities=new JwtGrantedAuthoritiesConverter();authorities.setAuthoritiesClaimName("role");authorities.setAuthorityPrefix("ROLE_");JwtAuthenticationConverter converter=new JwtAuthenticationConverter();converter.setJwtGrantedAuthoritiesConverter(authorities);return converter;}
 @Bean SecurityFilterChain securityFilterChain(HttpSecurity http,JwtAuthenticationConverter converter)throws Exception{
  return http.csrf(csrf->csrf.disable()).sessionManagement(s->s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
   .authorizeHttpRequests(a->a.requestMatchers("/api/auth/**","/actuator/health").permitAll()
    .requestMatchers(HttpMethod.GET,"/api/customers/**").hasAnyRole("ADMIN","OPERATOR")
    .requestMatchers(HttpMethod.GET,"/api/products/**").hasAnyRole("ADMIN","OPERATOR")
    .requestMatchers(HttpMethod.GET,"/api/orders/**").hasAnyRole("ADMIN","OPERATOR")
    .requestMatchers(HttpMethod.POST,"/api/orders").hasAnyRole("ADMIN","OPERATOR")
    .requestMatchers(HttpMethod.GET,"/api/payments/**").hasAnyRole("ADMIN","OPERATOR")
    .requestMatchers(HttpMethod.POST,"/api/payments/orders/**").hasAnyRole("ADMIN","OPERATOR")
    .anyRequest().hasRole("ADMIN"))
   .oauth2ResourceServer(o->o.jwt(j->j.jwtAuthenticationConverter(converter)))
   .build();
 }
}
