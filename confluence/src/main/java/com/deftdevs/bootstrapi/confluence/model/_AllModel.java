package com.deftdevs.bootstrapi.confluence.model;

import com.deftdevs.bootstrapi.commons.constants.BootstrAPI;
import com.deftdevs.bootstrapi.commons.model._AbstractAllModel;
import com.deftdevs.bootstrapi.commons.model.AuthenticationModel;
import com.deftdevs.bootstrapi.commons.model.CloudConnectionModel;
import com.deftdevs.bootstrapi.commons.model.CloudTunnelModel;
import com.deftdevs.bootstrapi.commons.model.PermissionsModel;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlRootElement;

@Data
@SuperBuilder
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
@XmlRootElement(name = BootstrAPI._ALL)
public class _AllModel extends _AbstractAllModel<SettingsModel> {

    @XmlElement
    private AuthenticationModel authentication;

    @XmlElement
    private CloudConnectionModel cloudConnection;

    @XmlElement
    private CloudTunnelModel cloudTunnel;

    @XmlElement
    private PermissionsModel permissions;

}
