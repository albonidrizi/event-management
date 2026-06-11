package com.example.eventmanagement.repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.example.eventmanagement.config.DatabaseConfig;
import com.example.eventmanagement.dto.response.AvailableEventResponse;
import com.example.eventmanagement.dto.response.EventParticipantResponse;
import com.example.eventmanagement.dto.response.RegistrationSummaryResponse;
import com.example.eventmanagement.exception.DatabaseException;
import com.example.eventmanagement.model.Event;
import com.example.eventmanagement.repository.Interface.EventRepository;


public class JdbcEventRepository implements EventRepository {

    private static final String EVENT_SELECT = "SELECT e.id, e.title, e.description, e.category_id, c.name AS category_name, "
                    + "e.event_date, e.capacity, e.status, e.is_active, e.created_at, e.updated_at "
                    + "FROM `event` e JOIN event_category c ON e.category_id = c.id ";

    @Override
    public List<Event> findAll(String status, Long categoryId) {

        StringBuilder sql = new StringBuilder(EVENT_SELECT)
                .append("WHERE e.is_active = TRUE ");

        // Lista params ruan vlerat që do vendosen te ? në PreparedStatement
        List<Object> params = new ArrayList<>();

        // Nëse status është dhënë, shtojmë filter në query
        if (status != null && !status.isBlank()) {
            sql.append("AND e.status = ? ");
            params.add(status);
        }

        // Nëse categoryId është dhënë, shtojmë filter në query
        if (categoryId != null) {
            sql.append("AND e.category_id = ? ");
            params.add(categoryId);
        }

        sql.append("ORDER BY e.event_date");

        try (
                // Hap lidhjen me databazën
                Connection connection = DatabaseConfig.getConnection();

                // Përgatit SQL query
                PreparedStatement statement = connection.prepareStatement(sql.toString())
        ) {
            // Vendos parametrat në PreparedStatement
            // i + 1 sepse PreparedStatement fillon nga 1, jo nga 0
            for (int i = 0; i < params.size(); i++) {
                statement.setObject(i + 1, params.get(i));
            }

            // Ekzekuton SELECT dhe merr rezultatin
            try (ResultSet resultSet = statement.executeQuery()) {
                List<Event> events = new ArrayList<>();

                // Për çdo rresht nga database, krijon një Event object
                while (resultSet.next()) {
                    events.add(JdbcMapper.mapEvent(resultSet));
                }

                return events;
            }

        } catch (SQLException e) {
            // Nëse ndodh gabim database, e mbështjellim në DatabaseException
            throw new DatabaseException("Could not load events", e);
        }
    }

    @Override
    public Optional<Event> findById(Long id) {
        try (Connection connection = DatabaseConfig.getConnection()) {
            return findById(connection, id);
        } catch (SQLException e) {
            throw new DatabaseException("Could not load event", e);
        }
    }

