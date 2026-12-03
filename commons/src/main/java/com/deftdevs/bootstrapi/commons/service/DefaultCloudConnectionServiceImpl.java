package com.deftdevs.bootstrapi.commons.service;

import com.atlassian.applinks.api.ApplicationLink;
import com.atlassian.applinks.internal.rest.uniconn.exception.CannotDisableBackboneException;
import com.atlassian.applinks.spi.link.MutatingApplicationLinkService;
import com.atlassian.oauth2.client.api.storage.config.ClientConfigStorageService;
import com.atlassian.plugin.Plugin;
import com.atlassian.plugin.PluginAccessor;
import com.atlassian.plugin.module.ContainerManagedPlugin;
import com.atlassian.sal.api.features.DarkFeatureManager;
import com.atlassian.sal.api.user.UserManager;
import com.deftdevs.bootstrapi.commons.exception.web.BadRequestException;
import com.deftdevs.bootstrapi.commons.exception.web.InternalServerErrorException;
import com.deftdevs.bootstrapi.commons.exception.web.NotFoundException;
import com.deftdevs.bootstrapi.commons.exception.web.ServiceUnavailableException;
import com.deftdevs.bootstrapi.commons.model.CloudConnectionModel;
import com.deftdevs.bootstrapi.commons.model.CloudConnectionModel.CloudConnectionStatus;
import com.deftdevs.bootstrapi.commons.service.api.CloudConnectionService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.commons.lang3.StringUtils;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

/**
 * Cloud connection service delegating to the applinks plugin.
 * <p>
 * The cloud connection is a so-called backbone application link of the applinks
 * plugin's unified connectivity ("uniconn") feature. Creating and disabling it
 * involves decoding and validating the client credentials, storing an OAuth 2.0
 * client configuration and revoking the connection in the cloud. All of this is
 * implemented by the plugin's {@code BackboneConnectionService}, which is neither
 * exported as an OSGi service nor located in an exported package. To behave
 * exactly like the administration UI, this service looks up the plugin's bean and
 * invokes it reflectively.
 * <p>
 * Deleting the connection removes it locally by default, without contacting the
 * cloud. Revoking it in the cloud must be requested explicitly, because an
 * instance copied from another one (e.g. a staging instance restored from
 * production data) shares its connections with the original instance.
 */
public class DefaultCloudConnectionServiceImpl implements CloudConnectionService {

    static final String APPLINKS_PLUGIN_KEY = "com.atlassian.applinks.applinks-plugin";
    static final String BACKBONE_CONNECTION_SERVICE_BEAN = "backboneConnectionService";
    static final String METHOD_GET_PRIMARY = "getPrimaryBackboneApplink";
    static final String METHOD_CREATE_OR_REPLACE = "createOrReplaceApplink";
    static final String METHOD_DISABLE = "disableBackboneConnection";
    static final String TUNNEL_SERVICE_FACTORY_BEAN = "uniconnTunnelServiceFactory";
    static final String METHOD_GET_TUNNEL_SERVICE = "get";
    static final String METHOD_TRY_DELETE_TUNNEL = "tryDeleteTunnel";

    // see applinks' ApplinksFeatures.UNICONN
    static final String UNICONN_FEATURE_KEY = "applinks.uniconn";

    // see applinks' UniconnApplinkProperties
    static final String PROPERTY_UNICONN = "uniconn";
    static final String PROPERTY_LINK_ID = "uniConnLinkId";
    static final String PROPERTY_ORG_ID = "uniConnOrgId";
    static final String PROPERTY_ORG_NAME = "uniConnOrgName";
    static final String PROPERTY_CONNECTION_STATUS = "uniConnConnectionStatus";
    static final String PROPERTY_CLOUD_PRODUCT_TYPE_ID = "uniconnCloudProductTypeId";
    static final String PROPERTY_CLOUD_PRODUCT_CONNECTION_ID = "uniconnCloudProductConnectionId";

    // see applinks' CloudProductConnectionApplicationLinkService
    static final String CLOUD_PRODUCT_TYPE_SECURE_TUNNEL = "secure.tunnel";

    private static final String NOT_FOUND_MESSAGE = "No cloud connection is configured";

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private final ClientConfigStorageService clientConfigStorageService;

    private final MutatingApplicationLinkService mutatingApplicationLinkService;

    private final PluginAccessor pluginAccessor;

    private final DarkFeatureManager darkFeatureManager;

    private final UserManager userManager;

