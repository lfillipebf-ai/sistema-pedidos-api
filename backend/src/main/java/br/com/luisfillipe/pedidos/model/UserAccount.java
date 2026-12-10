package br.com.luisfillipe.pedidos.model;
import jakarta.persistence.*;
import java.time.OffsetDateTime;
@Entity @Table(name="users", uniqueConstraints=@UniqueConstraint(name="uk_users_email", columnNames="email"))
public class UserAccount {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(nullable=false,length=180) private String email;
 @Column(name="password_hash",nullable=false,length=100) private String passwordHash;
 @Enumerated(EnumType.STRING) @Column(nullable=false,length=20) private UserRole role;
 @Column(nullable=false) private boolean enabled=true;
 @Column(name="created_at",nullable=false,updatable=false) private OffsetDateTime createdAt;
 @PrePersist void onCreate(){createdAt=OffsetDateTime.now();}
 protected UserAccount(){}
 public UserAccount(String email,String passwordHash,UserRole role){this.email=email;this.passwordHash=passwordHash;this.role=role;}
 public Long getId(){return id;} public String getEmail(){return email;} public String getPasswordHash(){return passwordHash;} public UserRole getRole(){return role;} public boolean isEnabled(){return enabled;}
}
