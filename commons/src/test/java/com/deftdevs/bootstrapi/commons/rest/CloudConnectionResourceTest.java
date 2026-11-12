package com.deftdevs.bootstrapi.commons.rest;

import com.deftdevs.bootstrapi.commons.model.CloudConnectionModel;
import com.deftdevs.bootstrapi.commons.rest.impl.TestCloudConnectionResourceImpl;
import com.deftdevs.bootstrapi.commons.service.api.CloudConnectionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class CloudConnectionResourceTest {

    @Mock
    private CloudConnectionService cloudConnectionService;

    private TestCloudConnectionResourceImpl resource;

    @BeforeEach
    public void setup() {
        resource = new TestCloudConnectionResourceImpl(cloudConnectionService);
    }

    @Test
    void testGetCloudConnection() {
        doReturn(CloudConnectionModel.EXAMPLE_1).when(cloudConnectionService).getCloudConnection();

        assertEquals(CloudConnectionModel.EXAMPLE_1, resource.getCloudConnection());
    }

    @Test
    void testSetCloudConnection() {
        final CloudConnectionModel cloudConnectionModel = CloudConnectionModel.builder().credentials("credentials").build();
        doReturn(CloudConnectionModel.EXAMPLE_1).when(cloudConnectionService).setCloudConnection(cloudConnectionModel);

        assertEquals(CloudConnectionModel.EXAMPLE_1, resource.setCloudConnection(cloudConnectionModel));
    }

    @Test
    void testDeleteCloudConnection() {
        resource.deleteCloudConnection(false);

        verify(cloudConnectionService).deleteCloudConnection(false);
    }

    @Test
    void testDeleteCloudConnectionRevoke() {
        resource.deleteCloudConnection(true);

        verify(cloudConnectionService).deleteCloudConnection(true);
    }

}
