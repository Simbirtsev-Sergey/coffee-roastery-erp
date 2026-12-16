package leti.coffeeroasteryerp.storage.roastdegree;

import leti.coffeeroasteryerp.dto.catalog.RoastDegree;
import leti.coffeeroasteryerp.exception.ConflictException;
import leti.coffeeroasteryerp.exception.NotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class RoastDegreeDbStorage implements RoastDegreeStorage {
    private final JdbcTemplate jdbc;

    @Autowired
    public RoastDegreeDbStorage(final JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<RoastDegree> findAll() {
        return jdbc.query("SELECT id, name, loss_percent FROM roast_degrees ORDER BY loss_percent, name, id",
                (row, index) -> new RoastDegree(row.getLong("id"), row.getString("name"),
                        row.getBigDecimal("loss_percent").stripTrailingZeros().toPlainString()));
    }

    @Override
    public void save(final Long id, final RoastDegree.Request request) {
        String name = request.name().strip();
        try {
            if (id == null) {
                jdbc.update("INSERT INTO roast_degrees (name, loss_percent) VALUES (?, ?)", name, request.lossPercent());
            } else if (jdbc.update("UPDATE roast_degrees SET name = ?, loss_percent = ? WHERE id = ?",
                    name, request.lossPercent(), id) == 0) {
                throw new NotFoundException("Степень обжарки не найдена");
            }
        } catch (DuplicateKeyException exception) {
            throw new ConflictException("Степень обжарки с таким названием уже существует");
        }
    }

    @Override
    public void delete(final Long id) {
        try {
            if (jdbc.update("DELETE FROM roast_degrees WHERE id = ?", id) == 0) {
                throw new NotFoundException("Степень обжарки не найдена");
            }
        } catch (DataIntegrityViolationException exception) {
            throw new ConflictException("Степень обжарки используется в производстве");
        }
    }
}
