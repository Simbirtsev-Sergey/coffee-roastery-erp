package leti.coffeeroasteryerp;

import leti.coffeeroasteryerp.controller.ProductionController;
import leti.coffeeroasteryerp.dto.procurement.PurchaseOrderDto;
import leti.coffeeroasteryerp.dto.procurement.PurchaseOrderRequest;
import leti.coffeeroasteryerp.dto.procurement.PurchasePriceRequest;
import leti.coffeeroasteryerp.dto.production.PackagingTask;
import leti.coffeeroasteryerp.dto.production.RoastingTask;
import leti.coffeeroasteryerp.dto.report.StockReportRow;
import leti.coffeeroasteryerp.dto.report.TradeReport;
import leti.coffeeroasteryerp.dto.sales.SalesOrderDto;
import leti.coffeeroasteryerp.dto.sales.SalesOrderRequest;
import leti.coffeeroasteryerp.dto.sales.SalesPrice;
import leti.coffeeroasteryerp.dto.warehouse.WarehouseRequests;
import leti.coffeeroasteryerp.enums.StockLocation;
import leti.coffeeroasteryerp.exception.ConflictException;
import leti.coffeeroasteryerp.exception.ErrorHandler;
import leti.coffeeroasteryerp.service.ProductionService;
import leti.coffeeroasteryerp.service.PurchaseOrderService;
import leti.coffeeroasteryerp.service.ReportService;
import leti.coffeeroasteryerp.service.SalesOrderService;
import leti.coffeeroasteryerp.service.WarehouseService;
import leti.coffeeroasteryerp.storage.purchaseprice.PurchasePriceStorage;
import leti.coffeeroasteryerp.storage.salesprice.SalesPriceStorage;
import leti.coffeeroasteryerp.storage.warehouseoperation.WarehouseOperationStorage;
import org.apache.coyote.BadRequestException;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.parallel.Execution;
import org.junit.jupiter.api.parallel.ExecutionMode;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

import static leti.coffeeroasteryerp.enums.StockLocation.FINISHED_GOODS_WAREHOUSE;
import static leti.coffeeroasteryerp.enums.StockLocation.PRODUCTION;
import static leti.coffeeroasteryerp.enums.StockLocation.RAW_MATERIAL_WAREHOUSE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.sql.init.mode=always",
        "spring.jpa.hibernate.ddl-auto=none",
        "spring.jpa.show-sql=false",
        "spring.mail.host=localhost",
        "spring.mail.username=",
        "spring.mail.password=",
        "app.admin.password=",
        "app.mail.from=erp@example.test",
        "app.mail.login-url=http://localhost/login",
        "app.jwt.secret=MDEyMzQ1Njc4OTAxMjM0NTY3ODkwMTIzNDU2Nzg5MDE="
})
@EnabledIfEnvironmentVariable(named = "ERP_TEST_DB_URL", matches = "jdbc:postgresql:.+")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@Execution(ExecutionMode.SAME_THREAD)
class ErpIntegrationTest {
    private static final String SCHEMA = "erp_test_" + UUID.randomUUID().toString().replace("-", "");
    private static final LocalDate TODAY = LocalDate.now(ZoneId.of("Europe/Moscow"));
    private static final LocalDate VALID_FROM = TODAY.minusDays(10);
    private static final LocalDate EXPIRES = TODAY.plusDays(30);

    @Autowired private JdbcTemplate jdbc;
    @Autowired private PurchaseOrderService purchases;
    @Autowired private WarehouseService warehouse;
    @Autowired private ProductionService production;
    @Autowired private SalesOrderService sales;
    @Autowired private ReportService reports;
    @Autowired private PurchasePriceStorage purchasePrices;
    @Autowired private SalesPriceStorage salesPrices;
    @Autowired private WarehouseOperationStorage stock;
    @Autowired private ProductionController productionController;

