package br.com.luisfillipe.pedidos.repository;
import br.com.luisfillipe.pedidos.model.Payment;import jakarta.persistence.LockModeType;import org.springframework.data.jpa.repository.*;import org.springframework.data.repository.query.Param;import java.util.Optional;
public interface PaymentRepository extends JpaRepository<Payment,Long>{
 Optional<Payment> findByIdempotencyKey(String key);Optional<Payment> findFirstByOrderIdOrderByCreatedAtDesc(Long orderId);
 @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select p from Payment p where p.id=:id") Optional<Payment> findByIdForUpdate(@Param("id") Long id);
}
