package tn.unishop.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.CannotCreateTransactionException;
import tn.unishop.service.ProduitService;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class GlobalExceptionHandlerTest {

    private ProduitService produitService;
    private MockMvc mockMvc;

    @BeforeEach
    void initialiser() {
        produitService = mock(ProduitService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new ProduitController(produitService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void erreurDaccesALaBaseRetourne503() throws Exception {
        when(produitService.lister())
                .thenThrow(new DataAccessResourceFailureException("Communications link failure"));

        mockMvc.perform(get("/api/produits"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503))
                .andExpect(jsonPath("$.error").value("Service Unavailable"))
                .andExpect(jsonPath("$.message").value(
                        "La base de données est momentanément indisponible. Veuillez réessayer plus tard."))
                .andExpect(jsonPath("$.path").value("/api/produits"));
    }

    @Test
    void echecD_OuvertureDeTransactionRetourne503() throws Exception {
        when(produitService.lister())
                .thenThrow(new CannotCreateTransactionException("Could not open JDBC Connection for transaction"));

        mockMvc.perform(get("/api/produits"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503))
                .andExpect(jsonPath("$.message", containsString("momentanément indisponible")))
                .andExpect(jsonPath("$.path").value("/api/produits"));
    }
}
