package com.deftdevs.bootstrapi.commons.service;

import com.atlassian.applinks.api.ApplicationLink;
import com.atlassian.applinks.internal.rest.uniconn.exception.BackboneConnectionException;
import com.atlassian.applinks.internal.rest.uniconn.exception.CannotDisableBackboneException;
import com.atlassian.applinks.spi.link.MutatingApplicationLinkService;
import com.atlassian.oauth2.client.api.storage.config.ClientConfigStorageService;
import com.atlassian.oauth2.client.api.storage.config.ClientConfigurationEntity;
import com.atlassian.plugin.Plugin;
import com.atlassian.plugin.PluginAccessor;
import com.atlassian.plugin.module.ContainerAccessor;
import com.atlassian.plugin.module.ContainerManagedPlugin;
import com.atlassian.sal.api.features.DarkFeatureManager;
import com.atlassian.sal.api.user.UserKey;
import com.atlassian.sal.api.user.UserManager;
import com.deftdevs.bootstrapi.commons.exception.web.BadRequestException;
import com.deftdevs.bootstrapi.commons.exception.web.InternalServerErrorException;
import com.deftdevs.bootstrapi.commons.exception.web.NotFoundException;
import com.deftdevs.bootstrapi.commons.exception.web.ServiceUnavailableException;
import com.deftdevs.bootstrapi.commons.model.CloudConnectionModel;
import com.deftdevs.bootstrapi.commons.model.CloudConnectionModel.CloudConnectionStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Optional;

