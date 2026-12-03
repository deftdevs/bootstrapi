package com.deftdevs.bootstrapi.crowd.service;

import com.atlassian.crowd.embedded.api.Directory;
import com.atlassian.crowd.embedded.api.DirectoryType;
import com.atlassian.crowd.exception.ApplicationAlreadyExistsException;
import com.atlassian.crowd.exception.ApplicationNotFoundException;
import com.atlassian.crowd.exception.DirectoryNotFoundException;
import com.atlassian.crowd.exception.InvalidCredentialException;
import com.atlassian.crowd.manager.application.ApplicationManager;
import com.atlassian.crowd.manager.application.ApplicationManagerException;
import com.atlassian.crowd.manager.application.DefaultGroupMembershipService;
import com.atlassian.crowd.manager.directory.DirectoryManager;
import com.atlassian.crowd.model.application.Application;
import com.atlassian.crowd.model.application.ImmutableApplication;
import com.atlassian.crowd.model.directory.ImmutableDirectory;
import com.deftdevs.bootstrapi.commons.exception.web.BadRequestException;
import com.deftdevs.bootstrapi.commons.exception.web.InternalServerErrorException;
import com.deftdevs.bootstrapi.commons.exception.web.NotFoundException;
import com.deftdevs.bootstrapi.crowd.model.ApplicationModel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static com.deftdevs.bootstrapi.crowd.model.ApplicationModel.EXAMPLE_1;
import static com.deftdevs.bootstrapi.crowd.model.ApplicationModel.EXAMPLE_2;
import static com.deftdevs.bootstrapi.crowd.model.util.ApplicationModelUtil.toApplication;
import static com.deftdevs.bootstrapi.crowd.model.util.ApplicationModelUtil.toStringCollection;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.anyLong;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
public class ApplicationsServiceTest {

    @Mock
    private ApplicationManager applicationManager;

    @Mock
    private DefaultGroupMembershipService defaultGroupMembershipService;

    @Mock
    private DirectoryManager directoryManager;

    private ApplicationsServiceImpl applicationsService;

    @BeforeEach
    public void setup() throws DirectoryNotFoundException {
        for (Directory directory : getDirectories()) {
            lenient().doReturn(directory).when(directoryManager).findDirectoryByName(directory.getName());
        }

        applicationsService = new ApplicationsServiceImpl(applicationManager, defaultGroupMembershipService, directoryManager);
    }

    @Test
    public void testGetApplication() throws ApplicationNotFoundException {
        Application application = toApplication(EXAMPLE_1);
        doReturn(application).when(applicationManager).findById(anyLong());

        ApplicationModel resultingApplicationModel = applicationsService.getApplication(1L);
        assertEquals(EXAMPLE_1.getName(), resultingApplicationModel.getName());
        assertEquals(EXAMPLE_1.getDescription(), resultingApplicationModel.getDescription());
        assertEquals(EXAMPLE_1.getActive(), resultingApplicationModel.getActive());
        assertEquals(EXAMPLE_1.getType(), resultingApplicationModel.getType());
        assertEquals(EXAMPLE_1.getRemoteAddresses(), resultingApplicationModel.getRemoteAddresses());
    }

    @Test
    public void testGetApplications() {
        final Application application = toApplication(EXAMPLE_1);
        final List<Application> applications = Collections.singletonList(application);
        doReturn(applications).when(applicationManager).findAll();

        final Map<String, ApplicationModel> applicationModels = applicationsService.getApplications();
        assertNotNull(applicationModels);
        assertEquals(1, applicationModels.size());

        final ApplicationModel resultApplicationModel = applicationModels.values().iterator().next();
        assertEquals(EXAMPLE_1.getName(), resultApplicationModel.getName());
        assertEquals(EXAMPLE_1.getDescription(), resultApplicationModel.getDescription());
        assertEquals(EXAMPLE_1.getActive(), resultApplicationModel.getActive());
        assertEquals(EXAMPLE_1.getType(), resultApplicationModel.getType());
        assertEquals(EXAMPLE_1.getRemoteAddresses(), resultApplicationModel.getRemoteAddresses());
    }

