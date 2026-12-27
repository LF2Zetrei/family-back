package eu.bylucas.family_recipes.users.services;

import static eu.bylucas.family_recipes.security.JwtUtils.getUserId;

import eu.bylucas.family_recipes.authentication.exceptions.EmailAlreadyUsedException;
import eu.bylucas.family_recipes.authentication.exceptions.InvalidCredentialsException;
import eu.bylucas.family_recipes.authentication.repositories.RefreshTokenRepository;
import eu.bylucas.family_recipes.authentication.services.JwtBlacklistService;
import eu.bylucas.family_recipes.users.dtos.DeleteAccountRequest;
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
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {
  private final UserRepository userRepository;
  private final PasswordEncoder passwordEncoder;
  private final RefreshTokenRepository refreshTokenRepository;
  private final JwtBlacklistService blacklistService;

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

    if (updateUserRequest.birthday() != null) user.setBirthday(updateUserRequest.birthday());
    if (updateUserRequest.name() != null) user.setName(updateUserRequest.name());
    userRepository.save(user);

    return toResponse(user);
  }

  @Transactional
  @Override
  public void updatePasswordById(UUID id, UpdatePasswordRequest updatePassword) {
    UserEntity user = getUserOrThrow(id);
    if (!passwordEncoder.matches(updatePassword.currentPassword(), user.getPasswordHash())) {
      throw new InvalidCredentialsException();
    }

    user.setPasswordHash(passwordEncoder.encode(updatePassword.newPassword()));
    userRepository.save(user);

    refreshTokenRepository.deleteByUserId(id);
  }

  @Transactional
  @Override
  public void updateEmailById(UUID id, UpdateEmailRequest updateEmail) {
    UserEntity user = getUserOrThrow(id);
    if (!passwordEncoder.matches(updateEmail.currentPassword(), user.getPasswordHash())) {
      throw new InvalidCredentialsException();
    }
    if (userRepository.existsByEmail(updateEmail.newEmail())) {
      throw new EmailAlreadyUsedException(updateEmail.newEmail());
    }

    user.setEmail(updateEmail.newEmail());
    userRepository.save(user);

    refreshTokenRepository.deleteByUserId(id);
  }

  @Transactional
  @Override
  public void deleteUserById(Jwt jwt, DeleteAccountRequest deleteAccountRequest) {
    UUID id = getUserId(jwt);
    UserEntity user = getUserOrThrow(id);
    if (!passwordEncoder.matches(deleteAccountRequest.currentPassword(), user.getPasswordHash())) {
      throw new InvalidCredentialsException();
    }
    userRepository.delete(user);
    blacklistService.blacklistToken(jwt.getId(), "account deleted", jwt.getExpiresAt());
  }
}
