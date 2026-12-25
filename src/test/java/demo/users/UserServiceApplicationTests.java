package demo.users;

import demo.users.dto.CreateUserRequest;
import demo.users.model.User;
import demo.users.repository.UserRepository;
import java.util.Optional;
import java.util.function.Function;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.function.context.FunctionCatalog;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringBootTest
@ActiveProfiles("test")
class UserServiceApplicationTests {
    @MockitoBean DynamoDbClient db;
    @MockitoBean UserRepository repository;
    @Autowired FunctionCatalog catalog;

    @Test
    void createsNormalizedUserAndReadsIt() {
        Function<CreateUserRequest, User> create = catalog.lookup("createUser");
        User user = create.apply(new CreateUserRequest(" Anna ", " ANNA@example.com "));
        assertEquals("Anna", user.name());
        assertEquals("anna@example.com", user.email());
        verify(repository).save(user);
        when(repository.findById(user.userId())).thenReturn(Optional.of(user));
        Function<String, User> get = catalog.lookup("getUser");
        assertEquals(user, get.apply(user.userId()));
    }

    @Test
    void invalidEmailIsNeverSaved() {
        Function<CreateUserRequest, User> create = catalog.lookup("createUser");
        assertThrows(IllegalArgumentException.class, () -> create.apply(new CreateUserRequest("Anna", "invalid")));
        verify(repository, never()).save(any());
    }
}
