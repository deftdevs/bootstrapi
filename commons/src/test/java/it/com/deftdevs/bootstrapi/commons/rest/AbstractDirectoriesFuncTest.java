package it.com.deftdevs.bootstrapi.commons.rest;

import com.deftdevs.bootstrapi.commons.constants.BootstrAPI;
import com.deftdevs.bootstrapi.commons.model.AbstractDirectoryModel;
import com.deftdevs.bootstrapi.commons.model.DirectoryCrowdModel;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import jakarta.ws.rs.HttpMethod;
import jakarta.ws.rs.core.Response;
import java.net.http.HttpResponse;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Applies a configuration with a Crowd directory twice through the _all
 * endpoint, like a configuration applied on every deployment. The first
 * apply adds the directory, the second one updates the existing directory.
 */
public abstract class AbstractDirectoriesFuncTest {

    private static final String ALL_PATH = "";

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    /**
     * @param directoryModels the directories to apply
     * @return the product's _all model with the given directories
     */
    protected abstract Object getAllModel(
            final Map<String, AbstractDirectoryModel> directoryModels);

    @Test
    void testSetCrowdDirectoryTwice() throws Exception {
        final DirectoryCrowdModel directoryModel = DirectoryCrowdModel.EXAMPLE_1;
        final Object allModel = getAllModel(Map.of(directoryModel.getName(), directoryModel));

        final HttpResponse<String> addResponse = HttpRequestHelper.builder(ALL_PATH)
                .request(HttpMethod.PUT, allModel);
        assertEquals(Response.Status.OK.getStatusCode(), addResponse.statusCode(), addResponse.body());

        final AbstractDirectoryModel addedDirectoryModel = OBJECT_MAPPER.convertValue(
                OBJECT_MAPPER.readTree(addResponse.body()).path(BootstrAPI.DIRECTORIES).path(directoryModel.getName()),
                AbstractDirectoryModel.class);

        try {
            final HttpResponse<String> updateResponse = HttpRequestHelper.builder(ALL_PATH)
                    .request(HttpMethod.PUT, allModel);
            assertEquals(Response.Status.OK.getStatusCode(), updateResponse.statusCode(), updateResponse.body());
        } finally {
            final HttpResponse<String> deleteResponse = HttpRequestHelper.builder(BootstrAPI.DIRECTORY + "/" + addedDirectoryModel.getId())
                    .request(HttpMethod.DELETE, null);
            assertEquals(Response.Status.NO_CONTENT.getStatusCode(), deleteResponse.statusCode(), deleteResponse.body());
        }
    }

}