    @Override
    public Optional<Event> findById(Connection connection, Long id) {
        String sql = EVENT_SELECT + "WHERE e.id = ? AND e.is_active = TRUE";

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            // Vendos ID te query
            statement.setLong(1, id);

            try (ResultSet resultSet = statement.executeQuery()) {
                // Nëse gjendet event, kthehet Optional me Event
                // Nëse nuk gjendet, kthehet Optional.empty()
                return resultSet.next()
                        ? Optional.of(JdbcMapper.mapEvent(resultSet))
                        : Optional.empty();
            }

        } catch (SQLException e) {
            throw new DatabaseException("Could not load event", e);
        }
    }

    @Override
    public Event save(Event event) {
        String sql =
                "INSERT INTO `event` (title, description, category_id, event_date, capacity, status, is_active, created_at, updated_at) "
                        + "VALUES (?, ?, ?, ?, ?, ?, TRUE, ?, NULL)";

        try (
                Connection connection = DatabaseConfig.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)
        ) {
            // Vendos datën aktuale si createdAt
            event.setCreatedAt(LocalDateTime.now());

            // Mbush PreparedStatement me vlerat e eventit
            fillStatement(statement, event, true);

            // Ekzekuton INSERT
            statement.executeUpdate();

            // Merr ID që e krijoi database automatikisht
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    event.setId(keys.getLong(1));
                }
            }

            // Eventi është aktiv pas krijimit
            event.setActive(true);

            return event;

        } catch (SQLException e) {
            throw new DatabaseException("Could not save event", e);
        }
    }

    @Override
    public Event update(Long id, Event event) {
        String sql = "UPDATE `event` SET title = ?, description = ?, category_id = ?, event_date = ?, capacity = ?, status = ?, updated_at = ? " +
                "WHERE id = ? AND is_active = TRUE";

        try (Connection connection = DatabaseConfig.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            // Vendos datën aktuale si updatedAt
            event.setUpdatedAt(LocalDateTime.now());

            // Mbush 7 parametrat e parë
            fillStatement(statement, event, false);

            // Parametri i 8-të është ID në WHERE
            statement.setLong(8, id);

            // Nëse executeUpdate kthen 0, do të thotë nuk u gjet event aktiv me atë ID
            if (statement.executeUpdate() == 0) {
                return null;
            }

            event.setId(id);
            event.setActive(true);

            return event;

        } catch (SQLException e) {
            throw new DatabaseException("Could not update event", e);
        }
    }

    @Override
    public boolean softDeleteById(Long id) {
        String sql = "UPDATE `event` SET is_active = FALSE, updated_at = ? WHERE id = ? AND is_active = TRUE";

        try (Connection connection = DatabaseConfig.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setTimestamp(1, JdbcMapper.timestamp(LocalDateTime.now()));
            statement.setLong(2, id);

            return statement.executeUpdate() > 0;

        } catch (SQLException e) {
            throw new DatabaseException("Could not delete event", e);
        }
    }


    @Override
    public boolean hasActiveRegistrations(Long eventId) {
        String sql = "SELECT COUNT(*) FROM event_registration WHERE event_id = ? AND status IN ('REGISTERED', 'ATTENDED')";

        try (Connection connection = DatabaseConfig.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setLong(1, eventId);

            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();

                // Nëse count > 0, eventi ka regjistrime aktive
                return resultSet.getLong(1) > 0;
            }

        } catch (SQLException e) {
            throw new DatabaseException("Could not check event usage", e);
        }
    }

    @Override
    public List<EventParticipantResponse> findParticipantsByEventId(Long eventId) {
        String sql =
                "SELECT p.id AS participant_id, p.full_name, p.email, p.phone, r.status AS registration_status "
                        + "FROM event_registration r JOIN participant p ON r.participant_id = p.id "
                        + "WHERE r.event_id = ? AND r.status <> 'CANCELLED' AND p.is_active = TRUE "
                        + "ORDER BY p.full_name";

        try (
                Connection connection = DatabaseConfig.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)
        ) {
            statement.setLong(1, eventId);

            try (ResultSet resultSet = statement.executeQuery()) {
                List<EventParticipantResponse> participants = new ArrayList<>();

                while (resultSet.next()) {
                    participants.add(JdbcMapper.mapEventParticipant(resultSet));
                }

                return participants;
            }

        } catch (SQLException e) {
            throw new DatabaseException("Could not load event participants", e);
        }
    }

    @Override
    public List<AvailableEventResponse> findAvailableEvents() {
        String sql = "SELECT e.id, e.title, c.name AS category_name, e.event_date, e.capacity, "
                        + "COALESCE(SUM(CASE WHEN r.status = 'REGISTERED' THEN 1 ELSE 0 END), 0) AS registered, "
                        + "(e.capacity - COALESCE(SUM(CASE WHEN r.status = 'REGISTERED' THEN 1 ELSE 0 END), 0)) AS remaining "
                        + "FROM `event` e JOIN event_category c ON e.category_id = c.id "
                        + "LEFT JOIN event_registration r ON e.id = r.event_id "
                        + "WHERE e.is_active = TRUE AND e.status = 'ACTIVE' "
                        + "GROUP BY e.id, e.title, c.name, e.event_date, e.capacity "
                        + "HAVING remaining > 0 ORDER BY e.event_date";

        try (Connection connection = DatabaseConfig.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql);
                ResultSet resultSet = statement.executeQuery() ) {

            List<AvailableEventResponse> events = new ArrayList<>();

            while (resultSet.next()) {
                events.add(JdbcMapper.mapAvailableEvent(resultSet));
            }

            return events;

        } catch (SQLException e) {
            throw new DatabaseException("Could not load available events", e);
        }
    }

    @Override
    public RegistrationSummaryResponse getRegistrationSummary(Long eventId) {
        String sql =
                "SELECT e.id AS event_id, e.title AS event_title, e.capacity, "
                        + "COUNT(r.id) AS total_registrations, "
                        + "COALESCE(SUM(CASE WHEN r.status = 'REGISTERED' THEN 1 ELSE 0 END), 0) AS registered, "
                        + "COALESCE(SUM(CASE WHEN r.status = 'ATTENDED' THEN 1 ELSE 0 END), 0) AS attended, "
                        + "COALESCE(SUM(CASE WHEN r.status = 'CANCELLED' THEN 1 ELSE 0 END), 0) AS cancelled, "
                        + "(e.capacity - COALESCE(SUM(CASE WHEN r.status = 'REGISTERED' THEN 1 ELSE 0 END), 0)) AS remaining, "
                        + "COALESCE(AVG(CASE WHEN r.status = 'ATTENDED' THEN 1 ELSE 0 END), 0) AS attendance_rate "
                        + "FROM `event` e LEFT JOIN event_registration r ON e.id = r.event_id "
                        + "WHERE e.id = ? AND e.is_active = TRUE "
                        + "GROUP BY e.id, e.title, e.capacity";

        try (
                Connection connection = DatabaseConfig.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)
        ) {
            statement.setLong(1, eventId);

            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next()
                        ? JdbcMapper.mapRegistrationSummary(resultSet)
                        : null;
            }

        } catch (SQLException e) {
            throw new DatabaseException("Could not load registration summary", e);
        }
    }

    private void fillStatement(PreparedStatement statement, Event event, boolean insert) throws SQLException {
        statement.setString(1, event.getTitle());
        statement.setString(2, event.getDescription());
        statement.setLong(3, event.getCategoryId());
        statement.setTimestamp(4, JdbcMapper.timestamp(event.getEventDate()));
        statement.setInt(5, event.getCapacity());

        // Nëse status është enum, përdor .name()
        // Nëse status është String, përdor event.getStatus()
        statement.setString(6, event.getStatus().name());

        statement.setTimestamp(
                7,
                JdbcMapper.timestamp(insert ? event.getCreatedAt() : event.getUpdatedAt())
        );
    }



