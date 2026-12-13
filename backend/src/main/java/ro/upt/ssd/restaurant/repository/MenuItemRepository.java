package ro.upt.ssd.restaurant.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import ro.upt.ssd.restaurant.entity.MenuItem;

import java.util.List;
import java.util.Optional;

@Repository
public interface MenuItemRepository extends JpaRepository<MenuItem, Long> {
    List<MenuItem> findByArchivedFalse();

    List<MenuItem> findByArchivedFalseAndAvailableTrue();

    Optional<MenuItem> findByIdAndArchivedFalse(Long id);

    boolean existsByNameIgnoreCaseAndArchivedFalse(String name);

    boolean existsByNameIgnoreCaseAndArchivedFalseAndIdNot(String name, Long id);
}
