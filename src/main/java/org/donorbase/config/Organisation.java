package org.donorbase.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * The issuing organisation printed at the top of a giving statement. Sensible defaults ship
 * with the app; a nonprofit can change them in application.properties without a rebuild.
 */
@Component("org")
public class Organisation {

    @Value("${donorbase.organisation.name:Riverbend Community Foundation}")
    private String name;

    @Value("${donorbase.organisation.address:214 Mill Street, Springfield, IL 62704}")
    private String address;

    @Value("${donorbase.organisation.tax-id:Tax identification available on request}")
    private String taxId;

    public String getName() {
        return name;
    }

    public String getAddress() {
        return address;
    }

    public String getTaxId() {
        return taxId;
    }
}
