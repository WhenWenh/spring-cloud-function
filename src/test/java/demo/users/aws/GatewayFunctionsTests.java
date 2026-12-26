package demo.users.aws;

import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyRequestEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyResponseEvent;
import demo.users.model.User;
import demo.users.repository.UserRepository;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.function.context.FunctionCatalog;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import tools.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

@SpringBootTest
@ActiveProfiles("aws")
class GatewayFunctionsTests {
    @MockitoBean DynamoDbClient db;
    @MockitoBean UserRepository repository;
    @Autowired FunctionCatalog catalog;
    @Autowired ObjectMapper json;

    private APIGatewayProxyResponseEvent invoke(String name, APIGatewayProxyRequestEvent event) {
        Function<APIGatewayProxyRequestEvent, APIGatewayProxyResponseEvent> function = catalog.lookup(name);
        return function.apply(event);
    }

    @Test
    void listsUsersAsJson() {
        var user = new User("123", "Anna", "anna@example.com");
        when(repository.findAll()).thenReturn(List.of(user));
        var result = invoke("getUsersApi", new APIGatewayProxyRequestEvent());
        assertEquals(200, result.getStatusCode());
        assertEquals("application/json", result.getHeaders().get("Content-Type"));
        assertEquals(user, json.readValue(result.getBody(), User[].class)[0]);
    }

    @Test
    void emptyListIsAnArray() {
        when(repository.findAll()).thenReturn(List.of());
        assertEquals("[]", invoke("getUsersApi", new APIGatewayProxyRequestEvent()).getBody());
    }

    @Test
    void deletesOnlyOnce() {
        var event = new APIGatewayProxyRequestEvent().withPathParameters(Map.of("id", "123"));
        when(repository.delete("123")).thenReturn(true, false);
        var result = invoke("deleteUserApi", event);
        assertEquals(204, result.getStatusCode());
        assertEquals("", result.getBody());
        assertEquals(404, invoke("deleteUserApi", event).getStatusCode());
        verify(repository, times(2)).delete("123");
    }

    @Test
    void rejectsMissingOrBlankIdBeforeAccessingRepository() {
        for (String name : List.of("deleteUserApi", "getUserApi")) {
            var event = new APIGatewayProxyRequestEvent();
            assertEquals(400, invoke(name, event).getStatusCode());
            assertEquals(400, invoke(name, event.withPathParameters(Map.of("id", " "))).getStatusCode());
        }
        verifyNoInteractions(repository);
    }
}
