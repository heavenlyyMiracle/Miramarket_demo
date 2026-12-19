package uz.miramarket.miramarket.user.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import uz.miramarket.miramarket.user.dto.UserResponse;
import uz.miramarket.miramarket.user.entity.User;
import uz.miramarket.miramarket.user.repository.UserRepository;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;


    public User getByUsername(String username) {
        Optional<User> optional = userRepository.findByUsername(username);

        return optional.orElseThrow(() -> new UsernameNotFoundException("Username not found"));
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
