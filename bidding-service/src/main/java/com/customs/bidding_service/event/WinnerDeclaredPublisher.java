
package com.customs.bidding_service.event;

import com.customs.bidding_service.entity.AuctionResult;
import com.customs.bidding_service.repository.AuctionResultRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.concurrent.ExecutionException;

@Component
public class WinnerDeclaredPublisher {

    private static final Logger logger =
            LoggerFactory.getLogger(WinnerDeclaredPublisher.class);

    private final KafkaTemplate<String, WinnerDeclaredEvent> kafkaTemplate;
    private final AuctionResultRepository auctionResultRepository;

    public WinnerDeclaredPublisher(
            KafkaTemplate<String, WinnerDeclaredEvent> kafkaTemplate,
            AuctionResultRepository auctionResultRepository
    ) {
        this.kafkaTemplate = kafkaTemplate;
        this.auctionResultRepository = auctionResultRepository;
    }

    @Scheduled(fixedDelay = 10000)
    @Transactional
    public void publishPendingWinners() {

        List<AuctionResult> pendingResults =
                auctionResultRepository.findByWinnerEventSentFalse();

        for (AuctionResult result : pendingResults) {

            try {
                kafkaTemplate.send(
                        KafkaTopics.WINNER_DECLARED,
                        result.getAuctionId().toString(),
                        WinnerDeclaredEvent.from(result)
                ).get();

                result.setWinnerEventSent(true);

                logger.info(
                        "Winner declared event published successfully for auction: {}",
                        result.getAuctionId()
                );

            } catch (InterruptedException exception) {

                Thread.currentThread().interrupt();

                logger.warn(
                        "Winner event publishing was interrupted for auction: {}",
                        result.getAuctionId()
                );

                break;

            } catch (ExecutionException exception) {

                logger.error(
                        "Failed to publish winner event for auction: {}. It will be retried.",
                        result.getAuctionId(),
                        exception
                );
            }
        }
    }
}
