package uz.miramarket.miramarket.user.service;

import uz.miramarket.miramarket.common.exception.exceptions.UsernameNotFoundException;
import uz.miramarket.miramarket.user.entity.User;
import uz.miramarket.miramarket.user.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public User getByUsername(String username) {
        Optional<User> optional = userRepository.findByUsername(username);

        return optional.orElseThrow(() -> new UsernameNotFoundException("Username not found"));
    }

}
