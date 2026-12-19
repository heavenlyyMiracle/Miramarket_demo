package uz.miramarket.miramarket.user.dto;

import uz.miramarket.miramarket.user.enums.Role;
import uz.miramarket.miramarket.user.enums.Status;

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