    @Test
    public void testAddApplication() throws InvalidCredentialException, ApplicationAlreadyExistsException, ApplicationNotFoundException {
        Application application = toApplication(EXAMPLE_1);
        doReturn(application).when(applicationManager).findById(application.getId());
        doReturn(application).when(applicationManager).add(application);

        ApplicationModel resultApplicationModel = applicationsService.addApplication(EXAMPLE_1);
        assertEquals(EXAMPLE_1.getActive(), resultApplicationModel.getActive());
        assertEquals(EXAMPLE_1.getName(), resultApplicationModel.getName());
        assertEquals(EXAMPLE_1.getDescription(), resultApplicationModel.getDescription());
        assertEquals(EXAMPLE_1.getType(), resultApplicationModel.getType());
        assertEquals(EXAMPLE_1.getRemoteAddresses(), resultApplicationModel.getRemoteAddresses());
    }

    @Test
    public void testAddApplicationEnsurePersistenceCalls() throws InvalidCredentialException, ApplicationAlreadyExistsException, ApplicationNotFoundException {
        final ApplicationModel applicationModel = EXAMPLE_1;
        final Application applicationWithDirectoryMappings = ImmutableApplication.builder(toApplication(applicationModel))
                .setApplicationDirectoryMappings(applicationsService.toApplicationDirectoryMappings(applicationModel.getDirectoryMappings()))
                .build();
        doReturn(applicationWithDirectoryMappings).when(applicationManager).add(any(Application.class));
        doReturn(applicationWithDirectoryMappings).when(applicationManager).findById(applicationWithDirectoryMappings.getId());

        final ApplicationsServiceImpl spy = spy(applicationsService);
        spy.addApplication(applicationModel);
        verify(spy).persistApplicationDirectoryMappings(any(), any());
        verify(spy).persistApplicationModelAuthenticationGroups(any(), any());
        verify(spy).persistApplicationModelAutoAssignmentGroups(any(), any());
    }

    @Test
    public void testAddApplicationWithoutPasswordGeneratesRandomPassword() throws InvalidCredentialException, ApplicationAlreadyExistsException, ApplicationNotFoundException {
        final ApplicationModel applicationModel = ApplicationModel.builder()
                .name("No Password")
                .type(ApplicationModel.ApplicationType.GENERIC)
                .build();
        final Application application = ImmutableApplication.builder(toApplication(applicationModel)).setId(200L).build();
        doReturn(application).when(applicationManager).add(any(Application.class));
        doReturn(application).when(applicationManager).findById(application.getId());

        final ArgumentCaptor<Application> applicationCaptor = ArgumentCaptor.forClass(Application.class);
        applicationsService.addApplication(applicationModel);
        verify(applicationManager).add(applicationCaptor.capture());
        final Application addedApplication = applicationCaptor.getValue();

        assertNotNull(addedApplication.getCredential());
        assertNotNull(addedApplication.getCredential().getCredential());
        assertFalse(addedApplication.getCredential().getCredential().isEmpty());
        assertFalse(addedApplication.getCredential().isEncryptedCredential());
        assertEquals(applicationModel.getName(), addedApplication.getName());
    }

    @Test
    public void testAddApplicationWithPasswordKeepsPassword() throws InvalidCredentialException, ApplicationAlreadyExistsException, ApplicationNotFoundException {
        final Application application = toApplication(EXAMPLE_1);
        doReturn(application).when(applicationManager).add(any(Application.class));
        doReturn(application).when(applicationManager).findById(application.getId());

        final ArgumentCaptor<Application> applicationCaptor = ArgumentCaptor.forClass(Application.class);
        applicationsService.addApplication(EXAMPLE_1);
        verify(applicationManager).add(applicationCaptor.capture());

        assertEquals(EXAMPLE_1.getPassword(), applicationCaptor.getValue().getCredential().getCredential());
    }

