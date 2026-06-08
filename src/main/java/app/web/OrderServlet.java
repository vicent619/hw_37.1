package app.web;

import app.model.Order;
import app.repository.OrderRepository;
import app.service.OrderService;

import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import jakarta.servlet.http.*;
import jakarta.servlet.annotation.WebServlet;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.util.Map;
import java.util.Optional;

@Slf4j
@RequiredArgsConstructor
@WebServlet(name = "OrderServlet", urlPatterns = {"/orders", "/orders/*"})
public class OrderServlet extends HttpServlet {
    private final OrderService service;
    private final ObjectMapper mapper;

    public OrderServlet() {
        this(new OrderService(new OrderRepository()), defaultMapper());
    }

    @Override
    public void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        try {
            Order incoming = mapper.readValue(request.getInputStream(), Order.class);
            Order created = service.create(incoming);
            writeJson(response, HttpServletResponse.SC_CREATED, created);
        } catch (Exception e) {
            handleError(response, e);
        }
    }

    @Override
    public void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        try {
            Long id = parseId(request);
            if (id == null) {
                writeError(response, HttpServletResponse.SC_BAD_REQUEST, "Order id is required");
                return;
            }

            Optional<Order> order = service.get(id);
            if (order.isEmpty()) {
                writeError(response, HttpServletResponse.SC_NOT_FOUND, "Order not found: %d".formatted(id));
                return;
            }

            writeJson(response, HttpServletResponse.SC_OK, order.get());
        } catch (Exception e) {
            handleError(response, e);
        }
    }

    @Override
    public void doPut(HttpServletRequest request, HttpServletResponse response) throws IOException {
        try {
            Long id = parseId(request);
            if (id == null) {
                writeError(response, HttpServletResponse.SC_BAD_REQUEST, "Order id is required");
                return;
            }

            Order incoming = mapper.readValue(request.getInputStream(), Order.class);
            Optional<Order> updated = service.update(id, incoming);
            if (updated.isEmpty()) {
                writeError(response, HttpServletResponse.SC_NOT_FOUND, "Order not found: %d".formatted(id));
                return;
            }

            writeJson(response, HttpServletResponse.SC_OK, updated.get());
        } catch (Exception e) {
            handleError(response, e);
        }
    }

    @Override
    public void doDelete(HttpServletRequest request, HttpServletResponse response) throws IOException {
        try {
            Long id = parseId(request);
            if (id == null) {
                writeError(response, HttpServletResponse.SC_BAD_REQUEST, "Order id is required");
                return;
            }

            boolean removed = service.delete(id);
            if (!removed) {
                writeError(response, HttpServletResponse.SC_NOT_FOUND, "Order not found: %d".formatted(id));
                return;
            }

            response.setStatus(HttpServletResponse.SC_NO_CONTENT);
        } catch (Exception e) {
            handleError(response, e);
        }
    }

    private Long parseId(HttpServletRequest request) {
        String path = request.getPathInfo();
        if (path == null || path.equals("/") || path.isBlank()) return null;
        String s = path.startsWith("/") ? path.substring(1) : path;
        try {
            return Long.parseLong(s);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private void writeJson(HttpServletResponse response, int status, Object body) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        mapper.writeValue(response.getOutputStream(), body);
    }

    private void writeError(HttpServletResponse response, int status, String message) throws IOException {
        writeJson(response, status, Map.of("error", message, "status", status));
    }

    private void handleError(HttpServletResponse response, Exception e) throws IOException {
        log.error("Request processing failed", e);
        writeError(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, e.getMessage());
    }

    private static ObjectMapper defaultMapper() {
        ObjectMapper m = new ObjectMapper();
        m.registerModule(new JavaTimeModule());
        m.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        m.disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
        return m;
    }
}
