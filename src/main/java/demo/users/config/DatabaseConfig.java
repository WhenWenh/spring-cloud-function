package demo.users.config;

import java.net.URI;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.*;

@Configuration
public class DatabaseConfig {
    @Bean
    @Profile("local")
    DynamoDbClient localDatabase(
            @Value("${users.table}") String table,
            @Value("${dynamodb.endpoint}") URI endpoint,
            @Value("${dynamodb.region}") String region) {
        var client = DynamoDbClient.builder()
                .endpointOverride(endpoint)
                .credentialsProvider(StaticCredentialsProvider.create(AwsBasicCredentials.create("dummy", "dummy")))
                .region(Region.of(region)).build();
        try {
            client.describeTable(t -> t.tableName(table));
        } catch (ResourceNotFoundException missing) {
            client.createTable(t -> t.tableName(table)
                    .billingMode(BillingMode.PAY_PER_REQUEST)
                    .attributeDefinitions(AttributeDefinition.builder()
                            .attributeName("userId").attributeType(ScalarAttributeType.S).build())
                    .keySchema(KeySchemaElement.builder()
                            .attributeName("userId").keyType(KeyType.HASH).build()));
        }
        try (var waiter = client.waiter()) {
            waiter.waitUntilTableExists(t -> t.tableName(table)).matched().response().orElseThrow();
        }
        return client;
    }

    @Bean
    @Profile("aws")
    DynamoDbClient cloudDatabase() {
        return DynamoDbClient.create();
    }
}