    @Test
    public void testSetApplicationAllAttributes() throws ApplicationNotFoundException, ApplicationManagerException {
        final Application application1 = toApplication(EXAMPLE_1);
        final ApplicationModel requestApplicationModel = ApplicationModel.builder()
                .id(application1.getId())
                .name("Changed Name")
                .description("Changed Description")
                .active(false)
                .password("password1")
                .remoteAddresses(Collections.singletonList("127.0.0.5"))
                .build();
        final Application application2 = toApplication(requestApplicationModel);

        doReturn(application1).when(applicationManager).findById(anyLong());
        doReturn(application2).when(applicationManager).update(any(Application.class));

        final ArgumentCaptor<Application> applicationCaptor = ArgumentCaptor.forClass(Application.class);
        applicationsService.setApplication(EXAMPLE_1.getId(), requestApplicationModel);
        verify(applicationManager).update(applicationCaptor.capture());
        verify(applicationManager).updateCredential(any(), any());
        final Application updatedApplication = applicationCaptor.getValue();

        assertNotNull(updatedApplication);
        assertEquals(requestApplicationModel.getName(), updatedApplication.getName());
        assertEquals(requestApplicationModel.getDescription(), updatedApplication.getDescription());
        assertEquals(requestApplicationModel.getActive(), updatedApplication.isActive());
        // it's not possible to change the application type
        assertEquals(requestApplicationModel.getRemoteAddresses() , toStringCollection(updatedApplication.getRemoteAddresses()));
    }

    @Test
    public void testSetApplicationNoAttributes() throws ApplicationNotFoundException, ApplicationManagerException {
        Application application = toApplication(EXAMPLE_1);
        doReturn(application).when(applicationManager).findById(anyLong());
        doReturn(application).when(applicationManager).update(any(Application.class));
        ApplicationModel requestApplicationModel = ApplicationModel.builder().build();

        final ArgumentCaptor<Application> applicationCaptor = ArgumentCaptor.forClass(Application.class);
        applicationsService.setApplication(100, requestApplicationModel);
        verify(applicationManager).update(applicationCaptor.capture());
        final Application updatedApplication = applicationCaptor.getValue();

        assertNotNull(updatedApplication);
        assertEquals(application.getName(), updatedApplication.getName());
        assertEquals(application.getDescription(), updatedApplication.getDescription());
        assertEquals(application.isActive(), updatedApplication.isActive());
        assertEquals(application.getType(), updatedApplication.getType());
        assertEquals(application.getRemoteAddresses() , updatedApplication.getRemoteAddresses());
    }

    @Test
    public void testSetApplicationEnsurePersistenceCalls() throws ApplicationNotFoundException, ApplicationManagerException {
        final ApplicationModel applicationModel = EXAMPLE_1;
        final Application applicationWithDirectoryMappings = ImmutableApplication.builder(toApplication(applicationModel))
                .setApplicationDirectoryMappings(applicationsService.toApplicationDirectoryMappings(applicationModel.getDirectoryMappings()))
                .build();
        doReturn(applicationWithDirectoryMappings).when(applicationManager).findById(applicationWithDirectoryMappings.getId());
        doReturn(applicationWithDirectoryMappings).when(applicationManager).update(any(Application.class));

        final ApplicationsServiceImpl spy = spy(applicationsService);
        spy.setApplication(applicationModel.getId(), applicationModel);
        verify(spy).persistApplicationDirectoryMappings(any(), any());
        verify(spy).persistApplicationModelAuthenticationGroups(any(), any());
        verify(spy).persistApplicationModelAutoAssignmentGroups(any(), any());
    }

