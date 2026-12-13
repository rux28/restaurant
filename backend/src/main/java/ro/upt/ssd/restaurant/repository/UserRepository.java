package ro.upt.ssd.restaurant.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import ro.upt.ssd.restaurant.entity.User;
import ro.upt.ssd.restaurant.enums.Role;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByFirebaseUid(String firebaseUid);

    Optional<User> findByEmailIgnoreCase(String email);

    List<User> findByRoleInOrderByNameAscEmailAsc(Collection<Role> roles);
}
