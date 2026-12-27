package uz.miramarket.chat.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import uz.miramarket.chat.domain.Chat;
import uz.miramarket.user.domain.User;

import java.util.Optional;
import java.util.UUID;

public interface ChatRepository extends JpaRepository<Chat, UUID> {


    Optional<Chat> findByFirstUserAndSecondUser(
            User firstUser,
            User secondUser
    );



}
