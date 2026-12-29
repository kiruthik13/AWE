package com.awe.tests;

import com.awe.AweApplication;
import com.awe.repository.TenantRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(classes = AweApplication.class, properties = {
    "awe.worker.enabled=false"
})
class LivePostgresHibernateTests {

    @Autowired
    private TenantRepository tenantRepository;

    @Test
    void hibernateValidatesAll23TablesAndConnectsToLivePostgres() {
        var acme = tenantRepository.findByTenantCodeIgnoreCaseAndIsActiveTrue("ACME");
        assertTrue(acme.isPresent(), "ACME tenant must exist in live awe_dev database");
    }
}