    public DefaultCloudConnectionServiceImpl(
            final ClientConfigStorageService clientConfigStorageService,
            final MutatingApplicationLinkService mutatingApplicationLinkService,
            final PluginAccessor pluginAccessor,
            final DarkFeatureManager darkFeatureManager,
            final UserManager userManager) {

        this.clientConfigStorageService = clientConfigStorageService;
        this.mutatingApplicationLinkService = mutatingApplicationLinkService;
        this.pluginAccessor = pluginAccessor;
        this.darkFeatureManager = darkFeatureManager;
        this.userManager = userManager;
    }

    @Override
    public CloudConnectionModel getCloudConnection() {
        validateFeatureEnabled();

        final ApplicationLink backboneApplicationLink = getBackboneApplicationLink();
        if (backboneApplicationLink == null) {
            throw new NotFoundException(NOT_FOUND_MESSAGE);
        }

        return toCloudConnectionModel(backboneApplicationLink);
    }

    @Override
    public CloudConnectionModel setCloudConnection(
            final CloudConnectionModel cloudConnectionModel) {

        validateFeatureEnabled();

        if (Boolean.TRUE.equals(cloudConnectionModel.getDelete())) {
            // the declarative counterpart of deleting it locally, without a
            // connection there is nothing to delete
            deleteCloudConnectionLocally();
            return null;
        }

        final String credentials = cloudConnectionModel.getCredentials();
        if (StringUtils.isBlank(credentials)) {
            throw new BadRequestException("The client credentials of the cloud connection must be provided");
        }

        // the plugin always replaces the connection (and its OAuth 2.0 client),
        // so re-applying unchanged credentials must not reach it
        final ApplicationLink existingBackboneApplicationLink = getBackboneApplicationLink();
        if (existingBackboneApplicationLink != null && isSameConnection(existingBackboneApplicationLink, credentials)) {
            return toCloudConnectionModel(existingBackboneApplicationLink);
        }

        final Object result = invokeBackboneConnectionService(METHOD_CREATE_OR_REPLACE, credentials);

        return toCloudConnectionModel((ApplicationLink) result);
    }

    @Override
    public void deleteCloudConnection(
            final boolean revoke) {

        validateFeatureEnabled();

        if (revoke) {
            revokeCloudConnection();
        } else if (!deleteCloudConnectionLocally()) {
            throw new NotFoundException(NOT_FOUND_MESSAGE);
        }
    }

    private void revokeCloudConnection() {
        if (getBackboneApplicationLink() == null) {
            throw new NotFoundException(NOT_FOUND_MESSAGE);
        }

        invokeBackboneConnectionService(METHOD_DISABLE, null);
    }

    /**
     * Deletes the application links of the connection and of the cloud product
     * connections, and the tunnels of the latter, without contacting the cloud.
     * Unlike the plugin's own deletions, this neither disables nor deletes any of
     * the remote counterparts. They may still be in use by the instance this one
     * was copied from.
     * <p>
     * The connection is deleted first. Its application link holds the OAuth 2.0
     * client that the plugin uses to authenticate against the cloud. If a cloud
     * product connection was deleted while the connection still existed, the
     * plugin's periodic job could find the connection in the cloud without a
     * local application link and delete it in the cloud as an orphan.
     *
     * @return whether anything was deleted
     */
    private boolean deleteCloudConnectionLocally() {
        final List<ApplicationLink> uniconnApplicationLinks = StreamSupport
                .stream(mutatingApplicationLinkService.getApplicationLinks().spliterator(), false)
                .filter(DefaultCloudConnectionServiceImpl::isUniconnApplicationLink)
                // links without a connection ID (the connection) are sorted first
                .sorted(Comparator.comparing(applicationLink -> getCloudProductConnectionId(applicationLink) != null))
                .collect(Collectors.toList());

        if (uniconnApplicationLinks.isEmpty()) {
            return false;
        }

        // looked up before anything is deleted, so that an incompatible plugin
        // version cannot leave a tunnel behind without its application link
        final Object tunnelService = uniconnApplicationLinks.stream().anyMatch(DefaultCloudConnectionServiceImpl::isSecureTunnelApplicationLink)
                ? getTunnelService()
                : null;

        for (ApplicationLink applicationLink : uniconnApplicationLinks) {
            mutatingApplicationLinkService.deleteApplicationLink(applicationLink);

            // like in the plugin, the tunnel is deleted after its application link,
            // and the plugin only logs a failure to delete it
            if (tunnelService != null && isSecureTunnelApplicationLink(applicationLink)) {
                invokeMethod(tunnelService, METHOD_TRY_DELETE_TUNNEL, getCloudProductConnectionId(applicationLink), applicationLink);
            }
        }

        return true;
    }

