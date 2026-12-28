# Kafka Winner Declared Event - Verification Report

## 1. Overview

This document records the local end-to-end verification of the Winner Declared event publishing mechanism in the Customs eBid Bidding Service.

The verification confirms that:

1. A pending auction result is detected by the publisher.
2. The winner event is published to Apache Kafka.
3. A Kafka console consumer receives the event.
4. The corresponding PostgreSQL record is marked as sent.
5. The published event contains the expected winner information without exposing bidders' private automatic bidding maximum amounts.

This verification used a synthetic auction result. It does not represent a complete live auction workflow across all project services.

## 2. Test Environment

| Component | Configuration |
|---|---|
| Operating System | Windows with WSL Ubuntu |
| Java | Java 21 |
| Spring Boot | 4.1.1 |
| Apache Kafka | 4.4.0 |
| Kafka Mode | KRaft |
| Kafka Broker | localhost:9092 |
| Kafka Topic | winner-declared |
| Database | PostgreSQL 18.6 |
| Database Name | bidding_db |
| Service Port | 8083 |
| Active Profile | mock-auction |

## 3. Implemented Components

The following components implement the winner event publishing mechanism:

- `AuctionResult` - stores the auction result and its `winnerEventSent` status.
- `AuctionResultRepository` - retrieves auction results where `winner_event_sent` is false.
- `WinnerDeclaredEvent` - represents the winner event payload.
- `WinnerDeclaredPublisher` - periodically publishes pending winner events.
- `KafkaTopics` - defines the `winner-declared` topic.
- `BiddingServiceApplication` - enables scheduled task execution.

The publisher checks for pending results every 10 seconds.

After a successful Kafka send, the publisher marks `winner_event_sent` as true. If publishing fails, the result remains pending for a later retry.

## 4. Verification Procedure

### Step 1 - Start Kafka

Started the Apache Kafka 4.4.0 KRaft broker in WSL Ubuntu.

### Step 2 - Create Kafka Topic

Created the following topic:

`winner-declared`

Topic configuration:

- Partitions: 1
- Replication factor: 1
- Leader: 1

### Step 3 - Start Bidding Service

Started the Bidding Service using:

```powershell
.\mvnw.cmd spring-boot:run
```

### Step 4 - Insert Synthetic Test Record

A synthetic auction result was inserted into the `auction_results` table with:

- `winner_event_sent = false`
- `winning_amount = 25000.00`

The synthetic record used these identifiers:

- Auction ID: `ffffffff-ffff-4fff-8fff-fffffffffff2`
- Winner ID: `ffffffff-ffff-4fff-8fff-fffffffffff3`
- Winning Bid ID: `ffffffff-ffff-4fff-8fff-fffffffffff4`

This record was used only to verify the Kafka publishing mechanism.

### Step 5 - Start Kafka Consumer

Started a Kafka console consumer using:

```bash
kafka-console-consumer.sh --bootstrap-server localhost:9092 --topic winner-declared --from-beginning
```

### Step 6 - Verify Published Event

The Kafka console consumer received the following JSON event:

```json
{
  "auction_id": "ffffffff-ffff-4fff-8fff-fffffffffff2",
  "winner_id": "ffffffff-ffff-4fff-8fff-fffffffffff3",
  "winning_bid_id": "ffffffff-ffff-4fff-8fff-fffffffffff4",
  "winning_amount": 25000.00
}
```

The event contains the following fields:

- `auction_id`
- `winner_id`
- `winning_bid_id`
- `winning_amount`

The event does not contain the bidder's private `maximumAmount`.

### Step 7 - Verify Database Status

Queried the `auction_results` table after publishing.

The `winner_event_sent` field was confirmed as `true` for the synthetic auction result.

### Step 8 - Clean Up Synthetic Record

The synthetic database record was successfully deleted after verification.

The Kafka message remains in the topic as part of the local verification history.

## 5. Verification Results

| Verification | Result |
|---|---|
| Kafka broker started | PASS |
| Kafka topic created | PASS |
| Bidding Service started | PASS |
| Synthetic pending result detected | PASS |
| Winner event published | PASS |
| Kafka console consumer received event | PASS |
| JSON event payload verified | PASS |
| Database sent-status updated | PASS |
| Synthetic database record deleted | PASS |
| Private maximum excluded from winner event | PASS |

