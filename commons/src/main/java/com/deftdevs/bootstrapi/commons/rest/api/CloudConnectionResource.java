package com.deftdevs.bootstrapi.commons.rest.api;

import com.deftdevs.bootstrapi.commons.constants.BootstrAPI;
import com.deftdevs.bootstrapi.commons.model.CloudConnectionModel;
import com.deftdevs.bootstrapi.commons.model.ErrorCollection;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;

import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;

public interface CloudConnectionResource {

    @GET
    @Produces({MediaType.APPLICATION_JSON, BootstrAPI.MEDIA_TYPE_YAML, BootstrAPI.MEDIA_TYPE_YAML_LEGACY, BootstrAPI.MEDIA_TYPE_YAML_TEXT})
    @Operation(
            tags = { BootstrAPI.CLOUD },
            summary = "Get the cloud connection",
            description = "The client credentials are never returned.",
            responses = {
                    @ApiResponse(
                            responseCode = "200", content = @Content(schema = @Schema(implementation = CloudConnectionModel.class)),
                            description = "Returns the cloud connection."
                    ),
                    @ApiResponse(
                            responseCode = "default", content = @Content(schema = @Schema(implementation = ErrorCollection.class)),
                            description = "Returns a list of error messages."
                    ),
            }
    )
    CloudConnectionModel getCloudConnection();

    @PUT
    @Consumes({MediaType.APPLICATION_JSON, BootstrAPI.MEDIA_TYPE_YAML, BootstrAPI.MEDIA_TYPE_YAML_LEGACY, BootstrAPI.MEDIA_TYPE_YAML_TEXT})
    @Produces({MediaType.APPLICATION_JSON, BootstrAPI.MEDIA_TYPE_YAML, BootstrAPI.MEDIA_TYPE_YAML_LEGACY, BootstrAPI.MEDIA_TYPE_YAML_TEXT})
    @Operation(
            tags = { BootstrAPI.CLOUD },
            summary = "Set the cloud connection",
            description = "Creates or replaces the cloud connection from the client credentials generated in"
                    + " Atlassian Administration. The credentials must have been generated for the base URL of"
                    + " this instance. Applying the credentials of the current connection again is a no-op.",
            responses = {
                    @ApiResponse(
                            responseCode = "200", content = @Content(schema = @Schema(implementation = CloudConnectionModel.class)),
                            description = "Returns the cloud connection."
                    ),
                    @ApiResponse(
                            responseCode = "default", content = @Content(schema = @Schema(implementation = ErrorCollection.class)),
                            description = "Returns a list of error messages."
                    ),
            }
    )
    CloudConnectionModel setCloudConnection(
            final CloudConnectionModel cloudConnectionModel);

    @DELETE
    @Operation(
            tags = { BootstrAPI.CLOUD },
            summary = "Delete the cloud connection",
            description = "Deletes the cloud connection, the cloud product connections and their tunnels in this"
                    + " instance only, without contacting the cloud. Use this for an instance copied from another one,"
                    + " e.g. a staging instance restored from production data, as both share the same connections."
                    + " NOTE: If the 'revoke' parameter is set to 'true', the connection is instead disabled and its"
                    + " credentials are revoked in the cloud, which fails while cloud product connections depend on it.",
            responses = {
                    @ApiResponse(
                            responseCode = "200",
                            description = "Returns an empty body."
                    ),
                    @ApiResponse(
                            responseCode = "default", content = @Content(schema = @Schema(implementation = ErrorCollection.class)),
                            description = "Returns a list of error messages."
                    ),
            }
    )
    void deleteCloudConnection(
            @QueryParam("revoke") final boolean revoke);

}
