# CloudApi

All URIs are relative to *https://CONFLUENCE_URL/rest/bootstrapi/1*

| Method | HTTP request | Description |
|------------- | ------------- | -------------|
| [**deleteCloudConnection**](CloudApi.md#deleteCloudConnection) | **DELETE** /cloud/connection | Delete the cloud connection |
| [**deleteCloudTunnel**](CloudApi.md#deleteCloudTunnel) | **DELETE** /cloud/tunnel | Delete the cloud application tunnel |
| [**getCloudConnection**](CloudApi.md#getCloudConnection) | **GET** /cloud/connection | Get the cloud connection |
| [**getCloudTunnel**](CloudApi.md#getCloudTunnel) | **GET** /cloud/tunnel | Get the cloud application tunnel |
| [**setCloudConnection**](CloudApi.md#setCloudConnection) | **PUT** /cloud/connection | Set the cloud connection |
| [**setCloudTunnel**](CloudApi.md#setCloudTunnel) | **PUT** /cloud/tunnel | Set the cloud application tunnel |


<a name="deleteCloudConnection"></a>
# **deleteCloudConnection**
> deleteCloudConnection(revoke)

Delete the cloud connection

    Deletes the cloud connection, the cloud product connections and their tunnels in this instance only, without contacting the cloud. Use this for an instance copied from another one, e.g. a staging instance restored from production data, as both share the same connections. NOTE: If the &#39;revoke&#39; parameter is set to &#39;true&#39;, the connection is instead disabled and its credentials are revoked in the cloud, which fails while cloud product connections depend on it.

### Parameters

|Name | Type | Description  | Notes |
|------------- | ------------- | ------------- | -------------|
| **revoke** | **Boolean**|  | [optional] [default to null] |

### Return type

null (empty response body)

### Authorization

[basicAuth](../README.md#basicAuth)

### HTTP request headers

- **Content-Type**: Not defined
- **Accept**: */*

<a name="deleteCloudTunnel"></a>
# **deleteCloudTunnel**
> deleteCloudTunnel()

Delete the cloud application tunnel

    Deletes the cloud application tunnel in this instance only, without contacting the cloud. Use this for an instance copied from another one, e.g. a staging instance restored from production data, which would otherwise share the tunnel with the original instance. Fails while the tunnel is managed by a cloud connection.

### Parameters
This endpoint does not need any parameter.

### Return type

null (empty response body)

### Authorization

[basicAuth](../README.md#basicAuth)

### HTTP request headers

- **Content-Type**: Not defined
- **Accept**: */*

<a name="getCloudConnection"></a>
# **getCloudConnection**
> CloudConnectionModel getCloudConnection()

Get the cloud connection

    The client credentials are never returned.

### Parameters
This endpoint does not need any parameter.

### Return type

[**CloudConnectionModel**](../Models/CloudConnectionModel.md)

### Authorization

[basicAuth](../README.md#basicAuth)

### HTTP request headers

- **Content-Type**: Not defined
- **Accept**: application/json, application/yaml, application/x-yaml, text/yaml

<a name="getCloudTunnel"></a>
# **getCloudTunnel**
> CloudTunnelModel getCloudTunnel()

Get the cloud application tunnel

    The key is never returned.

### Parameters
This endpoint does not need any parameter.

### Return type

[**CloudTunnelModel**](../Models/CloudTunnelModel.md)

### Authorization

[basicAuth](../README.md#basicAuth)

### HTTP request headers

- **Content-Type**: Not defined
- **Accept**: application/json, application/yaml, application/x-yaml, text/yaml

<a name="setCloudConnection"></a>
# **setCloudConnection**
> CloudConnectionModel setCloudConnection(CloudConnectionModel)

Set the cloud connection

    Creates or replaces the cloud connection from the client credentials generated in Atlassian Administration. The credentials must have been generated for the base URL of this instance. Applying the credentials of the current connection again is a no-op.

### Parameters

|Name | Type | Description  | Notes |
|------------- | ------------- | ------------- | -------------|
| **CloudConnectionModel** | [**CloudConnectionModel**](../Models/CloudConnectionModel.md)|  | [optional] |

### Return type

[**CloudConnectionModel**](../Models/CloudConnectionModel.md)

### Authorization

[basicAuth](../README.md#basicAuth)

### HTTP request headers

- **Content-Type**: application/json, application/yaml, application/x-yaml, text/yaml
- **Accept**: application/json, application/yaml, application/x-yaml, text/yaml

<a name="setCloudTunnel"></a>
# **setCloudTunnel**
> CloudTunnelModel setCloudTunnel(CloudTunnelModel)

Set the cloud application tunnel

    Creates or replaces the cloud application tunnel from the key generated when creating the tunnel in the cloud, optionally with an upstream URL. Applying the current key again is a no-op. Fails while the tunnel is managed by a cloud connection.

### Parameters

|Name | Type | Description  | Notes |
|------------- | ------------- | ------------- | -------------|
| **CloudTunnelModel** | [**CloudTunnelModel**](../Models/CloudTunnelModel.md)|  | [optional] |

### Return type

[**CloudTunnelModel**](../Models/CloudTunnelModel.md)

### Authorization

[basicAuth](../README.md#basicAuth)

### HTTP request headers

- **Content-Type**: application/json, application/yaml, application/x-yaml, text/yaml
- **Accept**: application/json, application/yaml, application/x-yaml, text/yaml

