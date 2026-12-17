package leti.coffeeroasteryerp.storage.production;

import leti.coffeeroasteryerp.dto.catalog.Catalog;
import leti.coffeeroasteryerp.dto.catalog.Item;
import leti.coffeeroasteryerp.dto.production.PackagingSpecificationReference;
import leti.coffeeroasteryerp.dto.production.PackagingState;
import leti.coffeeroasteryerp.dto.production.PackagingTask;
import leti.coffeeroasteryerp.dto.production.ProductionLot;
import leti.coffeeroasteryerp.dto.production.RoastingState;
import leti.coffeeroasteryerp.dto.production.RoastingTask;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public class ProductionDbStorage implements ProductionStorage {
    private static final String SELECT_PACKAGING = """
            SELECT t.id, i.name, t.planned_packs, t.actual_packs::bigint AS actual_packs, t.status, o.lot_number, o.expires_on
            FROM packaging_tasks t JOIN catalog_items i ON i.id = t.finished_item_id
            LEFT JOIN stock_lots o ON o.id = t.output_lot_id
            """;

    private static final RowMapper<PackagingTask> PACKAGING_MAPPER = (row, index) -> new PackagingTask(
            row.getLong("id"), row.getString("name"), row.getLong("planned_packs"),
            row.getObject("actual_packs", Long.class), row.getString("status"), row.getString("lot_number"),
            row.getObject("expires_on", LocalDate.class));

    private final JdbcTemplate jdbc;

    @Autowired
    public ProductionDbStorage(final JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<ProductionLot> findLots() {
        return jdbc.query("""
                SELECT l.id, l.item_id, i.name, i.category, i.unit, l.lot_number,
                       b.quantity - coalesce(r.quantity, 0) AS available
                FROM stock_balances b JOIN stock_lots l ON l.id = b.lot_id
                JOIN catalog_items i ON i.id = l.item_id
                LEFT JOIN active_stock_reservations r ON r.lot_id = l.id AND r.location = b.location
                WHERE b.location = 'PRODUCTION' AND b.quantity > 0
                  AND i.category IN ('GREEN_COFFEE', 'ROASTED_COFFEE', 'PACKAGING')
                ORDER BY i.name, l.lot_number, l.id
                """, (row, index) -> new ProductionLot(row.getLong("id"), row.getLong("item_id"),
                row.getString("name"), Catalog.ItemCategory.valueOf(row.getString("category")),
                row.getString("unit"), row.getString("lot_number"), decimal(row.getBigDecimal("available"))));
    }

    @Override
    public Optional<Item> findRoastedItemForShare(final long itemId) {
        return jdbc.query("""
                SELECT id, name, category, unit FROM catalog_items
                WHERE id = ? AND category = 'ROASTED_COFFEE' FOR SHARE
                """, (row, index) -> new Item(row.getLong("id"), row.getString("name"),
                Catalog.ItemCategory.valueOf(row.getString("category")), row.getString("unit")), itemId)
                .stream().findFirst();
    }

    @Override
    public List<RoastingTask> findRoastingTasks() {
        return findRoastingTasks(false);
    }

    @Override
    public List<RoastingTask> findCompletedRoastingTasks() {
        return findRoastingTasks(true);
    }

    private List<RoastingTask> findRoastingTasks(final boolean completedOnly) {
        return jdbc.query("""
                SELECT t.*, g.lot_number AS green_number, i.name AS green_name, d.name AS degree_name,
                       o.lot_number AS output_number,
                       round(planned_green_kg * (1 - t.loss_percent * 0.01), 3) AS planned_roasted_kg,
                       round((actual_green_kg - actual_roasted_kg) * 100 / actual_green_kg, 3) AS actual_loss_percent
                FROM roasting_tasks t JOIN stock_lots g ON g.id = t.green_lot_id
                JOIN catalog_items i ON i.id = g.item_id JOIN roast_degrees d ON d.id = t.roast_degree_id
                LEFT JOIN stock_lots o ON o.id = t.output_lot_id
                WHERE NOT ? OR t.status = 'COMPLETED'
                ORDER BY t.id DESC
                """, (row, index) -> new RoastingTask(row.getLong("id"), row.getLong("green_lot_id"),
                row.getString("green_number"), row.getString("green_name"), row.getString("degree_name"),
                decimal(row.getBigDecimal("loss_percent")), decimal(row.getBigDecimal("planned_green_kg")),
                decimal(row.getBigDecimal("planned_roasted_kg")), decimal(row.getBigDecimal("actual_green_kg")),
                decimal(row.getBigDecimal("actual_roasted_kg")), decimal(row.getBigDecimal("actual_loss_percent")),
                row.getString("status"), row.getString("output_number")), completedOnly);
    }

    @Override
    public Optional<RoastingState> findRoastingTaskForUpdate(final long id) {
        return jdbc.query("""
                SELECT green_lot_id, actual_green_kg, actual_roasted_kg, status
                FROM roasting_tasks WHERE id = ? FOR UPDATE
                """, (row, index) -> new RoastingState(row.getLong("green_lot_id"), row.getBigDecimal("actual_green_kg"),
                row.getBigDecimal("actual_roasted_kg"), row.getString("status")), id).stream().findFirst();
    }

    @Override
    public Optional<BigDecimal> findRoastLossForShare(final long roastDegreeId) {
        return jdbc.queryForList("SELECT loss_percent FROM roast_degrees WHERE id = ? FOR SHARE",
                BigDecimal.class, roastDegreeId).stream().findFirst();
    }

    @Override
    public long createRoastingTask(final RoastingTask.Create request, final BigDecimal lossPercent) {
        return jdbc.queryForObject("""
                INSERT INTO roasting_tasks (green_lot_id, roast_degree_id, loss_percent, planned_green_kg)
                VALUES (?, ?, ?, ?) RETURNING id
                """, Long.class, request.greenLotId(), request.roastDegreeId(), lossPercent, request.plannedGreenKg());
    }

    @Override
    public void updateActualMass(final long id, final RoastingTask.ActualMass request) {
        jdbc.update("UPDATE roasting_tasks SET actual_green_kg = ?, actual_roasted_kg = ? WHERE id = ?",
                request.actualGreenKg(), request.actualRoastedKg(), id);
    }

    @Override
    public void addRoastingMovement(final long id, final long lotId, final BigDecimal quantity) {
        jdbc.update("""
                INSERT INTO stock_movements (roasting_task_id, lot_id, location, quantity)
                VALUES (?, ?, 'PRODUCTION', ?)
                """, id, lotId, quantity);
    }

    @Override
    public void completeRoastingTask(final long id, final long outputLotId) {
        jdbc.update("UPDATE roasting_tasks SET status = 'COMPLETED', output_lot_id = ? WHERE id = ?", outputLotId, id);
    }

    @Override
    public List<PackagingTask> findPackagingTasks() {
        return jdbc.query(SELECT_PACKAGING + " ORDER BY t.id DESC", PACKAGING_MAPPER);
    }

    @Override
    public Optional<PackagingTask> findPackagingTask(final long id) {
        return jdbc.query(SELECT_PACKAGING + " WHERE t.id = ?", PACKAGING_MAPPER, id).stream().findFirst();
    }

    @Override
    public Optional<PackagingState> findPackagingTaskForUpdate(final long id) {
        return jdbc.query("SELECT finished_item_id, status FROM packaging_tasks WHERE id = ? FOR UPDATE",
                (row, index) -> new PackagingState(row.getLong("finished_item_id"), row.getString("status")), id)
                .stream().findFirst();
    }

    @Override
    public Optional<PackagingSpecificationReference> findSpecificationForShare(final long finishedItemId) {
        return jdbc.query("""
                SELECT s.id, i.unit FROM packaging_specifications s JOIN catalog_items i ON i.id = s.roasted_coffee_id
                WHERE s.finished_item_id = ? FOR SHARE OF s
                """, (row, index) -> new PackagingSpecificationReference(row.getLong("id"), row.getString("unit")), finishedItemId)
                .stream().findFirst();
    }

    @Override
    public long createPackagingTask(final PackagingTask.Create request, final long specificationId) {
        long id = jdbc.queryForObject("""
                INSERT INTO packaging_tasks (finished_item_id, planned_packs) VALUES (?, ?) RETURNING id
                """, Long.class, request.finishedItemId(), request.plannedPacks());
        jdbc.update("""
                INSERT INTO packaging_task_requirements (task_id, item_id, quantity)
                SELECT ?, item_id, quantity FROM (
                    SELECT roasted_coffee_id AS item_id, net_weight_kg AS quantity FROM packaging_specifications WHERE id = ?
                    UNION ALL
                    SELECT item_id, quantity FROM packaging_spec_materials WHERE specification_id = ?
                ) specification
                """, id, specificationId, specificationId);
        return id;
    }

    @Override
    public List<PackagingTask.Requirement> findPackagingRequirements(final long id) {
        return jdbc.query("""
                SELECT r.item_id, i.name, i.unit, trim_scale(r.quantity) AS quantity,
                       trim_scale(r.quantity * t.planned_packs) AS planned_quantity
                FROM packaging_task_requirements r JOIN catalog_items i ON i.id = r.item_id
                JOIN packaging_tasks t ON t.id = r.task_id WHERE r.task_id = ?
                ORDER BY i.category = 'ROASTED_COFFEE' DESC, i.name, i.id
                """, (row, index) -> new PackagingTask.Requirement(row.getLong("item_id"), row.getString("name"),
                row.getString("unit"), row.getBigDecimal("quantity"), row.getBigDecimal("planned_quantity")), id);
    }

    @Override
    public void addPackagingMovement(final long id, final long lotId, final BigDecimal quantity) {
        jdbc.update("""
                INSERT INTO stock_movements (packaging_task_id, lot_id, location, quantity)
                VALUES (?, ?, 'PRODUCTION', ?)
                """, id, lotId, quantity);
    }

    @Override
    public void completePackagingTask(final long id, final long outputLotId, final long actualPacks) {
        jdbc.update("UPDATE packaging_tasks SET status = 'COMPLETED', output_lot_id = ?, actual_packs = ? WHERE id = ?",
                outputLotId, actualPacks, id);
    }

    @Override
    public long createLot(final long itemId, final String lotNumber, final LocalDate expiresOn, final String origin) {
        return jdbc.queryForObject("""
                INSERT INTO stock_lots (item_id, lot_number, expires_on, origin) VALUES (?, ?, ?, ?) RETURNING id
                """, Long.class, itemId, lotNumber, expiresOn, origin);
    }

    private static String decimal(final BigDecimal value) {
        return value == null ? null : value.stripTrailingZeros().toPlainString();
    }
}
