package com.example.mini_application_web.domain;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class EntrepreneurRepository {

    private static final String COLUMNS = "id, name, ca_debut, ca_mi_parcours, ca_fin";

    private final JdbcClient jdbc;

    public EntrepreneurRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<Entrepreneur> findAll() {
        return jdbc.sql("SELECT " + COLUMNS + " FROM entrepreneur ORDER BY id")
                .query(EntrepreneurRepository::map)
                .list();
    }

    public boolean nameTakenByOther(String name, Long excludedId) {
        return jdbc.sql("""
                SELECT EXISTS (
                    SELECT 1 FROM entrepreneur
                    WHERE LOWER(name) = LOWER(:name) AND id <> COALESCE(CAST(:id AS BIGINT), -1)
                )""")
                .param("name", name)
                .param("id", excludedId)
                .query(Boolean.class)
                .single();
    }

    public Entrepreneur create(String name, BigDecimal start, BigDecimal mid, BigDecimal end) {
        return jdbc.sql("""
                INSERT INTO entrepreneur (name, ca_debut, ca_mi_parcours, ca_fin)
                VALUES (:name, :start, :mid, :end)
                RETURNING id, name, ca_debut, ca_mi_parcours, ca_fin""")
                .param("name", name)
                .param("start", start)
                .param("mid", mid)
                .param("end", end)
                .query(EntrepreneurRepository::map)
                .single();
    }

    public boolean update(Entrepreneur e) {
        return jdbc.sql("""
                UPDATE entrepreneur
                SET name = :name, ca_debut = :start, ca_mi_parcours = :mid, ca_fin = :end
                WHERE id = :id""")
                .param("id", e.id())
                .param("name", e.name())
                .param("start", e.start())
                .param("mid", e.mid())
                .param("end", e.end())
                .update() == 1;
    }

    public boolean delete(long id) {
        return jdbc.sql("DELETE FROM entrepreneur WHERE id = :id").param("id", id).update() == 1;
    }

    private static Entrepreneur map(ResultSet rs, int row) throws SQLException {
        return new Entrepreneur(
                rs.getLong("id"),
                rs.getString("name"),
                rs.getBigDecimal("ca_debut"),
                rs.getBigDecimal("ca_mi_parcours"),
                rs.getBigDecimal("ca_fin"));
    }
}
