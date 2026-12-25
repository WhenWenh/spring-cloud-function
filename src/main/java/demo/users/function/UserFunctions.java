package demo.users.function;

import demo.users.dto.CreateUserRequest;
import demo.users.model.User;
import demo.users.service.UserService;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.function.Function;
import org.springframework.cloud.function.context.FunctionCatalog;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class UserFunctions {

    @Bean
    public Function<String, String> helloUser() {
        return name -> "Hello " + name;
    }

    @Bean
    public Function<CreateUserRequest, CreateUserRequest> validateUser(UserService service) {
        return service::validate;
    }

    @Bean
    public Function<CreateUserRequest, CreateUserRequest> normalizeEmail(UserService service) {
        return service::normalize;
    }

    @Bean
    public Function<CreateUserRequest, User> saveUser(UserService service) {
        return service::save;
    }

    @Bean
    public Function<CreateUserRequest, User> createUser(FunctionCatalog catalog) {
        // Resolve after bean initialization so the catalog can register all three steps.
        return request -> {
            Function<CreateUserRequest, User> pipeline = catalog.lookup("validateUser|normalizeEmail|saveUser");
            return pipeline.apply(request);
        };
    }

    @Bean
    public Function<String, User> getUser(UserService service) {
        return service::get;
    }

    @Bean
    public Supplier<List<User>> getUsers(UserService service) {
        return service::list;
    }

    @Bean
    public Consumer<String> deleteUser(UserService service) {
        return service::delete;
    }
}
