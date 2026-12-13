package ro.upt.ssd.restaurant.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import ro.upt.ssd.restaurant.entity.DineInOrder;
import ro.upt.ssd.restaurant.enums.DineInOrderStatus;

import java.util.List;
import java.util.Optional;

@Repository
public interface DineInOrderRepository extends JpaRepository<DineInOrder, Long> {
    Optional<DineInOrder> findByTableIdAndStatus(Long tableId, DineInOrderStatus status);

    boolean existsByTableIdAndStatus(Long tableId, DineInOrderStatus status);

    // Ids of tables with an open order = occupied tables
    @Query("select o.table.id from dine_in_orders o where o.status = :status")
    List<Long> findTableIdsByStatus(@Param("status") DineInOrderStatus status);
}
