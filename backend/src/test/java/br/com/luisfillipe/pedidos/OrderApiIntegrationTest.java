package br.com.luisfillipe.pedidos;

import br.com.luisfillipe.pedidos.model.*;
import br.com.luisfillipe.pedidos.repository.*;
import br.com.luisfillipe.pedidos.service.PaymentService;
import br.com.luisfillipe.pedidos.dto.PaymentRequest;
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
@AutoConfigureMockMvc(addFilters = false)
@ActiveProfiles("test")
class OrderApiIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired OrderRepository orders;
    @Autowired ProductRepository products;
    @Autowired CustomerRepository customers;
    @Autowired PaymentRepository payments;
    @Autowired PaymentService paymentService;

    @BeforeEach
    void cleanDatabase() {
        payments.deleteAll();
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


    @Test
    void customerEndpointsNormalizeInputAndReturnNotFoundForUnknownIds() throws Exception {
        String response = mvc.perform(post("/api/customers").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"  Maria Souza  \",\"email\":\"maria@example.com\"}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.name").value("Maria Souza"))
            .andExpect(jsonPath("$.email").value("maria@example.com"))
            .andReturn().getResponse().getContentAsString();

        long id = com.fasterxml.jackson.databind.json.JsonMapper.builder()
                .build().readTree(response).get("id").asLong();

        mvc.perform(get("/api/customers/" + id))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(id));

        mvc.perform(get("/api/customers"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content[0].email").value("maria@example.com"));

        mvc.perform(get("/api/customers/999999"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void productEndpointsCreateReadAndReplaceProductData() throws Exception {
        String response = mvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Mouse\",\"price\":59.90,\"stock\":12}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.price").value(59.90))
            .andReturn().getResponse().getContentAsString();

        long id = com.fasterxml.jackson.databind.json.JsonMapper.builder()
                .build().readTree(response).get("id").asLong();

        mvc.perform(put("/api/products/" + id).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Mouse sem fio\",\"price\":79.90,\"stock\":8}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.name").value("Mouse sem fio"))
            .andExpect(jsonPath("$.stock").value(8));

        mvc.perform(get("/api/products/" + id))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.price").value(79.90));

        mvc.perform(get("/api/products"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content[0].name").value("Mouse sem fio"));

        mvc.perform(put("/api/products/999999").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Inexistente\",\"price\":10.00,\"stock\":1}"))
            .andExpect(status().isNotFound());
    }

    @Test
    void orderEndpointsReturnOrdersByIdAndCustomer() throws Exception {
        long customerId = createCustomer();
        long firstProductId = createProduct(10);
        long secondProductId = createProduct(5);

        String response = mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON)
                .content("{\"customerId\":" + customerId
                        + ",\"items\":[{\"productId\":" + firstProductId
                        + ",\"quantity\":2},{\"productId\":" + secondProductId
                        + ",\"quantity\":1}]}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.items.length()").value(2))
            .andExpect(jsonPath("$.total").value(299.70))
            .andReturn().getResponse().getContentAsString();

        long orderId = com.fasterxml.jackson.databind.json.JsonMapper.builder()
                .build().readTree(response).get("id").asLong();

        mvc.perform(get("/api/orders/" + orderId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(orderId));

        mvc.perform(get("/api/orders"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content[0].id").value(orderId));

        mvc.perform(get("/api/orders/customer/" + customerId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content[0].id").value(orderId));

        mvc.perform(get("/api/orders/customer/999999"))
            .andExpect(status().isNotFound());
    }

    @Test
    void rejectsUnknownReferencesAndMalformedStatusWithoutChangingStock() throws Exception {
        long customerId = createCustomer();
        long productId = createProduct(4);

        mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON)
                .content("{\"customerId\":999999,\"items\":[{\"productId\":"
                        + productId + ",\"quantity\":1}]}"))
            .andExpect(status().isNotFound());

        mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON)
                .content("{\"customerId\":" + customerId
                        + ",\"items\":[{\"productId\":999999,\"quantity\":1}]}"))
            .andExpect(status().isNotFound());

        mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON)
                .content("{\"customerId\":" + customerId
                        + ",\"items\":[{\"productId\":" + productId + ",\"quantity\":5}]}"))
            .andExpect(status().isConflict());

        mvc.perform(patch("/api/orders/999999/status").contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"CONFIRMED\"}"))
            .andExpect(status().isNotFound());

        mvc.perform(patch("/api/orders/1/status").contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"UNKNOWN\"}"))
            .andExpect(status().isBadRequest());

        assertEquals(4, products.findById(productId).orElseThrow().getStock());
        assertEquals(0, orders.count());
    }

    @Test
    void rejectsInvalidCustomerAndProductPayloads() throws Exception {
        mvc.perform(post("/api/customers").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"   \",\"email\":\"not-an-email\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.validationErrors").exists());

        mvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Produto\",\"price\":0,\"stock\":1}"))
            .andExpect(status().isBadRequest());

        mvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Produto\",\"price\":10.00,\"stock\":-1}"))
            .andExpect(status().isBadRequest());

        mvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Produto\",\"price\":10.001,\"stock\":1}"))
            .andExpect(status().isBadRequest());
    }


    @Test
    void consolidatesRepeatedProductLinesIntoOneOrderItem() throws Exception {
        long customerId = createCustomer();
        long productId = createProduct(10);

        mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON)
                .content("{\"customerId\":" + customerId
                        + ",\"items\":[{\"productId\":" + productId
                        + ",\"quantity\":2},{\"productId\":" + productId
                        + ",\"quantity\":3}]}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.items.length()").value(1))
            .andExpect(jsonPath("$.items[0].quantity").value(5))
            .andExpect(jsonPath("$.total").value(499.5));

        assertEquals(5, products.findById(productId).orElseThrow().getStock());
    }


    @Test
    void paymentIsIdempotentAndApprovalConfirmsOrder() throws Exception {
        long customerId = createCustomer();
        long productId = createProduct(5);
        long orderId = createOrder(customerId, productId, 2);

        var request = new PaymentRequest(PaymentMethod.PIX);
        var first = paymentService.create(orderId, "checkout-order-" + orderId, request);
        var repeated = paymentService.create(orderId, "checkout-order-" + orderId, request);
        assertEquals(first.id(), repeated.id());
        assertEquals(PaymentStatus.PENDING, first.status());
        assertEquals(new java.math.BigDecimal("199.80"), first.amount());

        var approved = paymentService.sandboxDecision(first.id(), true);
        assertEquals(PaymentStatus.APPROVED, approved.status());
        assertEquals(OrderStatus.CONFIRMED, orders.findById(orderId).orElseThrow().getStatus());
    }



    @Test
    void rejectedPaymentCanBeRetriedWithANewIdempotencyKey() throws Exception {
        long customerId = createCustomer();
        long productId = createProduct(3);
        long orderId = createOrder(customerId, productId, 1);
        var first = paymentService.create(orderId, "attempt-one-" + orderId, new PaymentRequest(PaymentMethod.PIX));
        paymentService.sandboxDecision(first.id(), false);
        var second = paymentService.create(orderId, "attempt-two-" + orderId, new PaymentRequest(PaymentMethod.CARD));
        assertEquals(PaymentStatus.PENDING, second.status());
        org.junit.jupiter.api.Assertions.assertNotEquals(first.id(), second.id());
    }

    @Test
    void cancellingPaidOrderMarksSandboxPaymentRefunded() throws Exception {
        long customerId = createCustomer();
        long productId = createProduct(4);
        long orderId = createOrder(customerId, productId, 1);
        var payment = paymentService.create(orderId, "refund-order-" + orderId, new PaymentRequest(PaymentMethod.CARD));
        paymentService.sandboxDecision(payment.id(), true);

        mvc.perform(patch("/api/orders/" + orderId + "/status")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"CANCELLED\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("CANCELLED"));

        assertEquals(PaymentStatus.REFUNDED, payments.findById(payment.id()).orElseThrow().getStatus());
        assertEquals(4, products.findById(productId).orElseThrow().getStock());
    }

    @Test
    void paginatedListingsExposeMetadataAndRespectPageSize() throws Exception {
        createProduct(1);
        createProduct(2);
        mvc.perform(get("/api/products?page=0&size=1"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content.length()").value(1))
            .andExpect(jsonPath("$.totalElements").value(2))
            .andExpect(jsonPath("$.totalPages").value(2))
            .andExpect(jsonPath("$.number").value(0));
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
