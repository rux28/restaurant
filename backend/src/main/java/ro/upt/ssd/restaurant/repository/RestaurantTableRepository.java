package ro.upt.ssd.restaurant.repository;

import org.springframework.data.jpa.repository.JpaRepository;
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
}
