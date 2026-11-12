package com.deftdevs.bootstrapi.confluence.service;

import com.deftdevs.bootstrapi.commons.model.AbstractDirectoryModel;
import com.deftdevs.bootstrapi.commons.model.ApplicationLinkModel;
import com.deftdevs.bootstrapi.commons.model.AuthenticationModel;
import com.deftdevs.bootstrapi.commons.model.CloudConnectionModel;
import com.deftdevs.bootstrapi.commons.model.CloudTunnelModel;
import com.deftdevs.bootstrapi.commons.model.LicenseModel;
import com.deftdevs.bootstrapi.commons.model.MailServerModel;
import com.deftdevs.bootstrapi.commons.model.PermissionsModel;
import com.deftdevs.bootstrapi.commons.model.type._AllModelStatus;
import com.deftdevs.bootstrapi.commons.service._AbstractAllServiceImpl;
import com.deftdevs.bootstrapi.commons.service.api.ApplicationLinksService;
import com.deftdevs.bootstrapi.commons.service.api.CloudConnectionService;
import com.deftdevs.bootstrapi.commons.service.api.CloudTunnelService;
import com.deftdevs.bootstrapi.commons.service.api.DirectoriesService;
import com.deftdevs.bootstrapi.commons.service.api.LicensesService;
import com.deftdevs.bootstrapi.commons.service.api.MailServerService;
import com.deftdevs.bootstrapi.commons.service.api.PermissionsService;
import com.deftdevs.bootstrapi.confluence.model.SettingsModel;
import com.deftdevs.bootstrapi.confluence.model._AllModel;
import com.deftdevs.bootstrapi.confluence.service.api.ConfluenceAuthenticationService;
import com.deftdevs.bootstrapi.confluence.service.api.ConfluenceSettingsService;

import java.util.LinkedHashMap;
import java.util.Map;


public class _AllServiceImpl extends _AbstractAllServiceImpl<_AllModel> {

    private final ConfluenceSettingsService settingsService;
    private final DirectoriesService directoriesService;
    private final ApplicationLinksService applicationLinksService;
    private final CloudConnectionService cloudConnectionService;
    private final CloudTunnelService cloudTunnelService;
    private final ConfluenceAuthenticationService authenticationService;
    private final LicensesService licensesService;
    private final MailServerService mailServerService;
    private final PermissionsService permissionsService;

    // one service per configuration section, so the number of parameters is inherent
    @SuppressWarnings("java:S107")
    public _AllServiceImpl(
            final ConfluenceSettingsService settingsService,
            final DirectoriesService directoriesService,
            final ApplicationLinksService applicationLinksService,
            final CloudConnectionService cloudConnectionService,
            final CloudTunnelService cloudTunnelService,
            final ConfluenceAuthenticationService authenticationService,
            final LicensesService licensesService,
            final MailServerService mailServerService,
            final PermissionsService permissionsService) {

        this.settingsService = settingsService;
        this.directoriesService = directoriesService;
        this.applicationLinksService = applicationLinksService;
        this.cloudConnectionService = cloudConnectionService;
        this.cloudTunnelService = cloudTunnelService;
        this.authenticationService = authenticationService;
        this.licensesService = licensesService;
        this.mailServerService = mailServerService;
        this.permissionsService = permissionsService;
    }

    @Override
    public _AllModel setAll(
            final _AllModel allModel) {

        final _AllModel result = new _AllModel();
        final Map<String, _AllModelStatus> statusMap = new LinkedHashMap<>();

        setEntityWithStatus(SettingsModel.class, allModel.getSettings(),
                settingsService::setSettings, result::setSettings, statusMap);

        setEntities(AbstractDirectoryModel.class, allModel.getDirectories(),
                directoriesService::setDirectories, result::setDirectories, statusMap);

        // the cloud connection and the tunnel are applied before the application
        // links, so that a copied instance is no longer reachable through them
        // from the cloud while its application links are changed
        setEntity(CloudConnectionModel.class, allModel.getCloudConnection(),
                cloudConnectionService::setCloudConnection, result::setCloudConnection, statusMap);

        setEntity(CloudTunnelModel.class, allModel.getCloudTunnel(),
                cloudTunnelService::setCloudTunnel, result::setCloudTunnel, statusMap);

        setEntities(ApplicationLinkModel.class, allModel.getApplicationLinks(),
                applicationLinksService::setApplicationLinks, result::setApplicationLinks, statusMap);

        setEntityWithStatus(AuthenticationModel.class, allModel.getAuthentication(),
                authenticationService::setAuthentication, result::setAuthentication, statusMap);

        setEntities(LicenseModel.class, allModel.getLicenses(),
                licensesService::setLicenses, result::setLicenses, statusMap);

        setEntityWithStatus(MailServerModel.class, allModel.getMailServer(),
                mailServerService::setMailServer, result::setMailServer, statusMap);

        setEntityWithStatus(PermissionsModel.class, allModel.getPermissions(),
                permissionsService::setPermissions, result::setPermissions, statusMap);

        result.setStatus(statusMap);
        return result;
    }
}
