# AbstractDirectoryModel
## Properties

| Name | Type | Description | Notes |
|------------ | ------------- | ------------- | -------------|
| **id** | **Long** |  | [optional] [default to null] |
| **name** | **String** |  | [optional] [default to null] |
| **description** | **String** |  | [optional] [default to null] |
| **active** | **Boolean** |  | [optional] [default to null] |
| **createdDate** | **Date** |  | [optional] [default to null] |
| **updatedDate** | **Date** |  | [optional] [default to null] |
| **delete** | **Boolean** | Write-only. true deletes the directory with this name, all other fields except the type are ignored then. Deleting a directory that does not exist is a no-op. | [optional] [default to null] |
| **type** | **String** |  | [default to null] |
| **testConnection** | **Boolean** |  | [optional] [default to null] |
| **connector** | [**DirectoryDelegatingConnector**](DirectoryDelegatingConnector.md) |  | [optional] [default to null] |
| **configuration** | [**DirectoryDelegatingConfiguration**](DirectoryDelegatingConfiguration.md) |  | [optional] [default to null] |
| **permissions** | [**DirectoryLdapPermissions**](DirectoryLdapPermissions.md) |  | [optional] [default to null] |
| **credentialPolicy** | [**DirectoryInternalCredentialPolicy**](DirectoryInternalCredentialPolicy.md) |  | [optional] [default to null] |
| **advanced** | [**DirectoryInternalAdvanced**](DirectoryInternalAdvanced.md) |  | [optional] [default to null] |
| **groups** | [**Map**](GroupModel.md) |  | [optional] [default to null] |
| **users** | [**Map**](UserModel.md) |  | [optional] [default to null] |
| **server** | [**DirectoryLdapServer**](DirectoryLdapServer.md) |  | [optional] [default to null] |
| **schema** | [**DirectoryLdapSchema**](DirectoryLdapSchema.md) |  | [optional] [default to null] |

[[Back to Model list]](../README.md#documentation-for-models) [[Back to API list]](../README.md#documentation-for-api-endpoints) [[Back to README]](../README.md)

