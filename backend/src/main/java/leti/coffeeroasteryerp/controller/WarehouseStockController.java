package leti.coffeeroasteryerp.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import leti.coffeeroasteryerp.dto.procurement.PurchaseOrderDto;
import leti.coffeeroasteryerp.dto.warehouse.StockBalanceDto;
import leti.coffeeroasteryerp.dto.warehouse.WarehouseRequests;
import leti.coffeeroasteryerp.enums.StockLocation;
import leti.coffeeroasteryerp.service.WarehouseService;
import leti.coffeeroasteryerp.storage.stockbalance.StockBalanceStorage;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/warehouse")
public class WarehouseStockController {
    private final StockBalanceStorage balanceStorage;
    private final WarehouseService warehouseService;

    public WarehouseStockController(final StockBalanceStorage balanceStorage, final WarehouseService warehouseService) {
        this.balanceStorage = balanceStorage;
        this.warehouseService = warehouseService;
    }

    @GetMapping("/stock")
    public StockBalanceDto.Page getStock(
            @RequestParam(defaultValue = "RAW_MATERIAL_WAREHOUSE") final StockLocation location,
            @RequestParam(defaultValue = "1") @Min(1) final int page
    ) {
        return balanceStorage.findBalances(location, page);
    }

    @GetMapping("/receipt-orders")
    public PurchaseOrderDto.Page getReceiptOrders(@RequestParam(defaultValue = "1") @Min(1) final int page) {
        return warehouseService.getReceivableOrders(page);
    }

    @GetMapping("/receipt-orders/{id}")
    public PurchaseOrderDto.Details getReceiptOrder(@PathVariable("id") final long orderId) {
        return warehouseService.getReceivableOrder(orderId);
    }

    @PostMapping("/purchase-receipts")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void receivePurchase(@RequestHeader("Idempotency-Key") final UUID id,
                                @Valid @RequestBody final WarehouseRequests.PurchaseReceipt request,
                                @AuthenticationPrincipal final Jwt jwt) {
        warehouseService.receivePurchase(id, request, Long.parseLong(jwt.getSubject()));
    }

    @PostMapping("/production-transfers")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void transferToProduction(@RequestHeader("Idempotency-Key") final UUID id,
                                     @Valid @RequestBody final WarehouseRequests.ProductionTransfer request,
                                     @AuthenticationPrincipal final Jwt jwt) {
        warehouseService.transferToProduction(id, request, Long.parseLong(jwt.getSubject()));
    }

    @PostMapping("/finished-goods-receipts")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void receiveFinishedGoods(@RequestHeader("Idempotency-Key") final UUID id,
                                     @Valid @RequestBody final WarehouseRequests.FinishedGoodsReceipt request,
                                     @AuthenticationPrincipal final Jwt jwt) {
        warehouseService.receiveFinishedGoods(id, request, Long.parseLong(jwt.getSubject()));
    }
}
