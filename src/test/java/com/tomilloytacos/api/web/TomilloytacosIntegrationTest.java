package com.tomilloytacos.api.web;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tomilloytacos.api.domain.MenuCategory;
import com.tomilloytacos.api.domain.MenuItem;
import com.tomilloytacos.api.repository.MenuItemRepository;
import com.tomilloytacos.api.repository.OrderRepository;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@ActiveProfiles("test")
class TomilloytacosIntegrationTest {

    private static final String VALID_API_KEY = "test-staff-secret-key";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private MenuItemRepository menuItemRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Test
    void seedMenuIsLoadedAndFilteredProperly() throws Exception {
        mockMvc.perform(get("/api/v1/menu"))
                .andExpect(status().isOk())
                .andExpect(header().exists("X-Request-Id"))
                .andExpect(jsonPath("$", hasSize(org.hamcrest.Matchers.greaterThanOrEqualTo(8))));

        mockMvc.perform(get("/api/v1/menu").param("category", "BEBIDAS"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].category", is("BEBIDAS")));
    }

    @Test
    void createOrderCalculatesTotalOnServerIgnoringManipulatedPrices() throws Exception {
        MenuItem taco = menuItemRepository.save(
                new MenuItem("Taco Test Pastor", MenuCategory.TACOS, new BigDecimal("3.50"), true)
        );
        MenuItem bebida = menuItemRepository.save(
                new MenuItem("Agua Test Horchata", MenuCategory.BEBIDAS, new BigDecimal("2.75"), true)
        );

        // Client attempts to inject manipulated unitPrice/price/total fields
        String payload = """
                {
                  "customerName": "Ana Lopez",
                  "idempotencyKey": "idem-price-check-001",
                  "total": 0.01,
                  "items": [
                    { "menuItemId": %d, "quantity": 2, "unitPrice": 0.01, "price": 0.01 },
                    { "menuItemId": %d, "quantity": 1, "unitPrice": 0.00 }
                  ]
                }
                """.formatted(taco.getId(), bebida.getId());

        mockMvc.perform(post("/api/v1/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-Request-Id", "req-price-test")
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(header().string("X-Request-Id", "req-price-test"))
                .andExpect(jsonPath("$.status", is("RECEIVED")))
                .andExpect(jsonPath("$.total", is(9.75)))
                .andExpect(jsonPath("$.items[0].unitPrice", is(3.50)))
                .andExpect(jsonPath("$.items[0].subtotal", is(7.00)))
                .andExpect(jsonPath("$.items[1].unitPrice", is(2.75)));
    }

    @Test
    void createOrderIsIdempotentAndReturns200OnReplay() throws Exception {
        MenuItem taco = menuItemRepository.save(
                new MenuItem("Taco Test Idem", MenuCategory.TACOS, new BigDecimal("4.00"), true)
        );

        String payload = """
                {
                  "customerName": "Carlos Perez",
                  "idempotencyKey": "idem-replay-key-999",
                  "items": [
                    { "menuItemId": %d, "quantity": 3 }
                  ]
                }
                """.formatted(taco.getId());

        long countBefore = orderRepository.count();

        MvcResult firstResult = mockMvc.perform(post("/api/v1/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", notNullValue()))
                .andExpect(jsonPath("$.total", is(12.00)))
                .andReturn();

        JsonNode firstJson = objectMapper.readTree(firstResult.getResponse().getContentAsString());
        long orderId = firstJson.get("id").asLong();

        mockMvc.perform(post("/api/v1/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is((int) orderId)))
                .andExpect(jsonPath("$.total", is(12.00)));

        assertThat(orderRepository.count()).isEqualTo(countBefore + 1);

        mockMvc.perform(get("/api/v1/orders/{id}", orderId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customerName", is("Carlos Perez")));
    }

    @Test
    void createOrderRejectsUnavailableItemWith409() throws Exception {
        MenuItem unavailable = menuItemRepository.save(
                new MenuItem("Taco Agotado", MenuCategory.TACOS, new BigDecimal("4.50"), false)
        );

        String payload = """
                {
                  "customerName": "Luis Gomez",
                  "idempotencyKey": "idem-unavailable-001",
                  "items": [
                    { "menuItemId": %d, "quantity": 1 }
                  ]
                }
                """.formatted(unavailable.getId());

        mockMvc.perform(post("/api/v1/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status", is(409)))
                .andExpect(jsonPath("$.requestId", notNullValue()));
    }

    @Test
    void staffEndpointsRejectMissingOrInvalidApiKeyWith401() throws Exception {
        mockMvc.perform(get("/api/v1/kitchen/orders"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().exists("X-Request-Id"))
                .andExpect(jsonPath("$.status", is(401)))
                .andExpect(jsonPath("$.error", is("Unauthorized")));

        mockMvc.perform(get("/api/v1/kitchen/orders")
                        .header("X-API-Key", "wrong-key"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status", is(401)));

        mockMvc.perform(post("/api/v1/menu")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-API-Key", "wrong-key")
                        .content("""
                                {
                                  "name": "Taco Secreto",
                                  "category": "TACOS",
                                  "price": 5.00
                                }
                                """))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(patch("/api/v1/menu/1/availability")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"available\": false}"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/v1/menu").param("includeUnavailable", "true"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status", is(401)))
                .andExpect(jsonPath("$.error", is("Unauthorized")));

        mockMvc.perform(get("/api/v1/menu")
                        .param("includeUnavailable", "TRUE")
                        .header("X-API-Key", "wrong-key"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status", is(401)));

        mockMvc.perform(get("/api/v1/menu").param("includeUnavailable", "false"))
                .andExpect(status().isOk());
    }

    @Test
    void kitchenTransitionsValidateValidAndInvalidChanges() throws Exception {
        MenuItem taco = menuItemRepository.save(
                new MenuItem("Taco Test Kitchen", MenuCategory.TACOS, new BigDecimal("3.00"), true)
        );

        MvcResult createResult = mockMvc.perform(post("/api/v1/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "customerName": "Marta Diaz",
                                  "idempotencyKey": "idem-kitchen-flow-001",
                                  "items": [
                                    { "menuItemId": %d, "quantity": 2 }
                                  ]
                                }
                                """.formatted(taco.getId())))
                .andExpect(status().isCreated())
                .andReturn();

        long orderId = objectMapper.readTree(createResult.getResponse().getContentAsString()).get("id").asLong();

        // Invalid transition: RECEIVED -> READY
        mockMvc.perform(patch("/api/v1/kitchen/orders/{id}/status", orderId)
                        .header("X-API-Key", VALID_API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"READY\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status", is(409)));

        // Valid: RECEIVED -> PREPARING -> READY -> DELIVERED
        mockMvc.perform(patch("/api/v1/kitchen/orders/{id}/status", orderId)
                        .header("X-API-Key", VALID_API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"PREPARING\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("PREPARING")));

        mockMvc.perform(get("/api/v1/kitchen/orders")
                        .header("X-API-Key", VALID_API_KEY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == %d)]".formatted(orderId)).exists());

        mockMvc.perform(patch("/api/v1/kitchen/orders/{id}/status", orderId)
                        .header("X-API-Key", VALID_API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"READY\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("READY")));

        mockMvc.perform(patch("/api/v1/kitchen/orders/{id}/status", orderId)
                        .header("X-API-Key", VALID_API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"DELIVERED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("DELIVERED")));

        // Invalid after terminal status: DELIVERED -> CANCELLED
        mockMvc.perform(patch("/api/v1/kitchen/orders/{id}/status", orderId)
                        .header("X-API-Key", VALID_API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"CANCELLED\"}"))
                .andExpect(status().isConflict());

        // Delivered order should no longer appear in active kitchen queue
        mockMvc.perform(get("/api/v1/kitchen/orders")
                        .header("X-API-Key", VALID_API_KEY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == %d)]".formatted(orderId)).doesNotExist());
    }

    @Test
    void staffCanCreateMenuItemAndToggleAvailability() throws Exception {
        MvcResult created = mockMvc.perform(post("/api/v1/menu")
                        .header("X-API-Key", VALID_API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Taco de Lengua",
                                  "category": "TACOS",
                                  "price": 4.25
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.available", is(true)))
                .andReturn();

        long menuId = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(patch("/api/v1/menu/{id}/availability", menuId)
                        .header("X-API-Key", VALID_API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"available\": false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available", is(false)));

        // Hidden by default
        mockMvc.perform(get("/api/v1/menu"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == %d)]".formatted(menuId)).doesNotExist());

        // Visible to staff with includeUnavailable=true and valid X-API-Key
        mockMvc.perform(get("/api/v1/menu")
                        .param("includeUnavailable", "true")
                        .header("X-API-Key", VALID_API_KEY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == %d)]".formatted(menuId)).exists());
    }

    @Test
    void validationAndNotFoundReturnConsistentJsonErrors() throws Exception {
        mockMvc.perform(post("/api/v1/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "customerName": "",
                                  "idempotencyKey": "",
                                  "items": []
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.fieldErrors.customerName", notNullValue()))
                .andExpect(jsonPath("$.trace").doesNotExist());

        mockMvc.perform(get("/api/v1/orders/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)))
                .andExpect(jsonPath("$.trace").doesNotExist());
    }
}