    @Test
    public void testSetApplicationsNullModelMissingApplicationSkipsEntry() throws ApplicationNotFoundException {
        doThrow(new ApplicationNotFoundException("")).when(applicationManager).findByName("missing-app");
        final Map<String, ApplicationModel> applicationModels = Collections.singletonMap("missing-app", null);
        assertTrue(applicationsService.setApplications(applicationModels).isEmpty());
    }

    @Test
    public void testSetApplicationsNullModelExistingApplicationReturnedAsIs() throws ApplicationNotFoundException {
        final Application application = toApplication(EXAMPLE_1);
        doReturn(application).when(applicationManager).findByName(EXAMPLE_1.getName());
        doReturn(application).when(applicationManager).findById(application.getId());

        final Map<String, ApplicationModel> applicationModels = Collections.singletonMap(EXAMPLE_1.getName(), null);
        final Map<String, ApplicationModel> result = applicationsService.setApplications(applicationModels);
        assertEquals(applicationModels.size(), result.size());
        assertEquals(EXAMPLE_1.getName(), result.get(EXAMPLE_1.getName()).getName());
    }

    @Test
    public void testSetApplicationsDeleteExistingApplication() throws Exception {
        final Application application = toApplication(EXAMPLE_1);
        doReturn(application).when(applicationManager).findByName(EXAMPLE_1.getName());
        doReturn(application).when(applicationManager).findById(application.getId());

        final Map<String, ApplicationModel> applicationModels = Collections.singletonMap(
                EXAMPLE_1.getName(), ApplicationModel.builder().delete(true).build());

        assertTrue(applicationsService.setApplications(applicationModels).isEmpty());
        verify(applicationManager).remove(application);
    }

    @Test
    public void testSetApplicationsDeleteMissingApplicationSkipsEntry() throws Exception {
        doThrow(new ApplicationNotFoundException("")).when(applicationManager).findByName("missing-app");

        final Map<String, ApplicationModel> applicationModels = Collections.singletonMap(
                "missing-app", ApplicationModel.builder().delete(true).build());

        assertTrue(applicationsService.setApplications(applicationModels).isEmpty());
        verify(applicationManager, never()).remove(any());
    }

    @Test
    public void testSetApplicationsNullNameUsesMapKey() throws ApplicationNotFoundException {
        final String mapKey = EXAMPLE_2.getName();
        final ApplicationModel modelWithoutName = ApplicationModel.builder()
                .type(EXAMPLE_2.getType())
                .build();
        final Map<String, ApplicationModel> applicationModels = Collections.singletonMap(mapKey, modelWithoutName);
        doThrow(new ApplicationNotFoundException("")).when(applicationManager).findByName(mapKey);

        final ApplicationsServiceImpl spy = spy(applicationsService);
        doReturn(EXAMPLE_2).when(spy).addApplication(modelWithoutName);

        spy.setApplications(applicationModels);
        assertEquals(mapKey, modelWithoutName.getName());
        verify(spy).addApplication(modelWithoutName);
    }

    @Test
    public void testSetApplications() throws ApplicationNotFoundException {
        final Application applicationExample1 = ImmutableApplication.builder(toApplication(EXAMPLE_1))
                .setId(EXAMPLE_1.getId())
                .build();
        final Map<String, ApplicationModel> applicationModels = Stream.of(EXAMPLE_1, EXAMPLE_2)
                .collect(Collectors.toMap(ApplicationModel::getName, Function.identity()));
        doReturn(applicationExample1).when(applicationManager).findByName(EXAMPLE_1.getName());
        doThrow(new ApplicationNotFoundException("")).when(applicationManager).findByName(EXAMPLE_2.getName());

        final ApplicationsServiceImpl spy = spy(applicationsService);
        doReturn(EXAMPLE_1).when(spy).setApplication(EXAMPLE_1.getId(), EXAMPLE_1);
        doReturn(EXAMPLE_2).when(spy).addApplication(EXAMPLE_2);

        final Map<String, ApplicationModel> responseApplicationModels = spy.setApplications(applicationModels);
        verify(spy).setApplication(EXAMPLE_1.getId(), EXAMPLE_1);
        verify(spy).addApplication(EXAMPLE_2);
        assertEquals(applicationModels.size(), responseApplicationModels.size());
    }

