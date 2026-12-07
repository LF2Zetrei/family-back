package eu.bylucas.family_recipes.users.services;

import eu.bylucas.family_recipes.users.dtos.UpdateEmailRequest;
import eu.bylucas.family_recipes.users.dtos.UpdatePasswordRequest;
import eu.bylucas.family_recipes.users.dtos.UpdateUserRequest;
import eu.bylucas.family_recipes.users.dtos.UserProfileResponse;
import eu.bylucas.family_recipes.users.exceptions.UserNotFoundException;
import eu.bylucas.family_recipes.users.models.UserEntity;
import eu.bylucas.family_recipes.users.repositories.UserRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {
  private final UserRepository userRepository;

  private UserProfileResponse toResponse(UserEntity user) {
    return new UserProfileResponse(
        user.getId(), user.getName(), user.getEmail(), user.getBirthday());
  }

  private UserEntity getUserOrThrow(UUID id) {
    return userRepository.findById(id).orElseThrow(() -> new UserNotFoundException(id));
  }

  @Override
  public List<UserProfileResponse> getAllUsers() {
    List<UserEntity> users = userRepository.findAll();
    return users.stream().map(this::toResponse).toList();
  }

  @Override
  public UserProfileResponse getUserById(UUID id) {
    return toResponse(getUserOrThrow(id));
  }

  @Override
  public UserProfileResponse findByEmail(String email) {
    UserEntity user =
        userRepository.findByEmail(email).orElseThrow(() -> new UserNotFoundException(email));

    return toResponse(user);
  }

  @Override
  public List<UserProfileResponse> findByName(String name) {
    List<UserEntity> users = userRepository.findByName(name);

    return users.stream().map(this::toResponse).toList();
  }

  @Override
  public UserProfileResponse updateUserById(UUID id, UpdateUserRequest updateUserRequest) {
    UserEntity user = getUserOrThrow(id);

    if (updateUserRequest.getBirthday() != null) user.setBirthday(updateUserRequest.getBirthday());
    if (updateUserRequest.getName() != null) user.setName(updateUserRequest.getName());
    userRepository.save(user);

    return toResponse(user);
  }

  @Override
  public void updatePasswordById(UUID id, UpdatePasswordRequest updatePassword) {
    UserEntity user = getUserOrThrow(id);
  }

  @Override
  public void updateEmailById(UUID id, UpdateEmailRequest updateEmail) {
    UserEntity user = getUserOrThrow(id);
  }

  @Override
  public void deletedUserById(UUID id) {
    UserEntity user = getUserOrThrow(id);
  }
}
