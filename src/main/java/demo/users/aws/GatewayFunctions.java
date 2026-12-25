package demo.users.aws;

import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyRequestEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyResponseEvent;
import demo.users.dto.CreateUserRequest;
import demo.users.model.User;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.function.Function;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@Configuration
@Profile("aws")
public class GatewayFunctions {
    @Bean
    Function<APIGatewayProxyRequestEvent, APIGatewayProxyResponseEvent> createUserApi(
            @Qualifier("createUser") Function<CreateUserRequest, User> createUser, ObjectMapper json) {
        return event -> {
            try {
                var request = json.readValue(event.getBody(), CreateUserRequest.class);
                return response(201, json.writeValueAsString(createUser.apply(request)));
            } catch (IllegalArgumentException | JacksonException invalid) {
                return response(400, "{\"error\":\"Ungültige Benutzerdaten\"}");
            }
        };
    }

    @Bean
    Function<APIGatewayProxyRequestEvent, APIGatewayProxyResponseEvent> getUserApi(
            Function<String, User> getUser, ObjectMapper json) {
        return event -> {
            var parameters = event.getPathParameters();
            String id = parameters == null ? null : parameters.get("id");
            if (id == null || id.isBlank()) return response(400, "{\"error\":\"ID fehlt\"}");
            try {
                return response(200, json.writeValueAsString(getUser.apply(id)));
            } catch (NoSuchElementException missing) {
                return response(404, "{\"error\":\"Benutzer nicht gefunden\"}");
            }
        };
    }

    private static APIGatewayProxyResponseEvent response(int code, String body) {
        return new APIGatewayProxyResponseEvent().withStatusCode(code).withBody(body)
                .withHeaders(Map.of("Content-Type", "application/json"));
    }
}
