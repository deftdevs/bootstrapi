package com.deftdevs.bootstrapi.commons.service.api;

import com.deftdevs.bootstrapi.commons.model.CloudConnectionModel;

public interface CloudConnectionService {

    /**
     * Gets the cloud connection.
     *
     * @return the cloud connection
     */
    CloudConnectionModel getCloudConnection();

    /**
     * Sets the cloud connection from the client credentials of the given model.
     * Applying the credentials of the current connection again is a no-op.
     * <p>
     * If the model is marked for deletion, the connection is deleted in this
     * instance only, like {@link #deleteCloudConnection(boolean)} without
     * revoking, and deleting a missing connection is a no-op.
     *
     * @param cloudConnectionModel the cloud connection to set or delete
     * @return the updated cloud connection, or null if it was deleted
     */
    CloudConnectionModel setCloudConnection(
            final CloudConnectionModel cloudConnectionModel);

    /**
     * Deletes the cloud connection.
     * <p>
     * Without revoking, the connection, the cloud product connections and their
     * tunnels are deleted in this instance only, without contacting the cloud.
     * This is the safe option for an instance that was copied from another one,
     * as both share the same connections in the cloud.
     * <p>
     * With revoking, the connection is disabled and its credentials are revoked
     * in the cloud, which fails while cloud product connections depend on it.
     *
     * @param revoke whether to revoke the connection in the cloud
     */
    void deleteCloudConnection(
            final boolean revoke);

}
