package com.atelier.backend.api;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

/**
 * Persistencia API para datos de negocio de la web que no son credenciales.
 * La API es de servicio a servicio; Django determina el propietario usando la
 * sesión autenticada y nunca envía contraseñas de usuario a este módulo.
 */
@RestController
@RequestMapping("/api/v1/web/{recurso}")
public class WebDatosController {
    private static final Set<String> RECURSOS = Set.of(
            "perfil", "coleccion", "favorito", "conversacion", "mensaje",
            "diseno", "auditoria", "actividad_agente");

    private final JdbcTemplate jdbc;
    private final ObjectMapper json;

    public WebDatosController(JdbcTemplate jdbc, ObjectMapper json) {
        this.jdbc = jdbc;
        this.json = json;
    }

    @GetMapping
    public List<Map<String, Object>> listar(
            @PathVariable String recurso,
            @RequestParam(required = false) String propietario) {
        validarRecurso(recurso);
        if (propietario != null && (propietario.isBlank() || propietario.length() > 150)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Propietario inválido.");
        }
        if (propietario == null) {
            return jdbc.query("""
                    SELECT propietario, clave, datos, creado_en, actualizado_en
                    FROM atelier_web_dato WHERE recurso = ?
                    ORDER BY actualizado_en DESC
                    """, (rs, row) -> Map.of(
                        "clave", rs.getString("clave"), "propietario", rs.getString("propietario"),
                        "datos", leer(rs.getString("datos")),
                        "creadoEn", rs.getTimestamp("creado_en").toInstant().toString(),
                        "actualizadoEn", rs.getTimestamp("actualizado_en").toInstant().toString()),
                    recurso);
        }
        return jdbc.query("""
                SELECT clave, datos, creado_en, actualizado_en
                FROM atelier_web_dato
                WHERE recurso = ? AND propietario = ?
                ORDER BY actualizado_en DESC
                """, (rs, row) -> Map.of(
                    "clave", rs.getString("clave"),
                    "datos", leer(rs.getString("datos")),
                    "creadoEn", rs.getTimestamp("creado_en").toInstant().toString(),
                    "actualizadoEn", rs.getTimestamp("actualizado_en").toInstant().toString()),
                recurso, propietario);
    }

    @GetMapping("/{clave}")
    public ResponseEntity<Map<String, Object>> obtener(
            @PathVariable String recurso, @PathVariable String clave,
            @RequestParam String propietario) {
        validar(recurso, propietario);
        Map<String, Object> datos = jdbc.query("""
                SELECT datos FROM atelier_web_dato
                WHERE recurso = ? AND propietario = ? AND clave = ?
                """, rs -> rs.next() ? leer(rs.getString("datos")) : null,
                recurso, propietario, clave);
        return datos == null ? ResponseEntity.notFound().build() : ResponseEntity.ok(datos);
    }

    @PutMapping("/{clave}")
    public Map<String, Object> guardar(
            @PathVariable String recurso, @PathVariable String clave,
            @RequestParam String propietario, @RequestBody Map<String, Object> datos) {
        validar(recurso, propietario);
        try {
            String payload = json.writeValueAsString(datos);
            jdbc.update("""
                    INSERT INTO atelier_web_dato (propietario, recurso, clave, datos)
                    VALUES (?, ?, ?, CAST(? AS JSONB))
                    ON CONFLICT (propietario, recurso, clave)
                    DO UPDATE SET datos = EXCLUDED.datos, actualizado_en = now()
                    """, propietario, recurso, clave, payload);
            return Map.of("clave", clave, "datos", datos);
        } catch (JacksonException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El registro no es JSON válido.");
        }
    }

    @DeleteMapping("/{clave}")
    public void eliminar(
            @PathVariable String recurso, @PathVariable String clave,
            @RequestParam String propietario) {
        validar(recurso, propietario);
        jdbc.update("DELETE FROM atelier_web_dato WHERE recurso = ? AND propietario = ? AND clave = ?",
                recurso, propietario, clave);
    }

    private static void validar(String recurso, String propietario) {
        validarRecurso(recurso);
        if (propietario == null || propietario.isBlank() || propietario.length() > 150) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Falta el propietario del registro.");
        }
    }

    private static void validarRecurso(String recurso) {
        if (!RECURSOS.contains(recurso)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Recurso web no encontrado.");
        }
    }

    private Map<String, Object> leer(String datos) {
        try {
            return json.readValue(datos, new TypeReference<Map<String, Object>>() {});
        } catch (JacksonException ex) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "No se pudo leer el registro guardado.");
        }
    }
}
