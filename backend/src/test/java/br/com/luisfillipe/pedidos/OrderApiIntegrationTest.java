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
        long customerId=createCustomer();
        long productId=createProduct(10);
        mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON)
                .content("{\"customerId\":"+customerId+",\"items\":[{\"productId\":"+productId+",\"quantity\":2}]}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.total").value(199.8))
            .andExpect(jsonPath("$.items[0].unitPrice").value(99.9))
            .andExpect(jsonPath("$.items[0].subtotal").value(199.8));
        org.junit.jupiter.api.Assertions.assertEquals(8,products.findById(productId).orElseThrow().getStock());
    }

    @Test
    void cancellationRestoresReservedStock() throws Exception {
        long customerId=createCustomer();
        long productId=createProduct(10);
        String response=mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON)
                .content("{\"customerId\":"+customerId+",\"items\":[{\"productId\":"+productId+",\"quantity\":3}]}"))
            .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        long orderId=com.fasterxml.jackson.databind.json.JsonMapper.builder().build().readTree(response).get("id").asLong();
        org.junit.jupiter.api.Assertions.assertEquals(7,products.findById(productId).orElseThrow().getStock());

        mvc.perform(patch("/api/orders/"+orderId+"/status").contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"CANCELLED\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CANCELLED"));
        org.junit.jupiter.api.Assertions.assertEquals(10,products.findById(productId).orElseThrow().getStock());
        mvc.perform(patch("/api/orders/"+orderId+"/status").contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"CANCELLED\"}"))
            .andExpect(status().isConflict());
    }

    @Test
    void rejectsInvalidProductAndOrderRequests() throws Exception {
        mvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"  \",\"price\":0,\"stock\":-1}"))
            .andExpect(status().isBadRequest()).andExpect(jsonPath("$.validationErrors").exists());
        mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON)
                .content("{\"customerId\":1,\"items\":[]}"))
            .andExpect(status().isBadRequest());
    }

    private long createCustomer() throws Exception {
        String response=mvc.perform(post("/api/customers").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Cliente de Teste\",\"email\":\"teste@example.com\"}"))
            .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return com.fasterxml.jackson.databind.json.JsonMapper.builder().build().readTree(response).get("id").asLong();
    }

    private long createProduct(int stock) throws Exception {
        String response=mvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Produto de Teste\",\"price\":99.90,\"stock\":"+stock+"}"))
            .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return com.fasterxml.jackson.databind.json.JsonMapper.builder().build().readTree(response).get("id").asLong();
    }
}
