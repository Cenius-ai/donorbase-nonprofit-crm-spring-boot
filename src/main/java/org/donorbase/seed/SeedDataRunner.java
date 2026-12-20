package org.donorbase.seed;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Runs the first-boot seed before the server starts accepting requests, so the very first
 * login already sees a populated book of business.
 */
@Component
public class SeedDataRunner {

    private static final Logger log = LoggerFactory.getLogger(SeedDataRunner.class);

    private final SeedDataService seedDataService;

    public SeedDataRunner(SeedDataService seedDataService) {
        this.seedDataService = seedDataService;
    }

    @PostConstruct
    public void seed() {
        seedDataService.seedIfEmpty();
        log.info("Seed check complete — demo data present, demo account ready");
    }
}
