package demo.users.aws;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;

// Same input and output as helloUser, without starting Spring.
public class NativeHelloHandler implements RequestHandler<String, String> {
    @Override
    public String handleRequest(String name, Context context) {
        return "Hello " + name;
    }
}
