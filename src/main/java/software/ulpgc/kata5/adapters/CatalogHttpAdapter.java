package software.ulpgc.kata5.adapters;

import com.google.gson.Gson;
import io.javalin.Javalin;
import io.javalin.http.Context;
import software.ulpgc.kata5.domain.BookService;
import software.ulpgc.kata5.domain.model.Book;

import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

public class CatalogHttpAdapter {
    private final BookService bookService;
    private final String version;
    private final String nodeId;
    private final String serviceName;
    private final Gson gson = new Gson();

    public CatalogHttpAdapter(BookService bookService, String version, String nodeId, String serviceName) {
        this.bookService = bookService;
        this.version = version;
        this.nodeId = nodeId;
        this.serviceName = serviceName;
    }

    public Javalin createApp() {
        Javalin app = Javalin.create();
        String basePath = "/api/" + version + "/books";

        app.get("/health", ctx -> writeJson(ctx, 200, Map.of(
                "status", "UP",
                "node", nodeId,
                "service", serviceName
        )));

        app.get(basePath, this::handleGetAll);
        app.get(basePath + "/{id}", this::handleGetById);

        return app;
    }

    private void handleGetAll(Context ctx) {
        List<?> response = bookService.getAllBooks().stream()
                .map(this::toDto)
                .toList();
        writeJson(ctx, 200, response);
    }

    private void handleGetById(Context ctx) {
        String rawId = ctx.pathParam("id");
        try {
            int id = Integer.parseInt(rawId);
            Book book = bookService.getBookById(id);
            writeJson(ctx, 200, toDto(book));
        } catch (NumberFormatException e) {
            writeJson(ctx, 400, Map.of("error", "Book id must be an integer: " + rawId));
        } catch (IllegalArgumentException e) {
            writeJson(ctx, 400, Map.of("error", e.getMessage()));
        } catch (NoSuchElementException e) {
            writeJson(ctx, 404, Map.of("error", e.getMessage()));
        }
    }

    private Object toDto(Book book) {
        return "v2".equals(version) ? BookV2Dto.from(book) : BookV1Dto.from(book);
    }

    private void writeJson(Context ctx, int statusCode, Object body) {
        ctx.header("X-Node", nodeId);
        ctx.header("X-Api-Version", version);
        ctx.status(statusCode)
                .contentType("application/json")
                .result(gson.toJson(body));
    }
}
