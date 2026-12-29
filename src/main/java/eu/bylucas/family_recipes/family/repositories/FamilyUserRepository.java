package eu.bylucas.family_recipes.family.repositories;

import eu.bylucas.family_recipes.family.models.FamilyUserEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface FamilyUserRepository extends JpaRepository<FamilyUserEntity, UUID> {}
