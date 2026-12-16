package ro.upt.ssd.restaurant.repository;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import ro.upt.ssd.restaurant.entity.OrderSettlement;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public interface OrderSettlementRepository extends JpaRepository<OrderSettlement, Long> {
    @EntityGraph(attributePaths = "payments")
    Optional<OrderSettlement> findByOrderId(Long orderId);

    @EntityGraph(attributePaths = "payments")
    List<OrderSettlement> findBySettledAtGreaterThanEqualAndSettledAtLessThanOrderBySettledAtAscIdAsc(
            Instant start, Instant end);
}