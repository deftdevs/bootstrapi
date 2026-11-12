package com.deftdevs.bootstrapi.commons.model;

import com.deftdevs.bootstrapi.commons.constants.BootstrAPI;
import com.deftdevs.bootstrapi.commons.junit.AbstractModelTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertFalse;

@ExtendWith(MockitoExtension.class)
class CloudConnectionModelTest extends AbstractModelTest {

    private static final String CREDENTIALS = "secret-credentials";

    @Override
    protected String getExpectedXmlRootElementName() {
        return BootstrAPI.CLOUD_CONNECTION;
    }

    @Test
    void testToStringDoesNotContainCredentials() {
        final CloudConnectionModel cloudConnectionModel = CloudConnectionModel.builder()
                .credentials(CREDENTIALS)
                .build();

        assertFalse(cloudConnectionModel.toString().contains(CREDENTIALS));
    }

}