    /**
     * Gets the plugin's tunnel service, which deletes the tunnel of the Secure
     * Tunnel Client plugin, or null if that plugin is not installed or enabled.
     */
    private Object getTunnelService() {
        final Object tunnelServiceFactory = getApplinksBean(TUNNEL_SERVICE_FACTORY_BEAN);
        final Object tunnelServiceOptional = invokeMethod(tunnelServiceFactory, METHOD_GET_TUNNEL_SERVICE);

        if (!(tunnelServiceOptional instanceof Optional)) {
            throw new ServiceUnavailableException(String.format(
                    "The installed applinks plugin does not support configuring the cloud connection (method '%s' not supported)",
                    METHOD_GET_TUNNEL_SERVICE));
        }

        final Object tunnelService = ((Optional<?>) tunnelServiceOptional).orElse(null);

        // fails before anything is deleted if the tunnel cannot be deleted later
        if (tunnelService != null) {
            findMethod(tunnelService, METHOD_TRY_DELETE_TUNNEL, 2);
        }

        return tunnelService;
    }

    // the backbone application type is exported by applinks for internal access only,
    // so it cannot be used to look up the link with the application link service
    private ApplicationLink getBackboneApplicationLink() {
        return (ApplicationLink) invokeBackboneConnectionService(METHOD_GET_PRIMARY, null);
    }

    /**
     * Mirrors the conditions under which the applinks plugin serves its own
     * cloud connection endpoints. The remote user is also required by the plugin
     * when creating the connection. Without one, it would fail only after having
     * deleted the existing connection.
     */
    private void validateFeatureEnabled() {
        if (userManager.getRemoteUserKey() == null) {
            throw new BadRequestException("The cloud connection can only be configured by an authenticated user");
        }

        if (!darkFeatureManager.isFeatureEnabledForCurrentUser(UNICONN_FEATURE_KEY)) {
            throw new BadRequestException(String.format(
                    "Cloud connections are disabled (dark feature '%s')", UNICONN_FEATURE_KEY));
        }
    }

    /**
     * Checks whether the given credentials are the ones the existing connection
     * was created with: same cloud link, same organization and same OAuth 2.0
     * client. A connection that was disabled or has expired is never the same,
     * so that applying its credentials again recreates it.
     */
    boolean isSameConnection(
            final ApplicationLink backboneApplicationLink,
            final String credentials) {

        final CloudConnectionStatus status = getStatus(backboneApplicationLink);
        if (status == CloudConnectionStatus.DISCONNECTED || status == CloudConnectionStatus.EXPIRED) {
            return false;
        }

        final JsonNode decodedCredentials;
        try {
            final byte[] decoded = Base64.getDecoder().decode(credentials.trim());
            decodedCredentials = OBJECT_MAPPER.readTree(new String(decoded, StandardCharsets.UTF_8));
        } catch (Exception e) {
            // invalid credentials are reported by the plugin
            return false;
        }

        if (decodedCredentials == null
                || !decodedCredentials.path("linkId").asText("").equals(getStringProperty(backboneApplicationLink, PROPERTY_LINK_ID))
                || !decodedCredentials.path("orgId").asText("").equals(getStringProperty(backboneApplicationLink, PROPERTY_ORG_ID))) {
            return false;
        }

        final String clientConfigurationId = backboneApplicationLink.getClientCredentialsClientConfigurationId();
        if (StringUtils.isBlank(clientConfigurationId)) {
            return false;
        }

        final JsonNode oAuth2Credentials = decodedCredentials.path("oAuth2Credentials");
        final String clientId = oAuth2Credentials.path("clientId").asText("");
        final String clientSecret = oAuth2Credentials.path("clientSecret").asText("");

        return clientConfigStorageService.getById(clientConfigurationId)
                .map(clientConfiguration -> clientId.equals(clientConfiguration.getClientId())
                        && clientSecret.equals(clientConfiguration.getClientSecret()))
                .orElse(false);
    }

    /**
     * Invokes the public method with the given name of the plugin's
     * BackboneConnectionService. A method taking one parameter receives the
     * given argument wrapped into its parameter type, which is a request type
     * with a single String constructor ({@code CreateBackboneApplicationLinkRequest}).
     * The request type is not referenced at compile time because it is a Java
     * record, which cannot be compiled against with the release this project
     * targets.
     */
    private Object invokeBackboneConnectionService(
            final String methodName,
            final String argument) {

        final Object backboneConnectionService = getApplinksBean(BACKBONE_CONNECTION_SERVICE_BEAN);

        if (argument == null) {
            return invokeMethod(backboneConnectionService, methodName);
        }

        final Method method = findMethod(backboneConnectionService, methodName, 1);

        final Object request;
        try {
            request = method.getParameterTypes()[0].getConstructor(String.class).newInstance(argument);
        } catch (ReflectiveOperationException e) {
            throw new ServiceUnavailableException(String.format(
                    "The installed applinks plugin does not support configuring the cloud connection (parameter of method '%s' not supported)", methodName));
        }

        return invokeMethod(backboneConnectionService, method, request);
    }

