package fr.diner.monitor.web;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/** Test d'intégration de l'API du moniteur (contexte Spring complet + MockMvc). */
@SpringBootTest
@AutoConfigureMockMvc
class MonitorControllerTests {

    @Autowired
    MockMvc mvc;

    @BeforeEach
    void reset() throws Exception {
        mvc.perform(delete("/api/events")).andExpect(status().isNoContent());
    }

    private static String json(int id, String type, long h) {
        return """
                {"philosopherId":%d,"philosopherName":"Kant","incarnation":1,"type":"%s",
                 "logicalClock":%d,"mealNumber":1,"physicalTime":"2026-01-01T12:00:00Z"}
                """.formatted(id, type, h);
    }

    private void postEvent(String body, int expectedStatus) throws Exception {
        mvc.perform(post("/api/events").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().is(expectedStatus));
    }

    @Test
    void recoitDesEvenementsEtExposeLEtatDesPhilosophes() throws Exception {
        postEvent(json(7, "HUNGRY", 1), 201);
        postEvent(json(7, "EATING", 2), 201);

        mvc.perform(get("/api/philosophers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(7))
                .andExpect(jsonPath("$[0].name").value("Kant"))
                .andExpect(jsonPath("$[0].state").value("EATING"))
                .andExpect(jsonPath("$[0].lastClock").value(2))
                .andExpect(jsonPath("$[0].active").value(true));

        mvc.perform(get("/api/stats"))
                .andExpect(jsonPath("$.eatingNow").value(1))
                .andExpect(jsonPath("$.totalEvents").value(2));
    }

    @Test
    void historiqueTrieParHorlogeLogique() throws Exception {
        postEvent(json(1, "EATING", 2), 201);
        postEvent(json(1, "HUNGRY", 1), 201);

        mvc.perform(get("/api/philosophers/1/events"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].event.logicalClock").value(1))
                .andExpect(jsonPath("$[1].event.logicalClock").value(2))
                .andExpect(jsonPath("$[0].late").value(true));
    }

    @Test
    void unDoublonRenvoie200() throws Exception {
        postEvent(json(1, "HUNGRY", 1), 201);
        mvc.perform(post("/api/events").contentType(MediaType.APPLICATION_JSON).content(json(1, "HUNGRY", 1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result").value("DUPLICATE"));
    }

    @Test
    void refuseUnEvenementInvalide() throws Exception {
        postEvent(json(0, "HUNGRY", 1), 400);
        postEvent(json(1, "SLEEPING", 1), 400);
        postEvent("pas du json", 400);
    }

    @Test
    void philosopheInconnuRenvoie404() throws Exception {
        mvc.perform(get("/api/philosophers/42")).andExpect(status().isNotFound());
        mvc.perform(get("/api/philosophers/42/events")).andExpect(status().isNotFound());
    }

    @Test
    void chronogrammeEtTableauDeBordDisponibles() throws Exception {
        postEvent(json(1, "HUNGRY", 1), 201);
        mvc.perform(get("/api/timeline?seconds=30"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rows[0].id").value(1));
        mvc.perform(get("/"))
                .andExpect(status().isOk());
        mvc.perform(get("/index.html"))
                .andExpect(content().string(containsString("<script src=\"app.js\"></script>")));
    }
}
