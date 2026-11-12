package com.deftdevs.bootstrapi.confluence.rest;

import com.atlassian.plugins.rest.api.security.annotation.SystemAdminOnly;
import com.deftdevs.bootstrapi.commons.constants.BootstrAPI;
import com.deftdevs.bootstrapi.commons.rest.AbstractCloudConnectionResourceImpl;
import com.deftdevs.bootstrapi.commons.service.api.CloudConnectionService;

import jakarta.inject.Inject;
import jakarta.ws.rs.Path;

@Path(BootstrAPI.CLOUD + "/" + BootstrAPI.CLOUD_CONNECTION)
@SystemAdminOnly
public class CloudConnectionResourceImpl extends AbstractCloudConnectionResourceImpl {

    @Inject
    public CloudConnectionResourceImpl(
            final CloudConnectionService cloudConnectionService) {

        super(cloudConnectionService);
    }

}
