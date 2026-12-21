package uz.miramarket.miramarket;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.ObjectMapper;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "spring.jpa.hibernate.ddl-auto=none")
@Transactional
class RegistrationTest {
    @Autowired WebApplicationContext context;

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void registerAndReadProfile(boolean withAvatar) throws Exception {
        var mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        String username = "test" + UUID.randomUUID().toString().replace("-", "");
        String json = """
                {"username":"%s","email":"%s@example.org","password":"%s"}
                """.formatted(username, username, UUID.randomUUID());
        var request = multipart("/api/auth/register").file(new MockMultipartFile(
                "user", "blob", "application/json", json.getBytes(StandardCharsets.UTF_8)));
        if (withAvatar) {
            var bytes = new ByteArrayOutputStream();
            ImageIO.write(new BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB), "png", bytes);
            request.file(new MockMultipartFile("avatar", "pic.png", "image/png", bytes.toByteArray()));
        }
        var result = mvc.perform(request).andExpect(status().isOk()).andReturn();
        String token = new ObjectMapper().readTree(result.getResponse().getContentAsByteArray())
                .get("accessToken").asString();
        var profile = mvc.perform(get("/api/user/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.username").value(username)).andReturn();
        if (withAvatar) {
            String avatar = new ObjectMapper().readTree(profile.getResponse().getContentAsByteArray())
                    .get("avatar").asString();
            mvc.perform(get(avatar)).andExpect(status().isOk()).andExpect(content().contentType("image/png"));
        }
    }
}
