package uz.miramarket.miramarket.user.service;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import uz.miramarket.miramarket.auth.service.TokenService;
import uz.miramarket.miramarket.common.exception.exceptions.EmailChangeException;
import uz.miramarket.miramarket.common.exception.exceptions.PasswordChangeException;
import uz.miramarket.miramarket.user.dto.EmailChangeRequest;
import uz.miramarket.miramarket.user.dto.PasswordChangeRequest;
import uz.miramarket.miramarket.user.entity.User;
import uz.miramarket.miramarket.user.repository.UserRepository;

@Service
@RequiredArgsConstructor
public class UserSecurityService {

    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;
    private final UserService userService;
    private final UserRepository userRepository;

    @Transactional(dontRollbackOn =  EmailChangeException.class)
    public void changeEmail(EmailChangeRequest emailChangeRequest, Authentication authentication) {

        String username = authentication.getName();
        User user = userService.getByUsername(username);

        if (!passwordEncoder.matches(emailChangeRequest.password(), user.getPasswordHash())) {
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


    @Transactional(dontRollbackOn = PasswordChangeException.class)
    public void changePassword(PasswordChangeRequest request, Authentication authentication) {

        String username = authentication.getName();
        User user = userService.getByUsername(username);

        if (!passwordEncoder.matches(request.oldPassword(), user.getPasswordHash())) {
            throw new PasswordChangeException("Your current password is incorrect, the password was not changed");
        }

        if (passwordEncoder.matches(request.newPassword(), user.getPasswordHash())) {
            throw new PasswordChangeException("Your new password matches with the old password, try another one");
        }

        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        tokenService.revokeAll(username);

    }


}
