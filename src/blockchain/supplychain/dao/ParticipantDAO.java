package blockchain.supplychain.dao;

import blockchain.supplychain.db.DBConnection;
import blockchain.supplychain.exception.DatabaseException;
import blockchain.supplychain.exception.DatabaseExceptionMapper;
import blockchain.supplychain.model.ParticipantStatus;
import blockchain.supplychain.model.Role;
import blockchain.supplychain.participant.Participant;
import blockchain.supplychain.participant.ParticipantFactory;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ParticipantDAO implements GenericDAO<Participant, Integer> {

    private static final String SELECT = "SELECT * FROM users WHERE role <> 'ADMIN'";
    private static final String UPDATE_STATUS = "UPDATE users SET status = ? WHERE user_id = ? AND role <> 'ADMIN'";

    private final DBConnection db = DBConnection.getInstance();

    @Override
    public Optional<Participant> findById(Integer id) throws DatabaseException {
        try (Connection con = db.getConnection()) {
            return findById(con, id);
        } catch (SQLException e) {
            throw DatabaseExceptionMapper.translate("ParticipantDAO.findById", e);
        }
    }

    public Optional<Participant> findById(Connection con, int id) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SELECT + " AND user_id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public List<Participant> findAll() throws DatabaseException {
        return query(SELECT + " ORDER BY created_at DESC", null);
    }

    public List<Participant> findActiveByRole(Role role) throws DatabaseException {
        return query(SELECT + " AND status = 'ACTIVE' AND role = ? ORDER BY company", role.name());
    }

    public boolean updateStatus(int userId, ParticipantStatus status) throws DatabaseException {
        try (Connection con = db.getConnection();
             PreparedStatement ps = con.prepareStatement(UPDATE_STATUS)) {
            ps.setString(1, status.name());
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw DatabaseExceptionMapper.translate("ParticipantDAO.updateStatus", e);
        }
    }

    private List<Participant> query(String sql, String param) throws DatabaseException {
        List<Participant> list = new ArrayList<>();
        try (Connection con = db.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            if (param != null) {
                ps.setString(1, param);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            throw DatabaseExceptionMapper.translate("ParticipantDAO.query", e);
        }
        return list;
    }

    private Participant mapRow(ResultSet rs) throws SQLException {
        return ParticipantFactory.create(Role.valueOf(rs.getString("role")), rs.getInt("user_id"),
                rs.getString("username"), rs.getString("full_name"), rs.getString("company"),
                rs.getString("location"), rs.getString("email"), rs.getString("phone"),
                ParticipantStatus.valueOf(rs.getString("status")));
    }
}
