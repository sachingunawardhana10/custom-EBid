package lk.customsebid.notificationaudit.entity;

// the important actions we keep a record of
public enum AuditAction {
    LOGIN,
    USER_CREATED,
    ITEM_CREATED,
    AUCTION_CREATED,
    AUCTION_STARTED,
    BID_PLACED,
    AUTO_BID_CREATED,
    WINNER_DECLARED,
    PAYMENT_INITIATED,
    PAYMENT_COMPLETED,
    PAYMENT_FAILED
}
