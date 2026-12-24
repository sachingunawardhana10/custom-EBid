# Kafka Winner Declared Event - Verification Report



## 1. Overview



This document records the local end-to-end verification of the Winner Declared event publishing mechanism in the Customs eBid Bidding Service.



The verification confirms that:



1. A pending auction result is detected by the publisher.

2. The winner event is published to Apache Kafka.

3. A Kafka consumer receives the event.

4. The corresponding PostgreSQL record is marked as sent.



This verification used a synthetic auction result. It does not represent a complete live auction workflow.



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

- `WinnerDeclaredEvent` - represents the event payload.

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

.mvnw.cmd spring-boot:run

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



Started a console consumer using:



```bash

kafka-console-consumer.sh --bootstrap-server localhost:9092 --topic winner-declared --from-beginning

```



### Step 6 - Verify Published Event



The Kafka consumer received the following JSON event:



```json

{

&#x20; "auction_id": "ffffffff-ffff-4fff-8fff-fffffffffff2",

&#x20; "winner_id": "ffffffff-ffff-4fff-8fff-fffffffffff3",

&#x20; "winning_bid_id": "ffffffff-ffff-4fff-8fff-fffffffffff4",

&#x20; "winning_amount": 25000.00

}

```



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

| Kafka consumer received event | PASS |

| JSON event payload verified | PASS |

| Database sent-status updated | PASS |

| Synthetic database record deleted | PASS |



## 6. Automated Test Results



The full Bidding Service test suite was executed on 24 December 2026.



| Metric | Result |

|---|---:|

| Tests run | 60 |

| Failures | 0 |

| Errors | 0 |

| Skipped | 0 |

| Build status | SUCCESS |



The Kafka publisher unit tests cover:



- Successful event publishing.

- Keeping the event pending when Kafka publishing fails.

- Avoiding Kafka publishing when no pending results exist.



## 7. Limitations and Considerations



- The end-to-end Kafka verification used a synthetic auction result.

- Live Auction Service API compatibility has not yet been verified through a live integration test.

- JWT authentication and authenticated bidder identity integration remain pending.

- The verification does not establish that the complete live auction-to-winner workflow has been tested.

- The publisher uses an at-least-once delivery approach. If Kafka accepts an event but the database transaction does not commit, the event may be published again. Consumers should be designed to handle duplicate events.

- Multi-instance publisher coordination has not been verified.



## 8. Conclusion



The local Kafka winner event publishing mechanism was successfully verified using Apache Kafka 4.4.0, PostgreSQL 18.6, and the Customs eBid Bidding Service.



The consumer received the expected winner event, and the corresponding database record was marked as sent.



The local verification passed. Full live auction integration and authentication verification remain separate pending tasks.


