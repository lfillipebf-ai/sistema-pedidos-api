package br.com.luisfillipe.pedidos;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import br.com.luisfillipe.pedidos.model.UserAccount;
import br.com.luisfillipe.pedidos.model.UserRole;
import br.com.luisfillipe.pedidos.repository.UserRepository;

@SpringBootApplication
public class PedidosApplication {
    public static void main(String[] args){SpringApplication.run(PedidosApplication.class,args);}
    @Bean CommandLineRunner bootstrapAdmin(UserRepository users,PasswordEncoder encoder,@Value("${ADMIN_EMAIL:}") String email,@Value("${ADMIN_PASSWORD:}") String password){return args->{if(email.isBlank()&&password.isBlank())return;if(email.isBlank()||password.length()<12)throw new IllegalStateException("Configure ADMIN_EMAIL e ADMIN_PASSWORD (mínimo 12 caracteres) juntos.");if(!users.existsByEmailIgnoreCase(email))users.save(new UserAccount(email.trim().toLowerCase(),encoder.encode(password),UserRole.ADMIN));};}
}
