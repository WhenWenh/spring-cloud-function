package demo.users.service;

import demo.users.dto.CreateUserRequest;
import demo.users.model.User;
import demo.users.repository.UserRepository;
import java.util.*;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;

@Service
public class UserService {
    private static final Pattern EMAIL = Pattern.compile("[^@\\s]+@[^@\\s]+\\.[^@\\s]+");
    private final UserRepository repository;

    public UserService(UserRepository repository) {
        this.repository = repository;
    }

    public CreateUserRequest validate(CreateUserRequest request) {
        if (request == null || request.name() == null || request.name().isBlank()
                || request.email() == null || !EMAIL.matcher(request.email().strip()).matches()) {
            throw new IllegalArgumentException("Name und gültige E-Mail-Adresse erforderlich");
        }
        return request;
    }

    public CreateUserRequest normalize(CreateUserRequest request) {
        return new CreateUserRequest(request.name().strip(), request.email().strip().toLowerCase(Locale.ROOT));
    }

    public User save(CreateUserRequest request) {
        var user = new User(UUID.randomUUID().toString(), request.name(), request.email());
        repository.save(user);
        return user;
    }

    public User get(String id) {
        return repository.findById(id).orElseThrow(() -> new NoSuchElementException("Benutzer nicht gefunden"));
    }

    public List<User> list() {
        return repository.findAll();
    }

    public void delete(String id) {
        if (!repository.delete(id)) throw new NoSuchElementException("Benutzer nicht gefunden");
    }
}