    @Test
    public void testDeleteApplication() throws ApplicationNotFoundException, ApplicationManagerException {
        Application application = toApplication(EXAMPLE_1);

        doReturn(application).when(applicationManager).findById(anyLong());
        applicationsService.deleteApplication(1);

        verify(applicationManager).remove(application);
    }

    @Test
    public void testDeleteApplications() throws ApplicationNotFoundException {
        Application application1 = ImmutableApplication.builder(toApplication(EXAMPLE_1))
                .setId(1L)
                .build();

        Application application2 = ImmutableApplication.builder(toApplication(EXAMPLE_2))
                .setId(2L)
                .build();

        ArrayList<Application> arrayList = new ArrayList<>();
        arrayList.add(application1);
        arrayList.add(application2);

        doReturn(arrayList).when(applicationManager).findAll();
        doReturn(application1).when(applicationManager).findById(1);
        doReturn(application2).when(applicationManager).findById(2);

        ApplicationsServiceImpl spy = spy(applicationsService);
        spy.deleteApplications(true);

        verify(spy).deleteApplication(application1.getId());
        verify(spy).deleteApplication(application2.getId());
    }

    // exception test cases to feed Sonarqube

    @Test
    public void testDeleteApplicationsForceFalse() {
        assertThrows(BadRequestException.class, () -> {
            applicationsService.deleteApplications(false);
        });
    }

    @Test
    public void testDeleteApplicationBadRequestException() throws ApplicationNotFoundException {
        doThrow(new ApplicationNotFoundException("any")).when(applicationManager).findById(anyLong());

        assertThrows(NotFoundException.class, () -> {
            applicationsService.deleteApplication(1);
        });
    }

    @Test
    public void testDeleteApplicationInternalServerErrorException() throws ApplicationManagerException {
        doThrow(new ApplicationManagerException()).when(applicationManager).remove(any());

        assertThrows(InternalServerErrorException.class, () -> {
            applicationsService.deleteApplication(1);
        });
    }

    @Test
    public void testSetModelApplicationNotFoundException() throws ApplicationNotFoundException {
        doThrow(new ApplicationNotFoundException("app")).when(applicationManager).findById(anyLong());

        assertThrows(NotFoundException.class, () -> {
            applicationsService.setApplication(1, EXAMPLE_1);
        });
    }

    @Test
    public void testSetModelApplicationManagerException() throws ApplicationNotFoundException, ApplicationManagerException {
        doReturn(toApplication(EXAMPLE_1)).when(applicationManager).findById(anyLong());
        doThrow(new ApplicationManagerException("x")).when(applicationManager).update(any(Application.class));

        assertThrows(InternalServerErrorException.class, () -> {
            applicationsService.setApplication(EXAMPLE_1.getId(), EXAMPLE_1);
        });
    }

    @Test
    public void testAddApplicationCredentialsException() throws ApplicationAlreadyExistsException, InvalidCredentialException {
        doThrow(new InvalidCredentialException()).when(applicationManager).add(any(Application.class));

        assertThrows(BadRequestException.class, () -> {
            applicationsService.addApplication(EXAMPLE_1);
        });
    }

    @Test
    public void testGetApplicationException() throws ApplicationNotFoundException {
        doThrow(new ApplicationNotFoundException("")).when(applicationManager).findById(anyLong());

        assertThrows(NotFoundException.class, () -> {
            applicationsService.getApplication(1L);
        });
    }

    private static List<Directory> getDirectories() {
        final Directory directory = ImmutableDirectory
                .builder("directory", DirectoryType.INTERNAL, "internal")
                .setId(1L)
                .build();

        return Collections.singletonList(directory);
    }

}
