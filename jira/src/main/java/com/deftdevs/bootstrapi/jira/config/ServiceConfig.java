package com.deftdevs.bootstrapi.jira.config;

import com.deftdevs.bootstrapi.commons.config.CloudConnectionConfig;
import com.deftdevs.bootstrapi.commons.service.DefaultCloudTunnelServiceImpl;
import com.deftdevs.bootstrapi.commons.service.api.*;
import com.deftdevs.bootstrapi.jira.model._AllModel;
import com.deftdevs.bootstrapi.jira.service.*;
import com.deftdevs.bootstrapi.jira.service.api.JiraAuthenticationService;
import com.deftdevs.bootstrapi.jira.service.api.JiraSettingsService;
import lombok.RequiredArgsConstructor;
import org.osgi.framework.FrameworkUtil;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@RequiredArgsConstructor
public class ServiceConfig {

    private final AtlassianConfig atlassianConfig;

    private final CloudConnectionConfig cloudConnectionConfig;

    private final HelperConfig helperConfig;

    @Bean
    public _AllService<_AllModel> _allService() {
        return new _AllServiceImpl(
                jiraSettingsService(),
                directoriesService(),
                applicationLinksService(),
                cloudConnectionConfig.cloudConnectionService(),
                cloudTunnelService(),
                jiraAuthenticationService(),
                licensesService(),
                mailServerService(),
                permissionsService());
    }

    @Bean
    public ApplicationLinksService applicationLinksService() {
        return new ApplicationLinksServiceImpl(
                atlassianConfig.mutatingApplicationLinkService(),
                atlassianConfig.applinkStatusService(),
                atlassianConfig.typeAccessor(),
                helperConfig.applicationLinksAuthConfigHelper());
    }

    // the tunnel service is looked up per request, as its plugin is optional
    @Bean
    public CloudTunnelService cloudTunnelService() {
        return new DefaultCloudTunnelServiceImpl(
                FrameworkUtil.getBundle(ServiceConfig.class).getBundleContext(),
                atlassianConfig.mutatingApplicationLinkService());
    }

    @Bean
    public DirectoriesService directoriesService() {
        return new DirectoriesServiceImpl(
                atlassianConfig.crowdDirectoryService());
    }

    @Bean
    public JiraAuthenticationService jiraAuthenticationService() {
        return new AuthenticationServiceImpl(
                atlassianConfig.idpConfigService(),
                atlassianConfig.ssoConfigService());
    }

    @Bean
    public JiraSettingsService jiraSettingsService() {
        return new SettingsServiceImpl(
                atlassianConfig.applicationProperties());
    }

    @Bean
    public LicensesService licensesService() {
        return new LicensesServiceImpl(
                atlassianConfig.jiraLicenseManager());
    }

    @Bean
    public MailServerService mailServerService() {
        return new MailServerServiceImpl(
                atlassianConfig.mailServerManager());
    }

    @Bean
    public PermissionsService permissionsService() {
        return new PermissionsServiceImpl(
                atlassianConfig.globalPermissionManager());
    }

}
