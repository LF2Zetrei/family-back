package eu.bylucas.family_recipes.users.services;

import eu.bylucas.family_recipes.users.dtos.UpdateEmailRequest;
import eu.bylucas.family_recipes.users.dtos.UpdatePasswordRequest;
import eu.bylucas.family_recipes.users.dtos.UpdateUserRequest;
import eu.bylucas.family_recipes.users.dtos.UserProfileResponse;
import java.util.List;
import java.util.UUID;

public interface UserService {
  List<UserProfileResponse> getAllUsers();

  UserProfileResponse getUserById(UUID id);

  UserProfileResponse findByEmail(String email);

  List<UserProfileResponse> findByName(String name);

  UserProfileResponse updateUserById(UUID id, UpdateUserRequest updatedUser);

  void updatePasswordById(UUID id, UpdatePasswordRequest updatePassword);

  void updateEmailById(UUID id, UpdateEmailRequest updateEmail);

  void deletedUserById(UUID id);
}
