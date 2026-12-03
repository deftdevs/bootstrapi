package com.deftdevs.bootstrapi.commons.rest;

import com.deftdevs.bootstrapi.commons.model.CloudConnectionModel;
import com.deftdevs.bootstrapi.commons.rest.api.CloudConnectionResource;
import com.deftdevs.bootstrapi.commons.service.api.CloudConnectionService;

public abstract class AbstractCloudConnectionResourceImpl implements CloudConnectionResource {

    private final CloudConnectionService cloudConnectionService;

    protected AbstractCloudConnectionResourceImpl(
            final CloudConnectionService cloudConnectionService) {

        this.cloudConnectionService = cloudConnectionService;
    }

    @Override
    public CloudConnectionModel getCloudConnection() {
        return cloudConnectionService.getCloudConnection();
    }

    @Override
    public CloudConnectionModel setCloudConnection(
            final CloudConnectionModel cloudConnectionModel) {

        return cloudConnectionService.setCloudConnection(cloudConnectionModel);
    }

    @Override
    public void deleteCloudConnection(
            final boolean revoke) {

        cloudConnectionService.deleteCloudConnection(revoke);
    }

}
