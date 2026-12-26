package tn.esprit.backend;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.backend.entity.Entreprise;
import tn.esprit.backend.entity.Equipe;
import tn.esprit.backend.entity.Projet;
import tn.esprit.backend.entity.ProjetDetaille;
import tn.esprit.backend.repository.EntrepriseRepository;
import tn.esprit.backend.repository.EquipeRepository;
import tn.esprit.backend.repository.ProjetDetailleRepository;
import tn.esprit.backend.repository.ProjetRepository;

import java.util.ArrayList;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Teste l'API REST de bout en bout (contrôleur, service, repository) sur H2. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ApiIntegrationTests {

    @Autowired
    MockMvc mvc;
    @Autowired
    EntrepriseRepository entreprises;
    @Autowired
    EquipeRepository equipes;
    @Autowired
    ProjetRepository projets;
    @Autowired
    ProjetDetailleRepository details;

    private Entreprise entreprise() {
        return entreprises.save(Entreprise.builder().nom("Esprit").adresse("Ariana").build());
    }

    private Equipe equipe() {
        return equipes.save(Equipe.builder().nom("Ops").specialite("CI/CD").projets(new ArrayList<>()).build());
    }

    private Projet projet() {
        return projets.save(Projet.builder().sujet("Pipeline").build());
    }

    private ProjetDetaille detail() {
        return details.save(ProjetDetaille.builder().description("Images").technologie("Docker").build());
    }

    @Test
    void entrepriseCrud() throws Exception {
        mvc.perform(post("/entreprise/add").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nom\":\"Acme\",\"adresse\":\"Tunis\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.nom").value("Acme"));

        Long id = entreprise().getId();
        mvc.perform(put("/entreprise/update").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":" + id + ",\"nom\":\"Esprit 2\",\"adresse\":\"Tunis\"}"))
                .andExpect(jsonPath("$.nom").value("Esprit 2"));
        mvc.perform(get("/entreprise/get/" + id)).andExpect(jsonPath("$.nom").value("Esprit 2"));
        mvc.perform(get("/entreprise/all")).andExpect(jsonPath("$.length()").value(2));
        mvc.perform(delete("/entreprise/delete/" + id)).andExpect(status().isOk());
        assertThat(entreprises.findById(id)).isEmpty();
    }

    @Test
    void equipeCrud() throws Exception {
        mvc.perform(post("/equipe/add").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nom\":\"Dev\",\"specialite\":\"Java\"}"))
                .andExpect(jsonPath("$.specialite").value("Java"));

        Long id = equipe().getId();
        mvc.perform(put("/equipe/update").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":" + id + ",\"nom\":\"SRE\",\"specialite\":\"K8s\"}"))
                .andExpect(jsonPath("$.nom").value("SRE"));
        mvc.perform(get("/equipe/get/" + id)).andExpect(jsonPath("$.nom").value("SRE"));
        mvc.perform(get("/equipe/all")).andExpect(jsonPath("$.length()").value(2));
        mvc.perform(delete("/equipe/delete/" + id)).andExpect(status().isOk());
        assertThat(equipes.findById(id)).isEmpty();
    }

    @Test
    void equipeEstAffecteeAUneEntrepriseEtAUnProjet() throws Exception {
        Equipe equipe = equipe();
        Entreprise entreprise = entreprise();
        Projet projet = projet();

        mvc.perform(put("/equipe/assign-entreprise/" + equipe.getId() + "/" + entreprise.getId()))
                .andExpect(jsonPath("$.entreprise.nom").value("Esprit"));
        mvc.perform(get("/equipe/by-entreprise/" + entreprise.getId()))
                .andExpect(jsonPath("$.length()").value(1));
        mvc.perform(put("/equipe/assign-projet/" + equipe.getId() + "/" + projet.getId()))
                .andExpect(status().isOk());
        assertThat(equipes.findById(equipe.getId()).orElseThrow().getProjets()).contains(projet);
    }

    @Test
    void projetCrud() throws Exception {
        mvc.perform(post("/projet/add").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sujet\":\"Migration\"}"))
                .andExpect(jsonPath("$.sujet").value("Migration"));

        Long id = projet().getId();
        mvc.perform(put("/projet/update").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":" + id + ",\"sujet\":\"Supervision\"}"))
                .andExpect(jsonPath("$.sujet").value("Supervision"));
        mvc.perform(get("/projet/get/" + id)).andExpect(jsonPath("$.sujet").value("Supervision"));
        mvc.perform(get("/projet/all")).andExpect(jsonPath("$.length()").value(2));
        mvc.perform(delete("/projet/delete/" + id)).andExpect(status().isOk());
        assertThat(projets.findById(id)).isEmpty();
    }

    @Test
    void projetDetailleCrudEtAffectation() throws Exception {
        mvc.perform(post("/projet-detaille/add").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"API\",\"technologie\":\"Spring\","
                                + "\"coutProvisoire\":1500.5,\"dateDebut\":\"2026-12-01\"}"))
                .andExpect(jsonPath("$.dateDebut").value("2026-12-01"));

        Long id = detail().getId();
        Long projetId = projet().getId();
        mvc.perform(put("/projet-detaille/update").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":" + id + ",\"description\":\"UI\",\"technologie\":\"Angular\"}"))
                .andExpect(jsonPath("$.technologie").value("Angular"));
        mvc.perform(put("/projet-detaille/assign-projet/" + id + "/" + projetId))
                .andExpect(status().isOk());
        mvc.perform(get("/projet-detaille/by-projet/" + projetId))
                .andExpect(jsonPath("$[0].id").value(id));
        mvc.perform(get("/projet-detaille/get/" + id)).andExpect(jsonPath("$.description").value("UI"));
        mvc.perform(get("/projet-detaille/all")).andExpect(jsonPath("$.length()").value(2));
        mvc.perform(delete("/projet-detaille/delete/" + id)).andExpect(status().isOk());
        assertThat(details.findById(id)).isEmpty();
    }

    @Test
    void healthEstExpose() throws Exception {
        mvc.perform(get("/actuator/health")).andExpect(jsonPath("$.status").value("UP"));
    }
}
