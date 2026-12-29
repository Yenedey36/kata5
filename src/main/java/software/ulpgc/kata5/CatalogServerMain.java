package software.ulpgc.kata5;

import io.javalin.Javalin;
import software.ulpgc.kata5.adapters.CatalogHttpAdapter;
import software.ulpgc.kata5.adapters.ConsulServiceRegistry;
import software.ulpgc.kata5.adapters.InMemoryBookRepository;
import software.ulpgc.kata5.domain.BookService;
import software.ulpgc.kata5.ports.ServiceRegistry;

public class CatalogServerMain {
    public static void main(String[] args) {
        if (args.length < 3) {
            System.err.println("Usage: java -jar kata5-server.jar <v1|v2> <nodeId> <port>");
            System.exit(1);
        }

        String version = args[0].toLowerCase();
        if (!version.equals("v1") && !version.equals("v2")) {
            System.err.println("Unsupported version: " + version + ". Use v1 or v2.");
            System.exit(1);
        }

        String nodeId = args[1];
        int port = Integer.parseInt(args[2]);
        String serviceName = "catalog-" + version;
        String host = System.getenv().getOrDefault("SERVICE_HOST", "127.0.0.1");
        String consulUrl = System.getenv().getOrDefault("CONSUL_URL", "http://127.0.0.1:8500");

        BookService bookService = new BookService(new InMemoryBookRepository());
        CatalogHttpAdapter httpAdapter = new CatalogHttpAdapter(bookService, version, nodeId, serviceName);
        ServiceRegistry registry = new ConsulServiceRegistry(consulUrl);

        Javalin app = httpAdapter.createApp();
        app.start(port);

        try {
            registry.register(nodeId, serviceName, host, port);
        } catch (RuntimeException e) {
            app.stop();
            System.err.println("Startup aborted: " + e.getMessage());
            System.exit(1);
        }

        System.out.printf("Replica %s (%s) listening on http://%s:%d/api/%s/books and registered in Consul (%s)%n",
                nodeId, serviceName, host, port, version, consulUrl);

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            System.out.println("Shutting down replica " + nodeId + "...");
            registry.deregister(nodeId);
            app.stop();
        }));
    }
}