    private static Object invokeMethod(
            final Object target,
            final String methodName,
            final Object... arguments) {

        return invokeMethod(target, findMethod(target, methodName, arguments.length), arguments);
    }

    private static Object invokeMethod(
            final Object target,
            final Method method,
            final Object... arguments) {

        try {
            return method.invoke(target, arguments);
        } catch (InvocationTargetException e) {
            throw toWebException(e.getCause());
        } catch (IllegalAccessException | IllegalArgumentException e) {
            throw new InternalServerErrorException(e);
        }
    }

    private static Method findMethod(
            final Object target,
            final String methodName,
            final int parameterCount) {

        for (Method candidate : target.getClass().getMethods()) {
            if (candidate.getName().equals(methodName) && candidate.getParameterCount() == parameterCount) {
                return candidate;
            }
        }

        throw new ServiceUnavailableException(String.format(
                "The installed applinks plugin does not support configuring the cloud connection (method '%s' not found)", methodName));
    }

    private Object getApplinksBean(
            final String beanName) {

        final Plugin plugin = pluginAccessor.getEnabledPlugin(APPLINKS_PLUGIN_KEY);
        if (!(plugin instanceof ContainerManagedPlugin)) {
            throw new ServiceUnavailableException(String.format(
                    "The applinks plugin '%s' is not enabled", APPLINKS_PLUGIN_KEY));
        }

        final Object bean;
        try {
            bean = ((ContainerManagedPlugin) plugin).getContainerAccessor().getBean(beanName);
        } catch (RuntimeException e) {
            throw new ServiceUnavailableException(String.format(
                    "The installed applinks plugin does not support configuring the cloud connection (%s)", e.getMessage()));
        }

        if (bean == null) {
            throw new ServiceUnavailableException(String.format(
                    "The installed applinks plugin does not support configuring the cloud connection (bean '%s' not found)",
                    beanName));
        }

        return bean;
    }

    private static RuntimeException toWebException(
            final Throwable cause) {

        if (cause instanceof CannotDisableBackboneException) {
            return new BadRequestException("The cloud connection cannot be revoked while"
                    + " cloud product connections depend on it");
        }

        // the plugin reports invalid credentials, a mismatching base URL or
        // organization and failed creations with localized messages
        if (cause != null && StringUtils.isNotBlank(cause.getMessage())) {
            return new BadRequestException(cause.getMessage());
        }

        return new InternalServerErrorException(cause);
    }

    private static CloudConnectionModel toCloudConnectionModel(
            final ApplicationLink backboneApplicationLink) {

        return CloudConnectionModel.builder()
                .name(backboneApplicationLink.getName())
                .organizationId(getStringProperty(backboneApplicationLink, PROPERTY_ORG_ID))
                .organizationName(getStringProperty(backboneApplicationLink, PROPERTY_ORG_NAME))
                .status(getStatus(backboneApplicationLink))
                .build();
    }

    // like the plugin, a missing or unknown status is treated as CREATED
    private static CloudConnectionStatus getStatus(
            final ApplicationLink backboneApplicationLink) {

        final String status = getStringProperty(backboneApplicationLink, PROPERTY_CONNECTION_STATUS);

        try {
            return StringUtils.isBlank(status) ? CloudConnectionStatus.CREATED : CloudConnectionStatus.valueOf(status);
        } catch (IllegalArgumentException e) {
            return CloudConnectionStatus.CREATED;
        }
    }

    // see applinks' UniconnApplinkUtils
    private static boolean isUniconnApplicationLink(
            final ApplicationLink applicationLink) {

        return Boolean.parseBoolean(getStringProperty(applicationLink, PROPERTY_UNICONN));
    }

    private static boolean isSecureTunnelApplicationLink(
            final ApplicationLink applicationLink) {

        return CLOUD_PRODUCT_TYPE_SECURE_TUNNEL.equals(getStringProperty(applicationLink, PROPERTY_CLOUD_PRODUCT_TYPE_ID));
    }

    private static String getCloudProductConnectionId(
            final ApplicationLink applicationLink) {

        return StringUtils.trimToNull(getStringProperty(applicationLink, PROPERTY_CLOUD_PRODUCT_CONNECTION_ID));
    }

    private static String getStringProperty(
            final ApplicationLink applicationLink,
            final String key) {

        final Object value = applicationLink.getProperty(key);
        return value != null ? value.toString() : null;
    }

}
