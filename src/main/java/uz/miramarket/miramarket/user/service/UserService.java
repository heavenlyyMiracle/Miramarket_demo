package uz.miramarket.miramarket.user.service;

import jakarta.transaction.Transactional;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import uz.miramarket.miramarket.auth.service.TokenService;
import uz.miramarket.miramarket.common.exception.exceptions.EmailChangeException;
import uz.miramarket.miramarket.common.exception.exceptions.PasswordChangeException;
import uz.miramarket.miramarket.user.dto.EmailChangeRequest;
import uz.miramarket.miramarket.user.dto.PasswordChangeRequest;
import uz.miramarket.miramarket.user.dto.UserResponse;
import uz.miramarket.miramarket.user.entity.User;
import uz.miramarket.miramarket.user.repository.UserRepository;

import java.util.Optional;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder, TokenService tokenService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
    }

    public User getByUsername(String username) {
        Optional<User> optional = userRepository.findByUsername(username);

        return optional.orElseThrow(() -> new UsernameNotFoundException("Username not found"));
    }


    @Transactional(dontRollbackOn = PasswordChangeException.class)
    public void changePassword(PasswordChangeRequest request, Authentication authentication) {

        String username = authentication.getName();
        User user = getByUsername(username);

        if (!passwordEncoder.matches(user.getPasswordHash(), request.oldPassword())) {
            throw new PasswordChangeException("Your current password is incorrect, the password was not changed");
        }

        if (passwordEncoder.matches(user.getPasswordHash(), request.newPassword())) {
            throw new PasswordChangeException("Your new password matches with the old password, try another one");
        }

        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        tokenService.revokeAll(username);

    }


    @Transactional()
    public void changeEmail(EmailChangeRequest emailChangeRequest, Authentication authentication) {

        String username = authentication.getName();
        User user = getByUsername(username);

        if (!passwordEncoder.matches(user.getPasswordHash(), emailChangeRequest.password())) {
            throw new EmailChangeException("Incorrect password, email wat not changed");
        }

        if (user.getEmail().equals(emailChangeRequest.newEmail())) {
            throw new EmailChangeException("New email address is already in use");
        }

            userRepository.findByEmail(emailChangeRequest.newEmail()).ifPresent(
                    userByEmail -> {
                        throw new EmailChangeException("This email already exists");
                    }
            );


        user.setEmail(emailChangeRequest.newEmail());

    }


    public UserResponse getProfile(Authentication authentication) {

        User user = getByUsername(authentication.getName());

        return new UserResponse(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getRole(),
                user.getStatus(),
                user.getCreatedAt().toString());
    }
}
