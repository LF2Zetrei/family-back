package eu.bylucas.family_recipes.family.repositories;

import eu.bylucas.family_recipes.family.models.FamilyEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface FamilyRepository extends JpaRepository<FamilyEntity, UUID> {
  boolean existsByJoinCode(String joinCode);
}
