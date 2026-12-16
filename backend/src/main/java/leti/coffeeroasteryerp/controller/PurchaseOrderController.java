package leti.coffeeroasteryerp.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import leti.coffeeroasteryerp.dto.catalog.Catalog;
import leti.coffeeroasteryerp.dto.procurement.CreatedPurchaseOrder;
import leti.coffeeroasteryerp.dto.procurement.PurchaseOrderDto;
import leti.coffeeroasteryerp.dto.procurement.PurchaseOrderRequest;
import leti.coffeeroasteryerp.service.PurchaseOrderService;
import org.apache.coyote.BadRequestException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/procurement")
public class PurchaseOrderController {
    private final PurchaseOrderService orderService;

    public PurchaseOrderController(final PurchaseOrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping("/order-options")
    public Catalog getOrderOptions() {
        return orderService.getOrderOptions();
    }

    @PostMapping("/orders")
    @ResponseStatus(HttpStatus.CREATED)
    public CreatedPurchaseOrder createOrder(@Valid @RequestBody final PurchaseOrderRequest request,
                                    @AuthenticationPrincipal final Jwt jwt) throws BadRequestException {
        long orderId = orderService.createOrder(request, Long.parseLong(jwt.getSubject()));
        return new CreatedPurchaseOrder(orderId, "CREATED", request.plannedDeliveryDate());
    }

    @GetMapping("/orders")
    public PurchaseOrderDto.Page getOrders(@RequestParam(defaultValue = "1") @Min(1) final int page) {
        return orderService.getOrders(page);
    }

    @GetMapping("/orders/{id}")
    public PurchaseOrderDto.Details getOrder(@PathVariable("id") final long orderId) {
        return orderService.getOrder(orderId);
    }

    @PutMapping("/orders/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updateOrder(@PathVariable("id") final long orderId,
                            @Valid @RequestBody final PurchaseOrderRequest request) throws BadRequestException {
        orderService.updateOrder(orderId, request);
    }

    @PostMapping("/orders/{id}/send")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void sendOrder(@PathVariable("id") final long orderId) {
        orderService.sendOrder(orderId);
    }
}
