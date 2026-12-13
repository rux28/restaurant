package ro.upt.ssd.restaurant.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import ro.upt.ssd.restaurant.entity.RestaurantTable;

import java.util.List;
import java.util.Optional;

@Repository
public interface RestaurantTableRepository extends JpaRepository<RestaurantTable, Long> {
    List<RestaurantTable> findByArchivedFalse();

    Optional<RestaurantTable> findByIdAndArchivedFalse(Long id);

    boolean existsByNumberAndArchivedFalse(Integer number);

    boolean existsByNumberAndArchivedFalseAndIdNot(Integer number, Long id);

    // Row lock while booking, so two clients can't reserve the same table for the same time
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from restaurant_tables t where t.id = :id")
    Optional<RestaurantTable> findByIdForUpdate(@Param("id") Long id);
}
