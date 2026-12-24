package net.hwyz.iov.cloud.mkt.crm.service.common.util;

import cn.hutool.core.util.IdUtil;

/**
 * 预约试驾业务标识生成器。
 *
 * @author hwyz_leo
 */
public final class CrmIdGenerator {

    private static final int RANDOM_LENGTH = 20;

    private CrmIdGenerator() {
    }

    /**
     * 预约单号（cta_）
     *
     * @return 预约单号
     */
    public static String appointmentNo() {
        return "cta_" + IdUtil.nanoId(RANDOM_LENGTH);
    }
}
