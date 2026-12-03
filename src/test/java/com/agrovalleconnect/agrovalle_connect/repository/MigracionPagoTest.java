package com.agrovalleconnect.agrovalle_connect.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationInfo;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * T02-HU07: las migraciones Flyway (V1 + V2) crean un esquema que coincide con
 * las entidades JPA. Hibernate arranca en modo {@code validate}, así que si la
 * tabla pago de V2 no corresponde a model/Pago el contexto no levanta.
 *
 * <p>Usa su propia base H2 con el pool Hikari (no la base embebida de
 * {@code @DataJpaTest}): H2 evalúa los CHECK con la sesión que los creó, y la
 * base embebida cierra la conexión de Flyway al terminar la migración.
 */
@DataJpaTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:migraciones;DB_CLOSE_DELAY=-1",
        "spring.flyway.enabled=true",
        "spring.jpa.hibernate.ddl-auto=validate"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class MigracionPagoTest {

    @Autowired
    private Flyway flyway;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void aplicaLasMigracionesHastaLaTablaPago() {
        List<String> versiones = Arrays.stream(flyway.info().applied())
                .map(MigrationInfo::getVersion)
                .map(Object::toString)
                .toList();

        assertThat(versiones).contains("1", "2");
    }

    @Test
    void laMigracionImpideDosPagosParaElMismoPedido() {
        long pedidoId = crearPedido();
        insertarPagoPendiente(pedidoId);

        assertThatThrownBy(() -> insertarPagoPendiente(pedidoId))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void laMigracionExigeReferenciaEnUnPagoAprobado() {
        long pedidoId = crearPedido();

        assertThatThrownBy(() -> jdbc.update(
                "INSERT INTO pago (pedido_id, metodo, monto, estado, clave_idempotencia, fecha_pago)"
                        + " VALUES (?, 'SIMULADOR', 1000, 'APROBADO', ?, CURRENT_TIMESTAMP)",
                pedidoId, UUID.randomUUID()))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    private void insertarPagoPendiente(long pedidoId) {
        jdbc.update(
                "INSERT INTO pago (pedido_id, metodo, monto, clave_idempotencia)"
                        + " VALUES (?, 'SIMULADOR', 1000, ?)",
                pedidoId, UUID.randomUUID());
    }

    private long crearPedido() {
        String correo = UUID.randomUUID().toString().substring(0, 8) + "@correo.co";
        jdbc.update("INSERT INTO usuario (nombre, password_hash, correo, rol)"
                + " VALUES ('Compradora', 'hash', ?, 'COMPRADOR')", correo);
        Long usuarioId = jdbc.queryForObject(
                "SELECT id FROM usuario WHERE correo = ?", Long.class, correo);
        String documento = UUID.randomUUID().toString().substring(0, 10);
        jdbc.update("INSERT INTO comprador (documento, tipo_comprador, usuario_id)"
                + " VALUES (?, 'INDIVIDUAL', ?)", documento, usuarioId);
        Long compradorId = jdbc.queryForObject(
                "SELECT id FROM comprador WHERE documento = ?", Long.class, documento);
        jdbc.update("INSERT INTO pedido (comprador_id, costo_flete) VALUES (?, 0)", compradorId);
        return jdbc.queryForObject(
                "SELECT MAX(id) FROM pedido WHERE comprador_id = ?", Long.class, compradorId);
    }
}
