package net.hwyz.iov.cloud.mkt.crm.service.domain.gateway;

import net.hwyz.iov.cloud.mkt.crm.service.common.enums.CrmNotificationType;

/**
 * 预约试驾通知网关。
 * <p>
 * 本期为 mock 实现；实现不得中断主流程，失败由调用方记录。
 *
 * @author hwyz_leo
 */
public interface CrmNotificationGateway {

    /**
     * 发送通知
     *
     * @param type    通知类型
     * @param phone   接收手机号
     * @param content 通知内容
     */
    void send(CrmNotificationType type, String phone, String content);
}
