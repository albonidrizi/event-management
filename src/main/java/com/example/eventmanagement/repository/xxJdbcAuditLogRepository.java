package com.example.eventmanagement.repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import com.example.eventmanagement.config.DatabaseConfig;
import com.example.eventmanagement.dto.response.xxAuditLogResponse;
import com.example.eventmanagement.exception.DatabaseException;
import com.example.eventmanagement.repository.Interface.AuditLogRepository;

/**
 * JDBC implementation e AuditLogRepository.
 *
 * Kjo klasë komunikon direkt me tabelën audit_log
 * duke përdorur JDBC dhe PreparedStatement.
 *
 * Përdoret për:
 * - ruajtjen e veprimeve që ndodhin në sistem
 * - marrjen e historisë së veprimeve
 */
public class xxJdbcAuditLogRepository implements AuditLogRepository {

    /**
     * save() = ruan një veprim të ri në audit_log brenda transaction-it ekzistues.
     *
     * Merr një Connection nga Service, sepse audit log zakonisht
     * duhet të ruhet brenda të njëjtit transaction me veprimin kryesor.
     *
     * Shembull:
     * Kur participant-i bën check-in, ruhet:
     * entityName = "event_registration"
     * entityId = 5
     * action = "CHECK_IN"
     * details = "Participant checked in"
     * changedBy = "system"
     *
     * PreparedStatement përdoret për vendosjen e sigurt të parametrave
     * dhe mbrojtjen nga SQL injection.
     *
     * @param connection lidhja ekzistuese me databazën
     * @param entityName emri i objektit ose tabelës së ndryshuar
     * @param entityId ID e objektit të ndryshuar
     * @param action veprimi që është kryer
     * @param details informacion shtesë rreth veprimit
     * @param changedBy përdoruesi ose sistemi që kreu veprimin
     */
    @Override
    public void save(Connection connection, String entityName, Long entityId, String action, String details, String changedBy) {
        String sql = "INSERT INTO audit_log (entity_name, entity_id, action, details, changed_by) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, entityName);
            statement.setLong(2, entityId);
            statement.setString(3, action);
            statement.setString(4, details);
            statement.setString(5, changedBy);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Could not save audit log", e);
        }
    }

    /**
     * findAll() = lexon të gjitha audit logs dhe i rendit nga më i riu te më i vjetri.
     *
     * Merr të gjitha audit logs nga databaza.
     * Rezultatet renditen nga veprimi më i ri tek ai më i vjetër,
     * duke përdorur ORDER BY changed_at DESC.
     *
     * Për çdo rresht të ResultSet, JdbcMapper krijon
     * një AuditLogResponse.
     *
     * @return lista me të gjitha audit logs
     */
    @Override
    public List<xxAuditLogResponse> findAll() {
        String sql = "SELECT id, entity_name, entity_id, action, details, changed_by, changed_at FROM audit_log ORDER BY changed_at DESC";
        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            List<xxAuditLogResponse> logs = new ArrayList<>();
            while (resultSet.next()) {
                logs.add(JdbcMapper.mapAuditLog(resultSet));
            }
            return logs;
        } catch (SQLException e) {
            throw new DatabaseException("Could not load audit logs", e);
        }
    }
}
