package demo.users;

import demo.users.dto.CreateUserRequest;
import demo.users.model.User;
import demo.users.repository.UserRepository;
import demo.users.service.UserService;
import java.util.List;
import java.util.NoSuchElementException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class UserServiceTests {
    private final UserRepository repository = mock(UserRepository.class);
    private final UserService service = new UserService(repository);

    @Test
    void rejectsBlankNameAndMissingEmail() {
        assertThrows(IllegalArgumentException.class, () -> service.validate(new CreateUserRequest(" ", "a@b.de")));
        assertThrows(IllegalArgumentException.class, () -> service.validate(new CreateUserRequest("Anna", null)));
    }

    @Test
    void unknownIdCannotBeReadOrDeleted() {
        assertThrows(NoSuchElementException.class, () -> service.get("unknown"));
        assertThrows(NoSuchElementException.class, () -> service.delete("unknown"));
    }

    @Test
    void listsAndDeletesExistingUser() {
        var user = new User("123", "Anna", "anna@example.com");
        when(repository.findAll()).thenReturn(List.of(user));
        when(repository.delete("123")).thenReturn(true);
        assertEquals(List.of(user), service.list());
        service.delete("123");
        verify(repository).delete("123");
    }
}
