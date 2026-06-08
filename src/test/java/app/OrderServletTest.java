package app;

import app.model.*;
import app.model.Order;
import app.service.OrderService;
import app.web.OrderServlet;

import jakarta.servlet.*;
import jakarta.servlet.http.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class OrderServletTest {
    @Mock
    private OrderService service;

    @Mock
    private HttpServletRequest request;
    @Mock
    private HttpServletResponse response;

    private OrderServlet servlet;
    private ByteArrayOutputStream responseBody;

    @BeforeEach
    public void setUp() throws IOException {
        ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());
        servlet = new OrderServlet(service, mapper);
        responseBody = new ByteArrayOutputStream();
    }

    private void stubResponseStream() throws IOException {
        when(response.getOutputStream()).thenReturn(new ServletOutputStream() {
            @Override
            public void write(int b) {
                responseBody.write(b);
            }

            @Override
            public boolean isReady() {
                return true;
            }

            @Override
            public void setWriteListener(WriteListener writeListener) {
            }
        });
    }

    private void stubRequestBody(String json) throws IOException {
        ByteArrayInputStream in = new ByteArrayInputStream(json.getBytes());
        when(request.getInputStream()).thenReturn(new ServletInputStream() {
            @Override
            public int read() {
                return in.read();
            }

            @Override
            public boolean isFinished() {
                return in.available() == 0;
            }

            @Override
            public boolean isReady() {
                return true;
            }

            @Override
            public void setReadListener(ReadListener readListener) {
            }
        });
    }

    @Test
    public void doPost_createsOrderAndReturns201() throws Exception {
        stubResponseStream();
        String body = """
            {"products":[{"id":1,"name":"Latte","cost":3.5}]}
            """;
        stubRequestBody(body);

        Order saved = new Order(10L, LocalDateTime.now(), new BigDecimal("3.5"),
                List.of(new Product(1L, "Latte", new BigDecimal("3.5"))));
        when(service.create(any(Order.class))).thenReturn(saved);

        servlet.doPost(request, response);

        ArgumentCaptor<Order> captor = ArgumentCaptor.forClass(Order.class);
        verify(service).create(captor.capture());
        assertEquals(1, captor.getValue().getProducts().size());

        verify(response).setStatus(HttpServletResponse.SC_CREATED);
        assertTrue(responseBody.toString().contains("\"id\":10"));
    }

    @Test
    public void doGet_returnsOrderById() throws Exception {
        stubResponseStream();

        when(request.getPathInfo()).thenReturn("/10");

        Order order = new Order(10L, LocalDateTime.now(), BigDecimal.ZERO, List.of());
        when(service.get(10L)).thenReturn(Optional.of(order));

        servlet.doGet(request, response);

        verify(response).setStatus(HttpServletResponse.SC_OK);
        assertTrue(responseBody.toString().contains("\"id\":10"));
    }

    @Test
    public void doGet_returns404WhenMissing() throws Exception {
        stubResponseStream();

        when(request.getPathInfo()).thenReturn("/999");

        when(service.get(999L)).thenReturn(Optional.empty());

        servlet.doGet(request, response);

        verify(response).setStatus(HttpServletResponse.SC_NOT_FOUND);
        assertTrue(responseBody.toString().contains("Order not found"));
    }

    @Test
    public void doGet_returns400WhenIdMissing() throws Exception {
        stubResponseStream();

        when(request.getPathInfo()).thenReturn(null);

        servlet.doGet(request, response);

        verify(response).setStatus(HttpServletResponse.SC_BAD_REQUEST);
        verify(service, never()).get(any());
    }

    @Test
    public void doPut_updatesOrder() throws Exception {
        stubResponseStream();

        when(request.getPathInfo()).thenReturn("/5");

        String body = """
            {"products":[{"id":2,"name":"Espresso","cost":2.0}]}
            """;
        stubRequestBody(body);

        Order updated = new Order(5L, LocalDateTime.now(), new BigDecimal("2.0"),
                List.of(new Product(2L, "Espresso", new BigDecimal("2.0"))));
        when(service.update(eq(5L), any(Order.class))).thenReturn(Optional.of(updated));

        servlet.doPut(request, response);

        verify(response).setStatus(HttpServletResponse.SC_OK);
        assertTrue(responseBody.toString().contains("Espresso"));
    }

    @Test
    public void doPut_returns404WhenMissing() throws Exception {
        stubResponseStream();

        when(request.getPathInfo()).thenReturn("/111");

        String body = "{\"products\":[]}";
        stubRequestBody(body);

        when(service.update(eq(111L), any(Order.class))).thenReturn(Optional.empty());

        servlet.doPut(request, response);

        verify(response).setStatus(HttpServletResponse.SC_NOT_FOUND);
    }

    @Test
    public void doDelete_removesOrderAndReturns204() throws Exception {
        when(request.getPathInfo()).thenReturn("/3");

        when(service.delete(3L)).thenReturn(true);

        servlet.doDelete(request, response);

        verify(service).delete(3L);
        verify(response).setStatus(HttpServletResponse.SC_NO_CONTENT);
    }

    @Test
    public void doDelete_returns404WhenMissing() throws Exception {
        stubResponseStream();

        when(request.getPathInfo()).thenReturn("/3");

        when(service.delete(3L)).thenReturn(false);

        servlet.doDelete(request, response);

        verify(response).setStatus(HttpServletResponse.SC_NOT_FOUND);
    }

    @Test
    public void doDelete_returns400OnBadId() throws Exception {
        stubResponseStream();

        when(request.getPathInfo()).thenReturn("/test");

        servlet.doDelete(request, response);

        verify(response).setStatus(HttpServletResponse.SC_BAD_REQUEST);
        verify(service, never()).delete(any());
    }
}