import static com.deftdevs.bootstrapi.commons.service.DefaultCloudConnectionServiceImpl.APPLINKS_PLUGIN_KEY;
import static com.deftdevs.bootstrapi.commons.service.DefaultCloudConnectionServiceImpl.BACKBONE_CONNECTION_SERVICE_BEAN;
import static com.deftdevs.bootstrapi.commons.service.DefaultCloudConnectionServiceImpl.CLOUD_PRODUCT_TYPE_SECURE_TUNNEL;
import static com.deftdevs.bootstrapi.commons.service.DefaultCloudConnectionServiceImpl.PROPERTY_CLOUD_PRODUCT_CONNECTION_ID;
import static com.deftdevs.bootstrapi.commons.service.DefaultCloudConnectionServiceImpl.PROPERTY_CLOUD_PRODUCT_TYPE_ID;
import static com.deftdevs.bootstrapi.commons.service.DefaultCloudConnectionServiceImpl.PROPERTY_CONNECTION_STATUS;
import static com.deftdevs.bootstrapi.commons.service.DefaultCloudConnectionServiceImpl.PROPERTY_LINK_ID;
import static com.deftdevs.bootstrapi.commons.service.DefaultCloudConnectionServiceImpl.PROPERTY_ORG_ID;
import static com.deftdevs.bootstrapi.commons.service.DefaultCloudConnectionServiceImpl.PROPERTY_ORG_NAME;
import static com.deftdevs.bootstrapi.commons.service.DefaultCloudConnectionServiceImpl.PROPERTY_UNICONN;
import static com.deftdevs.bootstrapi.commons.service.DefaultCloudConnectionServiceImpl.TUNNEL_SERVICE_FACTORY_BEAN;
import static com.deftdevs.bootstrapi.commons.service.DefaultCloudConnectionServiceImpl.UNICONN_FEATURE_KEY;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class DefaultCloudConnectionServiceImplTest {

    private static final String LINK_ID = "link-id";
    private static final String ORG_ID = "org-id";
    private static final String ORG_NAME = "Example Organization";
    private static final String CLIENT_ID = "client-id";
    private static final String CLIENT_SECRET = "client-secret";
    private static final String CLIENT_CONFIGURATION_ID = "client-configuration-id";
    private static final String CONNECTION_NAME = "Example Connection";
    private static final String TUNNEL_CONNECTION_ID = "tunnel-connection-id";
    private static final String PRODUCT_CONNECTION_ID = "product-connection-id";

    @Mock
    private ClientConfigStorageService clientConfigStorageService;

    @Mock
    private MutatingApplicationLinkService mutatingApplicationLinkService;

    @Mock
    private PluginAccessor pluginAccessor;

    @Mock
    private DarkFeatureManager darkFeatureManager;

    @Mock
    private UserManager userManager;

    @Mock
    private ContainerManagedPlugin applinksPlugin;

    @Mock
    private ContainerAccessor containerAccessor;

    private FakeBackboneConnectionService backboneConnectionService;

    private FakeTunnelServiceFactory tunnelServiceFactory;

    private DefaultCloudConnectionServiceImpl cloudConnectionService;

    @BeforeEach
    void setup() {
        backboneConnectionService = new FakeBackboneConnectionService();
        tunnelServiceFactory = new FakeTunnelServiceFactory();
        cloudConnectionService = new DefaultCloudConnectionServiceImpl(
                clientConfigStorageService, mutatingApplicationLinkService, pluginAccessor, darkFeatureManager, userManager);

        lenient().doReturn(new UserKey("admin")).when(userManager).getRemoteUserKey();
        lenient().doReturn(true).when(darkFeatureManager).isFeatureEnabledForCurrentUser(UNICONN_FEATURE_KEY);
        lenient().doReturn(applinksPlugin).when(pluginAccessor).getEnabledPlugin(APPLINKS_PLUGIN_KEY);
        lenient().doReturn(containerAccessor).when(applinksPlugin).getContainerAccessor();
        lenient().doReturn(backboneConnectionService).when(containerAccessor).getBean(BACKBONE_CONNECTION_SERVICE_BEAN);
        lenient().doReturn(tunnelServiceFactory).when(containerAccessor).getBean(TUNNEL_SERVICE_FACTORY_BEAN);
    }

    @Test
    void testGetCloudConnection() {
        final ApplicationLink backboneApplicationLink = mockBackboneApplicationLink("CONNECTED");
        backboneConnectionService.primaryApplicationLink = backboneApplicationLink;

        final CloudConnectionModel cloudConnectionModel = cloudConnectionService.getCloudConnection();

        assertNull(cloudConnectionModel.getCredentials());
        assertEquals(CONNECTION_NAME, cloudConnectionModel.getName());
        assertEquals(ORG_ID, cloudConnectionModel.getOrganizationId());
        assertEquals(ORG_NAME, cloudConnectionModel.getOrganizationName());
        assertEquals(CloudConnectionStatus.CONNECTED, cloudConnectionModel.getStatus());
    }

    @Test
    void testGetCloudConnectionWithoutStatusIsCreated() {
        final ApplicationLink backboneApplicationLink = mockBackboneApplicationLink(null);
        backboneConnectionService.primaryApplicationLink = backboneApplicationLink;

        assertEquals(CloudConnectionStatus.CREATED, cloudConnectionService.getCloudConnection().getStatus());
    }

    @Test
    void testGetCloudConnectionNotConfigured() {
        assertThrows(NotFoundException.class, () -> cloudConnectionService.getCloudConnection());
    }

    @Test
    void testGetCloudConnectionWithoutUser() {
        doReturn(null).when(userManager).getRemoteUserKey();

        assertThrows(BadRequestException.class, () -> cloudConnectionService.getCloudConnection());
        verifyNoInteractions(pluginAccessor);
    }

    @Test
    void testGetCloudConnectionFeatureDisabled() {
        doReturn(false).when(darkFeatureManager).isFeatureEnabledForCurrentUser(UNICONN_FEATURE_KEY);

        assertThrows(BadRequestException.class, () -> cloudConnectionService.getCloudConnection());
        verifyNoInteractions(pluginAccessor);
    }

    @Test
    void testSetCloudConnectionCreatesConnection() {
        final ApplicationLink createdApplicationLink = mockBackboneApplicationLink("CREATED");
        backboneConnectionService.createdApplicationLink = createdApplicationLink;
        final String credentials = credentials(CLIENT_SECRET);

        final CloudConnectionModel cloudConnectionModel = cloudConnectionService.setCloudConnection(
                CloudConnectionModel.builder().credentials(credentials).build());

        assertEquals(credentials, backboneConnectionService.request.clientCredentials);
        assertNull(cloudConnectionModel.getCredentials());
        assertEquals(ORG_ID, cloudConnectionModel.getOrganizationId());
        assertEquals(CloudConnectionStatus.CREATED, cloudConnectionModel.getStatus());
    }

    @Test
    void testSetCloudConnectionWithSameCredentialsIsNoOp() {
        final ApplicationLink backboneApplicationLink = mockBackboneApplicationLink("CONNECTED");
        doReturn(CLIENT_CONFIGURATION_ID).when(backboneApplicationLink).getClientCredentialsClientConfigurationId();
        backboneConnectionService.primaryApplicationLink = backboneApplicationLink;
        mockClientConfiguration(CLIENT_SECRET);

        final CloudConnectionModel cloudConnectionModel = cloudConnectionService.setCloudConnection(
                CloudConnectionModel.builder().credentials(credentials(CLIENT_SECRET)).build());

        assertNull(backboneConnectionService.request);
        assertEquals(CloudConnectionStatus.CONNECTED, cloudConnectionModel.getStatus());
    }

    @Test
    void testSetCloudConnectionWithRotatedCredentialsReplacesConnection() {
        final ApplicationLink backboneApplicationLink = mockBackboneApplicationLink("CONNECTED");
        doReturn(CLIENT_CONFIGURATION_ID).when(backboneApplicationLink).getClientCredentialsClientConfigurationId();
        backboneConnectionService.primaryApplicationLink = backboneApplicationLink;
        mockClientConfiguration(CLIENT_SECRET);
        backboneConnectionService.createdApplicationLink = backboneApplicationLink;
        final String rotatedCredentials = credentials("rotated-client-secret");

        cloudConnectionService.setCloudConnection(CloudConnectionModel.builder().credentials(rotatedCredentials).build());

        assertEquals(rotatedCredentials, backboneConnectionService.request.clientCredentials);
    }

    @Test
    void testSetCloudConnectionWithSameCredentialsOfDisconnectedConnectionRecreatesIt() {
        final ApplicationLink backboneApplicationLink = mockBackboneApplicationLink("DISCONNECTED");
        backboneConnectionService.primaryApplicationLink = backboneApplicationLink;
        backboneConnectionService.createdApplicationLink = backboneApplicationLink;
        final String credentials = credentials(CLIENT_SECRET);

        cloudConnectionService.setCloudConnection(CloudConnectionModel.builder().credentials(credentials).build());

        assertEquals(credentials, backboneConnectionService.request.clientCredentials);
        verifyNoInteractions(clientConfigStorageService);
    }

    @Test
    void testSetCloudConnectionWithUndecodableCredentialsIsPassedToPlugin() {
        final ApplicationLink backboneApplicationLink = mockBackboneApplicationLink("CONNECTED");
        backboneConnectionService.primaryApplicationLink = backboneApplicationLink;
        backboneConnectionService.createException = new BackboneConnectionException("Invalid credentials");

        final BadRequestException exception = assertThrows(BadRequestException.class, () -> cloudConnectionService.setCloudConnection(
                CloudConnectionModel.builder().credentials("not base64").build()));

        assertEquals("Invalid credentials", exception.getCause().getMessage());
    }

    @Test
    void testSetCloudConnectionWithoutCredentials() {
        assertThrows(BadRequestException.class, () -> cloudConnectionService.setCloudConnection(
                CloudConnectionModel.builder().credentials(" ").build()));
        verifyNoInteractions(pluginAccessor);
    }

    @Test
    void testSetCloudConnectionWithoutUser() {
        doReturn(null).when(userManager).getRemoteUserKey();

        assertThrows(BadRequestException.class, () -> cloudConnectionService.setCloudConnection(
                CloudConnectionModel.builder().credentials(credentials(CLIENT_SECRET)).build()));
        verifyNoInteractions(pluginAccessor);
    }

    @Test
    void testSetCloudConnectionApplinksPluginNotEnabled() {
        doReturn(null).when(pluginAccessor).getEnabledPlugin(APPLINKS_PLUGIN_KEY);

        assertThrows(ServiceUnavailableException.class, () -> cloudConnectionService.setCloudConnection(
                CloudConnectionModel.builder().credentials(credentials(CLIENT_SECRET)).build()));
    }

    @Test
    void testSetCloudConnectionApplinksPluginNotContainerManaged() {
        doReturn(mock(Plugin.class)).when(pluginAccessor).getEnabledPlugin(APPLINKS_PLUGIN_KEY);

        assertThrows(ServiceUnavailableException.class, () -> cloudConnectionService.setCloudConnection(
                CloudConnectionModel.builder().credentials(credentials(CLIENT_SECRET)).build()));
    }

    @Test
    void testSetCloudConnectionBackboneConnectionServiceMissing() {
        doThrow(new IllegalStateException("No bean named 'backboneConnectionService' available"))
                .when(containerAccessor).getBean(BACKBONE_CONNECTION_SERVICE_BEAN);

        assertThrows(ServiceUnavailableException.class, () -> cloudConnectionService.setCloudConnection(
                CloudConnectionModel.builder().credentials(credentials(CLIENT_SECRET)).build()));
    }

    @Test
    void testSetCloudConnectionBackboneConnectionServiceIncompatible() {
        doReturn(new Object()).when(containerAccessor).getBean(BACKBONE_CONNECTION_SERVICE_BEAN);

        assertThrows(ServiceUnavailableException.class, () -> cloudConnectionService.setCloudConnection(
                CloudConnectionModel.builder().credentials(credentials(CLIENT_SECRET)).build()));
    }

    @Test
    void testDeleteCloudConnectionLocallyDeletesConnectionFirst() {
        final ApplicationLink tunnelApplicationLink = mockUniconnApplicationLink(TUNNEL_CONNECTION_ID, CLOUD_PRODUCT_TYPE_SECURE_TUNNEL);
        final ApplicationLink productApplicationLink = mockUniconnApplicationLink(PRODUCT_CONNECTION_ID, "confluence");
        final ApplicationLink backboneApplicationLink = mockUniconnApplicationLink(null, null);
        final ApplicationLink otherApplicationLink = mock(ApplicationLink.class);
        doReturn(List.of(tunnelApplicationLink, otherApplicationLink, productApplicationLink, backboneApplicationLink))
                .when(mutatingApplicationLinkService).getApplicationLinks();

        cloudConnectionService.deleteCloudConnection(false);

        final InOrder inOrder = inOrder(mutatingApplicationLinkService);
        inOrder.verify(mutatingApplicationLinkService).deleteApplicationLink(backboneApplicationLink);
        inOrder.verify(mutatingApplicationLinkService).deleteApplicationLink(tunnelApplicationLink);
        inOrder.verify(mutatingApplicationLinkService).deleteApplicationLink(productApplicationLink);
        verify(mutatingApplicationLinkService, never()).deleteApplicationLink(otherApplicationLink);
        assertEquals(List.of(TUNNEL_CONNECTION_ID), tunnelServiceFactory.tunnelService.deletedConnectionIds);
        assertEquals(0, backboneConnectionService.disableCount);
    }

    @Test
    void testDeleteCloudConnectionLocallyWithoutTunnel() {
        final ApplicationLink backboneApplicationLink = mockUniconnApplicationLink(null, null);
        doReturn(List.of(backboneApplicationLink)).when(mutatingApplicationLinkService).getApplicationLinks();

        cloudConnectionService.deleteCloudConnection(false);

        verify(mutatingApplicationLinkService).deleteApplicationLink(backboneApplicationLink);
        verify(containerAccessor, never()).getBean(TUNNEL_SERVICE_FACTORY_BEAN);
    }

    @Test
    void testDeleteCloudConnectionLocallyWithoutTunnelPlugin() {
        final ApplicationLink tunnelApplicationLink = mockUniconnApplicationLink(TUNNEL_CONNECTION_ID, CLOUD_PRODUCT_TYPE_SECURE_TUNNEL);
        doReturn(List.of(tunnelApplicationLink)).when(mutatingApplicationLinkService).getApplicationLinks();
        tunnelServiceFactory.tunnelService = null;

        cloudConnectionService.deleteCloudConnection(false);

        verify(mutatingApplicationLinkService).deleteApplicationLink(tunnelApplicationLink);
    }

    @Test
    void testDeleteCloudConnectionLocallyTunnelServiceFactoryMissing() {
        final ApplicationLink tunnelApplicationLink = mockUniconnApplicationLink(TUNNEL_CONNECTION_ID, CLOUD_PRODUCT_TYPE_SECURE_TUNNEL);
        doReturn(List.of(tunnelApplicationLink)).when(mutatingApplicationLinkService).getApplicationLinks();
        doReturn(null).when(containerAccessor).getBean(TUNNEL_SERVICE_FACTORY_BEAN);

        assertThrows(ServiceUnavailableException.class, () -> cloudConnectionService.deleteCloudConnection(false));
        verify(mutatingApplicationLinkService, never()).deleteApplicationLink(any());
    }

    @Test
    void testDeleteCloudConnectionLocallyTunnelServiceIncompatible() {
        final ApplicationLink tunnelApplicationLink = mockUniconnApplicationLink(TUNNEL_CONNECTION_ID, CLOUD_PRODUCT_TYPE_SECURE_TUNNEL);
        doReturn(List.of(tunnelApplicationLink)).when(mutatingApplicationLinkService).getApplicationLinks();
        doReturn(new Object()).when(containerAccessor).getBean(TUNNEL_SERVICE_FACTORY_BEAN);

        assertThrows(ServiceUnavailableException.class, () -> cloudConnectionService.deleteCloudConnection(false));
        verify(mutatingApplicationLinkService, never()).deleteApplicationLink(any());
    }

    @Test
    void testDeleteCloudConnectionLocallyNotConfigured() {
        doReturn(List.of(mock(ApplicationLink.class))).when(mutatingApplicationLinkService).getApplicationLinks();

        assertThrows(NotFoundException.class, () -> cloudConnectionService.deleteCloudConnection(false));
        verify(mutatingApplicationLinkService, never()).deleteApplicationLink(any());
    }

    @Test
    void testDeleteCloudConnectionLocallyWithoutUser() {
        doReturn(null).when(userManager).getRemoteUserKey();

        assertThrows(BadRequestException.class, () -> cloudConnectionService.deleteCloudConnection(false));
        verifyNoInteractions(mutatingApplicationLinkService);
    }

    @Test
    void testSetCloudConnectionDelete() {
        final ApplicationLink backboneApplicationLink = mockUniconnApplicationLink(null, null);
        doReturn(List.of(backboneApplicationLink)).when(mutatingApplicationLinkService).getApplicationLinks();

        // the credentials are ignored when deleting, and nothing is revoked
        assertNull(cloudConnectionService.setCloudConnection(CloudConnectionModel.builder()
                .credentials(credentials(CLIENT_SECRET))
                .delete(true)
                .build()));

        verify(mutatingApplicationLinkService).deleteApplicationLink(backboneApplicationLink);
        assertEquals(0, backboneConnectionService.disableCount);
    }

    @Test
    void testSetCloudConnectionDeleteNotConfigured() {
        doReturn(List.of(mock(ApplicationLink.class))).when(mutatingApplicationLinkService).getApplicationLinks();

        assertNull(cloudConnectionService.setCloudConnection(CloudConnectionModel.builder().delete(true).build()));
        verify(mutatingApplicationLinkService, never()).deleteApplicationLink(any());
    }

    @Test
    void testDeleteCloudConnectionRevoke() {
        final ApplicationLink backboneApplicationLink = mock(ApplicationLink.class);
        backboneConnectionService.primaryApplicationLink = backboneApplicationLink;

        cloudConnectionService.deleteCloudConnection(true);

        assertEquals(1, backboneConnectionService.disableCount);
        verifyNoInteractions(mutatingApplicationLinkService);
    }

    @Test
    void testDeleteCloudConnectionRevokeNotConfigured() {
        assertThrows(NotFoundException.class, () -> cloudConnectionService.deleteCloudConnection(true));
        assertEquals(0, backboneConnectionService.disableCount);
    }

    @Test
    void testDeleteCloudConnectionRevokeWithDependentConnections() {
        final ApplicationLink backboneApplicationLink = mock(ApplicationLink.class);
        backboneConnectionService.primaryApplicationLink = backboneApplicationLink;
        backboneConnectionService.disableException = new CannotDisableBackboneException();

        assertThrows(BadRequestException.class, () -> cloudConnectionService.deleteCloudConnection(true));
        verifyNoInteractions(mutatingApplicationLinkService);
    }

    @Test
    void testGetCloudConnectionWithUnknownStatusIsCreated() {
        backboneConnectionService.primaryApplicationLink = mockBackboneApplicationLink("UNKNOWN");

        assertEquals(CloudConnectionStatus.CREATED, cloudConnectionService.getCloudConnection().getStatus());
    }

    @Test
    void testSetCloudConnectionWithSameCredentialsOfExpiredConnectionRecreatesIt() {
        final ApplicationLink backboneApplicationLink = mockBackboneApplicationLink("EXPIRED");
        backboneConnectionService.primaryApplicationLink = backboneApplicationLink;
        backboneConnectionService.createdApplicationLink = backboneApplicationLink;

        cloudConnectionService.setCloudConnection(CloudConnectionModel.builder().credentials(credentials(CLIENT_SECRET)).build());

        assertEquals(credentials(CLIENT_SECRET), backboneConnectionService.request.clientCredentials);
    }

    @Test
    void testSetCloudConnectionForOtherOrganizationReplacesConnection() {
        final ApplicationLink backboneApplicationLink = mockBackboneApplicationLink("CONNECTED");
        doReturn("other-org-id").when(backboneApplicationLink).getProperty(PROPERTY_ORG_ID);
        backboneConnectionService.primaryApplicationLink = backboneApplicationLink;
        backboneConnectionService.createdApplicationLink = backboneApplicationLink;

        cloudConnectionService.setCloudConnection(CloudConnectionModel.builder().credentials(credentials(CLIENT_SECRET)).build());

        assertEquals(credentials(CLIENT_SECRET), backboneConnectionService.request.clientCredentials);
        verifyNoInteractions(clientConfigStorageService);
    }

    @Test
    void testSetCloudConnectionWithoutClientConfigurationReplacesConnection() {
        final ApplicationLink backboneApplicationLink = mockBackboneApplicationLink("CONNECTED");
        backboneConnectionService.primaryApplicationLink = backboneApplicationLink;
        backboneConnectionService.createdApplicationLink = backboneApplicationLink;

        cloudConnectionService.setCloudConnection(CloudConnectionModel.builder().credentials(credentials(CLIENT_SECRET)).build());

        assertEquals(credentials(CLIENT_SECRET), backboneConnectionService.request.clientCredentials);
        verifyNoInteractions(clientConfigStorageService);
    }

    @Test
    void testSetCloudConnectionWithOtherClientIdReplacesConnection() {
        final ApplicationLink backboneApplicationLink = mockBackboneApplicationLink("CONNECTED");
        doReturn(CLIENT_CONFIGURATION_ID).when(backboneApplicationLink).getClientCredentialsClientConfigurationId();
        backboneConnectionService.primaryApplicationLink = backboneApplicationLink;
        backboneConnectionService.createdApplicationLink = backboneApplicationLink;
        final ClientConfigurationEntity clientConfiguration = mock(ClientConfigurationEntity.class);
        doReturn("other-client-id").when(clientConfiguration).getClientId();
        doReturn(Optional.of(clientConfiguration)).when(clientConfigStorageService).getById(CLIENT_CONFIGURATION_ID);

        cloudConnectionService.setCloudConnection(CloudConnectionModel.builder().credentials(credentials(CLIENT_SECRET)).build());

        assertEquals(credentials(CLIENT_SECRET), backboneConnectionService.request.clientCredentials);
    }

    @Test
    void testSetCloudConnectionPluginErrorWithoutMessage() {
        backboneConnectionService.createException = new IllegalStateException();

        assertThrows(InternalServerErrorException.class, () -> cloudConnectionService.setCloudConnection(
                CloudConnectionModel.builder().credentials(credentials(CLIENT_SECRET)).build()));
    }

    @Test
    void testSetCloudConnectionBackboneConnectionServiceNull() {
        doReturn(null).when(containerAccessor).getBean(BACKBONE_CONNECTION_SERVICE_BEAN);

        assertThrows(ServiceUnavailableException.class, () -> cloudConnectionService.setCloudConnection(
                CloudConnectionModel.builder().credentials(credentials(CLIENT_SECRET)).build()));
    }

    @Test
    void testSetCloudConnectionBackboneConnectionServiceWithUnsupportedRequestType() {
        doReturn(new UnsupportedRequestBackboneConnectionService()).when(containerAccessor).getBean(BACKBONE_CONNECTION_SERVICE_BEAN);

        assertThrows(ServiceUnavailableException.class, () -> cloudConnectionService.setCloudConnection(
                CloudConnectionModel.builder().credentials(credentials(CLIENT_SECRET)).build()));
    }

    private ApplicationLink mockBackboneApplicationLink(
            final String status) {

        final ApplicationLink applicationLink = mock(ApplicationLink.class);
        lenient().doReturn(CONNECTION_NAME).when(applicationLink).getName();
        lenient().doReturn(LINK_ID).when(applicationLink).getProperty(PROPERTY_LINK_ID);
        lenient().doReturn(ORG_ID).when(applicationLink).getProperty(PROPERTY_ORG_ID);
        lenient().doReturn(ORG_NAME).when(applicationLink).getProperty(PROPERTY_ORG_NAME);
        lenient().doReturn(status).when(applicationLink).getProperty(PROPERTY_CONNECTION_STATUS);
        return applicationLink;
    }

    private static ApplicationLink mockUniconnApplicationLink(
            final String connectionId,
            final String cloudProductTypeId) {

        final ApplicationLink applicationLink = mock(ApplicationLink.class);
        lenient().doReturn("true").when(applicationLink).getProperty(PROPERTY_UNICONN);
        lenient().doReturn(connectionId).when(applicationLink).getProperty(PROPERTY_CLOUD_PRODUCT_CONNECTION_ID);
        lenient().doReturn(cloudProductTypeId).when(applicationLink).getProperty(PROPERTY_CLOUD_PRODUCT_TYPE_ID);
        return applicationLink;
    }

    private void mockClientConfiguration(
            final String clientSecret) {

        final ClientConfigurationEntity clientConfiguration = mock(ClientConfigurationEntity.class);
        lenient().doReturn(CLIENT_ID).when(clientConfiguration).getClientId();
        lenient().doReturn(clientSecret).when(clientConfiguration).getClientSecret();
        doReturn(Optional.of(clientConfiguration)).when(clientConfigStorageService).getById(CLIENT_CONFIGURATION_ID);
    }

    // same format as generated in Atlassian Administration
    private static String credentials(
            final String clientSecret) {

        final String json = "{"
                + "\"linkId\":\"" + LINK_ID + "\","
                + "\"orgId\":\"" + ORG_ID + "\","
                + "\"orgName\":\"" + ORG_NAME + "\","
                + "\"name\":\"" + CONNECTION_NAME + "\","
                + "\"baseUrl\":\"https://jira.example.com\","
                + "\"oAuth2Credentials\":{"
                + "\"clientId\":\"" + CLIENT_ID + "\","
                + "\"clientSecret\":\"" + clientSecret + "\","
                + "\"tokenEndpoint\":\"https://auth.atlassian.com/oauth/token\","
                + "\"scopes\":[],"
                + "\"clientExpiryMillis\":1893456000000"
                + "}}";

        return Base64.getEncoder().encodeToString(json.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * A backbone connection service whose request type has no String constructor.
     */
    public static class UnsupportedRequestBackboneConnectionService {

        public ApplicationLink getPrimaryBackboneApplink() {
            return null;
        }

        public ApplicationLink createOrReplaceApplink(
                final Object request) {

            return null;
        }
    }

    /**
     * Stands in for the applinks plugin's UniconnTunnelServiceFactory bean.
     */
    public static class FakeTunnelServiceFactory {

        private FakeTunnelService tunnelService = new FakeTunnelService();

        public Optional<FakeTunnelService> get() {
            return Optional.ofNullable(tunnelService);
        }
    }

    /**
     * Stands in for the applinks plugin's UniconnTunnelService.
     */
    public static class FakeTunnelService {

        private final List<String> deletedConnectionIds = new ArrayList<>();

        public void tryDeleteTunnel(
                final String connectionId,
                final ApplicationLink applicationLink) {

            deletedConnectionIds.add(connectionId);
        }
    }

    /**
     * Stands in for the applinks plugin's BackboneConnectionService bean, which
     * the service under test invokes reflectively by method name.
     */
    public static class FakeBackboneConnectionService {

        private ApplicationLink primaryApplicationLink;

        private ApplicationLink createdApplicationLink;

        private RuntimeException createException;

        private CannotDisableBackboneException disableException;

        private Request request;

        private int disableCount;

        public ApplicationLink getPrimaryBackboneApplink() {
            return primaryApplicationLink;
        }

        public ApplicationLink createOrReplaceApplink(
                final Request request) {

            this.request = request;

            if (createException != null) {
                throw createException;
            }

            return createdApplicationLink;
        }

        public boolean disableBackboneConnection() throws CannotDisableBackboneException {
            disableCount++;

            if (disableException != null) {
                throw disableException;
            }

            return true;
        }

        /**
         * Like the plugin's CreateBackboneApplicationLinkRequest record.
         */
        public static class Request {

            private final String clientCredentials;

            public Request(
                    final String clientCredentials) {

                this.clientCredentials = clientCredentials;
            }
        }
    }

}
