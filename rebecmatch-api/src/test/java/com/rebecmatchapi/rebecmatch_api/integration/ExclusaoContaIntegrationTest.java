package com.rebecmatchapi.rebecmatch_api.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * Exclusão lógica da conta (soft delete com anonimização): a linha de usuário permanece, os dados
 * pessoais são anonimizados, os dados de saúde e as mensagens são removidos e o acesso é bloqueado.
 */
class ExclusaoContaIntegrationTest extends ApiTestSupport {

    @Test
    void exclusaoDoVoluntarioAnonimizaOsDadosEBloqueiaOAcesso() throws Exception {
        Sessao pesquisador = pesquisador();
        int estudoId = criarEstudo(pesquisador, "Recruiting", "Hipertensão arterial");
        Sessao voluntaria = voluntaria();
        preencherPerfil(voluntaria);
        candidatar(voluntaria, estudoId).andExpect(status().isCreated());
        jdbc.update(
                "INSERT INTO mensagem (autor_id, leitor_id, estudo_id, conteudo, data_envio) "
                        + "VALUES (?, ?, ?, 'Olá', CURRENT_TIMESTAMP)",
                voluntaria.usuarioId(),
                pesquisador.usuarioId(),
                estudoId);
        assertThat(idsDe(get("/api/v1/candidaturas/estudo/" + estudoId), pesquisador)).hasSize(1);

        mvc.perform(autenticado(delete("/api/v1/usuarios/" + voluntaria.usuarioId()), voluntaria))
                .andExpect(status().isNoContent());

        // A conta permanece no banco, marcada como excluída e sem dados pessoais
        Map<String, Object> usuario =
                jdbc.queryForMap("SELECT * FROM usuario WHERE id = ?", voluntaria.usuarioId());
        assertThat(usuario.get("excluido_em")).isNotNull();
        assertThat(usuario.get("nome")).isNull();
        assertThat(usuario.get("sobrenome")).isNull();
        assertThat(usuario.get("documento")).isNull();
        assertThat(usuario.get("telefone")).isNull();
        assertThat(usuario.get("cep")).isNull();
        assertThat(usuario.get("data_nascimento")).isNull();
        assertThat(usuario.get("email")).isNotEqualTo(voluntaria.email());
        assertThat(usuario.get("login")).isNotEqualTo(voluntaria.login());

        // Perfil e candidatura são mantidos; respostas de saúde e mensagens são removidas
        assertThat(contar("SELECT COUNT(*) FROM voluntario WHERE id = ?", voluntaria.perfilId()))
                .isEqualTo(1);
        assertThat(
                        contar(
                                "SELECT COUNT(*) FROM candidatura WHERE voluntario_id = ?",
                                voluntaria.perfilId()))
                .isEqualTo(1);
        assertThat(
                        contar(
                                "SELECT COUNT(*) FROM resposta WHERE voluntario_id = ?",
                                voluntaria.perfilId()))
                .isZero();
        assertThat(
                        contar(
                                "SELECT COUNT(*) FROM mensagem WHERE autor_id = ? OR leitor_id = ?",
                                voluntaria.usuarioId(),
                                voluntaria.usuarioId()))
                .isZero();

        // O token emitido antes da exclusão e as credenciais antigas deixam de valer
        mvc.perform(autenticado(get("/api/v1/usuarios/" + voluntaria.usuarioId()), voluntaria))
                .andExpect(status().isUnauthorized());
        mvc.perform(
                        post("/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        json.writeValueAsString(
                                                Map.of(
                                                        "login",
                                                        voluntaria.login(),
                                                        "senha",
                                                        "senha123"))))
                .andExpect(status().isUnauthorized());

        // O candidato deixa de aparecer para o pesquisador
        assertThat(idsDe(get("/api/v1/candidaturas/estudo/" + estudoId), pesquisador)).isEmpty();
    }

    @Test
    void estudosDePesquisadorExcluidoSaemDaBuscaENaoAceitamCandidaturas() throws Exception {
        String condicao = "Condição " + UUID.randomUUID().toString().substring(0, 8);
        Sessao pesquisador = pesquisador();
        int estudoId = criarEstudo(pesquisador, "Recruiting", condicao);
        Sessao voluntaria = voluntaria();
        preencherPerfil(voluntaria);
        assertThat(idsDe(get("/api/v1/estudos/busca").param("termo", condicao), voluntaria))
                .contains(estudoId);

        mvc.perform(autenticado(delete("/api/v1/usuarios/" + pesquisador.usuarioId()), pesquisador))
                .andExpect(status().isNoContent());

        // O estudo continua no banco, mas sai das listagens e não aceita novas candidaturas
        assertThat(contar("SELECT COUNT(*) FROM estudo WHERE id = ?", estudoId)).isEqualTo(1);
        assertThat(idsDe(get("/api/v1/estudos/busca").param("termo", condicao), voluntaria))
                .doesNotContain(estudoId);
        assertThat(idsDe(get("/api/v1/estudos/recrutando"), voluntaria)).doesNotContain(estudoId);
        assertThat(idsDe(get("/api/v1/estudos"), voluntaria)).doesNotContain(estudoId);
        candidatar(voluntaria, estudoId).andExpect(status().isConflict());
    }

    private org.springframework.test.web.servlet.ResultActions candidatar(
            Sessao voluntario, int estudoId) throws Exception {
        return mvc.perform(
                autenticado(post("/api/v1/candidaturas"), voluntario)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("estudoId", estudoId))));
    }

    private int contar(String sql, Object... parametros) {
        Integer total = jdbc.queryForObject(sql, Integer.class, parametros);
        return total == null ? 0 : total;
    }

    private List<Integer> idsDe(MockHttpServletRequestBuilder request, Sessao sessao)
            throws Exception {
        JsonNode lista =
                json.readTree(
                        mvc.perform(autenticado(request, sessao))
                                .andExpect(status().isOk())
                                .andReturn()
                                .getResponse()
                                .getContentAsString());
        List<Integer> ids = new ArrayList<>();
        lista.forEach(item -> ids.add(item.get("id").asInt()));
        return ids;
    }
}
