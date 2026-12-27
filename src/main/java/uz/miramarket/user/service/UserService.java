package uz.miramarket.user.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import uz.miramarket.auth.exception.InvalidTokenException;
import uz.miramarket.common.exception.ItemNotFoundException;
import uz.miramarket.listing.domain.Listing;
import uz.miramarket.listing.repository.ListingRepository;
import uz.miramarket.user.api.UserResponse;
import uz.miramarket.user.domain.Status;
import uz.miramarket.user.domain.User;
import uz.miramarket.user.repository.UserRepository;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final AvatarService avatarService;
    private final ListingRepository listingRepository;

    public User getByUsername(String username) {
        Optional<User> optional = userRepository.findByUsername(username);

        return optional.orElseThrow(() -> new InvalidTokenException("Username not found"));
    }

    public User getActiveSeller(String username) {
        return userRepository.findByUsername(username)
                .filter(user -> user.getStatus() == Status.ACTIVE)
                .orElseThrow(() -> new ItemNotFoundException("SELLER_NOT_FOUND"));
    }

    public UserResponse getProfile(Authentication authentication) {

        User user = getByUsername(authentication.getName());
        String avatarUrl = user.getAvatar() == null
                ? "/images/default-avatar.png"
                : "/api/avatars/" + user.getAvatar();

        return new UserResponse(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getRole(),
                user.getStatus(),
                user.getCreatedAt().toString(),
                avatarUrl
                );
    }

    @Transactional
    public void changeAvatar(String username, MultipartFile file) {
        User user = userRepository.findForUpdateByUsername(username)
                .orElseThrow(() -> new InvalidTokenException("Username not found"));
        avatarService.replace(user, file);
    }
}
