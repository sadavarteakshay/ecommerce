package com.ecommerce.product.doubles;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ecommerce.product.controllers.ProductController;
import com.ecommerce.product.exceptions.GlobalExceptionHandler;
import com.ecommerce.product.models.Category;
import com.ecommerce.product.models.Product;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

/** Same controller, exercised with hand-written doubles instead of Mockito: no Spring context needed. */
class ProductControllerWithDoublesTest {

    @Test
    void fakeKeepsStateBetweenCalls() throws Exception {
        MockMvc mvc = standalone(new FakeProductService());

        mvc.perform(post("/products").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Backpack\",\"price\":10,\"category\":\"bags\"}"))
                .andExpect(status().isCreated());

        mvc.perform(get("/products/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Backpack"));
        mvc.perform(get("/products/categories")).andExpect(jsonPath("$[0]").value("bags"));

        mvc.perform(delete("/products/1")).andExpect(status().isNoContent());
        mvc.perform(get("/products/1")).andExpect(status().isNotFound());
    }

    @Test
    void stubAlwaysAnswersTheSame() throws Exception {
        Product canned = new Product("42", "Canned", "d", 1.0, "i", new Category(null, "canned"));
        MockMvc mvc = standalone(new StubProductService(canned));

        mvc.perform(get("/products/anything"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("42"));
        mvc.perform(get("/products")).andExpect(jsonPath("$.content.length()").value(1));
    }

    private MockMvc standalone(com.ecommerce.product.services.ProductService service) {
        return MockMvcBuilders.standaloneSetup(new ProductController(service))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }
}