//     ROOM FOR EXTENSIONS

    /**
     * Kërkon eventet duke përdorur search, status dhe categoryId.
     *
     * Metoda gjithashtu përdor pagination përmes:
     * - LIMIT: numri maksimal i eventeve që kthehen
     * - OFFSET: numri i eventeve që duhet të kalohen
     *
     * Query ndërtohet dinamikisht sepse filtrat janë opsionalë.
     * Vlerat e filtrave ruhen në params dhe vendosen në PreparedStatement
     * për të parandaluar SQL injection.
     *
     * Shembull:
     * search = "java"
     * status = "ACTIVE"
     * categoryId = 1
     * limit = 10
     * offset = 0
     *
     * @param search teksti që kërkohet në titull ose përshkrim
     * @param status statusi sipas të cilit filtrohen eventet
     * @param categoryId ID e kategorisë sipas së cilës filtrohen eventet
     * @param limit numri maksimal i eventeve që kthehen
     * @param offset numri i eventeve që kalohen
     * @return lista e eventeve që përputhen me filtrat
     */
    @Override
    public List<Event> search(String search, String status, Long categoryId, int limit, int offset) {
        StringBuilder sql = new StringBuilder(EVENT_SELECT)
                .append("WHERE e.is_active = TRUE ");
        List<Object> params = new ArrayList<>();
        appendSearchFilters(sql, params, search, status, categoryId);
        sql.append("ORDER BY e.event_date LIMIT ? OFFSET ?");
        params.add(limit);
        params.add(offset);

        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                statement.setObject(i + 1, params.get(i));
            }
            try (ResultSet resultSet = statement.executeQuery()) {
                List<Event> events = new ArrayList<>();
                while (resultSet.next()) {
                    events.add(JdbcMapper.mapEvent(resultSet));
                }
                return events;
            }
        } catch (SQLException e) {
            throw new DatabaseException("Could not search events", e);
        }
    }

    /**
     * Numëron numrin total të eventeve që përputhen me filtrat.
     *
     * Kjo metodë përdoret nga pagination për të llogaritur:
     * - totalItems
     * - totalPages
     *
     * Përdor të njëjtët filtra si metoda search(), por nuk përdor
     * LIMIT dhe OFFSET sepse duhet të numërojë të gjitha rezultatet.
     *
     * @param search teksti që kërkohet në titull ose përshkrim
     * @param status statusi sipas të cilit filtrohen eventet
     * @param categoryId ID e kategorisë sipas së cilës filtrohen eventet
     * @return numri total i eventeve që përputhen me filtrat
     */
    @Override
    public long countSearch(String search, String status, Long categoryId) {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM `event` e WHERE e.is_active = TRUE ");
        List<Object> params = new ArrayList<>();
        appendSearchFilters(sql, params, search, status, categoryId);

        try (Connection connection = DatabaseConfig.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                statement.setObject(i + 1, params.get(i));
            }
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return resultSet.getLong(1);
            }
        } catch (SQLException e) {
            throw new DatabaseException("Could not count events", e);
        }
    }

    /**
     * Shton filtrat opsionalë në SQL query dhe vlerat e tyre
     * në listën params.
     *
     * Metoda përdoret nga search() dhe countSearch() që të mos
     * përsëritet i njëjti kod.
     *
     * Nëse search është dhënë, kërkon tekstin te:
     * - title
     * - description
     *
     * LOWER përdoret që kërkimi të mos varet nga shkronjat
     * e mëdha ose të vogla.
     *
     * @param sql query që po ndërtohet
     * @param params vlerat që do të vendosen te PreparedStatement
     * @param search teksti i kërkimit
     * @param status statusi i eventit
     * @param categoryId ID e kategorisë
     */
    private void appendSearchFilters(StringBuilder sql, List<Object> params, String search, String status, Long categoryId) {
        if (search != null && !search.isBlank()) {
            sql.append("AND (LOWER(e.title) LIKE ? OR LOWER(e.description) LIKE ?) ");
            String term = "%" + search.toLowerCase() + "%";
            params.add(term);
            params.add(term);
        }
        if (status != null && !status.isBlank()) {
            sql.append("AND e.status = ? ");
            params.add(status);
        }
        if (categoryId != null) {
            sql.append("AND e.category_id = ? ");
            params.add(categoryId);
        }
    }

    /**
     * Krijon një CSV me participantët e regjistruar në një event.
     *
     * Fillimisht merr participantët përmes
     * findParticipantsByEventId(eventId).
     *
     * Pastaj krijon header-in dhe shton një rresht CSV
     * për secilin participant.
     *
     * CSV mund të shkarkohet dhe të hapet me Excel.
     *
     * @param eventId ID e eventit
     * @return përmbajtja CSV si String
     */
    @Override
    public String exportParticipantsCsv(Long eventId) {
        List<EventParticipantResponse> participants = findParticipantsByEventId(eventId);
        StringBuilder csv = new StringBuilder("participant_id,full_name,email,phone,registration_status\n");
        for (EventParticipantResponse participant : participants) {
            csv.append(participant.getParticipantId()).append(',')
                    .append(csvValue(participant.getFullName())).append(',')
                    .append(csvValue(participant.getEmail())).append(',')
                    .append(csvValue(participant.getPhone())).append(',')
                    .append(csvValue(participant.getRegistrationStatus())).append('\n');
        }
        return csv.toString();
    }

    /**
     * Përgatit një vlerë që të mund të shkruhet në mënyrë të sigurt
     * brenda një CSV file.
     *
     * Nëse vlera është null, kthen tekst bosh.
     *
     * Vlera vendoset brenda thonjëzave.
     * Nëse vetë vlera përmban thonjëza, ato dyfishohen
     * sipas formatit standard CSV.
     *
     * Shembull:
     * Java "Backend" -> "Java ""Backend"""
     *
     * @param value vlera që duhet përgatitur për CSV
     * @return vlera e përgatitur për CSV
     */
    private String csvValue(String value) {
        if (value == null) {
            return "";
        }
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

}