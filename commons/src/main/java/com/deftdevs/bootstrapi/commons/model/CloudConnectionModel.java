package com.deftdevs.bootstrapi.commons.model;

import com.deftdevs.bootstrapi.commons.constants.BootstrAPI;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlRootElement;

/**
 * Model for the cloud connection, the connection of a Data Center instance to
 * an Atlassian cloud organization that cloud product connections and
 * application tunnels are built on.
 * <p>
 * The connection is configured with the client credentials generated in
 * Atlassian Administration. The credentials are write-only and never
 * returned. All other fields are derived from them and are read-only.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@XmlRootElement(name = BootstrAPI.CLOUD_CONNECTION)
public class CloudConnectionModel {

    public enum CloudConnectionStatus {
        CREATED,
        CONNECTED,
        INTERRUPTED,
        EXPIRED,
        DISCONNECTED,
    }

    @XmlElement
    @ToString.Exclude
    private String credentials;

    @XmlElement
    private String name;

    @XmlElement
    private String organizationId;

    @XmlElement
    private String organizationName;

    @XmlElement
    private CloudConnectionStatus status;

    @XmlElement
    @Schema(description = "Write-only. true deletes the cloud connection, its cloud product connections " +
            "and their tunnels in this instance only, without contacting the cloud, " +
            "all other fields are ignored then. Deleting a connection that does not exist is a no-op.")
    private Boolean delete;

    // Example instances for documentation and tests

    public static final CloudConnectionModel EXAMPLE_1 = CloudConnectionModel.builder()
            .name("Example Connection")
            .organizationId("a1b2c3d4-e5f6-a7b8-c9d0-e1f2a3b4c5d6")
            .organizationName("Example Organization")
            .status(CloudConnectionStatus.CONNECTED)
            .build();

}
