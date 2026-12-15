package ro.upt.ssd.restaurant.enums;

// PENDING: on the order but not sent yet, the waiter can still change it.
// SENT: the kitchen has it and it can't be changed. Kitchen steps (preparing, ready...) can be added after SENT.
public enum OrderItemStatus {
    PENDING,
    SENT
}
