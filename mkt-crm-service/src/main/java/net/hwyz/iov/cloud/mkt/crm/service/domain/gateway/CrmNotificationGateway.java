package net.hwyz.iov.cloud.mkt.crm.service.domain.gateway;

import net.hwyz.iov.cloud.mkt.crm.service.domain.model.CrmNotificationMessage;

/**
 * 预约试驾通知网关。
 * <p>
 * 默认实现对接 EDD-UMR 消息中心（站内信 + 可选 APP 推送）；实现失败由调用方捕获记录，不阻塞主流程。
 *
 * @author hwyz_leo
 */
public interface CrmNotificationGateway {

    /**
     * 发送通知
     *
     * @param message 通知消息
     */
    void send(CrmNotificationMessage message);
}
