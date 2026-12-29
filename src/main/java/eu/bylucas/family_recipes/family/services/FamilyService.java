package eu.bylucas.family_recipes.family.services;

import eu.bylucas.family_recipes.family.dtos.CreateFamilyRequest;
import eu.bylucas.family_recipes.family.dtos.FamilyResponse;
import eu.bylucas.family_recipes.family.models.FamilyEntity;
import eu.bylucas.family_recipes.family.models.FamilyUserEntity;
import eu.bylucas.family_recipes.family.repositories.FamilyRepository;
import eu.bylucas.family_recipes.family.repositories.FamilyUserRepository;
import eu.bylucas.family_recipes.users.exceptions.UserNotFoundException;
import eu.bylucas.family_recipes.users.models.UserEntity;
import eu.bylucas.family_recipes.users.repositories.UserRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class FamilyService {

  private final FamilyUserRepository familyUserRepository;
  private final UserRepository userRepository;
  private final FamilyRepository familyRepository;
  private final JoinCodeGenerator joinCodeGenerator;

  @Transactional
  public FamilyResponse createFamily(UUID userId, CreateFamilyRequest request) {
    UserEntity user =
        userRepository.findById(userId).orElseThrow(() -> new UserNotFoundException(userId));
    String code;

    do {
      code = joinCodeGenerator.generate();
    } while (familyRepository.existsByJoinCode(code));

    FamilyEntity family = new FamilyEntity();
    family.setName(request.name());
    family.setJoinCode(code);
    familyRepository.save(family);

    FamilyUserEntity familyUser = new FamilyUserEntity();
    familyUser.setFamily(family);
    familyUser.setUser(user);
    familyUserRepository.save(familyUser);

    return new FamilyResponse(family.getId(), family.getName(), family.getJoinCode());
  }
}
