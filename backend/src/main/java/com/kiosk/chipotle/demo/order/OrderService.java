package com.kiosk.chipotle.demo.order;

import com.kiosk.chipotle.demo.global.common.KstTime;
import com.kiosk.chipotle.demo.global.error.BusinessException;
import com.kiosk.chipotle.demo.global.error.ErrorCode;
import com.kiosk.chipotle.demo.global.error.Violation;
import com.kiosk.chipotle.demo.menu.custom.CustomMenuResult;
import com.kiosk.chipotle.demo.menu.custom.CustomMenuService;
import com.kiosk.chipotle.demo.order.OrderRepository.ItemIngredientRow;
import com.kiosk.chipotle.demo.order.OrderRepository.ItemRow;
import com.kiosk.chipotle.demo.order.OrderRepository.MemberRow;
import com.kiosk.chipotle.demo.order.OrderRepository.OrderRow;
import com.kiosk.chipotle.demo.order.OrderRepository.SideMenuRow;
import com.kiosk.chipotle.demo.order.dto.CreateOrderRequest;
import com.kiosk.chipotle.demo.order.dto.CreateOrderResponse;
import com.kiosk.chipotle.demo.order.dto.OrderDetailResponse;
import com.kiosk.chipotle.demo.order.enums.ItemType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class OrderService {

    private static final int MIN_QUANTITY = 1;
    private static final int MAX_QUANTITY = 10;

    private final OrderRepository orderRepository;
    private final CustomMenuService customMenuService;

    public OrderService(OrderRepository orderRepository, CustomMenuService customMenuService) {
        this.orderRepository = orderRepository;
        this.customMenuService = customMenuService;
    }

    /** 저장할 항목 하나. CUSTOM이면 ingredients, SIDE면 sideMenuId가 있다. */
    private record PreparedItem(ItemType itemType, Long sideMenuId, String itemName, int quantity,
                                int unitPrice, List<CustomMenuResult.Item> ingredients) {
        int subtotal() {
            return unitPrice * quantity;
        }
    }

    /**
     * 주문 생성 (API명세 3.7, DB설계 5.4 트랜잭션 1). 결제는 하지 않고 PENDING으로 저장한다.
     * 형식 오류는 400, 업무 규칙 위반은 모두 모아 422로 응답한다.
     */
    @Transactional
    public CreateOrderResponse create(CreateOrderRequest request) {
        List<CreateOrderRequest.Item> items = request.items();
        checkItemShapes(items);

        List<Violation> violations = new ArrayList<>();
        List<PreparedItem> prepared = new ArrayList<>();

        for (int i = 0; i < items.size(); i++) {
            CreateOrderRequest.Item item = items.get(i);
            int quantity = item.quantity();
            if (quantity < MIN_QUANTITY || quantity > MAX_QUANTITY) {
                violations.add(Violation.quantityOutOfRange().withItemIndex(i));
            }

            if (item.itemType() == ItemType.CUSTOM) {
                CustomMenuResult result = customMenuService.evaluate(item.ingredientIds());
                for (Violation v : result.violations()) {
                    violations.add(v.withItemIndex(i));
                }
                if (result.valid()) {
                    prepared.add(new PreparedItem(ItemType.CUSTOM, null, result.itemName(), quantity,
                            result.price(), result.items()));
                }
            } else {
                long sideMenuId = item.sideMenuId();
                SideMenuRow side = orderRepository.findSideMenu(sideMenuId).orElse(null);
                if (side == null) {
                    violations.add(Violation.sideMenuNotFound(sideMenuId).withItemIndex(i));
                } else if (!side.available()) {
                    violations.add(Violation.sideMenuUnavailable(sideMenuId, side.name()).withItemIndex(i));
                } else {
                    prepared.add(new PreparedItem(ItemType.SIDE, sideMenuId, side.name(), quantity,
                            side.price(), List.of()));
                }
            }
        }

        MemberRow member = null;
        if (request.memberNo() != null) {
            member = orderRepository.findMemberByNo(request.memberNo()).orElse(null);
            if (member == null) {
                violations.add(Violation.memberNotFound());
            }
        }

        if (!violations.isEmpty()) {
            throw new BusinessException(ErrorCode.ORDER_VALIDATION_FAILED, violations);
        }

        int totalAmount = prepared.stream().mapToInt(PreparedItem::subtotal).sum();
        long orderId = orderRepository.insertOrder(
                KstTime.today(), request.orderType(), totalAmount, member == null ? null : member.memberId());

        for (PreparedItem p : prepared) {
            long orderItemId = orderRepository.insertOrderItem(orderId, p.itemType(), p.sideMenuId(),
                    p.itemName(), p.quantity(), p.unitPrice(), p.subtotal());
            for (CustomMenuResult.Item ingredient : p.ingredients()) {
                orderRepository.insertOrderItemIngredient(orderItemId, ingredient.ingredientId(),
                        ingredient.name(), ingredient.stepOrder(), ingredient.price());
            }
        }

        return buildCreateResponse(orderId);
    }

    /**
     * 주문 상태와 마지막 결제 결과 조회 (API명세 3.9).
     */
    @Transactional(readOnly = true)
    public OrderDetailResponse get(long orderId) {
        OrderRow order = orderRepository.findOrder(orderId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ORDER_NOT_FOUND));

        List<OrderDetailResponse.Item> items = orderRepository.findItems(orderId).stream()
                .map(row -> new OrderDetailResponse.Item(row.orderItemId(), row.itemType(), row.itemName(),
                        row.quantity(), row.unitPrice(), row.subtotal()))
                .toList();

        OrderDetailResponse.LastPayment lastPayment = orderRepository.findLastPayment(orderId)
                .map(p -> new OrderDetailResponse.LastPayment(p.paymentId(), p.method(), p.amount(), p.result(),
                        KstTime.format(p.attemptedAt())))
                .orElse(null);

        return new OrderDetailResponse(order.orderId(), order.orderNo(), order.orderType(), order.status(),
                order.totalAmount(), items, lastPayment);
    }

    // CUSTOM은 ingredientIds가, SIDE는 sideMenuId가 필요하다. 다른 쪽 필드가 오면 형식 오류로 본다.
    private static void checkItemShapes(List<CreateOrderRequest.Item> items) {
        for (int i = 0; i < items.size(); i++) {
            CreateOrderRequest.Item item = items.get(i);
            boolean hasIngredients = item.ingredientIds() != null && !item.ingredientIds().isEmpty();
            boolean hasSide = item.sideMenuId() != null;
            boolean ok = item.itemType() == ItemType.CUSTOM
                    ? hasIngredients && !hasSide
                    : hasSide && !hasIngredients;
            if (!ok) {
                String message = item.itemType() == ItemType.CUSTOM
                        ? "items[" + i + "]: CUSTOM 항목에는 ingredientIds만 필요해요."
                        : "items[" + i + "]: SIDE 항목에는 sideMenuId만 필요해요.";
                throw new BusinessException(ErrorCode.INVALID_REQUEST, message);
            }
        }
    }

    private CreateOrderResponse buildCreateResponse(long orderId) {
        OrderRow order = orderRepository.findOrder(orderId)
                .orElseThrow(() -> new IllegalStateException("저장한 주문을 찾지 못했습니다: " + orderId));

        Map<Long, List<CreateOrderResponse.Ingredient>> ingredientsByItem =
                orderRepository.findItemIngredients(orderId).stream()
                        .collect(Collectors.groupingBy(ItemIngredientRow::orderItemId,
                                Collectors.mapping(r -> new CreateOrderResponse.Ingredient(
                                                r.ingredientId(), r.ingredientName(), r.stepOrder(), r.price()),
                                        Collectors.toList())));

        List<CreateOrderResponse.Item> items = new ArrayList<>();
        for (ItemRow row : orderRepository.findItems(orderId)) {
            items.add(new CreateOrderResponse.Item(row.orderItemId(), row.itemType(), row.itemName(),
                    row.sideMenuId(), row.quantity(), row.unitPrice(), row.subtotal(),
                    ingredientsByItem.getOrDefault(row.orderItemId(), List.of())));
        }

        CreateOrderResponse.Member member = order.memberId() == null ? null
                : orderRepository.findMemberById(order.memberId())
                .map(m -> new CreateOrderResponse.Member(mask(m.memberNo()), m.nickname()))
                .orElse(null);

        return new CreateOrderResponse(order.orderId(), order.orderNo(), order.orderType(), order.status(),
                member, items, order.totalAmount(), KstTime.format(order.createdAt()));
    }

    /** "12345678" → "•••• 5678" */
    static String mask(String memberNo) {
        return "•••• " + memberNo.substring(memberNo.length() - 4);
    }
}