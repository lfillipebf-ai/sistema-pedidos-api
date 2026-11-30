package br.com.luisfillipe.pedidos;

import br.com.luisfillipe.pedidos.model.*;
import br.com.luisfillipe.pedidos.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OrderApiIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired OrderRepository orders;
    @Autowired ProductRepository products;
    @Autowired CustomerRepository customers;

    @BeforeEach
    void cleanDatabase() {
        orders.deleteAll();
        products.deleteAll();
        customers.deleteAll();
    }

    @Test
    void createsOrderCalculatesTotalAndReservesStock() throws Exception {
        long customerId = createCustomer();
        long productId = createProduct(10);

        mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON)
                .content(orderJson(customerId, productId, 2)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.total").value(199.8))
            .andExpect(jsonPath("$.items[0].unitPrice").value(99.9))
            .andExpect(jsonPath("$.items[0].subtotal").value(199.8));

        assertEquals(8, products.findById(productId).orElseThrow().getStock());
    }

    @Test
    void cancellationRestoresReservedStockOnlyOnce() throws Exception {
        long customerId = createCustomer();
        long productId = createProduct(10);
        long orderId = createOrder(customerId, productId, 3);

        assertEquals(7, products.findById(productId).orElseThrow().getStock());

        mvc.perform(patch("/api/orders/" + orderId + "/status")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"CANCELLED\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("CANCELLED"));

        assertEquals(10, products.findById(productId).orElseThrow().getStock());

        mvc.perform(patch("/api/orders/" + orderId + "/status")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"CANCELLED\"}"))
            .andExpect(status().isConflict());

        assertEquals(10, products.findById(productId).orElseThrow().getStock());
    }

    @Test
    void insufficientStockRollsBackEveryReservationInTheOrder() throws Exception {
        long customerId = createCustomer();
        long firstProductId = createProduct(5);
        long secondProductId = createProduct(1);

        mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON)
                .content("{\"customerId\":" + customerId
                        + ",\"items\":[{\"productId\":" + firstProductId
                        + ",\"quantity\":2},{\"productId\":" + secondProductId
                        + ",\"quantity\":2}]}"))
            .andExpect(status().isConflict());

        assertEquals(5, products.findById(firstProductId).orElseThrow().getStock());
        assertEquals(1, products.findById(secondProductId).orElseThrow().getStock());
        assertEquals(0, orders.count());
    }

    @Test
    void enforcesAllowedOrderStatusTransitions() throws Exception {
        long customerId = createCustomer();
        long productId = createProduct(10);
        long orderId = createOrder(customerId, productId, 1);

        mvc.perform(patch("/api/orders/" + orderId + "/status")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"SHIPPED\"}"))
            .andExpect(status().isConflict());

        mvc.perform(patch("/api/orders/" + orderId + "/status")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"CONFIRMED\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("CONFIRMED"));

        mvc.perform(patch("/api/orders/" + orderId + "/status")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"SHIPPED\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("SHIPPED"));

        mvc.perform(patch("/api/orders/" + orderId + "/status")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"DELIVERED\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("DELIVERED"));

        mvc.perform(patch("/api/orders/" + orderId + "/status")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"CANCELLED\"}"))
            .andExpect(status().isConflict());

        assertEquals(9, products.findById(productId).orElseThrow().getStock());
    }

    @Test
    void rejectsInvalidProductOrderAndMoneyPrecision() throws Exception {
        mvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"  \",\"price\":0,\"stock\":-1}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.validationErrors").exists());

        mvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Preço inválido\",\"price\":1.999,\"stock\":5}"))
            .andExpect(status().isBadRequest());

        mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON)
                .content("{\"customerId\":1,\"items\":[]}"))
            .andExpect(status().isBadRequest());
    }

    private long createCustomer() throws Exception {
        String response = mvc.perform(post("/api/customers").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Cliente de Teste\",\"email\":\"teste@example.com\"}"))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();

        return com.fasterxml.jackson.databind.json.JsonMapper.builder()
                .build().readTree(response).get("id").asLong();
    }

    private long createProduct(int stock) throws Exception {
        String response = mvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Produto de Teste\",\"price\":99.90,\"stock\":" + stock + "}"))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();

        return com.fasterxml.jackson.databind.json.JsonMapper.builder()
                .build().readTree(response).get("id").asLong();
    }

    private long createOrder(long customerId, long productId, int quantity) throws Exception {
        String response = mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON)
                .content(orderJson(customerId, productId, quantity)))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();

        return com.fasterxml.jackson.databind.json.JsonMapper.builder()
                .build().readTree(response).get("id").asLong();
    }

    private String orderJson(long customerId, long productId, int quantity) {
        return "{\"customerId\":" + customerId
                + ",\"items\":[{\"productId\":" + productId
                + ",\"quantity\":" + quantity + "}]}";
    }
}
