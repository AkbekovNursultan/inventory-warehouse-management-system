package kg.iwu.warehouse.auth;

import java.util.Optional;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;

public interface UserRepository extends JpaRepository<UserEntity, Long> {
    @EntityGraph(attributePaths = "roles")
    Optional<UserEntity> findByUsername(String username);

    boolean existsByUsername(String username);

    long count();

    @Query("select count(distinct user.id) from UserEntity user join user.roles role "
            + "where user.active = true and role.name = :roleName")
    long countActiveUsersWithRole(@Param("roleName") String roleName);
}
