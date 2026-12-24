package net.hwyz.iov.cloud.mkt.crm.service.adapter.web.controller.mobile;

import net.hwyz.iov.cloud.mkt.crm.service.adapter.web.controller.mpt.MptCrmTestDriveController;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.RequestMapping;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 预约试驾路由前缀契约测试。
 */
@DisplayName("预约试驾 - 路由前缀契约")
class MobileCrmRouteContractTest {

    @Test
    @DisplayName("手机端以 /api/mobile/crm/v1/test-drive 为前缀")
    void 手机端前缀() {
        RequestMapping mapping = MobileCrmTestDriveController.class.getAnnotation(RequestMapping.class);
        assertEquals("/api/mobile/crm/v1/test-drive", mapping.value()[0]);
        assertTrue(mapping.value()[0].startsWith("/api/mobile/"));
    }

    @Test
    @DisplayName("管理后台以 /api/mpt/crm/v1/test-drive 为前缀")
    void 后台前缀() {
        RequestMapping mapping = MptCrmTestDriveController.class.getAnnotation(RequestMapping.class);
        assertEquals("/api/mpt/crm/v1/test-drive", mapping.value()[0]);
        assertTrue(mapping.value()[0].startsWith("/api/mpt/"));
    }
}
