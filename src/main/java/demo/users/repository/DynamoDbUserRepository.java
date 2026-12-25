package demo.users.repository;

import demo.users.model.User;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ReturnValue;

@Repository
public class DynamoDbUserRepository implements UserRepository {
    private final DynamoDbClient db;
    private final String table;

    public DynamoDbUserRepository(DynamoDbClient db, @Value("${users.table}") String table) {
        this.db = db;
        this.table = table;
    }

    public void save(User user) {
        db.putItem(r -> r.tableName(table).item(Map.of(
                "userId", AttributeValue.fromS(user.userId()),
                "name", AttributeValue.fromS(user.name()),
                "email", AttributeValue.fromS(user.email()))));
    }

    public Optional<User> findById(String id) {
        var row = db.getItem(r -> r.tableName(table).consistentRead(true).key(key(id))).item();
        return row.isEmpty() ? Optional.empty() : Optional.of(toUser(row));
    }

    public List<User> findAll() {
        // Only intended for small seminar datasets.
        return db.scanPaginator(r -> r.tableName(table).consistentRead(true))
                .items().stream().map(DynamoDbUserRepository::toUser).toList();
    }

    public boolean delete(String id) {
        return !db.deleteItem(r -> r.tableName(table).key(key(id))
                .returnValues(ReturnValue.ALL_OLD)).attributes().isEmpty();
    }

    private static Map<String, AttributeValue> key(String id) {
        return Map.of("userId", AttributeValue.fromS(id));
    }

    private static User toUser(Map<String, AttributeValue> row) {
        return new User(row.get("userId").s(), row.get("name").s(), row.get("email").s());
    }
}
