package br.com.luisfillipe.pedidos.repository;

import br.com.luisfillipe.pedidos.model.OrderEntity;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<OrderEntity,Long> {
    @EntityGraph(attributePaths={"customer","items","items.product"})
    List<OrderEntity> findAllWithDetails();
    @EntityGraph(attributePaths={"customer","items","items.product"})
    Optional<OrderEntity> findWithDetailsById(Long id);
    @EntityGraph(attributePaths={"customer","items","items.product"})
    List<OrderEntity> findAllWithDetailsByCustomerId(Long customerId);
}