## 6. Automated Test Results

The full Bidding Service test suite was executed on 27 December 2026.

| Metric | Result |
|---|---:|
| Test classes | 13 |
| Tests run | 83 |
| Failures | 0 |
| Errors | 0 |
| Skipped | 0 |
| Build status | SUCCESS |

The automated tests cover:

- Automatic bidding engine behavior.
- Automatic bidding configuration and validation.
- Automatic bidding recovery.
- Bid controller integration.
- Auto-bid controller integration.
- Current bid cache behavior.
- Redis service and recovery behavior.
- Winner determination.
- Winner determination integration.
- Winner event publisher behavior.
- Bid repository read-only behavior.

The Kafka publisher unit tests cover:

- Successful event publishing.
- Keeping an event pending when Kafka publishing fails.
- Avoiding Kafka publishing when no pending results exist.

The local Bidding Service JWT controller integration tests also passed. These tests cover missing, invalid and expired JWTs, role restrictions, authenticated bidder identity checks, and valid bidder bid submission.

## 7. Security Verification and Limitations

### 7.1 Private Maximum Protection

The private automatic bidding maximum amount is stored in the `auto_bids` table and used internally by the automatic bidding engine.

The following checks were performed:

- The AutoBid controller does not return the AutoBid entity directly.
- The auto-bid creation response returns only a message and the configuration ID.
- The cancellation response returns only a success message.
- The inspected AutoBid service logging statements do not log `maximumAmount`.
- The WinnerDeclared event payload does not contain `maximumAmount`.
- Hibernate SQL parameter-value logging is not enabled in the inspected application properties.

The private maximum amount is therefore excluded from the inspected API responses, application logging statements and WinnerDeclared Kafka event payload.

### 7.2 JWT Authentication

Local JWT authentication and authorization tests in the Bidding Service passed.

However, final cross-service verification using the actual shared Base64-encoded signing key supplied by the Auth Service remains pending.

The Auth Service implementation was not modified as part of this Bidding Service work.

### 7.3 Auction Service Integration

The Bidding Service contains an Auction Service client implementation.

The Auction Service API contract has been checked. However, a live bid against a valid, unexpired ACTIVE auction remains pending.

The Kafka verification described in this document used the `mock-auction` profile.

### 7.4 Kafka Consumer Integration

The local Kafka console consumer successfully received the WinnerDeclared event.

This confirms local producer-to-Kafka-to-console-consumer delivery.

The actual downstream Notification and Audit Service consumers have been verified. The Audit Service successfully persisted a WINNER_DECLARED record in notification_db.audit_logs. Actual WinnerDeclared publishing from the Bidding Service Docker container remains unverified.

### 7.5 Delivery Guarantees

The publisher uses an at-least-once delivery approach.

If Kafka accepts an event but the database transaction does not commit, the event may be published again. Consumers should therefore be designed to handle duplicate events.

Multi-instance publisher coordination has not been verified.

### 7.6 Automatic Bidding Business Rule

The automatic bidding business rules have been verified: the first automatic bid uses the auction starting price, and when maximum amounts are equal, the earlier-created automatic bid receives priority. The AutoBiddingEngineServiceTest suite passed all 16 tests.

## 8. Conclusion

The local Kafka WinnerDeclared event publishing mechanism was successfully verified using Apache Kafka 4.4.0, PostgreSQL 18.6 and the Customs eBid Bidding Service.

The Kafka console consumer received the expected winner event, and the corresponding database record was marked as sent.

The event payload was checked to ensure that the private automatic bidding maximum amount is not included.

The full Bidding Service automated test suite also passed on 27 December 2026, with 83 tests, zero failures, zero errors and zero skipped tests.

Downstream Kafka consumer integration has been verified. Remaining integration work includes verification with the actual shared Auth Service signing key and a live bid against a valid, unexpired ACTIVE auction. Actual WinnerDeclared publishing from the Docker container also remains unverified.