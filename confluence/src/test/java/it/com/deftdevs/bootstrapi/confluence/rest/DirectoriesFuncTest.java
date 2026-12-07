package it.com.deftdevs.bootstrapi.confluence.rest;

import com.deftdevs.bootstrapi.commons.model.AbstractDirectoryModel;
import com.deftdevs.bootstrapi.confluence.model._AllModel;
import it.com.deftdevs.bootstrapi.commons.rest.AbstractDirectoriesFuncTest;

import java.util.Map;

public class DirectoriesFuncTest extends AbstractDirectoriesFuncTest {

    @Override
    protected Object getAllModel(
            final Map<String, AbstractDirectoryModel> directoryModels) {

        return _AllModel.builder()
                .directories(directoryModels)
                .build();
    }

}