    private long user;
    private long supplier;
    private long buyer;
    private long green;
    private long roasted;
    private long bags;
    private long finished;

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> System.getenv("ERP_TEST_DB_URL"));
        registry.add("spring.datasource.username", () -> System.getenv().getOrDefault("ERP_TEST_DB_USER", "postgres"));
        registry.add("spring.datasource.password", () -> System.getenv().getOrDefault("ERP_TEST_DB_PASSWORD", ""));
        registry.add("spring.datasource.hikari.connection-init-sql",
                () -> "CREATE SCHEMA IF NOT EXISTS " + SCHEMA + "; SET search_path TO " + SCHEMA);
    }

    @BeforeEach
    void prepareData() {
        assertThat(jdbc.queryForObject("SELECT current_schema()", String.class)).isEqualTo(SCHEMA);
        jdbc.execute("TRUNCATE users, counterparties, catalog_items, roast_degrees, warehouse_operations CASCADE");
        user = id("""
                INSERT INTO users (login, full_name, email, password_hash, role)
                VALUES ('tester', 'Тестовый сотрудник', 'tester@example.test', 'unused', 'DIRECTOR') RETURNING id
                """);
        supplier = counterparty("Поставщик", "SUPPLIER");
        buyer = counterparty("Покупатель", "BUYER");
        green = item("Зелёный кофе", "GREEN_COFFEE", "кг");
        roasted = item("Обжаренный кофе", "ROASTED_COFFEE", "кг");
        bags = item("Пакет", "PACKAGING", "шт");
        finished = item("Кофе 250 г", "FINISHED_GOODS", "шт");
    }

    @AfterAll
    void dropTestSchema() {
        jdbc.execute("DROP SCHEMA " + SCHEMA + " CASCADE");
    }

    @Nested
    class PurchasesAndWarehouse {
        @Test
        void purchaseTotalsSumAmountsRoundedToThreeDecimalPlaces() throws Exception {
            purchasePrice("1.5");
            long order = purchaseOrder(
                    new PurchaseOrderRequest.Line(green, decimal("1.001")),
                    new PurchaseOrderRequest.Line(bags, decimal("1.001")));

            var beforePricing = purchases.getOrder(order);
            assertThat(beforePricing.order().totalAmount()).isNull();
            assertThat(beforePricing.lines()).extracting(PurchaseOrderDto.Line::receivedQuantity).containsExactly("0", "0");

            purchasePrices.save(new PurchasePriceRequest(supplier, bags, VALID_FROM, decimal("1.5")));
            var details = purchases.getOrder(order);
            assertThat(details.lines()).extracting(PurchaseOrderDto.Line::amount).containsExactly("1.502", "1.502");
            assertThat(details.order().totalAmount()).isEqualTo("3.004");

            purchases.sendOrder(order);
            receive(order, receiptLine("G", "1.001"),
                    new WarehouseRequests.ReceiptLine(bags, "P", null, decimal("1.001")));

            var report = reports.getPurchases(TODAY, TODAY);
            assertThat(report.lines()).extracting(TradeReport.Line::amount)
                    .containsExactly(decimal("1.502"), decimal("1.502"));
            assertThat(report.totalAmount()).isEqualTo("3.004");
        }

        @Test
        void sendingPurchaseOrderFreezesPrice() throws Exception {
            purchasePrice("1000");
            long order = purchaseOrder(new PurchaseOrderRequest.Line(green, decimal("20")));
            assertThat(purchases.getOrder(order).order().totalAmount()).isEqualTo("20000");

            purchases.sendOrder(order);
            purchasePrice("1100");

            var details = purchases.getOrder(order);
            assertThat(details.order().status()).isEqualTo("SENT");
            assertThat(details.order().totalAmount()).isEqualTo("20000");
            assertThat(details.lines()).singleElement().extracting(PurchaseOrderDto.Line::unitPrice).isEqualTo("1000");
        }

        @Test
        void partialAndFinalReceiptsUpdateRemainingQuantity() throws Exception {
            long order = sentPurchase("20");

            receive(order, "A", "12");
            assertPurchase(order, "PARTIALLY_RECEIVED", "12", "8");
            assertStock(lotId(green, "A"), RAW_MATERIAL_WAREHOUSE, "12");

            receive(order, "B", "8");
            assertPurchase(order, "RECEIVED", "20", "0");
            assertStock(lotId(green, "B"), RAW_MATERIAL_WAREHOUSE, "8");
        }

        @Test
        void excessiveReceiptRollsBackEarlierLines() throws Exception {
            long order = sentPurchase("20");
            receive(order, "A", "12");
            UUID operation = UUID.randomUUID();
            var request = receipt(order, receiptLine("B", "2"), receiptLine("C", "7"));

            assertThatThrownBy(() -> warehouse.receivePurchase(operation, request, user))
                    .isInstanceOf(ConflictException.class).hasMessageContaining("осталось получить 6");

            assertPurchase(order, "PARTIALLY_RECEIVED", "12", "8");
            assertThat(id("SELECT count(*) FROM stock_lots")).isEqualTo(1);
            assertThat(id("SELECT count(*) FROM purchase_receipts")).isEqualTo(1);
            assertThat(id("SELECT count(*) FROM warehouse_operations WHERE id = ?", operation)).isZero();
        }

        @Test
        void identicalReceiptIsPostedOnce() throws Exception {
            long order = sentPurchase("20");
            UUID operation = UUID.randomUUID();
            var request = receipt(order, receiptLine("A", "12"));

            warehouse.receivePurchase(operation, request, user);
            warehouse.receivePurchase(operation, request, user);

            assertPurchase(order, "PARTIALLY_RECEIVED", "12", "8");
            assertStock(lotId(green, "A"), RAW_MATERIAL_WAREHOUSE, "12");
            assertThat(id("SELECT count(*) FROM purchase_receipts")).isEqualTo(1);
            assertThat(id("SELECT count(*) FROM stock_movements")).isEqualTo(1);
        }

        @Test
        void sameOperationIdRejectsDifferentReceipt() throws Exception {
            long order = sentPurchase("20");
            UUID operation = UUID.randomUUID();
            warehouse.receivePurchase(operation, receipt(order, receiptLine("A", "12")), user);

            assertThatThrownBy(() -> warehouse.receivePurchase(operation, receipt(order, receiptLine("B", "8")), user))
                    .isInstanceOf(ConflictException.class).hasMessageContaining("с другими данными");

            assertPurchase(order, "PARTIALLY_RECEIVED", "12", "8");
            assertStock(lotId(green, "A"), RAW_MATERIAL_WAREHOUSE, "12");
            assertThat(id("SELECT count(*) FROM stock_lots")).isEqualTo(1);
            assertThat(id("SELECT count(*) FROM purchase_receipts")).isEqualTo(1);
        }

        @Test
        void rawMaterialsAreTransferredToProduction() {
            long coffee = rawLot(green, "G", "12");
            long packaging = rawLot(bags, "P", "30");

            transfer(coffee, "10");
            transfer(packaging, "20");

            assertStock(coffee, RAW_MATERIAL_WAREHOUSE, "2");
            assertStock(coffee, PRODUCTION, "10");
            assertStock(packaging, RAW_MATERIAL_WAREHOUSE, "10");
            assertStock(packaging, PRODUCTION, "20");
        }

        @Test
        void excessiveTransferLeavesBothBalancesUnchanged() {
            long lot = rawLot(green, "G", "12");
            UUID operation = UUID.randomUUID();

            assertThatThrownBy(() -> warehouse.transferToProduction(
                    operation, new WarehouseRequests.ProductionTransfer(lot, decimal("13")), user))
                    .isInstanceOf(ConflictException.class).hasMessageContaining("Недостаточно");

            assertStock(lot, RAW_MATERIAL_WAREHOUSE, "12");
            assertStock(lot, PRODUCTION, "0");
            assertThat(id("SELECT count(*) FROM warehouse_operations WHERE id = ?", operation)).isZero();
        }

        @Test
        void finishedGoodsReceiptMovesEntireLotOnlyOnce() {
            long lot = addLot(finished, "F", PRODUCTION, "20", EXPIRES, "PACKAGING");
            UUID operation = UUID.randomUUID();
            var request = new WarehouseRequests.FinishedGoodsReceipt(lot);

            warehouse.receiveFinishedGoods(operation, request, user);
            warehouse.receiveFinishedGoods(operation, request, user);
            assertThatThrownBy(() -> warehouse.receiveFinishedGoods(UUID.randomUUID(), request, user))
                    .isInstanceOf(ConflictException.class).hasMessageContaining("уже принята");

            assertStock(lot, PRODUCTION, "0");
            assertStock(lot, FINISHED_GOODS_WAREHOUSE, "20");
            assertThat(id("SELECT count(*) FROM warehouse_operations")).isEqualTo(1);
        }

        private long sentPurchase(String quantity) throws BadRequestException {
            purchasePrice("1000");
            long order = purchaseOrder(new PurchaseOrderRequest.Line(green, decimal(quantity)));
            purchases.sendOrder(order);
            return order;
        }

        private void assertPurchase(long order, String status, String received, String remaining) {
            var details = purchases.getOrder(order);
            assertThat(details.order().status()).isEqualTo(status);
            assertThat(details.lines()).singleElement().satisfies(line -> {
                assertThat(line.receivedQuantity()).isEqualTo(received);
                assertThat(line.remainingQuantity()).isEqualTo(remaining);
            });
        }
    }

    @Nested
    class Production {
        @Test
        void roastingTaskKeepsOriginalLossAndPlannedWeight() throws BadRequestException {
            long lot = productionLot(green, "G", "10");
            long degree = roastDegree();
            long task = production.createRoastingTask(new RoastingTask.Create(lot, degree, decimal("1.001")));

            jdbc.update("UPDATE roast_degrees SET loss_percent = 20 WHERE id = ?", degree);

            var result = roast(task);
            assertThat(result.lossPercent()).isEqualTo("15");
            assertThat(result.plannedRoastedKg()).isEqualTo("0.851");
        }

        @Test
        void invalidRoastingWeightsAreRejectedWithoutSaving() throws Exception {
            long task = roastingTask(productionLot(green, "G", "10"));
            production.updateActualMass(task, new RoastingTask.ActualMass(decimal("10"), decimal("8")));
            var mvc = MockMvcBuilders.standaloneSetup(productionController)
                    .setControllerAdvice(new ErrorHandler()).build();

            int[][] invalidMasses = {{0, 8}, {10, 0}, {-10, 8}, {10, -8}, {10, 11}};
            for (int[] mass : invalidMasses) {
                mvc.perform(put("/api/production/roasting-tasks/{id}/actual-mass", task)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"actualGreenKg\":%d,\"actualRoastedKg\":%d}".formatted(mass[0], mass[1])))
                        .andExpect(status().isBadRequest());
            }
            mvc.perform(put("/api/production/roasting-tasks/{id}/actual-mass", task)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"actualGreenKg\":10,\"actualRoastedKg\":8.0001}"))
                    .andExpect(status().isBadRequest());

            var result = roast(task);
            assertThat(result.actualGreenKg()).isEqualTo("10");
            assertThat(result.actualRoastedKg()).isEqualTo("8");
        }

        @Test
        void completingRoastConsumesGreenCoffeeAndCreatesRoastedLot() throws Exception {
            long greenLot = productionLot(green, "G", "12");
            long task = roastingTask(greenLot);

            finishRoast(task);

            var result = roast(task);
            assertThat(result.status()).isEqualTo("COMPLETED");
            assertThat(result.actualLossPercent()).isEqualTo("20");
            assertStock(greenLot, PRODUCTION, "2");
            assertStock(lotId(roasted, result.outputLotNumber()), PRODUCTION, "8");
        }

        @Test
        void completingRoastAgainDoesNotCreateAnotherLot() throws Exception {
            long greenLot = productionLot(green, "G", "20");
            long task = roastingTask(greenLot);
            finishRoast(task);

            assertThatThrownBy(() -> production.completeRoastingTask(task, new RoastingTask.Complete(roasted)))
                    .isInstanceOf(ConflictException.class).hasMessageContaining("уже завершено");

            assertStock(greenLot, PRODUCTION, "10");
            assertStock(lotId(roasted, roast(task).outputLotNumber()), PRODUCTION, "8");
            assertThat(id("SELECT count(*) FROM stock_lots WHERE item_id = ?", roasted)).isEqualTo(1);
        }

        @Test
        void packagingTaskKeepsOriginalSpecification() throws Exception {
            long specification = packagingSpecification();
            long task = production.createPackagingTask(new PackagingTask.Create(finished, 20L));

            jdbc.update("UPDATE packaging_specifications SET net_weight_kg = 0.5 WHERE id = ?", specification);
            jdbc.update("UPDATE packaging_spec_materials SET quantity = 2 WHERE specification_id = ?", specification);

            assertThat(production.getPackagingTask(task).requirements()).extracting(
                            PackagingTask.Requirement::itemId,
                            row -> row.quantity().stripTrailingZeros().toPlainString(),
                            row -> row.plannedQuantity().stripTrailingZeros().toPlainString())
                    .containsExactlyInAnyOrder(tuple(roasted, "0.25", "5"), tuple(bags, "1", "20"));
        }

        @Test
        void packagingConsumesMultipleLotsAndRecordsOutputExpiry() throws Exception {
            long first = productionLot(roasted, "R1", "3");
            long second = productionLot(roasted, "R2", "4");
            long packaging = productionLot(bags, "P", "30");
            long task = packagingTask();

            production.completePackagingTask(task, pack(
                    use(first, "2"), use(second, "3"), use(packaging, "20")));

            var result = production.getPackagingTask(task).task();
            assertThat(result.status()).isEqualTo("COMPLETED");
            assertThat(result.actualPacks()).isEqualTo(20);
            assertThat(result.expiresOn()).isEqualTo(EXPIRES);
            assertStock(first, PRODUCTION, "1");
            assertStock(second, PRODUCTION, "1");
            assertStock(packaging, PRODUCTION, "10");
            assertStock(lotId(finished, result.outputLotNumber()), PRODUCTION, "20");
        }

        @Test
        void packagingRejectsConsumptionDifferentFromSpecification() throws Exception {
            long coffee = productionLot(roasted, "R", "8");
            long packaging = productionLot(bags, "P", "30");
            long task = packagingTask();

            assertThatThrownBy(() -> production.completePackagingTask(task, pack(use(coffee, "4"), use(packaging, "20"))))
                    .isInstanceOf(BadRequestException.class).hasMessageContaining("расход 5 кг");

            assertPackagingNotCompleted(task);
            assertStock(coffee, PRODUCTION, "8");
            assertStock(packaging, PRODUCTION, "30");
        }

        @Test
        void insufficientPackagingMaterialLeavesBothInputsUnchanged() throws Exception {
            long coffee = productionLot(roasted, "R", "8");
            long packaging = productionLot(bags, "P", "19");
            long task = packagingTask();

            assertThatThrownBy(() -> production.completePackagingTask(task, pack(use(coffee, "5"), use(packaging, "20"))))
                    .isInstanceOf(ConflictException.class).hasMessageContaining("Недостаточно");

            assertPackagingNotCompleted(task);
            assertStock(coffee, PRODUCTION, "8");
            assertStock(packaging, PRODUCTION, "19");
        }

        @Test
        void completingPackagingAgainDoesNotDuplicateConsumptionOrOutput() throws Exception {
            long coffee = productionLot(roasted, "R", "12");
            long packaging = productionLot(bags, "P", "45");
            long task = packagingTask();
            var request = pack(use(coffee, "5"), use(packaging, "20"));
            production.completePackagingTask(task, request);

            assertThatThrownBy(() -> production.completePackagingTask(task, request))
                    .isInstanceOf(ConflictException.class).hasMessageContaining("уже завершено");

            assertStock(coffee, PRODUCTION, "7");
            assertStock(packaging, PRODUCTION, "25");
            assertThat(id("SELECT count(*) FROM stock_lots WHERE item_id = ?", finished)).isEqualTo(1);
            assertStock(lotId(finished, production.getPackagingTask(task).task().outputLotNumber()), PRODUCTION, "20");
        }

        private long packagingSpecification() {
            long specification = id("""
                    INSERT INTO packaging_specifications (finished_item_id, roasted_coffee_id, net_weight_kg)
                    VALUES (?, ?, 0.25) RETURNING id
                    """, finished, roasted);
            jdbc.update("INSERT INTO packaging_spec_materials (specification_id, item_id, quantity) VALUES (?, ?, 1)",
                    specification, bags);
            return specification;
        }

        private long packagingTask() throws BadRequestException {
            packagingSpecification();
            return production.createPackagingTask(new PackagingTask.Create(finished, 20L));
        }

        private PackagingTask.Complete pack(PackagingTask.Consumption... lines) {
            return new PackagingTask.Complete(20L, EXPIRES, List.of(lines));
        }

        private PackagingTask.Consumption use(long lot, String quantity) {
            return new PackagingTask.Consumption(lot, decimal(quantity));
        }

        private void assertPackagingNotCompleted(long task) {
            var result = production.getPackagingTask(task).task();
            assertThat(result.status()).isEqualTo("CREATED");
            assertThat(result.outputLotNumber()).isNull();
            assertThat(id("SELECT count(*) FROM stock_lots WHERE item_id = ?", finished)).isZero();
        }
    }

    @Nested
    class Sales {
        @Test
        void orderUsesCurrentIndividualPriceOrFallsBackToBasePrice() throws Exception {
            long otherBuyer = counterparty("Другой покупатель", "BUYER");
            salePrice(null, VALID_FROM, "500");
            salePrice(buyer, VALID_FROM.minusDays(1), "470");
            salePrice(buyer, VALID_FROM, "450");
            salePrice(buyer, TODAY.plusDays(2), "400");

            var individual = sales.getOrder(saleOrder(buyer, "4"));
            var base = sales.getOrder(saleOrder(otherBuyer, "4"));

            assertThat(individual.lines()).singleElement().extracting(SalesOrderDto.Line::unitPrice).isEqualTo("450");
            assertThat(individual.order().totalAmount()).isEqualTo("1800");
            assertThat(base.lines()).singleElement().extracting(SalesOrderDto.Line::unitPrice).isEqualTo("500");
            assertThat(base.order().totalAmount()).isEqualTo("2000");
        }

        @Test
        void confirmationFreezesSalePrice() throws Exception {
            finishedLot("A", "20", EXPIRES);
            long order = pricedSale("4");

            sales.confirm(order);
            salePrice(null, VALID_FROM, "600");

            var details = sales.getOrder(order);
            assertThat(details.order().status()).isEqualTo("CONFIRMED");
            assertThat(details.lines()).singleElement().extracting(SalesOrderDto.Line::unitPrice).isEqualTo("500");
            assertThat(details.order().totalAmount()).isEqualTo("2000");
        }

        @Test
        void reservationUsesEarliestExpiryFirst() throws Exception {
            long later = finishedLot("L", "8", EXPIRES.plusDays(1));
            long earlier = finishedLot("E", "20", EXPIRES);
            finishedLot("EXPIRED", "25", TODAY.minusDays(1));
            long order = pricedSale("24");

            sales.confirm(order);

            assertThat(sales.getOrder(order).reservations())
                    .extracting(SalesOrderDto.Reservation::lotId, SalesOrderDto.Reservation::quantity,
                            SalesOrderDto.Reservation::active)
                    .containsExactly(tuple(earlier, "20", true), tuple(later, "4", true));
        }

        @Test
        void insufficientStockDoesNotLeavePartialReservation() throws Exception {
            long lot = finishedLot("A", "20", EXPIRES);
            long order = pricedSale("21");

            assertThatThrownBy(() -> sales.confirm(order)).isInstanceOf(ConflictException.class)
                    .hasMessageContaining("Недостаточно");

            var details = sales.getOrder(order);
            assertThat(details.order().status()).isEqualTo("CREATED");
            assertThat(details.reservations()).isEmpty();
            assertAvailable(lot, "20");
        }

        @Test
        void cancellingConfirmedSaleReleasesReservationWithoutChangingPhysicalStock() throws Exception {
            long lot = finishedLot("A", "20", EXPIRES);
            long order = pricedSale("12");
            sales.confirm(order);
            assertAvailable(lot, "8");

            sales.cancel(order);

            var details = sales.getOrder(order);
            assertThat(details.order().status()).isEqualTo("CANCELLED");
            assertThat(details.reservations()).singleElement()
                    .extracting(SalesOrderDto.Reservation::active).isEqualTo(false);
            assertStock(lot, FINISHED_GOODS_WAREHOUSE, "20");
            assertAvailable(lot, "20");
        }

        @Test
        void shipmentDeductsReservedLotsAndCanOnlyDeductOnce() throws Exception {
            long first = finishedLot("A", "10", EXPIRES);
            long second = finishedLot("B", "10", EXPIRES.plusDays(1));
            long order = pricedSale("12");
            sales.confirm(order);

            sales.ship(order);
            sales.ship(order);

            var details = sales.getOrder(order);
            assertThat(details.order().status()).isEqualTo("SHIPPED");
            assertThat(details.reservations()).hasSize(2).noneMatch(SalesOrderDto.Reservation::active);
            assertStock(first, FINISHED_GOODS_WAREHOUSE, "0");
            assertStock(second, FINISHED_GOODS_WAREHOUSE, "8");
            assertThat(id("SELECT count(*) FROM stock_movements WHERE sales_order_id = ?", order)).isEqualTo(2);
        }

        @Test
        void expiredReservedLotBlocksEntireShipment() throws Exception {
            long first = finishedLot("A", "10", EXPIRES);
            long second = finishedLot("B", "10", EXPIRES.plusDays(1));
            long order = pricedSale("12");
            sales.confirm(order);
            jdbc.update("UPDATE stock_lots SET expires_on = ? WHERE id = ?", TODAY.minusDays(1), second);

            assertThatThrownBy(() -> sales.ship(order)).isInstanceOf(ConflictException.class)
                    .hasMessageContaining("не годна");

            var details = sales.getOrder(order);
            assertThat(details.order().status()).isEqualTo("CONFIRMED");
            assertThat(details.reservations()).hasSize(2).allMatch(SalesOrderDto.Reservation::active);
            assertStock(first, FINISHED_GOODS_WAREHOUSE, "10");
            assertStock(second, FINISHED_GOODS_WAREHOUSE, "10");
            assertThat(id("SELECT count(*) FROM stock_movements WHERE sales_order_id = ?", order)).isZero();
        }
    }

    @Nested
    class Reports {
        private final LocalDate from = LocalDate.of(2025, 2, 10);
        private final LocalDate to = from.plusDays(1);

        @Test
        void salesReportUsesShipmentDatesFixedPricesAndOnlyShippedOrders() throws Exception {
            finishedLot("A", "50", EXPIRES);
            salePrice(null, VALID_FROM, "500");
            long first = shippedSale("2", "2025-02-09 21:00:00+00");
            long largePack = item("Кофе 500 г", "FINISHED_GOODS", "шт");
            addLot(largePack, "B", FINISHED_GOODS_WAREHOUSE, "10", EXPIRES, "PACKAGING");
            assertThat(salesPrices.save(new SalesPrice.Request(null, largePack, VALID_FROM, decimal("900")))).isTrue();
            long last = sales.createOrder(new SalesOrderRequest(buyer, List.of(
                    new SalesOrderRequest.Line(finished, decimal("3")),
                    new SalesOrderRequest.Line(largePack, decimal("1")))), user);
            shipOn(last, "2025-02-11 20:59:59+00");
            shippedSale("1", "2025-02-09 20:59:59+00");
            shippedSale("1", "2025-02-11 21:00:00+00");
            long created = saleOrder(buyer, "4");
            long cancelled = saleOrder(buyer, "5");
            sales.cancel(cancelled);
            jdbc.update("UPDATE sales_orders SET shipped_at = TIMESTAMPTZ '2025-02-10 12:00+00' WHERE id IN (?, ?)",
                    created, cancelled);
            salePrice(null, VALID_FROM, "600");

            var report = reports.getSales(from, to);

            assertThat(report.lines()).extracting(TradeReport.Line::orderId, TradeReport.Line::operationDate, TradeReport.Line::itemId,
                            TradeReport.Line::quantity, TradeReport.Line::unitPrice, TradeReport.Line::amount)
                    .containsExactlyInAnyOrder(tuple(last, to, finished, decimal("3"), decimal("500"), decimal("1500")),
                            tuple(last, to, largePack, decimal("1"), decimal("900"), decimal("900")),
                            tuple(first, from, finished, decimal("2"), decimal("500"), decimal("1000")));
            assertThat(report.totalAmount()).isEqualTo("3400");
        }

        @Test
        void purchasesReportTotalsPostedReceiptsAtFixedPrices() throws Exception {
            purchasePrice("1000");
            assertThat(purchasePrices.save(new PurchasePriceRequest(supplier, bags, VALID_FROM, decimal("20")))).isTrue();
            long order = purchaseOrder(
                    new PurchaseOrderRequest.Line(green, decimal("20")),
                    new PurchaseOrderRequest.Line(bags, decimal("30")));
            purchases.sendOrder(order);
            UUID first = receive(order,
                    receiptLine("A", "5"), receiptLine("B", "7"),
                    new WarehouseRequests.ReceiptLine(bags, "P", null, decimal("10")));
            setReceiptDate(first, "2025-02-09 21:00:00+00");
            setReceiptDate(receive(order, "C", "3"), "2025-02-11 20:59:59+00");
            setReceiptDate(receive(order, "D", "2"), "2025-02-11 21:00:00+00");
            addDraftReceipt(order);
            purchasePrice("1100");

            var report = reports.getPurchases(from, to);

            assertThat(report.lines()).extracting(TradeReport.Line::orderId, TradeReport.Line::operationDate, TradeReport.Line::itemId,
                            TradeReport.Line::quantity, TradeReport.Line::unitPrice, TradeReport.Line::amount)
                    .containsExactlyInAnyOrder(tuple(order, to, green, decimal("3"), decimal("1000"), decimal("3000")),
                            tuple(order, from, green, decimal("12"), decimal("1000"), decimal("12000")),
                            tuple(order, from, bags, decimal("10"), decimal("20"), decimal("200")));
            assertThat(report.totalAmount()).isEqualTo("15200");
        }

        @Test
        void stockReportShowsPhysicalBalancesAndRoastingReportShowsOnlyCompletedTasks() throws Exception {
            long greenLot = rawLot(green, "G", "15");
            transfer(greenLot, "12");
            long degree = roastDegree();
            long completed = roastingTask(greenLot, degree);
            long draft = roastingTask(greenLot, degree);
            finishRoast(completed);
            long finishedLot = finishedLot("A", "20", EXPIRES);
            sales.confirm(pricedSale("12"));
            assertAvailable(finishedLot, "8");
            long roastedLot = lotId(roasted, roast(completed).outputLotNumber());

            assertThat(reports.getStock()).extracting(StockReportRow::location, StockReportRow::lotId,
                            StockReportRow::itemId, StockReportRow::quantity)
                    .containsExactlyInAnyOrder(tuple(RAW_MATERIAL_WAREHOUSE, greenLot, green, "3"),
                            tuple(PRODUCTION, greenLot, green, "2"), tuple(PRODUCTION, roastedLot, roasted, "8"),
                            tuple(FINISHED_GOODS_WAREHOUSE, finishedLot, finished, "20"));
            assertThat(roast(draft).status()).isEqualTo("CREATED");
            assertThat(reports.getRoasting()).extracting(RoastingTask::id, RoastingTask::roastDegree,
                            RoastingTask::lossPercent, RoastingTask::actualLossPercent)
                    .containsExactly(tuple(completed, "Средняя", "15", "20"));
        }

        private long shippedSale(String quantity, String shippedAt) throws Exception {
            long order = saleOrder(buyer, quantity);
            shipOn(order, shippedAt);
            return order;
        }

        private void shipOn(long order, String shippedAt) {
            sales.confirm(order);
            sales.ship(order);
            jdbc.update("UPDATE sales_orders SET shipped_at = CAST(? AS TIMESTAMPTZ) WHERE id = ?", shippedAt, order);
        }

        private void setReceiptDate(UUID operation, String postedAt) {
            jdbc.update("UPDATE warehouse_operations SET posted_at = CAST(? AS TIMESTAMPTZ) WHERE id = ?", postedAt, operation);
        }

        private void addDraftReceipt(long order) {
            UUID operation = UUID.randomUUID();
            jdbc.update("""
                    INSERT INTO warehouse_operations (id, kind, request_payload, posted_at)
                    VALUES (?, 'PURCHASE_RECEIPT', '{}', TIMESTAMPTZ '2025-02-10 12:00+00')
                    """, operation);
            long draft = id("INSERT INTO purchase_receipts (order_id, status, operation_id) VALUES (?, 'DRAFT', ?) RETURNING id",
                    order, operation);
            jdbc.update("INSERT INTO purchase_receipt_lines (receipt_id, order_id, item_id, quantity) VALUES (?, ?, ?, 1)",
                    draft, order, green);
        }
    }

    private long purchaseOrder(PurchaseOrderRequest.Line... lines) throws BadRequestException {
        return purchases.createOrder(new PurchaseOrderRequest(supplier, TODAY.plusDays(2), List.of(lines)), user);
    }

    private void purchasePrice(String price) {
        assertThat(purchasePrices.save(new PurchasePriceRequest(supplier, green, VALID_FROM, decimal(price)))).isTrue();
    }

    private UUID receive(long order, String lot, String quantity) {
        return receive(order, receiptLine(lot, quantity));
    }

    private UUID receive(long order, WarehouseRequests.ReceiptLine... lines) {
        UUID operation = UUID.randomUUID();
        warehouse.receivePurchase(operation, receipt(order, lines), user);
        return operation;
    }

    private WarehouseRequests.PurchaseReceipt receipt(long order, WarehouseRequests.ReceiptLine... lines) {
        return new WarehouseRequests.PurchaseReceipt(order, List.of(lines));
    }

    private WarehouseRequests.ReceiptLine receiptLine(String lot, String quantity) {
        return new WarehouseRequests.ReceiptLine(green, lot, null, decimal(quantity));
    }

    private void transfer(long lot, String quantity) {
        warehouse.transferToProduction(UUID.randomUUID(), new WarehouseRequests.ProductionTransfer(lot, decimal(quantity)), user);
    }

    private long roastDegree() {
        return id("INSERT INTO roast_degrees (name, loss_percent) VALUES ('Средняя', 15) RETURNING id");
    }

    private long roastingTask(long lot) throws BadRequestException {
        return roastingTask(lot, roastDegree());
    }

    private long roastingTask(long lot, long degree) throws BadRequestException {
        return production.createRoastingTask(new RoastingTask.Create(lot, degree, decimal("10")));
    }

    private void finishRoast(long task) throws BadRequestException {
        production.updateActualMass(task, new RoastingTask.ActualMass(decimal("10"), decimal("8")));
        production.completeRoastingTask(task, new RoastingTask.Complete(roasted));
    }

    private RoastingTask roast(long task) {
        return production.getRoastingTasks().stream().filter(row -> row.id() == task).findFirst().orElseThrow();
    }

    private long saleOrder(long customer, String quantity) throws BadRequestException {
        return sales.createOrder(new SalesOrderRequest(customer,
                List.of(new SalesOrderRequest.Line(finished, decimal(quantity)))), user);
    }

    private long pricedSale(String quantity) throws BadRequestException {
        salePrice(null, VALID_FROM, "500");
        return saleOrder(buyer, quantity);
    }

    private void salePrice(Long customer, LocalDate from, String price) {
        assertThat(salesPrices.save(new SalesPrice.Request(customer, finished, from, decimal(price)))).isTrue();
    }

    private long counterparty(String name, String kind) {
        return id("INSERT INTO counterparties (name, party_type, kind) VALUES (?, 'LEGAL_ENTITY', ?) RETURNING id",
                name, kind);
    }

    private long item(String name, String category, String unit) {
        return id("INSERT INTO catalog_items (name, category, unit) VALUES (?, ?, ?) RETURNING id", name, category, unit);
    }

    private long rawLot(long item, String lot, String amount) {
        return addLot(item, lot, RAW_MATERIAL_WAREHOUSE, amount, null, "PURCHASE_RECEIPT");
    }

    private long productionLot(long item, String lot, String amount) {
        return addLot(item, lot, PRODUCTION, amount, null, item == roasted ? "ROASTING" : "PURCHASE_RECEIPT");
    }

    private long finishedLot(String lot, String amount, LocalDate expires) {
        return addLot(finished, lot, FINISHED_GOODS_WAREHOUSE, amount, expires, "PACKAGING");
    }

    private long addLot(long item, String number, StockLocation location, String amount, LocalDate expires, String origin) {
        long lot = id("INSERT INTO stock_lots (item_id, lot_number, expires_on, origin) VALUES (?, ?, ?, ?) RETURNING id",
                item, number, expires, origin);
        jdbc.update("INSERT INTO stock_movements (lot_id, location, quantity) VALUES (?, ?, ?)",
                lot, location.name(), decimal(amount));
        return lot;
    }

    private long lotId(long item, String number) {
        return id("SELECT id FROM stock_lots WHERE item_id = ? AND lot_number = ?", item, number);
    }

    private void assertStock(long lot, StockLocation location, String expected) {
        assertThat(stock.findBalance(lot, location).physical()).isEqualByComparingTo(expected);
    }

    private void assertAvailable(long lot, String expected) {
        assertThat(stock.findBalance(lot, FINISHED_GOODS_WAREHOUSE).available()).isEqualByComparingTo(expected);
    }

    private long id(String sql, Object... args) {
        return jdbc.queryForObject(sql, Long.class, args);
    }

    private static BigDecimal decimal(String value) {
        return new BigDecimal(value);
    }
}
