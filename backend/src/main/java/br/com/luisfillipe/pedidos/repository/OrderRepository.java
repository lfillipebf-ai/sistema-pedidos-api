package br.com.luisfillipe.pedidos.repository;

import br.com.luisfillipe.pedidos.model.OrderEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface OrderRepository extends JpaRepository<OrderEntity, Long> {
    Page<OrderEntity> findAllByCustomerId(Long customerId, Pageable pageable);
    @EntityGraph(attributePaths = {"customer", "items", "items.product"})
    @Query("select distinct o from OrderEntity o")
    List<OrderEntity> findAllWithDetails();

    @EntityGraph(attributePaths = {"customer", "items", "items.product"})
    @Query("select o from OrderEntity o where o.id = :id")
    Optional<OrderEntity> findWithDetailsById(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from OrderEntity o where o.id = :id")
    Optional<OrderEntity> findByIdForUpdate(@Param("id") Long id);

    @EntityGraph(attributePaths = {"customer", "items", "items.product"})
    @Query("select distinct o from OrderEntity o where o.customer.id = :customerId")
    List<OrderEntity> findAllWithDetailsByCustomerId(@Param("customerId") Long customerId);
}
