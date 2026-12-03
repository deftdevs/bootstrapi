package com.deftdevs.bootstrapi.commons.service.api;

import com.deftdevs.bootstrapi.commons.model.MailServerModel;
import com.deftdevs.bootstrapi.commons.model.MailServerPopModel;
import com.deftdevs.bootstrapi.commons.model.MailServerSmtpModel;
import com.deftdevs.bootstrapi.commons.model.type.ServiceResult;
import com.deftdevs.bootstrapi.commons.model.type._AllModelStatus;
import com.deftdevs.bootstrapi.commons.util.ServiceResultUtil;

import java.util.LinkedHashMap;
import java.util.Map;

public interface MailServerService {

    default MailServerModel getMailServer() {
        return new MailServerModel(getMailServerSmtp(), getMailServerPop());
    }

    default ServiceResult<MailServerModel> setMailServer(final MailServerModel mailServerModel) {
        final MailServerModel result = new MailServerModel();
        final Map<String, _AllModelStatus> status = new LinkedHashMap<>();

        ServiceResultUtil.setSubEntity(status, MailServerSmtpModel.class, mailServerModel.getSmtp(),
                this::setOrDeleteMailServerSmtp, result::setSmtp);
        ServiceResultUtil.setSubEntity(status, MailServerPopModel.class, mailServerModel.getPop(),
                this::setOrDeleteMailServerPop, result::setPop);

        return new ServiceResult<>(result, status);
    }

    /**
     * Sets the smtp mailserver settings, or deletes the smtp mailserver if the
     * model is marked for deletion.
     *
     * @param smtpModel the smtp mailserver settings to set or delete
     * @return the smtp mailserver settings, or null if it was deleted
     */
    default MailServerSmtpModel setOrDeleteMailServerSmtp(
            final MailServerSmtpModel smtpModel) {

        if (Boolean.TRUE.equals(smtpModel.getDelete())) {
            deleteMailServerSmtp();
            return null;
        }

        return setMailServerSmtp(smtpModel);
    }

    /**
     * Sets the pop mailserver settings, or deletes the pop mailserver if the
     * model is marked for deletion.
     *
     * @param popModel the pop mailserver settings to set or delete
     * @return the pop mailserver settings, or null if it was deleted
     */
    default MailServerPopModel setOrDeleteMailServerPop(
            final MailServerPopModel popModel) {

        if (Boolean.TRUE.equals(popModel.getDelete())) {
            deleteMailServerPop();
            return null;
        }

        return setMailServerPop(popModel);
    }

    /**
     * Get the smtp mailserver settings.
     *
     * @return the smtp mailserver settings
     */
    MailServerSmtpModel getMailServerSmtp();

    /**
     * Sets the smtp mailserver settings.
     *
     * @param smtpModel the smtp mailserver settings to set
     * @return the smtp mailserver settings
     */
    MailServerSmtpModel setMailServerSmtp(
            final MailServerSmtpModel smtpModel);

    /**
     * Removes the default smtp mailserver if one is configured; does nothing otherwise.
     */
    void deleteMailServerSmtp();

    /**
     * Get the pop mailserver settings.
     *
     * @return the pop mailserver settings
     */
    MailServerPopModel getMailServerPop();

    /**
     * Sets the pop mailserver settings.
     *
     * @param popModel the pop mailserver settings to set
     * @return the pop mailserver settings
     */
    MailServerPopModel setMailServerPop(
            final MailServerPopModel popModel);

    /**
     * Removes the default pop mailserver if one is configured; does nothing otherwise.
     */
    void deleteMailServerPop();
}
