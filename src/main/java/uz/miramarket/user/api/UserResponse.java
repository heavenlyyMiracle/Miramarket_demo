package uz.miramarket.user.api;

import uz.miramarket.user.domain.Role;
import uz.miramarket.user.domain.Status;

public record UserResponse (

        String id,
        String username,
        String email,
        Role role,
        Status status,
        String createdAt,
        String avatar

) {
}
