package io.github.programming0026.juniverse.example.customer.infrastructure.scheduling;

import io.github.programming0026.juniverse.example.customer.application.port.in.CustomerUseCases;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Logs how many customers there are, now and then. No request starts it, so there is no trace id to carry; the
 * library gives every run its own, and all the logs of one run share it.
 *
 * @author Java Universe
 */
@Component
public class CustomerReportJob {

    /** The logger. */
    private static final Logger LOG = LoggerFactory.getLogger(CustomerReportJob.class);

    /** The use cases, to count the customers. */
    private final CustomerUseCases useCases;

    /**
     * Creates the job.
     *
     * @param useCases the input port of the customers
     */
    public CustomerReportJob(CustomerUseCases useCases) {
        this.useCases = useCases;
    }

    /**
     * Logs the number of customers. The delay is read from {@code example.report.delay}.
     */
    @Scheduled(fixedDelayString = "${example.report.delay:PT1M}",
            initialDelayString = "${example.report.initial-delay:PT30S}")
    public void report() {
        LOG.info("Customers stored: {}", useCases.findAll().size());
    }
}
